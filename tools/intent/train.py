#!/usr/bin/env python3
"""离线意图分类模型训练脚本（开发期工具，不参与 APK 构建）。

模型：字符 uni/bi-gram 哈希 + 多项逻辑回归（softmax）。纯 Python 标准库实现，
不需要 numpy/scikit-learn；产出的权重很小，可直接内嵌进 Kotlin（见 export_kotlin.py）。

用法：
    python tools/intent/train.py                 # 训练 + 评估 + 写 model.json
    python tools/intent/train.py --search        # 额外做桶数网格搜索

输入：
    tools/intent/labels.tsv        训练语料  text<TAB>LABEL
    tools/intent/labels-extra.tsv  训练扩充语料
    tools/intent/labels-blame.tsv  训练扩充语料（BLAME 专项：阴阳怪气/甩锅/问责/催责等 + 易混负例）
    tools/intent/labels-blame-guard.tsv  训练扩充语料（保护性易混负例：语气相近但非指责，防止 BLAME 过判）
    tools/intent/labels-eval.tsv   评估语料
    tools/intent/labels-eval-hard.tsv
    tools/intent/labels-eval-blame.tsv  BLAME 专项留出评估集（报告 BLAME 单类指标）

输出：
    tools/intent/model.json        权重 + 元数据 + 评估指标
"""

from __future__ import annotations

import argparse
import json
import math
import os
import random
import re
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
TRAIN_PATHS = [os.path.join(HERE, n) for n in
               ("labels.tsv", "labels-extra.tsv", "labels-blame.tsv", "labels-blame-guard.tsv")]
EVAL_PATHS = [os.path.join(HERE, n) for n in ("labels-eval.tsv", "labels-eval-hard.tsv")]
BLAME_EVAL_PATH = os.path.join(HERE, "labels-eval-blame.tsv")
MODEL_PATH = os.path.join(HERE, "model.json")

# 顺序必须与 Kotlin 的 Intent 枚举 ordinal 一致（REQUEST=0 … CHAT=6）。
CLASSES = ["REQUEST", "INVITE", "QUESTION", "BLAME", "APOLOGY", "FLIRT", "CHAT"]
CLASS_INDEX = {c: i for i, c in enumerate(CLASSES)}

# 特征哈希参数：Kotlin 侧 IntentFeatureExtractor 必须逐位一致。
MAX_UTF16_UNITS = 512
UNIGRAM_MULT = 31
UNIGRAM_ADD = 7
BIGRAM_MULT_A = 131
BIGRAM_MULT_B = 1031
BIGRAM_ADD = 0x9E37

DEFAULT_BUCKETS = 4096
BINARY_FEATURES = True  # 去重（伯努利）；如要词频改成 False

# 桶数网格搜索的“体积守卫”：更大的桶数会让内嵌权重线性变大（4096 桶 = 28,672 B）。
# 只有当 5 折 CV macro-F1 比当前最优高出至少这个值时才接受更大桶数，避免为极小波动让包体翻倍。
SIZE_GAIN_EPS = 0.015

# 需要折叠成空格的空白字符（Kotlin IntentFeatureExtractor 必须同一集合）
WHITESPACE = set(" \t\n\r\u00A0\u2007\u202F")


# ---------------------------------------------------------------------------
# 文本归一化 + 特征（与 Kotlin 实现逐位对齐）
# ---------------------------------------------------------------------------

def normalize(text: str) -> str:
    """全角 ASCII → 半角、全角空格 → 空格、ASCII 大写 → 小写、压缩空白、截断。"""
    out = []
    for ch in text:
        code = ord(ch)
        if 0xFF01 <= code <= 0xFF5E:
            code -= 0xFEE0
        elif code == 0x3000:
            code = 0x20
        if 0x41 <= code <= 0x5A:
            code += 0x20
        out.append(chr(code))
    s = "".join(out)
    # 与 Kotlin 逐位一致：固定空白集合 → 空格，再按 ASCII 空格切分压缩（不用 Unicode 正则）
    s = "".join(" " if ch in WHITESPACE else ch for ch in s)
    s = " ".join(part for part in s.split(" ") if part)
    return truncate_utf16(s, MAX_UTF16_UNITS)


