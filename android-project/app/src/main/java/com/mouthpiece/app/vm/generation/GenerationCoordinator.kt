package com.mouthpiece.app.vm.generation

import com.mouthpiece.app.model.Reply
import com.mouthpiece.app.model.ReplyRequest
import com.mouthpiece.app.model.ReplySource
import com.mouthpiece.app.model.StylePreset
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** 单风格生成调用：返回该风格的结果事实（测试里注入 fake，主流程由 :core:data 仓储提供）。 */
typealias GenerateCall = suspend (ReplyRequest, StylePreset, Int, Boolean) -> StyleOutcome

/**
 * 「一次生成请求 × 多个风格」的并发编排（纯 Kotlin，不依赖 Android）。
 *
 * 职责：
 * 1. 每种风格各起一个协程并发调用 [generate]（默认在 [Dispatchers.IO]）；
 * 2. 完成顺序不定，收集后按 `styles` 顺序重排（用 `styleId` 对齐）；
 * 3. 单风格失败不中断整体 —— 该风格给一条占位回复，错误消息单独记录；
 * 4. 取消必须透传：`CancellationException` 原样抛出，不能当成普通失败吞掉
 *    （否则「换一批」取消上一次请求会变成静默成功）；
 * 5. 「已完成数 / 总数」在锁内回调，供 UI 更新进度。
 *
 * 计费判定不在这里做（见 `:core:domain` 的 `QuotaBilling`），本类只负责把判定所需
 * 事实（[GenerationResult.allFromCache]、[GenerationResult.hasAiReply]）带出去。
 *
 * 行为契约见 `docs/05` §5.2，并与拆分前 `MainViewModel.startGeneration` 的
 * 协程主体逐条对齐。
 */
class GenerationCoordinator(
    /** 单风格生成调用，入参为 `(request, style, seed, bypassCache)`。 */
    private val generate: GenerateCall,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {

    /**
     * 并发跑完所有风格并按序汇总。
     *
     * @param onProgress 每完成一种风格回调一次 `(已完成数, 总数)`；在收集锁内同步回调。
     * @return 按 `styles` 顺序排列的回复、原始错误列表（未去重）、缓存事实。
     * @throws CancellationException 父协程被取消时透传（不返回结果、不产生占位回复）。
     */
    suspend fun run(
        request: ReplyRequest,
        styles: List<StylePreset>,
        seed: Int,
        bypassCache: Boolean,
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> },
    ): GenerationResult {
        val collected = mutableListOf<StyleOutcome>()
        val errors = mutableListOf<String>()
        val lock = Mutex()

        coroutineScope {
            styles.map { style ->
                launch(ioDispatcher) {
                    val result = runCatching { generate(request, style, seed, bypassCache) }
                    val outcome = result.getOrElse { error ->
                        // 取消必须透传，否则「换一批」取消上一次请求会变成静默成功
                        if (error is CancellationException) throw error
                        StyleOutcome(
                            reply = fallbackReply(style),
                            error = error.message,
                        )
                    }
                    lock.withLock {
                        collected.add(outcome)
                        outcome.error?.let { errors.add(it) }
                        onProgress(collected.size, styles.size)
                    }
                }
            }.joinAll()
        }

        // 并发完成顺序不定，按风格顺序重排
        val replies = styles.mapNotNull { style ->
            collected.firstOrNull { it.reply.styleId == style.id }?.reply
        }

        return GenerationResult(
            replies = replies,
            errors = errors,
            allFromCache = collected.isNotEmpty() && collected.all { it.fromCache },
        )
    }

    /** 单风格异常时的占位回复（文案逐字对齐原实现）。 */
    private fun fallbackReply(style: StylePreset): Reply = Reply(
        styleId = style.id,
        styleName = style.name,
        emoji = style.emoji,
        text = FALLBACK_REPLY_TEXT,
        source = ReplySource.LOCAL,
    )

    private companion object {
        const val FALLBACK_REPLY_TEXT = "这次没生成出来，点「换一批」再试试。"
    }
}

/**
 * 单风格生成结果。
 *
 * 与仓储层的 `ReplyRepository.Outcome` 字段一致，但独立成纯数据类：
 * 这样本文件只依赖 `:core:model`，协调器单测不需要触碰 :core:data 的 Android 模块。
 */
data class StyleOutcome(
    val reply: Reply,
    val error: String?,
    val fromCache: Boolean = false,
)

/** 一次并发生成的汇总结果（UI 状态与计费判定的输入）。 */
data class GenerationResult(
    val replies: List<Reply>,
    /** 原始错误列表（按完成顺序，可能重复）。 */
    val errors: List<String>,
    /** 全部结果都来自缓存（且至少有一条结果）—— 计费事实之一。 */
    val allFromCache: Boolean,
) {

    /** 是否至少拿到一条 AI 结果 —— 计费事实之一。 */
    val hasAiReply: Boolean get() = replies.any { it.source == ReplySource.AI }

    /** 展示用的错误：去重后取第一条（多种风格报同样的错时只显示一条）。 */
    val firstError: String? get() = errors.distinct().firstOrNull()
}
