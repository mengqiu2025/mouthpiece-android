package com.mouthpiece.app.domain.intent

/** 意图判断的来源，便于调试/统计（例如区分「规则命中」与「模型兜底」）。 */
enum class IntentSource {
    /** 关键词规则命中（确定性）。 */
    RULE,

    /** 内置小模型判断（概率性）。 */
    MODEL,
}

/**
 * 一次意图判断的完整结果。
 *
 * [confidence] 只在 [source] 为 [IntentSource.MODEL] 时有意义（softmax 最大类概率）；
 * 规则命中时固定为 1.0（规则是确定性的）。
 */
data class IntentPrediction(
    val intent: Intent,
    val confidence: Double = 1.0,
    val source: IntentSource = IntentSource.RULE,
)
