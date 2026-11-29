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
import com.mouthpiece.app.ui.components.UpdateAvailableDialog
import com.mouthpiece.app.ui.routes.HistoryRoute
import com.mouthpiece.app.ui.routes.HomeRoute
import com.mouthpiece.app.ui.routes.PersonaRoute
import com.mouthpiece.app.ui.routes.ResultRoute
import com.mouthpiece.app.ui.routes.SettingsRoute
import com.mouthpiece.app.vm.HistoryViewModel
import com.mouthpiece.app.vm.MainViewModel
import com.mouthpiece.app.vm.PersonaViewModel
import com.mouthpiece.app.vm.SettingsViewModel
import com.mouthpiece.app.vm.UpdateViewModel
import com.mouthpiece.app.vm.VmFactory
import kotlinx.coroutines.flow.Flow

/**
 * 应用根 Composable（**纯组合根**）。
 *
 * 职责只有「装配 + 跨屏导航」，不持有任何业务状态：
 * 1. 通过 [VmFactory] 创建 4 个 ViewModel（无 Hilt/Koin）；
 * 2. 持有 Tab 状态与全局 SnackbarHostState；
 * 3. 只订阅根真正需要的两个字段：[MainViewModel.showResult] 与 [MainViewModel.message]
 *    这两个由 ViewModel 内 `map + distinctUntilChanged` 收窄出来的 StateFlow ——
 *    输入框打字（`incoming`）等其它 MainUiState 字段变化不再引起根重组；
 * 4. 结果页展示时隐藏底栏；各 Tab / 结果页的具体状态订阅与渲染交给 `ui/routes/`；
 * 5. 外部文本入口（系统分享 / 选中文本）：写入输入框并切到「生成」页；
 * 6. 历史页「再次生成同款」的跨屏跳转：把原话填回输入框并切到「生成」页；
 * 7. 全局 Snackbar：消息来自 `MainUiState.message`，展示后调 `consumeMessage()` 清空。
 *
 * 依赖方向：AppRoot（组合根）→ ui/routes → ui/screens + ui/state + vm，禁止反向依赖。
 */
@Composable
fun AppRoot(sharedText: Flow<String>) {
    val mainViewModel: MainViewModel = viewModel(factory = VmFactory.main)
    val historyViewModel: HistoryViewModel = viewModel(factory = VmFactory.history)
    val personaViewModel: PersonaViewModel = viewModel(factory = VmFactory.persona)
    val settingsViewModel: SettingsViewModel = viewModel(factory = VmFactory.settings)
    val updateViewModel: UpdateViewModel = viewModel(factory = VmFactory.update)

    // 原实现用的是 remember（不是 rememberSaveable）：旋转屏不保留 Tab，保持一致
    var tab by remember { mutableStateOf(Tab.GENERATE) }
    val snackbarHostState = remember { SnackbarHostState() }

    // 根只关心「是否展示结果页」「全局提示」两个字段：ViewModel 已把它们抽成独立
    // StateFlow（map + distinctUntilChanged），输入框每敲一个字不会触发根重组。
    val showResult by mainViewModel.showResult.collectAsStateWithLifecycle()
    val message by mainViewModel.message.collectAsStateWithLifecycle()
    val updateState by updateViewModel.ui.collectAsStateWithLifecycle()

    // 外部文本入口：写入输入框 + 切到「生成」页（行为与拆分前一致）
    LaunchedEffect(Unit) {
        sharedText.collect { text ->
            mainViewModel.onSharedText(text)
            tab = Tab.GENERATE
        }
    }

    // 全局提示：展示后清空，避免重复弹出。LaunchedEffect 以 message 为 key：
    // 同一条消息只展示一次；新消息到达会取消上一条并展示新消息（与拆分前一致）。
    LaunchedEffect(message) {
        message?.let {
            snackbarHostState.showSnackbar(it)
            mainViewModel.consumeMessage()
        }
    }

    // 「检查更新」的反馈（手动检查失败 / 已是最新 / 已打开下载页）：与全局 Snackbar 共用 host
    LaunchedEffect(updateState.message) {
        updateState.message?.let {
            snackbarHostState.showSnackbar(it)
            updateViewModel.consumeMessage()
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            AppBottomBar(
                visible = !showResult,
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
            if (showResult) {
                // 结果页不是 Tab：展示时隐藏底栏，返回键由 ResultScreen 的 BackHandler 处理
                ResultRoute(mainViewModel = mainViewModel)
            } else {
                when (tab) {
                    Tab.GENERATE -> HomeRoute(
                        mainViewModel = mainViewModel,
                        personaViewModel = personaViewModel,
                    )

                    Tab.HISTORY -> HistoryRoute(
                        historyViewModel = historyViewModel,
                        onReuse = { item ->
                            mainViewModel.onIncomingChange(item.incoming)
                            tab = Tab.GENERATE
                        },
                    )

                    Tab.PERSONA -> PersonaRoute(personaViewModel = personaViewModel)

                    Tab.SETTINGS -> SettingsRoute(
                        settingsViewModel = settingsViewModel,
                        updateViewModel = updateViewModel,
                    )
                }
            }
        }
    }

    // 发现新版本：全局弹窗（无论当前在哪个 Tab 都展示）
    updateState.prompt?.let { prompt ->
        UpdateAvailableDialog(
            versionName = prompt.versionName,
            currentVersion = prompt.currentVersion,
            onUpdate = updateViewModel::openDownload,
            onDismiss = updateViewModel::skipCurrentVersion,
        )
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
