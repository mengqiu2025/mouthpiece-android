package com.mouthpiece.app.ui.components.base

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mouthpiece.app.ui.state.NavStartupWindow
import com.mouthpiece.app.ui.theme.MpMotion
import com.mouthpiece.app.ui.theme.MpRadius
import com.mouthpiece.app.ui.theme.MpSize
import com.mouthpiece.app.ui.theme.MpSpace
import com.mouthpiece.app.ui.theme.MpTheme
import com.mouthpiece.app.ui.theme.MpType

/** 底部导航的一项（选中实心图标）。 */
data class MpNavEntry(
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector = icon,
    val selected: Boolean,
)

private val NavBarHeight = MpSize.navBarCapsule

/** 水平留白 6dp 保持镜片宽度/位置不变；垂直 4dp 让内部可点高度 = 56 - 8 = 48dp。 */
private val NavBarPaddingH = 6.dp
private val NavBarPaddingV = 4.dp

/**
 * 底部导航（v6.1）：**与头部品牌行同一套语汇**。
 *
 * 头部是「磨砂玻璃胶囊（30dp 高，`MpQuotaPill`）+ 小圆点 + 13sp 中等字重」；
 * v5/v6 的底栏却是「清玻璃 + 上下两行图标与 11sp 标签」，像两个产品。这里统一：
 *
 * - 容器：一条 `elevated + strong` 的磨砂玻璃胶囊，左右 16dp、上下 8dp，浮在内容上；
 * - 每一项：图标 + 文字**横排**在同一颗胶囊里，字重跟着选中态在 Medium / SemiBold 之间过渡；
 * - 选中态不再画一块大镜片，而是**胶囊里的一颗小胶囊**：`glassLens` 实底 + 1px 玻璃边缘光
 *   + 4dp 浅投影——就是头部配额胶囊被选中时的样子；
 * - 透镜运动保留（笔记 06 的那一笔）：镜片滑过时**被经过的项放大一下**再复原，
 *   颜色与字重同步过渡，停下有收势。
 */
@Composable
fun MpNavBar(
    entries: List<MpNavEntry>,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (entries.isEmpty()) return
    val colors = MpTheme.colors
    // 笔记 07：文字若透过玻璃看不清，就退回更实的玻璃。
    // Android 没有 backdrop blur，滚动内容会从这条导航背后经过；把导航的磨砂提到约 85%，
    // 让被它盖住的正文退成柔和的色块，避免「清空全部数据」之类的深色文字与导航标签打架。
    val navColors = colors.copy(
        glassSurfaceStrong = if (colors.isDark) Color(0xD9121218) else Color(0xD9FFFFFF),
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = MpSpace.screenH, vertical = MpSpace.sm),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(NavBarHeight)
                .mpGlass(
                    colors = navColors,
                    shape = MpRadius.floating,
                    elevated = true,
                    strong = true,
                )
                .padding(horizontal = NavBarPaddingH, vertical = NavBarPaddingV),
        ) {
            val itemWidth = maxWidth / entries.size
            val selectedIndex = entries.indexOfFirst { it.selected }.coerceAtLeast(0)

            // 记住上一次的选中项：镜片从 previous 滑到 selectedIndex，中间经过的项会被放大。
            var previousIndex by remember { mutableStateOf(selectedIndex) }
            LaunchedEffect(selectedIndex) { previousIndex = selectedIndex }
            val sweep = rememberLensSweep(from = previousIndex, target = selectedIndex)
            val targetLensOffset = itemWidth * selectedIndex
            // v6.2/v6.5：启动窗口内直接到位（tween(0)），窗口后恢复正常弹簧。
            // 窗口标志是普通字段：只在真正因选中项变化重组时读取，窗口翻转本身不重组。
            val snap = NavStartupWindow.isActive()
            val lensOffsetState = animateDpAsState(
                targetValue = targetLensOffset,
                animationSpec = if (snap) {
                    tween(durationMillis = 0)
                } else {
                    spring(
                        dampingRatio = MpMotion.LENS_DAMPING,
                        stiffness = Spring.StiffnessMediumLow,
                    )
                },
                label = "navLensOffset",
            )
            val latestItemWidth = rememberUpdatedState(itemWidth)
            // 只把动画值写进 LensSweep（图层阶段读取），整个弹簧过程不触发重组。
            LaunchedEffect(sweep) {
                snapshotFlow { lensOffsetState.value to latestItemWidth.value }.collect { (offset, width) ->
                    sweep.update(
                        positionPx = offset.value,
                        itemWidthPx = width.value,
                    )
                }
            }

            // 选中镜片：胶囊里的一颗小胶囊（与头部配额胶囊同款材质）。
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(x = lensOffsetState.value.roundToPx(), y = 0)
                    }
                    .width(itemWidth)
                    .fillMaxHeight()
                    .padding(horizontal = 2.dp, vertical = 1.dp),
            ) {
                NavSelectedCapsule(modifier = Modifier.fillMaxSize())
            }

            Row(modifier = Modifier.fillMaxSize()) {
                entries.forEachIndexed { index, entry ->
                    val selected = index == selectedIndex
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
                        NavEntryContent(
                            entry = entry,
                            selected = selected,
                            sweep = sweep,
                            index = index,
                        )
                    }
                }
            }
        }
    }
}

