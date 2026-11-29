#!/usr/bin/env bash
# =============================================================================
# 嘴替（mouthpiece）一键发版脚本
#
# 一条命令完成：改版本号 → 跑测试 + Lint → 构建签名 release 包 → 校验 APK
# → 回填 README 产物表 → 提交 + 打 annotated tag → push → 创建 GitHub Release 并上传 APK。
#
# 用法（在仓库任意位置执行均可）：
#   bash scripts/release.sh --version 0.1.7
#   bash scripts/release.sh --version 0.1.7 --notes release-notes/v0.1.7.md
#   bash scripts/release.sh --version 0.1.7 --dry-run          # 只做静态预检 + 打印计划
#   bash scripts/release.sh --version 0.1.7 --skip-tests       # 跳过测试（不建议）
#   bash scripts/release.sh --version 0.1.7 --skip-publish     # 只提交 + 打 tag + push，不建 Release
#   bash scripts/release.sh --help
#
# 前置条件（详见 docs/09-发版流程.md）：
#   * 当前在 main 分支、工作区干净（--dry-run 允许脏工作区，仅警告）
#   * JDK 17 + Android SDK（build-tools 含 apksigner / aapt2；脚本会自动探测）
#   * release 签名：仓库根或 android-project/ 下的 keystore.properties（不入库）
#   * 发布 GitHub Release 时：GITHUB_TOKEN 环境变量（PAT，repo/Contents 写权限；绝不写盘/入库）
#
# 失败即停；tag / Release 已存在时中止；--dry-run 不写文件、不提交、不推送、不联网。
# =============================================================================
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "${SCRIPT_DIR}/.." && pwd)"
ANDROID_PROJECT="${REPO_ROOT}/android-project"
UPDATE_VERSION_PY="${SCRIPT_DIR}/update_version.py"
DEFAULT_REPO_SLUG="mengqiu2025/mouthpiece-android"
GITHUB_API_BASE="https://api.github.com"
GITHUB_UPLOAD_BASE="https://uploads.github.com"
EXPECTED_PACKAGE="com.mouthpiece.app"
# 版本升级会改动的文件（用于提交前校验「没有预期外的改动」）
EXPECTED_FILES=(
  "README.md"
  "android-project/app/build.gradle.kts"
  "android-project/app/src/main/java/com/mouthpiece/app/AppInfo.kt"
  "docs/01-架构与模块.md"
  "docs/05-功能规则清单.md"
  "android-project/README.md"
)

# 子 Python 统一 UTF-8 输出，避免 Windows 控制台 / 管道编码不一致导致中文乱码
export PYTHONUTF8=1
export PYTHONIOENCODING=utf-8

VERSION=""
NOTES_FILE=""
DRY_RUN=0
SKIP_TESTS=0
SKIP_PUBLISH=0

TMP_DIR=""
KEYSTORE_PROPS=""
KEYSTORE_FILE=""
REPO_SLUG=""
PYTHON_BIN=""
CUR_VERSION=""
CUR_CODE=""
NEW_CODE=""
DATE_STR=""
EFFECTIVE_NOTES=""
NOTES_ABS=""
APK_PATH=""
SIZE_BYTES=""
SIZE_MB=""
SHA256_HEX=""

# ---------------------------------------------------------------------------
# 日志
# ---------------------------------------------------------------------------
info() { printf '%s\n' "$*"; }
step() { printf '\n==> %s\n' "$*"; }
warn() { printf '警告：%s\n' "$*" >&2; }
hint() { printf '      %s\n' "$*" >&2; }
die() {
  printf '错误：%s\n' "$*" >&2
  exit 1
}

cleanup() {
  if [ -n "${TMP_DIR:-}" ]; then
    rm -rf "${TMP_DIR}" 2>/dev/null || true
  fi
}
trap cleanup EXIT

ensure_tmp() {
  if [ -z "${TMP_DIR}" ]; then
    TMP_DIR="$(mktemp -d 2>/dev/null || mktemp -d -t mouthpiece-release)" || die "无法创建临时目录（mktemp 失败）"
  fi
}

usage() {
  cat <<'EOF'
用法：bash scripts/release.sh --version X.Y.Z [选项]

必填：
  --version X.Y.Z     目标版本号（必须大于当前 versionName；versionCode 自动 = 当前值 + 1）

选项：
  --notes FILE        发版说明文件（内容同时用于 annotated tag 消息与 GitHub Release 正文）；
                      不指定时自动生成一段中文发版说明模板
  --dry-run           只做静态预检并打印完整计划：不写文件、不构建、不提交、不推送、不联网
  --skip-tests        跳过单元测试 + Android Lint（不建议；仅用于测试已单独跑过的情况）
  --skip-publish      不创建 GitHub Release（仍会提交、打 tag、push），也就不需要 GITHUB_TOKEN
  -h, --help          显示本帮助

前置条件：
  * main 分支且工作区干净（--dry-run 下脏工作区只警告）
  * JDK 17 + Android SDK（脚本自动探测 JAVA_HOME / ANDROID_HOME）
  * keystore.properties（仓库根或 android-project/ 下，不入库）指向有效签名密钥库
  * GITHUB_TOKEN：有 repo / Contents 写权限的 PAT（只在环境变量里，不写盘）

示例：
  bash scripts/release.sh --version 0.1.7 --dry-run
  bash scripts/release.sh --version 0.1.7 --notes release-notes/v0.1.7.md
  bash scripts/release.sh --version 0.1.7 --skip-publish

完整流程、前置条件、回滚与常见问题见 docs/09-发版流程.md。
EOF
}

