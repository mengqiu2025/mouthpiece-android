package com.mouthpiece.app.ui.components.base

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mouthpiece.app.ui.theme.MpMotion
import com.mouthpiece.app.ui.theme.MpRadius
import com.mouthpiece.app.ui.theme.MpTheme

/**
 * 骨架屏色块（DESIGN.md §8）：surface2 底、8dp 圆角、透明度呼吸。
 */
@Composable
fun MpSkeleton(
    modifier: Modifier = Modifier,
    height: Dp = 14.dp,
) {
    val colors = MpTheme.colors
    val transition = rememberInfiniteTransition(label = "mpSkeleton")
    val alpha by transition.animateFloat(
        initialValue = MpMotion.SKELETON_ALPHA_MIN,
        targetValue = MpMotion.SKELETON_ALPHA_MAX,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "mpSkeletonAlpha",
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .alpha(alpha)
            .background(colors.surface2, MpRadius.tag),
    )
}
