package com.mouthpiece.app.domain.recommend

import com.mouthpiece.app.model.CommunicationGoal
import com.mouthpiece.app.model.Reply
import com.mouthpiece.app.model.ReplyStrategy

/**
 * 风格 → 沟通策略的映射与结果排序（v8，C1）。
 *
 * 保持既有的"多风格各生成一条"链路不变；每条回复按自己的风格得到策略标签，
 * 结果页再按策略排序、把稳妥得体的放在推荐位。这样：
 * - 默认三种风格（职场得体 / 幽默接梗 / 高情商）覆盖三套策略；
 * - 任意用户自选风格都有确定的策略归属，不会出现没有标签的卡片；
 * - 不新增存储字段，历史与分享无需迁移。
 */
object ReplyStrategies {

    /** 风格 id → 策略。未登记的未知 id 落到"自然直接"，保证展示与排序稳定。 */
    fun of(styleId: String): ReplyStrategy = when (styleId) {
        "pro", "classical", "service" -> ReplyStrategy.STEADY
        "high_eq", "soft_no", "subtle" -> ReplyStrategy.GENTLE_FIRM
        else -> ReplyStrategy.NATURAL
    }

    /** 结果的展示顺序：稳妥得体 → 自然直接 → 温和坚定；同策略保留原顺序。 */
    fun ordered(replies: List<Reply>): List<Reply> =
        replies.sortedBy { of(it.styleId).ordinal }

    /**
     * 推荐位：优先稳妥得体，其次温和坚定；不把"自然直接"（含玩笑风格）放进推荐位。
     * 两种稳妥策略都没有时返回 null —— 结果页不应再造一个没有依据的"推荐"。
     */
    fun recommended(replies: List<Reply>): Reply? =
        replies.firstOrNull { of(it.styleId) == ReplyStrategy.STEADY }
            ?: replies.firstOrNull { of(it.styleId) == ReplyStrategy.GENTLE_FIRM }

    /** 注入 AI system prompt 的策略说明。 */
    fun instruction(strategy: ReplyStrategy): String = when (strategy) {
        ReplyStrategy.STEADY -> "稳妥得体：先照顾关系与对方感受，再给出明确、可执行的答复；克制，不冒进。"
        ReplyStrategy.NATURAL -> "自然直接：像日常说话一样真实、利落，不绕弯子也不端腔；不要为了玩梗牺牲正事。"
        ReplyStrategy.GENTLE_FIRM -> "温和坚定：态度温和、措辞体贴，但立场与边界清楚；不讨好、不含糊、不阴阳怪气。"
    }

    /** 注入 AI system prompt 的沟通目的说明。 */
    fun goalInstruction(goal: CommunicationGoal): String = when (goal) {
        CommunicationGoal.DECLINE -> "礼貌拒绝：在不伤和气的前提下明确说不，可给替代方案或边界；不要含糊答应。"
        CommunicationGoal.EXPLAIN -> "解释情况：先说明事实和原因，再给下一步或时间点；不推卸、不辩解。"
        CommunicationGoal.EASE -> "缓和关系：先接住对方情绪、该认的认，再给具体行动；不讨好、不空泛道歉。"
        CommunicationGoal.EXPRESS -> "表达不满：说清自己的感受和不同意见，为继续沟通留出口；不攻击人格、不阴阳怪气。"
        CommunicationGoal.BUY_TIME -> "争取时间：明确需要多久、最晚何时给答复或交付；不要既不答应也不给时间。"
        CommunicationGoal.ADVANCE -> "推进沟通：给出明确的下一步或确认项，推动对话往前走；需要对方回复时说清楚。"
    }
}
