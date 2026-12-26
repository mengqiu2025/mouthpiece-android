package com.mouthpiece.app.ui.components.generate

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mouthpiece.app.ui.components.base.MpTextButton
import com.mouthpiece.app.ui.theme.MpTheme
import com.mouthpiece.app.ui.theme.MpType

/**
 * 意图提示（v7 → v8）：输入卡底栏里的轻 chip，与字数计数同一行。
 *
 * v8 把原来含糊的「采用」改成明确的动作：
 * - 有推荐风格且尚未加入 → 「用此风格」；
 * - 已加入 → 原地显示「已加入」，不再是一个点了没反应的按钮；
 * - 没有推荐风格 → 只显示意图，不出现动作。
 * 自身是实色浅橙底，不再叠玻璃；不写解释性文案。
 */
@Composable
fun IntentChip(
    intentLabel: String,
    recommendedStyleName: String?,
    adoptApplied: Boolean,
    onAdopt: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MpTheme.colors
    // 200% 字体下底栏一行放不下「像在「指责」」+「用此风格」+ 计数；此时只保留意图值。
    val compactIntent = LocalDensity.current.fontScale > 1.4f
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .background(
                color = colors.accentSoft.copy(alpha = 0.82f),
                shape = RoundedCornerShape(16.dp),
            )
            .padding(start = 10.dp, end = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Outlined.AutoAwesome,
            contentDescription = null,
            tint = colors.accentInk,
            modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            // 360dp + 1.3× 时底栏还要给「用此风格」和计数让位；去掉"对方"避免意图值被省略。
            text = if (compactIntent) intentLabel else "像在「$intentLabel」",
            color = colors.accentInk,
            style = MpType.caption.copy(fontWeight = FontWeight.SemiBold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        when {
            recommendedStyleName != null && adoptApplied -> {
                Text(
                    text = "已加入",
                    color = colors.ink2,
                    style = MpType.caption.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                )
            }
            recommendedStyleName != null -> {
                MpTextButton(
                    text = "用此风格",
                    onClick = onAdopt,
                    tint = colors.accentInk,
                    style = MpType.caption.copy(fontWeight = FontWeight.SemiBold),
                )
            }
            else -> Spacer(modifier = Modifier.width(8.dp))
        }
    }
}
