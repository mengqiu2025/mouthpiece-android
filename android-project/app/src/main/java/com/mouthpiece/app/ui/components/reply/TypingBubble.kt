package com.mouthpiece.app.ui.components.reply

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.mouthpiece.app.ui.theme.MpMotion
import com.mouthpiece.app.ui.theme.MpTheme

/**
 * 打字气泡（DESIGN.md §6.2 加载态）：左对齐灰色气泡（18dp 圆角、12×10 内边距）+ 三个 8dp 灰点。
 *
 * 三个点共用一条 [rememberInfiniteTransition]，只做透明度呼吸（0.35→1），错峰 140ms，
 * 不叠加位移/缩放等重动画，避免加载时的视觉噪声。
 */
@Composable
internal fun TypingBubble(modifier: Modifier = Modifier) {
    val colors = MpTheme.colors
    val transition = rememberInfiniteTransition(label = "typingDots")
    Row(
        modifier = modifier
            .clip(ChatBubbleShape)
            .background(colors.surface2)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(TYPING_DOT_COUNT) { index ->
            val dotAlpha by transition.animateFloat(
                initialValue = 0.35f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(
                        durationMillis = TYPING_DOT_PERIOD_MILLIS,
                        delayMillis = index * TYPING_DOT_STAGGER_MILLIS,
                        easing = MpMotion.Standard,
                    ),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "typingDot$index",
            )
            Box(
                modifier = Modifier
                    .size(TYPING_DOT_SIZE)
                    .alpha(dotAlpha)
                    .background(colors.ink3, CircleShape),
            )
        }
    }
}

private const val TYPING_DOT_COUNT = 3
private const val TYPING_DOT_PERIOD_MILLIS = 600
private const val TYPING_DOT_STAGGER_MILLIS = 140
private val TYPING_DOT_SIZE = 8.dp
