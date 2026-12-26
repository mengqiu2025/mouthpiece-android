package com.mouthpiece.app.ui.components.base

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mouthpiece.app.ui.theme.MpRadius
import com.mouthpiece.app.ui.theme.MpTheme

/** 不带内边距的分组卡片：由行/分隔线自己控制 padding。 */
@Composable
fun MpGroupCard(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = MpRadius.field,
    kind: MpGlassKind = MpGlassKind.Reading,
    focus: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MpTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .mpGlass(
                colors = colors,
                shape = shape,
                strong = kind != MpGlassKind.Clear,
                focus = focus,
            ),
        content = content,
    )
}

/**
 * 1dp 分隔线（分组内行间 / Tab 栏顶部），可指定左侧缩进 16dp。
 *
 * v6：分隔线用玻璃边缘光的低透明度版本，而不是实色灰线——
 * 在折射玻璃上，实色灰线会显得像贴纸上的笔画，半透明白线才像两块玻璃之间的接缝。
 */
@Composable
fun MpHairline(
    modifier: Modifier = Modifier,
    startPadding: Dp = 0.dp,
) {
    val colors = MpTheme.colors
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = startPadding)
            .height(1.dp)
            .background(colors.glassBorder.copy(alpha = if (colors.isDark) 0.10f else 0.55f)),
    )
}
