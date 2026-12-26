package com.mouthpiece.app.ui.components.base

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp

/**
 * 滚动视口底部渐隐（v6.8 → v7 抽成公共能力）。
 *
 * 用 `BlendMode.DstIn` 把滚动内容自身在底部 [fadeHeight] 内渐隐到透明，透出后面的环境背景；
 * 不依赖固定背景色，亮/暗都成立。必须放在 scroll 容器之前（外层），这样图层尺寸是视口高度。
 *
 * v7 的列表页内容会从浮动玻璃导航下方经过；渐隐让底部的正文柔和退场，
 * 避免深色文字（如「清空全部数据」）与导航标签打架，同时保留一点「内容在玻璃后面」的层次。
 */
fun Modifier.mpBottomScrollFade(fadeHeight: Dp): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val fadePx = fadeHeight.toPx()
        if (fadePx <= 0f) return@drawWithContent
        val fadeStart = (size.height - fadePx).coerceAtLeast(0f)
        if (size.height <= fadeStart) return@drawWithContent
        drawRect(
            brush = Brush.verticalGradient(
                0f to Color.Black,
                1f to Color.Transparent,
                startY = fadeStart,
                endY = size.height,
            ),
            blendMode = BlendMode.DstIn,
        )
    }
