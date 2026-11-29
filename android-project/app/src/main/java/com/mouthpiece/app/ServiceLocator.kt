package com.mouthpiece.app

import android.annotation.SuppressLint
import android.content.Context
import com.mouthpiece.app.data.ai.OpenAiCompatGateway
import com.mouthpiece.app.data.repository.ReplyRepository
import com.mouthpiece.app.data.share.ShareCardRenderer
import com.mouthpiece.app.data.storage.HistoryStore
import com.mouthpiece.app.data.storage.PersonaStore
import com.mouthpiece.app.data.storage.SettingsStore
import com.mouthpiece.app.data.storage.UpdateStore
import com.mouthpiece.app.data.update.GitHubReleaseClient
import com.mouthpiece.app.domain.intent.HybridIntentClassifier
import com.mouthpiece.app.domain.intent.IntentClassifier
import com.mouthpiece.app.domain.prompt.LocalTemplateEngine
import com.mouthpiece.app.domain.update.ReleaseSource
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
 * 字段在 [init] 中一次性装配，之后只读；[sharedText] 是外部文本
 * （系统分享 / 选中文本菜单）进入 App 的通道。
 *
 * 启动路径优化：[cardRenderer] 改为懒加载。它构造时要建 14 个 Paint 与 2 个 Typeface，
 * 但只有点「分享」时才会用到，没必要占冷启动时间；[init] 里装配的其余依赖
 * （三个 Store + 仓储 + 通知渠道）与顺序保持不变。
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

    /**
     * 意图分类器（规则 + 内置小模型）：**离线兜底与首页意图提示共用同一实例**，
     * 避免重复解码 38 KB 权重。首次使用时懒加载。
     */
    val intentClassifier: IntentClassifier by lazy { HybridIntentClassifier() }

    /**
     * 分享卡片渲染器：懒加载，第一次真正被访问时才创建。
     *
     * 访问方是 `VmFactory` 传给 `MainViewModel` 的提供者 lambda —— 只有用户点「分享」、
     * 真正用到渲染器时才求值，因此 `ShareCardRenderer` 的构造（14 个 Paint + 2 个 Typeface）
     * 完全不在冷启动路径上。注意：必须在 [init] 之后访问（依赖 [appContext]）。
     */
    val cardRenderer: ShareCardRenderer by lazy { ShareCardRenderer(appContext) }

    /**
     * 最新版本来源（2026-11-29 新增）：默认请求 GitHub 公开的 releases/latest。
     * 懒加载 —— 只有真正执行检查时才创建，不占冷启动。
     */
    val releaseSource: ReleaseSource by lazy { GitHubReleaseClient() }

    /** 「检查更新」的本地状态（上次检查时间 / 已跳过的版本 tag）。 */
    val updateStore: UpdateStore by lazy { UpdateStore(appContext) }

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
            // 离线兜底的意图判断：模型优先（置信度不足时回退关键词规则），
            // 让离线话术按「风格 × 意图」选取（详见 :core:domain/intent 与 tools/intent）。
            local = LocalTemplateEngine(intentClassifier),
        )
        ready = true

        // 通知渠道创建很轻（一次系统调用），保留同步，确保推送 Worker 执行时渠道已存在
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
