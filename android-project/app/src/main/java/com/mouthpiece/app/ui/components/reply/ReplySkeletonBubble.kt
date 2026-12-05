package com.mouthpiece.app.ui.components.reply

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.mouthpiece.app.ui.components.base.MpSkeleton
import com.mouthpiece.app.ui.theme.MpTheme
import com.mouthpiece.app.ui.theme.MpType

/**
 * 加载态里单条候选的骨架气泡（DESIGN.md §6.2）：右对齐，风格名 + 浅橙气泡里的三行 [MpSkeleton]。
 *
 * 气泡宽度固定 85%（骨架不需要按内容收缩），与完成态气泡保持同一右对齐节奏；
 * 用 `accentSoft` 底提示「这里将出现一条候选回复」，文字骨架仍是 `surface2`。
 *
 * @param styleName 该候选对应的风格名；极端情况下为 null，只画骨架气泡
 */
@Composable
internal fun ReplySkeletonBubble(
    styleName: String?,
    modifier: Modifier = Modifier,
) {
    val colors = MpTheme.colors
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.End,
    ) {
        if (styleName != null) {
            Text(
                text = styleName,
                color = colors.ink2,
                style = MpType.caption,
            )
            Spacer(modifier = Modifier.height(4.dp))
        }
        Column(
            modifier = Modifier
                .fillMaxWidth(0.85f)
                .clip(ChatBubbleShape)
                .background(colors.accentSoft)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            MpSkeleton(height = 12.dp)
            MpSkeleton(
                modifier = Modifier.fillMaxWidth(0.9f),
                height = 12.dp,
            )
            MpSkeleton(
                modifier = Modifier.fillMaxWidth(0.6f),
                height = 12.dp,
            )
        }
    }
}
