package com.mouthpiece.app.ui.state

import androidx.annotation.VisibleForTesting
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.isActive

/**
 * 冷启动导航窗口（v6.5）：进程级、按帧推进、读写分离。
 *
 * 背景（2026-12-14 真机 Perfetto trace）：旧实现把「是否在窗口内」作为组合状态
 * 提供，窗口结束翻转 false 的那一帧会触发整棵页面重组——设置页 5 个可见分组会
 * 在 measure 中再次子组合，单帧约 45ms。现在窗口不再是组合状态：
 * - 组合根只调用 [rememberNavStartupWindow] 推进计数；
 * - 组件在组合/点击时直接读 [isActive]（普通字段，不订阅）；
 * - 窗口翻转本身不会让任何 Composable 重组。
 *
 * 窗口只在本进程第一次冷启动时开启；Activity 重建、回到前台都不会再次开启。
 */
object NavStartupWindow {

    @Volatile
    private var armed = false

    @Volatile
    private var active = false

    private var frames = 0

    /** 当前是否仍处于冷启动窗口内。可在组合或点击回调中直接读取，不会触发重组。 */
    fun isActive(): Boolean = active

    /**
     * 进程内只开一次窗。返回 true 表示本次调用负责推进窗口；
     * 已经开过窗（Activity 重建等）时返回 false。
     */
    fun armOnce(): Boolean {
        if (armed) return false
        armed = true
        frames = 0
        active = true
        return true
    }

    /** 推进一帧；返回窗口是否仍开启。 */
    fun advance(): Boolean {
        if (!active) return false
        frames += 1
        if (isPastNavStartupWindow(frames)) active = false
        return active
    }

    @VisibleForTesting
    internal fun resetForTest() {
        armed = false
        active = false
        frames = 0
    }
}

/**
 * 在组合根调用一次：开启进程级启动窗口，并按帧推进到 [NAV_STARTUP_FRAMES] 为止。
 * 只是副作用，不持有可读取的状态，所以窗口结束时不会触发重组。
 */
@Composable
fun rememberNavStartupWindow() {
    LaunchedEffect(Unit) {
        if (!NavStartupWindow.armOnce()) return@LaunchedEffect
        while (isActive) {
            withFrameNanos { }
            if (!NavStartupWindow.advance()) break
        }
    }
}
