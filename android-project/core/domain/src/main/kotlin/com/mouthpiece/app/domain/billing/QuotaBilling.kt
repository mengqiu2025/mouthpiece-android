package com.mouthpiece.app.domain.billing

/**
 * 免费配额计费判定（纯函数：无 Android、无 IO、无协程）。
 *
 * 计费时机是「全部风格生成完成之后」，不是发起时。三条规则：
 * 1. **全部命中缓存 → 不扣**：没有真正请求模型，不算一次使用；
 * 2. **AI 已配置但没有一条 AI 结果 → 不扣**：所有 AI 调用都失败了（走了离线兜底），
 *    不给失败的调用收费；
 * 3. **离线模式（未配置 AI）→ 照常扣**：离线生成也算一次使用（原实现如此）。
 *
 * 其余情况扣 1 次。规则来源：`docs/05` §5.2「计费时机」。
 */
object QuotaBilling {

    /**
     * 是否应该在本次生成完成后扣一次配额。
     *
     * @param aiConfigured 发起生成那一刻的快照：`AppSettings.aiReady`（是否配置了 API Key）；
     *   注意用快照而不是完成时的值 —— 生成期间用户改设置不应影响本次计费。
     * @param allFromCache 本次所有结果是否全部来自缓存（无结果时传 `false`）
     * @param hasAiReply 本次是否至少拿到一条 AI 结果
     * @return `true` 表示调用方应在生成完成后调用 `SettingsStore.consumeQuota()`
     */
    fun shouldConsume(
        aiConfigured: Boolean,
        allFromCache: Boolean,
        hasAiReply: Boolean,
    ): Boolean {
        // AI 已配置却一条 AI 结果都没有 → 本次 AI 调用全部失败，不收费
        val aiFailed = aiConfigured && !hasAiReply
        return !allFromCache && !aiFailed
    }
}
