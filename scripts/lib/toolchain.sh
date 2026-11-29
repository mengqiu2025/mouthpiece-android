#!/usr/bin/env bash
# =============================================================================
# scripts/lib/toolchain.sh —— 构建 / 检查 / 发版脚本共用的工具链探测与校验
#
# 本文件不单独执行，由 scripts/build.sh、scripts/check.sh、scripts/release.sh
# 通过 `source "${SCRIPT_DIR}/lib/toolchain.sh"` 引用。
#
# 调用方约定：
#   * 已定义 ANDROID_PROJECT（android-project/ 的绝对路径）
#   * 在 set -euo pipefail 之后、开始构建之前调用 init_toolchain
#
# 提供：
#   to_posix_path PATH        Windows 盘符路径（D:/... 或 D:\...）→ Git Bash 的 /d/...
#   find_java_home            输出探测到的 JDK 目录；PATH 上已有 java 时输出空行
#   find_android_sdk          输出探测到的 Android SDK 目录；找不到时返回非 0
#   init_toolchain            探测并 export JAVA_HOME / ANDROID_HOME，失败时给出可操作提示并退出
#   require_gradlew PROJECT   校验 Gradle Wrapper（gradlew + gradle-wrapper.jar）
#                             第二个参数传 --no-chmod 可跳过 chmod（dry-run 用）
# =============================================================================

# shellcheck shell=bash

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
  if [ -n "${ANDROID_PROJECT:-}" ] && [ -f "${ANDROID_PROJECT}/local.properties" ]; then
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

# 探测并导出 JAVA_HOME / ANDROID_HOME；缺工具链时直接退出并给出可操作提示
init_toolchain() {
  local java_home_detected android_home_detected

  java_home_detected="$(find_java_home || true)"
  if [ -n "${java_home_detected}" ]; then
    export JAVA_HOME="${java_home_detected}"
    export PATH="${JAVA_HOME}/bin:${PATH}"
  fi

  android_home_detected="$(find_android_sdk || true)"
  if [ -n "${android_home_detected}" ]; then
    export ANDROID_HOME="${android_home_detected}"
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
}

# 校验 Gradle Wrapper；第二个参数传 --no-chmod 时不改文件权限（dry-run 用）
require_gradlew() {
  local project="$1"
  local do_chmod=1
  if [ "${2:-}" = "--no-chmod" ]; then
    do_chmod=0
  fi

  if [ ! -f "${project}/gradlew" ]; then
    echo "错误：找不到 ${project}/gradlew（Gradle Wrapper 未入库？）" >&2
    exit 1
  fi
  if [ "${do_chmod}" -eq 1 ]; then
    chmod +x "${project}/gradlew" 2>/dev/null || true
  fi
  if [ ! -f "${project}/gradle/wrapper/gradle-wrapper.jar" ]; then
    echo "错误：缺少 gradle/wrapper/gradle-wrapper.jar，./gradlew 无法启动。" >&2
    echo "      请确认该文件已随仓库提交（.gitignore 需放行 gradle-wrapper.jar）。" >&2
    exit 1
  fi
}
