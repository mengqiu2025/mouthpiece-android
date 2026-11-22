#!/usr/bin/env bash
# =============================================================================
# 嘴替（mouthpiece）本地一键检查脚本
#
# 默认执行（等价于 CI 的构建命令）：
#   :core:model:test  :core:domain:test  :core:data:test  :app:assembleDebug
#
# 用法（在仓库任意位置执行均可）：
#   bash scripts/check.sh               # 核心层单测 + app debug 构建
#   bash scripts/check.sh --app-tests   # 额外跑 :app:testDebugUnitTest（7 个测试类 / 46 用例）
#   bash scripts/check.sh --lint        # 额外跑 :app:lintDebug（较慢，只建议发布前跑）
#   bash scripts/check.sh --help        # 查看帮助
#
# 环境要求：JDK 17 + Android SDK（platform-36 / build-tools 36.0.0）。
#   Windows 盘符路径（D:/... 或 D:\...）会自动转成 Git Bash 可识别的 /d/... 形式。
# 详细说明见 scripts/README.md。
# =============================================================================
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "${SCRIPT_DIR}/.." && pwd)"
ANDROID_PROJECT="${REPO_ROOT}/android-project"

usage() {
  cat <<'EOF'
用法：bash scripts/check.sh [选项]

默认任务：
  ./gradlew :core:model:test :core:domain:test :core:data:test :app:assembleDebug

选项：
  --app-tests   额外执行 :app:testDebugUnitTest（3 个测试类 / 16 用例，纯 JVM，无需设备）
  --lint        额外执行 :app:lintDebug（较慢；报告见 android-project/app/build/reports/lint-results-debug.html）
  -h, --help    显示本帮助

环境变量（均可选，脚本会自动探测）：
  JAVA_HOME      JDK 17 安装目录
  ANDROID_HOME   Android SDK 目录

示例：
  bash scripts/check.sh              # 与 CI 完全一致
  bash scripts/check.sh --lint       # 加上 Android Lint
EOF
}

# ---------- 参数解析 ----------
APP_TESTS=0
LINT=0
for arg in "$@"; do
  case "${arg}" in
    --app-tests) APP_TESTS=1 ;;
    --lint)      LINT=1 ;;
    --help|-h)   usage; exit 0 ;;
    *)
      echo "错误：未知参数 ${arg}" >&2
      echo "用 bash scripts/check.sh --help 查看用法" >&2
      exit 2
      ;;
  esac
done

# ---------- 工具链探测（与 build.sh 保持一致） ----------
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

# ---------- 检查 ----------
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

TASKS=(
  ":core:model:test"
  ":core:domain:test"
  ":core:data:test"
  ":app:assembleDebug"
)
if [ "${APP_TESTS}" -eq 1 ]; then
  TASKS+=(":app:testDebugUnitTest")
fi
if [ "${LINT}" -eq 1 ]; then
  TASKS+=(":app:lintDebug")
fi

echo "==> JAVA_HOME    : ${JAVA_HOME:-（使用 PATH 上的 java）}"
echo "==> ANDROID_HOME : ${ANDROID_HOME}"
echo "==> Gradle 任务  : ${TASKS[*]}"
echo "==> 执行：./gradlew --console=plain --stacktrace ${TASKS[*]}"
echo

"${GRADLEW}" --console=plain --stacktrace "${TASKS[@]}"

# ---------- 结果 ----------
echo
echo "==> 检查全部通过。"
echo "    APK        : ${ANDROID_PROJECT}/app/build/outputs/apk/debug/app-debug.apk"
echo "    测试报告   : ${ANDROID_PROJECT}/core/*/build/reports/tests/（各模块分别生成）"
if [ "${LINT}" -eq 1 ]; then
  echo "    Lint 报告  : ${ANDROID_PROJECT}/app/build/reports/lint-results-debug.html"
fi
if [ "${APP_TESTS}" -eq 1 ]; then
  echo "    app 测试   : ${ANDROID_PROJECT}/app/build/reports/tests/testDebugUnitTest/"
fi
