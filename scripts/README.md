# scripts — 本地一键构建 / 检查 / 发版

给「不想记 Gradle 参数」的人准备的一组脚本。CI（`.github/workflows/ci.yml`）走的是同一组命令，**本地能过、CI 就能过**；发版则用 `release.sh` 一条命令走完「改版本号 → 测试/Lint → 签名构建 → 校验 APK → 回填文档 → 提交 → 打 tag → push → GitHub Release」。

| 脚本 | 作用 | 等价命令 / 说明 |
| --- | --- | --- |
| `scripts/build.sh` | 构建 APK（默认 debug，`--release` 构建 release） | `./gradlew :app:assembleDebug` |
| `scripts/check.sh` | 核心层单测 + app debug 构建（CI 门禁） | `./gradlew :core:model:test :core:domain:test :core:data:test :app:assembleDebug` |
| `scripts/release.sh` | 一键发版（版本号 → 测试/Lint → release 构建 → APK 校验 → README 回填 → commit/tag/push → GitHub Release） | 完整流程 / 回滚见 [docs/09-发版流程.md](../docs/09-发版流程.md) |
| `scripts/update_version.py` | 版本号与文档版本引用同步（`--dry-run` / `--print-current` / `--backfill-apk`） | `python scripts/update_version.py --help` |
| `scripts/lib/toolchain.sh` | 上面三个 `.sh` 共用的 JDK / Android SDK 探测逻辑（被 `source` 引用，不单独执行） | — |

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
>
> 探测逻辑集中在 [`scripts/lib/toolchain.sh`](lib/toolchain.sh)，由 `build.sh` / `check.sh` / `release.sh` 共用，避免三份拷贝各自漂移。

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

# ---- 发版（详细流程 / 回滚见 docs/09-发版流程.md）----
# 1) 先 dry-run：静态预检 + 打印完整计划（不写文件 / 不构建 / 不提交 / 不联网）
bash scripts/release.sh --version 0.1.7 --dry-run

# 2) 正式发版（需要 JAVA_HOME / ANDROID_HOME / keystore.properties / GITHUB_TOKEN，见 §五）
bash scripts/release.sh --version 0.1.7 --notes /tmp/release-notes-v0.1.7.md

# 只打 tag 不发布 GitHub Release（不需要 GITHUB_TOKEN）
bash scripts/release.sh --version 0.1.7 --skip-publish
```

### 可执行权限

脚本本身是纯 bash，**任何平台都可以用 `bash scripts/xxx.sh` 调用**，不依赖可执行位。
如果希望在 Linux / macOS / Git Bash 里直接 `./scripts/check.sh`，先加一次可执行位：

```bash
chmod +x scripts/build.sh scripts/check.sh scripts/release.sh scripts/update_version.py
```

Windows 上 Git 默认不跟踪文件模式（`core.filemode`），可执行位可能不会随仓库提交；CI 里则显式执行了 `chmod +x android-project/gradlew`。所以**统一用 `bash scripts/...` 最稳**。

---

## 三、产物与报告

| 内容 | 路径 |
| --- | --- |
| debug APK | `android-project/app/build/outputs/apk/debug/app-debug.apk`（当前实测 10.58 MB） |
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

## 五、发版（release.sh）

一条命令完成「改版本号 → 测试 + Lint → 签名构建 → APK 校验 → README 回填 → commit → annotated tag → push → GitHub Release + 上传 APK」。**完整说明、手动步骤对照、回滚与 FAQ 见 [docs/09-发版流程.md](../docs/09-发版流程.md)。**

### 5.1 前置条件（四件套）

| 条件 | 说明 |
| --- | --- |
| JDK 17 + Android SDK（build-tools 36.0.0） | 与构建 / 检查脚本相同，自动探测 |
| `keystore.properties` + 密钥库 | 见上文「四、签名」；两者都不入库，**务必备份密钥库**（丢失将无法覆盖升级） |
| `GITHUB_TOKEN` | 有 repo（Contents: Read and write）权限的 PAT；只放环境变量，不写盘。创建方式见 docs/09 §2.3 |
| main 分支 + 干净工作区 | 发版 commit 只包含版本与文档同步，便于 review / 回滚 |

```bash
# 当前终端（Git Bash）设置环境变量
export JAVA_HOME="D:/mouthpiece/.toolchain/jdk/jdk-17.0.20.1+1"
export ANDROID_HOME="D:/mouthpiece/.toolchain/android-sdk"
export GITHUB_TOKEN="github_pat_xxx"   # 只发 tag 时可不设，改用 --skip-publish
```

### 5.2 发版流程

```bash
# 1) dry-run：静态预检 + 逐行版本改写预览 + 完整计划（不写文件 / 不构建 / 不联网）
bash scripts/release.sh --version 0.1.7 --dry-run

