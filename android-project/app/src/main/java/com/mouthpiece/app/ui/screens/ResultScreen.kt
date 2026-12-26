package com.mouthpiece.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.mouthpiece.app.model.GenState
import com.mouthpiece.app.model.Reply
import com.mouthpiece.app.model.ReplyKey
import com.mouthpiece.app.ui.components.base.MpButtonSecondary
import com.mouthpiece.app.ui.components.base.MpEmptyState
import com.mouthpiece.app.ui.components.base.MpGlassPanel
import com.mouthpiece.app.ui.components.base.MpGlassKind
import com.mouthpiece.app.ui.components.base.MpLargeTitleHeader
import com.mouthpiece.app.ui.components.base.MpTextButton
import com.mouthpiece.app.ui.components.reply.LoadingThread
import com.mouthpiece.app.ui.components.reply.ReplyStream
import com.mouthpiece.app.ui.state.ResultUiState
import com.mouthpiece.app.ui.theme.MpRadius
import com.mouthpiece.app.ui.theme.MpSpace
import com.mouthpiece.app.ui.theme.MpTheme

/**
 * 结果页（DESIGN.md v3 §6.2，Apple Messages 式对话线程）。
 *
 * 不是独立 Tab：由组合根按 `showResult` 决定是否进入，进入后隐藏底部导航（AppRoot 负责），
 * 本屏不使用 `Scaffold`。
 *
 * 结构：
 * - [MpLargeTitleHeader]：返回 chevron + 34sp「回复备选」+ 15sp「对方：原话单行」；
 * - 完成态：`ReplyStream`（对方灰气泡 → 分隔行 → 失败提示 → 右对齐候选气泡），
 *   底部固定「换一批」plain 文字按钮（surface + 顶部 1px 分隔）；
 * - 加载态：`LoadingThread`（对方气泡 + 打字气泡 +「正在写 · x/y」+ 每风格骨架气泡）；
 * - 失败 / 空结果：`MpEmptyState` + 次级按钮（重试 / 去输入）。
 *
 * 行为与旧版一致：`BackHandler` 返回编辑页；复制 / 收藏 / 分享 / 换一批全部转发给 ViewModel；
 * 分享卡片生成中禁用分享；收藏态用 `ReplyKey(incoming.trim(), reply.text)` 判定。
 *
 * 系统栏避让：底部导航栏留白由 AppRoot 的 `Scaffold` innerPadding 统一提供，
 * 这里不再叠加 `navigationBarsPadding()`（会双倍留白）；`imePadding()` 只用于极端情况下
 * 键盘弹出时让底部条仍可见。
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
    ) {
        MpLargeTitleHeader(
            title = "回复备选",
            onBack = onBack,
        )
        when (val genState = state.genState) {
            is GenState.Done -> DoneContent(
                replies = genState.replies,
                incoming = state.incoming,
                aiError = state.aiError,
                sharing = state.sharing,
                favoriteKeys = state.favoriteKeys,
                quotaIsPro = state.quotaIsPro,
                onCopy = onCopy,
                onFavorite = onFavorite,
                onShare = onShare,
                onRegenerate = onRegenerate,
                modifier = Modifier.weight(1f),
            )

            is GenState.Loading -> LoadingThread(
                styles = state.selectedStyles,
                incoming = state.incoming,
                done = genState.done,
                total = genState.total,
                modifier = Modifier.weight(1f),
            )

            is GenState.Failed -> ResultEmptyContent(
                icon = Icons.Outlined.ErrorOutline,
                title = "没写出来",
                actionText = "重试",
                onAction = onRegenerate,
                modifier = Modifier.weight(1f),
            )

            GenState.Idle -> ResultEmptyContent(
                icon = Icons.Outlined.ChatBubbleOutline,
                title = "还没有结果",
                actionText = "去输入",
                onAction = onBack,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/**
 * 完成态：有结果时渲染对话线程 + 底部固定「换一批」；空结果回退「没写出来」空态。
 *
 * 收藏态判定键在这里统一传入 [ReplyStream]（`incoming.trim()` + 回复正文），
 * 与旧版实现完全一致；`aiError` 交给 `ReplyStream` 决定是否在气泡上方显示回退提示。
 */
@Composable
private fun DoneContent(
    replies: List<Reply>,
    incoming: String,
    aiError: String?,
    sharing: Boolean,
    favoriteKeys: Set<ReplyKey>,
    quotaIsPro: Boolean,
    onCopy: (Reply) -> Unit,
    onFavorite: (Reply) -> Unit,
    onShare: (Reply) -> Unit,
    onRegenerate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (replies.isEmpty()) {
        ResultEmptyContent(
            icon = Icons.Outlined.ErrorOutline,
            title = "没写出来",
            actionText = "重试",
            onAction = onRegenerate,
            modifier = modifier,
        )
        return
    }

    Column(modifier = modifier.fillMaxSize()) {
        ReplyStream(
            replies = replies,
            incoming = incoming,
            aiError = aiError,
            shareEnabled = !sharing,
            favoriteKeys = favoriteKeys,
            onCopy = onCopy,
            onFavorite = onFavorite,
            onShare = onShare,
            onRetry = onRegenerate,
            modifier = Modifier.weight(1f),
        )
        RegenerateBar(onRegenerate = onRegenerate, quotaIsPro = quotaIsPro)
    }
}

/**
 * 底部固定操作条（v4）：悬浮液态玻璃胶囊，居中「换一批」。
 */
@Composable
private fun RegenerateBar(onRegenerate: () -> Unit, quotaIsPro: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = MpSpace.screenH, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        MpGlassPanel(
            modifier = Modifier.fillMaxWidth(),
            shape = MpRadius.floating,
            kind = MpGlassKind.Clear,
            elevated = true,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                MpTextButton(
                    text = if (quotaIsPro) "换一批 · 不限次" else "换一批 · 1 次",
                    icon = Icons.Outlined.Refresh,
                    onClick = onRegenerate,
                )
            }
        }
    }
}

/** 失败 / 空态：居中 `MpEmptyState` + 次级按钮（重试 / 去输入）。 */
@Composable
private fun ResultEmptyContent(
    icon: ImageVector,
    title: String,
    actionText: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        MpEmptyState(
            icon = icon,
            title = title,
            action = {
                MpButtonSecondary(
                    text = actionText,
                    onClick = onAction,
                )
            },
        )
    }
}