def truncate_utf16(text: str, max_units: int) -> str:
    data = text.encode("utf-16-be", "surrogatepass")
    if len(data) <= max_units * 2:
        return text
    return data[: max_units * 2].decode("utf-16-be", "ignore")


def utf16_units(text: str) -> list[int]:
    data = text.encode("utf-16-be", "surrogatepass")
    return [(data[i] << 8) | data[i + 1] for i in range(0, len(data), 2)]


def features(text: str, buckets: int) -> list[int]:
    """返回排序后的桶号列表（去重）。Kotlin 侧返回同样顺序。"""
    units = utf16_units(normalize(text))
    seen = set()
    for code in units:
        seen.add((code * UNIGRAM_MULT + UNIGRAM_ADD) % buckets)
    for i in range(len(units) - 1):
        h = (units[i] * BIGRAM_MULT_A + units[i + 1] * BIGRAM_MULT_B + BIGRAM_ADD) & 0x7FFFFFFF
        seen.add(h % buckets)
    return sorted(seen)


# ---------------------------------------------------------------------------
# 规则基线（与 Kotlin RuleIntentClassifier 同一逻辑，用于控制组对比）
# ---------------------------------------------------------------------------

RULES = [
    ("APOLOGY", ["对不起", "抱歉", "我错了", "不好意思"]),
    ("BLAME", ["你怎么", "为什么没", "又这样", "说好的", "你明明"]),
    ("INVITE", ["一起", "要不要", "来吗", "参加", "有空吗", "约吗", "约个", "约一下", "约饭", "约会", "约你"]),
    ("FLIRT", ["想你", "喜欢你", "在干嘛", "晚安", "想见你", "心动"]),
    ("REQUEST", ["帮我", "帮忙", "能不能", "可以吗", "麻烦你", "请你", "借我", "加个班", "支持一下"]),
    ("QUESTION", ["?", "？", "怎么", "为什么", "多少", "什么", "是不是"]),
]
YUE_FALSE_POSITIVES = {
    "大约", "预约", "节约", "制约", "签约", "合约", "条约",
    "违约", "盟约", "履约", "续约", "毁约", "邀约",
}


def rule_matches(text: str, key: str) -> bool:
    if not key.startswith("约"):
        return key in text
    index = text.find(key)
    while index >= 0:
        window = text[max(index - 1, 0): index + 1]
        if window not in YUE_FALSE_POSITIVES:
            return True
        index = text.find(key, index + 1)
    return False


def rule_classify(text: str) -> str:
    for label, keys in RULES:
        for key in keys:
            if rule_matches(text, key):
                return label
    return "CHAT"


# ---------------------------------------------------------------------------
# 多项逻辑回归（稀疏 SGD）
# ---------------------------------------------------------------------------

