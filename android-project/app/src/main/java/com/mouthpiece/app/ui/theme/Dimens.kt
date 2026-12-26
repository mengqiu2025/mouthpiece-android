package com.mouthpiece.app.ui.theme

import androidx.compose.ui.unit.dp

/**
 * 间距与尺寸令牌（DESIGN.md v7，按 Obsidian 的移动端参考表 08 校准）。
 *
 * 间距 4/8/12/16/24/32；页面左右 16dp；**触控热区 ≥48dp**（44 只是底线）；
 * 主按钮 56dp；导航行 48dp；设置行 56dp；Tab 栏内容 56dp。
 * 08 的六档间距与 4 的倍数在 v7 继续保持，不需要引入新档位。
 */
object MpSpace {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 24.dp
    val xxxl = 32.dp

    /** 页面左右边距。 */
    val screenH = 16.dp

    /** 分组之间（v7：从 20 调到 24，进入 Obsidian 08 的 4/8/12/16/24/32 节奏）。 */
    val group = 24.dp
}

object MpSize {
    /** 最小触控热区（Android 48dp；iOS 44 是底线）。 */
    val touch = 48.dp

    /** 主/次按钮高度。 */
    val button = 56.dp

    /** 图标按钮热区。 */
    val iconButton = 48.dp

    /** 导航行高度。 */
    val navRow = 48.dp

    /** 分组行最小高度。 */
    val row = 48.dp

    /** 设置行高度。 */
    val settingRow = 56.dp

    /** 分段控件高度（视觉轨道 40，点击行由 touch 提供 48）。 */
    val segmented = 40.dp

    /** 搜索栏高度。 */
    val search = 48.dp

    /** 开关尺寸。 */
    val switchWidth = 51.dp
    val switchHeight = 31.dp

    /** v7 主按钮胶囊：56dp，底部黄金区的唯一主操作。 */
    val buttonCapsule = 56.dp

    /** 底部导航胶囊高度（MpNavBar）。 */
    val navBarCapsule = 56.dp

    /** 底部导航浮层占用的总高度（胶囊 + 上下各 8dp 外边距；不含系统导航栏 inset）。 */
    val navBarReserved = 72.dp

    /** 列表滚动视口底部的渐隐高度（v8 A8：比导航占位更长，避免正文在胶囊下像被截断）。 */
    val listBottomFade = 168.dp

}
