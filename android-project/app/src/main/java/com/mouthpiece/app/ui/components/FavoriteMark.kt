package com.mouthpiece.app.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 收藏星标（历史条目里的小心形图标）。
 *
 * 对应 source：`source/com/mouthpiece/app/ui/components/ComponentsKt.java` 的 `FavoriteMark`
 * （原始 Kotlin 位于 `Components.kt:330`）。布局照反编译结果还原：
 * - 已收藏：`Icons.Default.Favorite`，tint `secondary`，contentDescription「已收藏」；
 * - 未收藏：`Icons.Default.FavoriteBorder`，tint `outline`，contentDescription「未收藏」；
 * - 尺寸参数默认 **20.dp**（反编译默认值 `size = 20`，不是 18）。
 */
@Composable
fun FavoriteMark(active: Boolean, size: Dp = 20.dp) {
    Icon(
        imageVector = if (active) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
        contentDescription = if (active) "已收藏" else "未收藏",
        modifier = Modifier.size(size),
        tint = if (active) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline,
    )
}
