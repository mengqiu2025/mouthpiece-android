package com.mouthpiece.app.ui.components.base

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mouthpiece.app.ui.theme.MpRadius
import com.mouthpiece.app.ui.theme.MpTheme
import com.mouthpiece.app.ui.theme.MpType

/**
 * 选择 chip（DESIGN.md §6）：34dp 胶囊。
 *
 * - 未选：白底 + 1dp 描边 + 次级文字；
 * - 已选：橙色浅底 + 橙边 + 橙系深字，`removable` 时右侧显示 ×；
 * - `add`：虚线描边 + 加号，用于「选择风格」。
 */
@Composable
fun MpChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    removable: Boolean = false,
    add: Boolean = false,
) {
    val colors = MpTheme.colors
    val background = when {
        add -> androidx.compose.ui.graphics.Color.Transparent
        selected -> colors.accentSoft
        else -> colors.surface
    }
    val borderColor = when {
        add -> colors.borderStrong
        selected -> colors.accentBorder
        else -> colors.border
    }
    val contentColor = when {
        add -> colors.ink2
        selected -> colors.accentInk
        else -> colors.ink2
    }
    Row(
        modifier = modifier
            .heightIn(min = 36.dp)
            .background(background, MpRadius.pill)
            .border(
                width = if (add) 1.dp else 1.dp,
                color = borderColor,
                shape = MpRadius.pill,
            )
            .mpPressable(onClickLabel = text, onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (add) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(15.dp),
            )
            Spacer(modifier = Modifier.size(5.dp))
        }
        Text(
            text = text,
            color = contentColor,
            style = MpType.meta.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold, fontSize = 13.sp),
            maxLines = 1,
        )
        if (selected && removable) {
            Spacer(modifier = Modifier.size(5.dp))
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = null,
                tint = colors.accentInk.copy(alpha = 0.72f),
                modifier = Modifier.size(13.dp),
            )
        }
    }
}
