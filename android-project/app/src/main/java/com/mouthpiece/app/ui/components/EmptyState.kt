package com.mouthpiece.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * 空状态占位：标题 + 可选说明。
 *
 * 对应 source：`source/com/mouthpiece/app/ui/components/ComponentsKt.java` 的 `EmptyState`
 * （原始 Kotlin 位于 `Components.kt:280`）。布局照反编译结果还原：
 * - `Column(fillMaxWidth + padding(horizontal = 32.dp, vertical = 64.dp),
 *   horizontalAlignment = CenterHorizontally, verticalArrangement = Center)`；
 * - 标题 `titleMedium` / `onSurface`；说明前空 8.dp，样式 `bodyMedium` / `onSurfaceVariant`。
 *
 * 说明：原实现 `subtitle: String` 为必填；这里按组件契约改为可空默认参数，
 * 传非空时渲染结果与原版一致（screens 的调用点都传了说明）。
 */
@Composable
fun EmptyState(title: String, subtitle: String? = null) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 64.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = title,
            color = scheme.onSurface,
            style = MaterialTheme.typography.titleMedium,
        )
        if (subtitle != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = subtitle,
                color = scheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}
