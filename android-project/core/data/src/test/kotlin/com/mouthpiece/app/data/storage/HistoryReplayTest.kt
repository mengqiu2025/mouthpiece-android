package com.mouthpiece.app.data.storage

import com.mouthpiece.app.model.HistoryItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 「加载前变更重放」的回归测试。
 *
 * 覆盖异步加载引入的纯逻辑：按序生效、重复操作、clear 之后继续变更、
 * id 单调递增、内存态上限，以及「没有变更时不裁剪加载结果」。
 */
class HistoryReplayTest {

    private fun item(
        id: Long,
        incoming: String = "原话$id",
        reply: String = "回复$id",
        favorite: Boolean = false,
    ) = HistoryItem(
        id = id,
        incoming = incoming,
        reply = reply,
        styleName = "职场得体",
        createdAt = id,
        favorite = favorite,
    )

    /** 从 [start] 开始递增的 id 分配器，模拟 HistoryStore 里从存量最大值起步的计数器。 */
    private fun ids(start: Long): () -> Long {
        var next = start
        return {
            next += 1
            next
        }
    }

    /** 用「从 base 最大 id 起步」的分配器重放，时间戳固定，便于断言。 */
    private fun replay(
        base: List<HistoryItem>,
        ops: List<HistoryOp>,
        maxItems: Int = 500,
    ) = HistoryReplay.replay(
        base = base,
        ops = ops,
        newId = ids(base.maxOfOrNull { it.id } ?: 0L),
        now = 1_000L,
        maxItems = maxItems,
    )

    @Test
    fun `空基线重放新增得到一条未收藏的新条目`() {
        val result = replay(emptyList(), listOf(HistoryOp.Add("在吗", "在的", "职场得体")))

        assertEquals(1, result.size)
        assertEquals(1L, result[0].id)
        assertEquals("在吗", result[0].incoming)
        assertEquals("在的", result[0].reply)
        assertEquals("职场得体", result[0].styleName)
        assertEquals(1_000L, result[0].createdAt)
        assertFalse(result[0].favorite)
    }

    @Test
    fun `多条新增按记录顺序前插（后记录的在前）`() {
        val result = replay(
            emptyList(),
            listOf(HistoryOp.Add("a", "ra", "s"), HistoryOp.Add("b", "rb", "s")),
        )

        assertEquals(listOf("b", "a"), result.map { it.incoming })
        assertEquals(listOf(2L, 1L), result.map { it.id })
    }

    @Test
    fun `重放保留加载出来的存量历史`() {
        val base = listOf(item(7), item(8))

        val result = replay(base, listOf(HistoryOp.Add("新", "回复", "s")))

        assertEquals(3, result.size)
        assertEquals("新", result[0].incoming)
        assertEquals(listOf(7L, 8L), result.drop(1).map { it.id })
    }

    @Test
    fun `混合变更严格按记录顺序生效`() {
        val base = listOf(item(1), item(2), item(3))
        val ops = listOf(
            HistoryOp.Delete(2),
            HistoryOp.Add("新", "回复", "s"),
            HistoryOp.ToggleFavoriteById(3),
        )

        val result = replay(base, ops)

        assertEquals(listOf("新", "原话1", "原话3"), result.map { it.incoming })
        assertEquals(listOf(4L, 1L, 3L), result.map { it.id })
        assertFalse(result[0].favorite)
        assertFalse(result[1].favorite)
        assertTrue(result[2].favorite)
    }

    @Test
    fun `clear 清空存量且之后的变更照常生效`() {
        val result = replay(
            base = listOf(item(1), item(2)),
            ops = listOf(HistoryOp.Clear, HistoryOp.Add("清空后", "回复", "s")),
        )

        assertEquals(listOf("清空后"), result.map { it.incoming })
    }

    @Test
    fun `按内容收藏：条目不存在时新建并置顶收藏`() {
        val base = listOf(item(1))

        val result = replay(
            base,
            listOf(HistoryOp.ToggleFavoriteByContent("在吗", "在的", "职场得体")),
        )

        assertEquals(2, result.size)
        assertEquals("在吗", result[0].incoming)
        assertEquals(2L, result[0].id)
        assertTrue(result[0].favorite)
    }

    @Test
    fun `按内容收藏：条目存在时只翻转收藏且不新建`() {
        val base = listOf(item(5, incoming = "在吗", reply = "在的"))

        val result = replay(
            base,
            listOf(HistoryOp.ToggleFavoriteByContent("在吗", "在的", "职场得体")),
        )

        assertEquals(1, result.size)
        assertEquals(5L, result[0].id)
        assertTrue(result[0].favorite)
    }

    @Test
    fun `连续两次按内容收藏回到原状态（重复操作不合并）`() {
        val base = listOf(item(5, incoming = "在吗", reply = "在的"))
        val toggle = HistoryOp.ToggleFavoriteByContent("在吗", "在的", "s")

        val result = replay(base, listOf(toggle, toggle))

        assertEquals(1, result.size)
        assertFalse(result[0].favorite)
    }

    @Test
    fun `按 id 删除只移除目标条目`() {
        val result = replay(
            base = listOf(item(1), item(2), item(3)),
            ops = listOf(HistoryOp.Delete(2)),
        )

        assertEquals(listOf(1L, 3L), result.map { it.id })
    }

    @Test
    fun `新增条目的 id 从存量最大值继续单调递增`() {
        val base = listOf(item(10))
        val ops = listOf(
            HistoryOp.Add("a", "ra", "s"),
            HistoryOp.Add("b", "rb", "s"),
            HistoryOp.Add("c", "rc", "s"),
        )

        val result = replay(base, ops)

        // 列表最前的是最后新增的，id 也最大
        assertEquals(listOf(13L, 12L, 11L, 10L), result.map { it.id })
    }

    @Test
    fun `有变更时结果裁剪到 maxItems`() {
        val base = listOf(item(3), item(2), item(1))

        val result = replay(base, listOf(HistoryOp.Add("新", "回复", "s")), maxItems = 3)

        assertEquals(3, result.size)
        assertEquals(listOf("新", "原话3", "原话2"), result.map { it.incoming })
    }

    @Test
    fun `没有变更时原样返回加载结果，不裁剪`() {
        val base = (1L..5L).map { item(it) }

        val result = replay(base, emptyList(), maxItems = 3)

        assertEquals(base, result)
    }
}
