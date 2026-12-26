package com.mouthpiece.app.vm

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent as AndroidIntent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mouthpiece.app.data.repository.ReplyRepository
import com.mouthpiece.app.data.share.ShareCardRenderer
import com.mouthpiece.app.data.storage.HistoryStore
import com.mouthpiece.app.data.storage.PersonaStore
import com.mouthpiece.app.data.storage.SettingsStore
import com.mouthpiece.app.domain.intent.Intent
import com.mouthpiece.app.domain.intent.IntentClassifier
import com.mouthpiece.app.domain.recommend.StyleRecommender
import com.mouthpiece.app.domain.safety.SafetyFilter
import com.mouthpiece.app.domain.style.StyleCatalog
import com.mouthpiece.app.model.HistoryItem
import com.mouthpiece.app.model.CommunicationGoal
import com.mouthpiece.app.model.Reply
import com.mouthpiece.app.model.ReplyKey
import com.mouthpiece.app.model.Scene
import com.mouthpiece.app.vm.generation.GenerationLauncher
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.CancellationException

/**
 * 生成 / 结果页的状态机（首页与结果页共用一个 ViewModel）。
 *
 * 拆分后只保留三类职责：
 * 1. **状态持有**：[ui] 的读写，以及设置 / 配额 / 人设 / 收藏键的订阅；
 * 2. **Android 副作用**：剪贴板、分享卡片渲染与分享 Intent、历史沉淀；
 * 3. **输入与选择项事件**：把 UI 回调转成状态更新（输入截断、强度夹取、风格上限等规则）；
 * 4. **意图提示（2026-11-28 新增）**：输入/场景/已选风格变化时，用 [IntentClassifier] 判断对方意图，
 *    并通过 [StyleRecommender] 算出推荐风格写入 [MainUiState.intent] / [MainUiState.recommendedStyles]。
 *
 * 生成流程（前置校验 → 并发生成 → 计费 → Done）在 [GenerationLauncher]；
 * 并发编排与计费判定分别在 `vm/generation/GenerationCoordinator` 与 `:core:domain`
 * 的 `QuotaBilling`。业务规则来源：`docs/05` §5.2；行为逐条对齐拆分前的实现
 * （其中生成协程主体按反编译字节码恢复）。
 */
