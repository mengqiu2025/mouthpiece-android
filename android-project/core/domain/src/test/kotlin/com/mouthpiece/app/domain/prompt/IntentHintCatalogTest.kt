package com.mouthpiece.app.domain.prompt

import com.mouthpiece.app.domain.intent.Intent
import com.mouthpiece.app.domain.style.StyleCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 意图化离线话术表单测（数据完整性）。
 *
 * 约束来自 `tools/intent/export_hints.py`：12 风格 × 6 意图 = 72 个组合，每个组合恰好 2 条，
 * 话术长度 10–60 字、不含制表符/换行。CHAT 不收录（继续用原通用话术）。
 */
class IntentHintCatalogTest {

    private val coveredIntents = listOf(
        Intent.REQUEST, Intent.INVITE, Intent.QUESTION,
        Intent.BLAME, Intent.APOLOGY, Intent.FLIRT,
    )

    @Test
    fun `覆盖全部风格与 6 个非 CHAT 意图`() {
        assertEquals(72, IntentHintCatalog.combinationCount)
        assertEquals(12, StyleCatalog.all.size)
        for (style in StyleCatalog.all) {
            for (intent in coveredIntents) {
                val hints = IntentHintCatalog.hints(style.id, intent)
                assertNotNull("缺少组合 ${style.id}/$intent", hints)
                hints!!
                assertEquals("组合 ${style.id}/$intent 必须有 2 条话术", 2, hints.size)
                for (text in hints) {
                    assertTrue("话术长度异常（${text.length}）：$text", text.length in 10..60)
                    assertTrue("话术不能含制表符/换行：$text", !text.contains('\t') && !text.contains('\n'))
                }
                assertTrue("同一组合两条话术不能重复", hints[0] != hints[1])
            }
        }
    }

    @Test
    fun `CHAT 不收录`() {
        for (style in StyleCatalog.all) {
            assertEquals(null, IntentHintCatalog.hints(style.id, Intent.CHAT))
        }
    }

    @Test
    fun `未知风格返回 null`() {
        assertEquals(null, IntentHintCatalog.hints("no_such_style", Intent.REQUEST))
    }

    @Test
    fun `保留原有通用话术不变`() {
        // 意图化话术是独立表，不得改动 StylePreset.hints（CHAT/未命中时仍用原文案）
        val highEq = StyleCatalog.byId("high_eq")!!
        assertEquals(3, highEq.hints.size)
        assertTrue(highEq.hints[0].contains("我懂你的意思"))
    }
}
