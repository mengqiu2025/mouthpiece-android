package com.mouthpiece.app.ui.components.reply

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mouthpiece.app.ui.theme.MpTheme
import com.mouthpiece.app.ui.theme.MpType

/**
 * 对方的一句话：左对齐灰色气泡（`surface2`）+ 上方 13sp `ink2` 的「对方」标签。
 *
 * 气泡本体（18dp 圆角、12×10 内边距、最大 85% 宽、17/22 正文）由 [ChatBubble] 绘制；
 * 原话完整展示，不做截断（截断只发生在顶栏副标题里）。
 */
@Composable
fun IncomingBubble(
    text: String,
    modifier: Modifier = Modifier,
) {
    val colors = MpTheme.colors
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.Start,
    ) {
        Text(
            text = "对方",
            color = colors.ink2,
            style = MpType.caption,
        )
        Spacer(modifier = Modifier.height(4.dp))
        ChatBubble(
            text = text,
            fill = colors.surface2,
            contentColor = colors.ink,
            alignment = Alignment.TopStart,
        )
    }
}
