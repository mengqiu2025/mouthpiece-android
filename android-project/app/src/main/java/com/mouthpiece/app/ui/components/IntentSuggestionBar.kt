package com.mouthpiece.app.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mouthpiece.app.model.StylePreset

/**
 * 「对方意图 + 推荐风格」提示条（2026-11-28 新增）。
 *
 * 职责：只展示与转发点击，不做判断 —— 意图与推荐都由 `:core:domain` 算好后透传。
 *
 * 交互：
 * - 左侧展示「意图 · 指责」小标签；
 * - 右侧是可点击的推荐风格胶囊（点击 = 加入本次横向对比，复用首页已有的 toggleStyle 行为）；
 * - 推荐为空、或没有意图（闲聊/空输入）时整体不渲染（由调用方先判空，这里也做防御）。
 *
 * 视觉上沿用首页既有组件（[TagPill] + [PillToggle]），保证与其他分组一致。
 */
@Composable
fun IntentSuggestionBar(
    intentLabel: String?,
    styles: List<StylePreset>,
    onPickStyle: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (intentLabel.isNullOrBlank()) return
    Row(
        modifier = modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TagPill(text = "意图 · $intentLabel")
        if (styles.isEmpty()) {
            // 推荐都已被用户加入对比：保留意图标签，避免信息突然消失
            Text(
                text = "推荐风格已加入对比",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        } else {
            Text(
                text = "试试这些风格",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            styles.forEach { style ->
                PillToggle(
                    text = "${style.emoji} ${style.name}",
                    selected = false,
                    onClick = { onPickStyle(style.id) },
                )
            }
        }
    }
}
