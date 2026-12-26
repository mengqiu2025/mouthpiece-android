package com.mouthpiece.app.ui.theme

/**
 * 折射与焦点参数（DESIGN.md v6 §5）。
 *
 * 笔记 06 的判断：`backdrop-filter: blur()` 只能做磨砂，**线还是直的**；
 * 要让玻璃边缘的线拐弯，必须改变「从哪里取颜色」。这里把两件事分开成两个量：
 * - [MP_LENS_MAGNIFY]：取样范围比面板小多少（玻璃把背后的图案放大）；
 * - [MP_LENS_BEND]：边缘法线方向的额外位移（线在弧面上弯折的强度）。
 *
 * 两者都由面板像素尺寸归一化，所以 28dp 的圆钮与 360dp 的卡片看起来是同一块玻璃。
 */
object MpRefraction {
    /**
     * 静置玻璃的取样放大：1.07 = 取样范围比面板窄 7%。
     *
     * 这个数值与「取样向中心收缩」叠加后，静置时几乎看不出位移，
     * 所以静置的玻璃依旧是一块安静的白纸；弯折只在色带穿过边缘时才看得出来。
     */
    const val MP_LENS_MAGNIFY = 1.07f

    /** 焦点玻璃（输入卡获得焦点时）更透、放大更多。 */
    const val MP_LENS_MAGNIFY_FOCUSED = 1.14f

    /** 静置玻璃边缘弯折强度（相对面板短边的比例）：很小，只在大卡片上被察觉。 */
    const val MP_LENS_BEND = 0.012f

    /** 焦点玻璃边缘弯折强度：底层色带在边沿明显拐一下。 */
    const val MP_LENS_BEND_FOCUSED = 0.045f

    /** 弯折从边缘向内衰减到 0 的距离（相对面板短边）。 */
    const val MP_LENS_FALLOFF = 0.22f

    /** 外轮廓高光宽度（dp）。 */
    const val MP_RIM_DIAMETER = 1.2f
}
