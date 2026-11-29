package com.mouthpiece.app.ui.routes

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mouthpiece.app.ui.screens.SettingsScreen
import com.mouthpiece.app.vm.SettingsViewModel
import com.mouthpiece.app.vm.UpdateViewModel

/**
 * 「设置」Tab 的路由层。
 *
 * 职责：只订阅设置项、配额与「检查更新」状态，把全部设置变更回调转发给 ViewModel。
 * 输入框防抖、二次确认弹窗等交互仍留在 [SettingsScreen] 内部。
 *
 * 依赖方向：ui/routes → ui/screens + vm。
 */
@Composable
fun SettingsRoute(
    settingsViewModel: SettingsViewModel,
    updateViewModel: UpdateViewModel,
) {
    val settings by settingsViewModel.state.collectAsStateWithLifecycle()
    val quota by settingsViewModel.quota.collectAsStateWithLifecycle()
    val updateState by updateViewModel.ui.collectAsStateWithLifecycle()

    SettingsScreen(
        settings = settings,
        quota = quota,
        autoCheckUpdate = settings.autoCheckUpdate,
        checkingUpdate = updateState.checking,
        onBaseUrlChange = settingsViewModel::setBaseUrl,
        onApiKeyChange = settingsViewModel::setApiKey,
        onModelChange = settingsViewModel::setModel,
        onWatermarkChange = settingsViewModel::setWatermark,
        onIncognitoChange = settingsViewModel::setIncognito,
        onProChange = settingsViewModel::setPro,
        onNotifyChange = settingsViewModel::setNotifyEnabled,
        onNotifyHourChange = settingsViewModel::setNotifyHour,
        onPreviewPush = { settingsViewModel.previewPush() },
        onClearHistory = settingsViewModel::clearHistory,
        onClearEverything = settingsViewModel::clearEverything,
        onAutoCheckUpdateChange = settingsViewModel::setAutoCheckUpdate,
        onCheckUpdate = updateViewModel::checkNow,
    )
}
