# tools/intent —— 离线意图分类模型的训练与导出（开发期工具）

> 这些脚本**不参与 APK 构建**，只在开发机上跑；产物 `IntentModelWeights.kt` 与
> `IntentHintCatalog.kt` 才会入库并被 `:core:domain` 编译。
> 运行时**零网络、零 IO、零第三方依赖**：模型权重以 int8 + base64 内嵌在 Kotlin 常量里。

## 它是干什么的

嘴替的离线兜底（没配 API Key / AI 调用失败）原来是「每风格 3 条通用话术」，与对方说了什么无关。
这里训练一个 **7 类意图分类器**（`REQUEST / INVITE / QUESTION / BLAME / APOLOGY / FLIRT / CHAT`），
让离线回复按「风格 × 意图」选话术：

- 默认「模型优先」：内置小模型（字符 n-gram + int8 线性分类器）判断，置信度不足（<0.30；≤3 字极短文本 <0.50）时回退 `RuleIntentClassifier`（原关键词规则，确定性、零成本）；
- 规则优先残差（`RULES_FIRST_RESIDUAL`）保留为回滚策略；
- 非 `CHAT` 意图 → `IntentHintCatalog` 的意图化话术；`CHAT` → 原通用话术（既有文案不变）。

## 文件

| 文件 | 作用 |
| --- | --- |
| `labels.tsv` | 基础训练语料，`句子<TAB>标签`，每类约 120 条（人工构造，开发期数据） |
| `labels-extra.tsv` | 扩充训练语料（反讽/超短句/真实语境，由 `intent-corpus-hard` 生成；`import_samples.py` 也可追加） |
| `labels-blame.tsv` | **BLAME 专项扩充语料**：180 条 BLAME（阴阳怪气/反讽、指责抱怨、甩锅、催责、质疑能力、翻旧账、职场问责、情侣指责、家人唠叨）+ 36 条易混负例（看似指责实为 CHAT/REQUEST/QUESTION） |
| `labels-blame-guard.tsv` | **保护性易混负例** 56 条（语气相近但非指责的 FLIRT/APOLOGY/INVITE/CHAT/REQUEST/QUESTION），防止 BLAME 扩充后把亲密/认错/提问误判成指责 |
| `labels-eval.tsv` | 基础评估语料，每类约 25 条，与训练集互斥；**同时是单测门禁的数据源** |
| `labels-eval-hard.tsv` | 高难度评估语料（反讽/短句，每类约 15 条，独立撰写）；单测单独设门槛 |
| `labels-eval-blame.tsv` | **BLAME 专项留出评估集**：60 条 BLAME + 20 条易混负例（独立撰写、与训练集不重复、无 8 字片段重叠）；单测单独设门槛 |
| `label-guide.md` | 标签定义与边界规则（标注前必读） |
| `label-guide-hard-cases.md` | 反讽/超短句专项判定规则（V2 扩充语料） |
| `train.py` | 特征（归一化 + 字符 uni/bi-gram 哈希）+ 多项逻辑回归 + 规则基线对比 + 5 折 CV + 基础/高难度/合并/BLAME 专项评估 |
| `export_kotlin.py` | 权重 int8 量化 → 生成 `IntentModelWeights.kt`（含 golden 数据）+ 量化一致性报告 |
| `intent-hints.tsv` | 「风格 × 意图」离线话术，`styleId<TAB>INTENT<TAB>话术1<TAB>话术2` |
| `export_hints.py` | 由 `intent-hints.tsv` 生成 `IntentHintCatalog.kt` |
| `model.json` | 训练产物（float 权重 + 指标），用于复现/审计 |
| `model-quantized-report.txt` | 量化后与 float 模型的一致性、逐类召回 |
| `check_data.py` | 语料自检：格式、条数、跨文件重复/近似重复、PII 扫描、双拷贝一致性（3 份评估集）、特征管线一致性 |
| `import_samples.py` | **作者本地真实语料导入**：脱敏（手机号/URL/邮箱/@用户/长数字）→ 去重 → 校验 → 生成 TSV 或追加到 `labels-extra.tsv`；只在本地运行、不联网 |
| `predict.py` | 调试 CLI：逐句查看 规则 / 模型 / 混合 判断（Windows 可用 `--file` 传 UTF-8 文件） |

