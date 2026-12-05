package com.mouthpiece.app.ui.components.base

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mouthpiece.app.ui.theme.MpRadius
import com.mouthpiece.app.ui.theme.MpSize
import com.mouthpiece.app.ui.theme.MpSpace
import com.mouthpiece.app.ui.theme.MpTheme
import com.mouthpiece.app.ui.theme.MpType

/**
 * 主按钮（DESIGN.md v3）：50dp 高、12dp 圆角、tint 底 + 反色文字；
 * 一屏只放一个主按钮，按压 0.97。
 */
@Composable
fun MpButtonPrimary(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    val colors = MpTheme.colors
    val background = if (enabled) colors.accent else colors.surface2
    val content = if (enabled) colors.onAccent else colors.ink3
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = MpSize.button)
            .mpPressable(enabled = enabled, onClick = onClick)
            .clip(MpRadius.button)
            .background(background)
            .border(
                width = 1.dp,
                color = if (enabled) colors.onAccent.copy(alpha = 0.22f) else colors.glassBorder,
                shape = MpRadius.button,
            )
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = text, color = content, style = MpType.button)
        if (icon != null) {
            Spacer(modifier = Modifier.size(6.dp))
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/** 次级按钮（iOS 灰底 tint 字）：浅灰填充 + tint 文字，50dp。 */
@Composable
fun MpButtonSecondary(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    val colors = MpTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = MpSize.button)
            .mpPressable(enabled = enabled, onClick = onClick)
            .mpGlass(colors = colors, shape = MpRadius.button, strong = true)
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) colors.accentInk else colors.ink3,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.size(6.dp))
        }
        Text(
            text = text,
            color = if (enabled) colors.accentInk else colors.ink3,
            style = MpType.button,
        )
    }
}

/**
 * 文字按钮（iOS plain / borderless）：44dp 热区、tint 文字；
 * 用于「粘贴」「换一批」「再用一次」「采用」等。
 */
@Composable
fun MpTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color? = null,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    style: androidx.compose.ui.text.TextStyle? = null,
) {
    val colors = MpTheme.colors
    val contentColor = when {
        !enabled -> colors.ink3
        tint != null -> tint
        else -> colors.accentInk
    }
    Row(
        modifier = modifier
            .heightIn(min = MpSize.touch)
            .mpPressable(enabled = enabled, onClick = onClick)
            .padding(horizontal = MpSpace.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.size(5.dp))
        }
        Text(
            text = text,
            color = contentColor,
            style = style ?: MpType.headline,
            maxLines = 1,
        )
    }
}

/** 图标按钮：44×44 热区，默认无底纹；`filled` 用 tint 圆角底。 */
@Composable
fun MpIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color? = null,
    filled: Boolean = false,
    iconSize: androidx.compose.ui.unit.Dp = 22.dp,
) {
    val colors = MpTheme.colors
    Box(
        modifier = modifier
            .size(MpSize.iconButton)
            .then(
                if (filled) Modifier.background(colors.accent, MpRadius.button) else Modifier,
            )
            .mpPressable(onClickLabel = contentDescription, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = when {
                filled -> colors.onAccent
                tint != null -> tint
                else -> colors.accentInk
            },
            modifier = Modifier.size(iconSize),
        )
    }
}

/** 小图标动作（列表行、回复气泡下方）：44dp 热区、20dp 图标。 */
@Composable
fun MpSmallIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color? = null,
    enabled: Boolean = true,
) {
    val colors = MpTheme.colors
    Box(
        modifier = modifier
            .size(MpSize.iconButton)
            .mpPressable(enabled = enabled, onClickLabel = contentDescription, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = when {
                !enabled -> colors.ink3
                tint != null -> tint
                else -> colors.ink2
            },
            modifier = Modifier.size(20.dp),
        )
    }
}

/** 行内文字动作（回复气泡「复制」等）：44dp 热区、17sp tint 文字。 */
@Composable
fun MpInlineAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    tint: Color? = null,
    enabled: Boolean = true,
) {
    val colors = MpTheme.colors
    val contentColor = when {
        !enabled -> colors.ink3
        tint != null -> tint
        else -> colors.accentInk
    }
    Row(
        modifier = modifier
            .heightIn(min = MpSize.touch)
            .mpPressable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(17.dp),
            )
            Spacer(modifier = Modifier.size(4.dp))
        }
        Text(
            text = text,
            color = contentColor,
            style = MpType.lead.copy(fontSize = 15.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold),
            maxLines = 1,
        )
    }
}