# 2) 正式发版（发版说明会作为 tag 消息 + Release 正文；脚本自动追加 SHA-256 等文件校验）
bash scripts/release.sh --version 0.1.7 --notes /tmp/release-notes-v0.1.7.md

# 其他选项
bash scripts/release.sh --version 0.1.7 --skip-publish     # 只 commit/tag/push，不建 Release
bash scripts/release.sh --version 0.1.7 --skip-tests       # 跳过测试 + Lint（不建议）
bash scripts/release.sh --help
```

### 5.3 脚本会改哪些版本引用

`update_version.py` 会同步：`build.gradle.kts`（versionCode 自动 +1 / versionName）、`AppInfo.kt`（3 个常量）、README 顶部状态行 + 下载链接版本 + 产物表头 + 包信息行、`docs/01` 的 AppInfo 行、`docs/05` 的「关于」行、`android-project/README.md` 的包信息行；构建完成后 `release.sh` 再把 README 产物表的 release APK 体积 / SHA-256 与下载链接体积回填成真实值。

单独使用（不整包发版时）：

```bash
python scripts/update_version.py --version 0.1.7 --dry-run        # 只看会改什么
python scripts/update_version.py --version 0.1.7                  # 实际修改
python scripts/update_version.py --print-current                  # 输出「0.1.6 6」
python scripts/update_version.py --backfill-apk android-project/app/build/outputs/apk/release/app-release.apk
```

### 5.4 回滚速查

| 场景 | 操作 |
| --- | --- |
| 还没 commit | `git checkout -- README.md android-project/app/build.gradle.kts android-project/app/src/main/java/com/mouthpiece/app/AppInfo.kt docs/01-架构与模块.md docs/05-功能规则清单.md android-project/README.md` |
| commit/tag 已建未 push | `git tag -d vX.Y.Z`，再 `git revert <commit>`（保留历史）或 `git reset --hard HEAD~1` |
| 已发布 Release | 优先发补丁版本；必须撤回时删除 GitHub Release + 远端 tag，再 revert commit，详见 docs/09 §五 |
| 附件上传失败 | 到 Release 页面手动上传 APK，或按脚本打印的 curl 命令重传 |

> 更详细的前置条件、GITHUB_TOKEN 创建、手动命令对照与 FAQ 见 [docs/09-发版流程.md](../docs/09-发版流程.md)。

---

## 六、故障排查

| 现象 | 原因 / 处理 |
| --- | --- |
| `错误：未找到 java` | 设置 `JAVA_HOME` 指向 JDK 17；`java -version` 确认主版本是 17 |
| `错误：未找到 Android SDK` | 设置 `ANDROID_HOME`，或写 `android-project/local.properties` 的 `sdk.dir` |
| `SDK location not found`（Gradle 报错） | 同上；CI 里由 `android-actions/setup-android` 提供 |
| `错误：缺少 gradle/wrapper/gradle-wrapper.jar` | wrapper jar 未入库：确认 `.gitignore` 已放行 `**/gradle/wrapper/gradle-wrapper.jar` 并提交该文件 |
| `Could not create service of type ...` / 文件锁冲突 | 本工程约定 `org.gradle.parallel=false` 且**同一时刻只有一个人跑 Gradle**；等上一个构建结束再跑 |
| `Unsupported class file major version` | JDK 版本不对（需要 17），检查 `JAVA_HOME` 是否指到了 21+ 或 11 |
| 依赖下载超时 | 首次构建要下载依赖；网络慢时可重试，或配置 Maven 镜像（不要改 `libs.versions.toml` 版本） |
| `错误：工作区不干净（N 项改动）` | 发版要求干净工作区（含未跟踪文件）：先提交或 `git stash -u`；`--dry-run` 下只警告不中止 |
| `错误：必须在 main 分支发版` | `git switch main`；detached HEAD 也属于这种情况 |
| `错误：目标版本 … 必须大于当前版本` | 目标版本必须递增；同版本重发 / 降级会被拒绝 |
| `错误：tag vX.Y.Z 已存在` | 本地：`git tag -d vX.Y.Z`；远端：`git push origin :refs/tags/vX.Y.Z`；或换版本号 |
| `GITHUB_TOKEN` 未设置 / `HTTP 401`、`403` | token 无效 / 过期 / 权限不足：在**当前终端** export，fine-grained 需要 Contents: Read and write；只打 tag 可加 `--skip-publish` |
| 只生成 `app-release-unsigned.apk` | Gradle 没读到 `keystore.properties`，检查位置与字段（见 §四） |
| `APK versionName / versionCode 不符` | 先改版本再构建（发版脚本自动保证）；手工流程可 `bash scripts/build.sh --clean` 或 `./gradlew --rerun-tasks :app:assembleRelease` |
| `apksigner.bat` 报 `JAVA_HOME is not set` | Windows 的 `.bat` 需要 Windows 风格 `JAVA_HOME`；发版脚本改用 `java -jar .../lib/apksigner.jar` 规避，手工执行时也建议这样 |
