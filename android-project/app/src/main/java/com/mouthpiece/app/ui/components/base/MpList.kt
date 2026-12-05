package com.mouthpiece.app.ui.components.base

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mouthpiece.app.ui.theme.MpRadius
import com.mouthpiece.app.ui.theme.MpSize
import com.mouthpiece.app.ui.theme.MpSpace
import com.mouthpiece.app.ui.theme.MpTheme
import com.mouthpiece.app.ui.theme.MpType

/** 分组眉题（DESIGN.md v3）：13sp ink2，左右 16dp，上 20dp / 下 8dp。 */
@Composable
fun MpSectionHeader(
    text: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = MpTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = MpSpace.screenH, end = MpSpace.screenH, top = MpSpace.group, bottom = MpSpace.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            color = colors.ink2,
            style = MpType.caption,
            modifier = Modifier.weight(1f),
        )
        trailing?.invoke()
    }
}

/** 设置/对象行左侧的 29×29 图标底（iOS Settings 风格）。 */
@Composable
fun MpLeadingIcon(
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    background: Color = tint,
) {
    Box(
        modifier = modifier
            .size(29.dp)
            .background(background, RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(18.dp),
        )
    }
}

/** 圆形首字（对象列表）。 */
@Composable
fun MpInitialAvatar(
    initial: String,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
) {
    val colors = MpTheme.colors
    Box(
        modifier = modifier
            .size(size)
            .background(colors.surface2, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = initial, color = colors.ink, style = MpType.bodyStrong)
    }
}

/**
 * 分组列表行（DESIGN.md v3 §5）：
 * 44dp 最小高度；标题 17sp；说明 13sp ink2；可带图标、尾部值、chevron。
 */
@Composable
fun MpListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    value: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    chevron: Boolean = false,
    onClick: (() -> Unit)? = null,
    minHeight: Dp = MpSize.row,
) {
    val colors = MpTheme.colors
    val pressModifier = if (onClick != null) {
        // 不用默认 ripple：在玻璃卡片上会显示成突兀的深色矩形，改用整体轻缩放反馈。
        Modifier.mpPressable(onClickLabel = title, onClick = onClick)
    } else {
        Modifier
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .then(pressModifier)
            .padding(horizontal = MpSpace.lg, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) {
            leading()
            Spacer(modifier = Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = colors.ink,
                style = MpType.body,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    color = colors.ink2,
                    style = MpType.caption,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 1.dp),
                )
            }
        }
        if (value != null) {
            Text(
                text = value,
                color = colors.ink2,
                style = MpType.body,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = androidx.compose.ui.text.style.TextAlign.End,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 12.dp),
            )
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
        }
        if (chevron) {
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.ink3,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/** 分组列表中的值行：左侧标题，右侧值 + chevron。 */
@Composable
fun MpListValueRow(
    title: String,
    value: String?,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    onClick: (() -> Unit)? = null,
) {
    MpListRow(
        title = title,
        value = value ?: placeholder,
        modifier = modifier,
        chevron = true,
        onClick = onClick,
    )
}

/** 带说明的分组 footer（iOS Grouped List footer 风格）。 */
@Composable
fun MpGroupFooter(
    text: String,
    modifier: Modifier = Modifier,
) {
    val colors = MpTheme.colors
    Text(
        text = text,
        color = colors.ink2,
        style = MpType.caption,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = MpSpace.screenH + 2.dp, end = MpSpace.screenH + 2.dp, top = 8.dp),
    )
}

/** 分组容器：标题 + 白色圆角卡片 + footer。 */
@Composable
fun MpGroupSection(
    modifier: Modifier = Modifier,
    header: String? = null,
    headerTrailing: (@Composable () -> Unit)? = null,
    footer: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        if (header != null) {
            MpSectionHeader(text = header, trailing = headerTrailing)
        }
        MpGroupCard(content = content)
        if (footer != null) {
            MpGroupFooter(text = footer)
        }
    }
}

/** 选中勾（Sheet 多选列表）：出现/消失带 150ms 缩放淡入。 */
@Composable
fun MpCheckmark(
    checked: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MpTheme.colors
    Box(
        modifier = modifier.size(22.dp),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedVisibility(
            visible = checked,
            enter = fadeIn(tween(140)) + scaleIn(initialScale = 0.75f, animationSpec = tween(160)),
            exit = fadeOut(tween(100)) + scaleOut(targetScale = 0.9f, animationSpec = tween(100)),
        ) {
            Icon(
                imageVector = Icons.Outlined.Check,
                contentDescription = null,
                tint = colors.accentInk,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

/** 兼容旧引用：卡片圆角。 */
internal val MpCardShape = MpRadius.card
