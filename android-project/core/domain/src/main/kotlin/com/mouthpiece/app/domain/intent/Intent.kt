package com.mouthpiece.app.domain.intent

/**
 * 「对方这句话」的主导意图（7 类）。
 *
 * 用途：离线兜底（没有配置 AI 或 AI 调用失败）时，决定用「意图化话术」里的哪一组，
 * 让兜底回复尽量贴题。AI 主路径不使用本枚举。
 *
 * 稳定性约定：
 * 1. **枚举顺序不能调整** —— `ordinal` 参与离线话术的轮换索引（历史行为），
 *    调整会让「换一批」的轮换结果变化；
 * 2. 新增类别只能追加在 `CHAT` 之后，并同步更新 `tools/intent/` 的训练脚本与模型。
 *
 * 由 `LocalTemplateEngine.Intent`（原嵌套枚举）上移而来，语义与顺序完全一致。
 */
enum class Intent {
    REQUEST,
    INVITE,
    QUESTION,
    BLAME,
    APOLOGY,
    FLIRT,
    CHAT,
}