# ---------------------------------------------------------------------------
# 参数解析
# ---------------------------------------------------------------------------
while [ $# -gt 0 ]; do
  case "$1" in
    --version)
      [ $# -ge 2 ] || die "--version 需要一个版本号参数（例如 --version 0.1.7）"
      VERSION="$2"
      shift 2
      ;;
    --version=*)
      VERSION="${1#*=}"
      shift
      ;;
    --notes)
      [ $# -ge 2 ] || die "--notes 需要一个发版说明文件路径"
      NOTES_FILE="$2"
      shift 2
      ;;
    --notes=*)
      NOTES_FILE="${1#*=}"
      shift
      ;;
    --dry-run)
      DRY_RUN=1
      shift
      ;;
    --skip-tests)
      SKIP_TESTS=1
      shift
      ;;
    --skip-publish)
      SKIP_PUBLISH=1
      shift
      ;;
    --help|-h)
      usage
      exit 0
      ;;
    *)
      printf '错误：未知参数 %s\n' "$1" >&2
      printf '用 bash scripts/release.sh --help 查看用法\n' >&2
      exit 2
      ;;
  esac
done

[ -n "${VERSION}" ] || {
  printf '错误：必须指定 --version X.Y.Z\n' >&2
  printf '用 bash scripts/release.sh --help 查看用法\n' >&2
  exit 2
}

