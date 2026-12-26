package com.mouthpiece.app.ui.components.base

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.mouthpiece.app.ui.state.NavStartupWindow
import com.mouthpiece.app.ui.theme.MpMotion
import com.mouthpiece.app.ui.theme.MpRadius
import com.mouthpiece.app.ui.theme.MpSize
import com.mouthpiece.app.ui.theme.MpTheme
import com.mouthpiece.app.ui.theme.MpType

/**
 * 分段控件（v6「Lens」）：玻璃轨道 + **弹簧滑动的选中镜片**。
 *
 * 与 v5 的差别只在运动，与导航栏同一套透镜模型：
 * 选中块滑过去的路上，被经过的那一项文字会放大一下再复原；
 * 静置时只有选中项高亮，其余项保持安静。
 *
 * v6.6：
 * - 选中项的文字颜色 / 字重通过 [Crossfade] 交叉过渡（约 160ms，启动窗口内为 0）；
 * - 视觉轨道保持 40dp，可点击层放大到 44dp（横向与镜片对齐）；
 * - 镜片位置与扫光放大仍只在图层 / 放置阶段读取（snapshotFlow + offset{} + lensSweepScale）。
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
    val inset = LensTrackInset

    BoxWithConstraints(
        modifier = modifier.heightIn(min = MpSize.touch),
        contentAlignment = Alignment.Center,
    ) {
        val segmentWidth = (maxWidth - inset * 2) / options.size
        val safeIndex = selectedIndex.coerceIn(0, options.lastIndex)
        // 与导航栏一致：记住上一个选中项，镜片扫过的项会被放大。
        // v6.2：冷启动窗口内不做弹簧动画（那会在首帧附近叠加一次变形动画）——
        // 直接到位，窗口过后恢复弹簧滑动。
        var previousIndex by remember { mutableStateOf(safeIndex) }
        LaunchedEffect(safeIndex) { previousIndex = safeIndex }
        val sweep = rememberLensSweep(from = previousIndex, target = safeIndex)
        val targetOffset = inset + segmentWidth * safeIndex
        // v6.2/v6.5：启动窗口内直接到位（tween(0)），窗口后恢复正常弹簧。
        // 窗口标志是普通字段：只在真正因选中项变化重组时读取，窗口翻转本身不重组。
        val snap = NavStartupWindow.isActive()
        val indicatorState = animateDpAsState(
            targetValue = targetOffset,
            animationSpec = if (snap) {
                tween(durationMillis = 0)
            } else {
                spring(
                    dampingRatio = MpMotion.LENS_DAMPING,
                    stiffness = Spring.StiffnessMedium,
                )
            },
            label = "segmentedIndicator",
        )
        val latestSegmentWidth = rememberUpdatedState(segmentWidth)
        // 只把动画值写进 LensSweep（图层阶段读取），整个弹簧过程不触发重组。
        LaunchedEffect(sweep) {
            snapshotFlow { indicatorState.value to latestSegmentWidth.value }.collect { (offset, width) ->
                sweep.update(
                    positionPx = (offset - inset).value,
                    itemWidthPx = width.value,
                )
            }
        }

        // 视觉轨道：40dp 高，居中；不承担点击。
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(trackHeight)
                .mpGlass(colors = colors, shape = MpRadius.segmentTrack, strong = false),
        ) {
            // 滑动选中镜片（在文字下方）：实底玻璃 + 顶部高光 + 细边缘光。
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = indicatorState.value.roundToPx(),
                            y = inset.roundToPx(),
                        )
                    }
                    .width(segmentWidth)
                    .height(trackHeight - inset * 2)
                    .padding(horizontal = 1.dp),
            ) {
                MpGlassLens(
                    modifier = Modifier.fillMaxSize(),
                    shape = MpRadius.segmentLens,
                )
            }
        }

        // 可点层：44dp 高（视觉轨道仍 40dp），左右 inset 与镜片对齐，保证每项命中区 ≥44dp。
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(MpSize.touch)
                .padding(horizontal = inset),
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
                    SegmentedLabel(
                        label = label,
                        selected = index == safeIndex,
                        sweep = sweep,
                        index = index,
                    )
                }
            }
        }
    }
}

/**
 * 单个分段项的标签：选中 / 未选两态用 [Crossfade] 交叉过渡（颜色 + 字重一起过渡）。
 * 扫光放大仍走 [lensSweepScale] 图层读取，不触发逐帧重组。
 */
@Composable
private fun SegmentedLabel(
    label: String,
    selected: Boolean,
    sweep: LensSweep,
    index: Int,
) {
    val colors = MpTheme.colors
    val snap = NavStartupWindow.isActive()
    Crossfade(
        targetState = selected,
        animationSpec = MpMotion.fast<Float>(durationMillis = if (snap) 0 else MpMotion.FAST),
        label = "segmentedLabel",
        modifier = Modifier.lensSweepScale(
            sweep = sweep,
            index = index,
            peakScale = 1.16f,
        ),
    ) { isSelected ->
        Text(
            text = label,
            color = if (isSelected) colors.ink else colors.ink2,
            style = MpType.meta.copy(
                fontWeight = if (isSelected) {
                    FontWeight.SemiBold
                } else {
                    FontWeight.Medium
                },
            ),
            maxLines = 1,
        )
    }
}
