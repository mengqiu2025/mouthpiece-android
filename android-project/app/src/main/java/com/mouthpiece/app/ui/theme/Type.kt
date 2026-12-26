package com.mouthpiece.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * 字体与字号（DESIGN.md v7：中文正文 16 / 行高 25）。
 *
 * 使用系统无衬线字体（Android 上为 Noto Sans CJK），不打包字体。
 * v7 按 Obsidian 的移动端参考表（08 四张参考表）把 v6 的 17sp 中文正文降到 16sp、
 * 行高提到 25sp（1.56）；高密度列表可用 15/24；辅助 13/20；Android 最小 12sp。
 * 层级靠字重 / 字号 / 颜色，不用 Light 字重。
 */
object MpFonts {
    val sans = FontFamily.SansSerif
}

private val tight = PlatformTextStyle(includeFontPadding = false)

object MpType {
    /** Large Title（34/41 Bold）。 */
    val display = TextStyle(
        fontFamily = MpFonts.sans,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 41.sp,
        letterSpacing = (-0.4).sp,
        platformStyle = tight,
    )

    /** Title 2（22/28 Bold）——Sheet / 空态标题。 */
    val title = TextStyle(
        fontFamily = MpFonts.sans,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.2).sp,
        platformStyle = tight,
    )

    /** Headline（16/24 SemiBold）——行标题、分组标题。 */
    val headline = TextStyle(
        fontFamily = MpFonts.sans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        platformStyle = tight,
    )

    /** Body（16/25 Regular）——中文正文。 */
    val body = TextStyle(
        fontFamily = MpFonts.sans,
        fontSize = 16.sp,
        lineHeight = 25.sp,
        platformStyle = tight,
    )

    val bodyStrong = body.copy(fontWeight = FontWeight.SemiBold)

    /** Subhead（15/24）。 */
    val lead = TextStyle(
        fontFamily = MpFonts.sans,
        fontSize = 15.sp,
        lineHeight = 24.sp,
        platformStyle = tight,
    )

    /** 辅助（13/20）。 */
    val caption = TextStyle(
        fontFamily = MpFonts.sans,
        fontSize = 13.sp,
        lineHeight = 20.sp,
        platformStyle = tight,
    )

    /** 时间、计数、来源（13/20 Medium）。 */
    val meta = TextStyle(
        fontFamily = MpFonts.sans,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 20.sp,
        platformStyle = tight,
    )

    /** Tab / 极小标签（12/17；Android 下限 12sp）。 */
    val label = TextStyle(
        fontFamily = MpFonts.sans,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        letterSpacing = 0.2.sp,
        platformStyle = tight,
    )

    /** 按钮（17/24 SemiBold；按钮文字允许 17）。 */
    val button = TextStyle(
        fontFamily = MpFonts.sans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 24.sp,
        platformStyle = tight,
    )
}

/** Material 3 排版槽位映射。 */
val MouthpieceTypography = Typography(
    displayLarge = MpType.display,
    displayMedium = MpType.display.copy(fontSize = 28.sp, lineHeight = 34.sp),
    displaySmall = MpType.title,
    headlineLarge = MpType.title,
    headlineMedium = MpType.title.copy(fontSize = 20.sp, lineHeight = 25.sp),
    headlineSmall = MpType.headline,
    titleLarge = MpType.headline,
    titleMedium = MpType.headline.copy(fontSize = 15.sp, lineHeight = 22.sp),
    titleSmall = MpType.lead.copy(fontWeight = FontWeight.SemiBold),
    bodyLarge = MpType.body,
    bodyMedium = MpType.lead,
    bodySmall = MpType.caption,
    labelLarge = MpType.button,
    labelMedium = MpType.meta,
    labelSmall = MpType.label,
)
