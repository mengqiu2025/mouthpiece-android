package com.mouthpiece.app.domain.prompt

import com.mouthpiece.app.domain.style.StyleCatalog
import com.mouthpiece.app.model.CommunicationGoal
import com.mouthpiece.app.model.ReplyRequest
import com.mouthpiece.app.model.ReplyStrategy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GoalHintCatalogTest {

    @Test
    fun `每个目的与策略都有两条非空离线话术`() {
        CommunicationGoal.entries.forEach { goal ->
            ReplyStrategy.entries.forEach { strategy ->
                val hints = GoalHintCatalog.hints(goal, strategy)
                assertEquals(2, hints.size)
                assertTrue(hints.all { it.isNotBlank() })
            }
        }
    }

    @Test
    fun `默认三种风格在选定目的后使用目标策略话术`() {
        val request = ReplyRequest(
            incoming = "这个需求今晚能给我吗？",
            styles = StyleCatalog.byIds(StyleCatalog.defaultSelection),
            strength = 3,
            persona = null,
            goal = CommunicationGoal.EASE,
        )
        val replies = LocalTemplateEngine().generate(request, seed = 0)
        assertEquals(3, replies.size)

        replies.forEach { reply ->
            val strategy = com.mouthpiece.app.domain.recommend.ReplyStrategies.of(reply.styleId)
            assertEquals(GoalHintCatalog.hints(CommunicationGoal.EASE, strategy)[0], reply.text)
        }
        assertTrue(replies.any { it.text.contains("今晚我先给你一版能用的") })
    }

    @Test
    fun `同一目的按 seed 轮换两条目标话术`() {
        val request = ReplyRequest(
            incoming = "这个需求今晚能给我吗？",
            styles = listOf(StyleCatalog.byId("pro")!!),
            strength = 3,
            persona = null,
            goal = CommunicationGoal.EASE,
        )
        val engine = LocalTemplateEngine()
        val first = engine.generate(request, seed = 0).first().text
        val second = engine.generate(request, seed = 1).first().text
        assertNotEquals(first, second)
        assertEquals(
            GoalHintCatalog.hints(CommunicationGoal.EASE, ReplyStrategy.STEADY).toSet(),
            setOf(first, second),
        )
    }

    @Test
    fun `未指定目的时保持原有风格意图话术`() {
        val request = ReplyRequest(
            incoming = "帮我改一下这个方案",
            styles = listOf(StyleCatalog.byId("high_eq")!!),
            strength = 3,
            persona = null,
        )
        val reply = LocalTemplateEngine().generate(request, seed = 0).first()
        val expected = IntentHintCatalog.hints("high_eq", com.mouthpiece.app.domain.intent.Intent.REQUEST)!![0]
            .replace("{他}", "你")
        assertEquals(expected, reply.text)
    }

    @Test
    fun `非默认风格在指定目的时仍走原有风格意图话术`() {
        val request = ReplyRequest(
            incoming = "帮我改一下这个方案",
            styles = listOf(StyleCatalog.byId("soft_no")!!),
            strength = 3,
            persona = null,
            goal = CommunicationGoal.DECLINE,
        )
        val reply = LocalTemplateEngine().generate(request, seed = 0).first()
        val expected = IntentHintCatalog.hints(
            "soft_no",
            com.mouthpiece.app.domain.intent.Intent.REQUEST,
        )!![0]
        assertEquals(expected, reply.text)
    }
}
