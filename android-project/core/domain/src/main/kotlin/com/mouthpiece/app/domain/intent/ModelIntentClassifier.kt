package com.mouthpiece.app.domain.intent

import kotlin.math.exp

/**
 * 内置小模型的意图分类器（字符 n-gram 哈希 + 多项逻辑回归）。
 *
 * 模型来自 `tools/intent/` 离线训练，权重 int8 量化后内嵌在 [IntentModelWeights]
 * （**无 assets、无 IO、无 TFLite/ONNX 依赖**，因此冷启动零成本、纯 JVM 可测）。
 *
 * 推理复杂度：`O(特征数 × 类别数)`，短句约 100–400 个桶 × 7 类，微秒级。
 */
class ModelIntentClassifier : IntentClassifier, IntentProbabilityModel {

    override fun classify(text: String): Intent = predict(text).intent

    /**
     * 返回意图 + 置信度（softmax 最大类概率）。
     *
     * 空文本直接返回 [Intent.CHAT]（置信度 0），避免模型在「无字符」上给出噪声结论。
     */
    override fun predict(text: String): IntentPrediction {
        if (text.isBlank()) {
            return IntentPrediction(Intent.CHAT, 0.0, IntentSource.MODEL)
        }
        val classCount = IntentModelWeights.CLASS_COUNT
        val buckets = IntentFeatureExtractor.buckets(text, IntentModelWeights.BUCKETS)
        // 与训练脚本相同的 float64 算术：bias(double) + Σ(int8 * scale(double))
        val scores = DoubleArray(classCount) { IntentModelWeights.BIAS[it] }
        val scale = IntentModelWeights.SCALE
        val weights = IntentModelWeights.WEIGHTS
        for (bucket in buckets) {
            val base = bucket * classCount
            for (c in 0 until classCount) {
                scores[c] += weights[base + c].toInt() * scale
            }
        }
        var best = 0
        for (c in 1 until classCount) {
            if (scores[c] > scores[best]) best = c
        }
        var sum = 0.0
        val max = scores[best]
        for (c in 0 until classCount) {
            sum += exp(scores[c] - max)
        }
        val confidence = if (sum > 0.0) 1.0 / sum else 0.0
        val intent = Intent.entries.getOrElse(best) { Intent.CHAT }
        return IntentPrediction(intent, confidence, IntentSource.MODEL)
    }
}
