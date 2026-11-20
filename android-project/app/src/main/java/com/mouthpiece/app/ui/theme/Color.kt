package com.mouthpiece.app.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * 配色定义。
 *
 * 数值取自反编译的 `ThemeKt.java`（`lightColorScheme` / `darkColorScheme` 的实参），
 * 已按 ARGB 还原为十六进制；未显式传入的槽位沿用 Material 3 默认值。
 */

/** 品牌主色（与启动图标背景一致）。 */
val BrandPurple = Color(0xFF5B3BE0)

/** 品牌深色。 */
val BrandPurpleDeep = Color(0xFF33209B)

/** 品牌浅色。 */
val BrandPurpleLight = Color(0xFF8B6BFF)

/** 亮色配色方案。 */
val LightScheme = lightColorScheme(
    primary = Color(0xFF5B3BE0),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE7E1FF),
    onPrimaryContainer = Color(0xFF1B0A5E),
    secondary = Color(0xFFFF6B57),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFE1DB),
    onSecondaryContainer = Color(0xFF3F0E05),
    background = Color(0xFFF7F6FB),
    onBackground = Color(0xFF17171F),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF17171F),
    surfaceVariant = Color(0xFFEFEDF7),
    onSurfaceVariant = Color(0xFF5A5A6E),
    error = Color(0xFFBA1A1A),
    outline = Color(0xFFD6D3E4),
)

/** 暗色配色方案。 */
val DarkScheme = darkColorScheme(
    primary = Color(0xFFB9A6FF),
    onPrimary = Color(0xFF23107A),
    primaryContainer = Color(0xFF3B2AA8),
    onPrimaryContainer = Color(0xFFE7E1FF),
    secondary = Color(0xFFFF9C8C),
    onSecondary = Color(0xFF4A1108),
    secondaryContainer = Color(0xFF6B2416),
    onSecondaryContainer = Color(0xFFFFE1DB),
    background = Color(0xFF101014),
    onBackground = Color(0xFFECEBF2),
    surface = Color(0xFF191922),
    onSurface = Color(0xFFECEBF2),
    surfaceVariant = Color(0xFF262633),
    onSurfaceVariant = Color(0xFFB6B4C6),
    error = Color(0xFFFFB4AB),
    outline = Color(0xFF3D3C4C),
)
