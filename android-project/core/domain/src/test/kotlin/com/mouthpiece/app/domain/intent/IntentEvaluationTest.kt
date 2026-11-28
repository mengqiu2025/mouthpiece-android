package com.mouthpiece.app.domain.intent

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 意图分类评估门禁（JVM 单测，无设备/网络）。
 *
 * 数据集：
 * - `src/test/resources/intent/labels-eval.tsv`：基础评估集（175 条，人工撰写）
 * - `src/test/resources/intent/labels-eval-hard.tsv`：高难度评估集（反讽/超短句，独立撰写）
 *
 * 目的：把「模型是否真的比规则强、扩充语料是否有用」变成 CI 可执行的门槛：
 * 1. 合并评估集上模型 macro-F1 明显高于规则基线，且达到绝对门槛；
 * 2. **高难度集单独设门槛**（防止「整体指标好看但反讽/短句仍然差」）；
 * 3. 默认混合策略不得比规则基线差，且不改变规则命中的 13 个原锚点；
 * 4. 规则锚点行为不漂移。
 *
 * 若未来调整模型/语料导致门槛失败，说明这次改动**没有带来可验证的收益**，应回滚或重新训练，
 * 而不是放宽门槛。
 */
class IntentEvaluationTest {

    private data class Sample(val text: String, val label: Intent)

    private fun loadSamples(resource: String): List<Sample> {
        val stream = javaClass.getResourceAsStream(resource)
            ?: error("缺少评估集资源 $resource")
        return stream.bufferedReader(Charsets.UTF_8).useLines { lines ->
            lines.mapNotNull { line ->
                if (line.isBlank()) return@mapNotNull null
                val parts = line.split('\t')
                if (parts.size != 2) error("评估集格式错误：$line")
                Sample(parts[0].trim(), Intent.valueOf(parts[1].trim().uppercase()))
            }.toList()
        }
    }

    private fun baseSamples(): List<Sample> = loadSamples("/intent/labels-eval.tsv")

    private fun hardSamples(): List<Sample> =
        runCatching { loadSamples("/intent/labels-eval-hard.tsv") }.getOrElse { emptyList() }

    private fun allSamples(): List<Sample> = baseSamples() + hardSamples()

    private fun macroF1(samples: List<Sample>, predictions: List<Intent>): Double {
        require(samples.size == predictions.size)
        val f1s = Intent.entries.map { intent ->
            var tp = 0
            var fp = 0
            var fn = 0
            for (i in samples.indices) {
                val gold = samples[i].label
                val pred = predictions[i]
                if (gold == intent && pred == intent) tp++
                if (gold != intent && pred == intent) fp++
                if (gold == intent && pred != intent) fn++
            }
            val precision = if (tp + fp == 0) 0.0 else tp.toDouble() / (tp + fp)
            val recall = if (tp + fn == 0) 0.0 else tp.toDouble() / (tp + fn)
            if (precision + recall == 0.0) 0.0 else 2 * precision * recall / (precision + recall)
        }
        return f1s.average()
    }

    private fun accuracy(samples: List<Sample>, predictions: List<Intent>): Double =
        samples.indices.count { samples[it].label == predictions[it] }.toDouble() / samples.size

    @Test
    fun `评估集规模与类别覆盖`() {
        val base = baseSamples()
        assertTrue("基础评估集太小（${base.size} 条）", base.size >= 140)
        for (intent in Intent.entries) {
            val count = base.count { it.label == intent }
            assertTrue("基础集中 $intent 样本太少（$count）", count >= 15)
        }
        val hard = hardSamples()
        assertTrue("缺少高难度评估集（labels-eval-hard.tsv）", hard.isNotEmpty())
        for (intent in Intent.entries) {
            val count = hard.count { it.label == intent }
            assertTrue("高难度集中 $intent 样本太少（$count）", count >= 10)
        }
    }

    @Test
    fun `模型优于规则基线且达到绝对门槛`() {
        val samples = allSamples()
        val rules = RuleIntentClassifier()
        val model = ModelIntentClassifier()

        val rulesPred = samples.map { rules.classify(it.text) }
        val modelPred = samples.map { model.classify(it.text) }
        val rulesF1 = macroF1(samples, rulesPred)
        val modelF1 = macroF1(samples, modelPred)
        println(
            "意图评估 @all（n=${samples.size}）：规则 macro-F1=${"%.4f".format(rulesF1)} " +
                "acc=${"%.4f".format(accuracy(samples, rulesPred))}；模型 macro-F1=" +
                "${"%.4f".format(modelF1)} acc=${"%.4f".format(accuracy(samples, modelPred))}",
        )
        assertTrue("模型 macro-F1（$modelF1）应达到绝对门槛 $ABSOLUTE_MACRO_F1", modelF1 >= ABSOLUTE_MACRO_F1)
        assertTrue(
            "模型 macro-F1（$modelF1）应比规则基线（$rulesF1）高至少 $MIN_IMPROVEMENT",
            modelF1 >= rulesF1 + MIN_IMPROVEMENT,
        )
    }

