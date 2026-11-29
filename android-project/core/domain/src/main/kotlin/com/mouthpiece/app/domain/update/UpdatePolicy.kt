package com.mouthpiece.app.domain.update

/**
 * 「检查更新」的纯决策规则（无 IO、无 Android 依赖，可在 JVM 上直接单测）。
 *
 * 两个决策点：
 * 1. [shouldCheck]：自动检查的节流 —— 默认每 24 小时最多请求一次；
 * 2. [shouldPrompt]：是否弹出更新提示 —— 远端版本必须比当前新，且该版本没有被用户
 *    「以后再说」跳过；用户跳过当前版本后，下个版本发布时会再次提示。
 */
object UpdatePolicy {

    /** 自动检查的最小间隔：24 小时。 */
    const val CHECK_INTERVAL_MS: Long = 24L * 60 * 60 * 1000

    /**
     * 是否该发起一次自动检查。
     *
     * - [lastCheckedAtMillis] <= 0 表示从未检查过；
     * - 时钟回拨（now < last）时也检查一次，避免用户改时间后永远不检查。
     */
    fun shouldCheck(
        nowMillis: Long,
        lastCheckedAtMillis: Long,
        intervalMillis: Long = CHECK_INTERVAL_MS,
    ): Boolean {
        if (lastCheckedAtMillis <= 0L) return true
        if (nowMillis < lastCheckedAtMillis) return true
        return nowMillis - lastCheckedAtMillis >= intervalMillis
    }

    /**
     * 是否应该向用户展示更新提示。
     *
     * @param skippedTag 用户上次选择「以后再说」的 Release tag；等于本次 tag 时不提示。
     */
    fun shouldPrompt(
        release: ReleaseInfo,
        currentVersionName: String,
        skippedTag: String?,
    ): Boolean {
        if (release.tag.isBlank()) return false
        if (skippedTag != null && skippedTag == release.tag) return false
        val current = AppVersion.parse(currentVersionName) ?: return false
        val remote = AppVersion.parse(release.versionName) ?: AppVersion.parse(release.tag) ?: return false
        return remote > current
    }

    /** 展示给用户的远端版本号（解析失败时退回 tag）。 */
    fun displayVersion(release: ReleaseInfo): String =
        AppVersion.parse(release.versionName)?.toString() ?: release.versionName.ifBlank { release.tag }
}
