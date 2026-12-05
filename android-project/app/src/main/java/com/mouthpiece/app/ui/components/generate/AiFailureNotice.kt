package com.mouthpiece.app.ui.components.generate

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.mouthpiece.app.ui.components.base.MpNotice
import com.mouthpiece.app.ui.components.base.MpNoticeTone

/**
 * AI 失败回退提示：只保留标题，不写原因/自查说明。
 */
@Composable
fun AiFailureNotice(
    modifier: Modifier = Modifier,
) {
    MpNotice(
        icon = Icons.Outlined.Warning,
        title = "AI 调用失败，这次用的是离线模板",
        tone = MpNoticeTone.Warning,
        modifier = modifier,
    )
}
