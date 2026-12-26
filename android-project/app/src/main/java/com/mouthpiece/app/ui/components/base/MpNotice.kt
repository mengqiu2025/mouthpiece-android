package com.mouthpiece.app.ui.components.base

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mouthpiece.app.ui.theme.MpMotion
import com.mouthpiece.app.ui.theme.MpRadius
import com.mouthpiece.app.ui.theme.MpTheme
import com.mouthpiece.app.ui.theme.MpType

/** 提示卡色调。 */
enum class MpNoticeTone {
    Info,
    Warning,
}

/**
 * 提示胶囊（v6「Lens」）：胶囊形磨砂玻璃 + 语义染色（info 橙 / warning 红）。
 *
 * - 玻璃材质由 [MpGlassPanel] 提供（折射 / 镜面 / 边缘光），不再使用 v3 的纯色 callout；
 * - tone 变化时染色与前景色用 160ms 过渡；
 * - 文字仍落在 `ink` 内容层，warning/info 只通过图标与染色区分，可读性不依赖颜色。
 */
@Composable
fun MpNotice(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    tone: MpNoticeTone = MpNoticeTone.Info,
) {
    val colors = MpTheme.colors
    val warning = tone == MpNoticeTone.Warning
    val tint by animateColorAsState(
        targetValue = if (warning) {
            colors.danger.copy(alpha = 0.18f)
        } else {
            colors.accent.copy(alpha = 0.14f)
        },
        animationSpec = MpMotion.fast(),
        label = "noticeTint",
    )
    val foreground by animateColorAsState(
        targetValue = if (warning) colors.danger else colors.accentInk,
        animationSpec = MpMotion.fast(),
        label = "noticeForeground",
    )
    MpGlassPanel(
        modifier = modifier.fillMaxWidth(),
        shape = MpRadius.pill,
        kind = MpGlassKind.Frosted,
        tint = tint,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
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
            }
        }
    }
}
