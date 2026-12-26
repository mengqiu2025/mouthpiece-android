package com.mouthpiece.app.ui.components.history

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.NorthEast
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mouthpiece.app.model.HistoryItem
import com.mouthpiece.app.ui.components.base.MpInlineAction
import com.mouthpiece.app.ui.components.base.MpSmallIconButton
import com.mouthpiece.app.ui.components.base.MpTag
import com.mouthpiece.app.ui.components.base.MpTwoStateIconButton
import com.mouthpiece.app.ui.components.base.mpPressable
import com.mouthpiece.app.ui.theme.MpSpace
import com.mouthpiece.app.ui.theme.MpTheme
import com.mouthpiece.app.ui.theme.MpType

/**
 * 历史列表的一行（DESIGN.md v3 §6.3）。
 *
 * 结构（自上而下）：
 * - 顶行：风格标签 `MpTag`（左）+ `MM-dd HH:mm` 时间（右，13sp `ink2`）；
 * - 对方原话：13sp `ink2`，最多 1 行省略；
 * - 回复内容：17sp `ink`，最多 2 行省略；
 * - 操作行：收藏心形（已收藏 = 橙色实心）、删除垃圾桶（`ink2`），右侧「再用一次 ↗」。
 *   v8：增加 48dp 的「复制」图标按钮（在删除与「再用一次」之间）。
 *
 * 交互：
 * - 行内空白处点击 = 再用一次（整行 [mpPressable]，与旧实现「点行复用」一致）；
 * - 心形 / 垃圾桶 / 「再用一次」各自有 44dp 热区，子级点击优先，不会误触发行点击；
 * - 删除只向上抛 `onDelete` 请求，真正的二次确认由页面统一弹 `MpDialog`。
 *
 * 收藏态同时用「实心橙心形」表达，不靠颜色单独传达状态（形状也变化）。
 */
@Composable
fun HistoryRow(
    item: HistoryItem,
    onToggleFavorite: () -> Unit,
    onDelete: () -> Unit,
    onReuse: () -> Unit,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MpTheme.colors
    // 时间格式化只在条目时间变化时执行，避免每次重组都新建 Instant
    val timeText = remember(item.createdAt) { HistoryGrouping.formatTime(item.createdAt) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .mpPressable(onClickLabel = "再用一次", onClick = onReuse)
            .padding(horizontal = MpSpace.lg, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MpTag(text = item.styleName)
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = timeText,
                color = colors.ink2,
                style = MpType.caption,
                maxLines = 1,
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = item.incoming,
            color = colors.ink2,
            style = MpType.caption,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = item.reply,
            color = colors.ink,
            style = MpType.body,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            MpTwoStateIconButton(
                selected = item.favorite,
                icon = Icons.Outlined.FavoriteBorder,
                selectedIcon = Icons.Filled.Favorite,
                description = "收藏",
                selectedDescription = "取消收藏",
                selectedTint = colors.accent,
                unselectedTint = colors.ink2,
                onClick = onToggleFavorite,
            )
            MpSmallIconButton(
                icon = Icons.Outlined.DeleteOutline,
                contentDescription = "删除",
                tint = colors.ink2,
                onClick = onDelete,
            )
            MpSmallIconButton(
                icon = Icons.Outlined.ContentCopy,
                contentDescription = "复制",
                tint = colors.ink2,
                onClick = onCopy,
            )
            Spacer(modifier = Modifier.weight(1f))
            MpInlineAction(
                text = "再用一次",
                icon = Icons.Outlined.NorthEast,
                onClick = onReuse,
            )
        }
    }
}
