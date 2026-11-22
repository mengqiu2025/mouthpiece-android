package com.mouthpiece.app.vm.generation

import com.mouthpiece.app.model.Reply
import com.mouthpiece.app.model.ReplyRequest
import com.mouthpiece.app.model.ReplySource
import com.mouthpiece.app.model.Scene
import com.mouthpiece.app.model.StylePreset
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Collections
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

/**
 * [GenerationCoordinator] 的纯 JVM 单测（不依赖 Android / Robolectric）。
 *
 * 覆盖拆分前 `MainViewModel.startGeneration` 里最难测的语义：
 * 并发、按风格顺序重排、单风格失败占位、取消透传、进度回调、错误聚合与缓存事实。
 */
class GenerationCoordinatorTest {

    // -----------------------------------------------------------------------
    // 并发与顺序
    // -----------------------------------------------------------------------

    @Test
    fun `并发执行 —— 所有风格同时开始而不是串行`() = runBlocking {
        val styleCount = 3
        val styleList = styles(styleCount)
        val started = CountDownLatch(styleCount)
        val maxConcurrent = AtomicInteger(0)
        val running = AtomicInteger(0)
        val allStartedTogether = AtomicBoolean(true)

        val coordinator = GenerationCoordinator({ _, style, _, _ ->
            val nowRunning = running.incrementAndGet()
            maxConcurrent.updateAndGet { current -> maxOf(current, nowRunning) }
            started.countDown()
            // 等所有风格都开始：串行实现会等超时，并发实现会立刻返回
            if (!started.await(5, TimeUnit.SECONDS)) allStartedTogether.set(false)
            running.decrementAndGet()
            aiOutcome(style)
        })

        val result = coordinator.run(requestOf(styleList), styleList, seed = 7, bypassCache = false)

        assertEquals(styleCount, result.replies.size)
        assertEquals(styleCount, maxConcurrent.get())
        assertTrue("所有风格应并发开始", allStartedTogether.get())
    }

    @Test
    fun `按风格顺序重排 —— 完成顺序与传入顺序相反`() = runBlocking {
        val styleList = styles(3)
        // styleIndex 0/1/2 分别等待 gates[2]/[1]/[0]，于是完成顺序是 2 → 1 → 0
        val gates = listOf(CompletableDeferred<Unit>(), CompletableDeferred<Unit>(), CompletableDeferred<Unit>())

        val coordinator = GenerationCoordinator({ _, style, _, _ ->
            val index = styleList.indexOfFirst { it.id == style.id }
            gates[styleList.size - 1 - index].await()
            aiOutcome(style)
        }, ioDispatcher = Dispatchers.Default)

        val releaser = launch(Dispatchers.Default) {
            delay(50)
            gates[0].complete(Unit)
            delay(50)
            gates[1].complete(Unit)
            delay(50)
            gates[2].complete(Unit)
        }

        val result = coordinator.run(requestOf(styleList), styleList, seed = 1, bypassCache = false)
        releaser.join()

        // 结果必须按传入的 styles 顺序，而不是完成顺序
        assertEquals(styleList.map { it.id }, result.replies.map { it.styleId })
    }

    // -----------------------------------------------------------------------
    // 单风格失败 / 错误聚合
    // -----------------------------------------------------------------------

    @Test
    fun `单风格异常 —— 该风格占位回复，其余风格正常，错误被记录`() = runBlocking {
        val styleList = styles(3)
        val coordinator = GenerationCoordinator({ _, style, _, _ ->
            if (style.id == styleList[1].id) throw IllegalStateException("网络超时")
            aiOutcome(style)
        }, ioDispatcher = Dispatchers.Default)

        val result = coordinator.run(requestOf(styleList), styleList, seed = 2, bypassCache = false)

        assertEquals(styleList.map { it.id }, result.replies.map { it.styleId })
        val fallback = result.replies[1]
        assertEquals("这次没生成出来，点「换一批」再试试。", fallback.text)
        assertEquals(ReplySource.LOCAL, fallback.source)
        assertEquals(styleList[1].id, fallback.styleId)
        assertEquals(styleList[1].name, fallback.styleName)
        assertEquals(listOf("网络超时"), result.errors)
        assertEquals("网络超时", result.firstError)
        // 其余风格仍拿到 AI 结果；本次不是全缓存
        assertTrue(result.hasAiReply)
        assertFalse(result.allFromCache)
    }

