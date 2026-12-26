package com.mouthpiece.app.ui.components.reply

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mouthpiece.app.domain.recommend.ReplyStrategies
import com.mouthpiece.app.model.Reply
import com.mouthpiece.app.model.ReplyKey
import com.mouthpiece.app.ui.components.base.mpPressable
import com.mouthpiece.app.ui.theme.MpMotion
import com.mouthpiece.app.ui.theme.MpSize
import com.mouthpiece.app.ui.theme.MpSpace
import com.mouthpiece.app.ui.theme.MpTheme
import com.mouthpiece.app.ui.theme.MpType

/**
 * 结果页的回复流（v8）：按沟通策略排序的推荐主卡 + 「另外 N 条」可折叠备选。
 *
 * - 对方原话灰色气泡仍在本流顶部；
 * - 回复先按 稳妥得体 → 自然直接 → 温和坚定 排序；推荐位只从稳妥得体 / 温和坚定中选，
 *   不再无条件把第一条叫"推荐"；没有可推荐的稳妥策略时主卡不带"推荐"药丸；
 * - 主卡（[ReplyCard] emphasized）是唯一带实心橙色「复制」的卡片；
 * - 其余候选默认展开、可一键收起；折叠头 48dp、始终显示数量与方向箭头；
 * - 收藏 / 分享 / 复制通过 `ReplyKey(incoming.trim(), reply.text)` 与旧版保持一致。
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
    val colors = MpTheme.colors
    val incomingKey = incoming.trim()
    var alternativesExpanded by rememberSaveable { mutableStateOf(true) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (alternativesExpanded) 180f else 0f,
        animationSpec = tween(durationMillis = MpMotion.FAST, easing = MpMotion.Standard),
        label = "alternativesChevron",
    )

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

        val orderedReplies = remember(replies) { ReplyStrategies.ordered(replies) }
        val recommended = remember(replies) { ReplyStrategies.recommended(replies) }
        val mainReply = recommended ?: orderedReplies.firstOrNull()
        if (mainReply != null) {
            ReplyCard(
                reply = mainReply,
                isRecommended = recommended != null,
                isFavorite = favoriteKeys.contains(ReplyKey(incomingKey, mainReply.text)),
                shareEnabled = shareEnabled,
                onCopy = { onCopy(mainReply) },
                onFavorite = { onFavorite(mainReply) },
                onShare = { onShare(mainReply) },
                emphasized = true,
            )
        }

        val alternatives = orderedReplies.filterNot { it === mainReply }
        if (alternatives.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = MpSize.touch)
                    .mpPressable(onClickLabel = "另外 ${alternatives.size} 条") {
                        alternativesExpanded = !alternativesExpanded
                    }
                    .semantics {
                        stateDescription = if (alternativesExpanded) "已展开" else "已收起"
                    }
                    .padding(horizontal = MpSpace.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "另外 ${alternatives.size} 条",
                    color = colors.ink2,
                    style = MpType.caption.copy(fontWeight = FontWeight.SemiBold),
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = Icons.Outlined.KeyboardArrowDown,
                    contentDescription = null,
                    tint = colors.ink2,
                    modifier = Modifier
                        .size(20.dp)
                        .graphicsLayer { rotationZ = chevronRotation },
                )
            }
            AnimatedVisibility(
                visible = alternativesExpanded,
                enter = fadeIn(tween(MpMotion.FAST)) +
                    expandVertically(tween(MpMotion.BASE, easing = MpMotion.Standard)),
                exit = fadeOut(tween(120)) +
                    shrinkVertically(tween(MpMotion.FAST)),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    alternatives.forEachIndexed { index, reply ->
                        if (index > 0) {
                            Spacer(modifier = Modifier.height(MpSpace.md))
                        }
                        ReplyCard(
                            reply = reply,
                            isRecommended = false,
                            isFavorite = favoriteKeys.contains(ReplyKey(incomingKey, reply.text)),
                            shareEnabled = shareEnabled,
                            onCopy = { onCopy(reply) },
                            onFavorite = { onFavorite(reply) },
                            onShare = { onShare(reply) },
                        )
                    }
                }
            }
        }
    }
}
