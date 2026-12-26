package com.mouthpiece.app.vm

import androidx.compose.runtime.Immutable
import com.mouthpiece.app.domain.intent.Intent
import com.mouthpiece.app.domain.recommend.GoalRecommender
import com.mouthpiece.app.domain.style.StyleCatalog
import com.mouthpiece.app.model.CommunicationGoal
import com.mouthpiece.app.model.GenState
import com.mouthpiece.app.model.QuotaState
import com.mouthpiece.app.model.ReplyKey
import com.mouthpiece.app.model.Scene
import com.mouthpiece.app.model.StylePreset

/**
 * 首页 / 结果页的完整 UI 状态。
 *
 * 字段顺序与默认值严格对齐反编译产物 `MainUiState` 的合成构造器
 * （默认参数掩码 32767 对应的 15 个默认值）。
 *
 * 稳定性：字段均为 val，集合字段（[selectedStyleIds] / [favoriteKeys]）在 ViewModel 侧
 * 一律整体替换、从不原地修改，因此标注 [Immutable] 是安全的 —— 让 Compose 把本类当作
 * 稳定类型；页面级收窄（`ui/state` 下各页面状态类）在此之上进一步减少无关字段触发的重组。
 */
@Immutable
data class MainUiState(
    val incoming: String = "",
    val scene: Scene = Scene.ALL,
    val selectedStyleIds: List<String> = StyleCatalog.defaultSelection,
    val strength: Int = 3,
    val extraHint: String = "",
    val personaId: String? = null,
    val genState: GenState = GenState.Idle,
    val showResult: Boolean = false,
    val message: String? = null,
    val quota: QuotaState = QuotaState(0, 10, false),
    val aiReady: Boolean = false,
    val sharing: Boolean = false,
    val aiError: String? = null,
    val inputTruncated: Boolean = false,
    val favoriteKeys: Set<ReplyKey> = emptySet(),
    /**
     * **2026-11-28 新增**：对方这句话的意图（离线分类器判断，用于首页「意图 · 推荐风格」提示）。
     *
     * 追加在末尾是为了不破坏原 15 字段契约（默认值/顺序均未变，旧测试与 copy 调用不受影响）。
     */
    val intent: Intent = Intent.CHAT,
    /** **2026-11-28 新增**：按意图推荐的风格（空列表 = 不展示推荐条）。 */
    val recommendedStyles: List<StylePreset> = emptyList(),
    /**
     * v8：用户手动选择的沟通目的；null 表示跟随 [suggestedGoal]（AI 建议）。
     * 追加在末尾，保留旧字段顺序与默认值。
     */
    val goal: CommunicationGoal? = null,
) {
    /** 当前场景下已选中的风格。懒加载，与原实现的 `selectedStyles$delegate` 一致。 */
    val selectedStyles: List<StylePreset> by lazy {
        StyleCatalog.selectedInScene(selectedStyleIds, scene)
    }

    /** 原实现构造函数里算好的派生值：输入非空 + 未超软上限 + 当前场景内有选中风格。 */
    val canGenerate: Boolean =
        !incoming.isBlank() &&
            incoming.trim().length <= 600 &&
            StyleCatalog.hasSelectionInScene(selectedStyleIds, scene)

    /** 配额文案：会员固定「会员 · 无限次」，否则显示今日剩余。 */
    val quotaText: String
        get() = if (quota.isPro) {
            "会员 · 无限次"
        } else {
            "今日剩余 ${quota.remaining}/${quota.limit} 次"
        }

    /** 输入超过软提示上限（600 字，trim 后计）。 */
    val inputOverLimit: Boolean
        get() = incoming.trim().length > 600

    /** v8：按对方意图自动推测的建议目的；闲聊或无输入时为 null。 */
    val suggestedGoal: CommunicationGoal?
        get() = if (incoming.isBlank()) null else GoalRecommender.suggest(intent)

    /** v8：实际用于本次生成的目的：用户手选优先，否则跟随 AI 建议。 */
    val effectiveGoal: CommunicationGoal?
        get() = goal ?: suggestedGoal

    /** 该条回复是否已收藏（按 `(trim 后的原话, 回复内容)` 去重键判定）。 */
    fun isFavorite(replyText: String): Boolean =
        favoriteKeys.contains(ReplyKey(incoming.trim(), replyText))
}
