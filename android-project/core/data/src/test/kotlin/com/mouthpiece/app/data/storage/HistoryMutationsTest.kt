package com.mouthpiece.app.data.storage

import com.mouthpiece.app.model.HistoryItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [HistoryMutations] 的语义回归测试。
 *
 * 异步加载的重放路径直接复用了它（见 [HistoryReplay]），所以这里把「按内容切换
 * 收藏」的既有语义固定下来：条目不存在 → 新建并置顶为已收藏；条目存在 → 只翻转
 * 目标条目；匹配只看 `(incoming, reply)`，与风格名无关；原列表不可变。
 */
class HistoryMutationsTest {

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

    @Test
    fun `条目不存在时新建并置顶为已收藏`() {
        val base = listOf(item(1), item(2))

        val result = HistoryMutations.toggleFavorite(
            items = base,
            incoming = "在吗",
            reply = "在的",
            styleName = "职场得体",
            newId = { 9L },
            now = 123L,
        )

        assertEquals(3, result.size)
        assertEquals(9L, result[0].id)
        assertEquals("在吗", result[0].incoming)
        assertEquals("在的", result[0].reply)
        assertEquals("职场得体", result[0].styleName)
        assertEquals(123L, result[0].createdAt)
        assertTrue(result[0].favorite)
        // 存量条目原样留在后面
        assertEquals(base, result.drop(1))
    }

    @Test
    fun `条目存在时只翻转目标条目的收藏`() {
        val base = listOf(
            item(1, incoming = "在吗", reply = "在的"),
            item(2),
        )

        val result = HistoryMutations.toggleFavorite(
            items = base,
            incoming = "在吗",
            reply = "在的",
            styleName = "别的风格",
            newId = { error("条目已存在，不应新建") },
            now = 0L,
        )

        assertEquals(2, result.size)
        assertEquals(1L, result[0].id)
        assertTrue(result[0].favorite)
        // 匹配只看 (incoming, reply)，原有风格名不被覆盖
        assertEquals("职场得体", result[0].styleName)
        assertFalse(result[1].favorite)
    }

    @Test
    fun `连续翻转两次回到原状态`() {
        val base = listOf(item(1, incoming = "在吗", reply = "在的", favorite = true))

        val once = HistoryMutations.toggleFavorite(
            items = base,
            incoming = "在吗",
            reply = "在的",
            styleName = "职场得体",
            newId = { 0L },
            now = 0L,
        )
        val twice = HistoryMutations.toggleFavorite(
            items = once,
            incoming = "在吗",
            reply = "在的",
            styleName = "职场得体",
            newId = { 0L },
            now = 0L,
        )

        assertFalse(once[0].favorite)
        assertTrue(twice[0].favorite)
    }

    @Test
    fun `变换不修改原列表`() {
        val base = listOf(item(1))

        HistoryMutations.toggleFavorite(
            items = base,
            incoming = "新",
            reply = "回复",
            styleName = "职场得体",
            newId = { 5L },
            now = 1L,
        )

        assertEquals(1, base.size)
        assertEquals(1L, base[0].id)
        assertFalse(base[0].favorite)
    }
}
