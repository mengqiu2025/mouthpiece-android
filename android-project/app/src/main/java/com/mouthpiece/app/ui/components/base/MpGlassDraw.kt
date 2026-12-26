package com.mouthpiece.app.ui.components.base

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.mouthpiece.app.ui.theme.MpColors
import com.mouthpiece.app.ui.theme.MpGlassSpecs
import androidx.compose.ui.graphics.toArgb
import com.mouthpiece.app.ui.theme.MpRefraction

/**
 * 玻璃绘制原语（v6.1 性能重构）。
 *
 * 背景：v6 的玻璃在滚动时每帧都会在绘制阶段（draw phase）构造 Brush / Color / Offset。
 * 这类分配发生在主线程的绘制阶段，GC 一触发就掉帧，实测滚动 jank 18–26%。
 *
 * 这里把材质拆成三层，**对象只在组合（composition）阶段分配，绘制阶段只做几何读取**：
 *
 * 1. [MpGlassBrushes]：一块玻璃全部刷子（面 / 高光 / 边缘光），只依赖明暗与「是否磨砂」；
 * 2. [MpBackdropProjection]：环境光场「与本玻璃相交的光团」在本地坐标下的投影（纯数据；
 *    位置不变时可直接复用）；[MpBackdropBrushes]：投影对应的刷子；
 * 3. [drawGlassBackdrop]：只读上面两份快照，**不分配任何对象**。
 *
 * Compose 会在 `DrawCircleOp` / `DrawRectOp` 被重复使用时缓存其 internal shader
 * （`useInternalShader = true`），所以同样的 brush 跨帧绘制不会产生新的 GPU shader。
 */

/** 一块玻璃的预构建刷子（组合阶段创建，绘制阶段直接引用）。 */
@Immutable
class MpGlassBrushes(
    /** 面：顶部略清 → 底部略实。 */
    val face: Brush,
    /** 顶部镜面亮带。 */
    val specular: Brush,
    /** 顶边镜面细线（水平渐变）。 */
    val specularLine: Brush,
    /** 左上斜向反光。 */
    val sheen: Brush,
    /** 左上高光热斑（径向）。 */
    val spot: Brush,
    /** 底部内阴影。 */
    val shade: Brush,
    /** 边缘光（对角线性渐变）。 */
    val rim: Brush,
    /** 边缘光宽度倍率用到的描边宽度（dp→px 由调用方换算，这里存 dp 值）。 */
    val rimWidthDp: Float,
)

/** 构建一块玻璃的全部刷子；只在明暗或 [strong] 变化时重建。 */
@Composable
fun rememberMpGlassBrushes(colors: MpColors, strong: Boolean): MpGlassBrushes =
    remember(colors.isDark, strong) {
        val spec = MpGlassSpecs.of(colors, strong)
        MpGlassBrushes(
            face = Brush.verticalGradient(
                0f to spec.faceTop,
                0.55f to spec.faceMain,
                1f to spec.faceBottom,
            ),
            specular = Brush.verticalGradient(
                0f to spec.specularTop,
                0.16f to spec.specularMid,
                0.48f to Color.Transparent,
            ),
            specularLine = Brush.horizontalGradient(
                *arrayOf(
                    0.02f to Color.Transparent,
                    0.20f to spec.lineStrong,
                    0.52f to spec.lineWeak,
                    0.86f to spec.lineFaint,
                    0.98f to Color.Transparent,
                ),
            ),
            sheen = Brush.linearGradient(
                0f to spec.sheenStart,
                0.42f to Color.Transparent,
            ),
            spot = Brush.radialGradient(
                0f to spec.spotCenter,
                1f to Color.Transparent,
            ),
            shade = Brush.verticalGradient(
                0.70f to Color.Transparent,
                1f to spec.shade,
            ),
            rim = Brush.linearGradient(
                0f to spec.rim[0],
                0.32f to spec.rim[1],
                0.58f to spec.rim[2],
                1f to spec.rim[3],
            ),
            rimWidthDp = if (strong) 1.25f else 1f,
        )
    }

/**
 * 环境光场在**某一块玻璃本地坐标**下的投影快照（纯数据，无 Compose 依赖，可测）。
 *
 * 只记录与这块玻璃相交的光团，圆心/半径都已经换到本地像素坐标。
 */
@Immutable
class MpBackdropProjection(
    val xs: FloatArray,
    val ys: FloatArray,
    val radius: FloatArray,
    val colors: IntArray,
    val count: Int,
    val sheenStartX: Float,
    val sheenStartY: Float,
    val sheenEndX: Float,
    val sheenEndY: Float,
)

/** 投影对应的预构建刷子。 */
class MpBackdropBrushes(
    val blobs: Array<Brush>,
    val sheen: Brush,
)

/** 玻璃本地的投影缓存：位置/尺寸/参数不变时直接复用。 */
internal data class MpBackdropKey(
    val originX: Float,
    val originY: Float,
    val width: Float,
    val height: Float,
    val magnify: Float,
    val bend: Float,
)

/**
 * 把环境光场投影到玻璃本地坐标（含「放大取样 + 边缘法向反折」），见 DESIGN.md v6 §5。
 *
 * @param origin 玻璃左上角在根坐标里的位置
 * @param width/height 玻璃尺寸（像素）
 */
