package com.mouthpiece.app.ui.components.reply

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mouthpiece.app.ui.theme.MpTheme
import com.mouthpiece.app.ui.theme.MpType

/**
 * 消息流里的阶段分隔行（DESIGN.md §6.2）：「✦ 为你写了 N 条 ────────」。
 *
 * 左侧 14dp `AutoAwesome`（`accentInk`）+ 13sp `ink2` 说明，右侧 1px `border` 细线补满；
 * 不承担加载进度（加载态用打字气泡 +「正在写 · x/y」）。
 *
 * @param text 左侧说明文案（如「为你写了 3 条」）
 */
@Composable
fun ReplyThreadDivider(
    text: String,
    modifier: Modifier = Modifier,
) {
    val colors = MpTheme.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Outlined.AutoAwesome,
            contentDescription = null,
            tint = colors.accentInk,
            modifier = Modifier.size(14.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = text,
            color = colors.ink2,
            style = MpType.caption,
            maxLines = 1,
        )
        Spacer(modifier = Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(colors.border),
        )
    }
}
