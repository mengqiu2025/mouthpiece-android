#!/usr/bin/env python3
"""语料自检（开发期工具）：格式、条数、重复、跨文件近似重复。

用法：python tools/intent/check_data.py
"""

from __future__ import annotations

import collections
import io
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
CLASSES = ["REQUEST", "INVITE", "QUESTION", "BLAME", "APOLOGY", "FLIRT", "CHAT"]


def load(path):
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


def ngram_sets(text, n=8):
    return {text[i:i + n] for i in range(max(0, len(text) - n + 1))}


def main():
    train = load(os.path.join(HERE, "labels.tsv"))
    eval_rows = load(os.path.join(HERE, "labels-eval.tsv"))
    for name, rows in (("train", train), ("eval", eval_rows)):
        print(f"{name}: {len(rows)} 行  " + "  ".join(
            f"{c}={sum(1 for _, l in rows if l == c)}" for c in CLASSES))
        print(f"  句子去重后 {len(set(t for t, _ in rows))} 条；"
              f"长度 {min(len(t) for t, _ in rows)}–{max(len(t) for t, _ in rows)} 字")
    dup_cross = set(t for t, _ in train) & set(t for t, _ in eval_rows)
    print(f"跨文件完全重复：{len(dup_cross)} 条")
    # 跨文件 8 字 n-gram 重叠（近似重复检测）
    eval_grams = {}
    for text, label in eval_rows:
        for g in ngram_sets(text):
            eval_grams.setdefault(g, []).append(text)
    close = []
    for text, _ in train:
        for g in ngram_sets(text):
            if g in eval_grams:
                close.append((text, g))
                break
    print(f"跨文件共享 8 字片段的训练句：{len(close)}")
    for text, g in close[:5]:
        print(f"  近似样本：{text}  vs 评估集(含「{g}」)")
    for c in CLASSES:
        print(f"  {c:<9} train={sum(1 for _, l in train if l == c):>3}  "
              f"eval={sum(1 for _, l in eval_rows if l == c):>3}")

    check_eval_copy(eval_rows)
    check_feature_consistency(train + eval_rows)


def check_eval_copy(eval_rows):
    """评估集有两份拷贝（tools/ 数据源 + android-project 测试资源），必须逐字节一致。"""
    here = os.path.dirname(os.path.abspath(__file__))
    test_copy = os.path.normpath(os.path.join(
        here, "..", "..", "android-project", "core", "domain", "src", "test",
        "resources", "intent", "labels-eval.tsv",
    ))
    if not os.path.exists(test_copy):
        print(f"[WARN] 测试资源拷贝不存在：{test_copy}")
        return
    with io.open(os.path.join(here, "labels-eval.tsv"), encoding="utf-8") as f:
        source = f.read()
    with io.open(test_copy, encoding="utf-8") as f:
        copy = f.read()
    if source == copy:
        print(f"[OK] 评估集两份拷贝一致（{len(eval_rows)} 条）：{test_copy}")
    else:
        print(f"[FAIL] 评估集两份拷贝不一致！请重新拷贝：cp labels-eval.tsv → {test_copy}")
        print(f"  tools 版本 {len(source)} 字符；测试资源版本 {len(copy)} 字符")


def check_feature_consistency(rows):
    """训练与导出必须用同一套特征：逐句比较 train.features 与 export_kotlin.features。"""
    try:
        import importlib.util
        spec = importlib.util.spec_from_file_location("intent_export", os.path.join(HERE, "export_kotlin.py"))
        export = importlib.util.module_from_spec(spec)
        spec.loader.exec_module(export)
    except Exception as e:  # noqa: BLE001 - 自检脚本，失败直接报原因
        print(f"[WARN] 无法加载 export_kotlin.py 做特征一致性检查：{e}")
        return
    import train
    for text, _ in rows:
        if train.normalize(text) != export.normalize(text):
            print(f"[FAIL] 归一化不一致：{text!r}")
            return
        if train.features(text, 4096) != export.features(text, 4096):
            print(f"[FAIL] 特征哈希不一致：{text!r}")
            return
    print(f"[OK] 训练/导出特征管线一致（{len(rows)} 句，4096 桶）")


if __name__ == "__main__":
    main()