fun projectBackdrop(
    spec: MpAmbientSpec,
    origin: Offset,
    width: Float,
    height: Float,
    magnify: Float,
    bend: Float,
): MpBackdropProjection {
    if (!spec.isReady || width <= 0f || height <= 0f) {
        return MpBackdropProjection(
            xs = EMPTY_FLOATS,
            ys = EMPTY_FLOATS,
            radius = EMPTY_FLOATS,
            colors = EMPTY_INTS,
            count = 0,
            sheenStartX = 0f,
            sheenStartY = 0f,
            sheenEndX = 0f,
            sheenEndY = 0f,
        )
    }
    val w = spec.size.width.toFloat()
    val h = spec.size.height.toFloat()
    val centerX = origin.x + width / 2f
    val centerY = origin.y + height / 2f
    val halfW = (width / 2f).coerceAtLeast(1f)
    val halfH = (height / 2f).coerceAtLeast(1f)
    val bendPx = bend * minOf(width, height)
    val magnifyInv = 1f / magnify.coerceAtLeast(0.5f)
    val falloff = MpRefraction.MP_LENS_FALLOFF
    val sqrt2 = kotlin.math.sqrt(2f)

    fun sample(x: Float, y: Float): Offset {
        val dx = (x - halfW) / halfW
        val dy = (y - halfH) / halfH
        val radius = kotlin.math.sqrt(dx * dx + dy * dy) / sqrt2
        val edge = ((radius - (1f - falloff)) / falloff).coerceIn(0f, 1f)
        val lift = bendPx * edge * edge
        val nx = if (radius > 0f) dx / (radius * sqrt2) else 0f
        val ny = if (radius > 0f) dy / (radius * sqrt2) else 0f
        return Offset(
            x = centerX + (x - halfW) * magnifyInv + nx * lift,
            y = centerY + (y - halfH) * magnifyInv + ny * lift,
        )
    }

    val xs = ArrayList<Float>(spec.blobs.size)
    val ys = ArrayList<Float>(spec.blobs.size)
    val rs = ArrayList<Float>(spec.blobs.size)
    val cs = ArrayList<Int>(spec.blobs.size)
    spec.blobs.forEach { blob ->
        val sourceX = blob.x * w
        val sourceY = blob.y * h
        val radius = blob.radius * w
        val localX = sourceX - origin.x
        val localY = sourceY - origin.y
        if (localX + radius < 0f || localX - radius > width) return@forEach
        if (localY + radius < 0f || localY - radius > height) return@forEach
        val sampled = sample(localX, localY)
        xs += sampled.x
        ys += sampled.y
        rs += radius * magnify
        cs += blob.color.toArgb()
    }
    val sheenStart = sample(0f, 0f)
    val sheenEnd = sample(width * 0.72f, height * 0.55f)
    return MpBackdropProjection(
        xs = xs.toFloatArray(),
        ys = ys.toFloatArray(),
        radius = rs.toFloatArray(),
        colors = cs.toIntArray(),
        count = xs.size,
        sheenStartX = sheenStart.x,
        sheenStartY = sheenStart.y,
        sheenEndX = sheenEnd.x,
        sheenEndY = sheenEnd.y,
    )
}

/** 为投影结果预构建光团刷子与柔光刷子（组合阶段一次）。 */
@Composable
fun rememberBackdropBrushes(
    projection: MpBackdropProjection,
    sheenColor: Color,
): MpBackdropBrushes = remember(projection, sheenColor) {
    val blobs = Array(projection.count) { i ->
        val color = Color(projection.colors[i])
        Brush.radialGradient(
            0f to color,
            0.5f to color.copy(alpha = color.alpha * 0.68f),
            0.82f to color.copy(alpha = color.alpha * 0.20f),
            1f to color.copy(alpha = 0f),
            center = Offset(projection.xs[i], projection.ys[i]),
            radius = projection.radius[i],
        )
    }
    val sheen = Brush.linearGradient(
        0f to sheenColor,
        0.5f to Color.Transparent,
        start = Offset(projection.sheenStartX, projection.sheenStartY),
        end = Offset(projection.sheenEndX, projection.sheenEndY),
    )
    MpBackdropBrushes(blobs, sheen)
}

/** 绘制玻璃背后的环境光场：**只读**预构建刷子，不分配对象。 */
internal fun DrawScope.drawGlassBackdrop(
    projection: MpBackdropProjection,
    brushes: MpBackdropBrushes,
) {
    for (i in 0 until projection.count) {
        drawCircle(
            brush = brushes.blobs[i],
            radius = projection.radius[i],
            center = Offset(projection.xs[i], projection.ys[i]),
        )
    }
    drawRect(brush = brushes.sheen)
}

/** 公开版本：给外部/预览用（尺寸参数保留以保持签名稳定）。 */
fun DrawScope.drawGlassBackdrop(
    projection: MpBackdropProjection,
    brushes: MpBackdropBrushes,
    @Suppress("UNUSED_PARAMETER") size: Size,
) = drawGlassBackdrop(projection, brushes)

private val EMPTY_FLOATS = FloatArray(0)
private val EMPTY_INTS = IntArray(0)
