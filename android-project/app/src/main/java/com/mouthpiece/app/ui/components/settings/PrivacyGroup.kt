package com.mouthpiece.app.ui.components.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.mouthpiece.app.model.AppSettings
import com.mouthpiece.app.ui.components.base.MpHairline
import com.mouthpiece.app.ui.components.base.MpLeadingIcon
import com.mouthpiece.app.ui.theme.MpSpace

/** iOS 设置页图标底里的「隐私绿」；只用于本屏图标底（设计令牌里没有该色）。 */
private val SettingsGreen = Color(0xFF34C759)

/**
 * 「隐私」分组（DESIGN.md v3 §6.5）：无痕模式 + 分享卡片水印 + 隐私说明。
 *
 * 两个开关的文案、默认值（水印默认开）与回调（`onIncognitoChange` / `onWatermarkChange`）
 * 都保持旧实现不变；footer 是原「偏好」组里的隐私说明的上半句，
 * 下半句「只有你主动粘贴的文本会被发送给所配置的模型服务」放到了「AI 服务」组，
 * 让两条说明各自贴着对应的功能。
 */
@Composable
fun SettingsPrivacyGroup(
    settings: AppSettings,
    onIncognitoChange: (Boolean) -> Unit,
    onWatermarkChange: (Boolean) -> Unit,
    header: String? = "隐私",
    modifier: Modifier = Modifier,
) {
    SettingsGroupCard(
        header = header,
        modifier = modifier,
    ) {
        SettingSwitchRow(
            title = "无痕模式",
            leading = { MpLeadingIcon(icon = Icons.Outlined.VisibilityOff, tint = SettingsGreen) },
            checked = settings.incognito,
            onCheckedChange = onIncognitoChange,
        )
        MpHairline(startPadding = MpSpace.lg)
        SettingSwitchRow(
            title = "分享卡片带水印",
            leading = { MpLeadingIcon(icon = Icons.Outlined.Shield, tint = SettingsGreen) },
            checked = settings.watermark,
            onCheckedChange = onWatermarkChange,
        )
    }
}
