package com.mouthpiece.app.ui.components.base

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.mouthpiece.app.ui.theme.MpRadius
import com.mouthpiece.app.ui.theme.MpTheme
import com.mouthpiece.app.ui.theme.MpType

/** 底部导航的一项（选中实心图标）。 */
data class MpNavEntry(
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector = icon,
    val selected: Boolean,
)

/**
 * 浮动液态玻璃 Tab 栏（v4）：不再贴边，改为悬浮在页面之上的大圆角玻璃胶囊，
 * 内容从下方透过；选中实心图标 + tint，未选描边图标 + ink3。
 */
@Composable
fun MpNavBar(
    entries: List<MpNavEntry>,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MpTheme.colors
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .mpGlass(
                    colors = colors,
                    shape = MpRadius.floating,
                    elevated = true,
                    strong = false,
                )
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            entries.forEachIndexed { index, entry ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .mpPressable(
                            role = Role.Tab,
                            onClickLabel = entry.label,
                            onClick = { onSelect(index) },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = if (entry.selected) entry.selectedIcon else entry.icon,
                            contentDescription = null,
                            tint = if (entry.selected) colors.accentInk else colors.ink3,
                            modifier = Modifier.size(25.dp),
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = entry.label,
                            color = if (entry.selected) colors.accentInk else colors.ink3,
                            style = MpType.label,
                        )
                    }
                }
            }
        }
    }
}
