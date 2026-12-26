package com.mouthpiece.app.ui.components.generate

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import com.mouthpiece.app.ui.components.base.MpComposerCard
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
 * 「对方说了什么」输入卡（v7）：
 *
 * - 卡片本身是一块阅读玻璃，获得焦点时变透（笔记 06 的焦点玻璃）；
 * - 头部：label「对方说了什么」+ 右侧「粘贴」；
 * - 正文：多行 16/25 输入；
 * - 底部：可选 [footerLeading]（v7 把意图 chip 放在这里，与计数同一行）+ 计数 / 极短错误；
 * - 示例按钮由 [ComposerExamplesRow] 单独放在语气条之后，方便首页按
 *   「输入 → 语气 → 示例 → 生成」的顺序组织。
 */
@Composable
fun ComposerSection(
    value: String,
    onValueChange: (String) -> Unit,
    onPaste: () -> Unit,
    inputTruncated: Boolean,
    inputOverLimit: Boolean,
    modifier: Modifier = Modifier,
    footerLeading: (@Composable () -> Unit)? = null,
) {
    // 只保留极短的状态/错误提示，不写解释性长句。
    val hintText: String? = when {
        inputTruncated -> "已截断到 6000 字"
        inputOverLimit -> "超出 600 字"
        else -> null
    }

    Column(modifier = modifier.fillMaxWidth()) {
        MpComposerCard(
            value = value,
            onValueChange = onValueChange,
            label = "对方说了什么",
            modifier = Modifier.padding(horizontal = MpSpace.screenH),
            minLines = 4,
            maxLines = 8,
            isError = inputOverLimit && !inputTruncated,
            supportingText = hintText,
            counterText = "${value.length} / 600",
            headerTrailing = {
                MpTopBarAction(text = "粘贴", onClick = onPaste)
            },
            footerLeading = footerLeading,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
        )
    }
}

/** 3 个示例快捷按钮（空输入时显示在目标网格之上）；每组示例在可用宽度内水平居中，换行后也逐行居中。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ComposerExamplesRow(
    onExampleClick: (ComposerExample) -> Unit,
    modifier: Modifier = Modifier,
    examples: List<ComposerExample> = ComposerExamples,
) {
    FlowRow(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = MpSpace.screenH),
        horizontalArrangement = Arrangement.spacedBy(
            space = MpSpace.sm,
            alignment = Alignment.CenterHorizontally,
        ),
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
