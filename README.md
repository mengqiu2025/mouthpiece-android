# 嘴替 · Mouthpiece

> 不知道怎么回消息？粘过来，三秒给你几个版本。

[![CI](https://github.com/mengqiu2025/mouthpiece-android/actions/workflows/ci.yml/badge.svg)](https://github.com/mengqiu2025/mouthpiece-android/actions/workflows/ci.yml)
![Kotlin](https://img.shields.io/badge/Kotlin-2.1.20-7F52FF?logo=kotlin&logoColor=white)
![Compose](https://img.shields.io/badge/Jetpack%20Compose-1.8.0-4285F4?logo=jetpackcompose&logoColor=white)
![minSdk](https://img.shields.io/badge/minSdk-26-brightgreen)

「嘴替」是一个**不内置 Key、不联网也能回话**的 Android 消息回复助手：把对方发来的话粘进来，选沟通目的和风格，App 用你自己的 OpenAI 兼容接口生成几条可以直接发送的回复；没有网络或没配 Key 时，自动退化为本地离线模板，并按**对方的意图、你的目的与沟通策略**挑更贴题的话术。

Android · Kotlin + Jetpack Compose · 单 Activity · 无账号 / 无广告 / 无遥测

**当前状态**：v0.3.0（versionCode 9）· Android 8.0+ · 2026-12-26 UI v8.2（Lens · 目标与策略 · 水滴目标切换，见 [DESIGN.md](DESIGN.md)）

📦 **安装包下载**：[Releases · v0.3.0](https://github.com/mengqiu2025/mouthpiece-android/releases/latest)（release 签名版，约 1.45 MB；原始 v0.1.4 用户需先卸载再装）

| 生成页：沟通目的 + AI 建议 + 风格摘要 | 结果页：三套策略，稳妥得体推荐 | 历史页：搜索 / 收藏 / 复制 |
| :---: | :---: | :---: |
| <img src="docs/images/screen-home.jpg" width="250" alt="生成页" /> | <img src="docs/images/screen-result.jpg" width="250" alt="结果页" /> | <img src="docs/images/screen-history.jpg" width="250" alt="历史页" /> |

<sub>截图来自 Xiaomi 14 真机（Android 17 / HyperOS）；首页为示例填入后的离线 AI 建议状态，结果 / 历史为同一真机数据。</sub>

---

## 目录

- [功能](#功能)
- [快速开始](#快速开始)
- [项目结构](#项目结构)
- [架构与模块](#架构与模块)
- [离线意图分类](#离线意图分类)
- [测试与验证](#测试与验证)
- [隐私与数据](#隐私与数据)
- [已知限制](#已知限制)
- [文档索引](#文档索引)
- [背景：v0.1.4 恢复与重建](#背景v014-恢复与重建)
- [许可](#许可)

## 功能

### 回复生成

- 粘贴对方的话（可选补充要求），先选**沟通目的**（礼貌拒绝 / 解释情况 / 缓和关系 / 表达不满 / 争取时间 / 推进沟通，AI 按对方意图建议、可手动改）；再从 **12 种风格**（四大类：职场沟通 / 亲密关系 / 日常社交 / 个性表达）里挑最多 5 种，并调节 1–5 档表达强度、联系人与补充要求。
- 配置了 AI 服务时走 OpenAI 兼容的 `/chat/completions`；未配置、网络失败、服务异常时自动回退**离线模板**，并在页面顶部明确提示当前模式。回复支持复制、换一批、单条重新生成。
- 安全过滤（输入违规词 + 输出黑名单 + 否定前缀白名单）、40 秒超时预算与两类自动重试（服务端不支持 `reasoning_effort` 参数 / 输出被 `max_tokens` 截断）、回复 LRU 缓存；分享卡片可开关水印。

### 离线意图分类（2026-11-29 模型迭代）

- 离线兜底不再只从「每种风格的 3 条通用话术」里挑，而是先判断对方这句话属于 **7 类意图**之一（请求 / 邀约 / 疑问 / 指责 / 道歉 / 暧昧 / 闲聊），再按「风格 × 意图」选择话术（12 风格 × 6 意图 × 2 条）。
- 判断方式是**关键词规则 + 内嵌 int8 小模型**的混合分类器：字符 n-gram 哈希 + 多项逻辑回归，权重 28 KB 内嵌 dex，纯 Kotlin 推理，**无新依赖、无 IO、不占启动**。
- 生成页输入后显示「意图 · 指责」标签，并按意图**推荐最多 2 个风格**（如指责 → 绵里藏针，请求 → 温柔拒绝），点一下即可加入横向对比；闲聊不打扰。详见 [docs/08](docs/08-离线意图分类与意图话术.md)。
- **2026-11-29 迭代**：新增 BLAME（指责）专项脱敏语料与保护性负例，BLAME 单类 F1 **0.675 → 0.780**；合并评估集 macro-F1 **0.8090 → 0.8379**，模型体积不变。规则分类器与聊天通用话术均未改。

### 历史、推送与设置

- 历史自动保存（上限 500 条），支持搜索、只看收藏、复制、再次生成同款、单条删除 / 清空全部；**无痕模式**下不写入历史。
- 每日推送一条沟通话术（WorkManager），另有「断签提醒」；通知权限、推送时间可配置。
- 免费额度 **10 次/天**（跨天自动重置），本地 Pro 开关解除限制（**支付逻辑未实现**）。
- 系统分享 / 选中文本菜单可直接把外部文字灌进输入框；个性化联系人档案（人设，原「对象」）可按联系人保存。
- **版本更新提醒（2026-11-29）**：启动时自动检查 GitHub 上的新版本（可在「设置 → 关于」关闭），发现有更新时弹窗提示「立即更新 / 以后再说」；选择跳过只对**当前版本**生效，下个版本发布时会再次提示。

### 界面与视觉（2026-12-26 UI v8.2：Lens v8 · 目标与策略）

- 保留 v6/v7 的「**一个焦点 · Lens**」玻璃、渐变与透镜；v8 来自手机端 ChatGPT / Claude / Gemini 的评审 + 用户确认的 **A + B + C1**。
- **首页先问目的**：输入卡 → 空输入示例 →「你希望怎么回应？」6 个目标（**固定 3 列 × 2 行、等高**，AI 按意图自动建议、可改）→
  **风格摘要 + 更多** 两个入口（如「风格 / 高情商 +2」「更多 / 刚刚好」）。原来的 5 个平级 Tone chip 已移除。
- **风格 Sheet**：先选四大类（职场沟通 / 亲密关系 / 日常社交 / 个性表达）→ 该组 3 个风格；已选有 ✓ + 浅橙底 + 边框 + 加粗；
  副标题写清「已选 3/5 · 将生成 3 条」；200% 字体自动退两列。空输入才显示示例，填入后收起。
- **结果按三套沟通策略**：「稳妥得体 / 自然直接 / 温和坚定」+ 风格名；推荐位由规则选出（优先稳妥得体、其次温和坚定，
  不把玩笑/自然直接放进推荐）；无合规推荐时不再硬贴「推荐」。默认三种核心风格在选定目的后使用「目的 × 策略」离线话术。
- **信任与一致性**：额度统一为「剩余」口径；`对象` → `联系人`；意图「采用」→「用此风格」；「换一批」显示次数（会员不限次）；
  `ink3` 提到可读对比度；历史加复制、再用一次有「已回填」反馈、清空移到列表末尾；「模拟会员状态」仅在 Debug 的「开发者」组出现。
- **玻璃底栏**仍是浮层，导航局部约 85% 磨砂 + 列表底部 168dp 渐隐；大字号下导航标签封顶 1.2×，保证 360dp + 2.0× 字体可用。
- **v8.1 玻璃修复（2026-12-26 晚）**：移除半透明玻璃卡上的 Android elevation 阴影（它会在盒内透出矩形浅带），
  盒内厚度改由 face/shade 渐变 + 边缘光承担；首页设置条真机同区域亮度差均值 28.48→1.46 / 765。详见 [修复记录](deliverables/ui-v8/glass-fix/README.md)。
- **v8.2 目标网格 / 水滴切换 / 居中文字**：6 个目标格固定 3×2、等高 48dp，选中只换底色 / 边框 / 对勾，不改任何格子位置；
  切换任意目标时水头带一条收腰水丝从旧格滑向新格，断开后变成小水滴淡出（460ms，纯 Canvas，无新依赖）。
  生成页大标题、输入卡字段标签、示例、目标标题与「AI 建议」上下居中；输入正文仍左对齐。证据见 [目标网格记录](deliverables/ui-v8/goal-grid/README.md)。
- 完整设计契约见 [DESIGN.md](DESIGN.md)；逐屏截图与验证见 `deliverables/ui-v8/android/`；v7 的旧截图在 `deliverables/ui-v7/android/`。

### UI/UX 方向探索 v7（设计稿 + D6 已落地）

- 六个可交互 HTML 原型：**对话台**、**舞台**、**便签**、**一句话**、**一览 / Bento**、**透镜 v7**（D6）。
- 总览、对照表与 Obsidian 校准：`deliverables/ui-v7/index.html`、`OBSIDIAN-NOTES.md`；
  六个方向自测与风险见各 `brief.md`。**本版把推荐方向 D6「透镜 v7」落到了 Compose**（见上）。

## 快速开始

### 环境要求

| 项 | 版本 |
| --- | --- |
| JDK | 17 |
| Android SDK | `platforms;android-36`、`build-tools;35.0.0` + `36.0.0` |
| Gradle | 8.14.3（仓库自带 Wrapper，无需另装） |
| 设备 | Android 8.0（API 26）及以上 |

`android-project/local.properties` 不入库，需要指向本机 SDK（`sdk.dir=...`，Android Studio 会自动生成）；`gradle/wrapper/gradle-wrapper.jar` 已随仓库提交。

### 命令行构建

```bash
cd android-project

# core 单测 + debug APK（= CI 门禁）
./gradlew :core:model:test :core:domain:test :core:data:test :app:assembleDebug

# app 单测 + Android Lint
./gradlew :app:testDebugUnitTest :app:lintDebug

# release（未配置签名时产出未签名包 app-release-unsigned.apk）
./gradlew :app:assembleRelease
```

Windows 用 `gradlew.bat`；也可以用脚本一键执行：

```bash
bash scripts/check.sh                 # 等价 CI：core 单测 + :app assembleDebug
bash scripts/check.sh --app-tests     # 追加 app 单测
bash scripts/check.sh --lint          # 追加上 Android Lint
bash scripts/build.sh                 # 构建 debug APK
```

脚本会自动探测 `JAVA_HOME` / `ANDROID_HOME`（本机工具链路径按需 `export`），详见 [scripts/README.md](scripts/README.md)。

### 运行

1. 安装 APK：可从 [Releases](https://github.com/mengqiu2025/mouthpiece-android/releases/latest) 下载签名版，或本地构建后安装 `android-project/app/build/outputs/apk/debug/app-debug.apk` / `app-release.apk`；
2. 不配置也能用（离线模板）；要启用 AI，进入「设置 → AI 服务」，填接口地址（到 `/v1` 为止）、API Key、模型名；
3. 回到「生成」页粘贴对方的话即可。App **不内置任何 Key**；除非你在设置里配置了 AI 接口，否则输入不会离开设备。

### 离线意图模型工具链（开发期，非 APK 构建依赖）

```bash
python tools/intent/check_data.py        # 语料自检：PII / 重复 / 双拷贝 / 特征一致性
python tools/intent/train.py --search    # 训练 + 5 折 CV + 评估（纯标准库）
python tools/intent/export_kotlin.py     # 生成 :core:domain/intent/IntentModelWeights.kt
python tools/intent/export_hints.py      # 生成 :core:domain/prompt/IntentHintCatalog.kt
python tools/intent/predict.py "呵呵"     # 单句调试：规则 / 模型 / 默认混合策略
```

改语料或特征后必须重新训练并导出（CI 里的 `IntentEvaluationTest` 会卡模型质量门禁），流程见 [tools/intent/README.md](tools/intent/README.md)。

## 项目结构

```
.
├── android-project/          Gradle 工程（4 个模块，Kotlin + Compose）
│   ├── app/                  :app —— 入口 / VM / 推送 / Compose UI
│   │   └── src/reference/    反编译 Java（76 文件，不参与编译，仅检索）
│   ├── core/
│   │   ├── model/            :core:model —— 纯 Kotlin 数据模型
│   │   ├── domain/           :core:domain —— 纯 Kotlin 业务规则（风格/提示词/安全/离线模板/意图/版本检查）
│   │   └── data/             :core:data —— Android 数据层（AI 网关 / 仓储 / 存储 / 分享渲染 / 版本检查）
│   ├── gradlew* / gradle/    Gradle Wrapper 8.14.3
│   └── README.md             工程结构、模块依赖与构建细节
├── docs/                     设计、规则、恢复与限制文档（01–09）
├── source/                   v0.1.4 debug 包恢复出的 Java 源码（104 文件，行为参考）
├── resources/                从发布包恢复的资源与明文 Manifest
├── tools/intent/             离线意图模型的训练 / 导出 / 校验工具（Python）
├── scripts/                  本地构建 / 检查 / 一键发版脚本
├── .github/workflows/ci.yml  GitHub Actions
├── 改进计划.md                改进执行计划与里程碑记录
└── 项目说明.html              恢复期的图文总览（历史快照）
```

不入库的内容：原始 APK、`keystore.properties`（仅提交 `keystore.properties.example`）、`local.properties`、构建产物、`deliverables/`（本地验证证据）。

## 架构与模块

依赖方向单向：`:app → :core:data → :core:domain → :core:model`。`:core:model` / `:core:domain` 是纯 Kotlin（零 Android 依赖），可以在 JVM 上直接跑单测；Android 相关能力全部收在 `:core:data` 与 `:app`。

```
:app  ──▶  :core:data  ──▶  :core:domain  ──▶  :core:model
```

| 层 | 职责 | 代表性实现 |
| --- | --- | --- |
| `:core:model` | 数据模型、枚举、序列化结构 | `StylePreset`、`Scene`、`AppSettings`、`HistoryEntry` |
| `:core:domain` | 无 Android 依赖的业务规则 | `StyleCatalog`、`PromptBuilder`、`SafetyFilter`、`LocalTemplateEngine`、`HybridIntentClassifier`、`StyleRecommender`、计费纯函数 |
| `:core:data` | 网关、仓储、持久化、渲染 | `OpenAiCompatGateway`（重试/缓存）、`ReplyRepository`、`HistoryStore`、`SettingsStore`、`ShareCardRenderer` |
| `:app` | 应用壳与 UI | `ServiceLocator`（手写 DI）、`MainViewModel`、`ui/routes`、`ui/screens`、`push` |

其他设计要点：

- **单 Activity + Compose**，`AppRoot` 只做组合根；页面按 `ui/routes/`（5 个路由）+ `ui/state/`（不可变页面状态）拆分，屏幕只接收「状态 + 回调」。
- **手写 ServiceLocator** 装配依赖，不引入 DI 框架；ViewModel 由 `VmFactory` 创建。
- **存储**：`SharedPreferences` + `org.json` 手工序列化（无 Room）；历史 500 条上限、500ms 防抖合并写、rename 轮转备份，加载异步化以不阻塞冷启动。
- **网络**：`HttpURLConnection` 直连 OpenAI 兼容接口，失败按错误码映射可读提示并做两类自动重试；回复结果带访问序 LRU 缓存（200 条，多风格并发生成时也安全）。
- 详细拆分依据与历史修正记录见 [android-project/core/README.md](android-project/core/README.md) 与 [android-project/README.md](android-project/README.md)。

## 离线意图分类

> 完整设计、数据、实验与复现步骤：[docs/08-离线意图分类与意图话术.md](docs/08-离线意图分类与意图话术.md)

**流程**：输入文本 → `HybridIntentClassifier`（默认 `MODEL_FIRST`）→ 模型置信度够高就用模型，低于阈值（普通 0.30 / ≤3 字短句 0.50）或模型异常时回退 `RuleIntentClassifier`（原有关键词规则，行为未改）→ 得到 7 类意图之一 → 离线话术选「风格 × 意图」，首页展示标签与推荐风格。

**实测指标**（语料：训练 **1462 条** = 840 基础 + 350 反讽/超短句 + 216 BLAME 专项 + 56 保护性负例；评估 280 条 = 175 基础 + 105 高难度，另有 80 条 BLAME 专项留出集）：

| 评估集 | 规则基线 | 模型（float） | Kotlin 量化后 |
| --- | --- | --- | --- |
| 基础集（175 条） | 0.4124 | **0.8521** | 0.8521 |
| 高难度集（105 条，反讽/短句） | 0.3359 | **0.8128** | 0.8128 |
| 合并（280 条） | 0.3867 | **0.8379** | 0.8379（默认混合 **0.8348**） |

- 指标为 macro-F1；BLAME 单类 F1 **0.675 → 0.780**（专项留出集 **0.9391**，易混负例误判 1/20）；5 折 CV **0.7944**；float → int8 量化一致率 **100%**，模型体积不变（28 KB）。
- 默认策略为「模型优先」：模型在三套评估集上均显著优于规则优先残差；规则 17 个锚点行为保持不变。
- CI 门禁（只升不降）：合并集模型 ≥ 0.80 且比规则高 ≥ 0.03、高难度集 ≥ 0.70、BLAME 合并 F1 ≥ 0.74、BLAME 专项 F1 ≥ 0.85/负例误判 ≤ 20%；另校验默认策略难例语义与规则锚点。
- 可回退：`HybridIntentClassifier(strategy = RULES_FIRST_RESIDUAL)` 回到规则优先；`LocalTemplateEngine(intentHintsEnabled = false)` 关闭意图话术；移除 `IntentSuggestionBar` 即关掉首页提示。
- 闲聊（CHAT）与未收录组合仍使用**原有的通用话术（逐字未改）**，意图话术只是新增层。

## 测试与验证

### 单测与 CI

| 项 | 结果 |
| --- | --- |
| `:core:domain` | **125 用例**（15 个测试类），含意图评估门禁、更新检查纯逻辑与推荐器测试 |
| `:core:data` | **66 用例**（debug / release 变体各跑一次，合计 132 次执行），含 Release JSON 解析 |
| `:app` | **49 用例**（7 个测试类，纯 JVM，无需设备） |
| 合计 | **240 个 JVM 用例**全部通过（domain 125 + data 132 + app 49，共 306 次执行） |
| Android Lint | **0 errors / 3 warnings**（未使用字符串 1 + adaptive icon 缺 monochrome 2，均有意保留以与原包资源一致） |
| GitHub Actions | [CI](https://github.com/mengqiu2025/mouthpiece-android/actions/workflows/ci.yml) 在 push / PR 到 `main` 时跑「core 单测 + `:app:assembleDebug`」，并上传 debug APK artifact（保留 14 天） |

测试不依赖 Robolectric / 真机：业务规则全部下沉到纯 Kotlin 层，ViewModel 状态映射、生成编排、计费判定与历史过滤也都有纯 JVM 测试。

### 模拟器冒烟

在 Android 16（API 36）x86_64 模拟器上完成 **28 个用例**：安装启动、离线生成、mock AI 成功 / 失败 / 缓存 / 400 重试 / 安全拦截、计费、历史落盘、对象档案、设置、推送权限与通知、分享卡片水印、外部文本灌入、持久化与清空、深色模式与横屏 —— **无崩溃 / 无 ANR**。V2 的意图标签与风格推荐也在模拟器上实测通过（指责 / 请求标签、点击加入对比、闲聊不打扰）。**检查更新**同样实测：清空检查状态后启动自动发现新版本并弹出「立即更新 / 以后再说」；点「以后再说」记录跳过后手动检查不再弹窗，点「立即更新」能拉起系统浏览器。证据保存在本地 `deliverables/`（不入库）。

### 性能专项（2026-11-22）

- 冷启动 **−5.2%**：历史异步加载、分享渲染器懒加载、推送计划下沉后台 IO；
- 交互 CPU **−3.6%**：输入不再触发根布局与无关屏重组、历史搜索过滤下沉 `Dispatchers.Default`；
- 写盘更省：历史落盘由「每次复制整份旧文件」改为 rename 轮转备份。

### 当前构建产物

| 产物 | 体积 | SHA-256（本次本地构建，v0.3.0） |
| --- | --- | --- |
| `app-debug.apk`（debug 签名，可安装） | 17.25 MB | `63BC5FF409FFF18EFDF537E2FAA121B72EB0D46251F94683DDAA5167A32B7409` |
| `app-release.apk`（R8 + 本地 release 签名） | 1.45 MB | `E05511332560F3F1BDECB91905DA79C84430F209FF7FF25FD8D92C1EB7D39C25` |

> 签名密钥与 `keystore.properties` 都不入库：未配置签名时 `:app:assembleRelease` 输出 `app-release-unsigned.apk`，配置后输出可直接安装的 `app-release.apk`。

包信息经 `aapt2` 校验：`com.mouthpiece.app`、versionCode 9、versionName 0.3.0、minSdk 26、targetSdk 36、label 嘴替、可启动 `MainActivity`。构建产物受打包元数据影响，重复构建的 SHA-256 可能不同。

**冻结基线**（为保持与原始发布版一致，不随意修改）：包名 / minSdk / targetSdk / compileSdk / 全部中文文案 / 数据格式；版本号自 0.1.6 起按发版节奏独立递增（原始发布包为 0.1.4 / versionCode 5）；离线意图模型不引入新的运行时依赖。

## 隐私与数据

- **无账号、无广告、无统计与遥测**，App 自身不向任何第三方服务器上报数据。
- **检查更新（可选，2026-11-29）**：开启「自动检查更新」时，启动会向 GitHub 公开 API 查询本项目最新 Release 信息（不含任何输入内容、设备标识或账号，唯一可见的是出口 IP）；可在设置里关闭，关闭后不发起任何版本检查请求。
- 只有配置了 AI 服务时，才会把你输入的内容发往**你自己填写的接口**；API Key 仅保存在本机 `SharedPreferences`（明文，不做云端同步）。
- 历史与收藏只存本机，可逐条删除 / 清空全部；无痕模式不写入历史。
- 意图模型的训练语料是项目**自行构造**的脱敏样本，不含用户真实聊天记录；如需导入作者的真实脱敏语料，使用 `tools/intent/import_samples.py`（本地运行、自动脱敏、不联网、不提交原始数据）。

## 已知限制

- **原始工程已丢失**：本仓库的 `source/` / `resources/` 从 v0.1.4 debug 包恢复，`:app` 据此重写，**像素级布局无法复原**；先读 [docs/07](docs/07-源码完整性与已知限制.md) 再动 UI。
- 原发布包的**签名私钥不可恢复**，重新发布必须使用新签名，老用户需要卸载重装。
- 真机未联测：真实 AI 服务网络、到点推送、厂商省电策略、应用商店分发仍需真机验证（模拟器 + mock 服务已覆盖功能路径）。
- 会员 / 支付未实现，`isPro` 只是本地开关；部分产品层规则（安全词表覆盖、断签提醒文案）保持原样，是否调整需作者决定。
- 意图模型：语料仍以构造样本为主（无线上真实数据）。BLAME 单类已从 0.675 提升到 0.780，但**无上下文的极端短反讽**（如「好，很好，非常好」）仍可能误判；保护性负例与高难度集风格相近，泛化仍需真实脱敏语料验证。「模型优先」使 6/19 个规则锚点判断发生变化（3 个语义更优，已记录），可用 `RULES_FIRST_RESIDUAL` 回滚。
- 更新检查只覆盖「已发布到 GitHub Release 的版本」：没发布新 Release 时不会提示；网络受限时自动检查静默失败，可在设置里手动重试。
- 未配置签名时 release 产物为未签名包，不能直接安装。

## 文档索引

| 文档 | 内容 |
| --- | --- |
| [改进计划.md](改进计划.md) | 工程化改进的执行计划、里程碑与验收记录 |
| [DESIGN.md](DESIGN.md) | 界面视觉契约 v6（Lens）：令牌、玻璃材质、透镜、组件、逐屏布局、文案与可访问性规则 |
| [docs/01-架构与模块.md](docs/01-架构与模块.md) | 原始 App 的架构、模块与状态管理 |
| [docs/02-数据模型与持久化.md](docs/02-数据模型与持久化.md) | 数据模型、SharedPreferences 键名、历史文件格式 |
| [docs/03-AI网关与提示词.md](docs/03-AI网关与提示词.md) | AI 网关协议、提示词模板、错误处理 |
| [docs/04-风格场景人设目录.md](docs/04-风格场景人设目录.md) | 12 种风格、场景、人设目录（原文照录） |
| [docs/05-功能规则清单.md](docs/05-功能规则清单.md) | 业务规则与行为验收清单 |
| [docs/06-重建与重启指南.md](docs/06-重建与重启指南.md) | 从发布包重建 / 重写的完整指南 |
| [docs/07-源码完整性与已知限制.md](docs/07-源码完整性与已知限制.md) | 可靠度分级、恢复损失、已知限制 |
| [docs/08-离线意图分类与意图话术.md](docs/08-离线意图分类与意图话术.md) | 意图模型设计、评估数据、UI 功能与维护方式 |
| [docs/09-发版流程.md](docs/09-发版流程.md) | 版本号、签名构建、tag/Release 的一键发版流程与脚本用法 |
| [android-project/README.md](android-project/README.md) | Gradle 工程结构、模块依赖、构建方式 |
| [android-project/core/README.md](android-project/core/README.md) | core 模块划分、拆分明细、已修正问题 |
| [tools/intent/README.md](tools/intent/README.md) | 语料、训练、导出、评估的复现步骤 |
| [scripts/README.md](scripts/README.md) | 构建 / 检查脚本用法、签名、故障排查 |

## 背景：v0.1.4 恢复与重建

「嘴替」v0.1.4 的原始工程已丢失，本仓库是**从该版本 debug 发布包恢复并重建**的工程：反编译 Java（`source/`，未混淆，104 文件）作为行为参考，资源与 Manifest 从包中解出，`:app` 已用 Kotlin + Compose 重写为可构建、可测试、可跑 CI 的工程。release 包被 R8 全量重命名，只能提供依赖清单，不能用于恢复。

原始发布包校验（不随仓库提交）：

| 文件 | SHA-256 |
| --- | --- |
| `mouthpiece-0.1.4-debug.apk` | `9247df2367b68c00015c0ed8de20098d940d573b60916985c3844061724ddfd4` |
| `mouthpiece-0.1.4-release.apk` | `9b0b137681d0808ce7b9abe96fa000cd6e072c712067a4e20595646f3b90f26d` |

恢复过程的可靠度分级、无法复原的部分与保留材料见 [docs/07](docs/07-源码完整性与已知限制.md) 与 [docs/06](docs/06-重建与重启指南.md)。

## 许可

本仓库是作者的个人项目，**未附带开源许可证**（仓库中没有 LICENSE 文件）。如需转载、复用或二次开发，请先联系作者。
