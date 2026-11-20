package com.mouthpiece.app.push

import java.util.Calendar

/**
 * 每日话术目录（12 条轮换）+ 断签提醒文案。
 *
 * 忠实还原自 `source/com/mouthpiece/app/push/DailyTipCatalog.java`（原
 * `DailyTipCatalog.kt`）：
 * - 12 条话术的标题与正文逐字照抄；
 * - [all] 顺序不变；
 * - [forDayOfYear] 用 `((dayOfYear - 1) % n + n) % n` 取模，天然处理负数下标；
 * - [today] 按 `Calendar.DAY_OF_YEAR`（一年中的第几天）选当天话术。
 */
object DailyTipCatalog {

    const val STREAK_TITLE = "今天还没让嘴替开工"

    const val STREAK_BODY = "有句话不知道怎么回？粘过来，三秒给你几个版本。"

    /** 12 条话术，顺序与原实现一致（按一年中的天数轮换）。 */
    val all: List<DailyTip> = listOf(
        DailyTip(
            title = "拒绝的三段式",
            body = "先肯定对方，再说明自己的限制，最后给一个替代方案。比直接说「不行」更容易被接受。",
        ),
        DailyTip(
            title = "催进度别用「你怎么还没」",
            body = "换成「我这边卡在这一步，需要你周三前给个结果」，把指责变成协作，对方更容易动。",
        ),
        DailyTip(
            title = "被夸的时候别急着否认",
            body = "说「谢谢，这话我收下了」就够了。急着谦虚，反而让夸奖的人尴尬。",
        ),
        DailyTip(
            title = "道歉只讲两件事",
            body = "承认具体做了什么，再说怎么补。不要加「但是」，那会毁掉前半句。",
        ),
        DailyTip(
            title = "拒绝邀约的标准句式",
            body = "「谢谢想到我，这次时间冲突了，下次有机会我第一个答应。」不解释、不找理由。",
        ),
        DailyTip(
            title = "要资源前先给结论",
            body = "先说「我需要 X，因为 Y，最晚 Z 前要」，再补背景。上级没耐心听铺垫。",
        ),
        DailyTip(
            title = "冷场时接话的技巧",
            body = "别问「你怎么看」，改问「如果是你会选哪个」。给选项比给开放题更好接。",
        ),
        DailyTip(
            title = "被阴阳时的体面回应",
            body = "「我记下了，咱们还是看结果说话。」不接情绪，只接事实。",
        ),
        DailyTip(
            title = "道歉要趁早",
            body = "拖延不会让事情变小，只会让对方把「你不重视」也一起算进去。",
        ),
        DailyTip(
            title = "别在气头上发消息",
            body = "先写好，存草稿，十分钟后再看一遍。想删掉的那句，通常就是该删的。",
        ),
        DailyTip(
            title = "提需求带上方案",
            body = "「这里有问题，我建议这样改，你看行不行？」带方案的人很少被拒绝。",
        ),
        DailyTip(
            title = "拒绝闲聊式加班",
            body = "「今天我有安排，明早九点前给你。」给明确时间，比「尽量」更有边界感。",
        ),
    )

    /**
     * 按「一年中的第几天」取话术；下标先归一化到 `0 until n`，与反编译实现
     * （`((dayOfYear - 1) % n + n) % n`）逐字一致。
     */
    fun forDayOfYear(dayOfYear: Int): DailyTip {
        val size = all.size
        val index = ((dayOfYear - 1) % size + size) % size
        return all[index]
    }

    /** 取 [now] 当天的话术（按 `Calendar.DAY_OF_YEAR`）。 */
    fun today(now: Long = System.currentTimeMillis()): DailyTip {
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = now
        return forDayOfYear(calendar.get(Calendar.DAY_OF_YEAR))
    }
}
