#!/usr/bin/env bash
# =============================================================================
# 嘴替（mouthpiece）本地一键构建脚本
#
# 用法（在仓库任意位置执行均可）：
#   bash scripts/build.sh                 # 构建 debug APK（默认）
#   bash scripts/build.sh --clean         # 先 clean 再构建 debug APK
#   bash scripts/build.sh --release       # 构建 release APK
#                                         #   —— 未配置签名时产物为未签名包，属预期降级
#   bash scripts/build.sh --help          # 查看帮助
#
# 环境要求：JDK 17 + Android SDK（platform-36 / build-tools 36.0.0）。
#   JDK 探测顺序：$JAVA_HOME → 常见安装目录 → PATH 上的 java
#   SDK 探测顺序：$ANDROID_HOME → $ANDROID_SDK_ROOT → android-project/local.properties
#                 → 常见安装目录
#   Windows 盘符路径（D:/... 或 D:\...）会自动转成 Git Bash 可识别的 /d/... 形式。
# 详细说明见 scripts/README.md。
# =============================================================================
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "${SCRIPT_DIR}/.." && pwd)"
ANDROID_PROJECT="${REPO_ROOT}/android-project"

usage() {
  cat <<'EOF'
用法：bash scripts/build.sh [选项]

选项：
  --clean      构建前先执行 Gradle clean（删除 build/ 产物）
  --release    构建 release APK（未配置签名时产物为 app-release-unsigned.apk）
  -h, --help   显示本帮助

环境变量（均可选，脚本会自动探测）：
  JAVA_HOME      JDK 17 安装目录
  ANDROID_HOME   Android SDK 目录

示例：
  bash scripts/build.sh                  # 构建 debug APK
  bash scripts/build.sh --clean          # clean + debug
  bash scripts/build.sh --release        # 构建 release APK

产物：
  android-project/app/build/outputs/apk/debug/app-debug.apk
  android-project/app/build/outputs/apk/release/app-release*.apk
EOF
}

# ---------- 参数解析 ----------
CLEAN=0
RELEASE=0
for arg in "$@"; do
  case "${arg}" in
    --clean)   CLEAN=1 ;;
    --release) RELEASE=1 ;;
    --help|-h) usage; exit 0 ;;
    *)
      echo "错误：未知参数 ${arg}" >&2
      echo "用 bash scripts/build.sh --help 查看用法" >&2
      exit 2
      ;;
  esac
done

# ---------- 工具链探测 ----------
# Windows 盘符路径（D:/... 或 D:\...）→ MSYS / Git Bash 的 /d/... 形式；其余原样返回
to_posix_path() {
  local path_value="$1"
  if [[ "${path_value}" =~ ^([A-Za-z]):[\\/](.*)$ ]]; then
    local drive rest
    drive="$(printf '%s' "${BASH_REMATCH[1]}" | tr '[:upper:]' '[:lower:]')"
    rest="${BASH_REMATCH[2]}"
    rest="${rest//\\//}"
    printf '/%s/%s\n' "${drive}" "${rest}"
  else
    printf '%s\n' "${path_value}"
  fi
}

# 输出 JDK 目录；PATH 上已有可用 java 时输出空行（不覆盖 JAVA_HOME）
find_java_home() {
  local candidate
  if [ -n "${JAVA_HOME:-}" ]; then
    candidate="$(to_posix_path "${JAVA_HOME}")"
    if [ -x "${candidate}/bin/java" ] || [ -x "${candidate}/bin/java.exe" ]; then
      printf '%s\n' "${candidate}"
      return 0
    fi
  fi
  for candidate in \
    "/usr/lib/jvm/java-17-openjdk-amd64" \
    "/usr/lib/jvm/temurin-17-jdk-amd64" \
    "/usr/lib/jvm/java-17-openjdk" \
    "/Library/Java/JavaVirtualMachines/temurin-17.jdk/Contents/Home" \
    "/opt/homebrew/opt/openjdk@17" \
    "D:/mouthpiece/.toolchain/jdk/jdk-17.0.20.1+1" \
    "C:/Program Files/Eclipse Adoptium"/*17* \
    "${HOME}/.jdks"/*17*; do
    candidate="$(to_posix_path "${candidate}")"
    if [ -d "${candidate}" ] && { [ -x "${candidate}/bin/java" ] || [ -x "${candidate}/bin/java.exe" ]; }; then
      printf '%s\n' "${candidate}"
      return 0
    fi
  done
  if command -v java >/dev/null 2>&1; then
    printf '\n'
    return 0
  fi
  return 1
}

# 输出 Android SDK 目录；找不到时返回非 0
find_android_sdk() {
  local var_name var_value candidate
  for var_name in ANDROID_HOME ANDROID_SDK_ROOT; do
    eval "var_value=\${${var_name}:-}"
    if [ -n "${var_value}" ]; then
      candidate="$(to_posix_path "${var_value}")"
      if [ -d "${candidate}" ]; then
        printf '%s\n' "${candidate}"
        return 0
      fi
    fi
  done

  # android-project/local.properties（不入库，本机首次构建前由 Android Studio 或手工创建）
  if [ -f "${ANDROID_PROJECT}/local.properties" ]; then
    candidate="$(sed -n 's/^[[:space:]]*sdk\.dir[[:space:]]*=[[:space:]]*//p' "${ANDROID_PROJECT}/local.properties" | head -n 1 | tr -d '\r')"
    if [ -n "${candidate}" ]; then
      candidate="$(to_posix_path "${candidate}")"
      if [ -d "${candidate}" ]; then
        printf '%s\n' "${candidate}"
        return 0
      fi
    fi
  fi

  for candidate in \
    "${HOME}/Android/Sdk" \
    "${HOME}/Library/Android/sdk" \
    "/usr/local/lib/android/sdk" \
    "D:/mouthpiece/.toolchain/android-sdk" \
    "C:/Users/${USER:-}/AppData/Local/Android/Sdk"; do
    candidate="$(to_posix_path "${candidate}")"
    if [ -d "${candidate}" ]; then
      printf '%s\n' "${candidate}"
      return 0
    fi
  done
  return 1
}

