package com.mouthpiece.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.mouthpiece.app.model.ReplySource

/**
 * 回复来源徽标：AI 生成 / 离线模板。
 *
 * 对应 source：`source/com/mouthpiece/app/ui/components/ComponentsKt.java` 的 `SourceBadge`
 * （原始 Kotlin 位于 `Components.kt:225`）。布局照反编译结果还原：
 * - AI：背景 `primaryContainer`、文字 `onPrimaryContainer`；
 * - 离线：背景 `surfaceVariant`、文字 `onSurfaceVariant`；
 * - 容器：`clip(RoundedCornerShape(8.dp)).background(颜色).padding(horizontal = 8.dp, vertical = 3.dp)`，
 *   文字为 `source.label`（模型内文案「AI」/「离线」），样式 `labelSmall`。
 */
@Composable
fun SourceBadge(source: ReplySource) {
    val scheme = MaterialTheme.colorScheme
    val background = if (source == ReplySource.AI) scheme.primaryContainer else scheme.surfaceVariant
    val foreground = if (source == ReplySource.AI) scheme.onPrimaryContainer else scheme.onSurfaceVariant
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(background)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(
            text = source.label,
            color = foreground,
            style = MaterialTheme.typography.labelSmall,
        )
    }
}
