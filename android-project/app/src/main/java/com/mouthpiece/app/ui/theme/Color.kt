package com.mouthpiece.app.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * 语义颜色令牌（DESIGN.md v3，按 Apple HIG 的语义色组织，亮/暗各一套）。
 *
 * 字段名沿用 v2 的 [MpColors]（减少无谓迁移），语义：
 * - bg = 分组背景；surface = 分组卡片 / 输入行 / Tab 栏；surface2/3 = 填充层级；
 * - ink / ink2 / ink3 = 主 / 次 / 三级文本（均已计算对比度，见 DESIGN.md §2）；
 * - accent = 唯一 tint（可交互文本、选中、主按钮）；accentSoft = 选中/推荐浅底；
 * - danger / success = 破坏性 / 成功；snackbar = 轻提示反色面。
 *
 * Android 不是 iOS：不做 Liquid Glass 模糊，功能层只用不透明或轻半透明底色。
 */
@Immutable
data class MpColors(
    /** 分组背景（页面底）。 */
    val bg: Color,
    /** 分组卡片、输入行、Tab 栏。 */
    val surface: Color,
    /** 填充：次级按钮、分段轨道、搜索框、图标底。 */
    val surface2: Color,
    /** 更深的填充 / 禁用底。 */
    val surface3: Color,
    /** 主文本。 */
    val ink: Color,
    /** 次级文本、说明、时间。 */
    val ink2: Color,
    /** 三级文本、占位、chevron。 */
    val ink3: Color,
    /** 分隔线、Tab 上边线。 */
    val border: Color,
    /** 明确边界。 */
    val borderStrong: Color,
    /** tint：可点文本、选中、主按钮。 */
    val accent: Color,
    /** 橙色文本（浅色下与 accent 同值）。 */
    val accentInk: Color,
    /** 橙色浅底（选中/推荐）。 */
    val accentSoft: Color,
    /** 橙色浅底描边。 */
    val accentBorder: Color,
    /** 橙底文字。 */
    val onAccent: Color,
    /** 破坏性文字。 */
    val danger: Color,
    /** 危险浅底。 */
    val dangerSoft: Color,
    /** 成功/在线状态。 */
    val success: Color,
    /** 轻提示底色。 */
    val snackbarBg: Color,
    /** 轻提示文字。 */
    val snackbarInk: Color,
    /** 玻璃面：卡片/弹层/浮动栏的半透明底。 */
    val glassSurface: Color,
    /** 玻璃面加深：输入框、选中段、操作条。 */
    val glassSurfaceStrong: Color,
    /** 玻璃描边（高光边）。 */
    val glassBorder: Color,
    /** 玻璃内高光。 */
    val glassHighlight: Color,
    /** 背景光斑 A/B/C（只用于环境背景）。 */
    val blobA: Color,
    val blobB: Color,
    val blobC: Color,
    val isDark: Boolean,
)

/** 亮色令牌。 */
val LightMpColors = MpColors(
    bg = Color(0xFFF2F2F7),
    surface = Color(0xFFFFFFFF),
    surface2 = Color(0xFFE9E9ED),
    surface3 = Color(0xFFD9D9DE),
    ink = Color(0xFF000000),
    ink2 = Color(0xFF5A5A60),
    ink3 = Color(0xFF6E6E73),
    border = Color(0xFFC6C6C8),
    borderStrong = Color(0xFFAEAEB2),
    accent = Color(0xFFC2410C),
    accentInk = Color(0xFFC2410C),
    accentSoft = Color(0xFFFFF1EC),
    accentBorder = Color(0xFFF0C9B8),
    onAccent = Color(0xFFFFFFFF),
    danger = Color(0xFFC41C1C),
    dangerSoft = Color(0xFFFDECEC),
    success = Color(0xFF128A4A),
    snackbarBg = Color(0xFF1C1C1E),
    snackbarInk = Color(0xFFFFFFFF),
    glassSurface = Color(0xA6FFFFFF),
    glassSurfaceStrong = Color(0xD9FFFFFF),
    glassBorder = Color(0xA6FFFFFF),
    glassHighlight = Color(0xE6FFFFFF),
    blobA = Color(0x1FC2410C),
    blobB = Color(0x1A0A84FF),
    blobC = Color(0x14FF9F0A),
    isDark = false,
)

