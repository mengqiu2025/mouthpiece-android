package com.mouthpiece.app.data.storage

import android.content.Context
import com.mouthpiece.app.model.HistoryItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

/**
 * 历史记录持久化（内存态 + 异步加载 + 防抖落盘）。
 *
 * 为什么不放 SharedPreferences：条数多、单条大，且需要「不能丢」的保障。
 * 具体策略：
 * 1. 主文件 `history.json`，备份 `history.json.bak`，读写细节见 [HistoryFileStore]
 * 2. 写入走「写临时文件 → 旧文件转备份 → 改名替换」的原子流程
 * 3. 500 ms 防抖合并写请求，避免连续操作频繁落盘
 * 4. 主动 [flush] 由 `Application.onTrimMemory(TRIM_MEMORY_UI_HIDDEN)` 触发
 *
 * 为什么加载要异步：本类在 `Application.onCreate()` 的主线程上构造，而历史最多
 * 500 条、单条可达 6000 字，同步读盘 + JSON 解析会拖慢冷启动。现在构造时把加载
 * 丢到 [Dispatchers.IO]，[items] 先发布空列表，读完再发布真实数据 —— 加载完成前
 * [items] 为空是允许的，UI 会收到一次空列表、随后收到真实列表。
 *
 * 加载窗口里的写操作为什么要排队：此时内存基线还没就位，直接落盘会把旧历史覆盖
 * 掉。所以 add / toggleFavorite / delete / clear 先记进 [HistoryPendingOps]；
 * 加载线程发布前把队列一次性取走、按序重放到读出来的基线上（[HistoryReplay]），
 * 再统一安排一次落盘 —— 一次变更都不丢，且只多一次落盘。
 *
 * 编解码见 [HistoryCodec]，纯函数变换见 [HistoryMutations]。
 */
class HistoryStore(context: Context) {

    private val files = HistoryFileStore(context.filesDir)
    private val io = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val pendingWrite = MutableStateFlow<List<HistoryItem>?>(null)

    /**
     * 「是否已加载 / 排队变更 / 内存态发布」的临界区。
     *
     * 加载完成在 IO 线程，写操作在主线程，二者必须原子：否则「加载线程取走队列后、
     * 发布内存态前」进来的写会落到旧内存态上、被随后的发布覆盖掉。锁内只做列表
     * 拷贝与状态发布，不做任何 IO。
     */
    private val stateLock = ReentrantLock()
    private var loaded = false
    private val pendingOps = HistoryPendingOps()

    private val _items = MutableStateFlow<List<HistoryItem>>(emptyList())
    val items: StateFlow<List<HistoryItem>> = _items.asStateFlow()

    /** 从已加载数据里的最大 id 起步，保证单调递增（加载窗口内不分配 id）。 */
    private val idCounter = AtomicLong(0L)

    init {
        // 防抖写：只有「确实写成功」且「期间没有新的写请求」才清空待写队列
        io.launch {
            pendingWrite.filterNotNull().collectLatest { list ->
                delay(WRITE_DEBOUNCE_MS)
                val persisted = runCatching { files.write(HistoryCodec.encode(list)) }.isSuccess
                if (persisted && pendingWrite.value === list) {
                    pendingWrite.value = null
                }
            }
        }
        // 异步加载。加载失败（目录不可读等少见情况）退化为空列表继续，绝不能
        // 让协程异常终止 —— 那样 `loaded` 永远是 false，后续写操作会一直排队、永不落盘。
        io.launch {
            val loadedItems = runCatching { files.load() }.getOrDefault(emptyList())
            publishLoaded(loadedItems)
        }
    }

    private fun nextId(): Long = idCounter.incrementAndGet()

    // -----------------------------------------------------------------------
    // 加载
    // -----------------------------------------------------------------------

    /**
     * 加载完成：校准 id 计数 → 取走排队变更并按序重放 → 发布内存态。
     *
     * 有待重放变更时安排一次防抖落盘：这些变更在加载窗口里从未落过盘
     * （那会覆盖旧历史），重放后的整体才是正确的新状态。
     */
    private fun publishLoaded(loadedItems: List<HistoryItem>) {
        stateLock.withLock {
            val maxLoadedId = loadedItems.maxOfOrNull { it.id } ?: 0L
            idCounter.updateAndGet { current -> maxOf(current, maxLoadedId) }

            val replayOps = pendingOps.drain()
            // 重放理论上不会失败；万一失败（如极端 OOM）也要照常发布加载结果并把
            // `loaded` 置位 —— 否则队列永远排不满、后续写操作永不落盘，比丢几条
            // 排队变更更糟。失败时退回「只加载存量」，保证存储可用。
            val replayed = runCatching {
                HistoryReplay.replay(
                    base = loadedItems,
                    ops = replayOps,
                    newId = ::nextId,
                    now = System.currentTimeMillis(),
                    maxItems = MAX_ITEMS,
                )
            }.getOrElse { loadedItems }

            loaded = true
            _items.value = replayed
            if (replayOps.isNotEmpty()) {
                pendingWrite.value = replayed
            }
        }
    }

