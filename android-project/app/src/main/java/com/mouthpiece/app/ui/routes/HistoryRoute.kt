package com.mouthpiece.app.ui.routes

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mouthpiece.app.model.HistoryItem
import com.mouthpiece.app.ui.screens.HistoryScreen
import com.mouthpiece.app.vm.HistoryViewModel

/**
 * 「历史」Tab 的路由层。
 *
 * 职责：只订阅历史页需要的三路状态（过滤后列表 / 搜索词 / 只看收藏），
 * 把回调转发给 [HistoryViewModel]。
 *
 * [onReuse] 由组合根传入：历史页不直接改 Tab，跨屏导航统一由 AppRoot 决策。
 *
 * 依赖方向：ui/routes → ui/screens + vm。
 */
@Composable
fun HistoryRoute(
    historyViewModel: HistoryViewModel,
    onReuse: (HistoryItem) -> Unit,
    onCopy: (HistoryItem) -> Unit,
) {
    val items by historyViewModel.items.collectAsStateWithLifecycle()
    val query by historyViewModel.query.collectAsStateWithLifecycle()
    val onlyFavorite by historyViewModel.onlyFavorite.collectAsStateWithLifecycle()

    HistoryScreen(
        items = items,
        query = query,
        onlyFavorite = onlyFavorite,
        onQueryChange = historyViewModel::onQueryChange,
        onToggleFavoriteFilter = historyViewModel::toggleOnlyFavorite,
        onToggleFavorite = historyViewModel::toggleFavorite,
        onDelete = historyViewModel::delete,
        onClear = historyViewModel::clear,
        onReuse = onReuse,
        onCopy = onCopy,
    )
}
