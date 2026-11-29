package com.mouthpiece.app.vm

import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mouthpiece.app.data.storage.SettingsStore
import com.mouthpiece.app.data.storage.UpdateStore
import com.mouthpiece.app.domain.update.AppVersion
import com.mouthpiece.app.domain.update.ReleaseCheckResult
import com.mouthpiece.app.domain.update.ReleaseInfo
import com.mouthpiece.app.domain.update.ReleaseSource
import com.mouthpiece.app.domain.update.UpdatePolicy
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.CancellationException

/**
 * 「检查更新」的状态与动作（2026-11-29 新增）。
 *
 * 行为约定：
 * - **自动检查**：App 启动时检查一次，24 小时内不重复请求；设置里关闭「自动检查更新」后不请求。
 * - **提示策略**：只有远端版本比当前新才弹窗；用户点「以后再说」只跳过**当前 Release tag**，
 *   下个版本发布（tag 变化）时会再次提示，符合「本次不更新，等下个版本直接更新」的预期。
 * - **更新动作**：打开浏览器下载 APK（无 APK 附件时打开 Release 页面），不在 App 内静默下载安装，
 *   避免引入未知来源安装权限与额外的下载服务。
 * - **失败静默**：自动检查遇到网络/服务异常不打扰用户；手动检查才提示。
 *
 * 依赖方向：`:app`（VM）→ `:core:data`（Store / 客户端实现）→ `:core:domain`（版本比较与提示策略）。
 */
class UpdateViewModel(
    private val source: ReleaseSource,
    private val store: UpdateStore,
    private val settings: SettingsStore,
    private val appContext: Context,
    private val currentVersionName: String,
    private val now: () -> Long = System::currentTimeMillis,
) : ViewModel() {

    /** 待展示的更新提示。 */
    @Immutable
    data class Prompt(
        val tag: String,
        val versionName: String,
        val currentVersion: String,
        val releaseUrl: String,
        val downloadUrl: String?,
    )

    @Immutable
    data class UiState(
        val prompt: Prompt? = null,
        val checking: Boolean = false,
        val message: String? = null,
    )

    private val _ui = MutableStateFlow(UiState())
    val ui: StateFlow<UiState> = _ui.asStateFlow()

    private var checkJob: Job? = null

    init {
        autoCheck()
    }

    /** 启动时调用：未关闭自动检查且距上次检查超过 24h 才真正请求。 */
    fun autoCheck() {
        if (!settings.settings.value.autoCheckUpdate) return
        if (!UpdatePolicy.shouldCheck(now(), store.lastCheckedAtMillis())) return
        check(notifyUser = false)
    }

    /** 设置页「检查更新」：忽略 24h 节流，并把「已是最新 / 检查失败」反馈给用户。 */
    fun checkNow() {
        check(notifyUser = true)
    }

    /** 用户选择「以后再说」：只跳过当前 Release tag，下个版本仍会提示。 */
    fun skipCurrentVersion() {
        val tag = _ui.value.prompt?.tag ?: return
        store.skip(tag)
        _ui.update { it.copy(prompt = null) }
    }

    /** 用户选择「立即更新」：打开浏览器下载安装包（或 Release 页面）。 */
    fun openDownload() {
        val prompt = _ui.value.prompt ?: return
        val url = prompt.downloadUrl ?: prompt.releaseUrl
        val message = if (url.isBlank()) {
            "没有可用的下载地址，请稍后再试"
        } else {
            val opened = runCatching {
                appContext.startActivity(
                    Intent(Intent.ACTION_VIEW, url.toUri())
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
                true
            }.getOrDefault(false)
            when {
                !opened -> "没有可用的浏览器，请手动访问 ${prompt.releaseUrl}"
                prompt.downloadUrl != null -> "已在浏览器打开下载页，下载完成后点安装即可更新"
                else -> "已打开新版本发布页面"
            }
        }
        _ui.update { it.copy(prompt = null, message = message) }
    }

    /** Snackbar 展示后清空，避免重复弹出。 */
    fun consumeMessage() {
        _ui.update { it.copy(message = null) }
    }

    override fun onCleared() {
        checkJob?.cancel()
        super.onCleared()
    }

    private fun check(notifyUser: Boolean) {
        if (_ui.value.checking) return
        checkJob?.cancel()
        checkJob = viewModelScope.launch {
            _ui.update { it.copy(checking = true) }
            try {
                val result = source.latest()
                // 无论成功失败都记录检查时间，避免离线时每次启动都重试
                store.recordChecked(now())
                when (result) {
                    is ReleaseCheckResult.Found -> {
                        val prompt = promptFor(result.release)
                        if (prompt != null) {
                            _ui.update { it.copy(prompt = prompt) }
                        } else if (notifyUser) {
                            _ui.update { it.copy(message = manualCheckMessage(result.release)) }
                        }
                    }

                    ReleaseCheckResult.NoRelease -> if (notifyUser) {
                        _ui.update { it.copy(message = "已是最新版本") }
                    }

                    ReleaseCheckResult.Unavailable -> if (notifyUser) {
                        _ui.update { it.copy(message = "检查更新失败，请检查网络后重试") }
                    }
                }
            } catch (error: CancellationException) {
                throw error
            } finally {
                _ui.update { it.copy(checking = false) }
            }
        }
    }

    private fun promptFor(release: ReleaseInfo): Prompt? {
        if (!UpdatePolicy.shouldPrompt(release, currentVersionName, store.skippedTag())) return null
        return Prompt(
            tag = release.tag,
            versionName = UpdatePolicy.displayVersion(release),
            currentVersion = currentVersionName,
            releaseUrl = release.releaseUrl,
            downloadUrl = release.downloadUrl,
        )
    }

    /**
     * 手动检查的反馈文案。
     *
     * 注意要区分「确实没有新版本」与「有新版本但用户已选择以后再说」：后者不能提示
     * 「已是最新版本」，否则用户会以为检查没生效。
     */
    private fun manualCheckMessage(release: ReleaseInfo): String {
        val current = AppVersion.parse(currentVersionName)
        val remote = AppVersion.parse(release.versionName) ?: AppVersion.parse(release.tag)
        val newer = current != null && remote != null && remote > current
        return if (newer && store.skippedTag() == release.tag) {
            "已忽略 v${UpdatePolicy.displayVersion(release)} 的更新提示，下个版本发布时会再次提醒"
        } else {
            "已是最新版本"
        }
    }
}
