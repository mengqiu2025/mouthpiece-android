package com.mouthpiece.app.ui.state

import androidx.compose.runtime.Immutable
import com.mouthpiece.app.model.GenState
import com.mouthpiece.app.model.ReplyKey
import com.mouthpiece.app.model.StylePreset
import com.mouthpiece.app.vm.MainUiState

/**
 * 页面级 UI 状态：结果页。
 *
 * 职责：把 [MainUiState] 收窄成 [com.mouthpiece.app.ui.screens.ResultScreen] 真正读取的
 * 字段，由纯函数 [from] 映射（可在 JVM 单测里直接验证）。
 *
 * 收窄收益（配合路由层的 `map + distinctUntilChanged`）：
 * - 输入框打字（incoming 之外的首页字段）、设置/配额/人设列表等与结果页无关的变化，
 *   映射结果相等 → 结果页不重组；
 * - 结果页真正关心的 `genState`（生成进度/完成态）、`aiError`、`sharing`、`favoriteKeys`
 *   变化时仍会正常触发重组，行为与拆分前一致。
 *
 * 标注 [Immutable]：所有字段都是 val，集合字段在写入侧一律整体替换，
 * 不存在原地修改，可安全地让 Compose 当作稳定类型处理。
 */
@Immutable
data class ResultUiState(
    /** 原话（顶栏副标题单行截取 28 字；收藏判定去重键的组成部分）。 */
    val incoming: String,
    /** 生成状态机（Loading / Done / Failed / Idle）。 */
    val genState: GenState,
    /** 生成中态要展示的风格列表（LoadingCard 顺序与生成请求风格顺序一致）。 */
    val selectedStyles: List<StylePreset>,
    /** 单条 AI 失败原因；非空时结果页顶部显示回退提示。 */
    val aiError: String?,
    /** 分享卡片生成中（分享按钮禁用态）。 */
    val sharing: Boolean,
    /** 已收藏回复的去重键集合（判定每条回复的收藏态）。 */
    val favoriteKeys: Set<ReplyKey>,
    /** v8：会员不限次时「换一批」不显示 1 次。 */
    val quotaIsPro: Boolean = false,
) {
    companion object {
        /** 从完整 [MainUiState] 收窄为结果页状态；纯函数，无副作用。 */
        fun from(state: MainUiState): ResultUiState = ResultUiState(
            incoming = state.incoming,
            genState = state.genState,
            selectedStyles = state.selectedStyles,
            aiError = state.aiError,
            sharing = state.sharing,
            favoriteKeys = state.favoriteKeys,
            quotaIsPro = state.quota.isPro,
        )
    }
}
