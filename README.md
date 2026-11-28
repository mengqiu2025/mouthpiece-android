# 嘴替 (mouthpiece) v0.1.4 — Android 客户端源码

嘴替 v0.1.4 的完整项目资料 + **已重建完成**的 Android 工程（M0–M3 全部完成：可构建、可测试、可跑 CI）。**本项目是作者本人的个人项目**；v0.1.4 的原始工程已丢失，本仓库内容从该版本的发布包恢复并重新整理，用于后续继续开发。

> **本次改进的执行计划与验收标准见 [改进计划.md](改进计划.md)**（M0–M3 里程碑、Agent Teams 分工、冻结项）。
> **动手写代码前先读 [docs/07-源码完整性与已知限制.md](docs/07-源码完整性与已知限制.md)** —— 它说明了哪些东西可靠、哪些必须重写。

---

## 一、当前状态（M0–M3 全部完成）

> 基线：GitHub `mengqiu2025/mouthpiece-android` @ `fcfabb2`。下表按 [`改进计划.md`](改进计划.md) 的里程碑记录，状态为最终实测结果。

| 里程碑 | 内容 | 状态 |
| --- | --- | --- |
| **M0 构建可复现** | Gradle Wrapper（`android-project/gradlew`）、`.gitignore` 修正、`local.properties` 不入库、一键脚本（`scripts/`）、README 构建章节 | ✅ **完成**。`./gradlew :core:model:test :core:domain:test :core:data:test` 通过 |
| **M1 `:app` 可编译** | 反编译 Java 移出编译路径、干净 Manifest / `res/`、Kotlin 重写应用壳（`Application` / `MainActivity` / `ServiceLocator` / 主题 / VM / 推送 / 通用组件） | ✅ **完成**。`./gradlew :app:assembleDebug` 成功，参考 Java 已不再参与编译 |
| **M2 功能对齐重写** | `AppRoot` 真实集成 + 5 个屏幕（生成 / 结果 / 历史 / 对象 / 设置）+ 通用组件层 | ✅ **完成**。`./gradlew :app:assembleDebug` 成功，产物 `app-debug.apk` **10.58 MB** |
| **M3 质量与交付** | app 单测 / Android Lint / GitHub Actions / 文档勘误 / release 签名骨架 | ✅ **完成**。`:app:testDebugUnitTest` 通过（7 个测试类 / 49 用例）、`:app:lintDebug` **0 errors / 3 warnings**、`:app:assembleRelease` 成功（R8 后未签名 **1.34 MB**）；CI、构建脚本、签名骨架、文档勘误均已补齐 |

### 最终验收结果（实测）

| 验收项 | 命令 | 结果 |
| --- | --- | --- |
| core 单测 | `./gradlew :core:model:test :core:domain:test :core:data:test` | 通过：`:core:domain` 110 用例 + `:core:data` 60 用例（debug / release 两个变体各跑一次，合计 230 次执行） |
| app 单测 | `./gradlew :app:testDebugUnitTest` | 通过：7 个测试类 / 49 用例（`GenerationCoordinatorTest` 13、`HistoryFilterTest` 8、`HomeUiStateTest` 8、`ResultUiStateTest` 4、`PushTimeTest` 5、`DailyTipCatalogTest` 5、`MainUiStateTest` 6） |
| Android Lint | `./gradlew :app:lintDebug` | **0 errors / 3 warnings**（`app_slogan` 未使用、2 个 adaptive icon 缺 monochrome —— 均有意保留以与原 APK 一致） |
| debug 构建 | `./gradlew :app:assembleDebug` | `app-debug.apk` **10.58 MB**，SHA256 `67DA4733EB95A0C132DE721DF815D9C54BA018B779DFD5BB71F55C0F33413915` |
| release 构建 | `./gradlew :app:assembleRelease` | R8 混淆后 `app-release-unsigned.apk` **1.34 MB**（无 `keystore.properties`，未签名），SHA256 `B70082E76C790D020B10BB6CFAF47D44D1E0BC61033155B7220BDCDC18032189` |
| 包信息校验 | `aapt2 dump badging` | debug / release 均：包名 `com.mouthpiece.app`、versionCode 5、versionName 0.1.4、minSdk 26、targetSdk 36、label 嘴替、launchable `MainActivity` |
| 模拟器冒烟（2026-11-22） | Android 16（API 36）x86_64 模拟器 | 28 个用例全部通过（含 mock AI 成功/失败/缓存/400 重试/安全拦截、推送权限与通知、分享卡片水印、持久化、清空、深色模式），**无崩溃 / 无 ANR**；报告见本地 `deliverables/emulator-smoke/模拟器冒烟测试报告.md`（不入库） |

