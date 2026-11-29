#!/usr/bin/env python3
"""把 tools/intent/model.json 量化为 int8 并生成 Kotlin 权重文件。

用法：python tools/intent/export_kotlin.py
产物：
  android-project/core/domain/src/main/kotlin/com/mouthpiece/app/domain/intent/IntentModelWeights.kt
  tools/intent/model-quantized-report.txt（量化后与 float 模型的一致性报告）
"""

from __future__ import annotations

import base64
import json
import math
import os

HERE = os.path.dirname(os.path.abspath(__file__))
MODEL_PATH = os.path.join(HERE, "model.json")
EVAL_PATHS = [os.path.join(HERE, n) for n in ("labels-eval.tsv", "labels-eval-hard.tsv")]
# BLAME 专项留出评估集（60 BLAME + 20 易混负例），单独报告 BLAME 单类指标
BLAME_EVAL_PATH = os.path.join(HERE, "labels-eval-blame.tsv")
OUT_PATH = os.path.normpath(os.path.join(
    HERE, "..", "..",
    "android-project", "core", "domain", "src", "main", "kotlin",
    "com", "mouthpiece", "app", "domain", "intent", "IntentModelWeights.kt",
))
REPORT_PATH = os.path.join(HERE, "model-quantized-report.txt")

CLASSES = ["REQUEST", "INVITE", "QUESTION", "BLAME", "APOLOGY", "FLIRT", "CHAT"]

# 与 train.py / Kotlin 逐位一致的哈希参数
UNIGRAM_MULT = 31
UNIGRAM_ADD = 7
BIGRAM_MULT_A = 131
BIGRAM_MULT_B = 1031
BIGRAM_ADD = 0x9E37

# 用于校验 Kotlin 哈希实现是否与训练一致（固定句子 → 固定桶号）
GOLDEN_HASH_SENTENCES = ["周末一起吃饭吗", "你怎么又这样", "这个多少钱", "差不多得了"]
# 用于校验量化后模型预测（固定句子 → 期望标签）
GOLDEN_PREDICT_SENTENCES = ["能帮我改一下吗", "在干嘛", "对不起是我没做好", "今天下雨了"]


WHITESPACE = set(" \t\n\r\u00A0\u2007\u202F")


def utf16_units(text: str) -> list[int]:
    data = text.encode("utf-16-be", "surrogatepass")
    return [(data[i] << 8) | data[i + 1] for i in range(0, len(data), 2)]


def normalize(text: str) -> str:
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
    s = "".join(" " if ch in WHITESPACE else ch for ch in s)
    s = " ".join(part for part in s.split(" ") if part)
    data = s.encode("utf-16-be", "surrogatepass")
    if len(data) > 1024:
        s = data[:1024].decode("utf-16-be", "ignore")
    return s


def features(text: str, buckets: int) -> list[int]:
    units = utf16_units(normalize(text))
    seen = set()
    for code in units:
        seen.add((code * UNIGRAM_MULT + UNIGRAM_ADD) % buckets)
    for i in range(len(units) - 1):
        h = (units[i] * BIGRAM_MULT_A + units[i + 1] * BIGRAM_MULT_B + BIGRAM_ADD) & 0x7FFFFFFF
        seen.add(h % buckets)
    return sorted(seen)


def quantize(weights: list[float]):
    max_abs = max(abs(w) for w in weights) or 1.0
    scale = max_abs / 127.0
    q = [max(-127, min(127, int(round(w / scale)))) for w in weights]
    return q, scale