# ---------------------------------------------------------------------------
# 小工具
# ---------------------------------------------------------------------------
version_gt() { # $1 > $2（三段数字版本比较）
  local left="$1" right="$2" i
  local -a left_parts=() right_parts=()
  IFS='.' read -r -a left_parts <<< "$left"
  IFS='.' read -r -a right_parts <<< "$right"
  for i in 0 1 2; do
    if (( 10#${left_parts[i]} > 10#${right_parts[i]} )); then return 0; fi
    if (( 10#${left_parts[i]} < 10#${right_parts[i]} )); then return 1; fi
  done
  return 1
}

sha256_of() { # 输出小写十六进制 SHA-256
  local target="$1"
  if command -v sha256sum >/dev/null 2>&1; then
    sha256sum "$target" | awk '{print $1}'
  elif command -v shasum >/dev/null 2>&1; then
    shasum -a 256 "$target" | awk '{print $1}'
  else
    "$PYTHON_BIN" - "$target" <<'PY'
import hashlib, sys
with open(sys.argv[1], "rb") as fh:
    print(hashlib.sha256(fh.read()).hexdigest())
PY
  fi
}

detect_python() {
  local candidate
  for candidate in python python3; do
    if command -v "$candidate" >/dev/null 2>&1 \
      && "$candidate" -c 'import sys; raise SystemExit(0 if sys.version_info >= (3, 8) else 1)' >/dev/null 2>&1; then
      printf '%s\n' "$candidate"
      return 0
    fi
  done
  return 1
}

detect_repo_slug() {
  local url
  url="$(git -C "${REPO_ROOT}" remote get-url origin 2>/dev/null || true)"
  case "${url}" in
    https://github.com/*) url="${url#https://github.com/}" ;;
    git@github.com:*) url="${url#git@github.com:}" ;;
    ssh://git@github.com/*) url="${url#ssh://git@github.com/}" ;;
    *) printf '%s\n' "${DEFAULT_REPO_SLUG}"; return 0 ;;
  esac
  url="${url%.git}"
  printf '%s\n' "${url}"
}

find_build_tools() {
  local base="${ANDROID_HOME}/build-tools" candidate best=""
  [ -d "${base}" ] || return 1

  # 优先 36.0.0（本仓库约定版本）
  if [ -d "${base}/36.0.0" ] \
    && { [ -f "${base}/36.0.0/lib/apksigner.jar" ] || [ -x "${base}/36.0.0/apksigner" ]; } \
    && { [ -f "${base}/36.0.0/aapt2" ] || [ -f "${base}/36.0.0/aapt2.exe" ]; }; then
    printf '%s\n' "${base}/36.0.0"
    return 0
  fi

  # 退而求其次：取版本号最高的可用 build-tools
  for candidate in "${base}"/*; do
    [ -d "${candidate}" ] || continue
    { [ -f "${candidate}/aapt2" ] || [ -f "${candidate}/aapt2.exe" ]; } || continue
    { [ -f "${candidate}/lib/apksigner.jar" ] || [ -x "${candidate}/apksigner" ]; } || continue
    if [ -z "${best}" ]; then
      best="${candidate}"
    elif [ "$(printf '%s\n%s\n' "$(basename "${best}")" "$(basename "${candidate}")" | sort -V | tail -n 1)" = "$(basename "${candidate}")" ]; then
      best="${candidate}"
    fi
  done
  [ -n "${best}" ] || return 1
  printf '%s\n' "${best}"
}

render_default_notes() {
  local cur_version="$1" cur_code="$2" new_version="$3" new_code="$4" date_str="$5"
  cat <<EOF
嘴替 v${new_version} 发版（${date_str}）

版本号：versionName ${new_version} / versionCode ${new_code}（原 ${cur_version} / ${cur_code}）。
包名 com.mouthpiece.app、minSdk 26、targetSdk 36、中文文案与数据格式保持不变。

本次内容：
- 用 --notes <文件> 可指定本版更新要点；未指定时使用本自动模板（建议补全后再发版）。
- 构建产物：app-release.apk（R8 + 本地 release 签名），作为本 Release 附件上传。

安装：下载附件 mouthpiece-v${new_version}-release.apk → 允许「安装未知来源应用」→ 安装（Android 8.0+）。
签名与原始 v0.1.4 不同：手机上仍为原始 v0.1.4 的用户需先卸载再安装（会清空本地数据）；装过重建版的可覆盖升级。
EOF
}

# ---------------------------------------------------------------------------
# 预检：参数 / Git / 工具链 / 签名 / 版本 / tag / Release / token / notes
# ---------------------------------------------------------------------------
preflight() {
  [[ "${VERSION}" =~ ^(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)$ ]] \
    || die "版本号格式不合法：${VERSION}（要求 X.Y.Z，每段为不以 0 开头的非负整数，例如 0.1.7）"

  PYTHON_BIN="$(detect_python || true)"
  [ -n "${PYTHON_BIN}" ] || die "未找到 Python 3.8+（scripts/update_version.py 需要）。装好后重试：python --version"

  # 真实发版全程需要临时目录（apksigner / aapt2 输出、发版说明、API 响应），dry-run 不创建
  if [ "${DRY_RUN}" -eq 0 ]; then
    ensure_tmp
  fi

  [ -d "${REPO_ROOT}/.git" ] || die "${REPO_ROOT} 不是 Git 仓库（找不到 .git）。"
  [ -f "${UPDATE_VERSION_PY}" ] || die "缺少 ${UPDATE_VERSION_PY}（发版脚本依赖它同步版本号）。"

  # ---- Git：分支 + 工作区 ----
  local branch dirty_count
  branch="$(git -C "${REPO_ROOT}" rev-parse --abbrev-ref HEAD 2>/dev/null || true)"
  [ "${branch}" = "main" ] || {
    if [ "${DRY_RUN}" -eq 1 ]; then
      warn "当前分支是「${branch}」而不是 main；正式发版要求 main（dry-run 继续）。"
    else
      die "必须在 main 分支发版（当前分支：${branch:-未知}，可能是 detached HEAD）。切回 main 后重试：git switch main"
    fi
  }

  local git_status=()
  mapfile -t git_status < <(git -C "${REPO_ROOT}" -c core.quotepath=false status --porcelain)
  dirty_count="${#git_status[@]}"
  if [ "${dirty_count}" -gt 0 ]; then
    if [ "${DRY_RUN}" -eq 1 ]; then
      warn "工作区有 ${dirty_count} 项未提交改动；--dry-run 不提交，继续静态检查（正式发版会在此中止）。"
      printf '%s\n' "${git_status[@]}" | head -n 10 | sed 's/^/      /' >&2
      [ "${dirty_count}" -le 10 ] || printf '      ...（共 %s 项）\n' "${dirty_count}" >&2
    else
      die "工作区不干净（${dirty_count} 项改动）。发版提交必须只包含版本与文档同步，请先提交或 git stash 后再重试。"
    fi
  fi
  if [ "${dirty_count}" -eq 0 ]; then
    info "Git 检查通过：分支 ${branch:-（未知）}，工作区干净。"
  else
    info "Git 检查：分支 ${branch:-（未知）}，工作区有 ${dirty_count} 项未提交改动（--dry-run 允许，正式发版会中止）。"
  fi

  # ---- 工具链（JDK 17 + Android SDK / build-tools） ----
  source "${SCRIPT_DIR}/lib/toolchain.sh"
  init_toolchain
  if [ "${DRY_RUN}" -eq 1 ]; then
    require_gradlew "${ANDROID_PROJECT}" --no-chmod
  else
    require_gradlew "${ANDROID_PROJECT}"
  fi

  local java_version_line java_major
  java_version_line="$(java -version 2>&1 | head -n 1)"
  java_major="$(printf '%s\n' "${java_version_line}" | sed -n 's/.*version "\([0-9][0-9]*\).*/\1/p')"
  if [ -n "${java_major}" ] && [ "${java_major}" != "17" ]; then
    die "需要 JDK 17，当前 java 主版本是 ${java_major}（JAVA_HOME=${JAVA_HOME:-未设置}）。请修正 JAVA_HOME 后重试。"
  fi
  info "工具链：JAVA_HOME=${JAVA_HOME:-（PATH 上的 java）}，ANDROID_HOME=${ANDROID_HOME}"

  local build_tools
  build_tools="$(find_build_tools || true)"
  [ -n "${build_tools}" ] \
    || die "未找到可用的 build-tools（需要 apksigner + aapt2）。请确认 \$ANDROID_HOME/build-tools/36.0.0/lib/apksigner.jar 与 aapt2.exe 存在。"
  BUILD_TOOLS_DIR="${build_tools}"
  if [ -x "${BUILD_TOOLS_DIR}/aapt2" ]; then
    AAPT2_BIN="${BUILD_TOOLS_DIR}/aapt2"
  else
    AAPT2_BIN="${BUILD_TOOLS_DIR}/aapt2.exe"
  fi
  if [ -x "${BUILD_TOOLS_DIR}/apksigner" ]; then
    APK_SIGNER_CMD=("${BUILD_TOOLS_DIR}/apksigner")
  else
    APK_SIGNER_CMD=("$(command -v java)" -jar "${BUILD_TOOLS_DIR}/lib/apksigner.jar")
  fi
  info "build-tools：${BUILD_TOOLS_DIR}"

  # ---- release 签名配置 ----
  check_keystore

  # ---- 仓库 slug ----
  REPO_SLUG="$(detect_repo_slug)"
  [[ "${REPO_SLUG}" =~ ^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$ ]] \
    || die "无法识别 GitHub 仓库（origin：$(git -C "${REPO_ROOT}" remote get-url origin 2>/dev/null || echo 无)，期望 owner/repo。"
  info "GitHub 仓库：${REPO_SLUG}"

  # ---- 版本：当前值 / 目标值 / versionCode ----
  local current_line
  current_line="$("${PYTHON_BIN}" "${UPDATE_VERSION_PY}" --print-current --root "${REPO_ROOT}")" \
    || die "读取当前版本失败（scripts/update_version.py --print-current）。"
  IFS=' ' read -r CUR_VERSION CUR_CODE <<< "${current_line}"
  [ -n "${CUR_VERSION:-}" ] && [ -n "${CUR_CODE:-}" ] \
    || die "无法解析当前版本（update_version.py 输出：${current_line}）。"
  [[ "${CUR_VERSION}" =~ ^(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)$ ]] \
    || die "当前 versionName 不是合法 X.Y.Z：${CUR_VERSION}（请先修正 android-project/app/build.gradle.kts）。"
  version_gt "${VERSION}" "${CUR_VERSION}" \
    || die "目标版本 ${VERSION} 必须大于当前版本 ${CUR_VERSION}（versionCode ${CUR_CODE}）。"
  NEW_CODE=$(( CUR_CODE + 1 ))
  DATE_STR="$(date +%F)"
  info "版本：${CUR_VERSION}（versionCode ${CUR_CODE}）→ ${VERSION}（versionCode ${NEW_CODE}）"

  # ---- tag 已存在检查（本地；远端在真实发版时查） ----
  if git -C "${REPO_ROOT}" rev-parse -q --verify "refs/tags/v${VERSION}" >/dev/null 2>&1; then
    die "tag v${VERSION} 已存在（本地）。请确认是否重复发版；如确需重发，先删除 tag：git tag -d v${VERSION}"
  fi
  info "本地无 v${VERSION} tag。"

  if [ "${DRY_RUN}" -eq 0 ]; then
    local remote_tags remote_status=0
    remote_tags="$(git -C "${REPO_ROOT}" ls-remote --tags origin "refs/tags/v${VERSION}" 2>/dev/null)" || remote_status=$?
    if [ "${remote_status}" -ne 0 ]; then
      die "无法访问 origin（git ls-remote 失败，可能是网络或凭据问题）。检查网络 / git 凭据后重试。"
    fi
    [ -z "${remote_tags}" ] || die "tag v${VERSION} 已存在于 origin。请确认是否重复发版；如确需重发，先删除远端 tag：git push origin :refs/tags/v${VERSION}"
    info "origin 上无 v${VERSION} tag。"
  else
    info "（dry-run 跳过远端 tag / Release 存在性检查，不联网）"
  fi

  # ---- GITHUB_TOKEN ----
  check_publish_token

  # ---- 发版说明 ----
  resolve_notes

  # ---- Release 已存在检查（真实发版、需要 token） ----
  if [ "${DRY_RUN}" -eq 0 ] && [ -z "${NOTES_ABS}" ]; then
    ensure_tmp
    EFFECTIVE_NOTES="${TMP_DIR}/release-notes.md"
    render_default_notes "${CUR_VERSION}" "${CUR_CODE}" "${VERSION}" "${NEW_CODE}" "${DATE_STR}" > "${EFFECTIVE_NOTES}"
  elif [ "${DRY_RUN}" -eq 0 ]; then
    EFFECTIVE_NOTES="${NOTES_ABS}"
  fi

  if [ "${DRY_RUN}" -eq 0 ]; then
    check_remote_release_absent
  fi
}

check_keystore() {
  local candidate key value store_raw
  KEYSTORE_PROPS=""
  for candidate in "${ANDROID_PROJECT}/keystore.properties" "${REPO_ROOT}/keystore.properties"; do
    if [ -f "${candidate}" ]; then
      KEYSTORE_PROPS="${candidate}"
      break
    fi
  done
  [ -n "${KEYSTORE_PROPS}" ] \
    || die "缺少 release 签名配置 keystore.properties（仓库根或 android-project/ 下）。模板见 keystore.properties.example；配置后 :app:assembleRelease 才会输出已签名的 app-release.apk。"

  for key in storeFile storePassword keyAlias keyPassword; do
    value="$(sed -n "s/^[[:space:]]*${key}[[:space:]]*=[[:space:]]*//p" "${KEYSTORE_PROPS}" | head -n 1 | tr -d '\r')"
    [ -n "${value}" ] \
      || die "keystore.properties（${KEYSTORE_PROPS}）缺少 ${key} 或值为空。请按 keystore.properties.example 补全（不要提交该文件）。"
  done

  store_raw="$(sed -n 's/^[[:space:]]*storeFile[[:space:]]*=[[:space:]]*//p' "${KEYSTORE_PROPS}" | head -n 1 | tr -d '\r')"
  if [[ "${store_raw}" =~ ^[A-Za-z]:[\\/] ]] || [[ "${store_raw}" = /* ]]; then
    KEYSTORE_FILE="$(to_posix_path "${store_raw}")"
  else
    local props_dir
    props_dir="$(cd "$(dirname "${KEYSTORE_PROPS}")" && pwd)"
    KEYSTORE_FILE="${props_dir}/${store_raw}"
    KEYSTORE_FILE="$(to_posix_path "${KEYSTORE_FILE}")"
  fi
  [ -f "${KEYSTORE_FILE}" ] \
    || die "签名密钥库不存在：${KEYSTORE_FILE}（storeFile 相对于 keystore.properties 所在目录解析）。请确认密钥库已就位并做好备份（丢失将无法覆盖升级）。"
  info "签名配置：${KEYSTORE_PROPS}（密钥库存在，内容不打印）"
}

check_publish_token() {
  if [ "${SKIP_PUBLISH}" -eq 1 ]; then
    info "已指定 --skip-publish：不创建 GitHub Release（无需 GITHUB_TOKEN）。"
    return 0
  fi
  if [ -z "${GITHUB_TOKEN:-}" ]; then
    if [ "${DRY_RUN}" -eq 1 ]; then
      warn "GITHUB_TOKEN 未设置：--dry-run 不联网、不发布；正式发版会在预检阶段失败。"
      hint "设置方式见 docs/09-发版流程.md；只发 tag 可加 --skip-publish。"
      return 0
    fi
    die "未设置 GITHUB_TOKEN，无法创建 GitHub Release。请先 export GITHUB_TOKEN=<有 repo 写权限的 PAT>（创建方式见 docs/09-发版流程.md），或加 --skip-publish 只打 tag 不发布。"
  fi
  info "GITHUB_TOKEN 已设置（长度 ${#GITHUB_TOKEN}；内容不打印、不落盘）。"
}

resolve_notes() {
  if [ -n "${NOTES_FILE}" ]; then
    [ -f "${NOTES_FILE}" ] || die "发版说明文件不存在：${NOTES_FILE}"
    [ -s "${NOTES_FILE}" ] || die "发版说明文件是空的：${NOTES_FILE}"
    NOTES_ABS="$(cd "$(dirname "${NOTES_FILE}")" && pwd)/$(basename "${NOTES_FILE}")"
    info "发版说明：${NOTES_ABS}（$(wc -l < "${NOTES_ABS}" | tr -d ' ') 行）"
  else
    NOTES_ABS=""
    info "发版说明：未指定 --notes，将自动生成中文发版说明模板"
  fi
}

check_remote_release_absent() {
  [ "${SKIP_PUBLISH}" -eq 1 ] && {
    info "跳过 GitHub Release 存在性检查（--skip-publish）。"
    return 0
  }
  local http_code
  http_code="$(curl -sS --connect-timeout 10 --max-time 30 --retry 2 \
    -o "${TMP_DIR}/release-check.json" -w '%{http_code}' \
    -H "Authorization: Bearer ${GITHUB_TOKEN}" \
    -H "Accept: application/vnd.github+json" \
    -H "X-GitHub-Api-Version: 2022-11-28" \
    "${GITHUB_API_BASE}/repos/${REPO_SLUG}/releases/tags/v${VERSION}")" \
    || die "访问 GitHub API 失败（网络 / 代理问题）。检查网络后重试。"
  case "${http_code}" in
    200)
      die "GitHub Release v${VERSION} 已存在（${REPO_SLUG}），拒绝重复发布。请确认版本号，或先在 GitHub 删除旧 Release。"
      ;;
    404)
      info "GitHub 上尚无 v${VERSION} Release，可继续。"
      ;;
    401|403)
      die "GitHub API 认证 / 权限失败（HTTP ${http_code}）：检查 GITHUB_TOKEN 是否有效、是否具备 repo（Contents: Read and write）权限。"
      ;;
    *)
      die "查询 GitHub Release 失败（HTTP ${http_code}）：$(head -c 400 "${TMP_DIR}/release-check.json" 2>/dev/null || true)"
      ;;
  esac
}

# ---------------------------------------------------------------------------
# 发版步骤
# ---------------------------------------------------------------------------
update_versions() {
  "${PYTHON_BIN}" "${UPDATE_VERSION_PY}" --version "${VERSION}" --root "${REPO_ROOT}" \
    || die "更新版本号 / 文档版本引用失败（scripts/update_version.py）。修复失败原因后重试。"
  info ""
  info "本次版本改动："
  git -C "${REPO_ROOT}" -c core.quotepath=false diff --stat -- "${EXPECTED_FILES[@]}" | sed 's/^/  /'
}

run_tests() {
  if [ "${SKIP_TESTS}" -eq 1 ]; then
    warn "已跳过测试与 Lint（--skip-tests）；请确认测试已单独跑过。"
    return 0
  fi
  ( cd "${ANDROID_PROJECT}" && ./gradlew --console=plain --stacktrace \
      :core:model:test :core:domain:test :core:data:test :app:testDebugUnitTest :app:lintDebug ) \
    || die "测试 / Lint 未通过，发版中止。修复后重跑；当前已有版本号改动，重跑前先回滚：git checkout -- ${EXPECTED_FILES[*]}"
}

build_release() {
  ( cd "${ANDROID_PROJECT}" && ./gradlew --console=plain --stacktrace :app:assembleRelease ) \
    || die "release 构建失败，发版中止。签名 / 编译 / 依赖问题修复后重跑；重跑前先回滚版本号改动：git checkout -- ${EXPECTED_FILES[*]}"
}

verify_apk() {
  APK_PATH="${ANDROID_PROJECT}/app/build/outputs/apk/release/app-release.apk"
  if [ ! -f "${APK_PATH}" ]; then
    if [ -f "${ANDROID_PROJECT}/app/build/outputs/apk/release/app-release-unsigned.apk" ]; then
      die "只生成了未签名的 app-release-unsigned.apk：说明 Gradle 没有读到 keystore.properties。检查 ${KEYSTORE_PROPS} 是否在 Gradle 可读取的位置（android-project/keystore.properties 或仓库根 keystore.properties）。"
    fi
    die "未找到 release APK：${APK_PATH}。构建是否成功？"
  fi

  # 1) 签名校验
  if ! "${APK_SIGNER_CMD[@]}" verify --print-certs "${APK_PATH}" > "${TMP_DIR}/apksigner-verify.txt" 2>&1; then
    sed -n '1,20p' "${TMP_DIR}/apksigner-verify.txt" >&2 || true
    die "APK 签名校验失败（apksigner verify）。确认签名密钥库 / 密码正确，且产物是 app-release.apk 而不是 unsigned 包。"
  fi
  local signer_dn
  signer_dn="$(grep -m1 -E 'Signer #1 certificate DN:' "${TMP_DIR}/apksigner-verify.txt" | sed 's/^.*certificate DN: //' || true)"
  info "签名校验通过：${signer_dn:-（未解析到签名者信息）}"

  # 2) aapt2 badging 校验：包名 / versionName / versionCode
  local badging pkg_line package_name act_code act_name min_sdk target_sdk launchable
  if ! badging="$("${AAPT2_BIN}" dump badging "${APK_PATH}" 2>"${TMP_DIR}/aapt2.err")"; then
    sed -n '1,10p' "${TMP_DIR}/aapt2.err" >&2 || true
    die "aapt2 dump badging 失败，无法校验 APK 包信息。"
  fi
  pkg_line="$(printf '%s\n' "${badging}" | head -n 1)"
  package_name="$(printf '%s\n' "${pkg_line}" | sed -n "s/^package: name='\([^']*\)'.*/\1/p")"
  act_code="$(printf '%s\n' "${pkg_line}" | sed -n "s/.*versionCode='\([0-9]*\)'.*/\1/p")"
  act_name="$(printf '%s\n' "${pkg_line}" | sed -n "s/.*versionName='\([^']*\)'.*/\1/p")"
  min_sdk="$(printf '%s\n' "${badging}" | sed -n "s/^minSdkVersion:'\([^']*\)'.*/\1/p" | head -n 1)"
  target_sdk="$(printf '%s\n' "${badging}" | sed -n "s/^targetSdkVersion:'\([^']*\)'.*/\1/p" | head -n 1)"
  launchable="$(printf '%s\n' "${badging}" | sed -n "s/^launchable-activity: name='\([^']*\)'.*/\1/p" | head -n 1)"

  [ "${package_name}" = "${EXPECTED_PACKAGE}" ] \
    || die "APK 包名不符：期望 ${EXPECTED_PACKAGE}，实际「${package_name}」。检查 applicationId 是否被改动。"
  [ "${act_name}" = "${VERSION}" ] \
    || die "APK versionName 不符：期望 ${VERSION}，实际「${act_name}」。检查 build.gradle.kts 是否已更新并重新构建。"
  [ "${act_code}" = "${NEW_CODE}" ] \
    || die "APK versionCode 不符：期望 ${NEW_CODE}，实际「${act_code}」。检查 build.gradle.kts 是否已更新并重新构建。"
  info "APK 校验通过：包名 ${package_name}、versionName ${act_name}、versionCode ${act_code}、minSdk ${min_sdk:-?}、targetSdk ${target_sdk:-?}、launchable ${launchable:-?}"
}

