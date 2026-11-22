package com.mouthpiece.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mouthpiece.app.model.GenState
import com.mouthpiece.app.model.Reply
import com.mouthpiece.app.model.ReplyKey
import com.mouthpiece.app.model.StylePreset
import com.mouthpiece.app.ui.components.AiFallbackNotice
import com.mouthpiece.app.ui.components.AppHeader
import com.mouthpiece.app.ui.components.EmptyState
import com.mouthpiece.app.ui.components.LoadingCard
import com.mouthpiece.app.ui.components.ReplyCard
import com.mouthpiece.app.ui.state.ResultUiState

/**
 * 结果页（不是独立 Tab，由组合根按 `showResult` 决定是否进入，进入后隐藏底栏）。
 *
 * 入参是页面级不可变状态 [ResultUiState]（由 `ui/routes/ResultRoute` 从 MainUiState 收窄），
 * 首页输入、设置/配额等无关字段变化不会触发本屏重组；文案、布局与拆分前逐字一致。
 *
 * 忠实还原自 `source/com/mouthpiece/app/ui/screens/ResultScreenKt.java`：
 * - 系统返回键回到编辑页（`BackHandler`）；
 * - 顶部 `AppHeader`：「挑一句直接用」+ 原话单行截取 28 字 + 关闭样式返回按钮；
 * - `GenState.Done` → [DoneContent]：`HorizontalPager` 横向卡片 + [PageIndicator] +
 *   「换一批」按钮，`aiError` 非空时顶部显示 `AiFallbackNotice`；
 * - `GenState.Loading` → [LoadingContent]：「正在生成 done/total」+ 每风格一张 `LoadingCard`；
 * - `GenState.Failed` → `EmptyState("没能生成")` + 「重新生成」；
 * - `GenState.Idle` → `EmptyState("还没有结果")` + 「去输入」。
 *
 * 复制 / 收藏 / 分享 / 换一批的具体行为都交给 ViewModel，本屏只做状态渲染与回调转发。
 */
@Composable
fun ResultScreen(
    state: ResultUiState,
    onBack: () -> Unit,
    onCopy: (Reply) -> Unit,
    onFavorite: (Reply) -> Unit,
    onShare: (Reply) -> Unit,
    onRegenerate: () -> Unit,
) {
    BackHandler { onBack() }

    val selectedStyles = state.selectedStyles
    Column(modifier = Modifier.fillMaxSize()) {
        AppHeader(
            title = "挑一句直接用",
            subtitle = state.incoming.replace('\n', ' ').take(28),
            onBack = onBack,
        )
        Spacer(modifier = Modifier.height(4.dp))

        when (val genState = state.genState) {
            is GenState.Done -> DoneContent(
                replies = genState.replies,
                aiError = state.aiError,
                sharing = state.sharing,
                favoriteKeys = state.favoriteKeys,
                incoming = state.incoming,
                onCopy = onCopy,
                onFavorite = onFavorite,
                onShare = onShare,
                onRegenerate = onRegenerate,
            )

            is GenState.Loading -> LoadingContent(
                styles = selectedStyles,
                done = genState.done,
                total = genState.total,
            )

            is GenState.Failed -> Column(modifier = Modifier.fillMaxSize()) {
                EmptyState(title = "没能生成", subtitle = genState.message)
                CenterButton(text = "重新生成", onClick = onRegenerate)
            }

            GenState.Idle -> Column(modifier = Modifier.fillMaxSize()) {
                EmptyState(title = "还没有结果", subtitle = "回到输入页粘贴一句话试试")
                CenterButton(text = "去输入", onClick = onBack)
            }
        }
    }
}

/**
 * 生成完成态：横向分页展示每条回复。
 *
 * 对应 source：`ResultScreenKt.DoneContent`（`ResultScreen.kt:110`）。
 * - 回复列表为空时退回「还没有结果」空态 + 「重新生成」；
 * - 否则：`AiFallbackNotice`（有 `aiError` 时）→ `HorizontalPager`（`weight(1f)`，
 *   `contentPadding` 左右 20.dp、页间距 12.dp，`ReplyCard` 顺序即 `styles` 顺序）→
 *   圆点指示器 → 底部「换一批」按钮 → 28.dp 底部留白。
 * - 卡片序号形如 `1/3`；收藏态用 `ReplyKey(incoming.trim(), reply.text)` 判定；
 *   分享中（`sharing`）禁用分享按钮。
 */
