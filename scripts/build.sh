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

# ---------- 工具链探测（scripts/lib/toolchain.sh，build / check / release 共用） ----------
source "${SCRIPT_DIR}/lib/toolchain.sh"
init_toolchain

# ---------- 构建 ----------
require_gradlew "${ANDROID_PROJECT}"
cd "${ANDROID_PROJECT}"
GRADLEW="${ANDROID_PROJECT}/gradlew"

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
