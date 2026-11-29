#!/usr/bin/env python3
"""语料自检（开发期工具）：格式、条数、重复/近似重复、PII、双拷贝与特征管线一致性。

训练语料：labels.tsv / labels-extra.tsv / labels-blame.tsv（BLAME 专项扩充）
         / labels-blame-guard.tsv（保护性易混负例，防止 BLAME 过判）
评估语料：labels-eval.tsv / labels-eval-hard.tsv / labels-eval-blame.tsv（BLAME 专项留出）

用法：python tools/intent/check_data.py
退出码：0 正常；1 发现必须修复的问题（PII / 双拷贝不一致 / 未知标签等）。
"""

from __future__ import annotations

import importlib.util
import io
import os
import re
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
CLASSES = ["REQUEST", "INVITE", "QUESTION", "BLAME", "APOLOGY", "FLIRT", "CHAT"]
TRAIN_FILES = ["labels.tsv", "labels-extra.tsv", "labels-blame.tsv", "labels-blame-guard.tsv"]
EVAL_FILES = ["labels-eval.tsv", "labels-eval-hard.tsv", "labels-eval-blame.tsv"]
TEST_RESOURCE_DIR = os.path.normpath(os.path.join(
    HERE, "..", "..", "android-project", "core", "domain", "src", "test", "resources", "intent",
))

PII_PATTERNS = [
    re.compile(r"(?<!\d)(?:\+?86[- ]?)?1[3-9]\d{9}(?!\d)"),
    re.compile(r"\d{6,}"),
    re.compile(r"(?:https?://|www\.)\S+", re.IGNORECASE),
    re.compile(r"[\w.+-]+@[\w-]+\.[\w.]+"),
]


def load(name: str):
    path = os.path.join(HERE, name)
    if not os.path.exists(path):
        return []
    rows = []
    with io.open(path, encoding="utf-8") as f:
        for lineno, line in enumerate(f, 1):
            line = line.rstrip("\n")
            if not line:
                continue
            parts = line.split("\t")
            if len(parts) != 2:
                sys.exit(f"{path}:{lineno} 列数不是 2：{line!r}")
            text, label = parts[0].strip(), parts[1].strip()
            if label not in CLASSES:
                sys.exit(f"{path}:{lineno} 未知标签 {label!r}")
            if "\t" in text:
                sys.exit(f"{path}:{lineno} 句子含 TAB")
            rows.append((text, label))
    return rows


def ngrams(text, n=8):
    return {text[i:i + n] for i in range(max(0, len(text) - n + 1))}


def report_file(name, rows):
    print(f"{name}: {len(rows)} 行  " + "  ".join(
        f"{c}={sum(1 for _, l in rows if l == c)}" for c in CLASSES))
    if rows:
        texts = [t for t, _ in rows]
        print(f"  去重后 {len(set(texts))} 条；长度 {min(len(t) for t in texts)}–{max(len(t) for t in texts)} 字")


def check_duplicates(train_rows, eval_rows):
    train_texts = [t for t, _ in train_rows]
    eval_texts = [t for t, _ in eval_rows]
    dup_in_train = len(train_texts) - len(set(train_texts))
    dup_in_eval = len(eval_texts) - len(set(eval_texts))
    cross = set(train_texts) & set(eval_texts)
    print(f"训练内部重复 {dup_in_train}；评估内部重复 {dup_in_eval}；训练/评估完全重复 {len(cross)}")
    if cross:
        print("  [FAIL] 训练/评估存在完全重复：" + "；".join(list(cross)[:3]))
    eval_grams = {}
    for text in eval_texts:
        for g in ngrams(text):
            eval_grams.setdefault(g, text)
    close = [t for t in train_texts if any(g in eval_grams for g in ngrams(t))]
    print(f"跨训练/评估共享 8 字片段的训练句：{len(close)}")
    for t in close[:3]:
        print(f"  近似样本：{t}")


def check_pii(rows):
    problems = []
    for text, label in rows:
        for pattern in PII_PATTERNS:
            if pattern.search(text):
                problems.append((text, label))
                break
    if problems:
        print(f"[FAIL] 发现 {len(problems)} 条疑似 PII（手机号/长数字/URL/邮箱），示例：")
        for text, label in problems[:3]:
            print(f"  [{label}] {text}")
        return False
    print("[OK] 未发现手机号/URL/邮箱等明显 PII（人名/公司名仍需人工确认）")
    return True


def check_eval_copies():
    ok = True
    for name in EVAL_FILES:
        source_path = os.path.join(HERE, name)
        if not os.path.exists(source_path):
            continue
        test_copy = os.path.join(TEST_RESOURCE_DIR, name)
        if not os.path.exists(test_copy):
            print(f"[WARN] 测试资源拷贝不存在：{test_copy}")
            continue
        with io.open(source_path, encoding="utf-8") as f:
            source = f.read()
        with io.open(test_copy, encoding="utf-8") as f:
            copy = f.read()
        if source == copy:
            print(f"[OK] {name} 两份拷贝一致（{len(source)} 字符）")
        else:
            print(f"[FAIL] {name} 两份拷贝不一致！请重新拷贝到 {TEST_RESOURCE_DIR}")
            ok = False
    return ok


def check_feature_consistency(rows):
    model_json = os.path.join(HERE, "model.json")
    buckets = 4096
    if os.path.exists(model_json):
        import json
        with io.open(model_json, encoding="utf-8") as f:
            buckets = json.load(f).get("buckets", buckets)
    try:
        spec = importlib.util.spec_from_file_location("intent_export", os.path.join(HERE, "export_kotlin.py"))
        export = importlib.util.module_from_spec(spec)
        spec.loader.exec_module(export)
    except Exception as e:  # noqa: BLE001
        print(f"[WARN] 无法加载 export_kotlin.py 做特征一致性检查：{e}")
        return True
    import train
    for text, _ in rows:
        if train.normalize(text) != export.normalize(text):
            print(f"[FAIL] 归一化不一致：{text!r}")
            return False
        if train.features(text, buckets) != export.features(text, buckets):
            print(f"[FAIL] 特征哈希不一致：{text!r}")
            return False
    print(f"[OK] 训练/导出特征管线一致（{len(rows)} 句，{buckets} 桶）")
    return True


def main() -> int:
    train_rows, eval_rows = [], []
    for name in TRAIN_FILES:
        rows = load(name)
        report_file(name, rows)
        train_rows += rows
    for name in EVAL_FILES:
        rows = load(name)
        report_file(name, rows)
        eval_rows += rows
    print(f"合计：训练 {len(train_rows)} 条；评估 {len(eval_rows)} 条")
    if not train_rows:
        sys.exit("没有训练语料")
    check_duplicates(train_rows, eval_rows)
    ok = check_pii(train_rows + eval_rows)
    ok = check_eval_copies() and ok
    ok = check_feature_consistency(train_rows + eval_rows) and ok
    if not ok:
        print("自检发现必须修复的问题")
        return 1
    print("自检通过")
    return 0


if __name__ == "__main__":
    sys.exit(main())
