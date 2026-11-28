# tools/intent —— 离线意图分类模型的训练与导出（开发期工具）

> 这些脚本**不参与 APK 构建**，只在开发机上跑；产物 `IntentModelWeights.kt` 与
> `IntentHintCatalog.kt` 才会入库并被 `:core:domain` 编译。
> 运行时**零网络、零 IO、零第三方依赖**：模型权重以 int8 + base64 内嵌在 Kotlin 常量里。

## 它是干什么的

嘴替的离线兜底（没配 API Key / AI 调用失败）原来是「每风格 3 条通用话术」，与对方说了什么无关。
这里训练一个 **7 类意图分类器**（`REQUEST / INVITE / QUESTION / BLAME / APOLOGY / FLIRT / CHAT`），
让离线回复按「风格 × 意图」选话术：

- 规则优先（默认）：`RuleIntentClassifier`（原关键词规则，确定性、零成本）命中即返回；
- 只有规则落到 `CHAT`（没有任何关键词信号）时，才用内置小模型补判（≤3 字残差要求置信度 ≥0.60）；
- 非 `CHAT` 意图 → `IntentHintCatalog` 的意图化话术；`CHAT` → 原通用话术（既有文案不变）。

## 文件

| 文件 | 作用 |
| --- | --- |
| `labels.tsv` | 训练语料，`句子<TAB>标签`，每类约 120 条（人工/构造，开发期数据） |
| `labels-eval.tsv` | 评估语料，每类约 25 条，与训练集互斥；**同时是单测门禁的数据源** |
| `label-guide.md` | 标签定义与边界规则（标注前必读） |
| `train.py` | 特征（归一化 + 字符 uni/bi-gram 哈希）+ 多项逻辑回归 + 规则基线对比 + 5 折 CV |
| `export_kotlin.py` | 权重 int8 量化 → 生成 `IntentModelWeights.kt`（含 golden 数据）+ 量化一致性报告 |
| `intent-hints.tsv` | 「风格 × 意图」离线话术，`styleId<TAB>INTENT<TAB>话术1<TAB>话术2` |
| `export_hints.py` | 由 `intent-hints.tsv` 生成 `IntentHintCatalog.kt` |
| `model.json` | 训练产物（float 权重 + 指标），用于复现/审计 |
| `model-quantized-report.txt` | 量化后与 float 模型的一致性、逐类召回 |
| `check_data.py` | 语料自检：格式、条数、跨文件重复/近似重复 |
| `predict.py` | 调试 CLI：逐句查看 规则 / 模型 / 混合 判断（Windows 可用 `--file` 传 UTF-8 文件） |

## 当前实测（详见 docs/08）

- 训练 840 条 / 评估 175 条（7 类）；5 折 CV macro-F1 = 0.7646；
- 评估集：规则基线 macro-F1 **0.4124** → 模型 **0.8283**（quantized 与 float 一致率 100%）；
- 默认混合策略（规则优先 + 模型补残差 + ≤3 字短文本守卫）评估集 macro-F1 **0.7932**；模型优先策略 0.8283（保留可切换，但会改变部分规则命中结果）；
- APK 影响：release **+16 KB（1.31 → 1.32 MB，+1.2%）**。

## 复现步骤

```bash
cd <repo>
python tools/intent/train.py --search      # 训练 + 5 折 CV + 评估集对比（纯 stdlib，无需 numpy）
python tools/intent/export_kotlin.py       # 生成 IntentModelWeights.kt（int8 + golden）
python tools/intent/export_hints.py        # 生成 IntentHintCatalog.kt
cd android-project && ./gradlew :core:domain:test
```

## 关键约束（改模型/改特征时必读）

1. **特征哈希必须 Python 与 Kotlin 逐位一致**：`IntentFeatureExtractor` 与 `train.py` 的
   归一化规则、哈希常数、截断长度（512 UTF-16 code unit）一一对应。改任何一边都要同步另一边，
   `ModelIntentClassifierTest` 会用 `IntentModelWeights.GOLDEN_HASH_*` 校验。
2. **类别顺序 = Kotlin `Intent` 枚举 ordinal**：`REQUEST=0 … CHAT=6`，不能改顺序（影响离线话术轮换）。
3. **发布门槛**（`IntentEvaluationTest`）：模型 macro-F1 ≥ 0.75 且比规则基线高 ≥ 0.03；
   不达标就回滚，不要放宽门槛。
4. **隐私**：训练语料只放人工构造/合成数据，不得把用户真实输入入库或上传；运行时不会读语料、不联网。
5. **评估集有两份**：`labels-eval.tsv` 是数据源；`android-project/core/domain/src/test/resources/intent/labels-eval.tsv` 是 CI 门禁用的拷贝。**改动评估集后必须同步拷贝**，否则门禁和实测数字会对不上。
6. **包体**：权重 int8 后约 28 KB（base64 约 38 KB，buckets=4096）；如果换更大模型要重新评估 APK 体积
   （当前 release 1.32 MB，模型带来约 +16 KB）。

## 换模型流程

1. 改 `labels.tsv` / 特征参数 → `python tools/intent/train.py --search`；
2. 看 `model.json` 里 `cv_macro_f1` 与终端的评估集报告；
3. `python tools/intent/export_kotlin.py`（同时更新 golden 数据与 `VERSION`）；
4. `./gradlew :core:domain:test`（含评估集门禁）；
5. 模拟器/真机回归：离线生成、换一批、人设替换，确认没有文案/行为回归。
