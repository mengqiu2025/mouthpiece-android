package com.mouthpiece.app.ui.components.base

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.mouthpiece.app.ui.theme.MpColors
import com.mouthpiece.app.ui.theme.MpRadius
import com.mouthpiece.app.ui.theme.MpTheme

/**
 * 液态玻璃 / 毛玻璃底座（DESIGN v4）。
 *
 * 内容层是环境背景：页面底色 + 三团被高斯模糊的大色斑（API 31+ 真模糊，低版本退化为径向渐变），
 * 玻璃卡片/浮动栏以半透明面 + 高光描边 + 内高光叠在其上，形成「内容透出玻璃」的观感。
 *
 * 遵循 Apple Liquid Glass 的两层模型：玻璃只用于功能层（导航、操作条、弹层、卡片等容器），
 * 文字与用户内容仍在内容层；不做全屏磨砂滤镜，避免整页发灰、对比度下降。
 */
@Composable
fun MpAmbientBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = MpTheme.colors
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bg),
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .blur(72.dp),
        ) {
            fun blob(center: Offset, radius: Float, color: Color) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(color, Color.Transparent),
                        center = center,
                        radius = radius,
                    ),
                    radius = radius,
                    center = center,
                )
            }
            blob(
                center = Offset(size.width * 0.88f, size.height * 0.10f),
                radius = size.width * 0.72f,
                color = colors.blobA,
            )
            blob(
                center = Offset(size.width * 0.02f, size.height * 0.42f),
                radius = size.width * 0.85f,
                color = colors.blobB,
            )
            blob(
                center = Offset(size.width * 0.78f, size.height * 0.92f),
                radius = size.width * 0.80f,
                color = colors.blobC,
            )
        }
        content()
    }
}

/** 玻璃面修饰符：阴影 + 半透明底 + 高光描边 + 顶部内高光。 */
fun Modifier.mpGlass(
    colors: MpColors,
    shape: Shape = MpRadius.card,
    elevated: Boolean = false,
    strong: Boolean = false,
): Modifier {
    val highlight = colors.glassHighlight
    return this
        .shadow(
            elevation = if (elevated) 18.dp else 8.dp,
            shape = shape,
            clip = false,
            ambientColor = Color.Black.copy(alpha = if (colors.isDark) 0.45f else 0.10f),
            spotColor = Color.Black.copy(alpha = if (colors.isDark) 0.55f else 0.18f),
        )
        .clip(shape)
        .background(if (strong) colors.glassSurfaceStrong else colors.glassSurface)
        .border(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    highlight,
                    colors.glassBorder.copy(alpha = colors.glassBorder.alpha * 0.45f),
                    highlight.copy(alpha = highlight.alpha * 0.35f),
                ),
            ),
            shape = shape,
        )
        .drawWithContent {
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        highlight.copy(alpha = highlight.alpha * 0.45f),
                        Color.Transparent,
                        highlight.copy(alpha = highlight.alpha * 0.12f),
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(size.width, size.height),
                ),
            )
            drawContent()
        }
}

/** 玻璃容器（Box + 玻璃面），用于浮动栏、卡片等。 */
@Composable
fun MpGlassPanel(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = MpRadius.card,
    elevated: Boolean = false,
    strong: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = MpTheme.colors
    Box(
        modifier = modifier
            .mpGlass(colors = colors, shape = shape, elevated = elevated, strong = strong),
        content = content,
    )
}
