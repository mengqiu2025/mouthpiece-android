package com.mouthpiece.app.domain.billing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * `QuotaBilling` 的真值表测试。
 *
 * 计费判定是「AI 已配置 / 全缓存 / 有 AI 结果」三个布尔量的组合，
 * 这里穷举 8 种组合，并单独固化三条关键规则（全缓存不扣、AI 全失败不扣、离线扣）。
 */
class QuotaBillingTest {

    @Test
    fun `全缓存不扣费 —— 无论是否配置 AI、是否有 AI 结果`() {
        assertFalse(QuotaBilling.shouldConsume(aiConfigured = true, allFromCache = true, hasAiReply = true))
        assertFalse(QuotaBilling.shouldConsume(aiConfigured = true, allFromCache = true, hasAiReply = false))
        assertFalse(QuotaBilling.shouldConsume(aiConfigured = false, allFromCache = true, hasAiReply = true))
        assertFalse(QuotaBilling.shouldConsume(aiConfigured = false, allFromCache = true, hasAiReply = false))
    }

    @Test
    fun `AI 已配置但一条 AI 结果都没有则不扣费`() {
        assertFalse(QuotaBilling.shouldConsume(aiConfigured = true, allFromCache = false, hasAiReply = false))
    }

    @Test
    fun `AI 已配置且拿到 AI 结果则扣一次`() {
        assertTrue(QuotaBilling.shouldConsume(aiConfigured = true, allFromCache = false, hasAiReply = true))
    }

    @Test
    fun `离线模式（未配置 AI）照常扣费`() {
        assertTrue(QuotaBilling.shouldConsume(aiConfigured = false, allFromCache = false, hasAiReply = false))
        // 离线时理论上不会出现 AI 结果，纯函数仍按「非全缓存即扣」处理
        assertTrue(QuotaBilling.shouldConsume(aiConfigured = false, allFromCache = false, hasAiReply = true))
    }

    @Test
    fun `三个布尔量的 8 种组合真值表`() {
        // true 表示要扣费；顺序：aiConfigured, allFromCache, hasAiReply
        val expected = mapOf(
            Triple(true, false, true) to true, // 正常 AI 成功 → 扣
            Triple(true, false, false) to false, // AI 全失败 → 不扣
            Triple(true, true, true) to false, // 全缓存（缓存里有 AI 结果）→ 不扣
            Triple(true, true, false) to false, // 全缓存 → 不扣
            Triple(false, false, true) to true, // 离线 → 扣
            Triple(false, false, false) to true, // 离线 → 扣
            Triple(false, true, true) to false, // 全缓存 → 不扣
            Triple(false, true, false) to false, // 全缓存 → 不扣
        )
        for ((facts, shouldConsume) in expected) {
            val (aiConfigured, allFromCache, hasAiReply) = facts
            assertEquals(
                "aiConfigured=$aiConfigured, allFromCache=$allFromCache, hasAiReply=$hasAiReply",
                shouldConsume,
                QuotaBilling.shouldConsume(aiConfigured, allFromCache, hasAiReply),
            )
        }
    }
}
