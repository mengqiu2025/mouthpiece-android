package com.mouthpiece.app.ui.components.base

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mouthpiece.app.ui.theme.MpRadius
import com.mouthpiece.app.ui.theme.MpTheme
import com.mouthpiece.app.ui.theme.MpType

/** 提示卡色调。 */
enum class MpNoticeTone {
    Info,
    Warning,
}

/**
 * iOS 浅底 callout（DESIGN.md v3）：橙/红浅底、10dp 圆角、无边框、左侧小图标；
 * 用于意图推荐、AI 回退、隐私说明等。
 */
@Composable
fun MpNotice(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    message: String? = null,
    tone: MpNoticeTone = MpNoticeTone.Info,
) {
    val colors = MpTheme.colors
    val background = if (tone == MpNoticeTone.Warning) colors.dangerSoft else colors.accentSoft
    val foreground = if (tone == MpNoticeTone.Warning) colors.danger else colors.accentInk
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(background, MpRadius.card)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = foreground,
            modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = colors.ink,
                style = MpType.headline.copy(fontSize = 15.sp, lineHeight = 20.sp),
            )
            if (message != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = message,
                    color = colors.ink2,
                    style = MpType.caption,
                )
            }
        }
    }
}
