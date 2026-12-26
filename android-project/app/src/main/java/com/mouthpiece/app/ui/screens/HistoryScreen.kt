package com.mouthpiece.app.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mouthpiece.app.model.HistoryItem
import com.mouthpiece.app.ui.components.base.MpDialog
import com.mouthpiece.app.ui.components.base.MpEmptyState
import com.mouthpiece.app.ui.components.base.MpGroupCard
import com.mouthpiece.app.ui.components.base.MpHairline
import com.mouthpiece.app.ui.components.base.MpLargeTitleHeader
import com.mouthpiece.app.ui.components.base.MpSearchField
import com.mouthpiece.app.ui.components.base.MpSectionHeader
import com.mouthpiece.app.ui.components.base.MpSegmented
import com.mouthpiece.app.ui.components.base.MpTextButton
import com.mouthpiece.app.ui.components.base.mpBottomScrollFade
import com.mouthpiece.app.ui.components.history.HistoryGrouping
import com.mouthpiece.app.ui.components.history.HistoryDayGroup
import com.mouthpiece.app.ui.components.history.HistoryRow
import com.mouthpiece.app.ui.theme.MpSize
import com.mouthpiece.app.ui.theme.MpSpace
import com.mouthpiece.app.ui.theme.MpTheme
import com.mouthpiece.app.ui.theme.MpType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 历史页（DESIGN.md v3 §6.3）。
 *
 * 版式：
 * `MpLargeTitleHeader("历史", 右侧「清空」)` → 搜索栏 → 「全部 / 只看收藏」分段控件 →
 * 按天分组的分组列表（`MpSectionHeader` + `MpGroupCard` + `HistoryRow`）。
 *
 * 行为全部沿用旧实现：
 * - 搜索是受控的（词在 `HistoryViewModel`，本页只回传输入）；
 * - 分段控件映射现有 `onlyFavorite` 与 `toggleOnlyFavorite` 回调：
 *   点「只看收藏」时若当前不是只看收藏才切换，点「全部」时若当前是只看收藏才切换；
 * - v8：搜索栏上方不再放红色「清空」；改为列表末尾低强调的「清空历史」，仍走破坏性二次确认；
 * - 收藏 / 删除 / 复制 / 「再用一次」分别回传 `onToggleFavorite / onDelete / onCopy / onReuse`；
 *   删除前必须经过 `MpDialog` 确认，确认后才真正调用 `onDelete`；
 * - 按天分组只做视觉分组（[HistoryGrouping]），不改变列表顺序。
 *
 * 时间格式沿用旧实现：`MM-dd HH:mm`，系统默认时区。
 */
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
    onCopy: (HistoryItem) -> Unit,
) {
    val colors = MpTheme.colors
    var confirmClear by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<HistoryItem?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        MpLargeTitleHeader(
            title = "历史",
        )

        MpSearchField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = "搜索",
            modifier = Modifier.padding(horizontal = MpSpace.screenH),
        )

        MpSegmented(
            options = listOf("全部", "只看收藏"),
            selectedIndex = if (onlyFavorite) 1 else 0,
            onSelect = { index ->
                // 只在需要切换时调用 toggle，保证与原有布尔回调语义一致
                when {
                    index == 1 && !onlyFavorite -> onToggleFavoriteFilter()
                    index == 0 && onlyFavorite -> onToggleFavoriteFilter()
                }
            },
            modifier = Modifier.padding(horizontal = MpSpace.screenH, vertical = MpSpace.sm),
        )

        if (items.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                if (query.isNotBlank()) {
                    MpEmptyState(
                        icon = Icons.Outlined.Search,
                        title = "没有找到",
                    )
                } else {
                    MpEmptyState(
                        icon = Icons.Outlined.History,
                        title = "还没有记录",
                    )
                }
            }
        } else {
            // v6.4：500 条历史的分组/日期换算移到后台线程，避免首次进入历史页时
            // 在主线程做全量扫描造成长帧（真机首次进入 p99 109ms）。
            val groups by produceState<List<HistoryDayGroup>?>(initialValue = null, key1 = items) {
                value = withContext(Dispatchers.Default) { HistoryGrouping.group(items) }
            }
            val resolved = groups
            if (resolved == null) {
                Box(modifier = Modifier.fillMaxWidth().weight(1f))
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .mpBottomScrollFade(MpSize.listBottomFade),
                    contentPadding = PaddingValues(bottom = MpSpace.xxl + MpSize.navBarReserved),
                ) {
                    resolved.forEachIndexed { groupIndex, group ->
                    // 同一日期可能在列表里出现多组（顺序以 VM 为准），key 里带上组序号避免重复
                    item(key = "day-$groupIndex-${group.date}") {
                        MpSectionHeader(
                            text = HistoryGrouping.dayLabel(group.date),
                            trailing = {
                                Text(
                                    text = "${group.count} 条",
                                    color = colors.ink2,
                                    style = MpType.caption,
                                    maxLines = 1,
                                )
                            },
                        )
                    }
                    item(key = "group-$groupIndex-${group.date}") {
                        MpGroupCard(modifier = Modifier.padding(horizontal = MpSpace.screenH)) {
                            group.items.forEachIndexed { rowIndex, item ->
                                if (rowIndex > 0) {
                                    MpHairline(startPadding = 16.dp)
                                }
                                HistoryRow(
                                    item = item,
                                    onToggleFavorite = { onToggleFavorite(item.id) },
                                    onDelete = { pendingDelete = item },
                                    onReuse = { onReuse(item) },
                                    onCopy = { onCopy(item) },
                                )
                            }
                        }
                    }
                    }
                    if (items.isNotEmpty()) {
                        item(key = "clear-history") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = MpSpace.sm, bottom = MpSpace.xs),
                                contentAlignment = Alignment.Center,
                            ) {
                                MpTextButton(
                                    text = "清空历史",
                                    icon = Icons.Outlined.DeleteOutline,
                                    tint = colors.ink2,
                                    style = MpType.lead.copy(fontWeight = FontWeight.Medium),
                                    onClick = { confirmClear = true },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmClear) {
        MpDialog(
            title = "清空全部历史？",
            confirmText = "确认清除",
            destructive = true,
            onConfirm = {
                onClear()
                confirmClear = false
            },
            onDismiss = { confirmClear = false },
        )
    }

    val deleteTarget = pendingDelete
    if (deleteTarget != null) {
        MpDialog(
            title = "删除这条记录？",
            confirmText = "删除",
            destructive = true,
            onConfirm = {
                onDelete(deleteTarget.id)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        )
    }
}
