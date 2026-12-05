package com.mouthpiece.app.ui.components.base

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mouthpiece.app.ui.theme.MpSize
import com.mouthpiece.app.ui.theme.MpSpace
import com.mouthpiece.app.ui.theme.MpTheme
import com.mouthpiece.app.ui.theme.MpType

/**
 * 大标题头部（DESIGN.md v3 §6）：44dp 导航行 + 34sp Bold 左对齐大标题 + 可选 15sp 副标题。
 *
 * iOS 的页面观感：导航行只放返回/操作，标题属于内容层，左对齐、无阴影。
 * 大标题不随滚动收缩（首版取舍：减少动画与状态同步，保证列表滚动稳定）。
 */
@Composable
fun MpLargeTitleHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    val colors = MpTheme.colors
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(MpSize.navRow)
                .padding(horizontal = if (onBack != null) 4.dp else MpSpace.screenH),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                MpBackButton(onClick = onBack)
            }
            Spacer(modifier = Modifier.weight(1f))
            trailing()
        }
        Text(
            text = title,
            color = colors.ink,
            style = MpType.display,
            modifier = Modifier.padding(horizontal = MpSpace.screenH),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                color = colors.ink2,
                style = MpType.lead,
                modifier = Modifier.padding(horizontal = MpSpace.screenH, vertical = 4.dp),
            )
        }
        Spacer(modifier = Modifier.height (if (subtitle == null) 12.dp else 10.dp))
    }
}

/** iOS 返回按钮（v4 液态玻璃）：44dp 玻璃圆钮 + chevron。 */
@Composable
fun MpBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
) {
    val colors = MpTheme.colors
    Box(
        modifier = modifier
            .size(MpSize.iconButton)
            .mpGlass(colors = colors, shape = androidx.compose.foundation.shape.CircleShape, elevated = false)
            .mpPressable(onClickLabel = "返回", onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
            contentDescription = null,
            tint = colors.accentInk,
            modifier = Modifier.size(26.dp),
        )
    }
}

/**
 * 行内导航栏（Sheet、结果页等）：44dp、17sp SemiBold 标题；
 * 返回态用 [MpBackButton]，其余动作放 [trailing]。
 */
@Composable
fun MpTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    val colors = MpTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = MpSize.navRow)
            .padding(horizontal = if (onBack != null) 4.dp else MpSpace.screenH),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            MpBackButton(onClick = onBack, label = null)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = colors.ink,
                style = MpType.headline,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    color = colors.ink2,
                    style = MpType.caption,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        trailing()
    }
}

/** 顶栏文字动作（如「清空」「粘贴」「完成」）：44dp 热区、tint 17sp。 */
@Composable
fun MpTopBarAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: androidx.compose.ui.graphics.Color? = null,
    enabled: Boolean = true,
) {
    val colors = MpTheme.colors
    Row(
        modifier = modifier
            .heightIn(min = MpSize.touch)
            .mpPressable(enabled = enabled, onClickLabel = text, onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            color = when {
                !enabled -> colors.ink3
                tint != null -> tint
                else -> colors.accentInk
            },
            style = MpType.body,
        )
    }
}

/** 品牌导航行：品牌标 + 名称 + 右侧配额。 */
@Composable
fun MpBrandTopBar(
    modifier: Modifier = Modifier,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    val colors = MpTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(MpSize.navRow)
            .padding(horizontal = MpSpace.screenH),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MpBrandMark()
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = "嘴替", color = colors.ink, style = MpType.headline)
        Spacer(modifier = Modifier.weight(1f))
        trailing()
    }
}

/** 兼容旧引用：返回箭头按钮。 */
@Composable
fun MpBackIconButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    MpIconButton(
        icon = Icons.AutoMirrored.Outlined.ArrowBack,
        contentDescription = "返回",
        onClick = onClick,
        modifier = modifier,
    )
}
