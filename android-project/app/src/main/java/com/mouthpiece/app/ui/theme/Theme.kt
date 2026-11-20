package com.mouthpiece.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

/**
 * 应用主题。
 *
 * 忠实还原自 `source/com/mouthpiece/app/ui/theme/ThemeKt.java`：
 * - [darkTheme] 默认跟随系统；
 * - [dynamicColor] 默认 **false**（原项目没有开启 Material You）；
 * - 开启后在 API 31+ 用动态取色，低版本自动回退固定方案。
 */
@Composable
fun MouthpieceTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkScheme
        else -> LightScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = MouthpieceTypography,
        content = content,
    )
}
