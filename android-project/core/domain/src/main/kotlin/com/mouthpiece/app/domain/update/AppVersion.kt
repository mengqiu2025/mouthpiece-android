package com.mouthpiece.app.domain.update

/**
 * 语义化版本（major.minor.patch）。用于「检查更新」时比较本地与远端版本。
 *
 * 解析规则（覆盖 GitHub Release tag 的常见写法，如 `v0.1.7` / `0.1.7` / `0.1.7-rc1`）：
 * - 忽略前缀 `v` / `V`，以及首个 `-` / `+` 之后的预发布 / 构建后缀
 *   （本项目不发预发布版，预发布后缀按正式版号处理）；
 * - 只接受 1~3 段非负整数，段数不足按 0 补齐（`0.1` → `0.1.0`）；
 * - 任一段无法解析即返回 null；调用方应视为「无法比较」而不是「有新版本」。
 */
data class AppVersion(val major: Int, val minor: Int, val patch: Int) : Comparable<AppVersion> {

    override fun compareTo(other: AppVersion): Int {
        if (major != other.major) return major.compareTo(other.major)
        if (minor != other.minor) return minor.compareTo(other.minor)
        return patch.compareTo(other.patch)
    }

    override fun toString(): String = "$major.$minor.$patch"

    companion object {
        fun parse(raw: String?): AppVersion? {
            val text = raw?.trim().orEmpty()
            if (text.isEmpty()) return null
            val withoutPrefix = when {
                text.startsWith("v") || text.startsWith("V") -> text.substring(1)
                else -> text
            }
            val core = withoutPrefix.substringBefore('-').substringBefore('+').trim()
            if (core.isEmpty()) return null
            val parts = core.split('.')
            if (parts.size > 3) return null

            val numbers = ArrayList<Int>(3)
            for (part in parts) {
                if (part.isEmpty()) return null
                val number = part.toIntOrNull() ?: return null
                if (number < 0) return null
                numbers.add(number)
            }
            while (numbers.size < 3) numbers.add(0)
            return AppVersion(numbers[0], numbers[1], numbers[2])
        }
    }
}
