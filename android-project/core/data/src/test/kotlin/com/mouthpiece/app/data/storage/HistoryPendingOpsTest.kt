package com.mouthpiece.app.data.storage

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 加载前变更队列的回归测试。
 *
 * 覆盖异步加载引入的纯逻辑：记录顺序、一次性取走、取走后可继续记录、
 * 重复操作不合并、快照不影响队列。
 */
class HistoryPendingOpsTest {

    private val addA = HistoryOp.Add("a", "ra", "s")
    private val addB = HistoryOp.Add("b", "rb", "s")

    @Test
    fun `初始没有排队变更`() {
        val queue = HistoryPendingOps()

        assertTrue(queue.isEmpty)
        assertEquals(0, queue.size)
    }

    @Test
    fun `按记录顺序保存`() {
        val queue = HistoryPendingOps()
        queue.record(addA)
        queue.record(HistoryOp.Clear)
        queue.record(addB)

        assertEquals(listOf(addA, HistoryOp.Clear, addB), queue.snapshot())
    }

    @Test
    fun `drain 按顺序取走全部变更并清空队列`() {
        val queue = HistoryPendingOps()
        queue.record(addA)
        queue.record(addB)

        assertEquals(listOf(addA, addB), queue.drain())
        assertTrue(queue.isEmpty)
        assertEquals(0, queue.size)
        assertEquals(emptyList<HistoryOp>(), queue.drain())
    }

    @Test
    fun `drain 之后可以继续记录新变更`() {
        val queue = HistoryPendingOps()
        queue.record(addA)
        queue.drain()

        queue.record(addB)
        assertEquals(listOf(addB), queue.snapshot())
    }

    @Test
    fun `重复的 toggle 不合并`() {
        val queue = HistoryPendingOps()
        val toggle = HistoryOp.ToggleFavoriteByContent("a", "ra", "s")
        queue.record(toggle)
        queue.record(toggle)

        assertEquals(2, queue.size)
        assertEquals(listOf(toggle, toggle), queue.drain())
    }

    @Test
    fun `snapshot 不影响队列`() {
        val queue = HistoryPendingOps()
        queue.record(addA)

        val snapshot = queue.snapshot()

        assertEquals(1, queue.size)
        assertFalse(queue.isEmpty)
        assertEquals(listOf(addA), snapshot)
    }
}
