package com.mouthpiece.app.domain.recommend

import com.mouthpiece.app.domain.intent.Intent
import com.mouthpiece.app.domain.style.StyleCatalog
import com.mouthpiece.app.model.Scene
import com.mouthpiece.app.model.StylePreset

/**
 * 「按意图推荐回复风格」的纯函数（无 Android、无 IO）。
 *
 * 用途：首页输入框下方展示「对方意图 + 推荐风格」，用户点一下即可把推荐风格加入本次对比；
 * 不自动修改用户已选项，避免未经确认就改变生成结果。
 *
 * 映射依据（12 种风格的定位见 `docs/04`）：
 * - 请求：职场得体 / 高情商（明确表态、给下一步）
 * - 邀约：高情商 / 温柔拒绝（要接或要婉拒都合适）
 * - 疑问：职场得体 / 高情商（结论先行、稳妥）
 * - 指责：高情商 / 绵里藏针（先接情绪，必要时再回击）
 * - 道歉：高情商 / 温柔拒绝（给台阶）
 * - 暧昧：甜蜜撩人 / 撒娇 / 高冷（有来有回或留白）
 * - 闲聊：幽默接梗 / 破冰开场（把天聊活）
 *
 * 过滤规则：
 * 1. 只推荐**当前场景可见**的风格（与首页风格列表一致；`Scene.ALL` 全部可见）；
 * 2. 不推荐**已选中**的风格（推荐栏只负责"补选"）；
 * 3. 按映射顺序取前 [DEFAULT_LIMIT] 个，避免一次塞太多。
 *
 * 该对象无状态、纯函数，可直接 JVM 单测。
 */
object StyleRecommender {

    /** 默认推荐数量上限。 */
    const val DEFAULT_LIMIT: Int = 2

    /** 意图 → 推荐风格 id（按优先级排序；id 必须存在于 [StyleCatalog]）。 */
    private val BY_INTENT: Map<Intent, List<String>> = mapOf(
        Intent.REQUEST to listOf("pro", "high_eq", "soft_no"),
        Intent.INVITE to listOf("high_eq", "soft_no", "coquettish"),
        Intent.QUESTION to listOf("pro", "high_eq", "classical"),
        Intent.BLAME to listOf("high_eq", "pro", "subtle"),
        Intent.APOLOGY to listOf("high_eq", "soft_no", "funny"),
        Intent.FLIRT to listOf("flirty", "coquettish", "aloof"),
        Intent.CHAT to listOf("funny", "opener"),
    )

    /**
     * 按意图推荐风格。
     *
     * @param intent 对方这句话的意图
     * @param scene 当前首页场景（决定哪些风格可见）
     * @param selectedStyleIds 已选中的风格 id（不会出现在结果里）
     * @param limit 最多返回几个（≤0 时返回空列表）
     */
    fun recommend(
        intent: Intent,
        scene: Scene,
        selectedStyleIds: List<String>,
        limit: Int = DEFAULT_LIMIT,
    ): List<StylePreset> {
        if (limit <= 0) return emptyList()
        val selected = selectedStyleIds.toHashSet()
        return BY_INTENT[intent].orEmpty()
            .asSequence()
            .mapNotNull { StyleCatalog.byId(it) }
            .filter { preset -> scene == Scene.ALL || preset.scene == scene }
            .filter { preset -> preset.id !in selected }
            .take(limit)
            .toList()
    }
}