@Composable
private fun DoneContent(
    replies: List<Reply>,
    aiError: String?,
    sharing: Boolean,
    favoriteKeys: Set<ReplyKey>,
    incoming: String,
    onCopy: (Reply) -> Unit,
    onFavorite: (Reply) -> Unit,
    onShare: (Reply) -> Unit,
    onRegenerate: () -> Unit,
) {
    if (replies.isEmpty()) {
        Column(modifier = Modifier.fillMaxSize()) {
            EmptyState(title = "还没有结果", subtitle = "回到输入页粘贴一句话试试")
            CenterButton(text = "重新生成", onClick = onRegenerate)
        }
        return
    }

    val pagerState = rememberPagerState(pageCount = { replies.size })
    Column(modifier = Modifier.fillMaxSize()) {
        if (aiError != null) {
            AiFallbackNotice(
                reason = aiError,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            )
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 20.dp),
            pageSpacing = 12.dp,
        ) { page ->
            val reply = replies[page]
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.TopStart,
            ) {
                ReplyCard(
                    reply = reply,
                    position = "${page + 1}/${replies.size}",
                    onCopy = { onCopy(reply) },
                    onFavorite = { onFavorite(reply) },
                    onShare = { onShare(reply) },
                    onRegenerate = onRegenerate,
                    shareEnabled = !sharing,
                    isFavorite = favoriteKeys.contains(ReplyKey(incoming.trim(), reply.text)),
                )
            }
        }

        PageIndicator(pagerState = pagerState, pageCount = replies.size)

        Button(
            onClick = onRegenerate,
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(18.dp),
        ) {
            Text(text = "换一批", style = MaterialTheme.typography.titleMedium)
        }

        Spacer(modifier = Modifier.height(28.dp))
    }
}

/**
 * 生成中态：进度文案 + 每个已选风格一张 `LoadingCard`。
 *
 * 对应 source：`ResultScreenKt.LoadingContent`（`ResultScreen.kt:208`）。
 * - `Column(fillMaxSize + padding(horizontal = 20.dp), spacedBy(12.dp))`；
 * - 进度文案「正在生成 done/total」单行省略；
 * - 进度值 = `done / total` 夹取到 0–1，`total == 0` 时取 0；
 * - 第二张卡片（index == 1）后额外补 2.dp，与原实现一致。
 *
 * 说明：source 的 `LoadingContent` 还接收一个 `onRegenerate` 回调但从未使用，
 * 这里按「只保留实际用到的参数」省略（对渲染无影响）。
 */
@Composable
private fun LoadingContent(
    styles: List<StylePreset>,
    done: Int,
    total: Int,
) {
    val progress = if (total == 0) 0f else (done.toFloat() / total).coerceIn(0f, 1f)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "正在生成 $done/$total",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        styles.forEachIndexed { index, style ->
            LoadingCard(style = style, progress = progress)
            if (index == 1) {
                Spacer(modifier = Modifier.height(2.dp))
            }
        }
    }
}

/**
 * 分页圆点指示器：当前页 10.dp 实心 primary，其余 7.dp outline。
 *
 * 对应 source：`ResultScreenKt.PageIndicator`（`ResultScreen.kt:175`）。
 */
@Composable
private fun PageIndicator(pagerState: PagerState, pageCount: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(pageCount) { index ->
            val selected = index == pagerState.currentPage
            Box(
                modifier = Modifier
                    .padding(4.dp)
                    .size(if (selected) 10.dp else 7.dp)
                    .clip(CircleShape)
                    .background(
                        if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outline
                        },
                    ),
            )
        }
    }
}

/**
 * 居中大按钮（空态/错误态用）。
 *
 * 对应 source：`ResultScreenKt.CenterButton`（`ResultScreen.kt:233`）：
 * `Box(fillMaxWidth + padding(horizontal = 20.dp), Center)` 内包一个
 * 56.dp 高、圆角 18.dp 的全宽 `Button`，文案样式 `titleMedium`。
 */
@Composable
private fun CenterButton(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Button(
            onClick = onClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(18.dp),
        ) {
            Text(text = text, style = MaterialTheme.typography.titleMedium)
        }
    }
}
