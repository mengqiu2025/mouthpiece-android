package com.mouthpiece.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp

/**
 * 胶囊开关（如「只看收藏」、场景/说话对象/推送时间选择）。
 *
 * 对应 source：`source/com/mouthpiece/app/ui/components/ComponentsKt.java` 的 `PillToggle`
 * （原始 Kotlin 位于 `Components.kt:341`）。布局照反编译结果还原：
 * - `Box(height = 48.dp, clip(RoundedCornerShape(14.dp)),
 *   background(选中 ? primary : surface), clickable(onClick),
 *   padding(horizontal = 18.dp), contentAlignment = Center)`；
 * - 文字 `labelLarge`，选中时 `onPrimary`、未选中时 `onSurfaceVariant`。
 */
@Composable
fun PillToggle(text: String, selected: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) scheme.primary else scheme.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = if (selected) scheme.onPrimary else scheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}
