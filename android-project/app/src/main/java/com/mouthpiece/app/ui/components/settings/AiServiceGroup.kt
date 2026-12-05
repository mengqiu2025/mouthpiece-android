package com.mouthpiece.app.ui.components.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.mouthpiece.app.model.AppSettings
import com.mouthpiece.app.ui.components.base.MpLeadingIcon
import com.mouthpiece.app.ui.components.base.MpListRow
import com.mouthpiece.app.ui.theme.MpSpace

/** iOS 设置页图标底里的「系统蓝」，只在本屏图标底使用。 */
private val SettingsBlue = Color(0xFF007AFF)

/**
 * 「AI 服务」分组（v4.1）：合并为一行，避免点「接口地址」或「API Key 与模型」
 * 后看到同一份重复表单；一行统一进入完整配置 Sheet。
 */
@Composable
fun SettingsAiServiceGroup(
    settings: AppSettings,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SettingsGroupCard(
        header = "AI 服务",
        modifier = modifier,
    ) {
        MpListRow(
            title = "接口与模型",
            value = settings.model.ifBlank { "未配置" },
            leading = { MpLeadingIcon(icon = Icons.Outlined.Cloud, tint = SettingsBlue) },
            chevron = true,
            minHeight = SettingRowHeight,
            onClick = onOpen,
        )
    }
}
