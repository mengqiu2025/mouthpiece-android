package com.mouthpiece.app.vm.history

import com.mouthpiece.app.model.HistoryItem

/**
 * 历史搜索 / 收藏筛选（纯函数，无 Android、无协程）。
 *
 * 行为逐条对齐改写前的 `HistoryViewModel$items$1`：
 * 1. 先按「只看收藏」过滤；
 * 2. 再按关键词匹配「原话或回复」，忽略大小写；
 * 3. 关键词为空 / 全空白时不过滤（关键词不做 trim，与原实现一致）；
 * 4. 保持输入顺序（不重排）。
 *
 * 抽成纯函数的目的：过滤发生在 [kotlinx.coroutines.Dispatchers.Default] 上，
 * 且可以直接在 JVM 单测里覆盖边界。
 */
object HistoryFilter {

    fun apply(
        items: List<HistoryItem>,
        keyword: String,
        onlyFavorite: Boolean,
    ): List<HistoryItem> = items.asSequence()
        // 先只看收藏
        .filter { !onlyFavorite || it.favorite }
        // 再关键词匹配原话或回复（忽略大小写；空白关键词不过滤）
        .filter { item ->
            keyword.isBlank() ||
                item.incoming.contains(keyword, ignoreCase = true) ||
                item.reply.contains(keyword, ignoreCase = true)
        }
        .toList()
}
