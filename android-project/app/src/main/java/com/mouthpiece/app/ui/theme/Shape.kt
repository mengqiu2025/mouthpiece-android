package com.mouthpiece.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * 形状令牌（DESIGN.md v6）。
 *
 * v6 只保留四档圆角，不再出现「差不多」的第五种：
 * 卡片 28 / 浮动栏 30 / Sheet 顶 36 / 按钮与输入 26；标签 12；透镜 16–19；胶囊 50%。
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

    /** 输入卡与输入框（与按钮同为 26，让「输入→按钮」看起来是同一只手做的）。 */
    val field = RoundedCornerShape(26.dp)

    /** 分段控件轨道 / 选中镜片。 */
    val segmentTrack = RoundedCornerShape(20.dp)
    val segmentLens = RoundedCornerShape(16.dp)

    /** 胶囊（开关 / 搜索 / 轻提示）。 */
    val pill = RoundedCornerShape(percent = 50)
}
