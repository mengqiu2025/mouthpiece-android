package com.mouthpiece.app.ui.components.base

import android.content.Context
import android.os.Build
import android.os.PowerManager
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * 玻璃材质质量档位（v6.1 性能治理）。
 *
 * 背景：v6 的玻璃每块都要「投影 + 折射背景 + 镜面 + 边缘光」。在弱 GPU / 低端机 /
 * 省电模式 / 软件渲染（模拟器 swiftshader）上，这些额外图层会持续吃 GPU 合成带宽，
 * 实测表现为滑动掉帧。
 *
 * 设计原则（与产品文案一致：宁可少渲染，也不少解释）：
 * - 降级是**渐进**的：低档只关掉「投影」与「背景折射」，玻璃面、镜面高光、边缘光全部保留，
 *   所以看上去仍是同一块玻璃；
 * - 档位由**设备能力 + 系统省电模式**自动决定，不新增开关，不弹提示；
 * - 默认 [MpGlassQuality.High]；只有可能卡的设备才降档。
 *
 * 依赖方向：本文件只依赖 android.*，由 [LocalMpGlassQuality] 下发，
 * [mpGlass] 与 [MpGlassLens] 读取，彼此不反向依赖。
 */
enum class MpGlassQuality {
    /** 完整材质：投影 + 折射 + 高光 + 边缘光。 */
    High,

    /** 关闭投影（shadow layer）与背景折射，保留玻璃面 / 镜面 / 边缘光。 */
    Medium,

    /** 极低端兜底：磨砂卡片退化为实色面，只给清玻璃保留边缘光。 */
    Low,
}

/** 当前生效的玻璃质量档位；默认 [MpGlassQuality.High]。 */
val LocalMpGlassQuality = staticCompositionLocalOf { MpGlassQuality.High }

/**
 * 由设备能力与系统省电模式推导质量档位（纯函数，可单测）。
 *
 * @param sdkInt 当前系统版本
 * @param totalRamMb 设备总内存（MB）
 * @param powerSaveMode 是否开启省电模式
 * @param isLowRamDevice 是否被系统标记为低内存设备
 */
fun resolveMpGlassQuality(
    sdkInt: Int,
    totalRamMb: Long,
    powerSaveMode: Boolean,
    isLowRamDevice: Boolean,
): MpGlassQuality = when {
    isLowRamDevice -> MpGlassQuality.Low
    powerSaveMode -> MpGlassQuality.Medium
    // 4 GB 以下
    totalRamMb in 1..4095 -> MpGlassQuality.Medium
    // Android 8 以下的老机器
    sdkInt in 1..25 -> MpGlassQuality.Medium
    else -> MpGlassQuality.High
}

/** 读取设备当前应使用的玻璃质量档位（一次性，不轮询）。 */
@Suppress("DEPRECATION")
fun detectMpGlassQuality(context: Context): MpGlassQuality {
    val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE)
        as? android.app.ActivityManager
    val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    val isLowRam = activityManager?.isLowRamDevice ?: false
    val totalRamMb = if (activityManager != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN) {
        val info = android.app.ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(info)
        info.totalMem / (1024L * 1024L)
    } else {
        0L
    }
    return resolveMpGlassQuality(
        sdkInt = Build.VERSION.SDK_INT,
        totalRamMb = totalRamMb,
        powerSaveMode = powerManager?.isPowerSaveMode ?: false,
        isLowRamDevice = isLowRam,
    )
}
