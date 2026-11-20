package com.mouthpiece.app.push

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * `PushTime.millisUntil` 的回归测试（纯 JVM，不需要 Android 运行时）。
 *
 * 语义与 `source/com/mouthpiece/app/push/PushTime.java` 一致：
 * 目标对齐到 `hour:00:00.000`，已过去或正好等于现在则顺延一天。
 */
class PushTimeTest {

    /** 构造某个固定时刻（毫秒清零），避免依赖测试运行时间。 */
    private fun at(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long {
        val calendar = Calendar.getInstance()
        calendar.set(year, month - 1, day, hour, minute, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        return calendar.timeInMillis
    }

    @Test
    fun sameDayTargetIsInTheFuture() {
        val now = at(2026, 1, 15, 8, 0)
        assertEquals(TimeUnit.HOURS.toMillis(1), PushTime.millisUntil(9, now))
    }

    @Test
    fun pastHourRollsToNextDay() {
        val now = at(2026, 1, 15, 10, 0)
        assertEquals(TimeUnit.HOURS.toMillis(23), PushTime.millisUntil(9, now))
    }

    @Test
    fun exactlyOnTargetRollsToNextDay() {
        val now = at(2026, 1, 15, 9, 0)
        assertEquals(TimeUnit.DAYS.toMillis(1), PushTime.millisUntil(9, now))
    }

    @Test
    fun midnightTargetFromLateEvening() {
        val now = at(2026, 1, 15, 23, 30)
        assertEquals(TimeUnit.MINUTES.toMillis(30), PushTime.millisUntil(0, now))
    }

    @Test
    fun resultIsAlwaysWithinOneDayAndAlignedToWholeHour() {
        val samples = listOf(
            at(2026, 1, 15, 0, 0),
            at(2026, 1, 15, 8, 59),
            at(2026, 1, 15, 12, 0),
            at(2026, 1, 15, 20, 30),
        )
        for (now in samples) {
            for (hour in listOf(0, 8, 9, 12, 20, 23)) {
                val delay = PushTime.millisUntil(hour, now)
                assertTrue("delay 必须为正: hour=$hour delay=$delay", delay > 0)
                assertTrue(
                    "delay 不能超过 24h: hour=$hour delay=$delay",
                    delay <= TimeUnit.DAYS.toMillis(1),
                )

                val target = Calendar.getInstance()
                target.timeInMillis = now + delay
                assertEquals(hour, target.get(Calendar.HOUR_OF_DAY))
                assertEquals(0, target.get(Calendar.MINUTE))
                assertEquals(0, target.get(Calendar.SECOND))
                assertEquals(0, target.get(Calendar.MILLISECOND))
            }
        }
    }
}
