package com.mouthpiece.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mouthpiece.app.model.StylePreset

/**
 * 风格选择卡：emoji + 风格名 + 一句话标签，带选中态。
 *
 * 对应 source：`source/com/mouthpiece/app/ui/components/ComponentsKt.java` 的 `StyleChip`
 * （原始 Kotlin 位于 `Components.kt:95`）。布局照反编译结果还原：
 * - 容器：`heightIn(min = 48.dp).clip(RoundedCornerShape(16.dp))`
 *   `.background(选中 ? primaryContainer : surface)`
 *   `.border(1.dp, 选中 ? primary : outline, RoundedCornerShape(16.dp))`
 *   `.clickable(onClick).padding(horizontal = 14.dp, vertical = 6.dp)`；
 * - `Row(CenterVertically)`：emoji（16.sp）+ 8.dp 间距 + `Column`（名称 `labelLarge`，
 *   选中时 `onPrimaryContainer`、否则 `onSurface`；标签 `labelSmall` / `onSurfaceVariant`，
 *   单行省略）。
 */
@Composable
fun StyleChip(
    style: StylePreset,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) scheme.primaryContainer else scheme.surface)
            .border(
                width = 1.dp,
                color = if (selected) scheme.primary else scheme.outline,
                shape = RoundedCornerShape(16.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = style.emoji,
            fontSize = 16.sp,
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(
                text = style.name,
                color = if (selected) scheme.onPrimaryContainer else scheme.onSurface,
                style = MaterialTheme.typography.labelLarge,
            )
            Text(
                text = style.tagline,
                color = scheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