> 注：debug APK 的二进制受 debug 签名与打包元数据影响，**重复 `assembleDebug` 的 SHA256 可能不同**；表中为本次交付产物实测值（构建输入代码/资源相同，仅打包元数据差异）。release 包同理。

### 性能与代码质量优化专项（2026-11-22，追加）

> 背景：功能对齐完成后，针对「启动/响应速度、内存占用、代码质量」做了一轮专项优化。模块划分、改动明细与前后实测数据见 [`改进计划.md`](改进计划.md) §11。

- **启动**：历史记录改为**异步加载**（主线程不再同步读盘 + 解析最多 500 条 JSON）；`ShareCardRenderer`（14 个 Paint + 2 个 Typeface）改懒加载；推送计划同步下沉到后台 IO。
- **重组**：`AppRoot` 收敛为**纯组合根**，新增 `ui/routes/`（5 个路由）与 `ui/state/`（页面级不可变状态）；输入框打字不再触发根与无关屏重组，跨模块模型类由 `compose-stability.conf` 声明为稳定类型。
- **响应**：历史搜索过滤从主线程下沉到 `Dispatchers.Default`（`mapLatest` 取消过期过滤）；历史页首次打开不再闪一帧空态。
- **内存/IO**：历史落盘从「每次复制整份旧文件」改为 **rename 轮转备份**（少一次全量读写）；分享渲染器不占冷启动。
- **代码质量**：`MainViewModel` 324 → ~250 行（生成并发编排拆到 `vm/generation/`，计费判定抽到 `:core:domain` 纯函数并有真值表测试）；新增纯 JVM 单测 30 个（app 16 → 46 用例），`lint` 保持 **0 error / 3 warning**。
- **可复现分析**：`./gradlew :app:compileDebugKotlin -PcomposeReports` 可生成 Compose 编译器 skippability 报告（`app/build/compose_reports/`）。

### 离线意图判断与意图化话术（2026-11-28，新增功能）

> 完整设计、模型规格、评估数据与复现步骤见 [`docs/08-离线意图分类与意图话术.md`](docs/08-离线意图分类与意图话术.md)；训练/导出工具在 [`tools/intent/`](tools/intent/README.md)。

- **做什么**：离线兜底（未配置 API Key / AI 调用失败）不再只从「每种风格的 3 条通用话术」里挑，而是先判断对方这句话的**意图**（7 类：请求/邀约/疑问/指责/道歉/暧昧/闲聊），再按「风格 × 意图」选更贴题的话术（12 风格 × 6 意图 × 2 条）。
- **怎么判断**：关键词规则（原实现，确定性）+ **内置小模型**（字符 n-gram 哈希 + int8 量化线性分类器）。默认**模型优先**（置信度 <0.30，或 ≤3 字极短文本 <0.50 时回退规则），模型异常也回退规则。权重 28 KB 内嵌 dex（base64 38 KB），**无新依赖、无 IO、不占冷启动**，纯 JVM 可测。
- **数据与效果（V2，2026-11-28）**：训练语料 **1190 条**（840 基础 + 350 反讽/超短句扩充），评估 **280 条**（175 基础 + 105 高难度）。合并评估集 macro-F1：规则 **0.387** → 模型 **0.802**（默认混合 **0.806**）；**高难度反讽/短句集 0.758**（规则 0.336）。CI 门禁：合并集模型 ≥0.78 且比规则高 ≥0.03、高难度集 ≥0.60、默认策略难例语义正确；规则 17 个锚点行为不变（规则本身未改）。
- **上层功能（V2）**：生成页输入后显示「意图 · 指责」等标签，并按意图推荐最多 2 个风格（如指责→绵里藏针、请求→温柔拒绝），点击即加入横向对比；闲聊不打扰、推荐受场景过滤。代码见 `StyleRecommender` / `IntentSuggestionBar`。
- **行为边界**：`CHAT`（闲聊/陈述）与未收录组合**仍用原通用话术（逐字未改）**；意图话术是独立新增层，可一键回退「规则策略 / 原话术 / UI 提示」。
- **包体与实测**：release APK **1.32 → 1.34 MB（+20 KB）**；模拟器实测（BLAME/REQUEST 标签与推荐、点击应用、反讽识别、CHAT 不打扰、计费与历史落盘、无崩溃）通过。详见 [docs/08](docs/08-离线意图分类与意图话术.md)。

