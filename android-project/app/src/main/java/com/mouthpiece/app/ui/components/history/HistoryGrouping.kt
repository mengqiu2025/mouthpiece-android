package com.mouthpiece.app.ui.components.history

import com.mouthpiece.app.model.HistoryItem
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * 历史页「按天分组」的视觉分组模型。
 *
 * 只做展示层分组：条目的先后顺序完全沿用 VM 下发的顺序（见 DESIGN.md §7.3），
 * 这里不排序、不重排，只把**相邻的同一天**条目收进同一组。
 */
data class HistoryDayGroup(
    /** 该组所属的本地日期（系统时区）。 */
    val date: LocalDate,
    /** 该组内的条目，顺序与 VM 下发一致。 */
    val items: List<HistoryItem>,
) {
    /** 该组条目数，用于分组标题右侧的「N 条」。 */
    val count: Int get() = items.size
}

/**
 * 历史页的日期/时间格式化与按天分组（纯函数，无 Android、无协程）。
 *
 * 行为与旧实现一致：
 * - 时间格式固定 `MM-dd HH:mm`，使用系统默认时区；
 * - 分组标题：今天 / 昨天 / `M月d日`；
 * - 分组只合并**相邻**的同一天条目，保证列表顺序仍由 VM 决定。
 */
object HistoryGrouping {

    private val timeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("MM-dd HH:mm")

    /** 条目时间（`MM-dd HH:mm`，系统时区）。 */
    fun formatTime(millis: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        Instant.ofEpochMilli(millis).atZone(zone).format(timeFormatter)

    /** 条目所属的本地日期。 */
    fun dateOf(millis: Long, zone: ZoneId = ZoneId.systemDefault()): LocalDate =
        Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()

    /** 分组标题：今天 / 昨天 / `M月d日`。 */
    fun dayLabel(date: LocalDate, today: LocalDate = LocalDate.now()): String = when (date) {
        today -> "今天"
        today.minusDays(1) -> "昨天"
        else -> "${date.monthValue}月${date.dayOfMonth}日"
    }

    /**
     * 把列表按本地日期切成相邻的组（保持入参顺序）。
     *
     * 例：[今天, 今天, 昨天] → [今天(2), 昨天(1)]；若日期在列表中间再次出现，
     * 会作为新的一组出现，而不会把条目挪到前面 —— 顺序永远以 VM 下发为准。
     */
    fun group(
        items: List<HistoryItem>,
        zone: ZoneId = ZoneId.systemDefault(),
    ): List<HistoryDayGroup> {
        if (items.isEmpty()) return emptyList()
        val groups = mutableListOf<HistoryDayGroup>()
        var currentDate: LocalDate? = null
        var currentItems = mutableListOf<HistoryItem>()
        items.forEach { item ->
            val date = dateOf(item.createdAt, zone)
            if (date != currentDate) {
                val previousDate = currentDate
                if (previousDate != null) {
                    groups += HistoryDayGroup(previousDate, currentItems)
                }
                currentDate = date
                currentItems = mutableListOf()
            }
            currentItems += item
        }
        val lastDate = currentDate
        if (lastDate != null) {
            groups += HistoryDayGroup(lastDate, currentItems)
        }
        return groups
    }
}
