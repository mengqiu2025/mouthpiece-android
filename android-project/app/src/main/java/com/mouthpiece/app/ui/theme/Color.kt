package com.mouthpiece.app.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * 语义颜色令牌（DESIGN.md v6「Lens」，按 Apple HIG 的语义色组织，亮/暗各一套）。
 *
 * 字段名沿用 v2/v4 的 [MpColors]，语义：
 * - bg = 分组背景；surface = 不透明实体面（弹窗、Sheet 底）；
 * - ink / ink2 / ink3 = 主 / 次 / 三级文本（均已计算对比度，见 DESIGN.md §2）；
 * - accent = 唯一 tint（可交互文本、选中、主按钮）；accentSoft = 选中/推荐浅底；
 * - glass* = 功能层玻璃材质：veil（半透明面）、rim（高光边）、specular（镜面高光）、
 *   shade（内阴影）、lens（分段/Tab 选中玻璃块）、shadowAmbient/Spot（投影色）；
 * - haloCore / haloBlue / haloMint = v6 环境光场（一团主光 + 两团低强度补光），
 *   只由 [com.mouthpiece.app.ui.components.base.MpAmbientBackground] 使用。
 *
 * v5 与 v4 的差别：背景色斑更饱和、玻璃面更通透，卡片能真实透出环境色；
 * 玻璃只用于功能层（导航、操作条、弹层、卡片），文字与用户内容仍在内容层。
 */
@Immutable
data class MpColors(
    /** 分组背景（页面底）。 */
    val bg: Color,
    /** 不透明实体面（弹窗、Sheet 底）。 */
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
    /** 玻璃高光描边（边缘光）。 */
    val glassBorder: Color,
    /** 玻璃顶部镜面高光。 */
    val glassSpecular: Color,
    /** 玻璃底部内阴影。 */
    val glassShade: Color,
    /** 分段控件 / Tab 栏的选中玻璃块。 */
    val glassLens: Color,
    /** 玻璃投影的颜色（环境光）。 */
    val glassShadowAmbient: Color,
    /** 玻璃投影的颜色（方向光）。 */
    val glassShadowSpot: Color,
    /** Bottom Sheet 容器底（不透明，保证背后文字不干扰阅读）。 */
    val sheetSurface: Color,
    /** 环境主光（橙，落在标题与输入卡之间）。 */
    val haloCore: Color,
    /** 环境补光（蓝，页面左上）。 */
    val haloBlue: Color,
    /** 环境补光（薄荷，导航栏背后）。 */
    val haloMint: Color,
    val isDark: Boolean,
)

/** 亮色令牌。 */
val LightMpColors = MpColors(
    bg = Color(0xFFF2EFF7),
    surface = Color(0xFFFFFFFF),
    surface2 = Color(0xFFE8E7EE),
    surface3 = Color(0xFFD8D7E0),
    ink = Color(0xFF08080B),
    ink2 = Color(0xFF55555D),
    // v8 A7：原 #70707A 对页面底 #F2EFF7 仅 4.31:1；改为 #6C6C76（对底 4.57:1 / 对白卡 5.19:1）。
    ink3 = Color(0xFF6C6C76),
    border = Color(0xFFC7C6D0),
    borderStrong = Color(0xFFAEAEB8),
    accent = Color(0xFFC2410C),
    accentInk = Color(0xFFB23A0B),
    accentSoft = Color(0xFFFFF0E8),
    accentBorder = Color(0xFFF3CDBB),
    onAccent = Color(0xFFFFFFFF),
    danger = Color(0xFFC41C1C),
    dangerSoft = Color(0xFFFCEBEB),
    success = Color(0xFF128A4A),
    snackbarBg = Color(0xFF1C1C1E),
    snackbarInk = Color(0xFFFFFFFF),
    glassSurface = Color(0x1CFFFFFF),
    // v7：磨砂/底栏玻璃 60%（Obsidian 07 的 0.4–0.6 可辨区间）。
    glassSurfaceStrong = Color(0x99FFFFFF),
    glassBorder = Color(0xF2FFFFFF),
    glassSpecular = Color(0xFFFFFFFF),
    glassShade = Color(0x14000000),
    glassLens = Color(0xFAFFFFFF),
    glassShadowAmbient = Color(0x33000000),
    glassShadowSpot = Color(0x4D000000),
    sheetSurface = Color(0xFFF8F6FB),
    // v6：主光更亮、补光更克制，页面大部分留白——动效与玻璃只在一个焦点上发力。
    haloCore = Color(0x7AFF8A45),
    haloBlue = Color(0x3D5B8CFF),
    haloMint = Color(0x332CC9A7),
    isDark = false,
)

/** 暗色令牌。 */
val DarkMpColors = MpColors(
    bg = Color(0xFF040407),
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
    glassSurface = Color(0x22101016),
    glassSurfaceStrong = Color(0x8C121218),
    glassBorder = Color(0x7AFFFFFF),
    glassSpecular = Color(0xFFFFFFFF),
    glassShade = Color(0x4D000000),
    glassLens = Color(0x3DFFFFFF),
    glassShadowAmbient = Color(0x8C000000),
    glassShadowSpot = Color(0xA6000000),
    sheetSurface = Color(0xFF141418),
    haloCore = Color(0x3AFF7A45),
    haloBlue = Color(0x2E4C7DFF),
    haloMint = Color(0x2424C7A8),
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