def main():
    with open(MODEL_PATH, encoding="utf-8") as f:
        model = json.load(f)
    buckets = model["buckets"]
    classes = model["classes"]
    weights = model["weights"]
    bias = model["bias"]
    assert classes == CLASSES, "类别顺序必须与 Kotlin Intent 枚举一致"

    q, scale = quantize(weights)
    threshold = max(0.30, float(model.get("hybrid_suggestion", {}).get("threshold", 0.30)))
    # 量化后预测（与 Kotlin 推理同一套算术）
    def predict_quantized(text: str) -> tuple[str, float]:
        feats = features(text, buckets)
        scores = list(bias)
        for f in feats:
            base = f * len(CLASSES)
            for c in range(len(CLASSES)):
                scores[c] += q[base + c] * scale
        m = max(scores)
        probs = [math.exp(s - m) for s in scores]
        total = sum(probs)
        probs = [p / total for p in probs]
        best = max(range(len(CLASSES)), key=lambda i: probs[i])
        return CLASSES[best], probs[best]

    # float 模型预测（用于一致性对比）
    def predict_float(text: str) -> str:
        feats = features(text, buckets)
        scores = list(bias)
        for f in feats:
            base = f * len(CLASSES)
            for c in range(len(CLASSES)):
                scores[c] += weights[base + c]
        return CLASSES[max(range(len(CLASSES)), key=lambda i: scores[i])]

    report_lines = [f"buckets={buckets}  classes={classes}", f"weight_scale={scale!r}",
                    f"int8_size={len(q)} bytes  base64_size={len(base64.b64encode(bytes((x & 0xFF) for x in q)))} bytes"]
    rows = []
    for path in EVAL_PATHS + [BLAME_EVAL_PATH]:
        if not os.path.exists(path):
            continue
        with open(path, encoding="utf-8") as f:
            for line in f:
                line = line.rstrip("\n")
                if not line:
                    continue
                text, label = line.split("\t")
                rows.append((text.strip(), label.strip(), os.path.basename(path)))
    blame_source = os.path.basename(BLAME_EVAL_PATH)
    agree = 0
    correct = 0
    per_file = {}
    for text, label, source in rows:
        fq, _ = predict_quantized(text)
        ff = predict_float(text)
        if fq == ff:
            agree += 1
        if fq == label:
            correct += 1
        bucket = per_file.setdefault(source, [0, 0])
        bucket[1] += 1
        if fq == label:
            bucket[0] += 1
    report_lines.append(f"eval n={len(rows)}  quantized-vs-float 一致率={agree/len(rows):.4f}  "
                        f"quantized accuracy={correct/len(rows):.4f}")
    for source, (hit, total) in sorted(per_file.items()):
        report_lines.append(f"  {source:<24} accuracy={hit/total:.4f}（{hit}/{total}）")

    def class_metrics(subset, predict):
        """逐类 P/R/F1（只统计 gold 或 pred 至少出现过的类别）。"""
        gold = [label for _, label, _ in subset]
        pred = [predict(text)[0] for text, _, _ in subset]
        out = {}
        for c in CLASSES:
            tp = sum(1 for g, p in zip(gold, pred) if g == c and p == c)
            fp = sum(1 for g, p in zip(gold, pred) if g != c and p == c)
            fn = sum(1 for g, p in zip(gold, pred) if g == c and p != c)
            prec = tp / (tp + fp) if tp + fp else 0.0
            rec = tp / (tp + fn) if tp + fn else 0.0
            f1 = 2 * prec * rec / (prec + rec) if prec + rec else 0.0
            if tp + fn:
                out[c] = (prec, rec, f1)
        return out

    base_hard_rows = [r for r in rows if r[2] != blame_source]
    if base_hard_rows:
        report_lines.append(f"逐类（基础+高难度 {len(base_hard_rows)} 条，量化后）：")
        for c, (prec, rec, f1) in class_metrics(base_hard_rows, predict_quantized).items():
            report_lines.append(f"  {c:<9} P={prec:.3f} R={rec:.3f} F1={f1:.3f}")
    blame_rows = [r for r in rows if r[2] == blame_source]
    if blame_rows:
        qm = class_metrics(blame_rows, predict_quantized)
        fm = class_metrics(blame_rows, lambda t: (predict_float(t), 0.0))
        blame_n = sum(1 for _, label, _ in blame_rows if label == "BLAME")
        if "BLAME" in qm:
            qp, qr, qf = qm["BLAME"]
            report_lines.append(
                f"BLAME 专项（n={len(blame_rows)} = BLAME {blame_n} + 易混负例 {len(blame_rows) - blame_n}）："
                f"量化后 P={qp:.3f} R={qr:.3f} F1={qf:.3f}  accuracy={per_file[blame_source][0]/per_file[blame_source][1]:.4f}")
        if "BLAME" in fm:
            fp_, fr_, ff_ = fm["BLAME"]
            report_lines.append(f"  对照 float 模型 BLAME P={fp_:.3f} R={fr_:.3f} F1={ff_:.3f}")
    golden = []
    for text in GOLDEN_HASH_SENTENCES:
        golden.append((text, features(text, buckets)))
    for text in GOLDEN_PREDICT_SENTENCES:
        intent, conf = predict_quantized(text)
        golden.append((text, intent, conf))
    report = "\n".join(report_lines)
    with open(REPORT_PATH, "w", encoding="utf-8") as f:
        f.write(report + "\n")
    print(report)

    # ---- 生成 Kotlin ----
    b64 = base64.b64encode(bytes((x & 0xFF) for x in q)).decode("ascii")
    chunk_size = 8000
    chunks = [b64[i:i + chunk_size] for i in range(0, len(b64), chunk_size)]
    chunk_lines = "\n".join(f'    private const val CHUNK{i} = "{c}"' for i, c in enumerate(chunks))
    chunk_concat = " +\n        ".join(f"CHUNK{i}" for i in range(len(chunks)))
    hash_inputs = ",\n        ".join('"' + s + '"' for s, _ in golden[:len(GOLDEN_HASH_SENTENCES)])
    hash_buckets = ",\n        ".join("intArrayOf(" + ", ".join(str(b) for b in buckets_list) + ")"
                                     for _, buckets_list in golden[:len(GOLDEN_HASH_SENTENCES)])
    pred_entries = ",\n        ".join(
        f'"{s}" to "{i}"'
        for s, i, _ in golden[len(GOLDEN_HASH_SENTENCES):]
    )
    kotlin = f'''package com.mouthpiece.app.domain.intent

import java.util.Base64

/**
 * 离线意图分类模型的量化权重（**由 tools/intent/export_kotlin.py 生成，请勿手改**）。
 *
 * 模型：字符 uni/bi-gram 哈希（{buckets} 桶） + 多项逻辑回归（softmax），权重 int8 量化。
 * 体积：{len(q)} 字节权重（base64 后约 {len(b64)} 字符），无运行时依赖、无 IO。
 *
 * 生成信息：buckets={buckets}，feature-spec 见 [IntentFeatureExtractor] 与 [ModelIntentClassifier]。
 */
internal object IntentModelWeights {{

    /** 模型版本（换模型时同步更新，便于排查线上问题）。 */
    const val VERSION: String = "{model.get("version", "v1")}"

    /** 特征哈希桶数。 */
    const val BUCKETS: Int = {buckets}

    /** 类别数（与 [Intent] ordinal 对齐）。 */
    const val CLASS_COUNT: Int = {len(CLASSES)}

    /** int8 权重还原系数：float_weight ≈ int8_weight * SCALE（Double 保证与训练脚本逐位一致）。 */
    const val SCALE: Double = {scale!r}

    /** 各类别偏置（Double，直接参与打分）。 */
    val BIAS: DoubleArray = doubleArrayOf({", ".join(repr(float(b)) for b in bias)})

    /**
     * 推荐置信度阈值（混合策略 MODEL_FIRST 用）：低于该值回退关键词规则。
     *
     * 训练脚本阈值扫描显示 ≥0.3 时精度不变，这里取 0.30 作为**安全地板**：
     * 对分布外输入（模型不确定）保留规则兜底。
     */
    const val RECOMMENDED_CONFIDENCE_THRESHOLD: Double = {threshold!r}

    private const val CHUNK_SIZE = {chunk_size}
{chunk_lines}

    /** int8 权重（行优先：bucket * CLASS_COUNT + class），首次使用时从 base64 解码。 */
    val WEIGHTS: ByteArray by lazy {{ Base64.getDecoder().decode(WEIGHTS_B64) }}

    private val WEIGHTS_B64: String =
        {chunk_concat}

    // ---- 与训练脚本对齐的 golden 数据（单测用，防止哈希实现漂移） ----

    /** 固定句子的特征桶号（与训练脚本 features() 完全一致）。 */
    val GOLDEN_HASH_SENTENCES: Array<String> = arrayOf(
        {hash_inputs}
    )

    /** 上述句子对应的桶号列表（升序、去重）。 */
    val GOLDEN_HASH_BUCKETS: Array<IntArray> = arrayOf(
        {hash_buckets}
    )

    /** 固定句子的期望分类（量化后模型）。 */
    val GOLDEN_PREDICTIONS: Map<String, String> = mapOf(
        {pred_entries}
    )
}}
'''
    os.makedirs(os.path.dirname(OUT_PATH), exist_ok=True)
    with open(OUT_PATH, "w", encoding="utf-8") as f:
        f.write(kotlin)
    print(f"\n已写出 {OUT_PATH}")


if __name__ == "__main__":
    main()
