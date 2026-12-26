package com.mouthpiece.app.ui.components.base

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mouthpiece.app.ui.theme.MpMotion
import com.mouthpiece.app.ui.theme.MpRadius
import com.mouthpiece.app.ui.theme.MpSize
import com.mouthpiece.app.ui.theme.MpTheme
import com.mouthpiece.app.ui.theme.MpType

/**
 * 主按钮的可见状态（v6「用状态变化替代成功弹窗」，笔记 06 §2）。
 *
 * 提交类操作不再「点完再弹一个框说成功」：按钮自己变形、自己换字。
 * （原 Done/打勾分支没有调用方，已删除；完成后按钮随外部 busy/enabled 回到 Ready。）
 */
enum class MpButtonPhase {
    /** 可点：橙色玻璃，右侧一颗独立的小箭头。 */
    Ready,

    /** 进行中：箭头并进按钮，文字换成「生成中」，右侧换成进度环。 */
    Busy,

    /** 暂不可用：退化为磨砂玻璃面。 */
    Disabled,
}

/**
 * 主按钮（v6）：[MpSize.buttonCapsule] 高胶囊、橙色玻璃底、一屏只放一个。
 *
 * 两块变一块：平时右侧悬着一颗小箭头（Ready），点下去箭头**并进**按钮、
 * 文字换成「生成中」（Busy），不弹成功提示；动作槽用 [Crossfade] 过渡。
 *
 * @param busy 生成是否进行中
 * @param busyLabel 进行中文案
 * @param clickEnabled 是否响应点击（与 [enabled] 分离：生成中需要橙色外观但不可再点）
 */
@Composable
fun MpButtonPrimary(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    busy: Boolean = false,
    busyLabel: String = "生成中",
    clickEnabled: Boolean = enabled,
) {
    val colors = MpTheme.colors
    val shape = MpRadius.button
    val phase = when {
        busy -> MpButtonPhase.Busy
        !enabled -> MpButtonPhase.Disabled
        else -> MpButtonPhase.Ready
    }

    val label = when (phase) {
        MpButtonPhase.Busy -> busyLabel
        else -> text
    }
    val clickable = clickEnabled && phase == MpButtonPhase.Ready

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = MpSize.buttonCapsule)
            .mpPressable(enabled = clickable, onClick = onClick)
            .then(
                if (phase == MpButtonPhase.Disabled || phase == MpButtonPhase.Busy) {
                    Modifier
                } else {
                    Modifier.shadow(
                        elevation = 18.dp,
                        shape = shape,
                        clip = false,
                        ambientColor = colors.accent.copy(
                            alpha = if (colors.isDark) 0.28f else 0.20f,
                        ),
                        spotColor = colors.accent.copy(
                            alpha = if (colors.isDark) 0.42f else 0.30f,
                        ),
                    )
                },
            )
            .clip(shape)
            .drawWithContent {
                if (phase == MpButtonPhase.Disabled) {
                    // 禁用：磨砂玻璃面，不抢焦点。
                    drawRect(color = colors.glassSurfaceStrong)
                    drawContent()
                    drawShapeStroke(
                        shape = shape,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                colors.glassBorder,
                                colors.glassBorder.copy(alpha = 0.18f),
                            ),
                            start = Offset(0f, 0f),
                            end = Offset(size.width, size.height),
                        ),
                        width = 1.dp.toPx(),
                    )
                } else {
                    // 橙色玻璃：上亮下深的渐变 + 顶面高光 + 白色边缘光。
                    val top = androidx.compose.ui.graphics.lerp(
                        colors.accent,
                        Color.White,
                        if (colors.isDark) 0.10f else 0.16f,
                    )
                    val bottom = androidx.compose.ui.graphics.lerp(
                        colors.accent,
                        Color.Black,
                        if (colors.isDark) 0.10f else 0.20f,
                    )
                    drawRect(
                        brush = Brush.verticalGradient(*arrayOf(0f to top, 1f to bottom)),
                    )
                    drawRect(
                        brush = Brush.verticalGradient(
                            *arrayOf(
                                0f to Color.White.copy(
                                    alpha = if (colors.isDark) 0.20f else 0.30f,
                                ),
                                0.48f to Color.Transparent,
                            ),
                        ),
                    )
                    drawContent()
                    drawShapeStroke(
                        shape = shape,
                        brush = Brush.linearGradient(
                            *arrayOf(
                                0f to Color.White.copy(alpha = 0.55f),
                                0.45f to Color.White.copy(alpha = 0.16f),
                                1f to Color.White.copy(alpha = 0.08f),
                            ),
                            start = Offset(0f, 0f),
                            end = Offset(size.width, size.height),
                        ),
                        width = 1.dp.toPx(),
                    )
                }
            }
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 换字用 AnimatedContent：宽度平滑过渡，不“跳”一下。
        AnimatedContent(
            targetState = label,
            transitionSpec = {
                (fadeIn(tween(150)) + scaleIn(initialScale = 0.94f, animationSpec = tween(180)))
                    .togetherWith(fadeOut(tween(120))) using SizeTransform(clip = false)
            },
            label = "mpPrimaryLabel",
        ) { current ->
            Text(
                text = current,
                color = if (phase == MpButtonPhase.Disabled) colors.ink3 else colors.onAccent,
                style = MpType.button,
                maxLines = 1,
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        // 右侧动作区：箭头 ↔ 进度环，宽高固定，所以按钮整体不跳。
        PrimaryActionSlot(phase = phase)
    }
}