backfill_readme() {
  SIZE_BYTES="$(wc -c < "${APK_PATH}" | tr -d '[:space:]')"
  SHA256_HEX="$(sha256_of "${APK_PATH}")"
  SIZE_MB="$(printf '%s' "${SIZE_BYTES}" | awk '{printf "%.2f", $1/1048576}')"
  info "APK：${APK_PATH}"
  info "体积：${SIZE_BYTES} 字节（${SIZE_MB} MB）"
  info "SHA-256：${SHA256_HEX}"
  info ""
  "${PYTHON_BIN}" "${UPDATE_VERSION_PY}" --backfill-apk "${APK_PATH}" --root "${REPO_ROOT}" \
    || die "回填 README 产物表失败（scripts/update_version.py --backfill-apk）。"
}

commit_and_tag() {
  local changed_paths=() raw path expected found unexpected=()
  mapfile -t changed_paths < <(git -C "${REPO_ROOT}" -c core.quotepath=false status --porcelain | sed 's/^...//')
  local changed_count="${#changed_paths[@]}"
  if [ "${changed_count}" -eq 0 ]; then
    die "没有需要提交的改动：版本更新 / README 回填均未产生变化，请检查 update_version.py 是否正常执行。"
  fi

  for raw in "${changed_paths[@]}"; do
    [ -n "${raw}" ] || continue
    path="${raw}"
    case "${path}" in
      *" -> "*) path="${path##* -> }" ;;
    esac
    found=0
    for expected in "${EXPECTED_FILES[@]}"; do
      if [ "${path}" = "${expected}" ]; then
        found=1
        break
      fi
    done
    [ "${found}" -eq 1 ] || unexpected+=("${path}")
  done
  if [ "${#unexpected[@]}" -gt 0 ]; then
    die "发现预期外的工作区改动：${unexpected[*]}。发版提交只允许 ${EXPECTED_FILES[*]}；请检查并手工处理后再重试。"
  fi
  [ "${changed_count}" -eq "${#EXPECTED_FILES[@]}" ] \
    || die "预期改动 ${#EXPECTED_FILES[@]} 个文件，实际 ${changed_count} 个（${changed_paths[*]}）。请检查 update_version.py 的输出。"

  git -C "${REPO_ROOT}" add -- "${EXPECTED_FILES[@]}"
  if [ -z "$(git -C "${REPO_ROOT}" diff --cached --name-only)" ]; then
    die "git add 后暂存区为空，发版中止。"
  fi
  info "待提交改动："
  git -C "${REPO_ROOT}" -c core.quotepath=false diff --cached --stat | sed 's/^/  /'

  local commit_message="release: 版本号升到 ${VERSION}（versionCode ${NEW_CODE}），同步文档与产物说明"
  git -C "${REPO_ROOT}" commit -m "${commit_message}"
  info "已提交：$(git -C "${REPO_ROOT}" log -1 --oneline)"

  # annotated tag：消息 = 发版说明内容
  git -C "${REPO_ROOT}" tag -a "v${VERSION}" -F "${EFFECTIVE_NOTES}"
  info "已创建 annotated tag：v${VERSION}（消息取自发版说明）"
  info "tag 首行：$(git -C "${REPO_ROOT}" tag -n1 "v${VERSION}" | sed 's/^/  /')"
}

