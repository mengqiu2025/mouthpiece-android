package com.mouthpiece.app.ui.components.base

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mouthpiece.app.ui.theme.MpRadius
import com.mouthpiece.app.ui.theme.MpTheme
import com.mouthpiece.app.ui.theme.MpType

/** 小标签色调。 */
enum class MpTagTone {
    Neutral,
    Accent,
    Recommend,
    Danger,
}

/**
 * 小徽章：6dp 圆角、常规字号下 24dp 高、12sp；橙底一律深字，不用白字压橙。
 * v8.2：高度改为最小 24dp，并加 3dp 纵向内边距，大字号下随文字长高而不裁切。
 */
@Composable
fun MpTag(
    text: String,
    modifier: Modifier = Modifier,
    tone: MpTagTone = MpTagTone.Neutral,
) {
    val colors = MpTheme.colors
    val (background, foreground) = when (tone) {
        MpTagTone.Neutral -> colors.surface2 to colors.ink2
        MpTagTone.Accent -> colors.accentSoft to colors.accentInk
        MpTagTone.Recommend -> colors.accentSoft to colors.accentInk
        MpTagTone.Danger -> colors.dangerSoft to colors.danger
    }
    Box(
        modifier = modifier
            .heightIn(min = 24.dp)
            .background(background, MpRadius.tag)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = foreground,
            style = MpType.label.copy(fontSize = 12.sp, lineHeight = 16.sp),
            maxLines = 1,
        )
    }
}

/** 配额胶囊：surface2 底 + 小绿点 + 13sp ink2。 */
@Composable
fun MpQuotaPill(
    text: String,
    modifier: Modifier = Modifier,
    dotColor: Color? = null,
) {
    val colors = MpTheme.colors
    Row(
        modifier = modifier
            .height(30.dp)
            .mpGlass(colors = colors, shape = CircleShape, strong = true)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .background(dotColor ?: colors.success, CircleShape),
        )
        Spacer(modifier = Modifier.size(6.dp))
        Text(
            text = text,
            color = colors.ink2,
            style = MpType.caption.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium),
            maxLines = 1,
        )
    }
}
