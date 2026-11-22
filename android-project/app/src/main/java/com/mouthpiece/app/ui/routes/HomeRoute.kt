package com.mouthpiece.app.ui.routes

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mouthpiece.app.ui.screens.HomeScreen
import com.mouthpiece.app.ui.state.HomeUiState
import com.mouthpiece.app.vm.MainViewModel
import com.mouthpiece.app.vm.PersonaViewModel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * 「生成」Tab 的路由层。
 *
 * 职责：只收集本屏需要的状态、把回调转发给 ViewModel，不含导航决策与业务逻辑
 * （导航由组合根 [com.mouthpiece.app.ui.AppRoot] 负责）。
 *
 * 1. `MainUiState` 经 [HomeUiState.from] 收窄为页面级状态，再 `distinctUntilChanged`：
 *    消息提示 / 收藏集合 / 生成状态 / 分享中标记等无关字段变化不会让首页重组；
 * 2. 说话对象列表单独订阅，只在人设列表本身变化时更新。
 *
 * 依赖方向：ui/routes → ui/screens + ui/state + vm（不反向依赖组合根）。
 */
@Composable
fun HomeRoute(
    mainViewModel: MainViewModel,
    personaViewModel: PersonaViewModel,
) {
    val ui = mainViewModel.ui
    // remember 固定派生流与初值的身份，避免每次重组都重启收集
    val stateFlow = remember(ui) { ui.map { HomeUiState.from(it) }.distinctUntilChanged() }
    val initialState = remember(ui) { HomeUiState.from(ui.value) }
    val state by stateFlow.collectAsStateWithLifecycle(initialValue = initialState)
    val personas by personaViewModel.items.collectAsStateWithLifecycle()

    HomeScreen(
        state = state,
        personas = personas,
        onIncomingChange = mainViewModel::onIncomingChange,
        onSceneChange = mainViewModel::onSceneChange,
        onToggleStyle = mainViewModel::toggleStyle,
        onStrengthChange = mainViewModel::onStrengthChange,
        onExtraHintChange = mainViewModel::onExtraHintChange,
        onPersonaChange = mainViewModel::onPersonaChange,
        onGenerate = mainViewModel::generate,
    )
}
