package com.mouthpiece.app.push

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.mouthpiece.app.MainActivity
import com.mouthpiece.app.R

/**
 * 通知渠道创建 + 通知发送。
 *
 * 忠实还原自 `source/com/mouthpiece/app/push/PushNotifier.java`（原 `PushNotifier.kt`）：
 * - 渠道 id `mouthpiece_daily`、名称「每日话术」、重要性 `IMPORTANCE_DEFAULT`(3)；
 * - 渠道描述「每天一条沟通话术灵感，以及断签提醒」；
 * - 无通知权限时静默跳过；发送异常一律吞掉（不影响 Worker 结果）。
 */
object PushNotifier {

    const val CHANNEL_ID = "mouthpiece_daily"

    /** 幂等创建通知渠道：已存在则不重复创建。 */
    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        if (manager != null && manager.getNotificationChannel(CHANNEL_ID) == null) {
            val channel = NotificationChannel(CHANNEL_ID, "每日话术", NotificationManager.IMPORTANCE_DEFAULT)
            channel.description = "每天一条沟通话术灵感，以及断签提醒"
            manager.createNotificationChannel(channel)
        }
    }

    /** 是否允许发通知；任何异常（如系统服务不可用）都按「不允许」处理。 */
    fun canNotify(context: Context): Boolean = runCatching {
        NotificationManagerCompat.from(context).areNotificationsEnabled()
    }.getOrDefault(false)

    /**
     * 发一条通知。[id] 同时用作 PendingIntent 的 requestCode（与原实现一致，
     * 保证同 id 通知复用同一个 PendingIntent）。
     *
     * `POST_NOTIFICATIONS` 的实际可用性由 [canNotify]（`areNotificationsEnabled()`）先行判断，
     * 且 `notify` 本身包在 `runCatching` 里 —— 与原实现一致，不会因权限异常中断推送链路。
     * lint 无法跨方法识别这层守卫，故在此局部抑制 `MissingPermission`。
     */
    @SuppressLint("MissingPermission")
    fun show(context: Context, id: Int, title: String, body: String) {
        ensureChannel(context)
        if (!canNotify(context)) {
            return
        }
        val intent = Intent(context, MainActivity::class.java)
            .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val pendingIntent = PendingIntent.getActivity(
            context,
            id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(id, notification)
        }
    }
}
