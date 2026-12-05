package com.mouthpiece.app.ui.components.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.mouthpiece.app.model.AppSettings
import com.mouthpiece.app.ui.components.base.MpHairline
import com.mouthpiece.app.ui.components.base.MpLeadingIcon
import com.mouthpiece.app.ui.components.base.MpSegmented
import com.mouthpiece.app.ui.theme.MpSpace
import com.mouthpiece.app.ui.theme.MpTheme
import com.mouthpiece.app.ui.theme.MpType

/** iOS 设置页图标底里的「通知红」；只用于本屏图标底（设计令牌里没有该色）。 */
private val SettingsRed = Color(0xFFFF3B30)

/**
 * 「通知」分组（DESIGN.md v3 §6.5）：每日话术开关 + 推送时间分段控件 + 立即试一条。
 *
 * 行为逐条保留旧实现：
 * - 开启时 Android 13+ 先申请 `POST_NOTIFICATIONS`，权限结果**直接透传** `onNotifyChange`；
 *   已有权限或系统低于 33 时直接开启；关闭时不申请权限直接关闭；
 * - 时间选择改成 iOS 分段控件，仍是 8 / 9 / 12 / 20 四个值，回调为 `onNotifyHourChange`；
 * - 两段推送说明与「立即试一条」（`onPreviewPush`）只在开启后出现。
 */
@Composable
fun SettingsNotifyGroup(
    settings: AppSettings,
    onNotifyChange: (Boolean) -> Unit,
    onNotifyHourChange: (Int) -> Unit,
    onPreviewPush: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MpTheme.colors
    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        onNotifyChange(granted)
    }
    val hours = AppSettings.NOTIFY_HOURS

    SettingsGroupCard(header = "通知", modifier = modifier) {
        SettingSwitchRow(
            title = "每日话术",
            leading = { MpLeadingIcon(icon = Icons.Outlined.Notifications, tint = SettingsRed) },
            checked = settings.notifyEnabled,
            onCheckedChange = { checked ->
                if (!checked) {
                    onNotifyChange(false)
                } else if (
                    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS,
                    ) == PackageManager.PERMISSION_GRANTED
                ) {
                    onNotifyChange(true)
                } else {
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            },
        )
        if (settings.notifyEnabled) {
            MpHairline(startPadding = MpSpace.lg)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MpSpace.lg, vertical = MpSpace.md),
            ) {
                Text(
                    text = "推送时间",
                    color = colors.ink2,
                    style = MpType.caption,
                )
                Spacer(modifier = Modifier.height(MpSpace.sm))
                MpSegmented(
                    options = hours.map { hour -> hour.toString().padStart(2, '0') + ":00" },
                    selectedIndex = hours.indexOf(settings.notifyHour),
                    onSelect = { index -> onNotifyHourChange(hours[index]) },
                )
            }
            MpHairline(startPadding = MpSpace.lg)
            SettingActionRow(
                title = "立即试一条",
                onClick = onPreviewPush,
            )
        }
    }
}
