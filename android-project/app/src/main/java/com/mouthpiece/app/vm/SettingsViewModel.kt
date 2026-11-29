package com.mouthpiece.app.vm

import androidx.lifecycle.ViewModel
import com.mouthpiece.app.ServiceLocator
import com.mouthpiece.app.data.storage.HistoryStore
import com.mouthpiece.app.data.storage.PersonaStore
import com.mouthpiece.app.data.storage.SettingsStore
import com.mouthpiece.app.model.AppSettings
import com.mouthpiece.app.model.QuotaState
import com.mouthpiece.app.push.DailyPushWorker
import kotlinx.coroutines.flow.StateFlow

/**
 * 设置页状态。
 *
 * 文本类设置统一 trim 后写入；通知开关/时间变更后强制重排推送任务；
 * 「清空历史」与「清空全部数据」是两个独立入口。
 */
class SettingsViewModel(
    private val settings: SettingsStore,
    private val history: HistoryStore,
    private val personas: PersonaStore,
) : ViewModel() {

    val state: StateFlow<AppSettings> = settings.settings
    val quota: StateFlow<QuotaState> = settings.quota

    fun setBaseUrl(value: String) {
        settings.update { it.copy(baseUrl = value.trim()) }
    }

    fun setApiKey(value: String) {
        settings.update { it.copy(apiKey = value.trim()) }
    }

    fun setModel(value: String) {
        settings.update { it.copy(model = value.trim()) }
    }

    fun setWatermark(value: Boolean) {
        settings.update { it.copy(watermark = value) }
    }

    fun setIncognito(value: Boolean) {
        settings.update { it.copy(incognito = value) }
    }

    fun setPro(value: Boolean) {
        settings.setPro(value)
    }

    fun setNotifyEnabled(value: Boolean) {
        settings.update { it.copy(notifyEnabled = value) }
        ServiceLocator.syncPushSchedule(true)
    }

    fun setNotifyHour(hour: Int) {
        settings.update { it.copy(notifyHour = hour) }
        ServiceLocator.syncPushSchedule(true)
    }

    /** 2026-11-29 新增：关闭后 App 不再向 GitHub 请求版本信息。 */
    fun setAutoCheckUpdate(value: Boolean) {
        settings.update { it.copy(autoCheckUpdate = value) }
    }

    fun previewPush(type: String = DailyPushWorker.TYPE_TIP) {
        ServiceLocator.previewPush(type)
    }

    fun clearHistory() {
        history.clear()
    }

    fun clearEverything() {
        history.clear()
        personas.clear()
        settings.clearAll()
        // 「清空全部数据」也一并清掉检查更新留下的本地状态（上次检查时间 / 已跳过版本）
        ServiceLocator.updateStore.clear()
    }
}
