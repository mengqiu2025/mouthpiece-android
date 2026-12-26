package com.mouthpiece.app.ui.components.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.mouthpiece.app.AppInfo
import com.mouthpiece.app.ui.components.base.MpHairline
import com.mouthpiece.app.ui.components.base.MpLeadingIcon
import com.mouthpiece.app.ui.components.base.MpListRow
import com.mouthpiece.app.ui.theme.MpSpace
import com.mouthpiece.app.ui.theme.MpTheme

/**
 * 「关于」分组（DESIGN.md v3 §6.5）。
 *
 * - 版本行读 [AppInfo.versionLabel] 与 [AppInfo.buildNumber]，不在这里硬编码版本号；
 * - 自动检查更新开关（文案与回调原样保留，关闭后 App 不再请求 GitHub）；
 * - 「检查更新」文字动作：`checkingUpdate` 时禁用并显示「检查中…」；
 * - 产品说明放在分组 footer，与其它分组的说明保持一致的位置。
 */
@Composable
fun SettingsAboutGroup(
    autoCheckUpdate: Boolean,
    checkingUpdate: Boolean,
    onAutoCheckUpdateChange: (Boolean) -> Unit,
    onCheckUpdate: () -> Unit,
    header: String? = "关于",
    modifier: Modifier = Modifier,
) {
    val colors = MpTheme.colors
    SettingsGroupCard(
        header = header,
        modifier = modifier,
    ) {
        MpListRow(
            title = "嘴替 · ${AppInfo.versionLabel}",
            subtitle = "构建号 ${AppInfo.buildNumber}",
            leading = { MpLeadingIcon(icon = Icons.Outlined.Info, tint = colors.ink3) },
            minHeight = SettingRowHeight,
        )
        MpHairline(startPadding = MpSpace.lg)
        SettingSwitchRow(
            title = "自动检查更新",
            leading = { MpLeadingIcon(icon = Icons.Outlined.Refresh, tint = colors.ink3) },
            checked = autoCheckUpdate,
            onCheckedChange = onAutoCheckUpdateChange,
        )
        MpHairline(startPadding = MpSpace.lg)
        SettingActionRow(
            title = if (checkingUpdate) "检查中…" else "检查更新",
            enabled = !checkingUpdate,
            onClick = onCheckUpdate,
        )
    }
}
