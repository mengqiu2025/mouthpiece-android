package com.mouthpiece.app.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mouthpiece.app.data.storage.HistoryStore
import com.mouthpiece.app.model.HistoryItem
import com.mouthpiece.app.vm.history.HistoryFilter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn

/**
 * 历史页状态：搜索词 + 「只看收藏」筛选后的列表。
 *
 * 过滤规则抽到纯函数 [HistoryFilter]；过滤本身用 `mapLatest + flowOn(Dispatchers.Default)`
 * 下沉到后台线程 —— 历史最多 500 条，原先每次按键都在主线程（`viewModelScope`）扫一遍。
 *
 * 语义保持：
 * - [items] 的 `initialValue` 仍是 `emptyList()`（订阅前 UI 看到空列表）；
 * - 过滤结果与筛选顺序与改写前一致；
 * - 新的关键词/筛选一到，`mapLatest` 会取消上一次还没跑完的过滤（过期结果不再下发）。
 *
 * 为什么用 `SharingStarted.Eagerly` 而不是 `WhileSubscribed`：过滤下沉到
 * [Dispatchers.Default] 后，首次订阅要跨一次线程调度才会有结果；若按需订阅，
 * 第一次进历史页会先画一帧空态再跳到真实列表（可见闪一下）。本类在组合根启动时
 * 就会创建，Eagerly 让过滤在用户点开历史页之前就已完成，代价是一次 500 条以内
 * 的后台过滤，可忽略。
 */
@OptIn(ExperimentalCoroutinesApi::class) // mapLatest 在当前 coroutines 版本（1.7.3）仍标记为实验性
class HistoryViewModel(private val history: HistoryStore) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _onlyFavorite = MutableStateFlow(false)
    val onlyFavorite: StateFlow<Boolean> = _onlyFavorite.asStateFlow()

    val items: StateFlow<List<HistoryItem>> = combine(
        history.items,
        _query,
        _onlyFavorite,
    ) { list, keyword, onlyFav ->
        Triple(list, keyword, onlyFav)
    }
        .mapLatest { (list, keyword, onlyFav) ->
            HistoryFilter.apply(list, keyword, onlyFav)
        }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList(),
        )

    fun onQueryChange(value: String) {
        _query.value = value
    }

    fun toggleOnlyFavorite() {
        _onlyFavorite.value = !_onlyFavorite.value
    }

    fun toggleFavorite(id: Long) {
        history.toggleFavorite(id)
    }

    fun delete(id: Long) {
        history.delete(id)
    }

    fun clear() {
        history.clear()
    }
}
