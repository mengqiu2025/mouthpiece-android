package com.mouthpiece.app.domain.intent

/**
 * 规则 + 小模型的混合分类器。
 *
 * 默认策略 [Strategy.MODEL_FIRST]（2026-11-28 语料扩充后重新评估的结论）：
 * 1. 模型置信度达标（默认 ≥0.30；≤3 code unit 的极短文本要求 ≥0.50）时用模型判断；
 * 2. 置信度不足 / 模型异常时回退 [RuleIntentClassifier]（原关键词规则，确定性）。
 *
 * 为什么从「规则优先残差」切到「模型优先」：2026-11-28 扩充反讽/超短句语料后模型已明显更好；
 * 2026-11-29 又加入 BLAME 专项语料（训练 1462 条），量化后在
 * - 基础评估集：macro-F1 0.8521（规则 0.4124）
 * - 高难度评估集（反讽/超短句）：0.8128（规则 0.3359）
 * - 合并评估集：0.8379（默认混合 0.8348；规则优先残差约 0.77）
 * 均明显更好；19 个规则锚点里只有 6 个判断不同，其中「大约几点」「预约一下」「签约流程」
 * 等属于模型更贴近语义的改善。仍保留 [Strategy.RULES_FIRST_RESIDUAL] 作为回滚策略。
 *
 * 另：对**极短文本**（≤ [SHORT_TEXT_MAX_UNITS] 个 code unit）的残差判断要求更高置信度
 * （[SHORT_TEXT_CONFIDENCE]，0.50），因为短句的模型置信度普遍偏低、误判代价更直接。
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
         * 默认策略：**模型优先 + 低置信回退**。
         *
         * 依据：扩充语料后模型在基础/高难度/合并评估集上均显著优于「规则优先残差」
         * （2026-11-29 量化后 0.8521 / 0.8128 / 0.8379，默认混合 0.8348）；极短文本守卫（0.50）
         * 避免低置信噪声。回滚：`HybridIntentClassifier(strategy = RULES_FIRST_RESIDUAL)`。
         */
        val DEFAULT_STRATEGY: Strategy = Strategy.MODEL_FIRST

        /** 极短文本的判定阈值（code unit 数）。 */
        const val SHORT_TEXT_MAX_UNITS: Int = 3

        /** 极短文本走模型残差时要求的最低置信度。 */
        const val SHORT_TEXT_CONFIDENCE: Double = 0.50
    }
}
