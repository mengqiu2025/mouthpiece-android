package com.mouthpiece.app.ui.components.generate

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mouthpiece.app.model.CommunicationGoal
import com.mouthpiece.app.ui.components.base.MpTag
import com.mouthpiece.app.ui.components.base.MpTagTone
import com.mouthpiece.app.ui.components.base.mpPressable
import com.mouthpiece.app.ui.theme.MpSpace
import com.mouthpiece.app.ui.theme.MpTheme
import com.mouthpiece.app.ui.theme.MpType

/** 水滴滑行 + 格子底色/描边/对勾共用同一条时间曲线，避免“新格子已亮、水滴还在路上”的错位。 */
private val GoalSelectionEasing = CubicBezierEasing(0.32f, 0.02f, 0.18f, 1f)

/**
 * 首页的沟通目的选择（v8 C1 → v8.2 固定网格 + 水滴切换）。
 *
 * - 标题「你希望怎么回应？」与「AI 建议」tag 上下居中；tag 行永远预留固定高度，选中切换不推挤网格。
 * - 6 个目标永远 **3 列 × 2 行**，六个格子等宽等高（48dp 高），切换选中不改变任何格子的位置和尺寸。
 * - 选中用浅橙底 + 橙色边框 + 加粗 + 右上角小对勾；对勾是覆盖层，不参与文字排版，所以 6 个标签的中心始终不动。
 * - 切换任意两个目标时，[GoalLiquidLayer] 画一颗带收腰水丝和断后水滴的“水头”从旧格滑到新格（460ms）；
 *   这是用户指定的水滴 / 藕断丝连效果。系统关闭动画时自动跳到终态。
 * - 360dp + 大字号下目标文字封顶 1.15×（仍比常规大），保证三列固定网格里四字标签完整、不换行。
 */
@Composable
fun GoalChooser(
    goal: CommunicationGoal?,
    isSuggested: Boolean,
    onGoalClick: (CommunicationGoal) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MpTheme.colors
    val goals = CommunicationGoal.entries
    val targetIndex = goals.indexOf(goal)
    val fontScale = LocalDensity.current.fontScale
    // AI 建议 tag 永远占住一个固定行的位置：不显示 tag 时也留白，选中切换不会把网格推上推下。
    val suggestionSlotHeight = maxOf(24.dp, (16f * fontScale + 6f).dp)

    // 记住上一次选中项，用它来生成“从旧格到新格”的水滴过渡。
    var lastTarget by remember { mutableStateOf(targetIndex) }
    var fromIndex by remember { mutableStateOf(-1) }
    var toIndex by remember { mutableStateOf(-1) }
    val liquid = remember { Animatable(0f) }

    LaunchedEffect(targetIndex) {
        val previous = lastTarget
        lastTarget = targetIndex
        if (previous < 0 || targetIndex < 0 || previous == targetIndex) {
            fromIndex = -1
            toIndex = -1
            liquid.snapTo(0f)
            return@LaunchedEffect
        }
        fromIndex = previous
        toIndex = targetIndex
        liquid.snapTo(0f)
        liquid.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = GoalLiquidDurationMs,
                easing = GoalSelectionEasing,
            ),
        )
        fromIndex = -1
        toIndex = -1
        liquid.snapTo(0f)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = MpSpace.screenH),
    ) {
        // 标题和「AI 建议」上下都居中对齐；tag 不浮在右侧，大字号下也不和标题相撞。
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "你希望怎么回应？",
                color = colors.ink,
                style = MpType.headline,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(suggestionSlotHeight),
                contentAlignment = Alignment.Center,
            ) {
                if (goal != null && isSuggested) {
                    MpTag(
                        text = "AI 建议",
                        tone = MpTagTone.Accent,
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(MpSpace.sm))

        Box(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(GoalGridGap)) {
                goals.chunked(GoalGridColumns).forEach { rowGoals ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(GoalGridChipHeight),
                        horizontalArrangement = Arrangement.spacedBy(GoalGridGap),
                    ) {
                        // 始终填满三列；即使未来目标数不是 3 的倍数，也不会改变已有格子的宽度。
                        repeat(GoalGridColumns) { column ->
                            val item = rowGoals.getOrNull(column)
                            if (item != null) {
                                GoalChip(
                                    label = item.label,
                                    isSelected = item == goal,
                                    onClick = { onGoalClick(item) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                )
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
            GoalLiquidLayer(
                fromIndex = fromIndex,
                toIndex = toIndex,
                progress = { liquid.value },
                modifier = Modifier.matchParentSize(),
            )
        }
    }
}

@Composable
private fun GoalChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MpTheme.colors
    val shape = RoundedCornerShape(16.dp)
    val background by animateColorAsState(
        targetValue = if (isSelected) colors.accentSoft else colors.surface.copy(alpha = 0.58f),
        animationSpec = tween(durationMillis = GoalLiquidDurationMs, easing = GoalSelectionEasing),
        label = "goalChipBackground",
    )
    val outline by animateColorAsState(
        targetValue = if (isSelected) colors.accentBorder else colors.border.copy(alpha = 0.55f),
        animationSpec = tween(durationMillis = GoalLiquidDurationMs, easing = GoalSelectionEasing),
        label = "goalChipOutline",
    )
    val contentColor by animateColorAsState(
        targetValue = if (isSelected) colors.accentInk else colors.ink,
        animationSpec = tween(durationMillis = GoalLiquidDurationMs, easing = GoalSelectionEasing),
        label = "goalChipContent",
    )
    val checkAlpha by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = tween(durationMillis = GoalLiquidDurationMs, easing = GoalSelectionEasing),
        label = "goalChipCheck",
    )

    // 三个固定列里的四字标签需要在大字号下仍保持一行；只在目标格内封顶，其他页面继续跟随系统字号。
    val fontScale = LocalDensity.current.fontScale
    val visualScale = minOf(fontScale, 1.15f)
    val labelSize = (MpType.lead.fontSize.value * visualScale / fontScale).sp
    val labelLineHeight = (MpType.lead.lineHeight.value * visualScale / fontScale).sp

    Box(
        modifier = modifier
            .clip(shape)
            .background(background, shape)
            .border(1.dp, outline, shape)
            .mpPressable(
                role = Role.RadioButton,
                onClickLabel = label,
                onClick = onClick,
            )
            .semantics { selected = isSelected },
        contentAlignment = Alignment.Center,
    ) {
        // 没有常驻的勾位：文字时刻居中，不会因为选中 / 取消而左右挪动。
        Text(
            text = label,
            color = contentColor,
            style = MpType.lead.copy(
                fontSize = labelSize,
                lineHeight = labelLineHeight,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 6.dp),
        )
        // 右上角对勾是覆盖层，不占排版宽度，也不改变其他格子的位置。
        if (checkAlpha > 0.001f) {
            Icon(
                imageVector = Icons.Outlined.Check,
                contentDescription = null,
                tint = contentColor.copy(alpha = checkAlpha),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 4.dp, end = 6.dp)
                    .size(12.dp),
            )
        }
    }
}
