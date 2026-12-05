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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mouthpiece.app.ui.theme.MpRadius
import com.mouthpiece.app.ui.theme.MpTheme

/**
 * 分组卡片（DESIGN.md v3，iOS Grouped List 风格）。
 *
 * surface 底、10dp 圆角、无边框无阴影，放在分组背景（bg）上；
 * 行间分隔由 [MpHairline] 绘制，左侧缩进 16dp。
 */
@Composable
fun MpCard(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = MpRadius.card,
    padding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MpTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .mpGlass(colors = colors, shape = shape)
            .padding(padding),
        content = content,
    )
}

/** 不带内边距的分组卡片：由行/分隔线自己控制 padding。 */
@Composable
fun MpGroupCard(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = MpRadius.card,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MpTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .mpGlass(colors = colors, shape = shape),
        content = content,
    )
}

/** 1dp 分隔线（分组内行间 / Tab 栏顶部），可指定左侧缩进 16dp。 */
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
            .background(colors.border),
    )
}
