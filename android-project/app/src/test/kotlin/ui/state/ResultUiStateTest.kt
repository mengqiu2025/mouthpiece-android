package com.mouthpiece.app.ui.state

import com.mouthpiece.app.model.GenState
import com.mouthpiece.app.model.QuotaState
import com.mouthpiece.app.model.Reply
import com.mouthpiece.app.model.ReplyKey
import com.mouthpiece.app.model.ReplySource
import com.mouthpiece.app.model.Scene
import com.mouthpiece.app.vm.MainUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [ResultUiState.from] 的纯 JVM 回归测试（不依赖 Android / Robolectric）。
 *
 * 覆盖两件事：
 * 1. 结果页真正需要的字段逐项映射（生成状态 / 失败原因 / 分享中 / 收藏判定键 / 生成中态风格列表）；
 * 2. 结果页不读取的字段（消息 / 配额 / AI 配置 / 截断标记 / 补充要求 / 强度 / 人设 / 结果页开关）
 *    变化时映射结果相等 —— 这是「无关字段变化不再触发结果页重组」的回归保障。
 *
 * 文件按任务 write scope 放在 src/test/kotlin/ui/state/，package 与被测类保持一致。
 */
class ResultUiStateTest {

    private val reply = Reply(
        styleId = "high_eq",
        styleName = "高情商",
        emoji = "🌤",
        text = "在的",
        source = ReplySource.LOCAL,
    )

    @Test
    fun mapsResultFieldsOneByOne() {
        val state = MainUiState(
            incoming = "在吗",
            genState = GenState.Done(listOf(reply)),
            aiError = "timeout",
            sharing = true,
            favoriteKeys = setOf(ReplyKey("在吗", "在的")),
        )
        val result = ResultUiState.from(state)
        assertEquals("在吗", result.incoming)
        assertEquals(GenState.Done(listOf(reply)), result.genState)
        assertEquals("timeout", result.aiError)
        assertTrue(result.sharing)
        assertEquals(setOf(ReplyKey("在吗", "在的")), result.favoriteKeys)
    }

    @Test
    fun selectedStylesFollowSceneFilter() {
        // 与 MainUiState.selectedStyles 的「当前场景内已选中」语义一致
        val allScene = ResultUiState.from(
            MainUiState(scene = Scene.ALL, selectedStyleIds = listOf("high_eq", "pro")),
        )
        assertEquals(listOf("high_eq", "pro"), allScene.selectedStyles.map { it.id })

        val workplace = ResultUiState.from(
            MainUiState(scene = Scene.WORKPLACE, selectedStyleIds = listOf("high_eq", "pro")),
        )
        assertEquals(listOf("pro"), workplace.selectedStyles.map { it.id })
    }

    @Test
    fun ignoresFieldsResultScreenNeverReads() {
        // base 与 changed 只在结果页不读取的字段上不同
        val base = MainUiState(
            incoming = "在吗",
            genState = GenState.Loading(done = 1, total = 3),
            selectedStyleIds = listOf("high_eq"),
        )
        val changed = base.copy(
            showResult = true,
            message = "已收藏到历史",
            quota = QuotaState(used = 1, limit = 10, isPro = false),
            aiReady = true,
            inputTruncated = true,
            extraHint = "不要太软",
            strength = 5,
            personaId = "p1",
        )
        assertEquals(ResultUiState.from(base), ResultUiState.from(changed))
    }

    @Test
    fun tracksFieldsResultScreenRenders() {
        // 反例保障：结果页真正渲染的字段变化必须让状态变化（否则收藏态/分享禁用态/进度不刷新）
        val base = MainUiState(
            incoming = "在吗",
            genState = GenState.Loading(done = 0, total = 3),
            selectedStyleIds = listOf("high_eq"),
        )
        assertNotEquals(ResultUiState.from(base), ResultUiState.from(base.copy(genState = GenState.Loading(1, 3))))
        assertNotEquals(ResultUiState.from(base), ResultUiState.from(base.copy(sharing = true)))
        assertNotEquals(
            ResultUiState.from(base),
            ResultUiState.from(base.copy(favoriteKeys = setOf(ReplyKey("在吗", "在的")))),
        )
        assertNotEquals(ResultUiState.from(base), ResultUiState.from(base.copy(aiError = "timeout")))
    }
}
