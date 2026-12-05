package com.mouthpiece.app.ui.components.generate

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mouthpiece.app.ui.components.base.mpPressable
import com.mouthpiece.app.ui.theme.MpSize
import com.mouthpiece.app.ui.theme.MpSpace
import com.mouthpiece.app.ui.theme.MpTheme
import com.mouthpiece.app.ui.theme.MpType

/**
 * 「回复风格」值行（DESIGN.md v3 §6.1）。
 *
 * 版式与 [com.mouthpiece.app.ui.components.base.MpListValueRow] 一致：左标题 + 右值 + chevron；
 * 额外在标题下加 13sp「已选 n/5」二级说明。右侧值必须只占一行并能省略号截断，
 * 所以这里给值文本 `weight(1f)`（基础 `MpListValueRow` 的值没有宽度预算，长风格名会把标题挤没）。
 */
@Composable
fun StyleValueRow(
    selectedNames: List<String>,
    selectedCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MpTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = MpSize.settingRow)
            .mpPressable(onClickLabel = "选择回复风格", onClick = onClick)
            .padding(horizontal = MpSpace.lg, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            Text(
                text = "回复风格",
                color = colors.ink,
                style = MpType.body,
                maxLines = 1,
            )
            Text(
                text = "已选 $selectedCount/5",
                color = colors.ink2,
                style = MpType.caption,
                maxLines = 1,
                modifier = Modifier.padding(top = 1.dp),
            )
        }
        Spacer(modifier = Modifier.width(MpSpace.md))
        Text(
            text = selectedNames.joinToString("、").ifEmpty { "未选择" },
            color = colors.ink2,
            style = MpType.body,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(MpSpace.xs))
        Icon(
            imageVector = Icons.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.ink3,
            modifier = Modifier.size(20.dp),
        )
    }
}