class SoftmaxRegression:
    def __init__(self, buckets: int, classes: int = len(CLASSES)):
        self.buckets = buckets
        self.classes = classes
        self.w = [0.0] * (buckets * classes)  # 行优先：bucket * K + class
        self.b = [0.0] * classes

    def scores(self, feats: list[int]) -> list[float]:
        out = self.b.copy()
        for f in feats:
            base = f * self.classes
            for c in range(self.classes):
                out[c] += self.w[base + c]
        return out

    def predict(self, text: str) -> tuple[str, float]:
        feats = features(text, self.buckets)
        return self._predict_feats(feats)

    def _predict_feats(self, feats: list[int]) -> tuple[str, float]:
        s = self.scores(feats)
        m = max(s)
        exps = [math.exp(x - m) for x in s]
        total = sum(exps)
        probs = [e / total for e in exps]
        best = max(range(self.classes), key=lambda i: probs[i])
        return CLASSES[best], probs[best]

    def train(self, samples, epochs=40, lr=0.3, l2=1e-4, seed=42):
        rng = random.Random(seed)
        # 类别权重（逆频率，均值归一到 1）
        counts = [0] * self.classes
        for _, label in samples:
            counts[CLASS_INDEX[label]] += 1
        mean_count = sum(counts) / self.classes
        class_weight = [mean_count / max(c, 1) for c in counts]

        data = [(features(text, self.buckets), CLASS_INDEX[label]) for text, label in samples]
        for epoch in range(epochs):
            rng.shuffle(data)
            rate = lr / (1.0 + 0.3 * epoch)
            for feats, y in data:
                s = self.scores(feats)
                m = max(s)
                exps = [math.exp(x - m) for x in s]
                total = sum(exps)
                probs = [e / total for e in exps]
                weight = class_weight[y]
                for c in range(self.classes):
                    grad = (probs[c] - (1.0 if c == y else 0.0)) * weight
                    self.b[c] -= rate * grad
                    base_shift = c
                    for f in feats:
                        idx = f * self.classes + base_shift
                        w = self.w[idx]
                        self.w[idx] = w - rate * (grad + l2 * w)


# ---------------------------------------------------------------------------
# 评估
# ---------------------------------------------------------------------------

def macro_f1(gold, pred) -> tuple[float, dict[str, tuple[float, float, float]]]:
    total = len(gold)
    correct = sum(1 for g, p in zip(gold, pred) if g == p)
    per_class = {}
    f1s = []
    for c in CLASSES:
        tp = sum(1 for g, p in zip(gold, pred) if g == c and p == c)
        fp = sum(1 for g, p in zip(gold, pred) if g != c and p == c)
        fn = sum(1 for g, p in zip(gold, pred) if g == c and p != c)
        prec = tp / (tp + fp) if tp + fp else 0.0
        rec = tp / (tp + fn) if tp + fn else 0.0
        f1 = 2 * prec * rec / (prec + rec) if prec + rec else 0.0
        per_class[c] = (prec, rec, f1)
        f1s.append(f1)
    return correct / total, per_class, sum(f1s) / len(f1s)


def print_report(title, gold, pred):
    acc, per_class, f1 = macro_f1(gold, pred)
    print(f"\n== {title} ==")
    print(f"accuracy={acc:.4f}  macro-F1={f1:.4f}  n={len(gold)}")
    for c in CLASSES:
        p, r, f = per_class[c]
        print(f"  {c:<9} P={p:.3f} R={r:.3f} F1={f:.3f}")
    # 混淆矩阵
    print("  confusion（行=真实，列=预测）")
    print("            " + " ".join(f"{c[:4]:>6}" for c in CLASSES))
    for g in CLASSES:
        row = [sum(1 for gg, pp in zip(gold, pred) if gg == g and pp == p) for p in CLASSES]
        print(f"  {g:<9} " + " ".join(f"{v:>6}" for v in row))
    return acc, f1


