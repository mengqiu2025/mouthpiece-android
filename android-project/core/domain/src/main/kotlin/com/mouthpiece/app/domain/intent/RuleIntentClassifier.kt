package com.mouthpiece.app.domain.intent

/**
 * 关键词规则的意图分类器（原 `LocalTemplateEngine.Intent.of` 的逐字迁移）。
 *
 * 行为与迁移前完全一致：
 * 1. 按 [RULES] 的**声明顺序**匹配，命中即返回（顺序即优先级：道歉 > 指责 > 邀约 >
 *    暧昧 > 请求 > 疑问）；
 * 2. 全不命中返回 [Intent.CHAT]；
 * 3. 「约」字开头的关键词做**两字窗口白名单**，避免「预约/大约/合同违约」等误报。
 *
 * 为什么保留它：确定性、零成本、可解释；模型只作为它的补充（见 [HybridIntentClassifier]），
 * 规则命中时永远优先，保证既有离线行为不漂移。
 */
class RuleIntentClassifier : IntentClassifier {

    override fun classify(text: String): Intent =
        RULES.firstOrNull { (_, keys) -> keys.any { matches(text, it) } }
            ?.first
            ?: Intent.CHAT

    private fun matches(text: String, key: String): Boolean {
        if (!key.startsWith('约')) return text.contains(key)

        var index = text.indexOf(key)
        while (index >= 0) {
            val windowStart = maxOf(index - 1, 0)
            val window = text.substring(windowStart, index + 1)
            if (window !in YUE_FALSE_POSITIVES) return true
            index = text.indexOf(key, index + 1)
        }
        return false
    }

    private companion object {
        /**
         * 顺序即优先级 —— 先判道歉，再判指责，最后才是疑问。
         * 例：「你怎么又这样，对不起」会判成 [Intent.APOLOGY]（道歉优先）。
         */
        val RULES: List<Pair<Intent, List<String>>> = listOf(
            Intent.APOLOGY to listOf("对不起", "抱歉", "我错了", "不好意思"),
            Intent.BLAME to listOf("你怎么", "为什么没", "又这样", "说好的", "你明明"),
            Intent.INVITE to listOf(
                "一起", "要不要", "来吗", "参加", "有空吗",
                "约吗", "约个", "约一下", "约饭", "约会", "约你",
            ),
            Intent.FLIRT to listOf("想你", "喜欢你", "在干嘛", "晚安", "想见你", "心动"),
            Intent.REQUEST to listOf(
                "帮我", "帮忙", "能不能", "可以吗", "麻烦你", "请你",
                "借我", "加个班", "支持一下",
            ),
            Intent.QUESTION to listOf("?", "？", "怎么", "为什么", "多少", "什么", "是不是"),
        )

        /**
         * 「约」字误报白名单：判定时回看命中位置的前一个字符组成两字窗口，
         * 若命中本表则视为误报、跳过。
         */
        val YUE_FALSE_POSITIVES: List<String> = listOf(
            "大约", "预约", "节约", "制约", "签约", "合约", "条约",
            "违约", "盟约", "履约", "续约", "毁约", "邀约",
        )
    }
}
