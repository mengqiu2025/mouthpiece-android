package com.mouthpiece.app.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mouthpiece.app.ui.components.base.MpAmbientBackground
import com.mouthpiece.app.ui.components.base.detectMpGlassQuality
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
import com.mouthpiece.app.ui.state.NavStartupWindow
import com.mouthpiece.app.ui.state.navTransitionSpec
import com.mouthpiece.app.ui.state.rememberNavStartupWindow
import com.mouthpiece.app.ui.theme.MpSize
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

    // v6.1：玻璃质量档位由设备能力/省电模式决定（低端机自动降级，不新增任何开关或提示）。
    // 读取必须在 Composable 上下文里，所以放在 MpAmbientBackground 之前（CompositionLocal 对整棵树生效）。
    val appContext = LocalContext.current
    val glassQuality = remember(appContext) { detectMpGlassQuality(appContext) }
    // v6.5：进程级冷启动导航窗口（详见 ui/state/NavStartupWindow.kt）。
    // 只推进计数、不提供组合状态：窗口结束时不会再触发整页重组。
    rememberNavStartupWindow()
    MpAmbientBackground {
        androidx.compose.runtime.CompositionLocalProvider(
            com.mouthpiece.app.ui.components.base.LocalMpGlassQuality provides glassQuality,
        ) {
            RootScaffold(
                tab = tab,
                onTabSelect = { tab = it },
                showResult = showResult,
                imeVisible = imeVisible,
                mainViewModel = mainViewModel,
                historyViewModel = historyViewModel,
                personaViewModel = personaViewModel,
                settingsViewModel = settingsViewModel,
                updateViewModel = updateViewModel,
                snackbarHostState = snackbarHostState,
            )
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

/**
 * 应用外壳：Scaffold + 底部导航 + 结果页/各 Tab 的切换。
 *
 * 从 [AppRoot] 抽出（v6.1）：组合根只负责「装配与导航状态」，外壳只负责「摆页面」，
 * 两者职责分开，后面再加页面不会继续往组合根里堆。
 */
@Composable
private fun RootScaffold(
    tab: Tab,
    onTabSelect: (Tab) -> Unit,
    showResult: Boolean,
    imeVisible: Boolean,
    mainViewModel: MainViewModel,
    historyViewModel: HistoryViewModel,
    personaViewModel: PersonaViewModel,
    settingsViewModel: SettingsViewModel,
    updateViewModel: UpdateViewModel,
    snackbarHostState: SnackbarHostState,
) {
    // v7：底部导航从 Scaffold 的 bottomBar 改为浮在内容之上的玻璃层。
    // 这样滚动内容会从导航背后经过（笔记 07：毛玻璃底栏下方必须有内容可透）；
    // 各页在滚动内容的末尾自行留出 MpSize.navBarReserved（Home 的固定生成按钮下方也留）。
    Box(modifier = Modifier.fillMaxSize()) {
        val navVisible = !showResult && !imeVisible
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            snackbarHost = {
                MpSnackbarHost(
                    hostState = snackbarHostState,
                    modifier = if (navVisible) {
                        Modifier.padding(bottom = MpSize.navBarReserved)
                    } else {
                        Modifier
                    },
                )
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
                    // v6.2/v6.5：首帧 21 帧内不做过渡动画；窗口内/外共用同一棵 Crossfade 树。
                    // 窗口标志是普通字段：只在真正因 tab 变化重组时读取，窗口翻转本身不重组。
                    val spec = navTransitionSpec(NavStartupWindow.isActive())
                    Crossfade(
                        targetState = tab,
                        animationSpec = tween(durationMillis = spec.effectiveFadeMs),
                        label = "tabCrossfade",
                    ) { currentTab -> TabContent(
                        currentTab = currentTab,
                        mainViewModel = mainViewModel,
                        historyViewModel = historyViewModel,
                        personaViewModel = personaViewModel,
                        settingsViewModel = settingsViewModel,
                        updateViewModel = updateViewModel,
                        onTabSelect = onTabSelect,
                    ) }
                }
            }
        }
        if (navVisible) {
            AppBottomBar(
                selected = tab,
                onSelect = onTabSelect,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}

/**
 * 单个 Tab 的内容（v6.2 抽出）：Crossfade 与「窗口内直接替换」两条路径共用，
 * 保证切换逻辑只有一个实现。
 */
@Composable
private fun TabContent(
    currentTab: Tab,
    mainViewModel: MainViewModel,
    historyViewModel: HistoryViewModel,
    personaViewModel: PersonaViewModel,
    settingsViewModel: SettingsViewModel,
    updateViewModel: UpdateViewModel,
    onTabSelect: (Tab) -> Unit,
) {
    when (currentTab) {
        Tab.GENERATE -> HomeRoute(
            mainViewModel = mainViewModel,
            personaViewModel = personaViewModel,
        )

        Tab.HISTORY -> HistoryRoute(
            historyViewModel = historyViewModel,
            onReuse = { item ->
                mainViewModel.onHistoryReuse(item.incoming)
                onTabSelect(Tab.GENERATE)
            },
            onCopy = mainViewModel::copyHistory,
        )

        Tab.PERSONA -> PersonaRoute(personaViewModel = personaViewModel)

        Tab.SETTINGS -> SettingsRoute(
            settingsViewModel = settingsViewModel,
            updateViewModel = updateViewModel,
        )
    }
}

/** 底部导航：iOS Tab Bar（选中实心图标 + tint）。 */
@Composable
fun AppBottomBar(
    selected: Tab,
    onSelect: (Tab) -> Unit,
    modifier: Modifier = Modifier,
) {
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
        modifier = modifier,
    )
}