def print_focus_report(title, rows, model, focus="BLAME"):
    """单类别专项报告：评估集以 focus 类为主，同时混入易混负例，因此单类 P/R/F1 才有意义。

    返回 {"model": (P,R,F1), "hybrid": (P,R,F1), "accuracy": {...}}。
    """
    if not rows:
        return None
    gold = [l for _, l in rows]
    model_pred = [model.predict(t)[0] for t, _ in rows]
    hybrid_pred = [hybrid_classify(t, model) for t, _ in rows]

    def stats(pred):
        tp = sum(1 for g, p in zip(gold, pred) if g == focus and p == focus)
        fp = sum(1 for g, p in zip(gold, pred) if g != focus and p == focus)
        fn = sum(1 for g, p in zip(gold, pred) if g == focus and p != focus)
        prec = tp / (tp + fp) if tp + fp else 0.0
        rec = tp / (tp + fn) if tp + fn else 0.0
        f1 = 2 * prec * rec / (prec + rec) if prec + rec else 0.0
        acc = sum(1 for g, p in zip(gold, pred) if g == p) / len(rows)
        return prec, rec, f1, acc

    model_p, model_r, model_f1, model_acc = stats(model_pred)
    hyb_p, hyb_r, hyb_f1, hyb_acc = stats(hybrid_pred)
    print(f"\n== {title}（n={len(rows)}，{focus}="
          f"{sum(1 for l in gold if l == focus)} + 易混负例={sum(1 for l in gold if l != focus)}） ==")
    print(f"  模型   {focus} P={model_p:.3f} R={model_r:.3f} F1={model_f1:.3f}  整体 accuracy={model_acc:.4f}")
    print(f"  混合   {focus} P={hyb_p:.3f} R={hyb_r:.3f} F1={hyb_f1:.3f}  整体 accuracy={hyb_acc:.4f}")
    return {"model": (model_p, model_r, model_f1, model_acc),
            "hybrid": (hyb_p, hyb_r, hyb_f1, hyb_acc)}


# ---------------------------------------------------------------------------
# 数据读取
# ---------------------------------------------------------------------------

def load(path):
    rows = []
    with open(path, encoding="utf-8") as f:
        for lineno, line in enumerate(f, 1):
            line = line.rstrip("\n")
            if not line:
                continue
            parts = line.split("\t")
            if len(parts) != 2:
                raise SystemExit(f"{path}:{lineno} 列数不是 2：{line!r}")
            text, label = parts[0].strip(), parts[1].strip()
            if label not in CLASS_INDEX:
                raise SystemExit(f"{path}:{lineno} 未知标签 {label!r}")
            rows.append((text, label))
    return rows


# ---------------------------------------------------------------------------
# 主流程
# ---------------------------------------------------------------------------

def load_many(paths):
    """按给定顺序读取多个语料文件；返回 (全部行, {文件名: 行数})。"""
    rows, counts = [], {}
    for path in paths:
        if not os.path.exists(path):
            continue
        part = load(path)
        rows += part
        counts[os.path.basename(path)] = len(part)
    return rows, counts


# 与 Kotlin HybridIntentClassifier 默认策略保持一致的镜像实现
SHORT_TEXT_MAX_UNITS = 3
SHORT_TEXT_CONFIDENCE = 0.50


def hybrid_classify(text, model):
    rule = rule_classify(text)
    if rule != "CHAT":
        return rule
    intent, confidence = model.predict(text)
    floor = SHORT_TEXT_CONFIDENCE if len(normalize(text)) <= SHORT_TEXT_MAX_UNITS else 0.30
    return intent if confidence >= floor else "CHAT"


