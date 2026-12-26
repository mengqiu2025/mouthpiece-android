package com.mouthpiece.app.model

/**
 * 用户希望这次沟通达到的目的（v8，C1）。
 *
 * 这是"我想怎么回应"，不是"对方是什么意图"（后者是 Intent）。
 * 目标由本地意图自动推测一个初值，用户可以在首页改；进入生成时作为上下文传给 AI 与离线话术。
 */
enum class CommunicationGoal(val label: String) {
    DECLINE("礼貌拒绝"),
    EXPLAIN("解释情况"),
    EASE("缓和关系"),
    EXPRESS("表达不满"),
    BUY_TIME("争取时间"),
    ADVANCE("推进沟通"),
}
