package com.mouthpiece.app.domain.intent

/**
 * 意图分类器（策略接口）。
 *
 * 存在的意义：把「怎么判断意图」与「用它干什么」解耦 ——
 * - [RuleIntentClassifier]：关键词规则，确定性、可解释、零成本（基线）；
 * - [ModelIntentClassifier]：内置小模型（字符 n-gram + 线性分类器），覆盖规则漏判；
 * - [HybridIntentClassifier]：两者组合（默认策略见该实现）。
 *
 * 实现必须满足：**纯 Kotlin、无 Android 依赖、无 IO、无网络、线程安全**（本接口在
 * 离线生成路径上被逐条调用，且可能并发）。
 */
fun interface IntentClassifier {

    /** 判断文本的主导意图；空文本/无法判断时返回 [Intent.CHAT]。 */
    fun classify(text: String): Intent
}