    @Test
    fun `错误去重 —— 多种风格报同样错时 firstError 只取一条`() = runBlocking {
        val styleList = styles(3)
        val coordinator = GenerationCoordinator({ _, _, _, _ ->
            throw IllegalStateException("AI 调用超时")
        }, ioDispatcher = Dispatchers.Default)

        val result = coordinator.run(requestOf(styleList), styleList, seed = 3, bypassCache = false)

        // 错误列表保存原始记录（3 条），展示层去重后只取第一条
        assertEquals(3, result.errors.size)
        assertEquals("AI 调用超时", result.firstError)
        // 全部失败 → 一条 AI 结果都没有
        assertFalse(result.hasAiReply)
    }

    @Test
    fun `无错误时不展示 aiError`() = runBlocking {
        val styleList = styles(2)
        val coordinator = GenerationCoordinator({ _, style, _, _ -> aiOutcome(style) })

        val result = coordinator.run(requestOf(styleList), styleList, seed = 4, bypassCache = false)

        assertTrue(result.errors.isEmpty())
        assertNull(result.firstError)
    }

    // -----------------------------------------------------------------------
    // 进度回调
    // -----------------------------------------------------------------------

    @Test
    fun `进度回调 —— 每次 done 加一，最后一次等于总数`() = runBlocking {
        val styleList = styles(3)
        val progress = CopyOnWriteArrayList<Pair<Int, Int>>()
        val coordinator = GenerationCoordinator({ _, style, _, _ -> aiOutcome(style) }, ioDispatcher = Dispatchers.Default)

        coordinator.run(
            request = requestOf(styleList),
            styles = styleList,
            seed = 5,
            bypassCache = false,
            onProgress = { done, total -> progress.add(done to total) },
        )

        assertEquals(3, progress.size)
        assertEquals(listOf(1, 2, 3), progress.map { it.first }.sorted())
        assertTrue(progress.all { it.second == 3 })
    }

    @Test
    fun `空风格列表 —— 不回调进度、返回空结果`() = runBlocking {
        var progressCalls = 0
        val coordinator = GenerationCoordinator({ _, style, _, _ -> aiOutcome(style) })

        val result = coordinator.run(
            request = requestOf(emptyList()),
            styles = emptyList(),
            seed = 0,
            bypassCache = false,
            onProgress = { _, _ -> progressCalls++ },
        )

        assertEquals(0, progressCalls)
        assertTrue(result.replies.isEmpty())
        assertFalse(result.hasAiReply)
        // 「全部缓存」要求至少有一条结果，空结果不算
        assertFalse(result.allFromCache)
    }

    // -----------------------------------------------------------------------
    // 缓存 / 计费事实
    // -----------------------------------------------------------------------

    @Test
    fun `全部命中缓存 —— allFromCache 为 true`() = runBlocking {
        val styleList = styles(2)
        val coordinator = GenerationCoordinator({ _, style, _, _ ->
            StyleOutcome(reply = aiReply(style), error = null, fromCache = true)
        })

        val result = coordinator.run(requestOf(styleList), styleList, seed = 6, bypassCache = false)

        assertTrue(result.allFromCache)
        // 缓存里可以是 AI 结果，但计费判定会因「全缓存」而不扣（见 QuotaBilling）
        assertTrue(result.hasAiReply)
    }

    @Test
    fun `混合缓存与实时结果 —— allFromCache 为 false`() = runBlocking {
        val styleList = styles(2)
        val coordinator = GenerationCoordinator({ _, style, _, _ ->
            StyleOutcome(reply = aiReply(style), error = null, fromCache = style.id == styleList[0].id)
        })

        val result = coordinator.run(requestOf(styleList), styleList, seed = 7, bypassCache = true)

        assertFalse(result.allFromCache)
        assertTrue(result.hasAiReply)
    }

    @Test
    fun `离线兜底结果 —— 有回复但不是 AI 结果`() = runBlocking {
        val styleList = styles(2)
        val coordinator = GenerationCoordinator({ _, style, _, _ ->
            StyleOutcome(reply = localReply(style), error = null, fromCache = false)
        })

        val result = coordinator.run(requestOf(styleList), styleList, seed = 8, bypassCache = false)

        assertFalse(result.allFromCache)
        assertFalse(result.hasAiReply)
        assertNull(result.firstError)
    }

