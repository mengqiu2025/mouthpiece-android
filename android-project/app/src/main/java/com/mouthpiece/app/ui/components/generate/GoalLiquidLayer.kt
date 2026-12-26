package com.mouthpiece.app.ui.components.generate

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.mouthpiece.app.ui.theme.MpSpace
import com.mouthpiece.app.ui.theme.MpTheme
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin

/** 目标网格的固定几何：3 列 × 2 行，六个格子等宽等高；选中不会改变任何尺寸。 */
internal const val GoalGridColumns = 3
internal val GoalGridChipHeight = 48.dp
internal val GoalGridGap = MpSpace.sm

/** 目标切换的水滴过渡时长（用户指定效果，唯一刻意超过 250ms 的过渡）。 */
internal const val GoalLiquidDurationMs = 460

private const val LiquidBreak = 0.72f
private const val LiquidCornerDp = 16f
private const val LiquidNeckFalloff = 0.035f

/**
 * 目标选择的水滴过渡层（v8.2）。
 *
 * 画在六个透明点击目标之上、文字之下？——不是：它是叠在最上层的非常轻的暖橙水膜，
 * Canvas 不接收触摸，文字仍能透出来。它做三件事：
 * 1. 一颗圆角方形的「水头」从旧格子平滑滑向新格子，途中由方变胶囊、略鼓起并轻抬；
 * 2. 旧格子留下一个逐渐收缩的「水尾」，与头部之间用两条二次曲线拉出细腰水丝；
 * 3. 到 66% 时水丝断开，尾部变成一滴独立圆滴，边下落边淡出；水头继续落到新格子并收成方角。
 *
 * 所有形状都是纯 Path，无位图、无 blur、无新依赖；性能只发生在切换那 460ms。
 * 系统关闭动画时，GoalChooser 的 Animatable 会直接跳到终态，不绘制此层。
 */
