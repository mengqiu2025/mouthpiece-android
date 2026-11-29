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

# ---------- 工具链探测（scripts/lib/toolchain.sh，build / check / release 共用） ----------
source "${SCRIPT_DIR}/lib/toolchain.sh"
init_toolchain

# ---------- 检查 ----------
require_gradlew "${ANDROID_PROJECT}"
cd "${ANDROID_PROJECT}"
GRADLEW="${ANDROID_PROJECT}/gradlew"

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
