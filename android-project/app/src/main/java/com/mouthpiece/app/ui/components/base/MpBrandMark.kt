package com.mouthpiece.app.ui.components.base

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mouthpiece.app.ui.theme.MpTheme

/**
 * 品牌标（DESIGN.md §6）：橙色圆角方 + 白色对话气泡（气泡内三个点）。
 *
 * 手绘而不是用图标库：这是全应用唯一的品牌记号，出现在顶栏、关于页与启动图标上。
 */
@Composable
fun MpBrandMark(
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
) {
    val colors = MpTheme.colors
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val radius = w * 0.32f
        drawRoundRect(
            color = colors.accent,
            topLeft = Offset.Zero,
            size = Size(w, h),
            cornerRadius = CornerRadius(radius, radius),
        )
        // 对话气泡
        val left = w * 0.20f
        val top = h * 0.24f
        val right = w * 0.80f
        val bottom = h * 0.60f
        val bubble = Path().apply {
            val r = w * 0.10f
            moveTo(left + r, top)
            lineTo(right - r, top)
            quadraticTo(right, top, right, top + r)
            lineTo(right, bottom - r)
            quadraticTo(right, bottom, right - r, bottom)
            lineTo(left + w * 0.44f, bottom)
            lineTo(left + w * 0.30f, h * 0.76f)
            lineTo(left + w * 0.30f, bottom)
            lineTo(left + r, bottom)
            quadraticTo(left, bottom, left, bottom - r)
            lineTo(left, top + r)
            quadraticTo(left, top, left + r, top)
            close()
        }
        drawPath(bubble, color = Color.White)
        // 气泡里的三个点
        val dotY = (top + bottom) / 2f
        val dotRadius = w * 0.035f
        listOf(0.40f, 0.50f, 0.60f).forEach { ratio ->
            drawCircle(
                color = colors.accent,
                radius = dotRadius,
                center = Offset(w * ratio, dotY),
            )
        }
    }
}
