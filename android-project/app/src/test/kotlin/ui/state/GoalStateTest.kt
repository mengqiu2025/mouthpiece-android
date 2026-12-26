package com.mouthpiece.app.ui.state

import com.mouthpiece.app.domain.intent.Intent
import com.mouthpiece.app.model.CommunicationGoal
import com.mouthpiece.app.vm.MainUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GoalStateTest {

    private val blamed = MainUiState(
        incoming = "这个需求今晚能给我吗？你怎么每次都拖到最后一天。",
        selectedStyleIds = listOf("pro"),
        intent = Intent.BLAME,
    )

    @Test
    fun `未手选时跟随意图建议目的`() {
        assertEquals(CommunicationGoal.EASE, blamed.suggestedGoal)
        assertEquals(CommunicationGoal.EASE, blamed.effectiveGoal)
        val home = HomeUiState.from(blamed)
        assertEquals(CommunicationGoal.EASE, home.goal)
        assertTrue(home.goalIsSuggested)
    }

    @Test
    fun `手选目的覆盖建议且不再标为 AI 建议`() {
        val picked = blamed.copy(goal = CommunicationGoal.BUY_TIME)
        assertEquals(CommunicationGoal.BUY_TIME, picked.effectiveGoal)
        val home = HomeUiState.from(picked)
        assertEquals(CommunicationGoal.BUY_TIME, home.goal)
        assertFalse(home.goalIsSuggested)
    }

    @Test
    fun `空输入和闲聊不产生建议目的`() {
        assertNull(MainUiState().suggestedGoal)
        val chat = blamed.copy(intent = Intent.CHAT)
        assertNull(chat.suggestedGoal)
        assertNull(chat.effectiveGoal)
        val home = HomeUiState.from(chat)
        assertNull(home.goal)
        assertFalse(home.goalIsSuggested)
    }

    @Test
    fun `手选目的在意图变化后仍保留`() {
        val picked = blamed.copy(goal = CommunicationGoal.ADVANCE)
        assertEquals(CommunicationGoal.ADVANCE, picked.copy(intent = Intent.CHAT).effectiveGoal)
    }
}
