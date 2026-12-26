package com.mouthpiece.app.domain.prompt

import com.mouthpiece.app.domain.intent.Intent
import com.mouthpiece.app.domain.intent.IntentClassifier
import com.mouthpiece.app.domain.intent.RuleIntentClassifier
import com.mouthpiece.app.domain.recommend.ReplyStrategies
import com.mouthpiece.app.model.Reply
import com.mouthpiece.app.model.ReplyRequest
import com.mouthpiece.app.model.ReplySource

/**
 * 离线模板引擎。
 *
 * 两个触发场景：
 * 1. 用户没配置 API Key（`AppSettings.aiReady == false`）
 * 2. AI 调用失败（超时、鉴权失败、返回结构异常……）
 *
 * 意图识别由注入的 [IntentClassifier] 完成（默认 [RuleIntentClassifier]，与迁移前行为一致）；
 * 应用层注入 `HybridIntentClassifier`（规则 + 内置小模型）。
 *
 * 选话术的优先级：
 * 1. [IntentHintCatalog]：命中「风格 × 意图」的实验层话术（非 CHAT 意图）；
 * 2. 回退 `StylePreset.hints`：原通用话术（CHAT 场景永远走这里，保持既有文案不变）。
 *
 * 位置由 `seed + intent.ordinal` 决定，所以同一个输入点「换一批」会轮换到不同模板；
 * 人设的称呼会替换掉话术里的 `{他}` 占位符。
 */
class LocalTemplateEngine(
    private val classifier: IntentClassifier = RuleIntentClassifier(),
    /**
     * 意图话术开关（一键回滚）：`false` 时忽略 [IntentHintCatalog]，全部回退
     * `StylePreset.hints` 的原通用话术 —— 用于「新文案层上线后要撤回」时只改组合根一处。
     */
    private val intentHintsEnabled: Boolean = true,
) {

    fun generate(request: ReplyRequest, seed: Int = 0): List<Reply> {
        val intent = classifier.classify(request.incoming)
        val speaker = request.persona?.name?.takeIf { it.isNotBlank() } ?: "你"

        return request.styles.map { style ->
            val strategy = ReplyStrategies.of(style.id)
            // v8：默认三种核心风格在选定沟通目的后走「目标 × 策略」话术；
            // 其他风格与无目的时保持原有「风格 × 意图 / 通用」话术与轮换索引不变。
            val goalHints = request.goal
                ?.takeIf { intentHintsEnabled && style.id in GoalHintCatalog.coreStyleIds }
                ?.let { goal -> GoalHintCatalog.hints(goal, strategy) }
            val intentHints = if (goalHints == null && intentHintsEnabled) {
                IntentHintCatalog.hints(style.id, intent)
            } else {
                null
            }
            val hints = goalHints ?: intentHints ?: style.hints.ifEmpty { listOf(FALLBACK_REPLY) }
            val index = if (goalHints != null) {
                ((seed % hints.size) + hints.size) % hints.size
            } else {
                ((seed + intent.ordinal) % hints.size + hints.size) % hints.size
            }
            Reply(
                styleId = style.id,
                styleName = style.name,
                emoji = style.emoji,
                text = hints[index].replace("{他}", speaker),
                source = ReplySource.LOCAL,
            )
        }
    }

    private companion object {
        const val FALLBACK_REPLY = "收到，我想想怎么回。"
    }
}
