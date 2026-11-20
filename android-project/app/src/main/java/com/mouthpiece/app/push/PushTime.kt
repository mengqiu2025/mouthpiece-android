package com.mouthpiece.app.push

import java.util.Calendar

/**
 * 推送时间计算。
 *
 * 忠实还原自 `source/com/mouthpiece/app/push/PushTime.java`（原 `PushTime.kt`）：
 * 计算「距下一个 [millisUntil] 目标整点还有多少毫秒」，供 WorkManager 的
 * `setInitialDelay(initialDelay, MILLISECONDS)` 使用。
 */
object PushTime {

    /**
     * 返回从 [now] 到「今天 [hour] 点整」的毫秒数。
     *
     * 目标时刻固定对齐到 `hour:00:00.000`；若该时刻已经过去或正好等于 [now]（`<=`），
     * 则顺延到明天同一时刻。与原实现逐条一致。
     */
    fun millisUntil(hour: Int, now: Long = System.currentTimeMillis()): Long {
        val target = Calendar.getInstance()
        target.timeInMillis = now
        target.set(Calendar.HOUR_OF_DAY, hour)
        target.set(Calendar.MINUTE, 0)
        target.set(Calendar.SECOND, 0)
        target.set(Calendar.MILLISECOND, 0)
        if (target.timeInMillis <= now) {
            target.add(Calendar.DAY_OF_MONTH, 1)
        }
        return target.timeInMillis - now
    }
}
