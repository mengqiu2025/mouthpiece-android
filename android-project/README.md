# android-project — 重建的 Gradle 工程（模块化结构）

这个目录是**已构建完成的 Gradle 工程**（M0–M3 全部通过）：四个模块按职责分层，依赖方向单向向下。

| 模块 | 插件 | 内容 | 能否编译 |
| --- | --- | --- | --- |
| **`:core:model`** | `kotlin("jvm")` | 纯数据模型（11 个类型） | ✅ 纯 JVM，无需 Android SDK |
| **`:core:domain`** | `kotlin("jvm")` | 业务规则（风格目录 / 提示词 / 安全过滤 / 离线模板） | ✅ 纯 JVM，无需 Android SDK |
| **`:core:data`** | `com.android.library` | AI 网关 / 生成编排 / 持久化 / 分享卡片 | ✅ 需要 Android SDK（compileSdk 36） |
| `:app` | `com.android.application` | **Kotlin 重写后的应用**：入口 / DI / VM / 推送 / 主题 / 通用组件 / 5 个屏幕 | ✅ 完成（M1–M3）：`assembleDebug`、`testDebugUnitTest`、`lintDebug`、`assembleRelease` 均通过 |

> 当前工程状态与里程碑见仓库根 [`README.md`](../README.md) 与 [`改进计划.md`](../改进计划.md)。
> 原始 App 的逆向资料在仓库根 [`source/`](../source/)（104 个反编译 Java，**唯一行为参考**）。

```
android-project/
├── gradlew / gradlew.bat / gradle/wrapper/   Gradle Wrapper 8.14.3（jar 必须入库）
├── settings.gradle.kts              include(":core:model", ":core:domain", ":core:data", ":app")
├── build.gradle.kts                 根插件声明（版本固定）
├── gradle.properties                jvmargs / parallel=false / caching
├── gradle/libs.versions.toml        依赖版本（全部来自 APK 实测）
│
├── core/
│   ├── README.md                    ← 模块划分、文件对照表、已修正问题、验证结果
│   │
│   ├── model/                       ★ 纯 Kotlin 数据模型（零 Android 依赖）
│   │   ├── build.gradle.kts
│   │   └── src/main/kotlin/com/mouthpiece/app/model/
│   │       ├── Scene.kt  Persona.kt  AppSettings.kt  StylePreset.kt
│   │       ├── ReplyRequest.kt  Reply.kt  ReplySource.kt  ReplyKey.kt
│   │       └── GenState.kt  QuotaState.kt  HistoryItem.kt
│   │
│   ├── domain/                      ★ 纯 Kotlin 业务规则（零 Android 依赖）
│   │   ├── build.gradle.kts
│   │   └── src/
│   │       ├── main/kotlin/com/mouthpiece/app/domain/
│   │       │   ├── style/StyleCatalog.kt            12 种风格（原文照录）
│   │       │   ├── prompt/PromptBuilder.kt          提示词组装
│   │       │   ├── prompt/LocalTemplateEngine.kt    离线兜底 + 意图识别
│   │       │   └── safety/SafetyFilter.kt           三层安全过滤
│   │       └── test/kotlin/com/mouthpiece/app/domain/  11 个测试类 / 100 用例
│   │
│   └── data/                        ★ Android 数据层
│       ├── build.gradle.kts
│       └── src/
│           ├── main/kotlin/com/mouthpiece/app/data/
│           │   ├── ai/AiGateway.kt                  网关接口
│           │   ├── ai/AiTimeouts.kt                 超时预算
│           │   ├── ai/ChatCompletionsEndpoint.kt    端点拼接
│           │   ├── ai/JsonExtensions.kt             optNullableString
│           │   ├── ai/OpenAiCompatGateway.kt        OpenAI 兼容实现（含重试策略）
│           │   ├── repository/ReplyRepository.kt    生成编排
│           │   ├── repository/ReplyCache.kt         访问序 LRU 缓存
│           │   ├── repository/ReplyCacheKey.kt      缓存键算法
│           │   ├── storage/SettingsStore.kt         设置 + 配额
│           │   ├── storage/PersonaStore.kt          说话对象档案
│           │   ├── storage/HistoryStore.kt          历史（文件 + 原子写）
│           │   ├── storage/HistoryCodec.kt          JSON 编解码
│           │   ├── storage/HistoryMutations.kt      纯函数变换
│           │   └── share/ShareCardRenderer.kt       Canvas 手绘分享卡片
│           └── test/kotlin/com/mouthpiece/app/data/   7 个测试类 / 60 用例
│
└── app/                             ★ Kotlin 重写完成（M1–M3）
    ├── build.gradle.kts             依赖 :core:data；release 签名骨架；app 单测目录
    ├── proguard-rules.pro
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml
        │   ├── java/com/mouthpiece/app/
        │   │   ├── AppInfo.kt / ServiceLocator.kt / MouthpieceApp.kt / MainActivity.kt
        │   │   ├── ui/   AppRoot.kt、Tab.kt、theme/、components/（12 个通用组件）、
        │   │   │         screens/（Home / Result / History / Persona / Settings 5 个屏幕）
        │   │   ├── vm/   MainUiState、MainViewModel、History/Persona/Settings VM、VmFactory
        │   │   └── push/ PushTime、DailyTip、DailyTipCatalog、PushNotifier、PushScheduler、DailyPushWorker
        │   └── res/                        精简后的业务必需资源
        ├── reference/
        │   └── java/com/mouthpiece/app/     ⚠️ 反编译 Java 参考（76 个文件，不参与编译）
        └── test/
            └── kotlin/com/mouthpiece/app/   push/PushTimeTest、push/DailyTipCatalogTest、vm/MainUiStateTest、vm/generation/GenerationCoordinatorTest、vm/history/HistoryFilterTest、ui/state/HomeUiStateTest、ui/state/ResultUiStateTest（46 用例）
```

