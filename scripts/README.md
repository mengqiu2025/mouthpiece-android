# scripts — 本地一键构建 / 检查

给「不想记 Gradle 参数」的人准备的两个脚本。CI（`.github/workflows/ci.yml`）走的是同一组命令，**本地能过、CI 就能过**。

| 脚本 | 作用 | 等价命令 |
| --- | --- | --- |
| `scripts/build.sh` | 构建 APK（默认 debug，`--release` 构建 release） | `./gradlew :app:assembleDebug` |
| `scripts/check.sh` | 核心层单测 + app debug 构建（CI 门禁） | `./gradlew :core:model:test :core:domain:test :core:data:test :app:assembleDebug` |

---

## 一、环境要求

| 组件 | 版本 | 说明 |
| --- | --- | --- |
| JDK | **17** | 工程 `sourceCompatibility` / `targetCompatibility` / `jvmTarget` 都是 17 |
| Android SDK | **platform-36 + build-tools 35.0.0**（AGP 8.12 默认；本机工具链另有 36.0.0） | `compileSdk = 36`，缺 platform-36 会在编译期报错 |
| Gradle | **8.14.3（用仓库内 Wrapper）** | `./gradlew`，不需要全局安装 Gradle |

脚本会**自动探测**环境，探测顺序：

- JDK：`$JAVA_HOME` → 常见安装目录（含本机工具链 `D:/mouthpiece/.toolchain/jdk/jdk-17.0.20.1+1`）→ `PATH` 上的 `java`
- Android SDK：`$ANDROID_HOME` → `$ANDROID_SDK_ROOT` → `android-project/local.properties` 的 `sdk.dir` → 常见安装目录（含本机工具链 `D:/mouthpiece/.toolchain/android-sdk`）

> Windows 盘符路径（`D:/...` 或 `D:\...`）会被脚本自动转成 Git Bash 可识别的 `/d/...` 形式，所以
> `JAVA_HOME` / `ANDROID_HOME` 直接用 Windows 风格路径也没问题。

本机（Windows + Git Bash）也可以先手工导出变量再跑脚本：

```bash
export JAVA_HOME="D:/mouthpiece/.toolchain/jdk/jdk-17.0.20.1+1"
export ANDROID_HOME="D:/mouthpiece/.toolchain/android-sdk"
```

> `android-project/local.properties` 是**本机文件、不入库**。新环境第一次构建前，用 Android Studio 打开 `android-project/` 会自动生成，或手工写一行：
> `sdk.dir=D:/mouthpiece/.toolchain/android-sdk`（Windows 路径用 `/` 或 `\\`）。

---

## 二、常用命令

```bash
# 构建 debug APK
bash scripts/build.sh

# 清干净后重新构建（排查缓存/增量构建问题时用）
bash scripts/build.sh --clean

# 构建 release APK（未配置签名时为未签名包，见下文「签名」）
bash scripts/build.sh --release

# 提交前检查：核心层单测 + app debug 构建（与 CI 完全一致）
bash scripts/check.sh

# 额外跑 Android Lint（较慢，发布前跑）
bash scripts/check.sh --lint

# 额外跑 :app 单元测试（3 个测试类 / 16 用例：PushTimeTest、DailyTipCatalogTest、MainUiStateTest）
bash scripts/check.sh --app-tests
```

### 可执行权限

脚本本身是纯 bash，**任何平台都可以用 `bash scripts/xxx.sh` 调用**，不依赖可执行位。
如果希望在 Linux / macOS / Git Bash 里直接 `./scripts/check.sh`，先加一次可执行位：

```bash
chmod +x scripts/build.sh scripts/check.sh
```

Windows 上 Git 默认不跟踪文件模式（`core.filemode`），可执行位可能不会随仓库提交；CI 里则显式执行了 `chmod +x android-project/gradlew`。所以**统一用 `bash scripts/...` 最稳**。

---

## 三、产物与报告

| 内容 | 路径 |
| --- | --- |
| debug APK | `android-project/app/build/outputs/apk/debug/app-debug.apk`（当前实测 10.34 MB） |
| release APK | `android-project/app/build/outputs/apk/release/`（已签名：`app-release.apk`；未签名：`app-release-unsigned.apk`，当前实测 1.29 MB） |
| 单元测试报告 | `android-project/core/*/build/reports/tests/` |
| app 单测报告（`--app-tests`） | `android-project/app/build/reports/tests/testDebugUnitTest/`（3 个测试类 / 16 用例） |
| Lint 报告（`--lint`） | `android-project/app/build/reports/lint-results-debug.html`（当前 0 errors / 3 warnings） |

CI 会把 `app-debug.apk` 作为 Actions artifact 上传（保留 14 天），构建失败时额外上传测试报告。

---

## 四、签名（release 构建）

`app/build.gradle.kts` 里有 release 签名骨架，读取顺序：

1. `android-project/keystore.properties`
2. 仓库根目录 `keystore.properties`（模板：`keystore.properties.example`）

**两个文件都不存在时不报错，release 构建自动降级为「未签名包」**：

```
app-release-unsigned.apk
```

此时 `assembleDebug` 完全不受影响。要出正式签名包：

```bash
# 1. 生成密钥库（一次性；注意别覆盖已有正式签名）
keytool -genkeypair -v -keystore release.keystore -alias mouthpiece \
  -keyalg RSA -keysize 2048 -validity 10000

# 2. 从模板复制配置并填写（该文件已在 .gitignore 中，不会入库）
cp keystore.properties.example keystore.properties
#   storeFile=release.keystore
#   storePassword=***
#   keyAlias=mouthpiece
#   keyPassword=***

# 3. 构建签名 release 包
bash scripts/build.sh --release
```

> `keystore.properties` / `release.keystore` **不要提交**。`storeFile` 的相对路径按 `keystore.properties` 所在目录解析。

---

## 五、故障排查

| 现象 | 原因 / 处理 |
| --- | --- |
| `错误：未找到 java` | 设置 `JAVA_HOME` 指向 JDK 17；`java -version` 确认主版本是 17 |
| `错误：未找到 Android SDK` | 设置 `ANDROID_HOME`，或写 `android-project/local.properties` 的 `sdk.dir` |
| `SDK location not found`（Gradle 报错） | 同上；CI 里由 `android-actions/setup-android` 提供 |
| `错误：缺少 gradle/wrapper/gradle-wrapper.jar` | wrapper jar 未入库：确认 `.gitignore` 已放行 `**/gradle/wrapper/gradle-wrapper.jar` 并提交该文件 |
| `Could not create service of type ...` / 文件锁冲突 | 本工程约定 `org.gradle.parallel=false` 且**同一时刻只有一个人跑 Gradle**；等上一个构建结束再跑 |
| `Unsupported class file major version` | JDK 版本不对（需要 17），检查 `JAVA_HOME` 是否指到了 21+ 或 11 |
| 依赖下载超时 | 首次构建要下载依赖；网络慢时可重试，或配置 Maven 镜像（不要改 `libs.versions.toml` 版本） |
