package com.mouthpiece.app.push

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ListenableWorker
import androidx.work.WorkerParameters
import com.mouthpiece.app.data.storage.SettingsStore

/**
 * 每日推送 Worker：话术推送 / 断签提醒。
 *
 * 忠实还原自 `source/com/mouthpiece/app/push/DailyPushWorker.java`（原
 * `DailyPushWorker.kt`）：
 * - 推送总开关关闭 → 直接 `success`，不发通知；
 * - `push_type == "streak"` → 断签提醒（今天已经活跃过就不发）；
 * - 其余（含未传 `push_type`）→ 当天话术推送；
 * - 任何发送异常都吞掉并返回 `success`（避免 WorkManager 重试造成重复通知）。
 */
class DailyPushWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): ListenableWorker.Result {
        val store = SettingsStore(applicationContext)
        if (!store.settings.value.notifyEnabled) {
            return ListenableWorker.Result.success()
        }
        return try {
            if (inputData.getString(KEY_TYPE) == TYPE_STREAK) {
                sendStreakIfNeeded(store)
            } else {
                sendDailyTip()
            }
            ListenableWorker.Result.success()
        } catch (e: Throwable) {
            ListenableWorker.Result.success()
        }
    }

    /** 当天话术推送（通知 id 1001）。 */
    private fun sendDailyTip() {
        val tip = DailyTipCatalog.today()
        PushNotifier.show(applicationContext, ID_TIP, tip.title, tip.body)
    }

    /**
     * 断签提醒（通知 id 1002）：只有「今天一次都没用过」（最近活跃日期 != 今天）
     * 才发；否则静默返回。
     */
    private fun sendStreakIfNeeded(store: SettingsStore) {
        if (store.lastActiveDate() == store.today()) {
            return
        }
        PushNotifier.show(applicationContext, ID_STREAK, DailyTipCatalog.STREAK_TITLE, DailyTipCatalog.STREAK_BODY)
    }

    companion object {
        const val ID_TIP = 1001
        const val ID_STREAK = 1002
        const val KEY_TYPE = "push_type"
        const val TYPE_TIP = "daily_tip"
        const val TYPE_STREAK = "streak"
    }
}
