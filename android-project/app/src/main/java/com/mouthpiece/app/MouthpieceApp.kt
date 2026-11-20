package com.mouthpiece.app

import android.app.Application
import android.content.ComponentCallbacks2

/**
 * 应用入口。
 *
 * 忠实还原自 `source/com/mouthpiece/app/MouthpieceApp.java`：
 * 1. 启动即装配依赖（[ServiceLocator.init]）；
 * 2. 同步一次推送计划（`force = false`，已有计划保持不动）；
 * 3. 退到后台（`TRIM_MEMORY_UI_HIDDEN`）时把历史刷盘。
 */
class MouthpieceApp : Application() {

    override fun onCreate() {
        super.onCreate()
        ServiceLocator.init(this)
        ServiceLocator.syncPushSchedule(false)
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level == ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) {
            ServiceLocator.flushHistory()
        }
    }
}
