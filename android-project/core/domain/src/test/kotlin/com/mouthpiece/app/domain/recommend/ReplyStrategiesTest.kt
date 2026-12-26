package com.mouthpiece.app.domain.recommend

import com.mouthpiece.app.domain.style.StyleCatalog
import com.mouthpiece.app.model.CommunicationGoal
import com.mouthpiece.app.model.Reply
import com.mouthpiece.app.model.ReplySource
import com.mouthpiece.app.model.ReplyStrategy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReplyStrategiesTest {

    private fun reply(styleId: String, text: String = styleId) = Reply(
        styleId = styleId,
        styleName = styleId,
        emoji = "",
        text = text,
        source = ReplySource.LOCAL,
    )

    @Test
    fun `默认三种风格覆盖三套沟通策略`() {
        val mapped = StyleCatalog.defaultSelection.map(ReplyStrategies::of).toSet()
        assertEquals(
            setOf(ReplyStrategy.STEADY, ReplyStrategy.NATURAL, ReplyStrategy.GENTLE_FIRM),
            mapped,
        )
        assertEquals(ReplyStrategy.STEADY, ReplyStrategies.of("pro"))
        assertEquals(ReplyStrategy.NATURAL, ReplyStrategies.of("funny"))
        assertEquals(ReplyStrategy.GENTLE_FIRM, ReplyStrategies.of("high_eq"))
    }

    @Test
    fun `结果按稳妥得体自然直接温和坚定排序`() {
        val ordered = ReplyStrategies.ordered(
            listOf(reply("funny"), reply("high_eq"), reply("pro")),
        )
        assertEquals(listOf("pro", "funny", "high_eq"), ordered.map { it.styleId })
    }

    @Test
    fun `推荐位优先稳妥得体再回退温和坚定`() {
        assertEquals("pro", ReplyStrategies.recommended(listOf(reply("funny"), reply("pro")))?.styleId)
        assertEquals("high_eq", ReplyStrategies.recommended(listOf(reply("funny"), reply("high_eq")))?.styleId)
        assertNull(ReplyStrategies.recommended(listOf(reply("funny"))))
    }

    @Test
    fun `六种目的都有非空的提示词`() {
        CommunicationGoal.entries.forEach { goal ->
            assertTrue(ReplyStrategies.goalInstruction(goal).isNotBlank())
        }
        ReplyStrategy.entries.forEach { strategy ->
            assertTrue(ReplyStrategies.instruction(strategy).isNotBlank())
        }
    }
}
