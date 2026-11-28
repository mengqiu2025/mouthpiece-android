package com.mouthpiece.app.domain.intent

/**
 * 意图的中文展示名（UI 唯一来源，避免各处各写一遍、口径不一致）。
 *
 * 只用于展示，不参与任何业务判断；改文案只改这里。
 */
object IntentLabels {

    /** 返回展示名，例如 `REQUEST → 请求`。 */
    fun of(intent: Intent): String = when (intent) {
        Intent.REQUEST -> "请求"
        Intent.INVITE -> "邀约"
        Intent.QUESTION -> "疑问"
        Intent.BLAME -> "指责"
        Intent.APOLOGY -> "道歉"
        Intent.FLIRT -> "暧昧"
        Intent.CHAT -> "闲聊"
    }
}
