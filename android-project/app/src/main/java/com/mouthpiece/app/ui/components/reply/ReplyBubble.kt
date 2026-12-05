package com.mouthpiece.app.ui.components.reply

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mouthpiece.app.model.Reply
import com.mouthpiece.app.ui.components.base.MpInlineAction
import com.mouthpiece.app.ui.components.base.MpSmallIconButton
import com.mouthpiece.app.ui.components.base.MpTag
import com.mouthpiece.app.ui.components.base.MpTagTone
import com.mouthpiece.app.ui.theme.MpTheme
import com.mouthpiece.app.ui.theme.MpType

/**
 * 一条候选回复：右对齐橙色气泡（`accent` 底 / `onAccent` 字）+ 上方风格标签 + 下方操作行。
 *
 * 布局（DESIGN.md §6.2）：
 * - 标签行（右对齐）：风格名 13sp `ink2`；推荐项（列表第一条）追加「推荐」[MpTag]（浅橙底橙字）；
 * - 气泡：18dp 圆角、12×10 内边距、最大 85% 宽、17/22，正文完整不截断；
 * - 操作行（右对齐，均 ≥44dp 热区）：`复制`（[MpInlineAction]）+ 分享 + 收藏；
 *   收藏已选时用心形实心图标 + `accent` tint，分享卡片生成中（[shareEnabled] = false）置灰。
 *
 * 推荐下标逻辑由调用方决定（`index == 0`），本组件只按 [isRecommended] 渲染。
 */
@Composable
fun ReplyBubble(
    reply: Reply,
    isRecommended: Boolean,
    isFavorite: Boolean,
    shareEnabled: Boolean,
    onCopy: () -> Unit,
    onFavorite: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MpTheme.colors
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.End,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = reply.styleName,
                color = colors.ink2,
                style = MpType.caption,
            )
            if (isRecommended) {
                Spacer(modifier = Modifier.width(6.dp))
                MpTag(text = "推荐", tone = MpTagTone.Recommend)
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        ChatBubble(
            text = reply.text,
            fill = colors.accent,
            contentColor = colors.onAccent,
            alignment = Alignment.TopEnd,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            MpInlineAction(
                text = "复制",
                icon = Icons.Outlined.ContentCopy,
                onClick = onCopy,
            )
            MpSmallIconButton(
                icon = Icons.Outlined.Share,
                contentDescription = "分享",
                enabled = shareEnabled,
                onClick = onShare,
            )
            MpSmallIconButton(
                icon = if (isFavorite) Icons.Outlined.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = if (isFavorite) "取消收藏" else "收藏",
                tint = if (isFavorite) colors.accent else null,
                onClick = onFavorite,
            )
        }
    }
}
