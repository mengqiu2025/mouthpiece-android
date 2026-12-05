package com.mouthpiece.app.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.tween

/**
 * 动效令牌（见 DESIGN.md §8）。
 *
 * 短、克制、只用于按压与状态变化；不做滚动触发动画、不做循环装饰。
 */
object MpMotion {
    const val PRESS = 100
    const val FAST = 160
    const val BASE = 220
    const val SLOW = 320

    val Standard = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    fun <T> fast(durationMillis: Int = FAST): TweenSpec<T> =
        tween(durationMillis = durationMillis, easing = Standard)

    fun <T> standard(durationMillis: Int = BASE): TweenSpec<T> =
        tween(durationMillis = durationMillis, easing = Standard)

    /** 按压缩放。 */
    const val PRESS_SCALE = 0.97f

    /** 骨架呼吸透明度。 */
    const val SKELETON_ALPHA_MIN = 0.5f
    const val SKELETON_ALPHA_MAX = 0.9f
}
