package com.mouthpiece.app.data.storage

/**
 * 加载完成前排队的一次历史变更。
 *
 * 为什么是「声明式操作」而不是直接算好的 [com.mouthpiece.app.model.HistoryItem]：
 * 加载没完成时既不知道内存基线，也不知道 id 该从多少起步；只记「用户做了什么」，
 * 等基线就位再重放（见 [HistoryReplay]），才能既保住旧历史、又保证 id 单调递增。
 */
sealed class HistoryOp {

    /** 新增一条历史（重放时排到最前）。 */
    data class Add(
        val incoming: String,
        val reply: String,
        val styleName: String,
    ) : HistoryOp()

    /** 按 `(incoming, reply)` 内容切换收藏；不存在时新建一条并置为已收藏。 */
    data class ToggleFavoriteByContent(
        val incoming: String,
        val reply: String,
        val styleName: String,
    ) : HistoryOp()

    /** 按 id 切换收藏（历史列表页用）。 */
    data class ToggleFavoriteById(val id: Long) : HistoryOp()

    /** 按 id 删除。 */
    data class Delete(val id: Long) : HistoryOp()

    /** 清空全部。 */
    data object Clear : HistoryOp()
}

/**
 * 加载完成前的变更队列：先进先出，重放时按记录顺序应用。
 *
 * 抽成独立对象的理由：这是「异步加载不能丢写」的核心语义。不依赖协程 / 文件 /
 * Android 之后，可以在 JVM 单测里直接验证顺序、取走、重复操作不合并等行为。
 *
 * 线程安全：本类**不加锁**，由 [HistoryStore] 的同一把状态锁保护 ——「判断是否
 * 已加载」与「入队」必须在同一次临界区里完成，否则加载线程可能在两者之间取走队列。
 */
class HistoryPendingOps {

    private val ops = ArrayList<HistoryOp>()

    val size: Int get() = ops.size

    val isEmpty: Boolean get() = ops.isEmpty()

    /** 记一次变更。**不去重**：连续两次 toggle 就是两次翻转，语义不能合并。 */
    fun record(op: HistoryOp) {
        ops.add(op)
    }

    /**
     * 取走全部排队变更并清空队列。
     *
     * 用「取走」而不是「读取」：重放只能发生一次，重复应用会让 toggle / delete
     * 这类非幂等操作的结果出错。
     */
    fun drain(): List<HistoryOp> {
        if (ops.isEmpty()) return emptyList()
        val drained = ArrayList<HistoryOp>(ops)
        ops.clear()
        return drained
    }

    /** 只读快照（加载完成前做预测查询用，不影响队列）。 */
    fun snapshot(): List<HistoryOp> = ArrayList(ops)
}
