package com.mouthpiece.app

import android.annotation.SuppressLint
import android.content.Context
import com.mouthpiece.app.data.ai.OpenAiCompatGateway
import com.mouthpiece.app.data.repository.ReplyRepository
import com.mouthpiece.app.data.share.ShareCardRenderer
import com.mouthpiece.app.data.storage.HistoryStore
import com.mouthpiece.app.data.storage.PersonaStore
import com.mouthpiece.app.data.storage.SettingsStore
import com.mouthpiece.app.push.DailyPushWorker
import com.mouthpiece.app.push.PushNotifier
import com.mouthpiece.app.push.PushScheduler
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

/**
 * 手写依赖容器（原项目没有 Hilt/Koin）。
 *
 * 忠实还原自 `source/com/mouthpiece/app/ServiceLocator.java`：
 * 全部字段在 [init] 中一次性装配，之后只读；
 * [sharedText] 是外部文本（系统分享 / 选中文本菜单）进入 App 的通道。
 *
 * lint 的 `StaticFieldLeak` 会提示 [cardRenderer] 持有 Context：这里持有的始终是
 * [Context.getApplicationContext]，生命周期与进程一致，不存在泄漏，故在类上抑制。
 */
@SuppressLint("StaticFieldLeak")
object ServiceLocator {

    private var ready = false
    private lateinit var appContext: Context

    lateinit var settings: SettingsStore
        private set

    lateinit var personas: PersonaStore
        private set

    lateinit var history: HistoryStore
        private set

    lateinit var repository: ReplyRepository
        private set

    lateinit var cardRenderer: ShareCardRenderer
        private set

    /** 外部文本通道：Activity 投递，MainViewModel 消费。 */
    private val sharedTextChannel = Channel<String>(Channel.BUFFERED)
    val sharedText: Flow<String> = sharedTextChannel.receiveAsFlow()

    /** 幂等装配。Application.onCreate / MainActivity.onCreate 都会调，重复调用无副作用。 */
    fun init(context: Context) {
        if (ready) return
        val ctx = context.applicationContext
        appContext = ctx

        settings = SettingsStore(ctx)
        personas = PersonaStore(ctx)
        history = HistoryStore(ctx)
        repository = ReplyRepository(
            settingsProvider = { settings.settings.value },
            ai = OpenAiCompatGateway { settings.settings.value },
        )
        cardRenderer = ShareCardRenderer(ctx)
        ready = true

        // 通知渠道随依赖装配一起创建（与原实现一致）
        PushNotifier.ensureChannel(ctx)
    }

    fun context(): Context = appContext

    fun emitSharedText(text: String) {
        sharedTextChannel.trySend(text)
    }

    /** 退到后台时立即把内存中的历史刷盘（Application.onTrimMemory 调用）。 */
    fun flushHistory() {
        if (ready) history.flush()
    }

    /** 设置项变更后同步推送计划；[force] = true 时重新排期。 */
    fun syncPushSchedule(force: Boolean = false) {
        val config = settings.settings.value
        PushScheduler.sync(appContext, config.notifyEnabled, config.notifyHour, force)
    }

    /** 设置页「预览推送」。 */
    fun previewPush(type: String = DailyPushWorker.TYPE_TIP) {
        PushScheduler.previewNow(appContext, type)
    }
}
