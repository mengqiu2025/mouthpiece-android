package com.mouthpiece.app.ui.components.base

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.mouthpiece.app.ui.theme.MpMotion
import com.mouthpiece.app.ui.theme.MpSize
import com.mouthpiece.app.ui.theme.MpTheme

/**
 * iOS 开关（v6）：51×31 轨道、27dp 白色圆钮、开 = 橙轨道，关 = surface3 轨道；
 * 状态 160ms 过渡，整块 44dp 热区，语义 `Role.Switch`。
 *
 * v6.6：按下时 0.97 缩放（100ms，图层阶段读取），替代 ripple。
 */
@Composable
fun MpSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = MpTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val progress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = MpMotion.fast(MpMotion.FAST),
        label = "mpSwitch",
    )
    // 图层阶段读取缩放值：按压反馈的每一帧不触发组合内重组。
    val scale = animateFloatAsState(
        targetValue = if (pressed && enabled) MpMotion.PRESS_SCALE else 1f,
        animationSpec = MpMotion.fast(MpMotion.PRESS),
        label = "mpSwitchPressScale",
    )
    val trackColor = lerp(colors.surface3, colors.accent, progress)
    val thumbOffset = (2 + 20 * progress).dp

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            }
            .defaultMinSize(minWidth = MpSize.touch, minHeight = MpSize.touch)
            .toggleable(
                value = checked,
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(width = MpSize.switchWidth, height = MpSize.switchHeight)
                .clip(CircleShape)
                .background(trackColor),
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset, y = 2.dp)
                    .shadow(2.dp, CircleShape, clip = false)
                    .size(27.dp)
                    .clip(CircleShape)
                    .background(Color.White),
            )
        }
    }
}