push_commits() {
  info "推送 main ..."
  git -C "${REPO_ROOT}" push origin main \
    || die "推送 main 失败。本地 commit 已创建、尚未推送；修复网络 / 凭据后手动执行：git push origin main && git push origin v${VERSION}"
  info "推送 tag v${VERSION} ..."
  git -C "${REPO_ROOT}" push origin "v${VERSION}" \
    || die "推送 tag 失败。commit 已推送，tag 尚在本地；修复后手动执行：git push origin v${VERSION}"
  info "已推送 main 与 tag v${VERSION}。"
}

publish_release() {
  if [ "${SKIP_PUBLISH}" -eq 1 ]; then
    warn "已跳过 GitHub Release（--skip-publish）。"
    info "手动创建入口：https://github.com/${REPO_SLUG}/releases/new?tag=v${VERSION}"
    info "上传 APK 并命名资产为：mouthpiece-v${VERSION}-release.apk"
    return 0
  fi

  ensure_tmp
  local asset_name="mouthpiece-v${VERSION}-release.apk"
  info "创建 GitHub Release v${VERSION} ..."

  # Release 请求体（body = 发版说明 + 自动追加的文件校验信息）由 Python 生成 JSON，避免手工转义
  "${PYTHON_BIN}" - \
    "${VERSION}" "${EFFECTIVE_NOTES}" "${TMP_DIR}/release-body.json" \
    "${SIZE_BYTES}" "${SIZE_MB}" "${SHA256_HEX}" "${asset_name}" "${NEW_CODE}" <<'PY'
import json
import sys

(
    version,
    notes_path,
    out_path,
    size_bytes,
    size_mb,
    sha256_hex,
    asset_name,
    version_code,
) = sys.argv[1:9]

with open(notes_path, encoding="utf-8") as fh:
    body = fh.read().rstrip("\n")

checksum_section = (
    "\n\n---\n\n### 文件校验（发版脚本自动生成）\n\n"
    f"- 文件：`{asset_name}`\n"
    f"- 体积：{size_bytes} 字节（{size_mb} MB）\n"
    f"- SHA-256：`{sha256_hex}`\n"
    f"- 构建：R8 + 本地 release 签名（versionName {version} / versionCode {version_code}）\n"
)

payload = {
    "tag_name": f"v{version}",
    "name": f"嘴替 v{version}",
    "body": body + checksum_section,
    "draft": False,
    "prerelease": False,
}
with open(out_path, "w", encoding="utf-8") as fh:
    json.dump(payload, fh, ensure_ascii=False)
PY

  local http_code
  http_code="$(curl -sS --connect-timeout 15 --max-time 120 \
    -o "${TMP_DIR}/release-create.json" -w '%{http_code}' \
    -X POST \
    -H "Authorization: Bearer ${GITHUB_TOKEN}" \
    -H "Accept: application/vnd.github+json" \
    -H "X-GitHub-Api-Version: 2022-11-28" \
    -H "Content-Type: application/json" \
    --data-binary @- \
    "${GITHUB_API_BASE}/repos/${REPO_SLUG}/releases" < "${TMP_DIR}/release-body.json")" \
    || die "调用 GitHub API 创建 Release 失败（网络 / 代理问题）。tag 已推送；修复网络后到 https://github.com/${REPO_SLUG}/releases/new?tag=v${VERSION} 手动创建，或重跑上传步骤。"

  if [ "${http_code}" != "201" ]; then
    sed -n '1,40p' "${TMP_DIR}/release-create.json" >&2 2>/dev/null || true
    die "创建 GitHub Release 失败（HTTP ${http_code}）。常见原因：GITHUB_TOKEN 权限不足 / 过期、Release 已存在、API 限流。tag 已推送，可手动创建。"
  fi

  local -a release_fields=()
  mapfile -t release_fields < <("${PYTHON_BIN}" - "${TMP_DIR}/release-create.json" <<'PY'
import json
import sys

with open(sys.argv[1], encoding="utf-8") as fh:
    data = json.load(fh)
print(data.get("id", ""))
print(data.get("html_url", ""))
print(data.get("upload_url", ""))
PY
)
  local release_id="${release_fields[0]:-}"
  local release_html="${release_fields[1]:-}"
  local release_upload="${release_fields[2]:-}"
  [ -n "${release_id}" ] && [ -n "${release_upload}" ] \
    || die "无法解析 GitHub Release 响应（缺少 id / upload_url）。请到 https://github.com/${REPO_SLUG}/releases 检查后手动上传 APK。"
  info "Release 已创建：${release_html}"

  # 上传 APK 附件
  local upload_base="${release_upload%%\{*}"
  local upload_url="${upload_base}?name=${asset_name}"
  info "上传 APK 附件：${asset_name}（${SIZE_MB} MB）..."
  http_code="$(curl -sS --connect-timeout 15 --max-time 600 \
    -o "${TMP_DIR}/release-upload.json" -w '%{http_code}' \
    -X POST \
    -H "Authorization: Bearer ${GITHUB_TOKEN}" \
    -H "Accept: application/vnd.github+json" \
    -H "X-GitHub-Api-Version: 2022-11-28" \
    -H "Content-Type: application/vnd.android.package-archive" \
    --data-binary @- \
    "${upload_url}" < "${APK_PATH}")" \
    || {
      cat >&2 <<EOF
错误：Release 已创建（${release_html}），但 APK 附件上传失败（网络中断）。
请手动上传，或执行：
  export GITHUB_TOKEN=***   # 当前终端已设置则无需重复
  curl -X POST -H "Authorization: Bearer \$GITHUB_TOKEN" \\
    -H "Content-Type: application/vnd.android.package-archive" \\
    --data-binary @- \\
    "${upload_url}" < "${APK_PATH}"
EOF
      exit 1
    }

  if [ "${http_code}" != "201" ]; then
    sed -n '1,40p' "${TMP_DIR}/release-upload.json" >&2 2>/dev/null || true
    die "APK 附件上传失败（HTTP ${http_code}）。Release 已创建：${release_html}；可到该页面手动上传 ${APK_PATH}。"
  fi

  local -a asset_fields=()
  mapfile -t asset_fields < <("${PYTHON_BIN}" - "${TMP_DIR}/release-upload.json" <<'PY'
import json
import sys

with open(sys.argv[1], encoding="utf-8") as fh:
    data = json.load(fh)
print(data.get("browser_download_url", ""))
print(data.get("size", ""))
PY
)
  local download_url="${asset_fields[0]:-https://github.com/${REPO_SLUG}/releases/download/v${VERSION}/${asset_name}}"
  local uploaded_size="${asset_fields[1]:-${SIZE_BYTES}}"

  printf '\n'
  info "==> 发版完成 🎉"
  info "    Release   : ${release_html}"
  info "    Tag       : v${VERSION}"
  info "    APK       : ${APK_PATH}"
  info "    体积      : ${uploaded_size} 字节（${SIZE_MB} MB）"
  info "    SHA-256   : ${SHA256_HEX}"
  info "    下载链接  : ${download_url}"
}