/**
 * 按钮右侧的 18dp 动作槽：Ready 箭头 / Busy 进度环共用同一块地方，
 * 用 [Crossfade] 过渡（约 160ms），避免箭头瞬间消失、进度环瞬间出现。
 *
 * 尺寸固定是刻意的——「两块变一块」的关键是点下去时按钮宽度不变，
 * 只有那颗小箭头淡出、进度环在原地淡入。
 */
@Composable
private fun PrimaryActionSlot(phase: MpButtonPhase) {
    val colors = MpTheme.colors
    Box(
        modifier = Modifier.size(18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Crossfade(
            targetState = phase,
            animationSpec = MpMotion.fast<Float>(),
            label = "mpPrimaryAction",
        ) { current ->
            when (current) {
                MpButtonPhase.Ready -> Icon(
            imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                    contentDescription = null,
                    tint = colors.onAccent,
                    modifier = Modifier.size(18.dp),
                )

                MpButtonPhase.Busy -> CircularProgressIndicator(
                    color = colors.onAccent,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(16.dp),
                )

                MpButtonPhase.Disabled -> Spacer(modifier = Modifier.size(0.dp))
            }
        }
    }
}

/** 次级按钮（v6）：磨砂玻璃面 + tint 文字，胶囊 [MpSize.buttonCapsule]。 */
@Composable
fun MpButtonSecondary(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = MpTheme.colors
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = MpSize.buttonCapsule)
            .mpPressable(enabled = enabled, onClick = onClick)
            .mpGlass(colors = colors, shape = MpRadius.button, strong = true),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = if (enabled) colors.accentInk else colors.ink3,
            style = MpType.button,
        )
    }
}

/**
 * 文字按钮（iOS plain）：44dp 热区、tint 文字；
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
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(5.dp))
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
            .then(if (filled) Modifier.clip(CircleShape) else Modifier)
            .then(
                if (filled) {
                    Modifier.drawWithContent {
                        drawRect(color = colors.accent)
                        drawContent()
                    }
                } else {
                    Modifier
                },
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

/**
 * 两态图标按钮（收藏等）：单个 44dp 点击节点，图标 Filled/Outlined 与 tint 一起用
 * [Crossfade] 过渡（150ms）；无障碍描述跟随当前态，不产生重复点击节点。
 */
@Composable
internal fun MpTwoStateIconButton(
    selected: Boolean,
    icon: ImageVector,
    selectedIcon: ImageVector,
    description: String,
    selectedDescription: String,
    selectedTint: Color,
    unselectedTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconSize: androidx.compose.ui.unit.Dp = 20.dp,
) {
    val label = if (selected) selectedDescription else description
    Box(
        modifier = modifier
            .size(MpSize.iconButton)
            .semantics { contentDescription = label }
            .mpPressable(onClickLabel = label, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Crossfade(
            targetState = selected,
            animationSpec = tween(durationMillis = 150, easing = MpMotion.Standard),
            label = "twoStateIcon",
        ) { isSelected ->
            Icon(
                imageVector = if (isSelected) selectedIcon else icon,
                contentDescription = null,
                tint = if (isSelected) selectedTint else unselectedTint,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}

/** 行内文字动作（回复气泡「复制」等）：44dp 热区、15sp tint 文字。 */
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
            Spacer(modifier = Modifier.width(4.dp))
        }
        Text(
            text = text,
            color = contentColor,
            style = MpType.lead.copy(
                fontSize = 15.sp,
                fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
            ),
            maxLines = 1,
        )
    }
}
