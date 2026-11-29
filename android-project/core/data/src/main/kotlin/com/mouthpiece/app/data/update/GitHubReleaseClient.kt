package com.mouthpiece.app.data.update

import com.mouthpiece.app.domain.update.ReleaseCheckResult
import com.mouthpiece.app.domain.update.ReleaseSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.CancellationException

/**
 * 通过 GitHub 公开 API 查询最新 Release（裸 [HttpURLConnection]，与 AI 网关保持同一套做法）。
 *
 * 隐私说明：只发送一个 GET 请求到 `api.github.com`，不携带任何用户输入、设备标识或账号信息；
 * 唯一可见的是 GitHub 侧记录的出口 IP。用户可以在「设置 → 关于 → 自动检查更新」里关掉，
 * 关闭后 App 不会发起该请求。
 *
 * 失败语义：网络 / 服务异常返回 [ReleaseCheckResult.Unavailable]（自动检查静默忽略），
 * 404 或响应里没有可用 Release 返回 [ReleaseCheckResult.NoRelease]。
 */
class GitHubReleaseClient(
    private val endpoint: String = DEFAULT_ENDPOINT,
    private val userAgent: String = DEFAULT_USER_AGENT,
) : ReleaseSource {

    override suspend fun latest(): ReleaseCheckResult = withContext(Dispatchers.IO) {
        try {
            request()
        } catch (error: CancellationException) {
            throw error
        } catch (_: Throwable) {
            ReleaseCheckResult.Unavailable
        }
    }

    // URL(String) 在 JDK 20+ 被标记为 deprecated，但 Android 上没有这个问题（与 AI 网关一致）。
    @Suppress("DEPRECATION")
    private fun request(): ReleaseCheckResult {
        val connection = URL(endpoint).openConnection() as HttpURLConnection
        return try {
            connection.requestMethod = "GET"
            connection.connectTimeout = CONNECT_TIMEOUT_MS
            connection.readTimeout = READ_TIMEOUT_MS
            connection.setRequestProperty("Accept", "application/vnd.github+json")
            // GitHub API 要求带 User-Agent，否则直接 403
            connection.setRequestProperty("User-Agent", userAgent)

            when (connection.responseCode) {
                HTTP_OK -> {
                    val body = connection.inputStream
                        ?.bufferedReader(Charsets.UTF_8)
                        ?.use { it.readText() }
                        .orEmpty()
                    GitHubReleaseParser.parse(body)
                        ?.let { ReleaseCheckResult.Found(it) }
                        ?: ReleaseCheckResult.NoRelease
                }

                HTTP_NOT_FOUND -> ReleaseCheckResult.NoRelease
                else -> ReleaseCheckResult.Unavailable
            }
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        const val DEFAULT_ENDPOINT =
            "https://api.github.com/repos/mengqiu2025/mouthpiece-android/releases/latest"
        const val DEFAULT_USER_AGENT = "mouthpiece-android"

        private const val CONNECT_TIMEOUT_MS = 5_000
        private const val READ_TIMEOUT_MS = 5_000
        private const val HTTP_OK = 200
        private const val HTTP_NOT_FOUND = 404
    }
}
