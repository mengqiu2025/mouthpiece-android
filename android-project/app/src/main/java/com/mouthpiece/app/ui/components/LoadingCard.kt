package com.mouthpiece.app.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mouthpiece.app.model.StylePreset

/**
 * 生成中的风格占位卡：风格名/emoji +「生成中」+ 底部线性进度条。
 *
 * 对应 source：`source/com/mouthpiece/app/ui/components/ComponentsKt.java` 的 `LoadingCard`
 * （原始 Kotlin 位于 `Components.kt:245`）。布局照反编译结果还原：
 * - `ElevatedCard(fillMaxWidth, RoundedCornerShape(24.dp), containerColor = surface)`（高度用默认 elevation）；
 * - `Column(padding(20.dp))`：头部 `Row(CenterVertically)` = emoji(18.sp) + 8.dp + 名称
 *   (titleMedium/onSurface) + weight(1f) + 「生成中」(labelSmall/onSurfaceVariant)；
 * - 间距 18.dp 后是 `LinearProgressIndicator(progress = { progress })`，
 *   修饰 `fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))`，颜色用 M3 默认。
 */
@Composable
fun LoadingCard(style: StylePreset, progress: Float) {
    val scheme = MaterialTheme.colorScheme
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = scheme.surface),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = style.emoji,
                    fontSize = 18.sp,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = style.name,
                    color = scheme.onSurface,
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "生成中",
                    color = scheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall,
                )
            }
            Spacer(modifier = Modifier.height(18.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
            )
        }
    }
}
