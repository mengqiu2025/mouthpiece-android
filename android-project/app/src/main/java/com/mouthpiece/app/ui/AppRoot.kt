package com.mouthpiece.app.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mouthpiece.app.ui.components.base.MpAmbientBackground
import com.mouthpiece.app.ui.components.base.MpBrandMark
import com.mouthpiece.app.ui.components.base.MpDialog
import com.mouthpiece.app.ui.components.base.MpNavBar
import com.mouthpiece.app.ui.components.base.MpNavEntry
import com.mouthpiece.app.ui.components.base.MpSnackbarHost
import com.mouthpiece.app.ui.components.base.MpTag
import com.mouthpiece.app.ui.components.base.MpTagTone
import com.mouthpiece.app.ui.routes.HistoryRoute
import com.mouthpiece.app.ui.routes.HomeRoute
import com.mouthpiece.app.ui.routes.PersonaRoute
import com.mouthpiece.app.ui.routes.ResultRoute
import com.mouthpiece.app.ui.routes.SettingsRoute
import com.mouthpiece.app.ui.theme.MpSpace
import com.mouthpiece.app.ui.theme.MpTheme
import com.mouthpiece.app.ui.theme.MpType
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
 * 职责只有「装配 + 跨屏导航」：
 * 1. 通过 [VmFactory] 创建 5 个 ViewModel；
 * 2. 持有 Tab 状态与全局 SnackbarHostState；
 * 3. 只订阅根需要的字段：`showResult`、全局 `message`、更新提示；
 * 4. 结果页展示时隐藏底部导航；外部文本/历史复用通过回调切 Tab；
 * 5. 全局 Snackbar 与更新弹窗使用 v2 组件。
 *
 * 视觉（DESIGN.md §6–7）：`Scaffold` 底色为页面画布，底栏是图标 + 文字的
 * `MpNavBar`；弹窗是 `MpDialog`。
 *
 * 依赖方向：AppRoot（组合根）→ ui/routes → ui/screens + ui/state + vm，禁止反向依赖。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppRoot(sharedText: Flow<String>) {
    val colors = MpTheme.colors
    val mainViewModel: MainViewModel = viewModel(factory = VmFactory.main)
    val historyViewModel: HistoryViewModel = viewModel(factory = VmFactory.history)
    val personaViewModel: PersonaViewModel = viewModel(factory = VmFactory.persona)
    val settingsViewModel: SettingsViewModel = viewModel(factory = VmFactory.settings)
    val updateViewModel: UpdateViewModel = viewModel(factory = VmFactory.update)

    var tab by remember { mutableStateOf(Tab.GENERATE) }
    val snackbarHostState = remember { SnackbarHostState() }

    val showResult by mainViewModel.showResult.collectAsStateWithLifecycle()
    val message by mainViewModel.message.collectAsStateWithLifecycle()
    val updateState by updateViewModel.ui.collectAsStateWithLifecycle()
    // 键盘弹出时隐藏底部导航：页面可以用 imePadding 把主按钮贴到键盘上方，
    // 否则「导航栏高度 + 键盘高度」会留下一段空白并把主按钮顶得太高。
    val imeVisible = WindowInsets.isImeVisible

    LaunchedEffect(Unit) {
        sharedText.collect { text ->
            mainViewModel.onSharedText(text)
            tab = Tab.GENERATE
        }
    }

    LaunchedEffect(message) {
        message?.let {
            snackbarHostState.showSnackbar(it)
            mainViewModel.consumeMessage()
        }
    }

    LaunchedEffect(updateState.message) {
        updateState.message?.let {
            snackbarHostState.showSnackbar(it)
            updateViewModel.consumeMessage()
        }
    }

    MpAmbientBackground {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            snackbarHost = { MpSnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!showResult && !imeVisible) {
                    AppBottomBar(selected = tab, onSelect = { tab = it })
                }
            },
            containerColor = Color.Transparent,
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (showResult) {
                    ResultRoute(mainViewModel = mainViewModel)
                } else {
                    // Tab 切换做 180ms 交叉淡入，避免内容瞬变。
                    Crossfade(
                        targetState = tab,
                        animationSpec = tween(durationMillis = 180),
                        label = "tabCrossfade",
                    ) { currentTab ->
                        when (currentTab) {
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
        }
    }

    // 发现新版本：全局弹窗（无论当前在哪个 Tab 都展示）
    updateState.prompt?.let { prompt ->
        MpDialog(
            title = "发现新版本 v${prompt.versionName}",
            confirmText = "立即更新",
            dismissText = "以后再说",
            onConfirm = updateViewModel::openDownload,
            onDismiss = updateViewModel::skipCurrentVersion,
            extra = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "v${prompt.currentVersion}",
                        color = colors.ink3,
                        style = MpType.meta,
                    )
                    Spacer(modifier = Modifier.padding(horizontal = MpSpace.sm))
                    Text(text = "→", color = colors.ink3, style = MpType.meta)
                    Spacer(modifier = Modifier.padding(horizontal = MpSpace.sm))
                    MpTag(text = "v${prompt.versionName}", tone = MpTagTone.Accent)
                }
            },
        )
    }
}

/** 底部导航：iOS Tab Bar（选中实心图标 + tint）。 */
@Composable
fun AppBottomBar(selected: Tab, onSelect: (Tab) -> Unit) {
    val entries = Tab.entries.map { tab ->
        MpNavEntry(
            label = tab.label,
            icon = tab.icon,
            selectedIcon = tab.selectedIcon,
            selected = tab == selected,
        )
    }
    MpNavBar(
        entries = entries,
        onSelect = { index -> onSelect(Tab.entries[index]) },
    )
}

/** 品牌行（预留给需要自绘品牌的页面）。 */
@Composable
fun BrandRow(modifier: Modifier = Modifier) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        MpBrandMark()
        Spacer(modifier = Modifier.size(8.dp))
        Text(text = "嘴替", color = MpTheme.colors.ink, style = MpType.title)
    }
}
