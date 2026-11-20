package com.mouthpiece.app.vm

import com.mouthpiece.app.domain.style.StyleCatalog
import com.mouthpiece.app.model.GenState
import com.mouthpiece.app.model.QuotaState
import com.mouthpiece.app.model.ReplyKey
import com.mouthpiece.app.model.Scene
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * `MainUiState` 的回归测试（纯 JVM）。
 *
 * 断言默认值、派生值与收藏判定 —— 这些是 `source/com/mouthpiece/app/vm/MainUiState.java`
 * 里真实存在的行为，重写后必须保持一致。
 */
class MainUiStateTest {

    @Test
    fun defaultsMatchOriginalSyntheticConstructor() {
        val state = MainUiState()
        assertEquals("", state.incoming)
        assertEquals(Scene.ALL, state.scene)
        assertEquals(StyleCatalog.defaultSelection, state.selectedStyleIds)
        assertEquals(3, state.strength)
        assertEquals("", state.extraHint)
        assertEquals(null, state.personaId)
        assertEquals(GenState.Idle, state.genState)
        assertFalse(state.showResult)
        assertEquals(null, state.message)
        assertEquals(QuotaState(0, 10, false), state.quota)
        assertFalse(state.aiReady)
        assertFalse(state.sharing)
        assertEquals(null, state.aiError)
        assertFalse(state.inputTruncated)
        assertTrue(state.favoriteKeys.isEmpty())
    }

    @Test
    fun canGenerateRequiresInputAndSceneSelection() {
        assertFalse(MainUiState().canGenerate)
        assertFalse(MainUiState(incoming = "   ").canGenerate)

        val valid = MainUiState(
            incoming = "在吗",
            selectedStyleIds = listOf("high_eq"),
            scene = Scene.ALL,
        )
        assertTrue(valid.canGenerate)

        // 切到「职场」场景后，通用风格不算当前场景内的选中
        val otherScene = valid.copy(scene = Scene.WORKPLACE)
        assertFalse(otherScene.canGenerate)
    }

    @Test
    fun inputOverLimitUsesTrimmedLength() {
        assertFalse(MainUiState(incoming = "a".repeat(600)).inputOverLimit)
        assertTrue(MainUiState(incoming = "a".repeat(601)).inputOverLimit)
        assertFalse(MainUiState(incoming = "  " + "a".repeat(600) + "  ").inputOverLimit)
    }

    @Test
    fun quotaTextDependsOnPro() {
        assertEquals(
            "今日剩余 7/10 次",
            MainUiState(quota = QuotaState(used = 3, limit = 10, isPro = false)).quotaText,
        )
        assertEquals(
            "会员 · 无限次",
            MainUiState(quota = QuotaState(used = 99, limit = 10, isPro = true)).quotaText,
        )
    }

    @Test
    fun isFavoriteUsesTrimmedIncomingAndReplyText() {
        val state = MainUiState(
            incoming = "  在吗  ",
            favoriteKeys = setOf(ReplyKey(incoming = "在吗", reply = "在的")),
        )
        assertTrue(state.isFavorite("在的"))
        assertFalse(state.isFavorite("不在"))
    }

    @Test
    fun selectedStylesOnlyContainsCurrentSceneStyles() {
        val state = MainUiState(
            scene = Scene.WORKPLACE,
            selectedStyleIds = listOf("high_eq", "pro"),
        )
        assertEquals(listOf("pro"), state.selectedStyles.map { it.id })
    }
}
