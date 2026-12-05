package com.mouthpiece.app.ui.components.reply

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mouthpiece.app.model.Reply
import com.mouthpiece.app.model.ReplyKey
import com.mouthpiece.app.ui.theme.MpSpace

/**
 * 结果页的对话线程（DESIGN.md §6.2）：对方灰气泡 → 分隔行 →（失败提示）→ 右对齐候选气泡。
 *
 * 纵向滚动的 `Column`（不是 pager）：所有候选按消息顺序自然展开，第一条为推荐项。
 * 页面左右留白 16dp、底部 20dp，交给本组件统一处理；避免嵌套滚动。
 *
 * 行为与旧版一致：
 * - 原话非空才渲染对方气泡；
 * - 有 `aiError` 时在候选气泡上方插入失败提示，并可携带「重试」回传 `onRetry`；
 * - 收藏态判定键沿用 `ReplyKey(incoming.trim(), reply.text)`；
 * - 分享按钮是否可点由调用方用 `sharing` 换算后传入 [shareEnabled]。
 *
 * @param replies 生成结果，顺序即展示顺序（第一条推荐）
 * @param incoming 对方原话，用于气泡与收藏去重键
 * @param aiError 非空时展示离线模板回退提示
 * @param shareEnabled 分享中为 false（逐个回复禁用分享按钮）
 * @param favoriteKeys 当前已收藏回复的去重键集合
 * @param onRetry 失败提示里的重试动作（可选，转发给 ViewModel 的 regenerate）
 */
@Composable
fun ReplyStream(
    replies: List<Reply>,
    incoming: String,
    aiError: String?,
    shareEnabled: Boolean,
    favoriteKeys: Set<ReplyKey>,
    onCopy: (Reply) -> Unit,
    onFavorite: (Reply) -> Unit,
    onShare: (Reply) -> Unit,
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null,
) {
    val incomingKey = incoming.trim()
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
        ReplyThreadDivider(text = "为你写了 ${replies.size} 条")
        if (aiError != null) {
            Spacer(modifier = Modifier.height(16.dp))
            ReplyFallbackNotice(onRetry = onRetry)
        }
        Spacer(modifier = Modifier.height(16.dp))
        replies.forEachIndexed { index, reply ->
            if (index > 0) {
                Spacer(modifier = Modifier.height(16.dp))
            }
            ReplyBubble(
                reply = reply,
                isRecommended = index == 0,
                isFavorite = favoriteKeys.contains(ReplyKey(incomingKey, reply.text)),
                shareEnabled = shareEnabled,
                onCopy = { onCopy(reply) },
                onFavorite = { onFavorite(reply) },
                onShare = { onShare(reply) },
            )
        }
    }
}
