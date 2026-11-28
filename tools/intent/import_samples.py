#!/usr/bin/env python3
"""导入作者本地的真实聊天语料：脱敏 → 去重 → 校验 → 生成可合并的 TSV。

**隐私边界（重要）**
- 本脚本只在**本地**运行，输入文件由作者自己提供、自己脱敏；脚本不做任何网络请求。
- 推理运行时不会读取/上传用户输入（模型权重内嵌，见 docs/08）。
- 真正入库的语料必须来自作者主动导入并确认过；不要提交来源不明的聊天记录。

用法：
    # 1) 文本文件（一行一句，无标签）：统一标签
    python tools/intent/import_samples.py --input raw.txt --label BLAME --out imported.tsv

    # 2) TSV（text<TAB>label）：逐行标签
    python tools/intent/import_samples.py --input raw.tsv --out imported.tsv

    # 3) 预览（不写文件）
    python tools/intent/import_samples.py --input raw.txt --label FLIRT --dry-run

    # 4) 直接追加到训练扩充集（先备份原文件）
    python tools/intent/import_samples.py --input raw.tsv --append

脱敏规则（保守、可解释，无法自动识别的内容会在报告里提示人工处理）：
- 手机号 / 座机 / 长数字串（>=6 位数字）→ `<数字>`
- URL / 邮箱 → `<链接>`
- @用户名 → `<用户>`
- 连续空白压缩；去掉控制字符与零宽字符
- 提示：人名、公司名、地址、项目代号无法可靠自动识别，导入前请人工替换为「老板/同事/他」等。
"""

from __future__ import annotations

import argparse
import io
import os
import re
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
CLASSES = ["REQUEST", "INVITE", "QUESTION", "BLAME", "APOLOGY", "FLIRT", "CHAT"]
TRAIN_EXTRA = os.path.join(HERE, "labels-extra.tsv")

# 脱敏正则（顺序敏感：先长模式再短模式）
PHONE_RE = re.compile(r"(?<!\d)(?:\+?86[- ]?)?1[3-9]\d{9}(?!\d)")
LONG_NUMBER_RE = re.compile(r"\d{6,}")
URL_RE = re.compile(r"(?:https?://|www\.)[^\s]+", re.IGNORECASE)
EMAIL_RE = re.compile(r"[\w.+-]+@[\w-]+\.[\w.]+")
AT_USER_RE = re.compile(r"@([\w\u4e00-\u9fff-]{1,20})")
CONTROL_RE = re.compile(r"[\x00-\x08\x0b-\x1f\x7f\u200b-\u200f\u202a-\u202e]")
WHITESPACE_RE = re.compile(r"\s+")

PII_SCAN = [(PHONE_RE, "<数字>"), (LONG_NUMBER_RE, "<数字>"), (URL_RE, "<链接>"),
            (EMAIL_RE, "<链接>"), (AT_USER_RE, "<用户>")]


def desensitize(text: str) -> str:
    for pattern, placeholder in PII_SCAN:
        text = pattern.sub(placeholder, text)
    text = CONTROL_RE.sub("", text)
    text = WHITESPACE_RE.sub(" ", text).strip()
    return text


def load_existing_texts() -> set[str]:
    texts: set[str] = set()
    for name in ("labels.tsv", "labels-extra.tsv", "labels-eval.tsv", "labels-eval-hard.tsv"):
        path = os.path.join(HERE, name)
        if not os.path.exists(path):
            continue
        with io.open(path, encoding="utf-8") as f:
            for line in f:
                line = line.strip()
                if not line:
                    continue
                texts.add(line.split("\t")[0].strip())
    return texts


