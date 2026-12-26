package com.mouthpiece.app.ui.state

import androidx.compose.runtime.Immutable
import com.mouthpiece.app.domain.intent.IntentLabels
import com.mouthpiece.app.model.CommunicationGoal
import com.mouthpiece.app.model.GenState
import com.mouthpiece.app.model.Scene
import com.mouthpiece.app.model.StylePreset
import com.mouthpiece.app.vm.MainUiState

/**
 * 页面级 UI 状态：「生成」Tab（首页）。
 *
 * 职责：把 15 个字段的 [MainUiState] 收窄成 [com.mouthpiece.app.ui.screens.HomeScreen]
 * 真正读取的字段集合，由纯函数 [from] 映射（可在 JVM 单测里直接验证）。
 *
 * 收窄收益（配合路由层的 `map + distinctUntilChanged`）：
 * - 消息提示（message）、收藏集合（favoriteKeys）、生成/结果页状态（genState、showResult）、
 *   分享中标记（sharing）等与首页无关的字段变化，映射结果相等 → 首页不重组；
 * - 派生值（canGenerate / quotaText / inputOverLimit）在这里一次性算好，
 *   屏内不再反复访问 MainUiState 的派生 getter。
 *
 * 标注 [Immutable]：所有字段都是 val，集合字段在写入侧一律整体替换（`- id` / `+ id` /
 * `toSet()` 等），不存在原地修改；因此可以安全地让 Compose 把本类当作稳定类型，
 * 配合页面级状态收窄获得更好的可跳过性。
 */
@Immutable
data class HomeUiState(
    /** 原话输入框内容。 */
    val incoming: String,
    /** 输入已被硬截断到 6000 字（提示优先级最高）。 */
    val inputTruncated: Boolean,
    /** 输入超过 600 字软上限（trim 后计）。 */
    val inputOverLimit: Boolean,
    /** 补充要求（VM 侧截到 60 字）。 */
    val extraHint: String,
    /** 当前场景。 */
    val scene: Scene,
    /** 已选风格 id（跨场景保存，按当前场景过滤展示）。 */
    val selectedStyleIds: List<String>,
    /** 表达强度 1–5。 */
    val strength: Int,
    /** 当前说话对象 id；null 表示「不指定」。 */
    val personaId: String?,
    /** AI 是否已配置（未配置时首页显示离线模板提示条）。 */
    val aiReady: Boolean,
    /** 上次 AI 失败原因；非空时首页显示回退提示。 */
    val aiError: String?,
    /** 「生成回复」按钮是否可用。 */
    val canGenerate: Boolean,
    /** 顶部配额胶囊文案（会员固定「会员 · 无限次」）。 */
    val quotaText: String,
    /** **2026-11-28 新增**：对方意图的中文展示名；空输入或闲聊（CHAT）时为 null（不展示提示条）。 */
    val intentLabel: String?,
    /** **2026-11-28 新增**：按意图推荐的风格（空列表 = 不展示推荐）。 */
    val recommendedStyles: List<StylePreset>,
    /** **v6 新增**：是否正在生成（只用来驱动主按钮的「生成中」形态，不参与可生成判断）。 */
    val generating: Boolean,
    /** v8：本次实际选择的沟通目的（手选优先，否则为 AI 建议）。 */
    val goal: CommunicationGoal? = null,
    /** v8：当前 goal 是否只是自动建议（用户尚未手动改过）。 */
    val goalIsSuggested: Boolean = false,
) {
    companion object {
        /** 从完整 [MainUiState] 收窄为首页状态；纯函数，无副作用。 */
        fun from(state: MainUiState): HomeUiState = HomeUiState(
            incoming = state.incoming,
            inputTruncated = state.inputTruncated,
            inputOverLimit = state.inputOverLimit,
            extraHint = state.extraHint,
            scene = state.scene,
            selectedStyleIds = state.selectedStyleIds,
            strength = state.strength,
            personaId = state.personaId,
            aiReady = state.aiReady,
            aiError = state.aiError,
            canGenerate = state.canGenerate,
            quotaText = state.quotaText,
            // 空输入 / 闲聊不展示意图提示：避免用户还没输入就冒出一个「闲聊」标签
            intentLabel = if (state.incoming.isBlank() || state.intent == com.mouthpiece.app.domain.intent.Intent.CHAT) {
                null
            } else {
                IntentLabels.of(state.intent)
            },
            recommendedStyles = state.recommendedStyles,
            generating = state.genState is GenState.Loading,
            goal = state.effectiveGoal,
            goalIsSuggested = state.goal == null && state.suggestedGoal != null,
        )
    }
}
