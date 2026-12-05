package com.mouthpiece.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * 形状令牌（DESIGN.md v3）。
 *
 * 分组卡片/输入行/搜索栏 10dp；按钮 12dp；Sheet 顶部 10dp；小徽章 6dp。
 */
val MpShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(18.dp),
    medium = RoundedCornerShape(26.dp),
    large = RoundedCornerShape(32.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

object MpRadius {
    /** 分组卡片、输入行、搜索栏。 */
    val card = RoundedCornerShape(28.dp)

    /** 浮动导航 / 操作条。 */
    val floating = RoundedCornerShape(30.dp)

    /** Sheet 顶部。 */
    val sheetTop = RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp)

    /** 按钮。 */
    val button = RoundedCornerShape(26.dp)

    /** 小徽章。 */
    val tag = RoundedCornerShape(12.dp)

    /** 胶囊（开关 / 搜索 / 轻提示）。 */
    val pill = RoundedCornerShape(percent = 50)
}
