package com.mouthpiece.app.vm

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mouthpiece.app.data.repository.ReplyRepository
import com.mouthpiece.app.data.share.ShareCardRenderer
import com.mouthpiece.app.data.storage.HistoryStore
import com.mouthpiece.app.data.storage.PersonaStore
import com.mouthpiece.app.data.storage.SettingsStore
import com.mouthpiece.app.domain.safety.SafetyFilter
import com.mouthpiece.app.domain.style.StyleCatalog
import com.mouthpiece.app.model.GenState
import com.mouthpiece.app.model.Reply
import com.mouthpiece.app.model.ReplyKey
import com.mouthpiece.app.model.ReplyRequest
import com.mouthpiece.app.model.ReplySource
import com.mouthpiece.app.model.Scene
import com.mouthpiece.app.model.StylePreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.CancellationException

/**
 * 生成 / 结果页的状态机（首页与结果页共用一个 ViewModel）。
 *
 * 业务规则来源：`docs/05` §5.2；行为逐条对齐反编译产物 `MainViewModel`，
 * 其中 `startGeneration` 的协程主体按字节码（jadx `-m fallback`）恢复。
 */
class MainViewModel(
    private val repository: ReplyRepository,
    private val settings: SettingsStore,
    private val personas: PersonaStore,
    private val history: HistoryStore,
    private val cards: ShareCardRenderer,
    private val appContext: Context,
) : ViewModel() {

    private val _ui = MutableStateFlow(MainUiState())
    val ui: StateFlow<MainUiState> = _ui.asStateFlow()

    /** 当前/上一次生成任务，`generate` 与 `regenerate` 都会先取消它。 */
    private var generationJob: Job? = null

    init {
        // ① 设置 / 配额 / 人设列表 → ui（人设失效时回退到默认，即设置里的人设）
        viewModelScope.launch {
            combine(
                settings.settings,
                settings.quota,
                personas.personas,
            ) { config, quota, list ->
                Triple(config, quota, list)
            }.collect { (config, quota, list) ->
                _ui.update { state ->
                    val current = state.personaId?.takeIf { id -> list.any { it.id == id } }
                    val fallback = config.personaId?.takeIf { id -> list.any { it.id == id } }
                    state.copy(
                        personaId = current ?: fallback,
                        quota = quota,
                        aiReady = config.aiReady,
                    )
                }
            }
        }
        // ② 历史列表 → 收藏键集合
        viewModelScope.launch {
            history.items.collect { list ->
                _ui.update { state ->
                    state.copy(
                        favoriteKeys = list
                            .filter { it.favorite }
                            .map { ReplyKey(it.incoming, it.reply) }
                            .toSet(),
                    )
                }
            }
        }
    }

    fun onIncomingChange(value: String) {
        _ui.update {
            it.copy(
                incoming = value.take(SafetyFilter.HARD_INPUT_LIMIT),
                inputTruncated = value.length > SafetyFilter.HARD_INPUT_LIMIT,
            )
        }
    }

    fun onSharedText(text: String) {
        val trimmed = text.trim()
        _ui.update {
            it.copy(
                incoming = trimmed.take(SafetyFilter.HARD_INPUT_LIMIT),
                inputTruncated = trimmed.length > SafetyFilter.HARD_INPUT_LIMIT,
            )
        }
    }

    fun onSceneChange(scene: Scene) {
        _ui.update { it.copy(scene = scene) }
    }

    fun onStrengthChange(value: Int) {
        _ui.update { it.copy(strength = value.coerceIn(1, 5)) }
    }

    fun onExtraHintChange(value: String) {
        _ui.update { it.copy(extraHint = value.take(60)) }
    }

    fun onPersonaChange(id: String?) {
        _ui.update { it.copy(personaId = id) }
        settings.update { it.copy(personaId = id) }
    }

    fun toggleStyle(id: String) {
        val selectedStyleIds = _ui.value.selectedStyleIds
        if (selectedStyleIds.contains(id)) {
            _ui.update { it.copy(selectedStyleIds = selectedStyleIds - id) }
            return
        }
        if (selectedStyleIds.size < 5) {
            _ui.update { it.copy(selectedStyleIds = selectedStyleIds + id) }
            return
        }
        _ui.update { it.copy(message = "一次最多横向对比 5 种风格，先去掉一个吧") }
    }

    fun generate() {
        startGeneration(bypassCache = false)
    }

    fun regenerate() {
        startGeneration(bypassCache = true)
    }

    /**
     * 生成前置校验（顺序固定）→ 发起并发生成协程。
     *
     * 校验顺序：安全过滤 → 当前场景内至少一种风格 → 配额，任一不过只弹提示。
     */
    private fun startGeneration(bypassCache: Boolean) {
        val state = _ui.value
        val input = state.incoming.trim()

        val inputError = SafetyFilter.validateInput(input)
        if (inputError != null) {
            _ui.update { it.copy(message = inputError) }
            return
        }

        val styles = StyleCatalog.selectedInScene(state.selectedStyleIds, state.scene)
        if (styles.isEmpty()) {
            _ui.update { it.copy(message = "至少选一种风格") }
            return
        }

        val quotaError = settings.checkQuota()
        if (quotaError != null) {
            _ui.update { it.copy(message = quotaError) }
            return
        }

        val seed = repository.newSeed()
        val request = ReplyRequest(
            incoming = input,
            styles = styles,
            strength = state.strength,
            persona = personas.find(state.personaId),
            extraHint = state.extraHint,
        )
        val aiReadyAtStart = state.aiReady

        generationJob?.cancel()
        generationJob = viewModelScope.launch {
            repository.clearAiError()
            _ui.update {
                it.copy(
                    genState = GenState.Loading(0, styles.size),
                    showResult = true,
                    message = null,
                    aiError = null,
                )
            }

            val collected = mutableListOf<ReplyRepository.Outcome>()
            val errors = mutableListOf<String>()
            val lock = Mutex()

            // 每种风格一个 IO 协程并发执行；完成顺序不定，统一进锁内收集
            styles.map { style ->
                launch(Dispatchers.IO) {
                    val result = runCatching {
                        repository.generateOutcome(request, style, seed, bypassCache)
                    }
                    val outcome = result.getOrElse { error ->
                        // 取消必须透传，否则「换一批」取消上一次请求会变成静默成功
                        if (error is CancellationException) throw error
                        ReplyRepository.Outcome(
                            reply = Reply(
                                styleId = style.id,
                                styleName = style.name,
                                emoji = style.emoji,
                                text = "这次没生成出来，点「换一批」再试试。",
                                source = ReplySource.LOCAL,
                            ),
                            error = error.message,
                        )
                    }
                    lock.withLock {
                        collected.add(outcome)
                        outcome.error?.let { errors.add(it) }
                        _ui.update {
                            it.copy(
                                genState = GenState.Loading(collected.size, styles.size),
                            )
                        }
                    }
                }
            }.joinAll()

            // 并发完成顺序不定，按风格顺序重排
            val replies = styles.mapNotNull { style ->
                collected.firstOrNull { it.reply.styleId == style.id }?.reply
            }

            // 计费时机在全部完成之后：全缓存不扣；AI 已配置但一条 AI 结果都没有也不扣
            val hasAiReply = replies.any { it.source == ReplySource.AI }
            val allFromCache = collected.isNotEmpty() && collected.all { it.fromCache }
            val aiFailed = aiReadyAtStart && !hasAiReply
            if (!allFromCache && !aiFailed) {
                settings.consumeQuota()
            }

            // 无论成功失败最终都落到 Done；单条错误信息通过 aiError 展示（去重）
            _ui.update {
                it.copy(
                    genState = GenState.Done(replies),
                    aiError = errors.distinct().firstOrNull(),
                )
            }
        }
    }

    fun copyReply(reply: Reply) {
        val clipboard = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("嘴替", reply.text))
        remember(reply)
        _ui.update { it.copy(message = "已复制，直接粘贴就能用") }
    }

    fun favoriteReply(reply: Reply) {
        if (settings.settings.value.incognito) {
            _ui.update { it.copy(message = "无痕模式已开启，收藏不会写入历史") }
            return
        }
        val nowFavorite = history.toggleFavorite(
            _ui.value.incoming.trim(),
            reply.text,
            reply.styleName,
        )
        _ui.update {
            it.copy(message = if (nowFavorite) "已收藏到历史" else "已取消收藏")
        }
    }

    fun shareReply(reply: Reply) {
        if (_ui.value.sharing) return
        _ui.update { it.copy(sharing = true) }
        remember(reply)
        viewModelScope.launch {
            try {
                val file = cards.render(
                    _ui.value.incoming.trim(),
                    reply,
                    settings.settings.value.watermark,
                )
                val chooser = Intent.createChooser(cards.shareIntent(file), "分享回复卡片")
                chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                appContext.startActivity(chooser)
            } catch (error: Throwable) {
                if (error is CancellationException) throw error
                _ui.update { it.copy(message = "分享图生成失败：" + error.message) }
            } finally {
                _ui.update { it.copy(sharing = false) }
            }
        }
    }

    fun backToEdit() {
        _ui.update { it.copy(showResult = false) }
    }

    fun consumeMessage() {
        _ui.update { it.copy(message = null) }
    }

    /** 复制 / 收藏 / 分享后沉淀历史：无痕跳过；已存在（同一 incoming + reply）不重复落库。 */
    private fun remember(reply: Reply) {
        if (settings.settings.value.incognito) return
        val input = _ui.value.incoming.trim()
        if (history.exists(input, reply.text)) return
        history.add(input, reply.text, reply.styleName)
    }

    /** 原实现中该常量带 `@Deprecated`（生成流程内联字面量 5，未引用它），保留以对齐 API。 */
    private companion object {
        const val MAX_STYLES = 5
    }
}
