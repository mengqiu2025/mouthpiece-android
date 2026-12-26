package com.mouthpiece.app.ui.state

import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue

/**
 * 导航过渡时序（v6.2，审查修订版）的纯逻辑回归测试。
 *
 * 核心规则：
 * - 首帧后的前 [NAV_STARTUP_FRAMES] 帧属于启动窗口，动画时长压到 0；
 * - 窗口过后恢复正常交叉淡入；
 * - 两条路径共用同一棵 Crossfade，用 [NavTransitionSpec.effectiveFadeMs] 区分，不换组合结构。
 */
class NavTransitionTest {

    @Test
    fun `启动窗口在帧数达到阈值前保持开启`() {
        for (f in 1 until NAV_STARTUP_FRAMES) {
            assertFalse("第 $f 帧仍在窗口内", isPastNavStartupWindow(f))
        }
        assertTrue(isPastNavStartupWindow(NAV_STARTUP_FRAMES))
        assertTrue(isPastNavStartupWindow(NAV_STARTUP_FRAMES + 10))
    }

    @Test
    fun `窗口内动画时长为零但不换组合树`() {
        val spec = navTransitionSpec(isInStartup = true)
        assertFalse(spec.animationsEnabled)
        assertEquals(0, spec.fadeMs)
        assertEquals(0, spec.effectiveFadeMs)
    }

    @Test
    fun `窗口外恢复正常交叉淡入`() {
        val spec = navTransitionSpec(isInStartup = false)
        assertTrue(spec.animationsEnabled)
        assertEquals(NAV_FADE_MS, spec.fadeMs)
        assertEquals(NAV_FADE_MS, spec.effectiveFadeMs)
    }

    @Test
    fun `进程级窗口按帧推进且只开一次`() {
        NavStartupWindow.resetForTest()
        try {
            assertFalse("未开窗时不应处于窗口内", NavStartupWindow.isActive())
            assertFalse("未开窗时推进无效", NavStartupWindow.advance())

            assertTrue("首次调用负责开窗", NavStartupWindow.armOnce())
            assertTrue(NavStartupWindow.isActive())
            assertFalse("进程内第二次调用不再开窗", NavStartupWindow.armOnce())

            for (frame in 1 until NAV_STARTUP_FRAMES) {
                assertTrue("第 $frame 帧仍在窗口内", NavStartupWindow.advance())
            }
            assertFalse("第 $NAV_STARTUP_FRAMES 帧窗口关闭", NavStartupWindow.advance())
            assertFalse(NavStartupWindow.isActive())
            assertFalse("窗口关闭后也不会重新开窗", NavStartupWindow.armOnce())
        } finally {
            NavStartupWindow.resetForTest()
        }
    }
}
