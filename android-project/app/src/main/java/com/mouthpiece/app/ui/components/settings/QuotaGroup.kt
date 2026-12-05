package com.mouthpiece.app.ui.components.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.mouthpiece.app.ui.theme.MpSpace
import com.mouthpiece.app.ui.theme.MpTheme
import com.mouthpiece.app.ui.theme.MpType

/**
 * 「今日额度」分组（DESIGN.md v3 §6.5）。
 *
 * 版式：`used` 34sp Bold + `/ limit 次` 17sp ink2 + 右侧 FREE/PRO 标签 →
 * 6dp 进度条（surface2 轨道 / accent 填充）→ 13sp ink2 剩余说明 → 分隔线 →
 * 「升级 Pro 无限次」文字动作（已是会员时换成权益说明，不再重复动作）。
 *
 * 行为不变：额度完全来自 [QuotaState]；升级动作只是把既有的本地会员开关打开
 * （`onProChange(true)`，无支付），真正的演示入口仍是「会员」分组里的开关。
 */
@Composable
fun SettingsQuotaGroup(
    quota: QuotaState,
    onProChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MpTheme.colors
    SettingsGroupCard(header = "今日额度", modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = MpSpace.lg, vertical = 14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = "${quota.used}",
                        color = colors.ink,
                        style = MpType.display,
                    )
                    Text(
                        text = " / ${quota.limit} 次",
                        color = colors.ink2,
                        style = MpType.body,
                        modifier = Modifier.padding(bottom = 5.dp),
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                MpTag(
                    text = if (quota.isPro) "PRO" else "FREE",
                    tone = if (quota.isPro) MpTagTone.Accent else MpTagTone.Neutral,
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            QuotaProgressBar(
                used = quota.used,
                limit = quota.limit,
                unlimited = quota.isPro,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (quota.isPro) {
                    "会员 · 无限次"
                } else {
                    "今日剩余 ${quota.remaining} 次"
                },
                color = colors.ink2,
                style = MpType.caption,
            )
        }
        MpHairline(startPadding = MpSpace.lg)
        if (!quota.isPro) {
            SettingActionRow(
                title = "升级 Pro 无限次",
                onClick = { onProChange(true) },
            )
        }
    }
}

/**
 * 6dp 额度进度条：surface2 轨道 + accent 已用量；会员态视为不限次（铺满）。
 *
 * 画布本身带上 `ProgressBarRangeInfo`，读屏能读出进度，而不是一个无语义图形。
 */
@Composable
private fun QuotaProgressBar(
    used: Int,
    limit: Int,
    unlimited: Boolean,
) {
    val colors = MpTheme.colors
    val fraction = when {
        unlimited -> 1f
        limit <= 0 -> 0f
        else -> (used.toFloat() / limit.toFloat()).coerceIn(0f, 1f)
    }
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f)
            },
    ) {
        val radius = CornerRadius(size.height / 2f, size.height / 2f)
        drawRoundRect(
            color = colors.surface2,
            size = size,
            cornerRadius = radius,
        )
        if (fraction > 0f) {
            drawRoundRect(
                color = colors.accent,
                size = Size(size.width * fraction, size.height),
                cornerRadius = radius,
            )
        }
    }
}
