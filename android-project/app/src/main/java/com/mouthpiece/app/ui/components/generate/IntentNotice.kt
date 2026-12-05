package com.mouthpiece.app.ui.components.generate

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mouthpiece.app.model.StylePreset
import com.mouthpiece.app.ui.components.base.MpNotice
import com.mouthpiece.app.ui.components.base.MpNoticeTone
import com.mouthpiece.app.ui.components.base.MpTextButton

/**
 * 意图推荐提示（DESIGN.md v3 §6.1）：输入与「语气」之间的 Info callout。
 *
 * - 标题「对方像在「{意图}」」；
 * - 副文「推荐「{风格}」：{tagline}」，取推荐列表第一个；推荐列表为空（推荐的都已选中）
 *   时退化为「推荐风格已加入对比」；
 * - 右侧「采用」把第一个推荐风格加入对比（复用 `onToggleStyle`）。
 *
 * 推荐列表已由 `StyleRecommender` 过滤掉已选风格；调用侧仍会再做一次「已选则忽略」防御。
 * [MpNotice] 没有尾部操作槽位，所以「采用」作为 Row 的尾部与提示并列，而不是塞进卡内。
 */
@Composable
fun IntentNotice(
    intentLabel: String,
    recommendedStyles: List<StylePreset>,
    onAdoptStyle: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val primary = recommendedStyles.firstOrNull()
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MpNotice(
            icon = Icons.Outlined.AutoAwesome,
            title = "对方像在「$intentLabel」",
            tone = MpNoticeTone.Info,
            modifier = Modifier.weight(1f),
        )
        if (primary != null) {
            MpTextButton(
                text = "采用",
                onClick = { onAdoptStyle(primary.id) },
                // 两字按钮宽度可能不足 44dp，补足最小热区
                modifier = Modifier.widthIn(min = 44.dp),
            )
        }
    }
}
