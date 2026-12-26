package com.mouthpiece.app.ui.components.reply

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mouthpiece.app.domain.recommend.ReplyStrategies
import com.mouthpiece.app.model.StylePreset
import com.mouthpiece.app.ui.theme.MpSpace
import com.mouthpiece.app.ui.theme.MpTheme
import com.mouthpiece.app.ui.theme.MpType

/**
 * 生成中态的对话线程（DESIGN.md §6.2 / §7）。
 *
 * 结构：对方气泡（原话非空时）→ 打字气泡 [TypingBubble] + 13sp「正在写 · x/y」→
 * 每个已选风格一条骨架气泡 [ReplySkeletonBubble]。整段可滚动，长风格列表不会溢出。
 *
 * 进度文案「x/y」直接取 [com.mouthpiece.app.model.GenState.Loading] 的 done/total 字段，
 * 与结果页状态保持同一数据源。
 *
 * @param styles 本次生成请求的风格顺序（骨架气泡顺序与之一致）
 * @param incoming 对方原话
 * @param done 已完成的风格数
 * @param total 本次总风格数
 */
@Composable
fun LoadingThread(
    styles: List<StylePreset>,
    incoming: String,
    done: Int,
    total: Int,
    modifier: Modifier = Modifier,
) {
    val colors = MpTheme.colors
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                start = MpSpace.screenH,
                end = MpSpace.screenH,
                top = 4.dp,
                bottom = MpSpace.xl,
            ),
    ) {
        if (incoming.isNotBlank()) {
            IncomingBubble(text = incoming)
            Spacer(modifier = Modifier.height(20.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            TypingBubble()
            Spacer(modifier = Modifier.width(MpSpace.sm))
            Text(
                text = loadingLabel(done = done, total = total),
                color = colors.ink2,
                style = MpType.caption,
                maxLines = 1,
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            if (styles.isEmpty()) {
                // 极端情况下没有风格列表也保留一条骨架，避免打字气泡下留白
                ReplySkeletonBubble(styleName = null)
            } else {
                styles.forEach { style ->
                    ReplySkeletonBubble(
                        styleName = "${ReplyStrategies.of(style.id).label} · ${style.name}",
                    )
                }
            }
        }
    }
}

/** 「正在写 · x/y」；total 异常为 0 时退回「正在写」，不显示 0/0。 */
private fun loadingLabel(done: Int, total: Int): String =
    if (total > 0) "正在写 · $done/$total" else "正在写"
