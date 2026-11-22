package com.mouthpiece.app.ui.routes

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mouthpiece.app.ui.screens.ResultScreen
import com.mouthpiece.app.ui.state.ResultUiState
import com.mouthpiece.app.vm.MainViewModel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * 结果页的路由层（结果页不是独立 Tab，由组合根按 `showResult` 决定是否进入）。
 *
 * 职责：把 `MainUiState` 经 [ResultUiState.from] 收窄订阅，并把复制 / 收藏 / 分享 /
 * 换一批 / 返回等回调转发给 [MainViewModel]。
 *
 * 系统返回键的拦截（BackHandler）仍在 [ResultScreen] 内部，保持拆分前的位置。
 *
 * 依赖方向：ui/routes → ui/screens + ui/state + vm。
 */
@Composable
fun ResultRoute(mainViewModel: MainViewModel) {
    val ui = mainViewModel.ui
    // remember 固定派生流与初值的身份，避免每次重组都重启收集
    val stateFlow = remember(ui) { ui.map { ResultUiState.from(it) }.distinctUntilChanged() }
    val initialState = remember(ui) { ResultUiState.from(ui.value) }
    val state by stateFlow.collectAsStateWithLifecycle(initialValue = initialState)

    ResultScreen(
        state = state,
        onBack = mainViewModel::backToEdit,
        onCopy = mainViewModel::copyReply,
        onFavorite = mainViewModel::favoriteReply,
        onShare = mainViewModel::shareReply,
        onRegenerate = mainViewModel::regenerate,
    )
}