已实测的冻结基线（**不要改**）：包名 `com.mouthpiece.app`、`versionCode 5` / `versionName 0.1.4`、minSdk 26 / targetSdk 36 / compileSdk 36、AGP 8.12.0 / Gradle 8.14.3 / Kotlin 2.1.20 / JDK 17，均与原发布包一致。

---

## 二、构建与验证

### 2.1 本机构建（Windows + Git Bash 示例）

```bash
cd "D:/AI Work Area/DSH/software/zuiti"

# 环境（本机工具链；脚本也会自动探测，见 scripts/README.md）
export JAVA_HOME="D:/mouthpiece/.toolchain/jdk/jdk-17.0.20.1+1"
export ANDROID_HOME="D:/mouthpiece/.toolchain/android-sdk"

# 一键检查（= CI 门禁：core 三个模块单测 + :app assembleDebug）
bash scripts/check.sh

# 质量门禁（M3：app 单测 49 用例 + Android Lint）
bash scripts/check.sh --app-tests --lint

# 一键构建 debug APK
bash scripts/build.sh
```

不用脚本、直接用 Gradle Wrapper 也可以：

```bash
cd android-project

# core 单测（domain 58 + data 31；debug/release 变体各跑一次）
./gradlew --console=plain :core:model:test :core:domain:test :core:data:test

# debug 构建
./gradlew --console=plain :app:assembleDebug

# app 单测（7 个测试类 / 49 用例）
./gradlew --console=plain :app:testDebugUnitTest

# Android Lint（0 errors / 3 warnings）
./gradlew --console=plain :app:lintDebug

# release 构建（未配置签名时产出未签名包）
./gradlew --console=plain :app:assembleRelease
```

PowerShell（Windows 原生）等价写法：

```powershell
cd "D:\AI Work Area\DSH\software\zuiti"
$env:JAVA_HOME = "D:\mouthpiece\.toolchain\jdk\jdk-17.0.20.1+1"
$env:ANDROID_HOME = "D:\mouthpiece\.toolchain\android-sdk"
cd android-project
.\gradlew.bat --console=plain :core:model:test :core:domain:test :core:data:test :app:assembleDebug
```

> **新环境第一次构建前**：确认 `android-project/local.properties` 存在（内容 `sdk.dir=<Android SDK 路径>`，该文件不入库，可由 Android Studio 自动生成）；并确认 `android-project/gradle/wrapper/gradle-wrapper.jar` 已随仓库提交（否则 `./gradlew` 无法启动）。

### 2.2 CI（GitHub Actions）

[`.github/workflows/ci.yml`](.github/workflows/ci.yml)：

