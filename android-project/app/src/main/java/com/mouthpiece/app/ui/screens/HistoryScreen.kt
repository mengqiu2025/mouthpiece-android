package com.mouthpiece.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mouthpiece.app.model.HistoryItem
import com.mouthpiece.app.ui.components.AppHeader
import com.mouthpiece.app.ui.components.ConfirmDialog
import com.mouthpiece.app.ui.components.EmptyState
import com.mouthpiece.app.ui.components.FavoriteMark
import com.mouthpiece.app.ui.components.PillToggle
import com.mouthpiece.app.ui.components.TagPill
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * 历史页。
 *
 * 忠实还原自 `source/com/mouthpiece/app/ui/screens/HistoryScreenKt.java`：
 * - 顶部 [AppHeader] + 「清空全部」动作（仅在列表非空时出现，点击弹二次确认 [ConfirmDialog]）；
 * - 搜索框（label「搜索原话或回复」）+ 「只看收藏」[PillToggle]；列表为空时右侧补「暂无记录」[TagPill]；
 * - 空态 [EmptyState]；列表为 [LazyColumn]，条目是 [HistoryCard]；
 * - 条目点「再次生成同款」回调 [onReuse]。
 *
 * 过滤逻辑不在这里：VM 已按「只看收藏 → 关键词（原话或回复，忽略大小写）」过滤后下发。
 * 时间格式沿用原实现：`MM-dd HH:mm`，系统默认时区。
 */
private val historyTimeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("MM-dd HH:mm")

private fun formatHistoryTime(millis: Long): String =
    Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).format(historyTimeFormatter)

@Composable
fun HistoryScreen(
    items: List<HistoryItem>,
    query: String,
    onlyFavorite: Boolean,
    onQueryChange: (String) -> Unit,
    onToggleFavoriteFilter: () -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    onClear: () -> Unit,
    onReuse: (HistoryItem) -> Unit,
) {
    var confirmClear by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        AppHeader(
            title = "历史",
            subtitle = "共 ${items.size} 条",
            actions = {
                if (items.isNotEmpty()) {
                    TextButton(onClick = { confirmClear = true }) {
                        Text(text = "清空全部")
                    }
                }
            },
        )

        if (confirmClear) {
            ConfirmDialog(
                title = "清空全部历史？",
                message = "将删除本机保存的全部历史记录，且无法恢复（不受当前搜索 / 只看收藏筛选影响）。",
                onConfirm = onClear,
                onDismiss = { confirmClear = false },
            )
        }

        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .fillMaxWidth(),
            label = { Text(text = "搜索原话或回复") },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
        )

        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PillToggle(
                text = "只看收藏",
                selected = onlyFavorite,
                onClick = onToggleFavoriteFilter,
            )
            if (items.isEmpty()) {
                TagPill(
                    text = "暂无记录",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (items.isEmpty()) {
            EmptyState(
                title = "还没有记录",
                subtitle = "复制、收藏或分享一条回复后，会自动沉淀到这里",
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 20.dp,
                    top = 0.dp,
                    end = 20.dp,
                    bottom = 32.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(items = items, key = { it.id }) { item ->
                    HistoryCard(
                        item = item,
                        onToggleFavorite = { onToggleFavorite(item.id) },
                        onDelete = { onDelete(item.id) },
                        onReuse = { onReuse(item) },
                    )
                }
            }
        }
    }
}

/**
 * 历史条目卡。
 *
 * 结构照反编译的 `HistoryCard`：ElevatedCard(20.dp 圆角、surface 底色) 内 18.dp 内边距：
 * 顶行 = 风格 TagPill + 时间 + 收藏按钮 + 删除按钮；随后原话（labelSmall，最多 2 行省略）、回复
 * （bodyLarge）；底部右对齐「再次生成同款」。
 */
@Composable
private fun HistoryCard(
    item: HistoryItem,
    onToggleFavorite: () -> Unit,
    onDelete: () -> Unit,
    onReuse: () -> Unit,
) {
    // 时间格式化只在条目（createdAt）变化时执行一次，避免每次重组都新建 Instant/格式化
    val timeText = remember(item.createdAt) { formatHistoryTime(item.createdAt) }

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TagPill(text = item.styleName)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = timeText,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall,
                )
                Spacer(modifier = Modifier.weight(1f))
                IconButton(onClick = onToggleFavorite) {
                    FavoriteMark(active = item.favorite)
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "删除",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Text(
                text = item.incoming,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = item.reply,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodyLarge,
            )
            Spacer(modifier = Modifier.height(12.dp))
            TextButton(
                onClick = onReuse,
                modifier = Modifier.align(Alignment.End),
            ) {
                Text(text = "再次生成同款")
            }
        }
    }
}