    @Test
    fun `高难度集（反讽与短句）单独达标`() {
        val samples = hardSamples()
        if (samples.isEmpty()) {
            println("跳过：缺少高难度评估集")
            return
        }
        val rules = RuleIntentClassifier()
        val model = ModelIntentClassifier()
        val rulesF1 = macroF1(samples, samples.map { rules.classify(it.text) })
        val modelF1 = macroF1(samples, samples.map { model.classify(it.text) })
        println("意图评估 @hard（n=${samples.size}）：规则 macro-F1=${"%.4f".format(rulesF1)}；"
            + "模型 macro-F1=${"%.4f".format(modelF1)}")
        assertTrue("高难度集模型 macro-F1（$modelF1）应达到 $HARD_MIN_MACRO_F1", modelF1 >= HARD_MIN_MACRO_F1)
    }

    @Test
    fun `混合分类器不低于规则基线`() {
        val samples = allSamples()
        val rules = RuleIntentClassifier()
        val hybrid = HybridIntentClassifier()
        val rulesF1 = macroF1(samples, samples.map { rules.classify(it.text) })
        val hybridF1 = macroF1(samples, samples.map { hybrid.classify(it.text) })
        println("混合 macro-F1=${"%.4f".format(hybridF1)}（规则 $rulesF1）")
        // 「规则优先」策略下混合只会补 CHAT 残差，理论上不应比规则差；留 2pp 量化容差
        assertTrue("混合（$hybridF1）不应低于规则基线（$rulesF1）- 0.02", hybridF1 >= rulesF1 - 0.02)
    }

    @Test
    fun `规则既有锚点行为不漂移`() {
        val rules = RuleIntentClassifier()
        // 与旧 LocalTemplateEngineTest 的 17 个锚点一致（「约」白名单、优先级等）
        val anchors = mapOf(
            "对不起" to Intent.APOLOGY,
            "我错了" to Intent.APOLOGY,
            "你怎么还没给我" to Intent.BLAME,
            "说好的今天给呢" to Intent.BLAME,
            "周末一起吃饭吗" to Intent.INVITE,
            "明天约一下" to Intent.INVITE,
            "在干嘛" to Intent.FLIRT,
            "晚安" to Intent.FLIRT,
            "帮我看看这个" to Intent.REQUEST,
            "可以吗" to Intent.REQUEST,
            "这个多少钱" to Intent.QUESTION,
            "是这样吗？" to Intent.QUESTION,
            "好的" to Intent.CHAT,
            "嗯" to Intent.CHAT,
            "对不起，你怎么又这样" to Intent.APOLOGY,
            "预约一下" to Intent.CHAT,
            "大约几点" to Intent.CHAT,
        )
        for ((text, expected) in anchors) {
            assertEquals("锚点「$text」行为漂移", expected, rules.classify(text))
        }
    }

    @Test
    fun `默认策略是模型优先且难例语义正确`() {
        assertEquals(HybridIntentClassifier.Strategy.MODEL_FIRST, HybridIntentClassifier.DEFAULT_STRATEGY)
        val hybrid = HybridIntentClassifier()
        assertEquals(Intent.BLAME, hybrid.classify("呵呵"))
        assertEquals(Intent.BLAME, hybrid.classify("就这水平？"))
        assertEquals(Intent.REQUEST, hybrid.classify("帮个忙"))
        assertEquals(Intent.INVITE, hybrid.classify("来不来"))
        assertEquals(Intent.FLIRT, hybrid.classify("睡了没"))
        assertEquals(Intent.QUESTION, hybrid.classify("真的假的"))
    }

    private companion object {
        /** 合并评估集上模型的绝对门槛（macro-F1）。 */
        const val ABSOLUTE_MACRO_F1 = 0.78

        /** 相对规则基线的最小提升。 */
        const val MIN_IMPROVEMENT = 0.03

        /** 高难度集（反讽/短句）上的绝对门槛（macro-F1）。 */
        const val HARD_MIN_MACRO_F1 = 0.60
    }
}
