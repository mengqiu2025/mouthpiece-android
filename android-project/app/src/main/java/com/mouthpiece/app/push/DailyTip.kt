package com.mouthpiece.app.push

/**
 * 一条每日话术：标题 + 正文。
 *
 * 忠实还原自 `source/com/mouthpiece/app/push/DailyTip.java`（原 `DailyTipCatalog.kt`
 * 中的 data class）：`data class` 生成的 `equals` / `hashCode` / `toString` /
 * `copy` / `componentN` 与原反编译产物一致。
 */
data class DailyTip(
    val title: String,
    val body: String,
)
