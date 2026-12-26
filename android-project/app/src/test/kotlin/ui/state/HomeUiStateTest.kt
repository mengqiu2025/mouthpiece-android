package com.mouthpiece.app.ui.state

import com.mouthpiece.app.domain.intent.Intent
import com.mouthpiece.app.domain.style.StyleCatalog
import com.mouthpiece.app.model.GenState
import com.mouthpiece.app.model.QuotaState
import com.mouthpiece.app.model.Reply
import com.mouthpiece.app.model.ReplyKey
import com.mouthpiece.app.model.ReplySource
import com.mouthpiece.app.model.Scene
import com.mouthpiece.app.vm.MainUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [HomeUiState.from] 的纯 JVM 回归测试（不依赖 Android / Robolectric）。
 *
 * 覆盖两件事：
 * 1. 首页真正需要的字段与派生值逐项映射，行为与拆分前一致；
 * 2. 首页不读取的字段（消息 / 收藏集合 / 生成状态 / 分享中 / 结果页开关）变化时，
 *    映射结果相等 —— 这是「无关字段变化不再触发首页重组」的回归保障。
 *
 * 文件按任务 write scope 放在 src/test/kotlin/ui/state/，package 与被测类保持一致。
 */
class HomeUiStateTest {

    @Test
    fun mapsHomeFieldsOneByOne() {
        val state = MainUiState(
            incoming = "这个需求今晚能给我吗？",
            scene = Scene.WORKPLACE,
            selectedStyleIds = listOf("pro"),
            strength = 4,
            extraHint = "不要太软",
            personaId = "p1",
            quota = QuotaState(used = 2, limit = 10, isPro = false),
            aiReady = true,
            aiError = "timeout",
            inputTruncated = false,
        )
        val home = HomeUiState.from(state)
        assertEquals(state.incoming, home.incoming)
        assertEquals(Scene.WORKPLACE, home.scene)
        assertEquals(listOf("pro"), home.selectedStyleIds)
        assertEquals(4, home.strength)
        assertEquals("不要太软", home.extraHint)
        assertEquals("p1", home.personaId)
        assertTrue(home.aiReady)
        assertEquals("timeout", home.aiError)
        assertFalse(home.inputTruncated)
        assertFalse(home.inputOverLimit)
        assertTrue(home.canGenerate)
        assertEquals("今日剩余 8/10 次", home.quotaText)
    }

    @Test
    fun ignoresFieldsHomeScreenNeverReads() {
        // base 与 changed 只在首页不读取的字段上不同：genState / showResult / message / sharing / favoriteKeys
        val base = MainUiState(incoming = "在吗", selectedStyleIds = listOf("high_eq"))
        val changed = base.copy(
            genState = GenState.Done(
                listOf(Reply("high_eq", "高情商", "🌤", "在的", ReplySource.LOCAL)),
            ),
            showResult = true,
            message = "已复制",
            sharing = true,
            favoriteKeys = setOf(ReplyKey("在吗", "在的")),
        )
        assertEquals(HomeUiState.from(base), HomeUiState.from(changed))
    }

    @Test
    fun incomingChangeStillProducesNewHomeState() {
        // 反例保障：输入框打字必须让首页状态变化，否则文字无法回显
        val base = MainUiState(incoming = "在吗", selectedStyleIds = listOf("high_eq"))
        assertNotEquals(HomeUiState.from(base), HomeUiState.from(base.copy(incoming = "在吗？")))
    }

    @Test
    fun quotaTextFollowsProSwitch() {
        assertEquals("今日剩余 10/10 次", HomeUiState.from(MainUiState()).quotaText)
        assertEquals(
            "会员 · 无限次",
            HomeUiState.from(MainUiState(quota = QuotaState(used = 0, limit = 10, isPro = true))).quotaText,
        )
    }

    @Test
    fun inputFlagsAndCanGenerateFollowMainUiStateDerivedValues() {
        // 601 字：超软上限、不可生成（与 MainUiState.canGenerate 的行为一致）
        val tooLong = MainUiState(incoming = "a".repeat(601), selectedStyleIds = listOf("high_eq"))
        val home = HomeUiState.from(tooLong)
        assertTrue(home.inputOverLimit)
        assertFalse(home.inputTruncated)
        assertFalse(home.canGenerate)

        // 硬截断标记由 ViewModel 写入，映射后原样透传
        assertTrue(HomeUiState.from(MainUiState(incoming = "b", inputTruncated = true)).inputTruncated)
    }

    // -----------------------------------------------------------------------
    // 2026-11-28 新增：意图提示 + 推荐风格映射
    // -----------------------------------------------------------------------

    @Test
    fun `空输入或闲聊时不展示意图标签`() {
        assertEquals(null, HomeUiState.from(MainUiState()).intentLabel)
        assertEquals(null, HomeUiState.from(MainUiState(incoming = "好的", intent = Intent.CHAT)).intentLabel)
    }

    @Test
    fun `非闲聊意图映射为中文标签`() {
        assertEquals("指责", HomeUiState.from(MainUiState(incoming = "你怎么又这样", intent = Intent.BLAME)).intentLabel)
        assertEquals("请求", HomeUiState.from(MainUiState(incoming = "帮我改下", intent = Intent.REQUEST)).intentLabel)
    }

    @Test
    fun `推荐风格原样透传`() {
        val styles = listOf(StyleCatalog.byId("high_eq")!!)
        val home = HomeUiState.from(
            MainUiState(incoming = "帮我改下", intent = Intent.REQUEST, recommendedStyles = styles),
        )
        assertEquals(styles, home.recommendedStyles)
    }

    // -----------------------------------------------------------------------
    // v6 新增：主按钮的「生成中」形态只跟随 genState 是否为 Loading
    // -----------------------------------------------------------------------

    @Test
    fun `generating 只在加载态为真`() {
        val idle = MainUiState(incoming = "在吗", selectedStyleIds = listOf("high_eq"))
        assertFalse(HomeUiState.from(idle).generating)
        assertTrue(
            HomeUiState.from(idle.copy(genState = GenState.Loading(done = 1, total = 3))).generating,
        )
        assertFalse(
            HomeUiState.from(
                idle.copy(
                    genState = GenState.Done(
                        listOf(Reply("high_eq", "高情商", "🌤", "在的", ReplySource.LOCAL)),
                    ),
                ),
            ).generating,
        )
    }

    @Test
    fun `加载态变化会让首页状态变化但不影响可生成判断`() {
        // 主按钮需要跟着「生成中」变形，所以加载态必须让首页状态变化；
        // 但 canGenerate 仍只由输入/配额决定，按钮可用性逻辑不变。
        val idle = MainUiState(incoming = "在吗", selectedStyleIds = listOf("high_eq"))
        val loading = idle.copy(genState = GenState.Loading(done = 0, total = 3))
        assertNotEquals(HomeUiState.from(idle), HomeUiState.from(loading))
        assertTrue(HomeUiState.from(loading).canGenerate)
    }
}
