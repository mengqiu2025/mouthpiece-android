package com.mouthpiece.app.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mouthpiece.app.data.storage.HistoryStore
import com.mouthpiece.app.model.HistoryItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/**
 * 历史页状态：搜索词 + 「只看收藏」筛选后的列表。
 *
 * 过滤逻辑逐条对齐反编译产物 `HistoryViewModel$items$1`：
 * 先按「只看收藏」过滤，再按关键词（原话或回复，忽略大小写）过滤；
 * 关键词为空/全空白时不过滤。
 */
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
        list.asSequence()
            .filter { !onlyFav || it.favorite }
            .filter {
                keyword.isBlank() ||
                    it.incoming.contains(keyword, ignoreCase = true) ||
                    it.reply.contains(keyword, ignoreCase = true)
            }
            .toList()
    }.stateIn(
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
