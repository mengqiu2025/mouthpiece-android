package com.mouthpiece.app

import android.app.Application
import android.content.ComponentCallbacks2
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * 应用入口。
 *
 * 忠实还原自 `source/com/mouthpiece/app/MouthpieceApp.java`：
 * 1. 启动即装配依赖（[ServiceLocator.init]）—— 只做轻量同步构造，分享渲染器已懒加载；
 * 2. 启动后**在后台**同步一次推送计划（`force = false`，已有计划保持不动）。
 *    原实现是在主线程直接调 `syncPushSchedule`：WorkManager 入队要读写数据库，
 *    是冷启动可感知的 IO，因此下沉到 [appScope] 执行，异常吞掉防崩；
 * 3. 退到后台（`TRIM_MEMORY_UI_HIDDEN`）时把历史刷盘。
 *
 * [appScope] 是进程级作用域：Application 与进程同生命周期，无需手动取消。
 */
class MouthpieceApp : Application() {

    /** 进程级后台作用域：只用于「启动后做一次」的非关键 IO。 */
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        ServiceLocator.init(this)
        // 行为不变：启动后仍会同步一次推送计划；只是不再占用主线程，失败也不影响启动
        appScope.launch {
            runCatching { ServiceLocator.syncPushSchedule(false) }
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level == ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) {
            ServiceLocator.flushHistory()
        }
    }
}
