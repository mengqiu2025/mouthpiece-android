package com.mouthpiece.app.push

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

/**
 * `DailyTipCatalog` 的回归测试（纯 JVM）。
 *
 * 话术正文原文见 `source/com/mouthpiece/app/push/DailyTipCatalog.java`；
 * 这里只断言「目录规模 + 按天轮换 + 断签文案」这些行为约束，避免把 12 条文案抄两遍。
 */
class DailyTipCatalogTest {

    @Test
    fun catalogHasTwelveTips() {
        assertEquals(12, DailyTipCatalog.all.size)
    }

    @Test
    fun everyTipHasNonBlankTitleAndBody() {
        for (tip in DailyTipCatalog.all) {
            assertTrue(tip.title.isNotBlank())
            assertTrue(tip.body.isNotBlank())
        }
    }

    @Test
    fun streakCopyMatchesOriginal() {
        assertEquals("今天还没让嘴替开工", DailyTipCatalog.STREAK_TITLE)
        assertEquals("有句话不知道怎么回？粘过来，三秒给你几个版本。", DailyTipCatalog.STREAK_BODY)
    }

    @Test
    fun dayOfYearWrapsAround() {
        val all = DailyTipCatalog.all
        assertEquals(all[0], DailyTipCatalog.forDayOfYear(1))
        assertEquals(all[0], DailyTipCatalog.forDayOfYear(13))
        assertEquals(all[11], DailyTipCatalog.forDayOfYear(12))
        // 0 / 负数也要落进 [0, 12)：((d-1) mod n + n) mod n
        assertEquals(all[11], DailyTipCatalog.forDayOfYear(0))
        assertEquals(all[10], DailyTipCatalog.forDayOfYear(-1))
    }

    @Test
    fun todayUsesDayOfYearOfGivenInstant() {
        val now = Calendar.getInstance().apply {
            set(2026, Calendar.JANUARY, 15, 9, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val expected = DailyTipCatalog.forDayOfYear(
            Calendar.getInstance().apply { timeInMillis = now }.get(Calendar.DAY_OF_YEAR),
        )
        assertEquals(expected, DailyTipCatalog.today(now))
    }
}
