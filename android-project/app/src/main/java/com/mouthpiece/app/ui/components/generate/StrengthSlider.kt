package com.mouthpiece.app.ui.components.generate

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mouthpiece.app.ui.theme.MpMotion
import com.mouthpiece.app.ui.theme.MpTheme
import com.mouthpiece.app.ui.theme.MpType
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** 表达强度 1–5 的档位文案（顺序固定，沿用旧版文案）。 */
val StrengthLabels: List<String> = listOf("很含蓄", "偏含蓄", "刚刚好", "偏直接", "很直接")

/**
 * 强度滑杆（v6，笔记 06 的「亮度滑块：按住才看得出是玻璃」）。
 *
 * 静置时是一根细玻璃条 + 一粒白色小胶囊；
 * **按住 / 拖动时**玻璃条变透明，底下那条橙线露出来，橙线在胶囊边沿拐一下（折射），
 * 松手后玻璃条恢复、胶囊停在刚选的位置——玻璃质感是靠「按住时露出的底层」建立的。
 *
 * - 44dp 触摸高度，点按与横向拖动都直接落到 5 档；
 * - 通过 `ProgressBarRangeInfo` 暴露「5 档中的第 n 档」，TalkBack 可读可调；
 * - 档位切换用弹簧过渡，拖动时实时跟随。
 */
