package com.mouthpiece.app.ui.components.base

import org.junit.Test
import org.junit.Assert.assertEquals

/**
 * 玻璃质量档位判定（v6.1）：纯函数，覆盖设备能力 → 档位的真值表。
 *
 * 规则的目的：高完整体验给主流机，把「投影」和「背景折射」两项最贵的渲染
 * 只从低端机 / 省电模式上拿掉，其余一律保持同一块玻璃的观感。
 */
class MpGlassQualityTest {

    @Test
    fun `主流设备走完整材质`() {
        assertEquals(
            MpGlassQuality.High,
            resolveMpGlassQuality(sdkInt = 36, totalRamMb = 8192, powerSaveMode = false, isLowRamDevice = false),
        )
        assertEquals(
            MpGlassQuality.High,
            resolveMpGlassQuality(sdkInt = 30, totalRamMb = 4096, powerSaveMode = false, isLowRamDevice = false),
        )
    }

    @Test
    fun `省电模式关闭投影与折射`() {
        assertEquals(
            MpGlassQuality.Medium,
            resolveMpGlassQuality(sdkInt = 36, totalRamMb = 8192, powerSaveMode = true, isLowRamDevice = false),
        )
    }

    @Test
    fun `低内存设备直接最低档`() {
        assertEquals(
            MpGlassQuality.Low,
            resolveMpGlassQuality(sdkInt = 36, totalRamMb = 2048, powerSaveMode = false, isLowRamDevice = true),
        )
        // 低内存的优先级高于省电模式：最低档优先
        assertEquals(
            MpGlassQuality.Low,
            resolveMpGlassQuality(sdkInt = 36, totalRamMb = 2048, powerSaveMode = true, isLowRamDevice = true),
        )
    }

    @Test
    fun `四GB以下与旧系统降一档`() {
        assertEquals(
            MpGlassQuality.Medium,
            resolveMpGlassQuality(sdkInt = 36, totalRamMb = 3072, powerSaveMode = false, isLowRamDevice = false),
        )
        assertEquals(
            MpGlassQuality.Medium,
            resolveMpGlassQuality(sdkInt = 24, totalRamMb = 8192, powerSaveMode = false, isLowRamDevice = false),
        )
    }

    @Test
    fun `内存读不到时按系统版本判断`() {
        // 老 API 读不到 totalMem 时会传 0；此时不应该误判成低端机
        assertEquals(
            MpGlassQuality.High,
            resolveMpGlassQuality(sdkInt = 34, totalRamMb = 0, powerSaveMode = false, isLowRamDevice = false),
        )
    }
}
