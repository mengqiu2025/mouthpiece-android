package com.mouthpiece.app.domain.intent

/**
 * 「带置信度的意图模型」抽象。
 *
 * 单独抽出来是为了让 [HybridIntentClassifier] 的单测可以注入假模型（不依赖真实权重），
 * 也为将来换模型（不同特征/不同训练集）留出替换点。实现要求同 [IntentClassifier]：
 * 纯 Kotlin、无 Android 依赖、无 IO、线程安全。
 */
fun interface IntentProbabilityModel {

    /** 返回意图 + 置信度；空文本实现应返回 [Intent.CHAT]。 */
    fun predict(text: String): IntentPrediction
}