@Composable
fun StrengthSlider(
    strength: Int,
    onStrengthChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MpTheme.colors
    val safeStrength = strength.coerceIn(1, 5)
    val valueLabel = StrengthLabels[safeStrength - 1]
    val fraction = (safeStrength - 1) / 4f
    val animatedFraction by animateFloatAsState(
        targetValue = fraction,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 700f),
        label = "strengthFraction",
    )
    // 按住状态：玻璃条变透、橙线露出、胶囊撑宽。
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val reveal by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = MpMotion.fast(),
        label = "strengthReveal",
    )
    // 注意：峰值固定为 1.16，不能写成 `1f + 0.16f * reveal` —— 那会让动画目标依赖自身输出，
    // 每帧都推高目标、永远停不下来，等于持续重组整个首页（v6.1 实测的帧率问题）。
    val thumbStretch by animateFloatAsState(
        targetValue = if (pressed) 1.16f else 1f,
        animationSpec = MpMotion.fast(),
        label = "strengthThumb",
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .pointerInput(Unit) {
                    coroutineScope {
                        val emitterScope = this
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            // 发送 PressInteraction，让按住态（玻璃变透 / 拇指拉伸）生效。
                            val press = PressInteraction.Press(down.position)
                            emitterScope.launch { interaction.emit(press) }
                            var cancelled = false
                            try {
                                val dragStart = awaitHorizontalTouchSlopOrCancellation(down.id) { change, _ ->
                                    change.consume()
                                }
                                if (dragStart != null) {
                                    onStrengthChange(indexAt(dragStart.position.x, size.width.toFloat()))
                                    val completed = horizontalDrag(dragStart.id) { change ->
                                        change.consume()
                                        onStrengthChange(indexAt(change.position.x, size.width.toFloat()))
                                    }
                                    cancelled = !completed
                                } else {
                                    // 未形成横向拖动：若指针未被取消地抬起，则按抬手位置落档（等同原 detectTapGestures）。
                                    val up = currentEvent.changes.firstOrNull { it.id == down.id }
                                    if (up != null && !up.pressed && !up.isConsumed) {
                                        onStrengthChange(indexAt(up.position.x, size.width.toFloat()))
                                    }
                                }
                            } finally {
                                emitterScope.launch {
                                    interaction.emit(
                                        if (cancelled) {
                                            PressInteraction.Cancel(press)
                                        } else {
                                            PressInteraction.Release(press)
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
                .semantics {
                    contentDescription = "表达强度"
                    stateDescription = valueLabel
                    progressBarRangeInfo = ProgressBarRangeInfo(
                        current = safeStrength.toFloat(),
                        range = 1f..5f,
                        steps = 3,
                    )
                    setProgress { target ->
                        onStrengthChange(target.roundToInt().coerceIn(1, 5))
                        true
                    }
                },
        ) {
            val railHeight = 6.dp.toPx()
            val thumbRadius = 13.dp.toPx()
            val startX = thumbRadius
            val endX = size.width - thumbRadius
            val centerY = size.height / 2f
            val corner = railHeight / 2f
            if (endX <= startX) return@Canvas

            val activeEnd = startX + (endX - startX) * animatedFraction
            val railTop = centerY - corner

            // 1. 底层：橙线（按住时露出来）。它比玻璃条短一点，两端正好藏在圆角里。
            drawRoundRect(
                color = colors.accent.copy(alpha = 0.9f),
                topLeft = Offset(startX + 2.dp.toPx(), railTop + 1.dp.toPx()),
                size = Size((activeEnd - startX).coerceAtLeast(railHeight), railHeight - 2.dp.toPx()),
                cornerRadius = CornerRadius(corner, corner),
            )
            // 未选段的底线（浅）——露出来时能看出「还有多长没走」。
            drawRoundRect(
                color = colors.ink3.copy(alpha = 0.20f),
                topLeft = Offset(startX + 2.dp.toPx(), railTop + 2.dp.toPx()),
                size = Size(
                    (endX - startX - 4.dp.toPx()).coerceAtLeast(0f),
                    2.dp.toPx(),
                ),
                cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx()),
            )

            // 2. 玻璃条：静置时是磨砂白条；按住时透明度下降，橙线透出来。
            val glassAlpha = (if (colors.isDark) 0.34f else 0.72f) * (1f - 0.72f * reveal)
            drawRoundRect(
                brush = Brush.verticalGradient(
                    *arrayOf(
                        0f to Color.White.copy(alpha = glassAlpha + 0.12f),
                        0.5f to Color.White.copy(alpha = glassAlpha),
                        1f to Color.White.copy(alpha = glassAlpha * 0.78f),
                    ),
                ),
                topLeft = Offset(startX, railTop),
                size = Size(endX - startX, railHeight),
                cornerRadius = CornerRadius(corner, corner),
            )
            // 玻璃条的上缘高光：一条 1dp 的亮线，按住时仍在（它才是「玻璃」）
            drawLine(
                color = Color.White.copy(alpha = 0.55f + 0.25f * reveal),
                start = Offset(startX + corner, railTop + 0.5.dp.toPx()),
                end = Offset(endX - corner, railTop + 0.5.dp.toPx()),
                strokeWidth = 1.dp.toPx(),
            )

            // 3. 5 个刻度点：落在玻璃条上，按住的档位用白点标出。
            repeat(5) { index ->
                val x = startX + (endX - startX) * (index / 4f)
                val active = index <= safeStrength - 1
                drawCircle(
                    color = when {
                        index == safeStrength - 1 -> Color.White.copy(alpha = 0.95f)
                        active -> colors.accent.copy(alpha = 0.55f + 0.35f * reveal)
                        else -> colors.ink3.copy(alpha = 0.35f)
                    },
                    radius = if (index == safeStrength - 1) 2.5.dp.toPx() else 1.5.dp.toPx(),
                    center = Offset(x, centerY),
                )
            }

            // 4. 圆钮：静置一粒白色小胶囊，按住时横向撑开（笔记 06 的亮度滑块）。
            val thumbX = startX + (endX - startX) * animatedFraction
            val thumbW = thumbRadius * 2f * thumbStretch
            val thumbH = thumbRadius * 2f
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.14f),
                topLeft = Offset(thumbX - thumbW / 2f, centerY - thumbH / 2f + 1.dp.toPx()),
                size = Size(thumbW, thumbH),
                cornerRadius = CornerRadius(thumbH / 2f, thumbH / 2f),
            )
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(thumbX - thumbW / 2f, centerY - thumbH / 2f),
                size = Size(thumbW, thumbH),
                cornerRadius = CornerRadius(thumbH / 2f, thumbH / 2f),
            )
            // 圆钮上的镜面高光：与整页「左上来光」同向。
            drawLine(
                color = Color.White.copy(alpha = 1f),
                start = Offset(thumbX - thumbW * 0.22f, centerY - thumbH * 0.30f),
                end = Offset(thumbX + thumbW * 0.22f, centerY - thumbH * 0.30f),
                strokeWidth = 1.5.dp.toPx(),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "更含蓄",
                color = colors.ink3,
                style = MpType.caption,
                textAlign = TextAlign.Start,
            )
            Text(
                text = "更直接",
                color = colors.ink3,
                style = MpType.caption,
                textAlign = TextAlign.End,
            )
        }
    }
}

/** 把横向坐标映射为五个刻度（以轨道两端 13dp 内缩为基准）。 */
private fun androidx.compose.ui.input.pointer.PointerInputScope.indexAt(
    x: Float,
    width: Float,
): Int {
    val inset = 13.dp.toPx()
    val start = inset
    val end = width - inset
    if (end <= start) return 1
    val fraction = ((x - start) / (end - start)).coerceIn(0f, 1f)
    return (fraction * 4f).roundToInt() + 1
}
