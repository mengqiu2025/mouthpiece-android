package com.mouthpiece.app.ui.theme

import androidx.compose.ui.unit.dp

/**
 * 间距与尺寸令牌（DESIGN.md v3，按 iOS 度量）。
 *
 * 间距 4/8/12/16/20/24/32；页面左右 16dp；触控热区 ≥44dp；
 * 主按钮 50dp；导航行 44dp；Tab 栏 49dp + 手势区。
 */
object MpSpace {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 24.dp
    val section = 32.dp

    /** 页面左右边距。 */
    val screenH = 16.dp

    /** 分组之间。 */
    val group = 20.dp
}

object MpSize {
    /** 最小触控热区。 */
    val touch = 44.dp

    /** 主/次按钮高度。 */
    val button = 50.dp

    /** 图标按钮热区。 */
    val iconButton = 44.dp

    /** 导航行高度。 */
    val navRow = 44.dp

    /** 分组行最小高度。 */
    val row = 44.dp

    /** 设置行高度。 */
    val settingRow = 52.dp

    /** 底部 Tab 栏内容高度（不含手势区）。 */
    val tabBar = 49.dp

    /** 分段控件高度。 */
    val segmented = 40.dp

    /** 搜索栏高度。 */
    val search = 42.dp

    /** 开关尺寸。 */
    val switchWidth = 51.dp
    val switchHeight = 31.dp
}
