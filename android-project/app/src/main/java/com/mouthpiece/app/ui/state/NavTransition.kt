package com.mouthpiece.app.ui.state

/**
 * 导航过渡时序（v6.2 引入，v6.5 改为读进程级窗口）。
 *
 * 背景：真机实测「完全退出后的首次冷启动 → 立刻点底部 Tab」会出现 p99 约 150–180ms 的长帧。
 * 原因是首屏刚显示时 Compose 首组合（约 119ms）刚结束；此时立刻做 Tab 过渡，
 * 会把「目标页首次组合 + 首次布局/绘制」和过渡动画挤进同一帧。
 *
 * 解法（只改时序，不改功能与观感）：
 * 1. 首帧后的前 [NAV_STARTUP_FRAMES] 帧（60Hz 上约 0.35s）内，
 *    Tab 切换**不叠加**过渡动画（`animationSpec = tween(0)`），让首屏先稳住；
 * 2. 窗口过后恢复正常交叉淡入（180ms）。
 *
 * **实现约束（v6.5）**：
 * - 两条路径必须共用同一棵 `Crossfade` 组合树——不能用 if/else 切换组合结构；
 * - 窗口由 [NavStartupWindow] 在进程内只开一次，不作为组合状态提供：
 *   组件只在真正需要决定动画规格时（组合/点击）读取 [NavStartupWindow.isActive]，
 *   窗口翻转本身不会触发整页重组；
 * - 纯逻辑（帧阈值、过渡规格）与本文件解耦，可直接单测。
 *
 * 依赖方向：本文件只依赖纯数据/函数，不依赖 UI 组件或 ViewModel。
 */

/** 冷启动后「暂不使用过渡动画」的帧数窗口。 */
const val NAV_STARTUP_FRAMES = 21

/** 正常交叉淡入时长（与 v6.1 一致）。 */
const val NAV_FADE_MS = 180

/** 纯函数：帧数是否已越过启动窗口。 */
fun isPastNavStartupWindow(framesSinceFirstFrame: Int): Boolean =
    framesSinceFirstFrame >= NAV_STARTUP_FRAMES

/**
 * 导航时序配置（纯数据）。
 *
 * @param animationsEnabled 是否允许过渡动画（启动窗口内为 false）
 * @param fadeMs 交叉淡入时长；0 表示「不做过渡」（用 tween(0)，不是换树）
 */
data class NavTransitionSpec(
    val animationsEnabled: Boolean,
    val fadeMs: Int,
) {
    /** 交给 `Crossfade` 的动画时长：窗口内 0，窗口外 [NAV_FADE_MS]。 */
    val effectiveFadeMs: Int get() = if (animationsEnabled) fadeMs else 0
}

fun navTransitionSpec(isInStartup: Boolean): NavTransitionSpec = if (isInStartup) {
    NavTransitionSpec(animationsEnabled = false, fadeMs = 0)
} else {
    NavTransitionSpec(animationsEnabled = true, fadeMs = NAV_FADE_MS)
}
