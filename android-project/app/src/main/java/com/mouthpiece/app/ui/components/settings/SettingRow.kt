package com.mouthpiece.app.ui.components.settings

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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mouthpiece.app.ui.components.base.MpSwitch
import com.mouthpiece.app.ui.components.base.mpPressable
import com.mouthpiece.app.ui.theme.MpSpace
import com.mouthpiece.app.ui.theme.MpTheme
import com.mouthpiece.app.ui.theme.MpType

/** 设置行统一高度（DESIGN.md §4：设置行 52dp，触控热区 ≥ 44dp）。 */
internal val SettingRowHeight: Dp = 52.dp

/** 行左右内边距：与卡片圆角、1px 分隔线的 16dp 缩进对齐。 */
private val RowPadding = MpSpace.lg

/**
 * 开关行（52dp）：左图标 + 标题/说明 + 右侧 [MpSwitch]。
 *
 * 整行不做可点：点击目标只有开关本身（44dp 热区，`Role.Switch`），
 * 避免「点行也切开关」和列表滚动冲突；副标题最多 2 行，行高随字体缩放自然增高。
 */
@Composable
internal fun SettingSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
) {
    val colors = MpTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = SettingRowHeight)
            .padding(horizontal = RowPadding, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) {
            leading()
            Spacer(modifier = Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = colors.ink,
                style = MpType.body,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    color = colors.ink2,
                    style = MpType.caption,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 1.dp),
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        MpSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

/**
 * 危险行（52dp）：标题用 `danger` 色（清空历史 / 清空全部数据），整行可点并带 chevron。
 *
 * 基础 [com.mouthpiece.app.ui.components.base.MpListRow] 的标题色固定为 `ink`，
 * 这里只补「破坏性标题色」这一种设置页专有语义，其余度量与基础行保持一致。
 */
@Composable
internal fun SettingDestructiveRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
) {
    val colors = MpTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = SettingRowHeight)
            .mpPressable(onClickLabel = title, onClick = onClick)
            .padding(horizontal = RowPadding, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) {
            leading()
            Spacer(modifier = Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = colors.danger,
                style = MpType.body,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    color = colors.ink2,
                    style = MpType.caption,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 1.dp),
                )
            }
        }
        Spacer(modifier = Modifier.width(4.dp))
        Icon(
            imageVector = Icons.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.ink3,
            modifier = Modifier.size(20.dp),
        )
    }
}

/**
 * 文字动作行（52dp）：17sp `accentInk` 纯文字（「升级 Pro 无限次」「立即试一条」「检查更新」）。
 *
 * 禁用时文字降到 `ink3` 且不响应点击（「检查中…」）；行内不画分隔线，由调用方决定。
 */
@Composable
internal fun SettingActionRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = MpTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = SettingRowHeight)
            .mpPressable(enabled = enabled, onClickLabel = title, onClick = onClick)
            .padding(horizontal = RowPadding, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            color = if (enabled) colors.accentInk else colors.ink3,
            style = MpType.body,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
