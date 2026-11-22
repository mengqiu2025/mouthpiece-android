package com.mouthpiece.app.vm.history

import com.mouthpiece.app.model.HistoryItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [HistoryFilter] 的纯 JVM 单测。
 *
 * 行为契约来自改写前的 `HistoryViewModel$items$1`：
 * 先「只看收藏」→ 再关键词匹配原话或回复（忽略大小写）→ 空白关键词不过滤 → 保持顺序。
 */
class HistoryFilterTest {

    @Test
    fun `空关键词不过滤 —— 返回全部且保持顺序`() {
        val items = sampleItems()
        assertEquals(items, HistoryFilter.apply(items, keyword = "", onlyFavorite = false))
        assertEquals(items, HistoryFilter.apply(items, keyword = "   ", onlyFavorite = false))
        assertEquals(items, HistoryFilter.apply(items, keyword = "\n\t", onlyFavorite = false))
    }

    @Test
    fun `空列表返回空列表`() {
        assertTrue(HistoryFilter.apply(emptyList(), keyword = "在吗", onlyFavorite = false).isEmpty())
        assertTrue(HistoryFilter.apply(emptyList(), keyword = "", onlyFavorite = true).isEmpty())
    }

    @Test
    fun `匹配原话`() {
        val items = sampleItems()
        val filtered = HistoryFilter.apply(items, keyword = "在吗", onlyFavorite = false)
        assertEquals(listOf(1L), filtered.map { it.id })
    }

    @Test
    fun `匹配回复`() {
        val items = sampleItems()
        val filtered = HistoryFilter.apply(items, keyword = "一起吃个饭", onlyFavorite = false)
        assertEquals(listOf(2L, 3L), filtered.map { it.id })
    }

    @Test
    fun `忽略大小写`() {
        val items = listOf(
            item(id = 1, incoming = "Hello World", reply = "OK 没问题"),
            item(id = 2, incoming = "你好", reply = "ok 收到"),
            item(id = 3, incoming = "无关", reply = "无关"),
        )
        assertEquals(listOf(1L), HistoryFilter.apply(items, "hello", onlyFavorite = false).map { it.id })
        // 大写关键词也能匹配回复里的小写内容，反之亦然
        assertEquals(listOf(1L, 2L), HistoryFilter.apply(items, "OK", onlyFavorite = false).map { it.id })
        assertEquals(listOf(1L, 2L), HistoryFilter.apply(items, "ok", onlyFavorite = false).map { it.id })
        // id=3 的原话与回复都不含关键词，不应命中
        assertTrue(HistoryFilter.apply(items, "OK", onlyFavorite = false).none { it.id == 3L })
    }

    @Test
    fun `只看收藏 —— 先过滤收藏再匹配关键词`() {
        val items = sampleItems()
        assertEquals(
            listOf(1L, 3L),
            HistoryFilter.apply(items, keyword = "", onlyFavorite = true).map { it.id },
        )
        assertEquals(
            listOf(3L),
            HistoryFilter.apply(items, keyword = "一起", onlyFavorite = true).map { it.id },
        )
    }

    @Test
    fun `无匹配返回空列表`() {
        assertTrue(HistoryFilter.apply(sampleItems(), keyword = "不存在的内容", onlyFavorite = false).isEmpty())
    }

    @Test
    fun `关键词前后空格不做 trim —— 与原实现一致`() {
        val items = sampleItems()
        // 原实现只判断 isBlank()，不会 trim 关键词；带空格的关键词按原样做子串匹配
        assertTrue(HistoryFilter.apply(items, keyword = " 在吗 ", onlyFavorite = false).isEmpty())
    }

    private fun sampleItems(): List<HistoryItem> = listOf(
        item(id = 1, incoming = "在吗", reply = "在的，怎么了", favorite = true),
        item(id = 2, incoming = "周末有空吗", reply = "有空，要不要一起吃个饭", favorite = false),
        item(id = 3, incoming = "晚上吃什么", reply = "都可以，一起吃个饭吧", favorite = true),
    )

    private fun item(
        id: Long,
        incoming: String,
        reply: String,
        favorite: Boolean = false,
    ): HistoryItem = HistoryItem(
        id = id,
        incoming = incoming,
        reply = reply,
        styleName = "高情商",
        createdAt = id * 1000,
        favorite = favorite,
    )
}
