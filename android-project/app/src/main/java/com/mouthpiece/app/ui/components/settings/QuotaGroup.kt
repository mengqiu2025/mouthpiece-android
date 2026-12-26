package com.mouthpiece.app.ui.components.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mouthpiece.app.model.QuotaState
import com.mouthpiece.app.ui.components.base.MpHairline
import com.mouthpiece.app.ui.components.base.MpTag
import com.mouthpiece.app.ui.components.base.MpTagTone
import com.mouthpiece.app.ui.theme.MpMotion
import com.mouthpiece.app.ui.theme.MpSpace
import com.mouthpiece.app.ui.theme.MpTheme
import com.mouthpiece.app.ui.theme.MpType

/**
 * 「今日额度」分组（DESIGN.md v6 §7.5）。
 *
 * 版式（v8）：`remaining` 34sp Bold + `/ limit 次` 17sp ink2 + 右侧 FREE/PRO 标签 →
 * 6dp 进度条（surface2 轨道 / accent 剩余量）→ 13sp ink2 次要的「今日已用」说明 → 分隔线 →
 * 「升级 Pro 无限次」文字动作（已是会员时换成权益说明，不再重复动作）。
 *
 * v6.6：进度条 fraction 用 220ms 过渡；PRO/FREE 标签用 [Crossfade]；
 * 「升级 Pro 无限次」行用 [AnimatedVisibility]（淡入 + 纵向展开，200ms 左右）。
 * v8 A6：与首页统一"剩余"口径，避免设置用「已用 1 / 10」、首页用「剩余 9 / 10」的混用。
 */
@Composable
fun SettingsQuotaGroup(
    quota: QuotaState,
    onProChange: (Boolean) -> Unit,
    header: String? = "今日额度",
    modifier: Modifier = Modifier,
) {
    val colors = MpTheme.colors
    SettingsGroupCard(header = header, modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = MpSpace.lg, vertical = 14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = if (quota.isPro) "无限" else "${quota.remaining}",
                        color = colors.ink,
                        style = MpType.display,
                    )
                    Text(
                        text = if (quota.isPro) " 次" else " / ${quota.limit} 次",
                        color = colors.ink2,
                        style = MpType.body,
                        modifier = Modifier.padding(bottom = 5.dp),
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                Crossfade(
                    targetState = quota.isPro,
                    animationSpec = tween(durationMillis = MpMotion.FAST, easing = MpMotion.Standard),
                    label = "quotaPlanTag",
                ) { isPro ->
                    MpTag(
                        text = if (isPro) "PRO" else "FREE",
                        tone = if (isPro) MpTagTone.Accent else MpTagTone.Neutral,
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            QuotaProgressBar(
                remaining = quota.remaining,
                limit = quota.limit,
                unlimited = quota.isPro,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (quota.isPro) {
                    "会员 · 无限次"
                } else {
                    "今日已用 ${quota.used} 次"
                },
                color = colors.ink2,
                style = MpType.caption,
            )
        }
        AnimatedVisibility(
            visible = !quota.isPro,
            enter = fadeIn(tween(MpMotion.FAST)) +
                expandVertically(
                    animationSpec = tween(MpMotion.BASE, easing = MpMotion.Standard),
                    expandFrom = Alignment.Top,
                ),
            exit = fadeOut(tween(140)) +
                shrinkVertically(
                    animationSpec = tween(200, easing = MpMotion.Standard),
                    shrinkTowards = Alignment.Top,
                ),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                MpHairline(startPadding = MpSpace.lg)
                SettingActionRow(
                    title = "升级 Pro 无限次",
                    onClick = { onProChange(true) },
                )
            }
        }
    }
}

/**
 * 6dp 额度进度条：surface2 轨道 + accent 剩余量（随使用减少）；会员态视为不限次（铺满）。
 *
 * v8：与首页统一为"剩余"口径，进度条画的是剩余 fraction；过渡仍为 220ms。
 * 画布本身带上 `ProgressBarRangeInfo`，读屏能读出进度，而不是一个无语义图形。
 */
@Composable
private fun QuotaProgressBar(
    remaining: Int,
    limit: Int,
    unlimited: Boolean,
) {
    val colors = MpTheme.colors
     val fraction = when {
        unlimited -> 1f
        limit <= 0 -> 0f
        else -> (remaining.toFloat() / limit.toFloat()).coerceIn(0f, 1f)
    }
    val animatedFraction by animateFloatAsState(
        targetValue = fraction,
        animationSpec = tween(durationMillis = MpMotion.BASE, easing = MpMotion.Standard),
        label = "quotaProgress",
    )
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .semantics {
                progressBarRangeInfo = if (unlimited) {
                    ProgressBarRangeInfo(1f, 0f..1f)
                } else {
                    ProgressBarRangeInfo(
                        remaining.coerceIn(0, limit).toFloat(),
                        0f..limit.toFloat(),
                    )
                }
            },
    ) {
        val radius = CornerRadius(size.height / 2f, size.height / 2f)
        drawRoundRect(
            color = colors.surface2,
            size = size,
            cornerRadius = radius,
        )
        if (animatedFraction > 0f) {
            drawRoundRect(
                color = colors.accent,
                size = Size(size.width * animatedFraction, size.height),
                cornerRadius = radius,
            )
        }
    }
}
