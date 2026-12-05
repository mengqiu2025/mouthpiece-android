package com.mouthpiece.app.ui.components.reply

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.mouthpiece.app.ui.components.base.MpNotice
import com.mouthpiece.app.ui.components.base.MpNoticeTone
import com.mouthpiece.app.ui.components.base.MpTextButton

/**
 * AI 调用失败回退提示：只保留标题与「重试」动作，不写原因/自查说明。
 */
@Composable
fun ReplyFallbackNotice(
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        MpNotice(
            icon = Icons.Outlined.ErrorOutline,
            title = "AI 调用失败，这次用的是离线模板",
            tone = MpNoticeTone.Warning,
        )
        if (onRetry != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                MpTextButton(text = "重试", onClick = onRetry)
            }
        }
    }
}