# ---------------------------------------------------------------------------
# 主流程
# ---------------------------------------------------------------------------
step "1/9 预检：Git / 工具链 / 签名 / 版本 / tag / 发布前置条件"
preflight

if [ "${DRY_RUN}" -eq 1 ]; then
  step "2/9 [dry-run] 版本号与文档更新计划"
  "${PYTHON_BIN}" "${UPDATE_VERSION_PY}" --version "${VERSION}" --dry-run --root "${REPO_ROOT}" \
    || die "update_version.py --dry-run 失败，先修复版本号 / 文档格式问题。"

  step "3/9 [dry-run] 正式发版将执行的完整流程"
  printf '  1) python scripts/update_version.py --version %s\n' "${VERSION}"
  if [ "${SKIP_TESTS}" -eq 1 ]; then
    printf '  2) 【--skip-tests】跳过：单元测试 + Android Lint\n'
  else
    printf '  2) cd android-project && ./gradlew :core:model:test :core:domain:test :core:data:test :app:testDebugUnitTest :app:lintDebug\n'
  fi
  printf '  3) cd android-project && ./gradlew :app:assembleRelease（R8 + 本地 release 签名）\n'
  printf '  4) apksigner verify + aapt2 dump badging 校验（包名 %s / versionName %s / versionCode %s）\n' "${EXPECTED_PACKAGE}" "${VERSION}" "${NEW_CODE}"
  printf '  5) 计算 SHA-256，回填 README「当前构建产物」表格\n'
  printf '  6) git add %s\n' "${EXPECTED_FILES[*]}"
  printf '  7) git commit -m "release: 版本号升到 %s（versionCode %s），同步文档与产物说明"\n' "${VERSION}" "${NEW_CODE}"
  printf '  8) git tag -a v%s -F <发版说明>（%s）\n' "${VERSION}" "$( [ -n "${NOTES_ABS}" ] && printf '使用 %s' "${NOTES_ABS}" || printf '自动生成中文模板' )"
  printf '  9) git push origin main && git push origin v%s\n' "${VERSION}"
  if [ "${SKIP_PUBLISH}" -eq 1 ]; then
    printf ' 10) 【--skip-publish】跳过：创建 GitHub Release + 上传 mouthpiece-v%s-release.apk\n' "${VERSION}"
  elif [ -n "${GITHUB_TOKEN:-}" ]; then
    printf ' 10) GitHub API 创建 Release + 上传 mouthpiece-v%s-release.apk（GITHUB_TOKEN 已设置）\n' "${VERSION}"
  else
    printf ' 10) 【正式发版会失败】GitHub API 创建 Release + 上传 APK —— 当前 GITHUB_TOKEN 未设置\n'
  fi
  printf '\n'
  info "提示：README「当前状态」行里的发版日期与更新要点属于人工内容，脚本只同步版本号；"
  info "      如需更新摘要，请在本次发版前单独提交一次文档改动（release.sh 要求工作区干净）。"
  printf '\n'
  if [ -z "${NOTES_ABS}" ]; then
    info "自动生成发版说明模板预览："
    render_default_notes "${CUR_VERSION}" "${CUR_CODE}" "${VERSION}" "${NEW_CODE}" "${DATE_STR}" | sed 's/^/      /'
    printf '\n'
  fi
  info "==> [dry-run] 完成：未修改任何文件、未构建、未提交、未推送、未联网。"
  exit 0
fi

step "2/9 更新版本号与文档版本引用"
update_versions

step "3/9 单元测试 + Android Lint"
run_tests

step "4/9 构建签名 release APK"
build_release

step "5/9 校验 APK（签名 / 包名 / versionName / versionCode）"
verify_apk

step "6/9 计算 SHA-256 并回填 README 构建产物表"
backfill_readme

step "7/9 提交改动 + 打 annotated tag"
commit_and_tag

step "8/9 推送 main 与 tag"
push_commits

step "9/9 创建 GitHub Release 并上传 APK"
publish_release

printf '\n'
if [ "${SKIP_PUBLISH}" -eq 1 ]; then
  info "发版流程结束（--skip-publish）：commit 与 tag 已推送，但未创建 GitHub Release。"
  info "需要时到 https://github.com/${REPO_SLUG}/releases/new?tag=v${VERSION} 创建 Release 并上传 ${APK_PATH}（资产名 mouthpiece-v${VERSION}-release.apk）。"
else
  info "发版流程结束。若后续发布页面需要补充说明，可直接编辑 GitHub Release：https://github.com/${REPO_SLUG}/releases/tag/v${VERSION}"
fi
