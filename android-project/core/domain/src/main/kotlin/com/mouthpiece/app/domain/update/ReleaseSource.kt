package com.mouthpiece.app.domain.update

/** 一次最新版本查询的结果。 */
sealed interface ReleaseCheckResult {

    /** 拿到了一条可用的最新 Release。 */
    data class Found(val release: ReleaseInfo) : ReleaseCheckResult

    /** 请求成功，但没有可用的发布版本（例如仓库尚未发布过 Release）。 */
    data object NoRelease : ReleaseCheckResult

    /** 网络 / 服务异常：自动检查时静默忽略，手动检查时提示用户稍后重试。 */
    data object Unavailable : ReleaseCheckResult
}

/**
 * 最新版本来源。
 *
 * 默认实现是 [com.mouthpiece.app.data.update.GitHubReleaseClient]（请求 GitHub 公开 API）；
 * 抽成接口是为了让 `:app` 的更新提示逻辑可替换、可测试，也不把网络细节带进 domain。
 */
interface ReleaseSource {
    suspend fun latest(): ReleaseCheckResult
}
