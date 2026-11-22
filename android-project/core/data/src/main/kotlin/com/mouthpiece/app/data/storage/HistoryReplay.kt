package com.mouthpiece.app.data.storage

import com.mouthpiece.app.model.HistoryItem

/**
 * 把「加载完成前排队的历史变更」按序重放到读出来的基线上。
 *
 * 抽成纯函数的原因：这是异步加载最容易出错的逻辑（顺序、重复操作、clear、
 * id 单调递增、500 条上限），不碰文件 / 协程 / Android 之后可以在 JVM 单测里
 * 直接回归。id 分配器与时间戳从外部注入，测试给固定值即可。
 *
 * 复用 [HistoryMutations] 的收藏变换，保证「重放路径」与「加载完成后的直接变更
 * 路径」是同一套语义。
 */
object HistoryReplay {

    /**
     * 按顺序应用 [ops]。
     *
     * @param base     加载出来的存量历史（可能是空列表）
     * @param newId    id 分配器；[HistoryStore] 传入「从存量最大 id 起步」的计数器
     * @param now      时间戳。加载窗口只有一次读盘的时间，重放统一取加载完成时刻；
     *                 新增条目都排在最前且属同一毫秒，落盘再读回时稳定排序仍保持
     *                 记录顺序，所以不会打乱「新条目在最前」
     * @param maxItems 内存态条数上限（[HistoryStore.MAX_ITEMS]）
     *
     * 每个变更后都裁剪到 [maxItems]，与「加载已完成时每次变更都走 `write()` 并
     * `take(MAX_ITEMS)`」逐条对齐（加载窗口里通常只有 0~2 条变更，多几次裁剪忽略
     * 不计）。[ops] 为空时原样返回 [base]：加载本身不裁剪，与原实现的读取语义一致。
     */
    fun replay(
        base: List<HistoryItem>,
        ops: List<HistoryOp>,
        newId: () -> Long,
        now: Long,
        maxItems: Int,
    ): List<HistoryItem> {
        if (ops.isEmpty()) return base

        var items = base
        for (op in ops) {
            val next = when (op) {
                is HistoryOp.Add -> listOf(
                    HistoryItem(
                        id = newId(),
                        incoming = op.incoming,
                        reply = op.reply,
                        styleName = op.styleName,
                        createdAt = now,
                        favorite = false,
                    ),
                ) + items

                is HistoryOp.ToggleFavoriteByContent -> HistoryMutations.toggleFavorite(
                    items = items,
                    incoming = op.incoming,
                    reply = op.reply,
                    styleName = op.styleName,
                    newId = newId,
                    now = now,
                )

                is HistoryOp.ToggleFavoriteById -> items.map { item ->
                    if (item.id == op.id) item.copy(favorite = !item.favorite) else item
                }

                is HistoryOp.Delete -> items.filterNot { it.id == op.id }

                HistoryOp.Clear -> emptyList()
            }
            items = next.take(maxItems)
        }
        return items
    }
}