- **触发**：push 到 `main`、向 `main` 提 PR、手动 `workflow_dispatch`
- **环境**：`ubuntu-latest` + Temurin JDK 17 + Android SDK（`platforms;android-36`、`build-tools;35.0.0` + `36.0.0`；AGP 8.12 默认用 35.0.0）+ Gradle Wrapper 8.14.3（[`gradle/actions/setup-gradle@v4`](https://github.com/gradle/actions) 负责依赖缓存）
- **命令**：

  ```bash
  cd android-project
  ./gradlew --console=plain --stacktrace \
    :core:model:test :core:domain:test :core:data:test :app:assembleDebug
  ```

- **产物**：`app-debug.apk` 作为 Actions artifact 上传（保留 14 天）；构建失败时额外上传测试报告

> CI 门禁只跑「core 单测 + `:app:assembleDebug`」；`:app:testDebugUnitTest`、`:app:lintDebug`、`:app:assembleRelease` 属于 M3 本地验收命令（见 §2.1 / §2.3），为控制 CI 时长未加入工作流。

### 2.3 产物路径

| 内容 | 路径 |
| --- | --- |
| debug APK | `android-project/app/build/outputs/apk/debug/app-debug.apk`（**10.58 MB**，SHA256 见 §一） |
| release APK | `android-project/app/build/outputs/apk/release/`（当前未配置签名 → `app-release-unsigned.apk` **1.34 MB**；配置签名后为 `app-release.apk`） |
| core 单测报告 | `android-project/core/*/build/reports/tests/` |
| app 单测报告 | `android-project/app/build/reports/tests/testDebugUnitTest/`（7 个测试类 / 49 用例） |
| Lint 报告（0 errors / 3 warnings） | `android-project/app/build/reports/lint-results-debug.html`（另有 `.txt` / `.xml`） |

### 2.4 release 签名

`android-project/app/build.gradle.kts` 已带 release 签名骨架，读取顺序：

1. `android-project/keystore.properties`
2. 仓库根 `keystore.properties`（模板：[`keystore.properties.example`](keystore.properties.example)）

**两个文件都不存在（或字段不全）时不会报错**，release 构建自动降级为未签名包 `app-release-unsigned.apk`，`assembleDebug` 完全不受影响。配置方法见 [`keystore.properties.example`](keystore.properties.example) 与 [`scripts/README.md`](scripts/README.md) §四。

> ⚠️ 原发布包的签名私钥不可恢复（包里只有公钥证书），重新发布必须使用**新签名**，与原 App 签名不同 → 老用户只能卸载重装。见 [docs/07](docs/07-源码完整性与已知限制.md) §7.9。

---

## 三、目录说明

```
.
├── README.md                     ← 你正在看的文件
├── 改进计划.md                    ← 本次工程化改进的执行计划（里程碑、分工、验收）
├── 项目说明.html                  ← 恢复期的图文版总览（快照，未随本次改进更新）
├── docs/                         ← 项目文档（建议按顺序读，07 必读）
│   ├── 01-架构与模块.md
│   ├── 02-数据模型与持久化.md
│   ├── 03-AI网关与提示词.md
│   ├── 04-风格场景人设目录.md
│   ├── 05-功能规则清单.md          ← 行为验收清单（M2 逐条核对依据）
│   ├── 06-重建与重启指南.md
│   └── 07-源码完整性与已知限制.md  ← 重要：先看这个再动手
├── source/                       ← 恢复出的应用源码（Java，104 个文件）
│   └── com/mouthpiece/app/...    ← ★ 唯一行为参考；不是可编译工程
├── resources/                    ← 从发布包中取出的资源
│   ├── AndroidManifest.xml       ← 可直接阅读的明文清单（恢复快照）
│   └── res/                      ← 图标、通知栏样式、file_paths 等
├── android-project/              ← 重建的 Gradle 工程（模块化：4 个模块）
│   ├── gradlew / gradlew.bat     ← Gradle Wrapper 8.14.3（jar 必须入库）
│   ├── settings.gradle.kts       ← include(":core:model", ":core:domain", ":core:data", ":app")
│   ├── build.gradle.kts
│   ├── gradle.properties
│   ├── gradle/libs.versions.toml ← 版本号全部为实测值
│   │
│   ├── core/                     ★ 已用 Kotlin 重写，模块化（45 文件 / ~2600 行）
│   │   ├── README.md             模块划分 + 文件对照表 + 已修正问题 + 用法
│   │   ├── model/                :core:model   纯 Kotlin 数据模型（零 Android 依赖）
│   │   ├── domain/               :core:domain  纯 Kotlin 业务规则（零 Android 依赖）
│   │   └── data/                 :core:data    Android 数据层
│   │
│   └── app/                      ★ Kotlin 重写完成（M1–M3）
│       ├── build.gradle.kts      :app 壳（签名骨架 + 测试目录）
│       ├── proguard-rules.pro
│       └── src/
│           ├── main/java/com/mouthpiece/app/   ← Kotlin 源码（入口 / vm（含 generation）/ push / ui（routes + state + screens））
│           ├── main/res/                       ← 已精简为业务必需的资源
│           ├── reference/java/                 ← ⚠️ 反编译 Java（76 个文件，不参与编译，检索用）
│           └── test/kotlin/                    ← 7 个纯 JVM 测试类 / 49 用例
│
├── scripts/                      ← 本地一键构建 / 检查（build.sh、check.sh）
├── tools/intent/                 ← 离线意图模型训练/导出（Python 开发期工具，不参与 APK 构建）
├── docs/08-离线意图分类与意图话术.md ← 意图分类 + 意图话术的设计与实测
├── keystore.properties.example   ← release 签名配置模板（真正的 keystore.properties 不入库）
└── .github/workflows/ci.yml      ← GitHub Actions CI
```

---

## 四、这个 App 是做什么的

### 4.1 项目速览

| 项目 | 值 |
| --- | --- |
| 应用名 | 嘴替 |
| 包名 | `com.mouthpiece.app` |
| versionName / versionCode | `0.1.4` / `5` |
| minSdk / targetSdk / compileSdk | 26 / 36 / 36 |
| 技术栈 | Kotlin + Jetpack Compose（单 Activity，无 Fragment、无 XML 布局） |
| 构建环境 | Gradle 8.14.3、AGP 8.12.0、Kotlin 2.1.20、Java 17 |
| 架构 | 简化 MVVM + 手写 ServiceLocator 依赖容器 |
| 数据层 | SharedPreferences + `org.json` 手工序列化（**未使用 Room 存储业务数据**） |
| 网络层 | `HttpURLConnection` 直连 OpenAI 兼容 `/chat/completions` |
| 应用自身代码 | 310 个类 / 1604 个方法（按 debug 包统计） |

一句话：**「不知道怎么回消息？粘过来，三秒给你几个版本。」**

用户把对方发来的话粘贴进 App → 选择场景（职场/恋爱/社交/通用）+ 风格（最多 5 种）+ 表达强度（1–5 档）→ App 组装提示词调用用户自带的 OpenAI 兼容大模型 → 生成多条可直接发送的回复 → 可复制、收藏、生成分享卡片。

核心业务规则（细节见 [`docs/05-功能规则清单.md`](docs/05-功能规则清单.md)）：

- **自带 Key 模式**：不内置任何 API Key，用户在「设置」里填接口地址 + Key + 模型名；未配置时全部走**内置离线模板**，功能可用但不够贴合语境。
- **免费额度**：每天 10 次（`FREE_DAILY_QUOTA = 10`），跨天自动重置；`isPro` 开关可解锁无限次（会员逻辑**未实现支付**，仅本地开关）。
- **安全过滤**：输入 24 个违规词黑名单 + 输出 8 个黑名单，带「否定前缀白名单」（如「不要开盒」不会被拦）。
- **无痕模式**：开启后不写入本地历史。
- **每日推送**：WorkManager 每 24h 推一条沟通话术；另有「断签提醒」（当天一次都没用才发）。
- **分享入口**：支持系统分享（`ACTION_SEND`）和选中文本菜单（`ACTION_PROCESS_TEXT`），把外部文本直接灌进输入框。

### 4.2 两个构建变体的差异（决定以哪个为恢复来源）

| | debug 包 | release 包 |
| --- | --- | --- |
| 体积 | 11.0 MB | 1.3 MB |
| dex 数量 | 10 | 1 |
| 总类数 | 15,160 | 2,928 |
| **应用自身类数** | **310（类名完整）** | **3（`A/a`、`d2/c` 之类，release 构建被 R8 全量重命名）** |
| 可否作为恢复来源 | ✅ 可以 | ❌ 不可用 |

> **结论：debug 包未做名称混淆，是唯一可用于源码恢复的构建变体。**
> release 包保留了完整依赖清单（`META-INF/*.version`），但业务代码的类名与方法名已被 R8 重写。

---

## 五、完成情况与后续维护

### 5.1 已完成：核心层（模块化为 model / domain / data 三层）

`android-project/core/` 是**用 Kotlin 重写并模块化好的核心层**，45 个单职责文件、约 2600 行主源码，已在本机真实 Gradle 构建与测试中验证：

```
测试：./gradlew :core:model:test :core:domain:test :core:data:test
      →  :core:domain 110 tests + :core:data 60 tests  = 170 tests 全绿
      （domain 跑一次 + data 的 debug/release 变体各一次，合计 230 次执行）
```

包括 12 种风格目录、提示词组装、三层安全过滤、离线模板引擎、AI 网关（含重试策略）、生成编排与 LRU 缓存、三个持久化 Store、分享卡片渲染。

详见 [`android-project/core/README.md`](android-project/core/README.md) —— 里面有**模块划分依据**、**旧文件 → 新文件的拆分明细**、**5 处已修正问题的说明**。

### 5.2 已完成：`:app` 从反编译 Java 重写为 Kotlin（M1 + M2）

- 反编译参考 Java 已移到 `android-project/app/src/reference/java/`（76 个文件，**不参与编译**），只作检索/解引用；仓库根 `source/`（104 个文件）仍是**唯一行为参考**。
- 已重写：`AppInfo`、`ServiceLocator`、`MouthpieceApp`、`MainActivity`、`ui/theme/*`、`ui/Tab`、`ui/AppRoot`、`ui/components/*`、`ui/screens/*`（5 个屏幕）、`vm/*`、`push/*`。
- Manifest 与 `res/` 已按「业务必需」清理，不再直接使用 APK dump 的整包合并清单/资源。
- `./gradlew :app:assembleDebug` 成功，最终 `app-debug.apk` **10.58 MB**；包名/版本/SDK 经 `aapt2` 验证与原包一致。

### 5.3 已完成：5 个屏幕 + AppRoot 集成（M2）

| 屏幕 | 文件（`android-project/app/src/main/java/com/mouthpiece/app/ui/screens/`） | 状态 |
| --- | --- | --- |
| 生成页 | `HomeScreen.kt` | ✅ 完成 |
| 结果页 | `ResultScreen.kt` | ✅ 完成 |
| 历史页 | `HistoryScreen.kt` | ✅ 完成 |
| 对象页 | `PersonaScreen.kt` | ✅ 完成 |
| 设置页 | `SettingsScreen.kt` | ✅ 完成 |

屏幕只接收「状态 + 回调」，不持有 ViewModel；中文文案逐字照抄 `source/`（原项目没有 strings.xml 业务文案）。实现目标是「结构 + 文案 + 交互对齐」，**像素级布局不可复原**（原因见 [`docs/07`](docs/07-源码完整性与已知限制.md) §7.5）。

### 5.4 已完成：测试 / Lint / Release（M3）

- **app 单测**：7 个测试类 / 49 用例，全部通过（生成编排 13、历史过滤 8、页面状态映射 12、`PushTimeTest` 5、`DailyTipCatalogTest` 5、`MainUiStateTest` 6），均为纯 JVM 测试、不需要设备。
- **Android Lint**：`:app:lintDebug` **0 errors / 3 warnings**。3 个 warning（`app_slogan` 未使用、2 个 adaptive icon 缺 monochrome）是有意保留以与原 APK 资源一致。
- **release 构建**：`:app:assembleRelease` 成功，R8 混淆后 `app-release-unsigned.apk` **1.32 MB**。当前未提供 `keystore.properties`，所以是未签名包；签名配置见 [`keystore.properties.example`](keystore.properties.example) 与 [`scripts/README.md`](scripts/README.md) §四。
- **CI**：[`.github/workflows/ci.yml`](.github/workflows/ci.yml) 门禁跑 core 单测 + `:app:assembleDebug`，并上传 debug APK artifact。

### 5.5 后续修改的约束（冻结项）

1. **不改**包名 / 版本号 / SDK 等级 / 页面结构 / 全部中文文案 / 业务规则 / 数据格式；**不新增运行时依赖**。
2. core 里已修正的 5 处工具输出错误**保留**（见 [`android-project/core/README.md`](android-project/core/README.md) §三），不要「改回去」。
3. 改 UI / VM 前先读 [`docs/05-功能规则清单.md`](docs/05-功能规则清单.md)（行为规则与验收清单）和 [`docs/07`](docs/07-源码完整性与已知限制.md)（恢复损失与不确定点）。
4. **模拟器冒烟已完成（2026-11-22）**：Android 16（API 36）x86_64 模拟器上完成安装/启动、生成（离线 + mock AI 成功/失败/缓存/重试/安全拦截）、计费、历史、档案、设置、推送权限与预览、分享卡片、外部文本、持久化、清空、深色模式与横屏检查，**无崩溃 / 无 ANR**；证据与报告在本地 `deliverables/emulator-smoke/`（未入库）。**真机**（真实 AI 服务网络、到点推送、省电策略、商店分发）仍需补测；详见 [`docs/07`](docs/07-源码完整性与已知限制.md) §7.0。
5. 安全词表覆盖缺口（D1）、会员支付未实现（D3）等产品层决策保持原样，需作者决定是否改。

### 5.6 用 Android Studio 打开工程

打开 `android-project/` 即可：`:core:*` 与 `:app` 都正常。`app/src/reference/java` 不是源码集，但 IDE 仍会索引它、可能显示大量红色报错——这是反编译参考代码（Kotlin 语法糖已被展开），**不影响编译**；可在 IDE 里把 `app/src/reference` 标记为 Plain Text / Excluded 消除干扰。

---

## 六、资料来源与可信度

| 证据类型 | 说明 |
| --- | --- |
| 源码恢复 | jadx 1.5.6 对 debug 包 10 个 dex 的处理，`--show-bad-code` 保留不完整代码 |
| 清单/资源 | 解码 `resources.arsc` 与二进制 AXML |
| 结构清点 | androguard 4.1.4 统计类/方法/包分布 |
| 依赖版本 | 包内 `META-INF/*.version`（Google 官方写入）+ `kotlin-tooling-metadata.json` |
| 字符串 | 从 dex 字符串池提取（含全部中文文案、system prompt、离线话术） |

**所有版本号、常量、文案均为实测值，不是推测值。** 少数无法从静态分析确定的点（如 UI 交互细节、动画参数）已在 [`docs/07`](docs/07-源码完整性与已知限制.md) 中逐条标注。

---

## 七、原始构建产物与校验

| 文件 | SHA-256 |
| --- | --- |
| `mouthpiece-0.1.4-debug.apk` | `9247df2367b68c00015c0ed8de20098d940d573b60916985c3844061724ddfd4` |
| `mouthpiece-0.1.4-release.apk` | `9b0b137681d0808ce7b9abe96fa000cd6e072c712067a4e20595646f3b90f26d` |

两个原始包体积较大，**未随本仓库提交**；`source/`、`resources/` 是它们的解包产物。恢复过程的中间材料（原始 APK、jadx/apktool 工具链、androguard 分析输出）保留在原始恢复工作区 `_reverse/`（**不在本仓库**，路径见 [docs/06](docs/06-重建与重启指南.md) §6.5、[docs/07](docs/07-源码完整性与已知限制.md) §7.10），可复现整个恢复流程。

---

## 八、文档索引

| 文档 | 内容 |
| --- | --- |
| [`改进计划.md`](改进计划.md) | 本次工程化改进的执行计划：里程碑、冻结项、工作分解、验收标准、风险 |
| [`docs/01-架构与模块.md`](docs/01-架构与模块.md) | 原始 App 的架构、模块、状态管理 |
| [`docs/02-数据模型与持久化.md`](docs/02-数据模型与持久化.md) | 数据模型、SharedPreferences 键名、历史文件格式 |
| [`docs/03-AI网关与提示词.md`](docs/03-AI网关与提示词.md) | AI 网关协议、提示词模板、错误处理 |
| [`docs/04-风格场景人设目录.md`](docs/04-风格场景人设目录.md) | 12 种风格、场景、人设目录（原文照录） |
| [`docs/05-功能规则清单.md`](docs/05-功能规则清单.md) | 全部业务规则 + 行为验收清单（M2 已核对） |
| [`docs/06-重建与重启指南.md`](docs/06-重建与重启指南.md) | 从发布包重建/重写的完整指南 |
| [`docs/07-源码完整性与已知限制.md`](docs/07-源码完整性与已知限制.md) | 可靠度分级、恢复损失、已知限制（含本次改进后的现状更新） |
| [`android-project/README.md`](android-project/README.md) | Gradle 工程结构、模块依赖、构建方式 |
| [`android-project/core/README.md`](android-project/core/README.md) | core 模块划分、拆分明细、已修正问题、测试 |
| [`scripts/README.md`](scripts/README.md) | 构建/检查脚本用法、签名、故障排查 |
