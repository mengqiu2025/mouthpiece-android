#!/usr/bin/env python3
"""把 tools/intent/intent-hints.tsv 生成 Kotlin 的 IntentHintCatalog（意图化离线话术）。

格式（TSV，无表头）：styleId<TAB>INTENT<TAB>话术1<TAB>话术2
用法：python tools/intent/export_hints.py
产物：android-project/core/domain/src/main/kotlin/com/mouthpiece/app/domain/prompt/IntentHintCatalog.kt
"""

from __future__ import annotations

import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
TSV_PATH = os.path.join(HERE, "intent-hints.tsv")
OUT_PATH = os.path.normpath(os.path.join(
    HERE, "..", "..",
    "android-project", "core", "domain", "src", "main", "kotlin",
    "com", "mouthpiece", "app", "domain", "prompt", "IntentHintCatalog.kt",
))

STYLE_ORDER = [
    "high_eq", "pro", "soft_no", "hard_no", "subtle", "coquettish",
    "aloof", "flirty", "funny", "opener", "classical", "service",
]
INTENT_ORDER = ["REQUEST", "INVITE", "QUESTION", "BLAME", "APOLOGY", "FLIRT"]


def main():
    if not os.path.exists(TSV_PATH):
        sys.exit(f"缺少 {TSV_PATH}")
    data: dict[str, dict[str, list[str]]] = {s: {} for s in STYLE_ORDER}
    with open(TSV_PATH, encoding="utf-8") as f:
        for lineno, line in enumerate(f, 1):
            line = line.rstrip("\n")
            if not line:
                continue
            parts = line.split("\t")
            if len(parts) != 4:
                sys.exit(f"{TSV_PATH}:{lineno} 列数应为 4，实际 {len(parts)}")
            style, intent, a, b = (p.strip() for p in parts)
            if style not in data:
                sys.exit(f"{TSV_PATH}:{lineno} 未知 styleId {style!r}")
            if intent not in INTENT_ORDER:
                sys.exit(f"{TSV_PATH}:{lineno} 未知 INTENT {intent!r}（只允许 {INTENT_ORDER}）")
            if intent in data[style]:
                sys.exit(f"{TSV_PATH}:{lineno} 重复：{style}/{intent}")
            for text in (a, b):
                if not (10 <= len(text) <= 60):
                    sys.exit(f"{TSV_PATH}:{lineno} 话术长度异常（{len(text)} 字）：{text!r}")
            data[style][intent] = [a, b]

    missing = [(s, i) for s in STYLE_ORDER for i in INTENT_ORDER if i not in data[s]]
    if missing:
        sys.exit(f"缺少 {len(missing)} 个组合：{missing[:10]}")

    rows = []
    for style in STYLE_ORDER:
        fields = []
        for intent in INTENT_ORDER:
            a, b = data[style][intent]
            fields.append(
                f'            Intent.{intent} to listOf(\n'
                f'                "{a}",\n'
                f'                "{b}",\n'
                f'            ),'
            )
        rows.append(f'        "{style}" to mapOf(\n' + "\n".join(fields) + "\n        ),")

    kotlin = f'''package com.mouthpiece.app.domain.prompt

import com.mouthpiece.app.domain.intent.Intent

/**
 * 意图化离线话术（**实验层，由 tools/intent/export_hints.py 从 intent-hints.tsv 生成，请勿手改**）。
 *
 * 背景：离线兜底原本只有每种风格的 3 条通用话术，与"对方这句话是什么意图"无关；本表按
 * 「风格 × 意图」给出更贴题的话术（每种组合 2 条，供 `seed` 轮换）。
 *
 * 使用约定（见 [LocalTemplateEngine]）：
 * - 命中本表 → 用本表话术；
 * - 未命中（例如 [Intent.CHAT]，即对方只是闲聊/陈述）→ 回退到 `StylePreset.hints` 的原通用话术。
 *
 * 因此本表**不影响** CHAT 场景的既有文案；话术里的 `{{他}}` 占位符由引擎替换为人设称呼。
 */
object IntentHintCatalog {{

    /**
     * 取某风格在指定意图下的离线话术；没有收录时返回 `null`（调用方回退通用话术）。
     */
    fun hints(styleId: String, intent: Intent): List<String>? = DATA[styleId]?.get(intent)

    /** 收录的组合数（12 风格 × 6 意图 = 72）。 */
    val combinationCount: Int get() = DATA.size * {len(INTENT_ORDER)}

    private val DATA: Map<String, Map<Intent, List<String>>> = mapOf(
{chr(10).join(rows)}
    )
}}
'''
    os.makedirs(os.path.dirname(OUT_PATH), exist_ok=True)
    with open(OUT_PATH, "w", encoding="utf-8") as f:
        f.write(kotlin)
    print(f"已写出 {OUT_PATH}")
    print(f"组合数={len(STYLE_ORDER) * len(INTENT_ORDER)}（{len(STYLE_ORDER)} 风格 × {len(INTENT_ORDER)} 意图）")


if __name__ == "__main__":
    main()
