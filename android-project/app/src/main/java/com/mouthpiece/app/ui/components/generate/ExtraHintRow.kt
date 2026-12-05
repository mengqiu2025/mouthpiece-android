package com.mouthpiece.app.ui.components.generate

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mouthpiece.app.ui.components.base.MpListRow
import com.mouthpiece.app.ui.components.base.MpTextField
import com.mouthpiece.app.ui.theme.MpTheme

/**
 * 「补充要求（可选）」行（DESIGN.md v3 §6.1）。
 *
 * 收起时是一行可点的 disclosure 行（下箭头）；展开后变成单行 [MpTextField]。
 * 展开/收起由页面状态决定，输入内容直接回传 `onExtraHintChange`（VM 会截到 60 字）。
 */
@Composable
fun ExtraHintRow(
    value: String,
    expanded: Boolean,
    onExpand: () -> Unit,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MpTheme.colors
    if (!expanded) {
        MpListRow(
            title = "补充要求（可选）",
            trailing = {
                Icon(
                    imageVector = Icons.Outlined.KeyboardArrowDown,
                    contentDescription = null,
                    tint = colors.ink3,
                    modifier = Modifier.size(20.dp),
                )
            },
            onClick = onExpand,
            modifier = modifier,
        )
    } else {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
        ) {
            MpTextField(
                value = value,
                onValueChange = onValueChange,
                label = "补充要求（可选）",
                singleLine = true,
            )
        }
    }
}
