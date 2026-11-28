#!/usr/bin/env python3
"""命令行查看某句话的意图判断（开发期调试工具）。

用法：
    python tools/intent/predict.py 你怎么看这件事 帮我改一下这个方案
    python tools/intent/predict.py                 # 交互式，每行一句，空行退出

输出：规则判断 / 模型判断（置信度）/ 混合默认策略判断，以及最终会用到哪条离线话术
（需要 `intent-hints.tsv` 与 `StyleCatalog` 的 styleId 存在；这里只打印意图）。
"""

from __future__ import annotations

import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)

import train  # noqa: E402  （复用同一套特征/归一化/规则，保证与训练一致）


def main() -> int:
    if not os.path.exists(train.MODEL_PATH):
        print("缺少 tools/intent/model.json，请先运行 python tools/intent/train.py")
        return 1
    import json

    with open(train.MODEL_PATH, encoding="utf-8") as f:
        payload = json.load(f)
    model = train.SoftmaxRegression(payload["buckets"])
    model.w = payload["weights"]
    model.b = payload["bias"]

    threshold = float(payload.get("hybrid_suggestion", {}).get("threshold", 0.30))
    texts = sys.argv[1:]
    # Windows 控制台编码不可靠：支持从 UTF-8 文件批量读取
    if texts and texts[0] == "--file":
        with open(texts[1], encoding="utf-8") as f:
            texts = [line.strip() for line in f if line.strip()]
    if not texts:
        print("交互模式：每行一句，空行退出")
        for line in sys.stdin:
            line = line.strip()
            if not line:
                break
            texts.append(line)
    for text in texts:
        rule = train.rule_classify(text)
        intent, confidence = model.predict(text)
        # 默认策略：规则命中即用规则；只有规则落 CHAT 才用模型残差（短文本要求更高置信度）\n        if rule != "CHAT":\n            final, note = rule, "规则优先"\n        elif confidence >= (0.60 if len(text.strip()) <= 3 else threshold):\n            final, note = intent, "模型补残差"\n        else:\n            final, note = "CHAT", "低置信回退"
        print(f"{text}")
        print(f"  规则={rule:<9} 模型={intent:<9} 置信度={confidence:.3f}  默认混合= {final}（{note}）")
    return 0


if __name__ == "__main__":
    sys.exit(main())
