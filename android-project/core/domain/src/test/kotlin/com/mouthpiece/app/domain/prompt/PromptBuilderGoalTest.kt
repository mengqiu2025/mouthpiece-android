package com.mouthpiece.app.domain.prompt

import com.mouthpiece.app.domain.style.StyleCatalog
import com.mouthpiece.app.model.CommunicationGoal
import com.mouthpiece.app.model.ReplyRequest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PromptBuilderGoalTest {

    private val request = ReplyRequest(
        incoming = "这个需求今晚能给我吗？",
        styles = listOf(StyleCatalog.byId("pro")!!),
        strength = 3,
        persona = null,
        goal = CommunicationGoal.EASE,
    )

    @Test
    fun `指定目的时 system 包含沟通目的与沟通策略`() {
        val system = PromptBuilder.system(request)
        assertTrue(system.contains("【沟通目的】"))
        assertTrue(system.contains("缓和关系"))
        assertTrue(system.contains("【沟通策略】"))
        assertTrue(system.contains("稳妥得体"))
    }

    @Test
    fun `未指定目的时不拼接沟通目的段`() {
        val system = PromptBuilder.system(request.copy(goal = null))
        assertFalse(system.contains("【沟通目的】"))
        assertTrue(system.contains("【沟通策略】"))
    }

    @Test
    fun `不同目的与策略有不同指令`() {
        val other = PromptBuilder.system(
            request.copy(
                goal = CommunicationGoal.DECLINE,
                styles = listOf(StyleCatalog.byId("high_eq")!!),
            ),
        )
        assertTrue(other.contains("礼貌拒绝"))
        assertTrue(other.contains("温和坚定"))
        assertFalse(other.contains("缓和关系"))
    }
}
