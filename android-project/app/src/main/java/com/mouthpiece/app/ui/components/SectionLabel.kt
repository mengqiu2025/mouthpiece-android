package com.mouthpiece.app.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * 分组小标题（如「场景」「风格」「AI 服务」等）。
 *
 * 对应 source：`source/com/mouthpiece/app/ui/components/ComponentsKt.java` 的 `SectionLabel`
 * （原始 Kotlin 位于 `Components.kt:303`）。布局照反编译结果还原：
 * - `Text(style = titleMedium.copy(fontWeight = SemiBold), color = onBackground)`；
 * - 修饰为 `padding(start = 4.dp, top = 20.dp, bottom = 10.dp)`（end 用默认 0）。
 */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier.padding(start = 4.dp, top = 20.dp, bottom = 10.dp),
        color = MaterialTheme.colorScheme.onBackground,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    )
}
