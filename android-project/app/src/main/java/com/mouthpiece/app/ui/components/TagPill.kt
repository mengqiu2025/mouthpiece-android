package com.mouthpiece.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * 小标签胶囊（无边框、半透明底色）：如「暂无记录」、历史条目的风格名、配额提示等。
 *
 * 对应 source：`source/com/mouthpiece/app/ui/components/ComponentsKt.java` 的 `TagPill`
 * （原始 Kotlin 位于 `Components.kt:313`，JVM 名 `TagPill-iJQMabo`）。布局照反编译结果还原：
 * - `Box(clip(RoundedCornerShape(10.dp)).background(color.copy(alpha = 0.12f))
 *   .padding(horizontal = 10.dp, vertical = 5.dp), contentAlignment = TopStart)`；
 * - 文字样式 `labelSmall`，颜色即传入的 color（默认 `MaterialTheme.colorScheme.primary`）。
 *
 * 命名说明：source 里的组件名就是 `TagPill`（screens 按此调用）；本文件同时提供
 * 组件契约中的名字 [Tag] 作为同实现别名，方便屏幕层按任务契约调用。
 */
@Composable
fun TagPill(text: String, color: Color = MaterialTheme.colorScheme.primary) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        contentAlignment = Alignment.TopStart,
    ) {
        Text(
            text = text,
            color = color,
            style = MaterialTheme.typography.labelSmall,
        )
    }
}

/** [TagPill] 的别名，对应组件契约中的 `Tag` 名字。 */
@Composable
fun Tag(text: String, color: Color = MaterialTheme.colorScheme.primary) {
    TagPill(text = text, color = color)
}