JAVA_HOME_DETECTED="$(find_java_home || true)"
if [ -n "${JAVA_HOME_DETECTED}" ]; then
  export JAVA_HOME="${JAVA_HOME_DETECTED}"
  export PATH="${JAVA_HOME}/bin:${PATH}"
fi

ANDROID_HOME_DETECTED="$(find_android_sdk || true)"
if [ -n "${ANDROID_HOME_DETECTED}" ]; then
  export ANDROID_HOME="${ANDROID_HOME_DETECTED}"
  export ANDROID_SDK_ROOT="${ANDROID_HOME}"
fi

command -v java >/dev/null 2>&1 || {
  echo "错误：未找到 java。请安装 JDK 17，或设置 JAVA_HOME 指向 JDK 17 目录。" >&2
  exit 1
}

if [ -z "${ANDROID_HOME:-}" ] || [ ! -d "${ANDROID_HOME}" ]; then
  echo "错误：未找到 Android SDK（需要 platform-36 / build-tools 36.0.0）。" >&2
  echo "      请设置 ANDROID_HOME，或在 android-project/local.properties 中写：sdk.dir=<SDK 路径>" >&2
  exit 1
fi

# ---------- 构建 ----------
cd "${ANDROID_PROJECT}"
GRADLEW="${ANDROID_PROJECT}/gradlew"
if [ ! -f "${GRADLEW}" ]; then
  echo "错误：找不到 ${GRADLEW}（Gradle Wrapper 未入库？）" >&2
  exit 1
fi
chmod +x "${GRADLEW}" 2>/dev/null || true
if [ ! -f "${ANDROID_PROJECT}/gradle/wrapper/gradle-wrapper.jar" ]; then
  echo "错误：缺少 gradle/wrapper/gradle-wrapper.jar，./gradlew 无法启动。" >&2
  echo "      请确认该文件已随仓库提交（.gitignore 需放行 gradle-wrapper.jar）。" >&2
  exit 1
fi

GRADLE_ARGS=(--console=plain --stacktrace)
if [ "${RELEASE}" -eq 1 ]; then
  TASKS=(":app:assembleRelease")
  APK_DIR="app/build/outputs/apk/release"
else
  TASKS=(":app:assembleDebug")
  APK_DIR="app/build/outputs/apk/debug"
fi
if [ "${CLEAN}" -eq 1 ]; then
  TASKS=("clean" "${TASKS[@]}")
fi

echo "==> JAVA_HOME    : ${JAVA_HOME:-（使用 PATH 上的 java）}"
echo "==> ANDROID_HOME : ${ANDROID_HOME}"
echo "==> Gradle 任务  : ${TASKS[*]}"
echo "==> 执行：./gradlew ${GRADLE_ARGS[*]} ${TASKS[*]}"
echo

"${GRADLEW}" "${GRADLE_ARGS[@]}" "${TASKS[@]}"

# ---------- 结果 ----------
echo
echo "==> 构建成功。产物："
shopt -s nullglob
APKS=("${ANDROID_PROJECT}/${APK_DIR}"/*.apk)
shopt -u nullglob
if [ ${#APKS[@]} -eq 0 ]; then
  echo "    （未找到 APK：${APK_DIR}/*.apk）"
else
  for apk in "${APKS[@]}"; do
    echo "    - ${apk}  ($(du -h "${apk}" | cut -f1))"
  done
fi
if [ "${RELEASE}" -eq 1 ] && [ ${#APKS[@]} -gt 0 ]; then
  if ! printf '%s\n' "${APKS[@]}" | grep -q '/app-release\.apk$'; then
    echo
    echo "    注意：release 未签名（未配置 keystore.properties）。"
    echo "    生成签名配置：cp keystore.properties.example keystore.properties，见文件内说明。"
  fi
fi
