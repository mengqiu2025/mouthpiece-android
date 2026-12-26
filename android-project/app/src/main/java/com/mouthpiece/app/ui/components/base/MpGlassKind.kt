package com.mouthpiece.app.ui.components.base

import androidx.compose.runtime.Immutable

/** 玻璃规格：调用方声明「这是什么玻璃」，由组件翻译成材质参数。 */
@Immutable
enum class MpGlassKind {
    /** 清玻璃：导航栏、分段轨道、浮动工具条——最通透，背后色带最明显。 */
    Clear,

    /** 磨砂玻璃：内容卡片、设置分组、气泡——保证文字背后是浅色底。 */
    Frosted,

    /** 阅读玻璃：卡片上的正文区域（比磨砂更实一点，长段文字不晃眼）。 */
    Reading,
}