    // -----------------------------------------------------------------------
    // 入参透传
    // -----------------------------------------------------------------------

    @Test
    fun `入参透传 —— 每种风格都收到同一 request、seed 与 bypassCache`() = runBlocking {
        val styleList = styles(3)
        val request = requestOf(styleList)
        val seenRequests = Collections.synchronizedList(mutableListOf<ReplyRequest>())
        val seenCalls = Collections.synchronizedList(mutableListOf<Triple<String, Int, Boolean>>())
        val coordinator = GenerationCoordinator({ req, style, seed, bypassCache ->
            seenRequests.add(req)
            seenCalls.add(Triple(style.id, seed, bypassCache))
            aiOutcome(style)
        }, ioDispatcher = Dispatchers.Default)

        val result = coordinator.run(request, styleList, seed = 42, bypassCache = true)

        assertTrue(result.errors.isEmpty())
        assertEquals(styleList.map { it.id }.toSet(), seenCalls.map { it.first }.toSet())
        assertTrue(seenCalls.all { it.second == 42 })
        assertTrue(seenCalls.all { it.third })
        assertTrue(seenRequests.all { it === request })
    }

    // -----------------------------------------------------------------------
    // 取消语义
    // -----------------------------------------------------------------------

    @Test
    fun `取消透传 —— 外部取消后整个生成被取消，不会走完成路径`() = runBlocking {
        val styleList = styles(2)
        val started = CompletableDeferred<Unit>()
        val never = CompletableDeferred<Unit>()
        val completedNormally = AtomicBoolean(false)

        val coordinator = GenerationCoordinator({ _, _, _, _ ->
            started.complete(Unit)
            never.await() // 一直挂起，等待被取消
            error("不可达")
        }, ioDispatcher = Dispatchers.Default)

        val job = launch(Dispatchers.Default) {
            coordinator.run(requestOf(styleList), styleList, seed = 9, bypassCache = false)
            completedNormally.set(true)
        }

        started.await()
        job.cancelAndJoin()

        assertTrue(job.isCancelled)
        assertFalse("取消后不应再走完成路径（不能静默成功）", completedNormally.get())
    }

    @Test
    fun `生成器抛 CancellationException 时不被包装成占位回复`() = runBlocking {
        val styleList = styles(1)
        val coordinator = GenerationCoordinator({ _, _, _, _ ->
            throw kotlinx.coroutines.CancellationException("内部取消")
        })

        // 与原实现一致：CancellationException 原样抛出，不会被 runCatching 转成
        // 「这次没生成出来」占位回复；父协程未取消时该风格没有结果。
        val result = coordinator.run(requestOf(styleList), styleList, seed = 10, bypassCache = false)

        assertTrue(result.replies.isEmpty())
        assertFalse(result.allFromCache)
        assertTrue("取消异常不应被记录成普通错误", result.errors.isEmpty())
    }

    // -----------------------------------------------------------------------
    // 测试数据
    // -----------------------------------------------------------------------

    private fun styles(count: Int): List<StylePreset> = (0 until count).map { index ->
        StylePreset(
            id = "style_$index",
            name = "风格$index",
            emoji = "🙂",
            scene = Scene.GENERAL,
            tagline = "测试风格$index",
            systemPrompt = "prompt$index",
        )
    }

    private fun requestOf(styles: List<StylePreset>): ReplyRequest = ReplyRequest(
        incoming = "在吗",
        styles = styles,
        strength = 3,
        persona = null,
        extraHint = "",
    )

    private fun aiReply(style: StylePreset): Reply = Reply(
        styleId = style.id,
        styleName = style.name,
        emoji = style.emoji,
        text = "AI 回复 ${style.id}",
        source = ReplySource.AI,
    )

    private fun localReply(style: StylePreset): Reply = Reply(
        styleId = style.id,
        styleName = style.name,
        emoji = style.emoji,
        text = "离线回复 ${style.id}",
        source = ReplySource.LOCAL,
    )

    private fun aiOutcome(style: StylePreset): StyleOutcome =
        StyleOutcome(reply = aiReply(style), error = null)
}