class MainViewModel(
    private val repository: ReplyRepository,
    private val settings: SettingsStore,
    private val personas: PersonaStore,
    private val history: HistoryStore,
    /** 分享卡片渲染器提供者：懒加载，第一次分享时才真正构造（14 个 Paint + 2 个 Typeface，不占冷启动）。 */
    private val cardsProvider: () -> ShareCardRenderer,
    /** 意图分类器（规则 + 内置小模型）；与离线兜底共用同一实例，避免重复加载权重。 */
    private val intentClassifier: IntentClassifier,
    private val appContext: Context,
) : ViewModel() {

    private val _ui = MutableStateFlow(MainUiState())
    val ui: StateFlow<MainUiState> = _ui.asStateFlow()

    /**
     * 组合根（[com.mouthpiece.app.ui.AppRoot]）用的两个派生流。
     *
     * 为什么单独暴露：AppRoot 只关心「是否展示结果页」和「全局提示」，若直接订阅
     * [ui] 整份状态，输入框每敲一个字都会让根重组。这里用 map + distinctUntilChanged
     * 收窄成两个独立 StateFlow，并用 lifecycle 的 `collectAsStateWithLifecycle()`
     * 直接订阅（StateFlow 重载，初值取自流本身，组合内不读 `.value`）。
     */
    val showResult: StateFlow<Boolean> = _ui
        .map { it.showResult }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    /** 全局提示文案；Snackbar 展示后由 [consumeMessage] 清空。 */
    val message: StateFlow<String?> = _ui
        .map { it.message }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** 生成流程编排器（校验 / 状态流转 / 计费），状态读写共用 [_ui]。 */
    private val generation = GenerationLauncher(repository, settings, personas, _ui)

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
        _ui.update { state ->
            refreshIntentSuggestions(
                state.copy(
                    incoming = value.take(SafetyFilter.HARD_INPUT_LIMIT),
                    inputTruncated = value.length > SafetyFilter.HARD_INPUT_LIMIT,
                ),
            )
        }
    }

    fun onSharedText(text: String) {
        val trimmed = text.trim()
        _ui.update { state ->
            refreshIntentSuggestions(
                state.copy(
                    incoming = trimmed.take(SafetyFilter.HARD_INPUT_LIMIT),
                    inputTruncated = trimmed.length > SafetyFilter.HARD_INPUT_LIMIT,
                ),
            )
        }
    }

    fun onSceneChange(scene: Scene) {
        _ui.update { refreshIntentSuggestions(it.copy(scene = scene)) }
    }

    fun onStrengthChange(value: Int) {
        _ui.update { it.copy(strength = value.coerceIn(1, 5)) }
    }

    /**
     * v8：用户点沟通目的 chip。
     * 再点一次当前手选项会回到"跟随 AI 建议"（goal = null）；自动建议 chip 被点后成为手选项。
     */
    fun onGoalClick(goal: CommunicationGoal) {
        _ui.update { state ->
            state.copy(goal = if (state.goal == goal) null else goal)
        }
    }

    fun onExtraHintChange(value: String) {
        _ui.update { it.copy(extraHint = value.take(60)) }
    }

    fun onPersonaChange(id: String?) {
        _ui.update { it.copy(personaId = id) }
        settings.update { it.copy(personaId = id) }
    }

    fun toggleStyle(id: String) {
        val current = _ui.value
        val selectedStyleIds = current.selectedStyleIds
        if (selectedStyleIds.contains(id)) {
            _ui.update { refreshIntentSuggestions(it.copy(selectedStyleIds = selectedStyleIds - id)) }
            return
        }
        // v6.7：上限按「当前场景下已选」计算，与首页计数、风格 Sheet 展示保持同一口径。
        val inSceneCount = StyleCatalog.selectedInScene(selectedStyleIds, current.scene).size
        if (inSceneCount < 5) {
            _ui.update { refreshIntentSuggestions(it.copy(selectedStyleIds = selectedStyleIds + id)) }
            return
        }
        _ui.update { it.copy(message = "最多选 5 种风格") }
    }

    fun generate() {
        startGeneration(bypassCache = false)
    }

    fun regenerate() {
        startGeneration(bypassCache = true)
    }

    /**
     * 前置校验同步执行（不通过立即弹提示），通过后取消上一次生成任务并发起新任务。
     *
     * 校验与计划组装（含 seed / 请求）都在 [GenerationLauncher.prepare] 里，
     * 这里只负责「取消旧任务 + 在 viewModelScope 里跑新任务」。
     */
    private fun startGeneration(bypassCache: Boolean) {
        val plan = generation.prepare(_ui.value) ?: return
        generationJob?.cancel()
        generationJob = viewModelScope.launch {
            generation.run(plan, bypassCache)
        }
    }

    fun copyReply(reply: Reply) {
        copyTextToClipboard(reply.text)
        remember(reply)
        _ui.update { it.copy(message = "已复制") }
    }

    /** v8 B3：历史页的「复制」只写剪贴板并给轻提示，不再往历史里重复沉淀。 */
    fun copyHistory(item: HistoryItem) {
        copyTextToClipboard(item.reply)
        _ui.update { it.copy(message = "已复制") }
    }

    /**
     * v8 B3：历史页「再用一次」回填原话，并给可见的轻状态「已回填」。
     * 输入仍走同一套硬截断 / 意图刷新，避免绕过限制。
     */
    fun onHistoryReuse(text: String) {
        _ui.update { state ->
            refreshIntentSuggestions(
                state.copy(
                    incoming = text.take(SafetyFilter.HARD_INPUT_LIMIT),
                    inputTruncated = text.length > SafetyFilter.HARD_INPUT_LIMIT,
                    message = "已回填",
                ),
            )
        }
    }

    private fun copyTextToClipboard(text: String) {
        val clipboard = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("嘴替", text))
    }

    fun favoriteReply(reply: Reply) {
        if (settings.settings.value.incognito) {
            _ui.update { it.copy(message = "无痕模式下无法收藏") }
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
                val cards = cardsProvider()
                val file = cards.render(
                    _ui.value.incoming.trim(),
                    reply,
                    settings.settings.value.watermark,
                )
                val chooser = AndroidIntent.createChooser(cards.shareIntent(file), "分享回复卡片")
                chooser.addFlags(AndroidIntent.FLAG_ACTIVITY_NEW_TASK)
                appContext.startActivity(chooser)
            } catch (error: Throwable) {
                if (error is CancellationException) throw error
                _ui.update { it.copy(message = "分享图生成失败") }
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

    /**
     * 计算「意图 + 推荐风格」，纯状态变换（不触发网络/存储）。
     *
     * 性能：分类器推理是微秒级（规则命中时几乎零成本），逐键调用安全；
     * 空输入/闲聊不展示意图提示，推荐列表为空。
     */
    private fun refreshIntentSuggestions(state: MainUiState): MainUiState {
        if (state.incoming.isBlank()) {
            return state.copy(intent = Intent.CHAT, recommendedStyles = emptyList())
        }
        val intent = intentClassifier.classify(state.incoming)
        val recommended = if (intent == Intent.CHAT) {
            emptyList()
        } else {
            StyleRecommender.recommend(intent, state.scene, state.selectedStyleIds)
        }
        return state.copy(intent = intent, recommendedStyles = recommended)
    }

    /** 复制 / 收藏 / 分享后沉淀历史：无痕跳过；已存在（同一 incoming + reply）不重复落库。 */
    private fun remember(reply: Reply) {        if (settings.settings.value.incognito) return
        val input = _ui.value.incoming.trim()
        if (history.exists(input, reply.text)) return
        history.add(input, reply.text, reply.styleName)
    }

    /** 原实现中该常量带 `@Deprecated`（生成流程内联字面量 5，未引用它），保留以对齐 API。 */
    private companion object {
        const val MAX_STYLES = 5
    }
}
