package com.mouthpiece.app.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mouthpiece.app.model.Reply

/**
 * 单条回复卡片：风格名/emoji/序号 + 来源徽标 + 正文 + 操作按钮行。
 *
 * 对应 source：`source/com/mouthpiece/app/ui/components/ComponentsKt.java` 的 `ReplyCard`
 * （原始 Kotlin 位于 `Components.kt:148`）。布局照反编译结果还原：
 * - `ElevatedCard(fillMaxWidth, RoundedCornerShape(24.dp), containerColor = surface,
 *   defaultElevation = 2.dp)`，内容 `Column(padding(20.dp))`；
 * - 头部 `Row(CenterVertically)`：emoji(18.sp) + 8.dp + 风格名(titleMedium/onSurface)
 *   + weight(1f) + SourceBadge + 8.dp + 序号(position, labelSmall/onSurfaceVariant)；
 * - 正文：间距 16.dp + `bodyLarge` / `onSurface`；
 * - 操作行：间距 20.dp + `FilledTonalButton("复制")` + 4.dp
 *   + 分享 IconButton（`Icons.Default.Share`，contentDescription「分享为卡片」，可禁用）
 *   + 收藏 IconButton（`Icons.Default.Favorite`/`FavoriteBorder`，「取消收藏」/「收藏」，
 *   tint：已收藏 secondary、未收藏 onSurfaceVariant）
 *   + weight(1f) + 换一批 IconButton（`Icons.Default.Refresh`，contentDescription「换一批」，
 *   tint primary）。
 */
@Composable
fun ReplyCard(
    reply: Reply,
    position: String,
    onCopy: () -> Unit,
    onFavorite: () -> Unit,
    onShare: () -> Unit,
    onRegenerate: () -> Unit,
    modifier: Modifier = Modifier,
    shareEnabled: Boolean = true,
    isFavorite: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = scheme.surface),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = reply.emoji,
                    fontSize = 18.sp,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = reply.styleName,
                    color = scheme.onSurface,
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(modifier = Modifier.weight(1f))
                SourceBadge(source = reply.source)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = position,
                    color = scheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall,
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = reply.text,
                color = scheme.onSurface,
                style = MaterialTheme.typography.bodyLarge,
            )
            Spacer(modifier = Modifier.height(20.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                FilledTonalButton(onClick = onCopy) {
                    Text(text = "复制")
                }
                Spacer(modifier = Modifier.width(4.dp))
                IconButton(onClick = onShare, enabled = shareEnabled) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "分享为卡片",
                        tint = scheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onFavorite) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = if (isFavorite) "取消收藏" else "收藏",
                        tint = if (isFavorite) scheme.secondary else scheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                IconButton(onClick = onRegenerate) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "换一批",
                        tint = scheme.primary,
                    )
                }
            }
        }
    }
}
