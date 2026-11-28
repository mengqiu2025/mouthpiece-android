package com.mouthpiece.app.domain.prompt

import com.mouthpiece.app.domain.intent.Intent
import com.mouthpiece.app.domain.intent.RuleIntentClassifier
import com.mouthpiece.app.domain.style.StyleCatalog
import com.mouthpiece.app.model.ReplyRequest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 离线引擎按意图选话术的单测（默认规则分类器，行为可复现）。
 *
 * 关键不变量：
 * 1. 非 CHAT 意图 → 用 [IntentHintCatalog] 的实验层话术；
 * 2. CHAT（闲聊/陈述）→ 仍然用 `StylePreset.hints` 的原通用话术（既有文案不漂移）；
 * 3. `seed` 在同一意图的 2 条话术之间轮换（「换一批」有效）。
 */
class LocalTemplateEngineIntentHintTest {

    private val rules = RuleIntentClassifier()
    private val highEq = StyleCatalog.byId("high_eq")!!

    private fun request(text: String) = ReplyRequest(
        incoming = text,
        styles = listOf(highEq),
        strength = 3,
        persona = null,
    )

    @Test
    fun `请求意图使用意图化话术`() {
        val text = "帮我改一下这个方案"
        assertEquals(Intent.REQUEST, rules.classify(text))
        val expected = IntentHintCatalog.hints(highEq.id, Intent.REQUEST)!![0].replace("{他}", "你")
        val actual = LocalTemplateEngine().generate(request(text), seed = 0).first().text
        assertEquals(expected, actual)
    }

    @Test
    fun `闲聊仍使用原通用话术`() {
        val text = "好的"
        assertEquals(Intent.CHAT, rules.classify(text))
        val reply = LocalTemplateEngine().generate(request(text), seed = 0).first()
        // 原 hints[0]：「我懂你的意思，换我可能也会这么想。不过说实话，{他}要是方便的话…」
        assertTrue("CHAT 应回退原通用话术，实际：${reply.text}", reply.text.contains("你要是方便"))
    }

    @Test
    fun `同一意图按 seed 轮换两条话术`() {
        val text = "帮我改一下这个方案"
        val engine = LocalTemplateEngine()
        val first = engine.generate(request(text), seed = 0).first().text
        val second = engine.generate(request(text), seed = 1).first().text
        assertTrue("seed 0/1 应轮换到不同话术", first != second)
        val catalog = IntentHintCatalog.hints(highEq.id, Intent.REQUEST)!!
        assertEquals(setOf(catalog[0].replace("{他}", "你"), catalog[1].replace("{他}", "你")), setOf(first, second))
    }

    @Test
    fun `关闭意图话术开关时回退原通用话术`() {
        // 一键回滚：intentHintsEnabled=false 时即使意图是 REQUEST 也用原 hints
        val text = "帮我改一下这个方案"
        val reply = LocalTemplateEngine(intentHintsEnabled = false)
            .generate(request(text), seed = 0)
            .first()
        assertTrue("应回退原通用话术：${reply.text}", reply.text.contains("我懂你的意思"))
    }

    @Test
    fun `人设称呼替换意图化话术里的占位符`() {
        val text = "帮我改一下这个方案"
        val persona = com.mouthpiece.app.model.Persona("p1", "老板", "直属上级", "", "")
        val reply = LocalTemplateEngine().generate(
            ReplyRequest(incoming = text, styles = listOf(highEq), strength = 3, persona = persona),
            seed = 0,
        ).first()
        assertTrue("不应残留占位符：${reply.text}", !reply.text.contains("{他}"))
        val catalog = IntentHintCatalog.hints(highEq.id, Intent.REQUEST)!!
        val hasPlaceholder = catalog.any { it.contains("{他}") }
        if (hasPlaceholder) {
            assertTrue("人设称呼应替换进话术：${reply.text}", reply.text.contains("老板"))
        }
    }
}