@Composable
internal fun GoalLiquidLayer(
    fromIndex: Int,
    toIndex: Int,
    progress: () -> Float,
    modifier: Modifier = Modifier,
) {
    if (fromIndex !in 0 until GoalGridColumns * 2 || toIndex !in 0 until GoalGridColumns * 2) return
    val accent = MpTheme.colors.accent
    val specular = MpTheme.colors.glassSpecular

    Canvas(modifier = modifier) {
        val p = progress().coerceIn(0f, 1f)
        if (fromIndex == toIndex || p <= 0f || p >= 1f) return@Canvas
        if (size.width <= 0f || size.height <= 0f) return@Canvas

        val gap = GoalGridGap.toPx()
        val cellHeight = GoalGridChipHeight.toPx()
        val cellWidth = (size.width - gap * (GoalGridColumns - 1)) / GoalGridColumns
        if (cellWidth <= 0f) return@Canvas

        fun cell(index: Int): Rect {
            val col = index % GoalGridColumns
            val row = index / GoalGridColumns
            val left = col * (cellWidth + gap)
            val top = row * (cellHeight + gap)
            return Rect(left, top, left + cellWidth, top + cellHeight)
        }

        val from = cell(fromIndex)
        val to = cell(toIndex)
        // 水头比底色/水尾走得更急一点：先甩出去，再被水丝拉住；否则两颗圆块中期还重叠，根本看不到“丝”。
        val travel = p.pow(0.62f)
        val bulge = sin(PI.toFloat() * travel)
        val appear = smoothstep(0f, 0.10f, p)
        val vanish = 1f - smoothstep(0.82f, 1f, p)
        val headAlpha = appear * vanish

        // 水头：中心从旧格滑向新格，路径略微上抬；中段略微膨大并变成胶囊。
        val headCenter = Offset(
            x = lerp(from.center.x, to.center.x, travel),
            y = lerp(from.center.y, to.center.y, travel) - 6.dp.toPx() * bulge,
        )
        // 中途收缩成一颗真正的“水珠”（约 66% 大小），两端再长回格子大小，免得整条像一块滑动的色板。
        val headScale = 1f - 0.34f * bulge
        val headWidth = lerp(from.width, to.width, p) * headScale * (1f + 0.06f * bulge)
        val headHeight = lerp(from.height, to.height, p) * headScale * (1f - 0.02f * bulge)
        val headRadius = lerp(LiquidCornerDp.dp.toPx(), minOf(headWidth, headHeight) / 2f, bulge)
        val headRect = Rect(
            left = headCenter.x - headWidth / 2f,
            top = headCenter.y - headHeight / 2f,
            right = headCenter.x + headWidth / 2f,
            bottom = headCenter.y + headHeight / 2f,
        )
        val headPath = roundRectPath(headRect, headRadius)

        val tailProgress = (p / 0.32f).coerceIn(0f, 1f)
        val tailEase = smoothstep(0f, 1f, tailProgress)
        val tailScale = lerp(1f, 0.20f, tailEase)
        val tailWidth = from.width * tailScale
        val tailHeight = from.height * tailScale
        val tailTopLeft = Offset(
            from.center.x - tailWidth / 2f,
            from.center.y - tailHeight / 2f,
        )
        val tailRect = Rect(tailTopLeft, Size(tailWidth, tailHeight))
        val tailRadius = lerp(LiquidCornerDp.dp.toPx(), tailHeight / 2f, tailProgress)
        val tailPath = roundRectPath(tailRect, tailRadius)

        if (p < LiquidBreak) {
            // 连通阶段：水头 + 水尾 + 中间收腰的水丝，合并成一条路径后一次绘制（不会叠两次透明度）。
            val minDim = minOf(from.width, from.height, to.width, to.height)
            val endHalf = minOf(headHeight, tailHeight) * 0.32f
            val waistHalf = minDim * lerp(
                0.18f,
                LiquidNeckFalloff,
                (p / LiquidBreak).coerceIn(0f, 1f),
            )
            val controlNormal = 2f * waistHalf - endHalf
            val dx = headCenter.x - from.center.x
            val dy = headCenter.y - from.center.y
            val length = hypot(dx, dy)
            val merged = if (length > 1f) {
                val ux = dx / length
                val uy = dy / length
                val nx = -uy
                val ny = ux
                val neck = Path().apply {
                    val midX = (from.center.x + headCenter.x) / 2f
                    val midY = (from.center.y + headCenter.y) / 2f
                    moveTo(
                        from.center.x + nx * endHalf,
                        from.center.y + ny * endHalf,
                    )
                    quadraticBezierTo(
                        midX + nx * controlNormal,
                        midY + ny * controlNormal,
                        headCenter.x + nx * endHalf,
                        headCenter.y + ny * endHalf,
                    )
                    lineTo(
                        headCenter.x - nx * endHalf,
                        headCenter.y - ny * endHalf,
                    )
                    quadraticBezierTo(
                        midX - nx * controlNormal,
                        midY - ny * controlNormal,
                        from.center.x - nx * endHalf,
                        from.center.y - ny * endHalf,
                    )
                    close()
                }
                unionPaths(unionPaths(headPath, tailPath), neck)
            } else {
                unionPaths(headPath, tailPath)
            }
            drawPath(merged, color = accent.copy(alpha = LIQUID_FILL_ALPHA * headAlpha))
            drawPath(
                path = merged,
                color = specular.copy(alpha = LIQUID_RIM_ALPHA * headAlpha),
                style = Stroke(width = 1.dp.toPx()),
            )
            drawHeadGlint(headCenter, headWidth, headHeight, specular, headAlpha)
        } else {
            // 断开阶段：水头继续走，水尾成为独立圆滴，略向下坠并淡出。
            val detach = ((p - LiquidBreak) / (1f - LiquidBreak)).coerceIn(0f, 1f)
            val detachedScale = lerp(0.20f, 0.06f, detach)
            val detachedW = from.width * detachedScale
            val detachedH = from.height * detachedScale
            val detachedTopLeft = Offset(
                from.center.x - detachedW / 2f,
                from.center.y - detachedH / 2f + 5.dp.toPx() * detach,
            )
            drawRoundRect(
                color = accent.copy(
                    alpha = LIQUID_FILL_ALPHA * appear * (1f - detach),
                ),
                topLeft = detachedTopLeft,
                size = Size(detachedW, detachedH),
                cornerRadius = CornerRadius(detachedH / 2f, detachedH / 2f),
            )
            drawPath(headPath, color = accent.copy(alpha = LIQUID_FILL_ALPHA * headAlpha))
            drawPath(
                path = headPath,
                color = specular.copy(alpha = LIQUID_RIM_ALPHA * headAlpha),
                style = Stroke(width = 1.dp.toPx()),
            )
            drawHeadGlint(headCenter, headWidth, headHeight, specular, headAlpha)
        }
    }
}

private const val LIQUID_FILL_ALPHA = 0.32f
private const val LIQUID_RIM_ALPHA = 0.28f

private fun DrawScope.drawHeadGlint(
    headCenter: Offset,
    headWidth: Float,
    headHeight: Float,
    specular: Color,
    alpha: Float,
) {
    if (alpha <= 0.02f) return
    drawOval(
        color = specular.copy(alpha = 0.32f * alpha),
        topLeft = Offset(
            headCenter.x - headWidth * 0.26f,
            headCenter.y - headHeight * 0.24f,
        ),
        size = Size(headWidth * 0.24f, headHeight * 0.12f),
    )
}

private fun roundRectPath(rect: Rect, radius: Float): Path = Path().apply {
    addRoundRect(RoundRect(rect, CornerRadius(radius, radius)))
}

private fun unionPaths(first: Path, second: Path): Path = Path().apply {
    op(first, second, PathOperation.Union)
}

private fun smoothstep(edge0: Float, edge1: Float, value: Float): Float {
    if (edge1 <= edge0) return if (value >= edge1) 1f else 0f
    val x = ((value - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
    return x * x * (3f - 2f * x)
}