---

## 一、模块依赖方向

```
:app
 └── :core:data  ── api ──▶  :core:domain  ── api ──▶  :core:model
```

单向、无环。三条硬约束：

- **`:core:model` 不依赖任何东西**（连 Kotlin 标准库以外都没有），所以它可以被任何层引用。
- **`:core:domain` 不碰 Android**（不引用 `android.*` / `Context` / IO），所以它的单元测试跑在普通 JVM 上，不需要设备。
- **`:core:data` 是唯一接触 Android API 的 core 模块**（`Context` / `SharedPreferences` / `Canvas` / `FileProvider` / `org.json`）。

用 `api` 而不是 `implementation` 声明向下依赖，是为了让 `:app` 只写一行 `implementation(project(":core:data"))` 就能拿到全部三层。

---

## 二、反编译 Java 已移出编译路径

`app/src/reference/java/` 里的 76 个 Java 文件是 jadx 从 **Kotlin 字节码**恢复出来的。原项目是 Kotlin + Compose，编译后语法糖已被抹平：

- `suspend` → 带 `label` 字段的 `switch(label)` 状态机
- `@Composable` → 带 `Composer` 参数的静态方法
- `data class` → 手写的 `copy/equals/hashCode`
- Compose lambda → `ComposableSingletons$XxxKt$lambda$<哈希>$1` 这类编译器生成类

所以这些文件**能读不能编**。它们的定位是「带索引的参考文档」：

- 不在任何 `sourceSets` 里，**不参与编译**，也不影响 `assembleDebug`；
- Android Studio 仍会索引它们、可能显示红色报错，可把 `app/src/reference` 标记为 Plain Text / Excluded 消除干扰；
- 仓库根 `../source/` 还有完整 104 个文件的恢复源码，是**行为参考的唯一权威**；
- `domain` 和 `data` 的原 Java 已由 `:core:*` 用 Kotlin 重写，不再保留在 `:app`，避免同名类冲突。

---

## 三、构建 / 检查 / 测试

### 3.1 前置条件

| 组件 | 版本 | 说明 |
| --- | --- | --- |
| JDK | 17 | `sourceCompatibility` / `targetCompatibility` / `jvmTarget` = 17 |
| Android SDK | platform-36 + build-tools 35.0.0（AGP 8.12 默认）/ 36.0.0 | `compileSdk = 36`；`:core:model` / `:core:domain` 可不需要 |
| Gradle | 8.14.3（用仓库内 Wrapper） | `./gradlew`，无需全局安装 |
| `local.properties` | 不入库 | 内容 `sdk.dir=<SDK 路径>`；Android Studio 打开工程会自动生成 |

### 3.2 一键脚本（仓库根）

```bash
bash scripts/build.sh            # 构建 debug APK
bash scripts/check.sh            # 核心层单测 + app debug 构建（= CI 门禁）
bash scripts/check.sh --app-tests # 额外跑 :app 单测（7 类 / 46 用例）
bash scripts/check.sh --lint     # 额外跑 :app:lintDebug
```

脚本会探测 `JAVA_HOME` / `ANDROID_HOME`（含本机工具链路径），说明见 [`../scripts/README.md`](../scripts/README.md)。

### 3.3 直接使用 Gradle Wrapper

```bash
cd android-project

# 纯 Kotlin 两层 —— 不需要 Android SDK
./gradlew :core:model:build :core:domain:build

# 数据层 —— 需要 Android SDK（compileSdk = 36）
./gradlew :core:data:assembleDebug

# core 三个模块的单元测试（domain 100 + data 60 = 160 用例；domain 跑一次、data 的 debug/release 变体各一次）
./gradlew :core:model:test :core:domain:test :core:data:test

# app 构建（M2 门禁）
./gradlew :app:assembleDebug
# 产物：app/build/outputs/apk/debug/app-debug.apk（10.44 MB）

# app 单元测试（7 个测试类 / 46 用例，纯 JVM，无需设备）
./gradlew :app:testDebugUnitTest

# Android Lint（0 errors / 3 warnings）
./gradlew :app:lintDebug
# 报告：app/build/reports/lint-results-debug.html

# release 构建（未配置签名时产出未签名包）
./gradlew :app:assembleRelease
# 产物：app/build/outputs/apk/release/app-release-unsigned.apk（R8 后 1.32 MB）
```

### 3.4 CI

