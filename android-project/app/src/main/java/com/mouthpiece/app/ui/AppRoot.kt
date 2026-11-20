package com.mouthpiece.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mouthpiece.app.ui.screens.HistoryScreen
import com.mouthpiece.app.ui.screens.HomeScreen
import com.mouthpiece.app.ui.screens.PersonaScreen
import com.mouthpiece.app.ui.screens.ResultScreen
import com.mouthpiece.app.ui.screens.SettingsScreen
import com.mouthpiece.app.vm.HistoryViewModel
import com.mouthpiece.app.vm.MainViewModel
import com.mouthpiece.app.vm.PersonaViewModel
import com.mouthpiece.app.vm.SettingsViewModel
import com.mouthpiece.app.vm.VmFactory
import kotlinx.coroutines.flow.Flow

/**
 * 应用根 Composable。
 *
 * 忠实还原自 `source/com/mouthpiece/app/ui/AppRootKt.java`：
 * 1. 通过 [VmFactory] 创建 4 个 ViewModel（无 Hilt/Koin）；
 * 2. 7 个状态流用 `collectAsStateWithLifecycle` 收集；
 * 3. 底部 4 Tab + 结果页状态切换（`showResult` 为 true 时隐藏底栏、显示结果页）；
 * 4. 全局 Snackbar：消息来自 `MainUiState.message`，展示后调 `consumeMessage()` 清空；
 * 5. 外部文本（系统分享 / 选中文本）经 [sharedText] 流进入：写入输入框并切到「生成」页；
 * 6. 历史页「复用」条目：把原话填回输入框并切到「生成」页。
 */
@Composable
fun AppRoot(sharedText: Flow<String>) {
    val mainViewModel: MainViewModel = viewModel(factory = VmFactory.main)
    val historyViewModel: HistoryViewModel = viewModel(factory = VmFactory.history)
    val personaViewModel: PersonaViewModel = viewModel(factory = VmFactory.persona)
    val settingsViewModel: SettingsViewModel = viewModel(factory = VmFactory.settings)

    val mainState by mainViewModel.ui.collectAsStateWithLifecycle()
    val historyItems by historyViewModel.items.collectAsStateWithLifecycle()
    val query by historyViewModel.query.collectAsStateWithLifecycle()
    val onlyFavorite by historyViewModel.onlyFavorite.collectAsStateWithLifecycle()
    val personas by personaViewModel.items.collectAsStateWithLifecycle()
    val settings by settingsViewModel.state.collectAsStateWithLifecycle()
    val quota by settingsViewModel.quota.collectAsStateWithLifecycle()

    // 原实现用的是 remember（不是 rememberSaveable）：旋转屏不保留 Tab，保持一致
    var tab by remember { mutableStateOf(Tab.GENERATE) }
    val snackbarHostState = remember { SnackbarHostState() }

    // 外部文本入口：写入输入框 + 切到「生成」页
    LaunchedEffect(Unit) {
        sharedText.collect { text ->
            mainViewModel.onSharedText(text)
            tab = Tab.GENERATE
        }
    }

    // 全局提示：展示后清空，避免重复弹出
    val message = mainState.message
    LaunchedEffect(message) {
        message?.let {
            snackbarHostState.showSnackbar(it)
            mainViewModel.consumeMessage()
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            AppBottomBar(
                visible = !mainState.showResult,
                selected = tab,
                onSelect = { tab = it },
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (mainState.showResult) {
                ResultScreen(
                    state = mainState,
                    onBack = mainViewModel::backToEdit,
                    onCopy = mainViewModel::copyReply,
                    onFavorite = mainViewModel::favoriteReply,
                    onShare = mainViewModel::shareReply,
                    onRegenerate = mainViewModel::regenerate,
                )
            } else {
                when (tab) {
                    Tab.GENERATE -> HomeScreen(
                        state = mainState,
                        personas = personas,
                        onIncomingChange = mainViewModel::onIncomingChange,
                        onSceneChange = mainViewModel::onSceneChange,
                        onToggleStyle = mainViewModel::toggleStyle,
                        onStrengthChange = mainViewModel::onStrengthChange,
                        onExtraHintChange = mainViewModel::onExtraHintChange,
                        onPersonaChange = mainViewModel::onPersonaChange,
                        onGenerate = mainViewModel::generate,
                    )

                    Tab.HISTORY -> HistoryScreen(
                        items = historyItems,
                        query = query,
                        onlyFavorite = onlyFavorite,
                        onQueryChange = historyViewModel::onQueryChange,
                        onToggleFavoriteFilter = historyViewModel::toggleOnlyFavorite,
                        onToggleFavorite = historyViewModel::toggleFavorite,
                        onDelete = historyViewModel::delete,
                        onClear = historyViewModel::clear,
                        onReuse = { item ->
                            mainViewModel.onIncomingChange(item.incoming)
                            tab = Tab.GENERATE
                        },
                    )

                    Tab.PERSONA -> PersonaScreen(
                        personas = personas,
                        onSave = personaViewModel::save,
                        onDelete = personaViewModel::delete,
                    )

                    Tab.SETTINGS -> SettingsScreen(
                        settings = settings,
                        quota = quota,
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
                    )
                }
            }
        }
    }
}

/**
 * 底部导航栏。签名与原 `AppBottomBar` 一致：结果页展示时由上层传 `visible = false` 隐藏。
 */
@Composable
fun AppBottomBar(visible: Boolean, selected: Tab, onSelect: (Tab) -> Unit) {
    if (!visible) return
    // 配色与原 AppBottomBar 一致：容器 surface；选中图标 onPrimaryContainer、指示器 primaryContainer
    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
        Tab.entries.forEach { tab ->
            NavigationBarItem(
                selected = selected == tab,
                onClick = { onSelect(tab) },
                icon = { Icon(imageVector = tab.icon, contentDescription = tab.label) },
                label = { Text(text = tab.label) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                ),
            )
        }
    }
}
