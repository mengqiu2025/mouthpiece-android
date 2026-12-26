package com.mouthpiece.app.ui.components.reply

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.mouthpiece.app.ui.components.base.drawShapeStroke
import com.mouthpiece.app.ui.theme.MpType

/** 对话气泡圆角（v5：24dp，配合大 R 角玻璃）。 */
internal val ChatBubbleShape = RoundedCornerShape(24.dp)

/** 气泡最大宽度：可用宽度的 85%。 */
internal const val CHAT_BUBBLE_MAX_WIDTH_FRACTION = 0.85f

/**
 * 一条消息气泡的本体（Apple Messages 风格 + 液态玻璃高光，DESIGN.md §6.2）。
 *
 * 宽度随内容收缩、最大占可用宽度 85%，24dp 圆角、12×10 内边距、17/22 正文；
 * 气泡上叠一层顶部反光与 1dp 边缘光，让它像一块有厚度的玻璃，而不是纯色圆角矩形。
 * 只画气泡与文字，标签与操作行由 [IncomingBubble] / [ReplyBubble] 自己摆放，
 * 避免两处重复圆角/宽度/内边距数值。
 *
 * @param text 气泡正文（完整展示，不截断）
 * @param fill 气泡底色（对方 `surface2`、候选回复 `accent`）
 * @param contentColor 气泡文字色（对方 `ink`、候选 `onAccent`）
 * @param alignment 气泡在可用宽度内的对齐（对方靠左、候选靠右）
 */
@Composable
internal fun ChatBubble(
    text: String,
    fill: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    alignment: Alignment = Alignment.TopStart,
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .align(alignment)
                .widthIn(max = maxWidth * CHAT_BUBBLE_MAX_WIDTH_FRACTION)
                .clip(ChatBubbleShape)
                .background(fill)
                .drawWithCache {
                    val sheen = Brush.verticalGradient(
                        *arrayOf(
                            0f to Color.White.copy(alpha = 0.16f),
                            0.55f to Color.Transparent,
                        ),
                    )
                    val rim = Brush.linearGradient(
                        *arrayOf(
                            0f to Color.White.copy(alpha = 0.38f),
                            0.5f to Color.White.copy(alpha = 0.06f),
                            1f to Color.White.copy(alpha = 0.10f),
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(size.width, size.height),
                    )
                    onDrawWithContent {
                        // 顶部反光：浅色气泡几乎看不出来，橙色气泡上是明显的玻璃高光。
                        drawRect(brush = sheen)
                        drawContent()
                        drawShapeStroke(shape = ChatBubbleShape, brush = rim, width = 1.dp.toPx())
                    }
                }
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Text(text = text, color = contentColor, style = MpType.body)
        }
    }
}