def model_first_classify(text, model):
    intent, confidence = model.predict(text)
    floor = SHORT_TEXT_CONFIDENCE if len(normalize(text)) <= SHORT_TEXT_MAX_UNITS else 0.30
    return intent if confidence >= floor else rule_classify(text)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--buckets", type=int, default=DEFAULT_BUCKETS)
    ap.add_argument("--epochs", type=int, default=40)
    ap.add_argument("--lr", type=float, default=0.3)
    ap.add_argument("--l2", type=float, default=1e-4)
    ap.add_argument("--search", action="store_true", help="桶数网格搜索")
    args = ap.parse_args()

    train_rows, train_counts = load_many(TRAIN_PATHS)
    eval_rows, eval_counts = load_many(EVAL_PATHS)
    eval_base_path = os.path.join(HERE, "labels-eval.tsv")
    eval_hard_path = os.path.join(HERE, "labels-eval-hard.tsv")
    eval_base_rows = load(eval_base_path) if os.path.exists(eval_base_path) else []
    eval_hard_rows = load(eval_hard_path) if os.path.exists(eval_hard_path) else []
    blame_eval_rows = load(BLAME_EVAL_PATH) if os.path.exists(BLAME_EVAL_PATH) else []
    print(f"训练集 {len(train_rows)} 条（{train_counts}）；评估集 {len(eval_rows)} 条（{eval_counts}）"
          f"；BLAME 专项评估集 {len(blame_eval_rows)} 条")
    for c in CLASSES:
        print(f"  {c}: train={sum(1 for _, l in train_rows if l == c)}"
              f" eval={sum(1 for _, l in eval_rows if l == c)}"
              f" blame_eval={sum(1 for _, l in blame_eval_rows if l == c)}")

    # 规则基线
    gold_train = [l for _, l in train_rows]
    rule_train_pred = [rule_classify(t) for t, _ in train_rows]
    print_report("规则基线 @训练集", gold_train, rule_train_pred)
    rule_eval_report = None
    if eval_rows:
        gold_eval = [l for _, l in eval_rows]
        rule_eval_pred = [rule_classify(t) for t, _ in eval_rows]
        rule_eval_report = print_report("规则基线 @评估集", gold_eval, rule_eval_pred)
    else:
        gold_eval = None

    # 桶数选择（可选网格：按训练集 5 折 macro-F1）
    buckets = args.buckets
    if args.search:
        candidates = []
        for n in (2048, 4096, 8192):
            scores = []
            for fold in range(5):
                tr, va = split_fold(train_rows, fold)
                m = SoftmaxRegression(n)
                m.train(tr, epochs=args.epochs, lr=args.lr, l2=args.l2)
                va_pred = [m.predict(t)[0] for t, _ in va]
                _, _, f1 = macro_f1([l for _, l in va], va_pred)
                scores.append(f1)
            mean_f1 = sum(scores) / len(scores)
            print(f"[search] buckets={n} cv-macro-F1={mean_f1:.4f} folds={['%.3f' % s for s in scores]}")
            candidates.append((n, mean_f1))
        # 体积守卫：权重体积 ∝ 桶数。选「CV 与最优差距 < SIZE_GAIN_EPS 的最小桶数」，
        # 避免为极小 CV 波动让内嵌权重翻倍（4096 桶 = 28,672 B，8192 桶 = 57,344 B）。
        best_score = max(score for _, score in candidates)
        buckets = min(n for n, score in candidates if score >= best_score - SIZE_GAIN_EPS)
        print(f"[search] 选择 buckets={buckets}（最优 CV={best_score:.4f}；"
              f"允许 {SIZE_GAIN_EPS} 的 CV 差距换取更小体积）")

    # 5 折交叉验证（最终配置）
    cv_scores = []
    for fold in range(5):
        tr, va = split_fold(train_rows, fold)
        m = SoftmaxRegression(buckets)
        m.train(tr, epochs=args.epochs, lr=args.lr, l2=args.l2)
        va_pred = [m.predict(t)[0] for t, _ in va]
        _, _, f1 = macro_f1([l for _, l in va], va_pred)
        cv_scores.append(f1)
    print(f"\n[buckets={buckets}] 5 折 CV macro-F1 = {sum(cv_scores)/5:.4f}  "
          f"({' '.join('%.3f' % s for s in cv_scores)})")

    # 全量训练
    model = SoftmaxRegression(buckets)
    model.train(train_rows, epochs=args.epochs, lr=args.lr, l2=args.l2)

    def report_set(title, rows):
        if not rows:
            return None
        gold = [l for _, l in rows]
        rule_pred = [rule_classify(t) for t, _ in rows]
        model_pred = [model.predict(t)[0] for t, _ in rows]
        hybrid_pred = [hybrid_classify(t, model) for t, _ in rows]
        mf_pred = [model_first_classify(t, model) for t, _ in rows]
        rule_r = print_report(f"规则基线 @{title}", gold, rule_pred)
        model_r = print_report(f"模型 @{title}", gold, model_pred)
        hybrid_r = print_report(f"默认混合（规则优先+残差+短文本守卫）@{title}", gold, hybrid_pred)
        mf_r = print_report(f"模型优先（可选策略）@{title}", gold, mf_pred)
        return [rule_r, model_r, hybrid_r, mf_r]

    reports = {}
    if eval_rows:
        if eval_base_rows:
            reports["base"] = report_set("基础评估集", eval_base_rows)
        if eval_hard_rows:
            reports["hard"] = report_set("高难度评估集", eval_hard_rows)
        reports["all"] = report_set("合并评估集", eval_rows)
    # BLAME 专项留出集：只报告 BLAME 单类的 P/R/F1 + 整体 accuracy（含易混负例）
    blame_report = print_focus_report("BLAME 专项评估集", blame_eval_rows, model) if blame_eval_rows else None
    if eval_rows:
        print("\n== 汇总（accuracy / macro-F1） ==")
        for set_name, rep in reports.items():
            if rep is None:
                continue
            r, m, h, mf = rep
            print(f"  [{set_name}] 规则 {r[0]:.4f}/{r[1]:.4f}  模型 {m[0]:.4f}/{m[1]:.4f}  "
                  f"默认混合 {h[0]:.4f}/{h[1]:.4f}  模型优先 {mf[0]:.4f}/{mf[1]:.4f}")
        if blame_report:
            bp, bh = blame_report["model"], blame_report["hybrid"]
            print(f"  [blame] 模型 BLAME F1={bp[2]:.4f}（P={bp[0]:.4f} R={bp[1]:.4f}，整体 acc={bp[3]:.4f}）"
                  f"  默认混合 BLAME F1={bh[2]:.4f}（整体 acc={bh[3]:.4f}）")

    payload = {
        "version": "v2",
        "buckets": buckets,
        "classes": CLASSES,
        "feature_spec": {
            "max_utf16_units": MAX_UTF16_UNITS,
            "unigram_mult": UNIGRAM_MULT,
            "unigram_add": UNIGRAM_ADD,
            "bigram_mult_a": BIGRAM_MULT_A,
            "bigram_mult_b": BIGRAM_MULT_B,
            "bigram_add": BIGRAM_ADD,
            "binary": BINARY_FEATURES,
            "normalize": "fullwidth-ascii->ascii, ideographic-space->space, ascii-upper->lower, collapse-whitespace, truncate-utf16",
        },
        "weights": model.w,
        "bias": model.b,
        "cv_macro_f1": sum(cv_scores) / 5,
        "data_counts": {"train": len(train_rows), "eval": len(eval_rows),
                        "blame_eval": len(blame_eval_rows)},
        "blame_eval": None if not blame_report else {
            "n": len(blame_eval_rows),
            "blame_samples": sum(1 for _, l in blame_eval_rows if l == "BLAME"),
            "model_blame_f1": blame_report["model"][2],
            "model_accuracy": blame_report["model"][3],
            "hybrid_blame_f1": blame_report["hybrid"][2],
        },
        "hybrid_suggestion": {
            "strategy": "RULES_FIRST_RESIDUAL",
            "threshold": 0.30,
            "short_text_confidence": SHORT_TEXT_CONFIDENCE,
            "short_text_max_units": SHORT_TEXT_MAX_UNITS,
        },
    }
    with open(MODEL_PATH, "w", encoding="utf-8") as f:
        json.dump(payload, f, ensure_ascii=False)
    print(f"\n已写出 {MODEL_PATH}（weights={len(model.w)}，buckets={buckets}）")
    print("下一步：python tools/intent/export_kotlin.py")


def split_fold(rows, fold, folds=5):
    """分层 5 折：每个标签内部按固定步长切分，保证各类在验证集里都有。"""
    tr, va = [], []
    for c in CLASSES:
        items = [r for r in rows if r[1] == c]
        for i, item in enumerate(items):
            (va if i % folds == fold else tr).append(item)
    return tr, va


if __name__ == "__main__":
    sys.exit(main())
