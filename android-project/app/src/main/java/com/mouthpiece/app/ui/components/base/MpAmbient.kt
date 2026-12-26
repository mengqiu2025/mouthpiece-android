package com.mouthpiece.app.ui.components.base

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import com.mouthpiece.app.ui.theme.MpColors
import com.mouthpiece.app.ui.theme.MpTheme

/**
 * 环境光场（v6「Lens」）：一团主光 + 两团低强度补光 + 顶部柔光 + 底色。
 *
 * 与 v5 的差别（DESIGN.md v6 §5、§12）：
 * 1. 只给一个焦点：橙色主光落在标题与输入卡之间，页面中段基本是底色，留白给内容；
 * 2. 玻璃按位置采样：玻璃通过 [LocalMpAmbient] 拿到同一份光场参数，
 *    在自身坐标里重算「它下面那一块」（见 MpGlass.kt / MpGlassDraw.kt）；
 * 3. 不额外占纹理：全部是解析式绘制。
 *
 * **v6.1 性能**：背景层刷子改成组合阶段预构建（[MpAmbientBrushes]），
 * 绘制阶段只读，不再每帧新建径向 Brush。
 */
@Immutable
data class MpAmbientBlob(
    val x: Float,
    val y: Float,
    val radius: Float,
    val color: Color,
)

/** 环境光场快照（尺寸用 [IntSize]，玻璃层用它还原「我下面那一块」）。 */
@Immutable
data class MpAmbientSpec(
    val size: IntSize = IntSize.Zero,
    val blobs: List<MpAmbientBlob> = emptyList(),
    val base: Color = Color.Transparent,
    val sheen: Color = Color.Transparent,
    val shade: Color = Color.Transparent,
) {
    val isReady: Boolean get() = size.width > 0 && size.height > 0 && blobs.isNotEmpty()
}

/** 环境光场的 CompositionLocal；默认空值，未包背景时玻璃退化为普通半透明面。 */
val LocalMpAmbient = staticCompositionLocalOf { MpAmbientSpec() }

/** 一枚光团的绘制参数（本地坐标）。 */
@Immutable
class MpAmbientStamp(
    val brush: Brush,
    val centerX: Float,
    val centerY: Float,
    val radius: Float,
)

/** 背景层预构建的绘制列表：只依赖屏幕尺寸与主题，运行期基本不变。 */
@Immutable
class MpAmbientBrushes(
    val base: Color,
    val stamps: List<MpAmbientStamp>,
    val sheen: Brush,
    val shade: Brush,
)

// v6 光场布局：主光 1 团 + 补光 2 团。数值是屏宽/高的比例，换机型比例不失真。
private const val CORE_X = 0.80f
private const val CORE_Y = 0.18f
private const val CORE_R = 0.72f

private const val BLUE_X = 0.04f
private const val BLUE_Y = 0.06f
private const val BLUE_R = 0.62f

private const val MINT_X = 0.72f
private const val MINT_Y = 0.98f
private const val MINT_R = 0.62f

private fun ambientBlobs(colors: MpColors): List<MpAmbientBlob> = listOf(
    MpAmbientBlob(BLUE_X, BLUE_Y, BLUE_R, colors.haloBlue),
    MpAmbientBlob(CORE_X, CORE_Y, CORE_R, colors.haloCore),
    MpAmbientBlob(MINT_X, MINT_Y, MINT_R, colors.haloMint),
)

/**
 * 页面根背景：内容层包在里面。
 *
 * 背景决定玻璃的颜色来源，所以必须位于所有玻璃功能层之下、铺满整个窗口（含系统栏区域）。
 */
@Composable
fun MpAmbientBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = MpTheme.colors
    var size by remember { mutableStateOf(IntSize.Zero) }
    val spec = remember(colors, size) {
        MpAmbientSpec(
            size = size,
            blobs = ambientBlobs(colors),
            base = colors.bg,
            // 顶部柔光：让页面有「光从左上打进来」的方向感，玻璃高光与它同向。
            sheen = if (colors.isDark) Color(0x2A6E8BFF) else Color(0x2EFFFFFF),
            // 底部压暗：给内容一个落点，也让浮动栏的投影有承接。
            shade = if (colors.isDark) Color(0x4D000000) else Color(0x0A2B2440),
        )
    }
    val brushes = remember(spec) { buildAmbientBrushes(spec) }
    androidx.compose.runtime.CompositionLocalProvider(LocalMpAmbient provides spec) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(colors.bg)
                .onSizeChanged { size = it },
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawMpAmbient(brushes)
            }
            content()
        }
    }
}

/** 预构建背景刷子；屏幕尺寸或主题变化时调用一次。 */
fun buildAmbientBrushes(spec: MpAmbientSpec): MpAmbientBrushes {
    if (spec.size.width <= 0 || spec.size.height <= 0) {
        return MpAmbientBrushes(
            base = spec.base,
            stamps = emptyList(),
            sheen = Brush.linearGradient(listOf(Color.Transparent, Color.Transparent)),
            shade = Brush.linearGradient(listOf(Color.Transparent, Color.Transparent)),
        )
    }
    val w = spec.size.width.toFloat()
    val h = spec.size.height.toFloat()
    val stamps = spec.blobs.map { blob ->
        val center = Offset(blob.x * w, blob.y * h)
        val radius = blob.radius * w
        MpAmbientStamp(
            brush = Brush.radialGradient(
                0f to blob.color,
                0.45f to blob.color.copy(alpha = blob.color.alpha * 0.72f),
                0.78f to blob.color.copy(alpha = blob.color.alpha * 0.22f),
                1f to blob.color.copy(alpha = 0f),
                center = center,
                radius = radius,
            ),
            centerX = center.x,
            centerY = center.y,
            radius = radius,
        )
    }
    val sheen = Brush.linearGradient(
        0f to spec.sheen,
        0.42f to Color.Transparent,
        start = Offset(0f, 0f),
        end = Offset(w * 0.72f, h * 0.55f),
    )
    val shade = Brush.verticalGradient(
        0.55f to Color.Transparent,
        1f to spec.shade,
    )
    return MpAmbientBrushes(spec.base, stamps, sheen, shade)
}

/** 画完整环境光场（背景层用）：只读预构建刷子，绘制阶段不分配对象。 */
internal fun DrawScope.drawMpAmbient(brushes: MpAmbientBrushes) {
    drawRect(color = brushes.base)
    brushes.stamps.forEach { stamp ->
        drawCircle(
            brush = stamp.brush,
            radius = stamp.radius,
            center = Offset(stamp.centerX, stamp.centerY),
        )
    }
    drawRect(brush = brushes.sheen)
    drawRect(brush = brushes.shade)
}