/** 暗色令牌。 */
val DarkMpColors = MpColors(
    bg = Color(0xFF000000),
    surface = Color(0xFF1C1C1E),
    surface2 = Color(0xFF2C2C2E),
    surface3 = Color(0xFF3A3A3C),
    ink = Color(0xFFFFFFFF),
    ink2 = Color(0xFFAEAEB2),
    ink3 = Color(0xFF8E8E93),
    border = Color(0xFF38383A),
    borderStrong = Color(0xFF48484A),
    accent = Color(0xFFFF8A5C),
    accentInk = Color(0xFFFFB08F),
    accentSoft = Color(0xFF3A2018),
    accentBorder = Color(0xFF5C3224),
    onAccent = Color(0xFF1A0A02),
    danger = Color(0xFFFF453A),
    dangerSoft = Color(0xFF2E1817),
    success = Color(0xFF30D158),
    snackbarBg = Color(0xFFF2F2F7),
    snackbarInk = Color(0xFF000000),
    glassSurface = Color(0xB31C1C1E),
    glassSurfaceStrong = Color(0xD91C1C1E),
    glassBorder = Color(0x33FFFFFF),
    glassHighlight = Color(0x4DFFFFFF),
    blobA = Color(0x40C2410C),
    blobB = Color(0x330A84FF),
    blobC = Color(0x2630D158),
    isDark = true,
)

/** 产品色令牌的 CompositionLocal。 */
val LocalMpColors = staticCompositionLocalOf { LightMpColors }

/** 浅色 Material 配色。 */
val LightScheme = lightColorScheme(
    primary = LightMpColors.accent,
    onPrimary = LightMpColors.onAccent,
    primaryContainer = LightMpColors.accentSoft,
    onPrimaryContainer = LightMpColors.accentInk,
    secondary = LightMpColors.ink2,
    onSecondary = LightMpColors.surface,
    secondaryContainer = LightMpColors.surface2,
    onSecondaryContainer = LightMpColors.ink,
    tertiary = LightMpColors.accentInk,
    onTertiary = LightMpColors.surface,
    tertiaryContainer = LightMpColors.accentSoft,
    onTertiaryContainer = LightMpColors.accentInk,
    background = LightMpColors.bg,
    onBackground = LightMpColors.ink,
    surface = LightMpColors.surface,
    onSurface = LightMpColors.ink,
    surfaceVariant = LightMpColors.surface2,
    onSurfaceVariant = LightMpColors.ink2,
    surfaceTint = LightMpColors.accent,
    inverseSurface = LightMpColors.snackbarBg,
    inverseOnSurface = LightMpColors.snackbarInk,
    inversePrimary = LightMpColors.accent,
    error = LightMpColors.danger,
    onError = LightMpColors.surface,
    errorContainer = LightMpColors.dangerSoft,
    onErrorContainer = LightMpColors.danger,
    outline = LightMpColors.borderStrong,
    outlineVariant = LightMpColors.border,
    scrim = Color(0xFF000000),
    surfaceBright = LightMpColors.surface,
    surfaceDim = LightMpColors.bg,
    surfaceContainerLowest = LightMpColors.surface,
    surfaceContainerLow = LightMpColors.surface,
    surfaceContainer = LightMpColors.surface,
    surfaceContainerHigh = LightMpColors.surface2,
    surfaceContainerHighest = LightMpColors.surface3,
)

/** 深色 Material 配色。 */
val DarkScheme = darkColorScheme(
    primary = DarkMpColors.accent,
    onPrimary = DarkMpColors.onAccent,
    primaryContainer = DarkMpColors.accentSoft,
    onPrimaryContainer = DarkMpColors.accentInk,
    secondary = DarkMpColors.ink2,
    onSecondary = DarkMpColors.surface,
    secondaryContainer = DarkMpColors.surface2,
    onSecondaryContainer = DarkMpColors.ink,
    tertiary = DarkMpColors.accentInk,
    onTertiary = DarkMpColors.surface,
    tertiaryContainer = DarkMpColors.accentSoft,
    onTertiaryContainer = DarkMpColors.accentInk,
    background = DarkMpColors.bg,
    onBackground = DarkMpColors.ink,
    surface = DarkMpColors.surface,
    onSurface = DarkMpColors.ink,
    surfaceVariant = DarkMpColors.surface2,
    onSurfaceVariant = DarkMpColors.ink2,
    surfaceTint = DarkMpColors.accent,
    inverseSurface = DarkMpColors.snackbarBg,
    inverseOnSurface = DarkMpColors.snackbarInk,
    inversePrimary = DarkMpColors.accent,
    error = DarkMpColors.danger,
    onError = DarkMpColors.surface,
    errorContainer = DarkMpColors.dangerSoft,
    onErrorContainer = DarkMpColors.danger,
    outline = DarkMpColors.borderStrong,
    outlineVariant = DarkMpColors.border,
    scrim = Color(0xFF000000),
    surfaceBright = DarkMpColors.surface2,
    surfaceDim = DarkMpColors.bg,
    surfaceContainerLowest = DarkMpColors.surface,
    surfaceContainerLow = DarkMpColors.surface,
    surfaceContainer = DarkMpColors.surface,
    surfaceContainerHigh = DarkMpColors.surface2,
    surfaceContainerHighest = DarkMpColors.surface3,
)
