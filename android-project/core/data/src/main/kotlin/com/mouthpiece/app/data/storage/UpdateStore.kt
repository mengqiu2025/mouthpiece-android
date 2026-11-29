package com.mouthpiece.app.data.storage

import android.content.Context

/**
 * 「检查更新」的本地状态（SharedPreferences）。
 *
 * 只存两样东西，不含任何用户内容：
 * - `last_checked_at`：上次检查时间（毫秒时间戳），用于 24 小时节流；
 * - `skipped_tag`：用户点「以后再说」时对应的 Release tag —— 同一版本不再提示，
 *   但下个版本发布时 tag 变化，会再次提示。
 */
class UpdateStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun lastCheckedAtMillis(): Long = prefs.getLong(KEY_LAST_CHECKED_AT, 0L)

    fun skippedTag(): String? = prefs.getString(KEY_SKIPPED_TAG, null)

    fun recordChecked(nowMillis: Long) {
        prefs.edit().putLong(KEY_LAST_CHECKED_AT, nowMillis).apply()
    }

    fun skip(tag: String) {
        prefs.edit().putString(KEY_SKIPPED_TAG, tag).apply()
    }

    /** 「清空全部数据」时一并清掉跳过记录与检查时间。 */
    fun clear() {
        prefs.edit().clear().apply()
    }

    companion object {
        private const val PREFS_NAME = "mouthpiece_update"

        const val KEY_LAST_CHECKED_AT = "last_checked_at"
        const val KEY_SKIPPED_TAG = "skipped_tag"
    }
}
