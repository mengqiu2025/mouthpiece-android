package com.mouthpiece.app.domain.intent

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 意图分类评估门禁（JVM 单测，无设备/网络）。
 *
 * 数据集：`src/test/resources/intent/labels-eval.tsv`（人工撰写、与训练集互斥的 175 条评估语料）。
 * 目的：把「模型是否真的比规则强」变成 CI 可执行的门槛，而不是口头结论：
 * 1. 模型 macro-F1 必须明显高于规则基线；
 * 2. 规则既有锚点（原 17 个测试用例）行为不得因模型加入而改变；
 * 3. 混合分类器（规则优先，CHAT 残差交给模型）不得比规则基线差。
 *
 * 若未来调整模型/语料导致门槛失败，说明这次改动**没有带来可验证的收益**，应回滚而不是放宽门槛。
 */
class IntentEvaluationTest {

    private data class Sample(val text: String, val label: Intent)

    private fun loadEval(): List<Sample> {
        val stream = javaClass.getResourceAsStream("/intent/labels-eval.tsv")
            ?: error("缺少评估集资源 /intent/labels-eval.tsv")
        return stream.bufferedReader(Charsets.UTF_8).useLines { lines ->
            lines.mapNotNull { line ->
                if (line.isBlank()) return@mapNotNull null
                val parts = line.split('\t')
                if (parts.size != 2) error("评估集格式错误：$line")
                Sample(parts[0].trim(), Intent.valueOf(parts[1].trim().uppercase()))
            }.toList()
        }
    }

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
        val samples = loadEval()
        assertTrue("评估集太小（${samples.size} 条）", samples.size >= 140)
        val perClass = Intent.entries.associateWith { intent -> samples.count { it.label == intent } }
        for ((intent, count) in perClass) {
            assertTrue("类别 $intent 样本太少（$count）", count >= 15)
        }
    }

    @Test
    fun `模型优于规则基线且达到绝对门槛`() {
        val samples = loadEval()
        val rules = RuleIntentClassifier()
        val model = ModelIntentClassifier()

        val rulesPred = samples.map { rules.classify(it.text) }
        val modelPred = samples.map { model.classify(it.text) }
        val rulesF1 = macroF1(samples, rulesPred)
        val modelF1 = macroF1(samples, modelPred)
        val rulesAcc = accuracy(samples, rulesPred)
        val modelAcc = accuracy(samples, modelPred)
        println(
            "意图评估 @eval（n=${samples.size}）：规则 macro-F1=${"%.4f".format(rulesF1)} " +
                "acc=${"%.4f".format(rulesAcc)}；模型 macro-F1=${"%.4f".format(modelF1)} " +
                "acc=${"%.4f".format(modelAcc)}",
        )

        assertTrue("模型 macro-F1（$modelF1）应达到绝对门槛 $ABSOLUTE_MACRO_F1", modelF1 >= ABSOLUTE_MACRO_F1)
        assertTrue(
            "模型 macro-F1（$modelF1）应比规则基线（$rulesF1）高至少 $MIN_IMPROVEMENT",
            modelF1 >= rulesF1 + MIN_IMPROVEMENT,
        )
    }

    @Test
    fun `混合分类器不低于规则基线`() {
        val samples = loadEval()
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
    fun `默认混合策略对规则命中输入不漂移`() {
        val rules = RuleIntentClassifier()
        val hybrid = HybridIntentClassifier()
        val anchors = listOf(
            "对不起", "我错了", "你怎么还没给我", "说好的今天给呢",
            "周末一起吃饭吗", "明天约一下", "在干嘛", "晚安",
            "帮我看看这个", "可以吗", "这个多少钱", "是这样吗？",
            "对不起，你怎么又这样",
        )
        for (text in anchors) {
            assertEquals("「$text」默认混合判断与规则不一致", rules.classify(text), hybrid.classify(text))
        }
    }

    private companion object {
        /** 模型在评估集上的绝对门槛（macro-F1）。 */
        const val ABSOLUTE_MACRO_F1 = 0.75

        /** 相对规则基线的最小提升。 */
        const val MIN_IMPROVEMENT = 0.03
    }
}
