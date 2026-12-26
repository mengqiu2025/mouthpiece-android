package com.mouthpiece.app.ui.components.base

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import com.mouthpiece.app.ui.theme.MpMotion

/**
 * 原生按压反馈：按下时 0.97 缩放，替代 Material 水波纹。
 *
 * 用于所有按钮、卡片和可点行；保留 Role / 可聚焦与点击语义。
 */
@Composable
fun Modifier.mpPressable(
    enabled: Boolean = true,
    role: Role = Role.Button,
    onClickLabel: String? = null,
    onClick: () -> Unit,
): Modifier {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale = animateFloatAsState(
        targetValue = if (pressed && enabled) MpMotion.PRESS_SCALE else 1f,
        animationSpec = MpMotion.fast(MpMotion.PRESS),
        label = "mpPressScale",
    )
    return this
        .graphicsLayer {
            // v6.5：在图层阶段读取缩放动画，按压反馈的每一帧不再重组调用作用域。
            scaleX = scale.value
            scaleY = scale.value
        }
        .clickable(
            interactionSource = interaction,
            indication = null,
            enabled = enabled,
            role = role,
            onClickLabel = onClickLabel,
            onClick = onClick,
        )
}
