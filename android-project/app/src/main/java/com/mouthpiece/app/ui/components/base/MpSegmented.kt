package com.mouthpiece.app.ui.components.base

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.mouthpiece.app.ui.theme.MpSize
import com.mouthpiece.app.ui.theme.MpTheme
import com.mouthpiece.app.ui.theme.MpType

/**
 * 分段控件（v4.1）：大圆角玻璃轨道 + **滑动选中块**。
 *
 * 选中块通过 `animateDpAsState` 在档位之间做弹簧过渡，场景切换/筛选切换不再瞬变；
 * 选中块为纯色实底、无边框无阴影（避免浅色主题下出现白色色差横条）。
 */
@Composable
fun MpSegmented(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (options.isEmpty()) return
    val colors = MpTheme.colors
    val trackHeight = MpSize.segmented
    val inset = 3.dp
    val indicatorColor = if (colors.isDark) colors.surface3 else Color.White

    BoxWithConstraints(
        modifier = modifier.heightIn(min = MpSize.touch),
        contentAlignment = Alignment.Center,
    ) {
        val segmentWidth = (maxWidth - inset * 2) / options.size
        val safeIndex = selectedIndex.coerceIn(0, options.lastIndex)
        val indicatorOffset by animateDpAsState(
            targetValue = inset + segmentWidth * safeIndex,
            animationSpec = spring(
                dampingRatio = 0.85f,
                stiffness = Spring.StiffnessMedium,
            ),
            label = "segmentedIndicator",
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(trackHeight)
                .mpGlass(colors = colors, shape = RoundedCornerShape(20.dp), strong = false),
        ) {
            // 滑动选中块（在文字下方）
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = indicatorOffset.roundToPx(),
                            y = inset.roundToPx(),
                        )
                    }
                    .width(segmentWidth)
                    .height(trackHeight - inset * 2)
                    .background(indicatorColor, RoundedCornerShape(16.dp)),
            )
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(inset),
            ) {
                options.forEachIndexed { index, label ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .mpPressable(
                                onClickLabel = label,
                                onClick = { onSelect(index) },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            color = if (index == safeIndex) colors.ink else colors.ink2,
                            style = MpType.meta.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
