package com.mouthpiece.app.domain.intent

/**
 * 规则 + 小模型的混合分类器。
 *
 * 默认策略 [Strategy.RULES_FIRST_RESIDUAL]（**行为最保守、产品上最安全**）：
 * 1. 先用 [RuleIntentClassifier] 判；规则命中（非 [Intent.CHAT]）就**原样返回** ——
 *    与迁移前完全一致，高频短消息（「在干嘛」「明天约一下」「可以吗」等）行为不漂移；
 * 2. 只有规则落到 [Intent.CHAT]（说明没有任何关键词信号，正是旧实现最弱的地方）时，
 *    才用 [ModelIntentClassifier] 补判；模型也拿不准（置信度不足）就保持 CHAT。
 *
 * 这个策略的取舍：评估集 macro-F1 0.7996，低于纯模型的 0.8283，但**换来了规则命中场景
 * 100% 的行为兼容**；纯模型在少数高频短句上会误判（例如「在干嘛」→CHAT），对离线兜底
 * 的体感伤害大于长尾收益。等训练语料扩充、短句表现稳定后，可切到 [Strategy.MODEL_FIRST]。
 *
 * 另：对**极短文本**（≤ [SHORT_TEXT_MAX_UNITS] 个 code unit）的残差判断要求更高置信度
 * （[SHORT_TEXT_CONFIDENCE]），因为短句的模型置信度普遍偏低、误判代价更直接。
 *
 * 任何模型异常（例如权重损坏）都不允许影响离线兜底：捕获后一律回退规则。
 */
class HybridIntentClassifier(
    private val strategy: Strategy = DEFAULT_STRATEGY,
    private val rules: IntentClassifier = RuleIntentClassifier(),
    private val model: IntentProbabilityModel = ModelIntentClassifier(),
    private val minimumModelConfidence: Double = IntentModelWeights.RECOMMENDED_CONFIDENCE_THRESHOLD,
    private val shortTextConfidence: Double = SHORT_TEXT_CONFIDENCE,
) : IntentClassifier {

    /** 混合策略。 */
    enum class Strategy {
        /** 规则优先，规则未命中（CHAT）时才用模型 —— 默认，行为最保守。 */
        RULES_FIRST_RESIDUAL,

        /** 模型优先（置信度达标时），否则回退规则。评估集分数更高，但会改变部分规则命中结果。 */
        MODEL_FIRST,
    }

    override fun classify(text: String): Intent = classifyDetailed(text).intent

    /** 带来源/置信度的完整判断，便于调试与未来 UI 展示。 */
    fun classifyDetailed(text: String): IntentPrediction = when (strategy) {
        Strategy.RULES_FIRST_RESIDUAL -> {
            val ruleIntent = rules.classify(text)
            if (ruleIntent != Intent.CHAT) {
                IntentPrediction(ruleIntent, 1.0, IntentSource.RULE)
            } else {
                val prediction = modelPrediction(text)
                if (prediction != null && prediction.confidence >= confidenceFloorFor(text)) {
                    prediction
                } else {
                    IntentPrediction(Intent.CHAT, 0.0, IntentSource.RULE)
                }
            }
        }

        Strategy.MODEL_FIRST -> {
            val prediction = modelPrediction(text)
            if (prediction != null && prediction.confidence >= confidenceFloorFor(text)) {
                prediction
            } else {
                IntentPrediction(rules.classify(text), 1.0, IntentSource.RULE)
            }
        }
    }

    /** 极短文本要求更高的模型置信度，避免「行不行」「?」这类残差被低置信噪声带偏。 */
    private fun confidenceFloorFor(text: String): Double {
        val normalizedLength = IntentFeatureExtractor.normalize(text).length
        return if (normalizedLength <= SHORT_TEXT_MAX_UNITS) {
            maxOf(minimumModelConfidence, shortTextConfidence)
        } else {
            minimumModelConfidence
        }
    }

    private fun modelPrediction(text: String): IntentPrediction? =
        runCatching { model.predict(text) }.getOrNull()

    companion object {
        /**
         * 默认策略：**规则优先 + 模型补残差**。
         *
         * 依据：规则命中时保持 100% 兼容；规则落 CHAT 的残差交给模型（评估集上混合
         * macro-F1 0.7996，规则只有 0.4124）。纯模型 0.8283 更高，但会改变部分高频短句的
         * 判断（「在干嘛」等），故不设为默认。
         */
        val DEFAULT_STRATEGY: Strategy = Strategy.RULES_FIRST_RESIDUAL

        /** 极短文本的判定阈值（code unit 数）。 */
        const val SHORT_TEXT_MAX_UNITS: Int = 3

        /** 极短文本走模型残差时要求的最低置信度。 */
        const val SHORT_TEXT_CONFIDENCE: Double = 0.60
    }
}