def read_input(path: str, default_label: str | None):
    """返回 [(raw_text, label)]；支持无标签纯文本与 text<TAB>label 两种输入。"""
    rows = []
    with io.open(path, encoding="utf-8", errors="replace") as f:
        for lineno, line in enumerate(f, 1):
            line = line.rstrip("\n")
            if not line.strip():
                continue
            if "\t" in line:
                parts = line.split("\t")
                if len(parts) != 2:
                    sys.exit(f"{path}:{lineno} 期望 text<TAB>label，实际 {len(parts)} 列")
                text, label = parts[0].strip(), parts[1].strip().upper()
            else:
                if not default_label:
                    sys.exit(f"{path}:{lineno} 无标签输入必须提供 --label")
                text, label = line.strip(), default_label
            if label not in CLASSES:
                sys.exit(f"{path}:{lineno} 未知标签 {label!r}")
            rows.append((text, label))
    return rows


def main() -> int:
    ap = argparse.ArgumentParser(description="本地真实语料脱敏/校验/导入")
    ap.add_argument("--input", required=True, help="输入文件（UTF-8，一行一句或 text<TAB>label）")
    ap.add_argument("--label", help="无标签输入时的统一标签")
    ap.add_argument("--out", help="输出 TSV 路径（默认打印到 stdout）")
    ap.add_argument("--append", action="store_true", help="追加到 labels-extra.tsv（先备份）")
    ap.add_argument("--max-len", type=int, default=120, help="超长句丢弃阈值（默认 120 字）")
    ap.add_argument("--dry-run", action="store_true", help="只报告，不写文件")
    args = ap.parse_args()
    if args.label:
        args.label = args.label.upper()
        if args.label not in CLASSES:
            sys.exit(f"--label 必须是 {CLASSES} 之一")

    raw_rows = read_input(args.input, args.label)
    existing = load_existing_texts()
    seen: set[str] = set()
    kept, dropped = [], {"重复": 0, "过长": 0, "过短": 0}
    for raw, label in raw_rows:
        text = desensitize(raw)
        if not text:
            dropped["过短"] += 1
            continue
        if len(text) > args.max_len:
            dropped["过长"] += 1
            continue
        if text in existing or text in seen:
            dropped["重复"] += 1
            continue
        seen.add(text)
        kept.append((text, label))

    print("== 导入报告 ==")
    print(f"输入 {len(raw_rows)} 行；保留 {len(kept)} 行；丢弃：{dropped}")
    for c in CLASSES:
        n = sum(1 for _, l in kept if l == c)
        if n:
            print(f"  {c:<9} {n}")
    samples = kept[:3]
    if samples:
        print("样例（已脱敏）：")
        for text, label in samples:
            print(f"  [{label}] {text}")
    print("提醒：人名/公司名/地址/项目代号无法自动识别，请确认已人工替换；"
          "含这些内容的句子不要直接入库。")

    content = "\n".join(f"{text}\t{label}" for text, label in kept) + ("\n" if kept else "")
    if args.dry_run:
        print("（dry-run：未写文件）")
        return 0
    if args.append:
        if not kept:
            print("没有可追加样本")
            return 0
        backup = TRAIN_EXTRA + ".bak"
        if os.path.exists(TRAIN_EXTRA):
            with io.open(TRAIN_EXTRA, encoding="utf-8") as f:
                old = f.read()
            with io.open(backup, "w", encoding="utf-8") as f:
                f.write(old)
            with io.open(TRAIN_EXTRA, "a", encoding="utf-8") as f:
                if old and not old.endswith("\n"):
                    f.write("\n")
                f.write(content)
            print(f"已追加到 {TRAIN_EXTRA}（备份 {backup}）；请运行 check_data.py + train.py 验证")
        else:
            with io.open(TRAIN_EXTRA, "w", encoding="utf-8") as f:
                f.write(content)
            print(f"已创建 {TRAIN_EXTRA}")
        return 0
    if args.out:
        with io.open(args.out, "w", encoding="utf-8") as f:
            f.write(content)
        print(f"已写出 {args.out}")
    else:
        sys.stdout.write(content)
    return 0


if __name__ == "__main__":
    sys.exit(main())
