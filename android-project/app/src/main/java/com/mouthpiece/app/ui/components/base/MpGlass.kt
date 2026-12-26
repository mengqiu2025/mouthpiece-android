package com.mouthpiece.app.ui.components.base

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import com.mouthpiece.app.ui.theme.MpColors
import com.mouthpiece.app.ui.theme.MpGlassSpecs
import com.mouthpiece.app.ui.theme.MpMotion
import com.mouthpiece.app.ui.theme.MpRadius
import com.mouthpiece.app.ui.theme.MpRefraction
import com.mouthpiece.app.ui.theme.MpTheme

/**
 * 液态玻璃材质（DESIGN.md v6「Lens」，v6.1 性能重构）。
 *
 * 一块玻璃 = 四层，从下到上：
 * 1. 折射取样：按面板在根坐标里的位置重算背后的光场，边缘向内弯折（见 MpAmbient.kt）；
 * 2. 玻璃面：清玻璃或磨砂玻璃，顶部略清、底部略实；
 * 3. 镜面高光：顶部亮带 + 左上斜向反光 + 顶边 1dp 镜面细线 +（浮动/焦点）高光热斑；
 * 4. 边缘光：沿形状的渐变描边。
 *
 * **v8.1 修复**：去掉原先的 `Modifier.shadow` 投影层。Android 的 elevation 阴影会透过
 * 半透明玻璃，在盒内显示成明显的矩形深浅块（真机 Xiaomi 14 与 API 36 模拟器均可复现）；
 * 盒内厚度由 face/shade 渐变与边缘光承担。`MpGlassLens`、主按钮、Dialog 等不透明载体上的
 * 阴影不在此路径，保持原样。
 *
 * **性能契约（v6.1）**：所有 Brush 在组合阶段由 [rememberMpGlassBrushes] /
 * [rememberBackdropBrushes] 建好；本文件里的 draw 代码**只读取**，不再构造 Brush/Color。
 * 背景投影按「位置 + 尺寸 + 折射参数」缓存（[MpBackdropKey]），滚动中静止的卡片直接复用。
 *
 * @param strong 磨砂玻璃（内容/阅读区）或清玻璃（导航/分段/工具）
 * @param focus 焦点玻璃：更透、弯折更强（约 180ms 过渡）
 * @param elevated 浮动层（底部导航、操作条）——只给它们加高光热斑；v8.1 起不再叠加 elevation 阴影
 */
@Composable
fun Modifier.mpGlass(
    colors: MpColors,
    shape: Shape = MpRadius.card,
    elevated: Boolean = false,
    strong: Boolean = false,
    focus: Boolean = false,
    tint: Color = Color.Transparent,
): Modifier {
    val ambient = LocalMpAmbient.current
    val quality = LocalMpGlassQuality.current
    val refractionEnabled = quality != MpGlassQuality.Medium && quality != MpGlassQuality.Low
    val brushes = rememberMpGlassBrushes(colors, strong)
    val spec = remember(colors.isDark, strong) { MpGlassSpecs.of(colors, strong) }
    var bounds by remember { mutableStateOf(Rect.Zero) }

    // 背景投影缓存：只有位置/尺寸/折射参数真变了才重算（滚动中大部分卡片不变）。
    var backdrop by remember { mutableStateOf<MpBackdropProjection?>(null) }
    var backdropKey by remember { mutableStateOf<MpBackdropKey?>(null) }
    var backdropBrushes by remember { mutableStateOf<MpBackdropBrushes?>(null) }

    val focusAmount by animateFloatAsState(
        targetValue = if (focus) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = MpMotion.LENS_STIFFNESS),
        label = "mpGlassFocus",
    )
    return this
        .onGloballyPositioned { coordinates ->
            val rect = coordinates.boundsInRoot()
            if (rect != bounds) bounds = rect
        }
        // v8 修复：不再给半透明玻璃叠加 Android elevation 阴影层。
        // 该阴影层会透过玻璃在盒内呈现一块矩形深浅色差（真机与 API 36 模拟器都可见）；
        // 盒内深度继续由 face/shade 渐变与 rim 边缘光承担（它们随形状裁剪），不改渐变背景。
        .clip(shape)
        .drawWithContent {
            // ---- 2. 折射取样（每帧只读缓存，位置不变则不重算） ----
            val magnify = lerp(
                MpRefraction.MP_LENS_MAGNIFY,
                MpRefraction.MP_LENS_MAGNIFY_FOCUSED,
                focusAmount,
            )
            val bend = lerp(
                MpRefraction.MP_LENS_BEND,
                MpRefraction.MP_LENS_BEND_FOCUSED,
                focusAmount,
            )
            val key = MpBackdropKey(
                originX = bounds.left,
                originY = bounds.top,
                width = size.width,
                height = size.height,
                magnify = magnify,
                bend = bend,
            )
            if (backdropKey != key || backdrop == null) {
                backdrop = projectBackdrop(
                    spec = ambient,
                    origin = Offset(bounds.left, bounds.top),
                    width = size.width,
                    height = size.height,
                    magnify = magnify,
                    bend = bend,
                )
                backdropKey = key
                backdropBrushes = null
            }
            // 低档设备不画折射背景：玻璃只透实色面，省掉每块玻璃 2–3 个径向填充。
            val projection = backdrop
            if (refractionEnabled && projection != null) {
                val cached = backdropBrushes
                    ?: buildBackdropBrushes(projection, ambient.sheen).also { backdropBrushes = it }
                drawGlassBackdrop(projection, cached)
            }

            // ---- 3. 玻璃面 + 4. 镜面高光（全部来自预构建刷子） ----
            if (focusAmount > 0f) {
                // 焦点态：整块面变透。用 alpha 叠加而不是新建渐变，避免每帧建 Brush。
                drawRect(brush = brushes.face)
                drawRect(color = Color.White.copy(alpha = 0.30f * focusAmount))
            } else {
                drawRect(brush = brushes.face)
            }
            drawRect(brush = brushes.specular)
            drawLine(
                brush = brushes.specularLine,
                start = Offset(size.width * 0.06f, 1.dp.toPx()),
                end = Offset(size.width * 0.94f, 1.dp.toPx()),
                strokeWidth = 1.dp.toPx(),
            )
            drawRect(brush = brushes.sheen)
            if (elevated || focusAmount > 0f) {
                val spotAlpha = if (elevated) 1f else focusAmount
                if (spotAlpha > 0f) {
                    // 热斑用预构建的径向刷子 + 缩放绘制，避免新建 Brush。
                    drawGlassSpot(brushes.spot, spotAlpha)
                }
            }
            // 5a. 底部内阴影
            drawRect(brush = brushes.shade)
            // 可选语义染色（例如橙色候选气泡）
            if (tint.alpha > 0f) {
                drawRect(color = tint)
            }

            drawContent()

            // ---- 5b. 边缘光 ----
            drawShapeStroke(
                shape = shape,
                brush = brushes.rim,
                width = (brushes.rimWidthDp + 0.35f * focusAmount).dp.toPx(),
            )
        }
}

