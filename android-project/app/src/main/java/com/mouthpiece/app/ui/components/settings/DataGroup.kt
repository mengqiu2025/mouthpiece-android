package com.mouthpiece.app.ui.components.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.mouthpiece.app.ui.components.base.MpDialog
import com.mouthpiece.app.ui.components.base.MpHairline
import com.mouthpiece.app.ui.components.base.MpLeadingIcon
import com.mouthpiece.app.ui.theme.MpSpace
import com.mouthpiece.app.ui.theme.MpTheme

/**
 * 「数据」分组（DESIGN.md v3 §6.5）：两行破坏性操作，点击各走一次 [MpDialog] 二次确认。
 *
 * 两个入口仍是独立行为：「清空历史」只删历史；「清空全部数据」删历史 + 对象档案 + 设置。
 * 确认文案保持旧实现的「确认清除」，破坏性用红色按钮（`destructive = true`）。
 */
@Composable
fun SettingsDataGroup(
    onClearHistory: () -> Unit,
    onClearEverything: () -> Unit,
    header: String? = "数据",
    modifier: Modifier = Modifier,
) {
    val colors = MpTheme.colors
    var confirmClearHistory by remember { mutableStateOf(false) }
    var confirmClearAll by remember { mutableStateOf(false) }

    if (confirmClearHistory) {
        MpDialog(
            title = "清空历史？",
            confirmText = "确认清除",
            destructive = true,
            onConfirm = {
                confirmClearHistory = false
                onClearHistory()
            },
            onDismiss = { confirmClearHistory = false },
        )
    }
    if (confirmClearAll) {
        MpDialog(
            title = "清空全部数据？",
            confirmText = "确认清除",
            destructive = true,
            onConfirm = {
                confirmClearAll = false
                onClearEverything()
            },
            onDismiss = { confirmClearAll = false },
        )
    }

    SettingsGroupCard(
        header = header,
        modifier = modifier,
    ) {
        SettingDestructiveRow(
            title = "清空历史",
            leading = { MpLeadingIcon(icon = Icons.Outlined.Storage, tint = colors.ink3) },
            onClick = { confirmClearHistory = true },
        )
        MpHairline(startPadding = MpSpace.lg)
        SettingDestructiveRow(
            title = "清空全部数据",
            leading = { MpLeadingIcon(icon = Icons.Outlined.DeleteForever, tint = colors.ink3) },
            onClick = { confirmClearAll = true },
        )
    }
}
