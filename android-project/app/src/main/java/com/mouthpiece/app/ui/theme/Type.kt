package com.mouthpiece.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * 字体与字号（DESIGN.md v3，采用 iOS 的 Dynamic Type 字号阶梯）。
 *
 * 使用系统无衬线字体（Android 上为 Noto Sans CJK），不打包字体；
 * 正文 17sp、最小 11sp（仅 Tab 标签），层级靠字重/字号/颜色，不用 Light 字重。
 */
object MpFonts {
    val sans = FontFamily.SansSerif
    val mono = FontFamily.Monospace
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

    /** Headline（17/22 SemiBold）——行标题、按钮。 */
    val headline = TextStyle(
        fontFamily = MpFonts.sans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 22.sp,
        platformStyle = tight,
    )

    /** Body（17/22 Regular）。 */
    val body = TextStyle(
        fontFamily = MpFonts.sans,
        fontSize = 17.sp,
        lineHeight = 22.sp,
        platformStyle = tight,
    )

    val bodyStrong = body.copy(fontWeight = FontWeight.SemiBold)

    /** Subhead（15/20）。 */
    val lead = TextStyle(
        fontFamily = MpFonts.sans,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        platformStyle = tight,
    )

    /** Footnote（13/18）。 */
    val caption = TextStyle(
        fontFamily = MpFonts.sans,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        platformStyle = tight,
    )

    /** 时间、计数、来源。 */
    val meta = TextStyle(
        fontFamily = MpFonts.sans,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        platformStyle = tight,
    )

    /** Tab 标签 / 极小标签（11/13）。 */
    val label = TextStyle(
        fontFamily = MpFonts.sans,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 13.sp,
        letterSpacing = 0.2.sp,
        platformStyle = tight,
    )

    /** 数字（等宽数字）。 */
    val monoNum = TextStyle(
        fontFamily = MpFonts.sans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontFeatureSettings = "tnum",
        platformStyle = tight,
    )

    /** 按钮（17/22 SemiBold）。 */
    val button = TextStyle(
        fontFamily = MpFonts.sans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 22.sp,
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
    titleMedium = MpType.headline.copy(fontSize = 16.sp, lineHeight = 21.sp),
    titleSmall = MpType.lead.copy(fontWeight = FontWeight.SemiBold),
    bodyLarge = MpType.body,
    bodyMedium = MpType.lead,
    bodySmall = MpType.caption,
    labelLarge = MpType.button,
    labelMedium = MpType.meta,
    labelSmall = MpType.label,
)
