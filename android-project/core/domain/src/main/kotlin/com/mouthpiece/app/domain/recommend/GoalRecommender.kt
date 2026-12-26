package com.mouthpiece.app.domain.recommend

import com.mouthpiece.app.domain.intent.Intent
import com.mouthpiece.app.model.CommunicationGoal

/**
 * 从"对方在做什么"推测一个默认的沟通目的（v8，C1）。
 *
 * 仅是首页的 AI 建议初值；用户始终可以改成其他五个目的，也可以点回该建议。
 * 只做纯映射，不产生副作用。
 */
object GoalRecommender {

    fun suggest(intent: Intent): CommunicationGoal? = when (intent) {
        Intent.REQUEST -> CommunicationGoal.ADVANCE
        Intent.INVITE -> CommunicationGoal.ADVANCE
        Intent.QUESTION -> CommunicationGoal.EXPLAIN
        Intent.BLAME -> CommunicationGoal.EASE
        Intent.APOLOGY -> CommunicationGoal.EASE
        Intent.FLIRT -> CommunicationGoal.ADVANCE
        Intent.CHAT -> null
    }
}