    // -----------------------------------------------------------------------
    // 读取
    // -----------------------------------------------------------------------

    /**
     * 是否已有同 `(incoming, reply)` 的历史。
     *
     * 加载完成前内存基线未知：这里用「空基线 + 已排队变更」做一次预测，至少保证
     * 加载窗口内刚 add 过的内容不会被重复插入；存量历史要等加载完成才能判断。
     */
    fun exists(incoming: String, reply: String): Boolean = stateLock.withLock {
        val snapshot = if (loaded) {
            _items.value
        } else {
            HistoryReplay.replay(
                base = emptyList(),
                ops = pendingOps.snapshot(),
                newId = { 0L },
                now = 0L,
                maxItems = MAX_ITEMS,
            )
        }
        snapshot.any { it.incoming == incoming && it.reply == reply }
    }

    // -----------------------------------------------------------------------
    // 写入
    // -----------------------------------------------------------------------

    /** 已加载路径的落点：更新内存态 + 投递防抖写请求。调用方必须持有 [stateLock]。 */
    private fun writeLocked(next: List<HistoryItem>) {
        val trimmed = next.take(MAX_ITEMS)
        _items.value = trimmed
        pendingWrite.value = trimmed
    }

    /**
     * 立即落盘（如果还有待写内容）。由 `Application` 在退到后台时调用。
     *
     * 原语义保持不变：最多等 [FLUSH_LOCK_TIMEOUT_MS] 拿写锁，拿不到就放弃
     * （交给防抖写入器）；拿到锁就执行一次写入并清空待写状态。加载完成前没有
     * 待写内容（变更都还在排队），这里直接返回。
     */
    fun flush() {
        val value = pendingWrite.value ?: return

        // 编码失败（理论上只有极端内存问题）不抛出：flush 在 onTrimMemory 的主线程
        // 调用，保持待写状态等下一次重试，而不是让应用崩掉。
        val content = runCatching { HistoryCodec.encode(value) }.getOrNull() ?: return

        val wrote = files.tryWrite(content, FLUSH_LOCK_TIMEOUT_MS)
        if (wrote && pendingWrite.value === value) {
            pendingWrite.value = null
        }
    }

    // -----------------------------------------------------------------------
    // 变更
    // -----------------------------------------------------------------------

    /** 新增一条历史（新条目排在最前）。 */
    fun add(incoming: String, reply: String, styleName: String) {
        stateLock.withLock {
            if (loaded) {
                val item = HistoryItem(
                    id = nextId(),
                    incoming = incoming,
                    reply = reply,
                    styleName = styleName,
                    createdAt = System.currentTimeMillis(),
                    favorite = false,
                )
                writeLocked(listOf(item) + _items.value)
            } else {
                // 基线未就位：先排队，加载完成后按序重放（id / 时间戳在重放时分配）
                pendingOps.record(HistoryOp.Add(incoming, reply, styleName))
            }
        }
    }

    /**
     * 按内容切换收藏。
     *
     * 加载完成前变更只能排队，返回值按「空基线 + 已排队变更」预测 —— 真实结果
     * 取决于尚未加载的存量数据，可能要等 [items] 更新后才准确（窗口只有一次
     * 读盘的时间）。
     *
     * @return 切换**之后**的收藏状态
     */
    fun toggleFavorite(incoming: String, reply: String, styleName: String): Boolean =
        stateLock.withLock {
            if (loaded) {
                val next = HistoryMutations.toggleFavorite(
                    items = _items.value,
                    incoming = incoming,
                    reply = reply,
                    styleName = styleName,
                    newId = ::nextId,
                    now = System.currentTimeMillis(),
                )
                writeLocked(next)
                next.firstOrNull { it.incoming == incoming && it.reply == reply }?.favorite == true
            } else {
                pendingOps.record(HistoryOp.ToggleFavoriteByContent(incoming, reply, styleName))
                HistoryReplay.replay(
                    base = emptyList(),
                    ops = pendingOps.snapshot(),
                    newId = { 0L },
                    now = 0L,
                    maxItems = MAX_ITEMS,
                ).firstOrNull { it.incoming == incoming && it.reply == reply }?.favorite == true
            }
        }

    /** 按 id 切换收藏（历史列表页用）。 */
    fun toggleFavorite(id: Long) {
        stateLock.withLock {
            if (loaded) {
                writeLocked(_items.value.map { if (it.id == id) it.copy(favorite = !it.favorite) else it })
            } else {
                pendingOps.record(HistoryOp.ToggleFavoriteById(id))
            }
        }
    }

    fun delete(id: Long) {
        stateLock.withLock {
            if (loaded) {
                writeLocked(_items.value.filterNot { it.id == id })
            } else {
                pendingOps.record(HistoryOp.Delete(id))
            }
        }
    }

    fun clear() {
        stateLock.withLock {
            if (loaded) {
                writeLocked(emptyList())
            } else {
                pendingOps.record(HistoryOp.Clear)
            }
        }
    }

    companion object {
        const val MAX_ITEMS = 500
        const val WRITE_DEBOUNCE_MS = 500L
        const val FLUSH_LOCK_TIMEOUT_MS = 50L
    }
}
