package com.mouthpiece.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable

/**
 * 应用主题（见 DESIGN.md §2）。
 *
 * - 跟随系统亮暗，不提供 App 内切换；
 * - 不启用 Material You 动态取色：橙 + 墨的中性画布是产品视觉契约；
 * - 产品令牌通过 [LocalMpColors] 下发，Material 槽位由 [LightScheme] / [DarkScheme] 映射。
 */
@Composable
fun MouthpieceTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) DarkMpColors else LightMpColors
    // v6.1：主题色表是“进程级常量”，重复 provide 同一实例会被 Compose 直接跳过。
    CompositionLocalProvider(LocalMpColors provides colors) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkScheme else LightScheme,
            typography = MouthpieceTypography,
            shapes = MpShapes,
            content = content,
        )
    }
}

/** 主题访问入口：`MpTheme.colors.surface`、`MpTheme.colors.accent` 等。 */
object MpTheme {
    val colors: MpColors
        @Composable
        @ReadOnlyComposable
        get() = LocalMpColors.current
}
