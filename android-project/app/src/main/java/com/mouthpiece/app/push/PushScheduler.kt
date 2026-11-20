package com.mouthpiece.app.push

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequest
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.mouthpiece.app.model.AppSettings
import java.util.concurrent.TimeUnit

/**
 * 推送调度（WorkManager 唯一任务）。
 *
 * 忠实还原自 `source/com/mouthpiece/app/push/PushScheduler.java`（原
 * `PushScheduler.kt`）：
 * - 两个唯一周期任务：[WORK_TIP]（用户所选小时）与 [WORK_STREAK]（固定 21 点）；
 * - 周期 24 小时，首次延迟 = [PushTime.millisUntil]；
 * - [sync]：关闭推送 → 取消两个任务；`force` → `CANCEL_AND_REENQUEUE`，否则 `KEEP`；
 * - [previewNow]：一次性任务，立即试发（设置页「预览推送」用）。
 */
object PushScheduler {

    private const val WORK_TIP = "mouthpiece_daily_tip"
    private const val WORK_STREAK = "mouthpiece_streak"

    /** 断签提醒固定 21 点。原 Kotlin 源码使用 `AppSettings.STREAK_NOTIFY_HOUR`（const，编译期内联为 21）。 */
    private val STREAK_HOUR = AppSettings.STREAK_NOTIFY_HOUR

    /**
     * 按当前设置同步推送计划。
     *
     * @param enabled 推送总开关；`false` 时取消两个唯一任务。
     * @param hour 话术推送小时（设置页 8 / 9 / 12 / 20）。
     * @param force `true` 时用 `CANCEL_AND_REENQUEUE` 重新排期；否则 `KEEP` 保持既有任务。
     */
    fun sync(context: Context, enabled: Boolean, hour: Int, force: Boolean = false) {
        val manager = WorkManager.getInstance(context)
        if (!enabled) {
            manager.cancelUniqueWork(WORK_TIP)
            manager.cancelUniqueWork(WORK_STREAK)
            return
        }
        val policy = if (force) {
            ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE
        } else {
            ExistingPeriodicWorkPolicy.KEEP
        }
        manager.enqueueUniquePeriodicWork(WORK_TIP, policy, request(DailyPushWorker.TYPE_TIP, hour))
        manager.enqueueUniquePeriodicWork(WORK_STREAK, policy, request(DailyPushWorker.TYPE_STREAK, STREAK_HOUR))
    }

    /** 立即排一个一次性任务试发通知（不改变已有的周期任务）。 */
    fun previewNow(context: Context, type: String = DailyPushWorker.TYPE_TIP) {
        val manager = WorkManager.getInstance(context)
        val workRequest = OneTimeWorkRequest.Builder(DailyPushWorker::class.java)
            .setInputData(workDataOf(DailyPushWorker.KEY_TYPE to type))
            .build()
        manager.enqueue(workRequest)
    }

    /** 24 小时周期任务 + 首次延迟到下一个目标整点。 */
    private fun request(type: String, hour: Int): PeriodicWorkRequest =
        PeriodicWorkRequest.Builder(DailyPushWorker::class.java, 24, TimeUnit.HOURS)
            .setInitialDelay(PushTime.millisUntil(hour), TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(DailyPushWorker.KEY_TYPE to type))
            .build()
}
