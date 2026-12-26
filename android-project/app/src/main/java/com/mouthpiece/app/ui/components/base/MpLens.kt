package com.mouthpiece.app.ui.components.base

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * 透镜（v6「Lens」）：导航镜片与分段镜片共用的运动模型。
 *
 * 笔记 06 描述的选中态是「一小块透镜」：点下去，选中块滑过去，**经过的字会被放大**，
 * 位置和形变用弹簧追着目标走，停下来有一个收势。这里把这个行为拆成三件事：
 *
 * 1. [LensSweep]：记录镜片当前位置、本次滑动的起点与终点；
 * 2. [LensSweep.fraction]：某一项此刻被镜片压住的程度（0–1），用来算放大与亮度；
 * 3. 调用方用 `animateDpAsState`（弹簧）驱动位置，本类只读值——
 *    所以系统「移除动画」时镜片直接到位，形变自然消失。
 *
 * 静置时只有选中项是 1、邻项是 0，画面与 v5 一致；只有滑动过程中经过的项才会亮起，
 * 这正是「动效只给一个焦点」：页面别处保持安静。
 */
class LensSweep internal constructor() {

    /** 镜片当前位置（单位：项）。 */
    var position by mutableFloatStateOf(0f)

    /** 本次滑动的起点项。 */
    var from by mutableFloatStateOf(0f)

    /** 本次滑动的目标项。 */
    var to by mutableFloatStateOf(0f)

    /** 第 [index] 项此刻被镜片覆盖的程度：1 = 正对，0 = 不在扫过区间内。 */
    fun fraction(index: Int): Float {
        val distance = abs(position - index.toFloat())
        if (distance > 1f) return 0f
        val coverage = 1f - distance
        val lo = min(from, to) - 0.001f
        val hi = max(from, to) + 0.001f
        val i = index.toFloat()
        val inSweep = if (i in lo..hi) 1f else 0f
        return (coverage * inSweep).coerceIn(0f, 1f)
    }

    /** 由调用方写入镜片的实际像素位置。 */
    fun update(positionPx: Float, itemWidthPx: Float) {
        if (itemWidthPx <= 0f) return
        position = positionPx / itemWidthPx
    }
}

/** 记住一个 [LensSweep]，并在选中项变化时更新扫过区间。 */
@Composable
fun rememberLensSweep(from: Int, target: Int): LensSweep {
    val sweep = remember { LensSweep() }
    LaunchedEffect(from, target) {
        sweep.from = from.toFloat()
        sweep.to = target.toFloat()
    }
    return sweep
}

/**
 * 被透镜扫过时的放大：1 → [peakScale] → 1。
 *
 * v6.5：缩放改在图层阶段直接读取 [LensSweep] 的当前位置（镜片位置本身已是弹簧），
 * 不再每帧把「扫过程度」写进组合状态、再驱动一次 `animateFloatAsState`。
 * 真机 Perfetto trace：无障碍服务开启时，逐帧重组会额外触发约 14–27ms 的
 * `sendAccessibilitySemanticsStructureChangeEvents`；改为图层读取后整个滑动过程零重组。
 */
fun Modifier.lensSweepScale(
    sweep: LensSweep,
    index: Int,
    peakScale: Float,
): Modifier = graphicsLayer {
    val amount = sweep.fraction(index)
    val scale = 1f + (peakScale - 1f) * amount
    scaleX = scale
    scaleY = scale
}

/** 导航行与分段轨道的最小内缩（与镜片边缘光对齐）。 */
internal val LensTrackInset: Dp = 3.dp