仓库根 [`.github/workflows/ci.yml`](../.github/workflows/ci.yml)：push / PR 到 `main` 时在 `ubuntu-latest` 上跑 JDK 17 + Android SDK 36 + Gradle Wrapper，执行

```bash
./gradlew --console=plain --stacktrace \
  :core:model:test :core:domain:test :core:data:test :app:assembleDebug
```

并上传 `app-debug.apk` 作为 artifact。

> CI 门禁只跑 core 单测 + `:app:assembleDebug`（控制时长）；`:app:testDebugUnitTest`、`:app:lintDebug`、`:app:assembleRelease` 属于 M3 本地验收命令，见 §3.3 / §3.6。

### 3.5 release 签名

`app/build.gradle.kts` 带 release 签名骨架，读取 `android-project/keystore.properties` 或仓库根 `../keystore.properties`（模板见 [`../keystore.properties.example`](../keystore.properties.example)）。**未配置时自动降级为未签名包** `app-release-unsigned.apk`，不影响 `assembleDebug`。详见 [`../scripts/README.md`](../scripts/README.md) §四。

### 3.6 最终验收（M2 / M3 实测）

| 验收项 | 命令 | 结果 |
| --- | --- | --- |
| debug 构建 | `:app:assembleDebug` | 成功，`app-debug.apk` **10.44 MB** |
| app 单测 | `:app:testDebugUnitTest` | 通过，7 个测试类 / **46 用例** |
| Android Lint | `:app:lintDebug` | **0 errors / 3 warnings**（均为有意保留） |
| release 构建 | `:app:assembleRelease` | 成功，R8 后未签名包 **1.32 MB** |
| 包信息 | `aapt2 dump badging` | 包名/versionCode/versionName/minSdk/targetSdk/label/launchable 与原包一致 |

---

## 四、重写成果与后续维护

`:core:*` 与 `:app` 的 Kotlin 重写均已完成（M2）：

| 层 | 内容 | 状态 |
| --- | --- | --- |
| core | `model` / `domain` / `data` 三模块（43 个主源码文件 + 18 个测试类） | ✅ 完成 |
| app 入口与装配 | `AppInfo` / `ServiceLocator` / `MouthpieceApp` / `MainActivity` / `ui/theme` / `ui/Tab` | ✅ 完成 |
| app VM | `MainUiState` / `MainViewModel` / History / Persona / Settings VM / `VmFactory` | ✅ 完成 |
| app 推送 | `push/*`（`PushTime` / `DailyTip` / `DailyTipCatalog` / `PushNotifier` / `PushScheduler` / `DailyPushWorker`） | ✅ 完成 |
| app UI | `ui/AppRoot` 真实集成 + `ui/components`（12 个通用组件）+ `ui/screens`（5 个屏幕） | ✅ 完成 |
| 测试与质量 | core 160 用例、app 46 用例、Lint 0 errors / 3 warnings | ✅ 通过 |
| 发布产物 | debug APK 10.44 MB；release 未签名包 1.32 MB | ✅ 通过 |

后续修改的硬约束（[`../改进计划.md`](../改进计划.md) §5 并行契约）：不改包名 / 版本 / SDK / 业务规则 / 数据格式 / 中文文案；不新增运行时依赖；屏幕只接收「状态 + 回调」、不持有 ViewModel；改 UI 前先读 [`../docs/05-功能规则清单.md`](../docs/05-功能规则清单.md)（行为规则与验收清单）与 [`../docs/07-源码完整性与已知限制.md`](../docs/07-源码完整性与已知限制.md)。反编译 Java 只作检索参考（`src/reference/java/`），仓库根 `../source/`（104 文件）是唯一行为参考。

> **模拟器冒烟已完成（2026-11-22）**：在 Android 16（API 36）x86_64 模拟器上验证了安装/启动、生成（离线 + mock AI 成功/失败/缓存/重试/安全拦截）、计费、历史、档案、设置、推送（含权限弹窗与预览通知）、分享卡片、外部文本、持久化与清空，全程无崩溃 / 无 ANR；详见本地 `deliverables/emulator-smoke/模拟器冒烟测试报告.md`（测试证据不入库）。**真机行为**（真实服务商网络、到点推送、省电策略）仍需接设备补测。`MainViewModel` 的生成流程（并发、计费时机、错误收集）验收依据见 [`../docs/05-功能规则清单.md`](../docs/05-功能规则清单.md) §5.2。

---

## 五、关键版本（勿随意改动）

```
AGP            8.12.0
Gradle         8.14.3（gradle/wrapper/gradle-wrapper.properties）
Kotlin         2.1.20
Java           17
compileSdk     36
minSdk         26
targetSdk      36
```

Compose 版本是**显式指定**的（原项目没有用 BOM）：`ui / foundation / runtime / animation = 1.8.0`、`material3 = 1.3.2`、`material-icons-core = 1.7.8`。

> 观测到的 compose 版本是 `1.8.0`，而 `compose-bom:2025.05.00` 对应 `1.8.1`、`2025.04.00` 对应 `1.7.8`，都对不上 —— 所以原项目是逐个显式指定版本的。
