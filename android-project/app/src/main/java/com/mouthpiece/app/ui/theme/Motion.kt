package com.mouthpiece.app.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.tween

/**
 * 动效令牌（见 DESIGN.md v6 §8）。
 *
 * 短、克制、只用于按压与状态变化；不做滚动触发动画、不做循环装饰。
 * 全屏只有一个动画焦点：底部导航与分段控件的「透镜」；其余动效都在 120–250ms 内收住。
 */
object MpMotion {
    const val PRESS = 100
    const val FAST = 160
    const val BASE = 220

    val Standard = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    fun <T> fast(durationMillis: Int = FAST): TweenSpec<T> =
        tween(durationMillis = durationMillis, easing = Standard)

    fun <T> standard(durationMillis: Int = BASE): TweenSpec<T> =
        tween(durationMillis = durationMillis, easing = Standard)

    /** 按压缩放。 */
    const val PRESS_SCALE = 0.97f

    /**
     * 透镜弹簧：位置与形变都追同一组参数，停下有收势但不弹过头。
     *
     * dampingRatio 0.78 ≈ 三到四次可见回弹；stiffness MediumLow ≈ 260ms 落定。
     */
    const val LENS_DAMPING = 0.78f
    const val LENS_STIFFNESS = 300f

    /** 骨架呼吸透明度。 */
    const val SKELETON_ALPHA_MIN = 0.5f
    const val SKELETON_ALPHA_MAX = 0.9f
}
