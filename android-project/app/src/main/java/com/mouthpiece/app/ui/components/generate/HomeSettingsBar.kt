package com.mouthpiece.app.ui.components.generate

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mouthpiece.app.ui.components.base.MpGlassKind
import com.mouthpiece.app.ui.components.base.MpGlassPanel
import com.mouthpiece.app.ui.theme.MpMotion
import com.mouthpiece.app.ui.theme.MpRadius
import com.mouthpiece.app.ui.theme.MpSpace
import com.mouthpiece.app.ui.theme.MpTheme
import com.mouthpiece.app.ui.theme.MpType

/**
 * 首页设置条（v8，B1）：把 v7 的五个平级 Tone chip 收成两个入口。
 *
 * - **[styleSummary]**：显示真实的已选风格摘要（如「职场得体 +2」），点开风格 Sheet；
 * - **[moreSummary]**：显示当前强度值（如「刚刚好」），点开更多设置，里面还有
 *   强度 / 联系人 / 补充要求；
 * - 视觉沿用 v7：一块清玻璃、两个 ≥48dp 可点区域，按下 120–160ms 浮出高光 + 细边并缩到 0.97，
 *   静止透明（按住才显形）。不再让用户面对五个看起来像状态展示的平级控件。
 */
@Composable
fun HomeSettingsBar(
    styleSummary: String,
    moreSummary: String,
    onStyleClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    MpGlassPanel(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = MpSpace.screenH),
        shape = MpRadius.segmentTrack,
        kind = MpGlassKind.Clear,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(MpSpace.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SettingEntry(
                title = "风格",
                value = styleSummary,
                onClickLabel = "选择回复风格",
                onClick = onStyleClick,
                modifier = Modifier.weight(1.2f),
            )
            SettingEntry(
                title = "更多",
                value = moreSummary,
                onClickLabel = "更多设置",
                onClick = onMoreClick,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun SettingEntry(
    title: String,
    value: String,
    onClickLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MpTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val reveal by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = MpMotion.fast(),
        label = "homeSettingReveal",
    )
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = MpMotion.fast(MpMotion.PRESS),
        label = "homeSettingPress",
    )
    val corner = 16.dp

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(MpRadius.segmentLens)
            .drawBehind {
                if (reveal > 0.001f) {
                    val radius = CornerRadius(corner.toPx(), corner.toPx())
                    drawRoundRect(
                        color = colors.glassSpecular.copy(alpha = 0.30f * reveal),
                        cornerRadius = radius,
                    )
                    drawRoundRect(
                        color = colors.glassBorder.copy(alpha = 0.65f * reveal),
                        cornerRadius = radius,
                        style = Stroke(width = 1.dp.toPx()),
                    )
                }
            }
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClickLabel = onClickLabel,
                onClick = onClick,
            )
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = title,
                color = colors.ink2,
                style = MpType.label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            Text(
                text = value,
                color = colors.ink,
                style = MpType.meta.copy(
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}
