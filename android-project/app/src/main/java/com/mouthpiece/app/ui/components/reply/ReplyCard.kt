package com.mouthpiece.app.ui.components.reply

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mouthpiece.app.domain.recommend.ReplyStrategies
import com.mouthpiece.app.model.Reply
import com.mouthpiece.app.ui.components.base.MpGlassKind
import com.mouthpiece.app.ui.components.base.MpGlassPanel
import com.mouthpiece.app.ui.components.base.MpInlineAction
import com.mouthpiece.app.ui.components.base.MpTag
import com.mouthpiece.app.ui.components.base.MpTagTone
import com.mouthpiece.app.ui.components.base.mpPressable
import com.mouthpiece.app.ui.theme.MpSize
import com.mouthpiece.app.ui.theme.MpSpace
import com.mouthpiece.app.ui.theme.MpTheme
import com.mouthpiece.app.ui.theme.MpType
import kotlinx.coroutines.delay

/**
 * 一条回复候选的卡片（v7「推荐主卡 + 紧凑备选」）。
 *
 * - 推荐项（[emphasized] = true）：18sp 正文、橙色文字边 + 轻暖染色、底部 48dp 实心「复制」
 *   占据主操作位；分享 / 收藏为带文字的 48dp 动作。它是结果页唯一的橙色主操作。
 * - 其余两条：紧凑玻璃卡，同样显示完整正文与 48dp 动作，但视觉权重更低。
 * - 复制后按钮原地变「已复制」1.5s，然后恢复；不弹窗、不跳页（笔记 06：用状态变化替代成功弹窗）。
 */
@Composable
fun ReplyCard(
    reply: Reply,
    isRecommended: Boolean,
    isFavorite: Boolean,
    shareEnabled: Boolean,
    onCopy: () -> Unit,
    onFavorite: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
    emphasized: Boolean = false,
) {
    val colors = MpTheme.colors
    var copied by remember(reply.text) { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (copied) {
            delay(1500)
            copied = false
        }
    }

    val shape = RoundedCornerShape(if (emphasized) 26.dp else 22.dp)
    val tint = if (emphasized) colors.accent.copy(alpha = 0.055f) else Color.Transparent

    MpGlassPanel(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        kind = if (emphasized) MpGlassKind.Reading else MpGlassKind.Frosted,
        tint = tint,
    ) {
        if (emphasized) {
            // 暖橙边缘：一条在玻璃之上画的细边，给推荐主卡一点温度。
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .border(
                        width = 1.dp,
                        color = colors.accent.copy(alpha = 0.24f),
                        shape = shape,
                    ),
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (emphasized) 16.dp else 14.dp,
                    vertical = if (emphasized) 15.dp else 12.dp,
                ),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${ReplyStrategies.of(reply.styleId).label} · ${reply.styleName}",
                    color = colors.ink2,
                    style = MpType.caption.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (isRecommended) {
                    Spacer(modifier = Modifier.width(4.dp))
                    MpTag(text = "推荐", tone = MpTagTone.Recommend)
                }
            }
            Spacer(modifier = Modifier.height(if (emphasized) 8.dp else 6.dp))
            Text(
                text = reply.text,
                color = colors.ink,
                style = if (emphasized) {
                    MpType.body.copy(
                        fontSize = 18.sp,
                        lineHeight = 28.sp,
                        fontWeight = FontWeight.Normal,
                    )
                } else {
                    MpType.body
                },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(MpSpace.sm))
            if (emphasized) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CopyPill(
                        copied = copied,
                        onClick = {
                            copied = true
                            onCopy()
                        },
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(MpSpace.xs))
                    MpInlineAction(
                        text = "分享",
                        icon = Icons.Outlined.Share,
                        tint = colors.ink2,
                        enabled = shareEnabled,
                        onClick = onShare,
                    )
                    MpInlineAction(
                        text = if (isFavorite) "已收藏" else "收藏",
                        icon = if (isFavorite) Icons.Outlined.Favorite else Icons.Outlined.FavoriteBorder,
                        tint = if (isFavorite) colors.accentInk else colors.ink2,
                        onClick = onFavorite,
                        modifier = Modifier.semantics {
                            stateDescription = if (isFavorite) "已收藏" else "未收藏"
                        },
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MpInlineAction(
                        text = if (copied) "已复制" else "复制",
                        icon = Icons.Outlined.ContentCopy,
                        onClick = {
                            copied = true
                            onCopy()
                        },
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    MpInlineAction(
                        text = "分享",
                        icon = Icons.Outlined.Share,
                        tint = colors.ink2,
                        enabled = shareEnabled,
                        onClick = onShare,
                    )
                    MpInlineAction(
                        text = if (isFavorite) "已收藏" else "收藏",
                        icon = if (isFavorite) Icons.Outlined.Favorite else Icons.Outlined.FavoriteBorder,
                        tint = if (isFavorite) colors.accentInk else colors.ink2,
                        onClick = onFavorite,
                        modifier = Modifier.semantics {
                            stateDescription = if (isFavorite) "已收藏" else "未收藏"
                        },
                    )
                }
            }
        }
    }
}

/** 推荐主卡底部的实心主操作：48dp 高，复制后原地变成「已复制」。 */
@Composable
private fun CopyPill(
    copied: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MpTheme.colors
    val shape = RoundedCornerShape(26.dp)
    Row(
        modifier = modifier
            .heightIn(min = MpSize.touch)
            .clip(shape)
            .background(
                brush = Brush.verticalGradient(
                    listOf(
                        lerp(colors.accent, Color.White, if (colors.isDark) 0.12f else 0.14f),
                        colors.accent,
                    ),
                ),
            )
            .mpPressable(onClickLabel = if (copied) "已复制" else "复制", onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Outlined.ContentCopy,
            contentDescription = null,
            tint = colors.onAccent,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = if (copied) "已复制" else "复制",
            color = colors.onAccent,
            style = MpType.headline,
            maxLines = 1,
        )
    }
}
