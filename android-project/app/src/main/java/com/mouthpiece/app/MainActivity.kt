package com.mouthpiece.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.mouthpiece.app.ui.AppRoot
import com.mouthpiece.app.ui.theme.MouthpieceTheme

/**
 * 唯一 Activity（单 Activity + Compose，无 Fragment、无 XML 布局）。
 *
 * 忠实还原自 `source/com/mouthpiece/app/MainActivity.java`：
 * - EdgeToEdge；
 * - 冷启动时解析 `ACTION_SEND` / `ACTION_PROCESS_TEXT` 携带的文本；
 * - `singleTask` + [onNewIntent] 保证从分享进入时复用同一实例，文本经
 *   [ServiceLocator.emitSharedText] 投递到输入框。
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ServiceLocator.init(applicationContext)
        enableEdgeToEdge()

        if (savedInstanceState == null) {
            extractSharedText(intent)?.let { ServiceLocator.emitSharedText(it) }
        }

        setContent {
            MouthpieceTheme {
                AppRoot(sharedText = ServiceLocator.sharedText)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractSharedText(intent)?.let { ServiceLocator.emitSharedText(it) }
    }

    /**
     * 从 Intent 取外部文本：分享菜单取 `EXTRA_TEXT`，选中文本菜单取 `EXTRA_PROCESS_TEXT`。
     * `trim()` 后为空返回 null（与原实现一致）。
     */
    private fun extractSharedText(intent: Intent?): String? {
        if (intent == null) return null
        val raw = when (intent.action) {
            Intent.ACTION_SEND -> intent.getStringExtra(Intent.EXTRA_TEXT)
            Intent.ACTION_PROCESS_TEXT ->
                intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString()
            else -> null
        } ?: return null

        val trimmed = raw.trim()
        return trimmed.ifEmpty { null }
    }
}
