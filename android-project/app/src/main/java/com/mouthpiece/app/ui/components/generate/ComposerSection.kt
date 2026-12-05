package com.mouthpiece.app.ui.components.generate

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import com.mouthpiece.app.ui.components.base.MpGroupCard
import com.mouthpiece.app.ui.components.base.MpTextField
import com.mouthpiece.app.ui.components.base.MpTextButton
import com.mouthpiece.app.ui.components.base.MpTopBarAction
import com.mouthpiece.app.ui.theme.MpSpace

/** 空输入时的一个示例（展示标签 + 点击后填入输入框的完整文本）。 */
data class ComposerExample(
    val label: String,
    val text: String,
)

/**
 * 空输入时展示的三个示例（DESIGN.md v3 §6.1）。
 *
 * 文案沿用 v2：催进度 / 恋人情绪 / 已读不回。点击只把 [text] 填进输入框，
 * 不做任何自动生成，保持「用户确认后才生成」的原行为。
 */
val ComposerExamples: List<ComposerExample> = listOf(
    ComposerExample(
        label = "老板催进度",
        text = "这个需求今晚能给我吗？我明天一早就要用了，你怎么每次都拖到最后一天。",
    ),
    ComposerExample(
        label = "对象生气了",
        text = "你最近是不是不想理我了？消息也不回，打电话也总说忙。",
    ),
    ComposerExample(
        label = "对方已读不回",
        text = "在吗？看到消息回我一下，是有哪里不太方便说吗？",
    ),
)

/**
 * 「对方说了什么」输入分组（DESIGN.md v3 §6.1）。
 *
 * - 白色分组卡片内是 composer：13sp 眉题「对方说了什么」+ 右侧 plain「粘贴」，
 *   多行 17sp 输入（最少 4 行、最多 8 行）、字数计数在卡内右下角；
 * - 不画粗边框：卡片本身是白底，输入域与卡片同色；
 * - 卡片外是 iOS group footer（AI 状态）与空输入时的 3 个示例 plain 按钮；
 * - 硬截断 / 600 字软上限的提示优先级与文案与旧版逐字一致。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ComposerSection(
    value: String,
    onValueChange: (String) -> Unit,
    onPaste: () -> Unit,
    inputTruncated: Boolean,
    inputOverLimit: Boolean,
    onExampleClick: (ComposerExample) -> Unit,
    modifier: Modifier = Modifier,
    examples: List<ComposerExample> = ComposerExamples,
) {
    // 只保留极短的状态/错误提示，不写解释性长句。
    val hintText: String? = when {
        inputTruncated -> "已截断到 6000 字"
        inputOverLimit -> "超出 600 字"
        else -> null
    }

    Column(modifier = modifier.fillMaxWidth()) {
        MpGroupCard(modifier = Modifier.padding(horizontal = MpSpace.screenH)) {
            MpTextField(
                value = value,
                onValueChange = onValueChange,
                label = "对方说了什么",
                minLines = 4,
                maxLines = 8,
                isError = inputOverLimit && !inputTruncated,
                supportingText = hintText,
                counterText = "${value.length} / 600",
                headerTrailing = {
                    MpTopBarAction(text = "粘贴", onClick = onPaste)
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
            )
        }
        if (value.isEmpty() && examples.isNotEmpty()) {
            Spacer(modifier = Modifier.height(MpSpace.xs))
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MpSpace.screenH),
                horizontalArrangement = Arrangement.spacedBy(MpSpace.sm),
                verticalArrangement = Arrangement.spacedBy(MpSpace.xs),
            ) {
                examples.forEach { example ->
                    MpTextButton(
                        text = example.label,
                        onClick = { onExampleClick(example) },
                    )
                }
            }
        }
    }
}
