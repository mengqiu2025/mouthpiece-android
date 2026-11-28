package com.mouthpiece.app.domain.intent

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * 混合分类器单测（注入假模型，不依赖真实权重）。
 *
 * 覆盖：
 * - 规则优先策略：规则命中时确定性返回，只有规则落到 CHAT 才问模型；
 * - 模型置信度不足时回退；
 * - 模型抛异常时不影响离线兜底（回退规则）；
 * - MODEL_FIRST 策略的阈值行为。
 */
class HybridIntentClassifierTest {

    /** 假模型：含「模型命中」时高置信判 REQUEST，否则低置信 CHAT。 */
    private val fakeModel = IntentProbabilityModel { text ->
        if (text.contains("模型命中")) {
            IntentPrediction(Intent.REQUEST, 0.9, IntentSource.MODEL)
        } else {
            IntentPrediction(Intent.CHAT, 0.1, IntentSource.MODEL)
        }
    }

    @Test
    fun `规则命中时优先规则`() {
        val classifier = HybridIntentClassifier(strategy = HybridIntentClassifier.Strategy.RULES_FIRST_RESIDUAL, model = fakeModel)
        val verdict = classifier.classifyDetailed("对不起")
        assertEquals(Intent.APOLOGY, verdict.intent)
        assertEquals(IntentSource.RULE, verdict.source)
    }

    @Test
    fun `规则命中时即使模型有不同判断也不采用模型`() {
        val classifier = HybridIntentClassifier(strategy = HybridIntentClassifier.Strategy.RULES_FIRST_RESIDUAL, model = fakeModel)
        // 「能帮我看看吗」含「帮我」→ 规则 REQUEST；假模型对这句给 CHAT
        assertEquals(Intent.REQUEST, classifier.classify("能帮我看看吗"))
        assertEquals(IntentSource.RULE, classifier.classifyDetailed("能帮我看看吗").source)
    }

    @Test
    fun `规则落到 CHAT 时使用模型残差`() {
        val classifier = HybridIntentClassifier(strategy = HybridIntentClassifier.Strategy.RULES_FIRST_RESIDUAL, model = fakeModel)
        val verdict = classifier.classifyDetailed("这句话模型命中")
        assertEquals(Intent.REQUEST, verdict.intent)
        assertEquals(IntentSource.MODEL, verdict.source)
    }

    @Test
    fun `模型置信度不足时回退 CHAT`() {
        val classifier = HybridIntentClassifier(
            strategy = HybridIntentClassifier.Strategy.RULES_FIRST_RESIDUAL,
            model = fakeModel,
            minimumModelConfidence = 0.5,
        )
        assertEquals(Intent.CHAT, classifier.classify("没有任何关键词的一句话"))
    }

    @Test
    fun `模型抛异常时回退规则不影响兜底`() {
        val brokenModel = IntentProbabilityModel { error("模拟模型损坏") }
        val classifier = HybridIntentClassifier(
            strategy = HybridIntentClassifier.Strategy.RULES_FIRST_RESIDUAL,
            model = brokenModel,
        )
        assertEquals(Intent.CHAT, classifier.classify("没有任何关键词的一句话"))
        assertEquals(Intent.REQUEST, classifier.classify("能帮我一下吗"))
    }

    @Test
    fun `默认策略是规则优先加模型补残差`() {
        assertEquals(HybridIntentClassifier.Strategy.RULES_FIRST_RESIDUAL, HybridIntentClassifier.DEFAULT_STRATEGY)
    }

    @Test
    fun `极短文本的残差判断要求更高置信度`() {
        // 假模型对所有输入都给「APOLOGY，置信度 0.365」：短文本（3 字）应被守卫拦成 CHAT，
        // 较长文本则允许采用（0.365 ≥ 默认阈值 0.30）
        val lowConfidenceModel = IntentProbabilityModel {
            IntentPrediction(Intent.APOLOGY, 0.365, IntentSource.MODEL)
        }
        val classifier = HybridIntentClassifier(model = lowConfidenceModel)
        assertEquals(Intent.CHAT, classifier.classify("行不行"))
        assertEquals(Intent.APOLOGY, classifier.classify("这句话有十个字左右"))
    }

    @Test
    fun `默认混合分类器不改变规则命中的判断`() {
        // 规则命中即返回：保证迁移前的高频输入行为不变
        val hybrid = HybridIntentClassifier()
        val rules = RuleIntentClassifier()
        val anchors = listOf(
            "对不起", "我错了", "你怎么还没给我", "说好的今天给呢",
            "周末一起吃饭吗", "明天约一下", "在干嘛", "晚安",
            "帮我看看这个", "可以吗", "这个多少钱", "是这样吗？",
            "对不起，你怎么又这样",
        )
        for (text in anchors) {
            assertEquals("规则命中输入「$text」的默认混合判断漂移", rules.classify(text), hybrid.classify(text))
        }
    }

    @Test
    fun `MODEL_FIRST 策略下高置信模型优先`() {
        val classifier = HybridIntentClassifier(
            strategy = HybridIntentClassifier.Strategy.MODEL_FIRST,
            model = fakeModel,
        )
        // 规则会判 APOLOGY，但模型高置信判 REQUEST → MODEL_FIRST 采用模型
        assertEquals(Intent.REQUEST, classifier.classify("模型命中的对不起"))
    }

    @Test
    fun `MODEL_FIRST 策略下低置信回退规则`() {
        val classifier = HybridIntentClassifier(
            strategy = HybridIntentClassifier.Strategy.MODEL_FIRST,
            model = fakeModel,
        )
        // 假模型对不含「模型命中」的句子只给 0.1 → 回退规则，命中「对不起」
        assertEquals(Intent.APOLOGY, classifier.classify("对不起"))
    }
}
