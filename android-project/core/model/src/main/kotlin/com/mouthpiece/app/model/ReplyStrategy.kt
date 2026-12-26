package com.mouthpiece.app.model

/**
 * 一条回复的沟通策略（v8，C1）：先回答"这席话该怎么说"，再谈具体语气。
 *
 * 每个风格映射到一种策略；结果页按策略呈现并优先推荐稳妥得体的那张。
 * 枚举顺序就是结果展示顺序：稳妥得体 → 自然直接 → 温和坚定。
 */
enum class ReplyStrategy(val label: String) {
    STEADY("稳妥得体"),
    NATURAL("自然直接"),
    GENTLE_FIRM("温和坚定"),
}
