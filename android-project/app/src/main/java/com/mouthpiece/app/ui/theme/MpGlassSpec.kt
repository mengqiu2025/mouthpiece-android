package com.mouthpiece.app.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * 玻璃材质的**中间色规格**（v6.1）。
 *
 * 职责单一：把「明暗 + 是否磨砂」翻译成一组具体的颜色，供 UI 层一次性构建刷子。
 * 这里不碰 Compose 绘制 API，因此可以在 JVM 单测里直接验证亮暗差异。
 */
object MpGlassSpecs {

    /** 一块玻璃需要预计算的中间色（全部由基础令牌 [MpColors] 推导）。 */
    data class Spec(
        val faceTop: Color,
        val faceMain: Color,
        val faceBottom: Color,
        val specularTop: Color,
        val specularMid: Color,
        val lineStrong: Color,
        val lineWeak: Color,
        val lineFaint: Color,
        val sheenStart: Color,
        val spotCenter: Color,
        val shade: Color,
        /** 边缘光 4 段：左上 / 左上中 / 右下中 / 右下。 */
        val rim: List<Color>,
    )

    fun of(colors: MpColors, strong: Boolean): Spec {
        val isDark = colors.isDark
        val veil = if (strong) colors.glassSurfaceStrong else colors.glassSurface
        val faceTop = veil.copy(alpha = veil.alpha * if (strong) 0.94f else 0.86f)
        val faceMain = veil
        val faceBottom = veil.copy(alpha = veil.alpha * if (isDark) 1f else 0.96f)

        val specularTop = colors.glassSpecular.copy(
            alpha = if (isDark) 0.22f else if (strong) 0.40f else 0.32f,
        )
        val specularMid = colors.glassSpecular.copy(alpha = if (isDark) 0.06f else 0.10f)

        val specular = colors.glassSpecular
        val lineStrong = specular.copy(alpha = if (isDark) 0.30f else 0.55f)
        val lineWeak = specular.copy(alpha = if (isDark) 0.16f else 0.34f)
        val lineFaint = specular.copy(alpha = if (isDark) 0.04f else 0.10f)

        val sheenStart = specular.copy(alpha = if (isDark) 0.07f else 0.10f)
        val spotCenter = specular.copy(alpha = if (isDark) 0.12f else 0.30f)

        val rimTop = colors.glassBorder
        val rimBottom = colors.glassBorder.copy(alpha = colors.glassBorder.alpha * 0.35f)
        val rim = listOf(
            rimTop,
            rimTop.copy(alpha = rimTop.alpha * 0.50f),
            rimBottom.copy(alpha = rimBottom.alpha * 0.22f),
            rimBottom,
        )

        return Spec(
            faceTop = faceTop,
            faceMain = faceMain,
            faceBottom = faceBottom,
            specularTop = specularTop,
            specularMid = specularMid,
            lineStrong = lineStrong,
            lineWeak = lineWeak,
            lineFaint = lineFaint,
            sheenStart = sheenStart,
            spotCenter = spotCenter,
            shade = colors.glassShade,
            rim = rim,
        )
    }

    /** 透镜（导航/分段选中块）的高光：顶部亮带 + 被扫过时的提亮色。 */
    data class LensHighlight(
        val topGlint: androidx.compose.ui.graphics.Brush,
        val sweep: Color,
    )

    /**
     * 构建透镜高光刷子（组合阶段调用一次，绘制阶段只读）。
     *
     * 这两个值原本在 `MpGlassLens` 的 draw lambda 里每帧新建 Brush，
     * 而镜片位置随导航弹簧每帧变化、必然重绘，所以是滚动/切页掉帧的稳定来源之一。
     */
    fun lensHighlight(colors: MpColors): LensHighlight = LensHighlight(
        topGlint = androidx.compose.ui.graphics.Brush.verticalGradient(
            0f to colors.glassSpecular.copy(alpha = if (colors.isDark) 0.10f else 0.55f),
            0.55f to Color.Transparent,
        ),
        sweep = colors.glassSpecular.copy(
            alpha = if (colors.isDark) 0.10f else 0.22f,
        ),
    )
}