## 当前实测（详见 docs/08）

- 语料：训练 **1462** 条（840 基础 + 350 反讽/超短句扩充 + 216 BLAME 专项 + 56 保护性负例）；
  评估 **280** 条（175 基础 + 105 高难度）+ **80** 条 BLAME 专项留出集；5 折 CV macro-F1 **0.7944**；
- 评估集合并指标（float 模型）：规则 **0.3867** → 模型 **0.8379**（基础 0.8521 / 高难度 0.8128）；模型优先混合 **0.8348**、规则优先残差 **0.7995**；
- BLAME 类：合并集 F1 **0.6753 → 0.7805**（P 0.762 / R 0.800）；专项留出集 F1 **0.9391**（P 0.982 / R 0.900，易混负例误判 1/20）；
- Kotlin 量化后（CI 实测）：合并 **0.8379**、高难度 **0.8128**、BLAME 合并 **0.7805**、BLAME 专项 **0.9391**；量化与 float 预测一致率 **100%（360/360）**；
- 体积不变：**28,672 B int8 权重（base64 38,232 字符）**，桶数仍 4096（`--search` 对 8192 桶只多 0.0024 CV，为控制包体保留 4096）；
- APK 影响：release **+20 KB（1.32 → 1.34 MB）**；推理微秒级、无 IO、不占冷启动。

## 复现步骤

```bash
cd <repo>
python tools/intent/check_data.py          # 语料自检 + PII + 双拷贝/特征一致性
python tools/intent/train.py --search      # 训练 + 5 折 CV + 基础/高难度/合并评估（纯 stdlib）
python tools/intent/export_kotlin.py       # 生成 IntentModelWeights.kt（int8 + golden）
python tools/intent/export_hints.py        # 生成 IntentHintCatalog.kt
cd android-project && ./gradlew :core:domain:test
```

## 关键约束（改模型/改特征时必读）

1. **特征哈希必须 Python 与 Kotlin 逐位一致**：`IntentFeatureExtractor` 与 `train.py` 的
   归一化规则、哈希常数、截断长度（512 UTF-16 code unit）一一对应。改任何一边都要同步另一边，
   `ModelIntentClassifierTest` 会用 `IntentModelWeights.GOLDEN_HASH_*` 校验。
2. **类别顺序 = Kotlin `Intent` 枚举 ordinal**：`REQUEST=0 … CHAT=6`，不能改顺序（影响离线话术轮换）。
3. **发布门槛**（`IntentEvaluationTest`）：合并集模型 macro-F1 ≥ 0.80 且比规则基线高 ≥ 0.03；
   高难度集 ≥ 0.70；**BLAME 专项**：合并集 BLAME 单类 F1 ≥ 0.74、专项留出集 F1 ≥ 0.85 且易混负例误判率 ≤ 20%；
   不达标就回滚，不要放宽门槛。
4. **隐私**：训练语料只放人工构造/合成数据，不得把用户真实输入入库或上传；运行时不会读语料、不联网。
5. **评估集有三份**：`labels-eval.tsv` / `labels-eval-hard.tsv` / `labels-eval-blame.tsv` 是数据源；
   `android-project/core/domain/src/test/resources/intent/` 下是 CI 门禁用的拷贝。
   **改动评估集后必须同步拷贝**（`check_data.py` 会逐字节校验，不一致直接失败）。
6. **包体**：权重 int8 后约 28 KB（base64 约 38 KB，buckets=4096）；`train.py --search` 带「体积守卫」——
  只有更大桶数的 5 折 CV 增益在 0.015 以内时保留更小桶数，避免为极小波动让内嵌权重翻倍。
   如果换更大模型要重新评估 APK 体积（当前 release 1.34 MB，模型与推荐 UI 带来约 +20 KB）。

## 换模型流程

1. 改 `labels.tsv` / 特征参数 → `python tools/intent/train.py --search`；
2. 看 `model.json` 里 `cv_macro_f1` 与终端的评估集报告；
3. `python tools/intent/export_kotlin.py`（同时更新 golden 数据与 `VERSION`）；
4. `./gradlew :core:domain:test`（含评估集门禁）；
5. 模拟器/真机回归：离线生成、换一批、人设替换，确认没有文案/行为回归。
