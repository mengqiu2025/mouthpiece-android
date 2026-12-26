package com.mouthpiece.app.vm.generation

import com.mouthpiece.app.data.repository.ReplyRepository
import com.mouthpiece.app.data.storage.PersonaStore
import com.mouthpiece.app.data.storage.SettingsStore
import com.mouthpiece.app.domain.billing.QuotaBilling
import com.mouthpiece.app.domain.safety.SafetyFilter
import com.mouthpiece.app.domain.style.StyleCatalog
import com.mouthpiece.app.model.GenState
import com.mouthpiece.app.model.ReplyRequest
import com.mouthpiece.app.model.StylePreset
import com.mouthpiece.app.vm.MainUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/**
 * 生成流程编排（前置校验 → 状态流转 → 并发生成 → 计费触发 → Done）。
 *
 * 从 `MainViewModel` 抽出的「一次生成从点击到完成」的完整流程，不碰 Android API：
 * - 并发细节委托给 [GenerationCoordinator]；
 * - 计费判定委托给 `:core:domain` 的 `QuotaBilling`；
 * - UI 状态读写通过构造时注入的 [MutableStateFlow]（即 MainViewModel 的 `_ui` 实例）。
 *
 * 行为与拆分前逐条一致（`docs/05` §5.2）：校验顺序与提示文案、状态流转顺序、
 * 「展示结果页」与「Loading 进度」的更新时机、计费时机、最终一律落到 Done。
 */
internal class GenerationLauncher(
    private val repository: ReplyRepository,
    private val settings: SettingsStore,
    private val personas: PersonaStore,
    private val ui: MutableStateFlow<MainUiState>,
) {

    /** 并发生成编排器；把仓储结果适配成不依赖 :core:data 的纯事实类型。 */
    private val coordinator = GenerationCoordinator(
        generate = { request, style, seed, bypassCache ->
            repository.generateOutcome(request, style, seed, bypassCache).toStyleOutcome()
        },
    )

    /**
     * 生成前置校验（顺序固定：安全过滤 → 当前场景至少一种风格 → 配额）。
     *
     * 不通过时把提示文案写进 [ui] 并返回 `null`；通过则返回本次生成计划。
     * 校验是同步执行的 —— 与原实现一样，用户点按钮立即看到提示，不会等协程调度。
     */
    fun prepare(state: MainUiState): GenerationPlan? {
        val input = state.incoming.trim()

        val inputError = SafetyFilter.validateInput(input)
        if (inputError != null) {
            ui.update { it.copy(message = inputError) }
            return null
        }

        val styles = StyleCatalog.selectedInScene(state.selectedStyleIds, state.scene)
        if (styles.isEmpty()) {
            ui.update { it.copy(message = "至少选一种风格") }
            return null
        }

        val quotaError = settings.checkQuota()
        if (quotaError != null) {
            ui.update { it.copy(message = quotaError) }
            return null
        }

        val seed = repository.newSeed()
        return GenerationPlan(
            request = ReplyRequest(
                incoming = input,
                styles = styles,
                strength = state.strength,
                persona = personas.find(state.personaId),
                extraHint = state.extraHint,
                goal = state.effectiveGoal,
            ),
            styles = styles,
            seed = seed,
            aiReadyAtStart = state.aiReady,
        )
    }

    /**
     * 执行一次生成（在调用方作用域里运行，取消由调用方负责）。
     *
     * 顺序：清 AI 错误 → Loading(0, total) 并展示结果页 → 并发跑完所有风格 →
     * 计费判定 → 无论成败最终都落到 Done（单条错误进 `aiError`，去重取第一条）。
     */
    suspend fun run(plan: GenerationPlan, bypassCache: Boolean) {
        val styles = plan.styles
        repository.clearAiError()
        ui.update {
            it.copy(
                genState = GenState.Loading(0, styles.size),
                showResult = true,
                message = null,
                aiError = null,
            )
        }

        // 并发 / 按风格顺序重排 / 取消透传 / 进度回调都在协调器里
        val result = coordinator.run(
            request = plan.request,
            styles = styles,
            seed = plan.seed,
            bypassCache = bypassCache,
            onProgress = { done, total ->
                ui.update { it.copy(genState = GenState.Loading(done, total)) }
            },
        )

        // 计费时机在全部完成之后：全缓存不扣；AI 已配置但一条 AI 结果都没有也不扣
        if (
            QuotaBilling.shouldConsume(
                aiConfigured = plan.aiReadyAtStart,
                allFromCache = result.allFromCache,
                hasAiReply = result.hasAiReply,
            )
        ) {
            settings.consumeQuota()
        }

        // 无论成功失败最终都落到 Done；单条错误信息通过 aiError 展示（去重）
        ui.update {
            it.copy(
                genState = GenState.Done(result.replies),
                aiError = result.firstError,
            )
        }
    }
}

/** 一次生成计划：前置校验通过后、真正发起前算好的全部输入。 */
internal data class GenerationPlan(
    val request: ReplyRequest,
    val styles: List<StylePreset>,
    val seed: Int,
    /** 发起时 `MainUiState.aiReady` 的快照 —— 生成期间改设置不影响本次计费。 */
    val aiReadyAtStart: Boolean,
)

/** 仓储结果 → 编排事实：隔离 :core:data，让 [GenerationCoordinator] 单测不碰 Android 模块。 */
private fun ReplyRepository.Outcome.toStyleOutcome(): StyleOutcome = StyleOutcome(
    reply = reply,
    error = error,
    fromCache = fromCache,
)