/**
 * 单个导航项的可视内容（图标 + 文字）。
 *
 * v6.6：选中 / 未选两态（实心/描边图标 + tint + 字重）用 [Crossfade] 交叉过渡；
 * 镜片滑动与扫光放大仍只在图层阶段读取（[lensSweepScale]），动画进行时不逐帧重组导航栏。
 */
@Composable
private fun NavEntryContent(
    entry: MpNavEntry,
    selected: Boolean,
    sweep: LensSweep,
    index: Int,
) {
    val colors = MpTheme.colors
    val snap = NavStartupWindow.isActive()
    // v8：四个 Tab 在 360dp 宽 + 大字号下要共享一行。导航标签封顶 1.2×，
    // 超过 1.1× 时停用选中项的 1.14 扫过放大，避免「联系人」等三字标签互相挤压；
    // 图标、点击语义与 TalkBack 的 onClickLabel 不受影响。
    val fontScale = LocalDensity.current.fontScale
    val largeText = fontScale > 1.1f
    val visualScale = minOf(fontScale, 1.2f)
    val labelSize = (MpType.caption.fontSize.value * visualScale / fontScale).sp
    val labelLineHeight = (MpType.caption.lineHeight.value * visualScale / fontScale).sp
    // 横排：图标 + 文字在同一颗胶囊里，和头部「小圆点 + 13sp」同一个语汇。
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .then(
                if (largeText) {
                    Modifier
                } else {
                    Modifier.lensSweepScale(sweep = sweep, index = index, peakScale = 1.14f)
                },
            )
            .padding(horizontal = 2.dp),
    ) {
        Crossfade(
            targetState = selected,
            animationSpec = MpMotion.fast<Float>(durationMillis = if (snap) 0 else MpMotion.FAST),
            label = "navEntryState",
        ) { isSelected ->
            val tint = if (isSelected) colors.accentInk else colors.ink2
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (isSelected) entry.selectedIcon else entry.icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = entry.label,
                    color = tint,
                    style = MpType.caption.copy(
                        fontSize = labelSize,
                        lineHeight = labelLineHeight,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * 选中态小胶囊：与 `MpQuotaPill` 同款的材质（实底镜片色 + 1px 玻璃边缘光 + 浅投影），
 * 宽高由轨道等分决定；图标与文字由调用方横排在上面。
 */
@Composable
private fun NavSelectedCapsule(modifier: Modifier = Modifier) {
    val colors = MpTheme.colors
    // 暗色下底色本来就深，选中胶囊要比 light 更实、更暖，否则整颗消失在背景里。
    val base = if (colors.isDark) {
        Color(0xFF2A1A14).copy(alpha = 0.92f)
    } else {
        colors.glassLens
    }
    val glow = if (colors.isDark) {
        colors.accent.copy(alpha = 0.18f)
    } else {
        Color.Transparent
    }
    Box(
        modifier = modifier
            .shadow(
                elevation = 4.dp,
                shape = CircleShape,
                clip = false,
                ambientColor = colors.glassShadowAmbient,
                spotColor = colors.glassShadowSpot,
            )
            .clip(CircleShape)
            .drawWithContent {
                drawRect(
                    brush = Brush.verticalGradient(
                        *arrayOf(
                            0f to base,
                            1f to base.copy(
                                alpha = (base.alpha * if (colors.isDark) 0.92f else 1f),
                            ),
                        ),
                    ),
                )
                if (glow.alpha > 0f) {
                    drawRect(color = glow)
                }
                // 顶部高光：与配额胶囊、分段镜片是同一笔。
                drawRect(
                    brush = Brush.verticalGradient(
                        *arrayOf(
                            0f to colors.glassSpecular.copy(
                                alpha = if (colors.isDark) 0.16f else 0.50f,
                            ),
                            0.60f to Color.Transparent,
                        ),
                    ),
                )
                drawContent()
                drawShapeStroke(
                    shape = CircleShape,
                    brush = Brush.linearGradient(
                        *arrayOf(
                            0f to colors.glassBorder,
                            0.55f to Color.Transparent,
                            1f to colors.glassBorder.copy(alpha = 0.30f),
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(size.width, size.height),
                    ),
                    width = 0.8.dp.toPx(),
                )
            },
    )
}
