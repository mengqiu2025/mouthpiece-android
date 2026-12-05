package com.mouthpiece.app.ui.components.generate

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mouthpiece.app.ui.theme.MpTheme
import com.mouthpiece.app.ui.theme.MpType
import kotlin.math.roundToInt

/** 表达强度 1–5 的档位文案（顺序固定，沿用旧版文案）。 */
val StrengthLabels: List<String> = listOf("很含蓄", "偏含蓄", "刚刚好", "偏直接", "很直接")

/**
 * iOS 风格 5 档滑杆（DESIGN.md v3 §5 `MpSlider`）。
 *
 * - 4dp 轨道：未选 `surface2`、已选 `accent`；5 个 3dp 刻度点；
 * - 28dp 白色圆钮 + 1dp 偏移的轻阴影（不用渐变/模糊）；
 * - 44dp 触摸高度，支持点按与横向拖动；
 * - 通过 `ProgressBarRangeInfo` 暴露“5 档中的第 n 档”，TalkBack 可读可调。
 *
 * 轨道两端各留 14dp（圆钮半径），圆钮不会被裁切，点击映射也用同一内缩。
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
    // 档位切换做弹簧过渡：点击/拖动到下一档时轨道与圆钮平滑滑过去，不瞬变。
    val animatedFraction by animateFloatAsState(
        targetValue = fraction,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 700f),
        label = "strengthFraction",
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        onStrengthChange(indexAt(offset.x, size.width.toFloat()))
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        onStrengthChange(indexAt(change.position.x, size.width.toFloat()))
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
            val railHeight = 4.dp.toPx()
            val thumbRadius = 14.dp.toPx()
            val startX = thumbRadius
            val endX = size.width - thumbRadius
            val centerY = size.height / 2f
            val corner = railHeight / 2f

            if (endX > startX) {
                // 未选轨道
                drawRoundRect(
                    color = colors.surface2,
                    topLeft = Offset(startX, centerY - corner),
                    size = Size(endX - startX, railHeight),
                    cornerRadius = CornerRadius(corner, corner),
                )
                // 已选轨道
                val activeEnd = startX + (endX - startX) * animatedFraction
                if (activeEnd > startX) {
                    drawRoundRect(
                        color = colors.accent,
                        topLeft = Offset(startX, centerY - corner),
                        size = Size(activeEnd - startX, railHeight),
                        cornerRadius = CornerRadius(corner, corner),
                    )
                }
                // 5 个刻度：已选段用反色点，未选段用 ink3 半透明点
                repeat(5) { index ->
                    val x = startX + (endX - startX) * (index / 4f)
                    val active = index <= safeStrength - 1
                    drawCircle(
                        color = if (active) {
                            colors.onAccent.copy(alpha = 0.85f)
                        } else {
                            colors.ink3.copy(alpha = 0.45f)
                        },
                        radius = 1.5.dp.toPx(),
                        center = Offset(x, centerY),
                    )
                }
                // 28dp 白色圆钮 + 轻阴影
                val thumbX = startX + (endX - startX) * animatedFraction
                drawCircle(
                    color = Color.Black.copy(alpha = 0.12f),
                    radius = thumbRadius + 1.dp.toPx(),
                    center = Offset(thumbX, centerY + 1.dp.toPx()),
                )
                drawCircle(
                    color = Color.White,
                    radius = thumbRadius,
                    center = Offset(thumbX, centerY),
                )
            }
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

/** 把横向坐标映射为五个刻度（以轨道两端 14dp 内缩为基准）。 */
private fun PointerInputScope.indexAt(x: Float, width: Float): Int {
    val inset = 14.dp.toPx()
    val start = inset
    val end = width - inset
    if (end <= start) return 1
    val fraction = ((x - start) / (end - start)).coerceIn(0f, 1f)
    return (fraction * 4f).roundToInt() + 1
}
