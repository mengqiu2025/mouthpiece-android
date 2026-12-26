package com.mouthpiece.app.ui.components.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.mouthpiece.app.model.QuotaState
import com.mouthpiece.app.ui.components.base.MpLeadingIcon
import com.mouthpiece.app.ui.theme.MpTheme

/**
 * 「会员」分组（DESIGN.md v3 §6.5）：单独成组，只有一个「模拟会员状态」开关。
 *
 * 这是纯本地开关（没有接入支付）：回调仍是 `onProChange`，额度卡与生成额度会立即联动。
 */
@Composable
fun SettingsMemberGroup(
    quota: QuotaState,
    onProChange: (Boolean) -> Unit,
    header: String? = "会员",
    modifier: Modifier = Modifier,
) {
    val colors = MpTheme.colors
    SettingsGroupCard(header = header, modifier = modifier) {
        SettingSwitchRow(
            title = "模拟会员状态",
            leading = { MpLeadingIcon(icon = Icons.Outlined.AutoAwesome, tint = colors.accent) },
            checked = quota.isPro,
            onCheckedChange = onProChange,
        )
    }
}