/**
 * 高光热斑：用调用方尺寸把预构建的径向刷子拉伸到面板左上角。
 * 只改绘制几何，不新建 Brush。
 */
private fun DrawScope.drawGlassSpot(spot: Brush, alpha: Float) {
    drawOval(
        brush = spot,
        alpha = alpha,
        topLeft = Offset(-size.width * 0.05f, -size.height * 0.45f),
        size = androidx.compose.ui.geometry.Size(size.width * 0.70f, size.height * 0.85f),
    )
}

/** 由投影结果构建刷子（只在投影变化时调用；不进每帧路径）。 */
private fun buildBackdropBrushes(
    projection: MpBackdropProjection,
    sheenColor: Color,
): MpBackdropBrushes {
    val blobs = Array(projection.count) { i ->
        val color = Color(projection.colors[i])
        androidx.compose.ui.graphics.Brush.radialGradient(
            0f to color,
            0.5f to color.copy(alpha = color.alpha * 0.68f),
            0.82f to color.copy(alpha = color.alpha * 0.20f),
            1f to color.copy(alpha = 0f),
            center = Offset(projection.xs[i], projection.ys[i]),
            radius = projection.radius[i],
        )
    }
    val sheen = androidx.compose.ui.graphics.Brush.linearGradient(
        0f to sheenColor.copy(alpha = sheenColor.alpha * 0.55f),
        0.5f to Color.Transparent,
        start = Offset(projection.sheenStartX, projection.sheenStartY),
        end = Offset(projection.sheenEndX, projection.sheenEndY),
    )
    return MpBackdropBrushes(blobs, sheen)
}

/** 玻璃容器（Box + 玻璃面），用于浮动栏、卡片、气泡等。 */
@Composable
fun MpGlassPanel(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = MpRadius.card,
    kind: MpGlassKind = MpGlassKind.Reading,
    elevated: Boolean = false,
    focus: Boolean = false,
    tint: Color = Color.Transparent,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = MpTheme.colors
    Box(
        modifier = modifier.mpGlass(
            colors = colors,
            shape = shape,
            elevated = elevated,
            strong = kind != MpGlassKind.Clear,
            focus = focus,
            tint = tint,
        ),
        content = content,
    )
}

/** 两个浮点插值。 */
private fun lerp(start: Float, stop: Float, fraction: Float): Float =
    start + (stop - start) * fraction

/**
 * 透镜（v6）：导航与分段的选中块。
 *
 * 实底 + 顶部高光 + 边缘光 + 浅投影。刷子在组合阶段构建，绘制阶段只读。
 */
@Composable
fun MpGlassLens(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = MpRadius.segmentLens,
) {
    val colors = MpTheme.colors
    val spec = remember(colors.isDark) { MpGlassSpecs.of(colors, strong = false) }
    val quality = LocalMpGlassQuality.current
    val highlights = remember(colors.isDark) { MpGlassSpecs.lensHighlight(colors) }
    val rimBrush = remember(spec) {
        Brush.linearGradient(
            0f to spec.rim[0],
            0.55f to Color.Transparent,
            1f to spec.rim[0].copy(alpha = 0.30f),
        )
    }
    Box(
        modifier = modifier
            .then(
                if (quality == MpGlassQuality.High) {
                    Modifier.shadow(
                        elevation = 4.dp,
                        shape = shape,
                        clip = false,
                        ambientColor = colors.glassShadowAmbient,
                        spotColor = colors.glassShadowSpot,
                    )
                } else {
                    Modifier
                },
            )
            .clip(shape)
            .drawWithContent {
                drawRect(color = colors.glassLens)
                drawRect(brush = highlights.topGlint)
                drawContent()
                drawShapeStroke(shape = shape, brush = rimBrush, width = 0.8.dp.toPx())
            },
    )
}
