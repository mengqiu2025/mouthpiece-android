package com.mouthpiece.app.domain.prompt

import com.mouthpiece.app.model.CommunicationGoal
import com.mouthpiece.app.model.ReplyStrategy

/**
 * 目标 × 策略的离线话术（v8，C1）。
 *
 * 用在默认的三种核心风格（高情商 / 职场得体 / 幽默接梗）上：它们分别映射到
 * 温和坚定 / 稳妥得体 / 自然直接，三个目标话术正好覆盖三套策略。
 * 其他风格仍走 [IntentHintCatalog] / StylePreset.hints，保留各自的语气特色。
 *
 * 每个组合两条，按 seed 轮换（"换一批"）；全部不依赖网络、不识别个人信息。
 * 目的话术优先于"对方意图"话术：用户选择"礼貌拒绝"时，不应回一条答应的模板。
 */
object GoalHintCatalog {

    val coreStyleIds: Set<String> = setOf("high_eq", "pro", "funny")

    fun hints(goal: CommunicationGoal, strategy: ReplyStrategy): List<String> =
        DATA.getValue(goal).getValue(strategy)

    private val DATA: Map<CommunicationGoal, Map<ReplyStrategy, List<String>>> = mapOf(
        CommunicationGoal.DECLINE to mapOf(
            ReplyStrategy.STEADY to listOf(
                "谢谢你想到我。这次我确实安排不开，就不勉强答应了，免得耽误你；有合适的机会我们再一起。",
                "很感谢你的邀请，不过这件事我这次确实接不了。先跟你说清楚，你也不用一直等我。",
            ),
            ReplyStrategy.NATURAL to listOf(
                "这次我就不参加了，时间实在不合适。你们玩得开心，下次有空再约。",
                "这件事我帮不上，先直说，免得耽误你找别人。",
            ),
            ReplyStrategy.GENTLE_FIRM to listOf(
                "我知道你是好意，也很感谢你想到我。但这次我确实没办法答应，希望你能理解。",
                "我理解你的期待，不过这次我要先照顾好自己的安排，就不勉强答应了。",
            ),
        ),
        CommunicationGoal.EXPLAIN to mapOf(
            ReplyStrategy.STEADY to listOf(
                "我把情况说明一下：这次进度确实比我预估的慢，主要是我这边安排出了问题。今晚我先补上能做的部分，明天给你明确的时间点。",
                "先同步一下现状：我这边卡在了一个环节，今天之内会把情况和处理方案整理清楚发你。",
            ),
            ReplyStrategy.NATURAL to listOf(
                "实话实说，这事我没提前安排好，所以现在来不及。我今天先把能做的做完，剩下的明天给你准信。",
                "问题在我这边，我不绕弯子：我把原因和补救办法说清楚，再告诉你什么时候能好。",
            ),
            ReplyStrategy.GENTLE_FIRM to listOf(
                "我知道你着急，也理解你的担心。我想先把情况坦白说清楚，再一起定下一步怎么办。",
                "这件事我有责任，我先说明原因，也会给你一个明确的时间点。",
            ),
        ),
        CommunicationGoal.EASE to mapOf(
            ReplyStrategy.STEADY to listOf(
                "我能理解你的着急，这件事让你不舒服，我认。今晚我先给你一版能用的，明早再把后续补全。",
                "我能理解你的感受，这件事让你不舒服，我认。我们先别急着争对错，我想听听你希望怎么解决。",
            ),
            ReplyStrategy.NATURAL to listOf(
                "先别生气，我站你这边想。刚才是我没顾上你的时间，今晚我先给你一版能用的。",
                "我没想把事情弄僵。你愿意的话，我们现在就把话说开。",
            ),
            ReplyStrategy.GENTLE_FIRM to listOf(
                "我在意我们的关系，也理解你为什么着急。今晚我先给你一版能用的，剩下的我们好好商量。",
                "我在意我们的关系，也理解你为什么会生气。我们可以好好谈，但我也想把我的难处说清楚。",
            ),
        ),
        CommunicationGoal.EXPRESS to mapOf(
            ReplyStrategy.STEADY to listOf(
                "这件事我觉得不太合适，想认真跟你说一下。我希望能被尊重，也希望我们之后能换一种方式沟通。",
                "我理解你有你的考虑，但这次的处理方式让我不太舒服，我想把感受说清楚。",
            ),
            ReplyStrategy.NATURAL to listOf(
                "这次我确实不太高兴，你把责任都推给我，换谁都会不舒服。我希望我们之后就事论事。",
                "这话听着挺伤人的，我不接受这种说法。有分歧可以直说，别用这种方式。",
            ),
            ReplyStrategy.GENTLE_FIRM to listOf(
                "我不喜欢这样的表达方式，但我愿意听你把话说完。我们可以有分歧，不过请别越过我的边界。",
                "这次真的让我挺不舒服的。我希望你明白我的底线，不是每件事都能用玩笑带过去。",
            ),
        ),
        CommunicationGoal.BUY_TIME to mapOf(
            ReplyStrategy.STEADY to listOf(
                "我需要再确认一下手上的安排，今晚之前给你一个确定的答复，可以吗？",
                "这件事我暂时不能马上答应，给我到明天中午的时间，我一定给你准信。",
            ),
            ReplyStrategy.NATURAL to listOf(
                "现在定不了，我先确认一下时间，晚点回你。",
                "这事我得再想想，今天下班前告诉你好吗？",
            ),
            ReplyStrategy.GENTLE_FIRM to listOf(
                "我知道你想尽快定下来，但我需要一点时间考虑清楚，明天给你答复。我不会让你一直等。",
                "我理解这件事着急，不过我不想草率答应，给我一点时间，我们明天再定。",
            ),
        ),
        CommunicationGoal.ADVANCE to mapOf(
            ReplyStrategy.STEADY to listOf(
                "收到，我这边先按这个方向推进。我们确认一下下一步：今天先把最急的部分定下来，明天同步进度，可以吗？",
                "可以，我们分一下工：我负责这一块，你确认另一块，今晚前对齐一下进度。",
            ),
            ReplyStrategy.NATURAL to listOf(
                "行，那我们就这么定。接下来我先做这一步，你今天把时间确认一下。",
                "好，那我们现在把下一步说清楚，免得后面来回猜。",
            ),
            ReplyStrategy.GENTLE_FIRM to listOf(
                "我愿意继续往下推进，但也想把彼此的想法确认清楚。我们先把下一步定下来，再各自去做，好吗？",
                "我们可以继续谈，但先把最关键的一件事说清楚：接下来谁来做、什么时候给结果。",
            ),
        ),
    )
}
