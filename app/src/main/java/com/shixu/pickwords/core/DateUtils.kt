package com.shixu.pickwords.core

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

object DateUtils {
    private val locale = Locale.SIMPLIFIED_CHINESE
    private val dateFormat = DateTimeFormatter.ofPattern("M月d日 EEEE", locale)
    private val shortDateFormat = DateTimeFormatter.ofPattern("M月d日", locale)
    private val timeFormat = DateTimeFormatter.ofPattern("HH:mm", locale)
    private val dateTimeFormat = DateTimeFormatter.ofPattern("yyyy年M月d日 HH:mm", locale)
    private val monthFormat = DateTimeFormatter.ofPattern("yyyy年M月", locale)

    fun zone(): ZoneId = ZoneId.systemDefault()

    fun today(zone: ZoneId = zone()): LocalDate = LocalDate.now(zone)

    fun startOfDay(date: LocalDate, zone: ZoneId = zone()): Long =
        date.atStartOfDay(zone).toInstant().toEpochMilli()

    fun endOfDayExclusive(date: LocalDate, zone: ZoneId = zone()): Long =
        date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()

    fun dayRange(date: LocalDate, zone: ZoneId = zone()): LongRange =
        startOfDay(date, zone) until endOfDayExclusive(date, zone)

    fun dayRangeFromEpoch(epochMillis: Long, zone: ZoneId = zone()): LongRange =
        dayRange(localDate(epochMillis, zone), zone)

    fun monthRange(month: YearMonth, zone: ZoneId = zone()): LongRange {
        val start = month.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val end = month.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
        return start until end
    }

    fun localDate(epochMillis: Long, zone: ZoneId = zone()): LocalDate =
        Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDate()

    fun localDateTime(epochMillis: Long, zone: ZoneId = zone()): LocalDateTime =
        Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDateTime()

    fun formatFullDate(date: LocalDate = today()): String = date.format(dateFormat)

    fun formatShortDate(date: LocalDate): String = date.format(shortDateFormat)

    fun formatMonth(month: YearMonth): String = month.format(monthFormat)

    fun formatDate(epochMillis: Long): String =
        Instant.ofEpochMilli(epochMillis).atZone(zone()).format(shortDateFormat)

    fun formatDateTime(epochMillis: Long): String =
        Instant.ofEpochMilli(epochMillis).atZone(zone()).format(dateTimeFormat)

    fun formatTime(epochMillis: Long): String =
        Instant.ofEpochMilli(epochMillis).atZone(zone()).format(timeFormat)

    fun formatRecent(epochMillis: Long, now: Long = System.currentTimeMillis()): String {
        val date = localDate(epochMillis)
        val today = localDate(now)
        val time = formatTime(epochMillis)
        return when {
            date == today -> "今天 $time"
            date == today.minusDays(1) -> "昨天 $time"
            date.year == today.year -> "${formatShortDate(date)} $time"
            else -> "${date.year}/${date.monthValue}/${date.dayOfMonth} $time"
        }
    }

    fun greeting(hour: Int = LocalDateTime.now().hour): String = when (hour) {
        in 5..8 -> "早上好，今天也慢慢来"
        in 9..11 -> "上午好，拾起今天的词"
        in 12..13 -> "午间好，留一点时间给自己"
        in 14..17 -> "下午好，保持一点专注"
        in 18..22 -> "晚上好，把今天收好"
        else -> "夜深了，学几个词就休息吧"
    }

    fun firstDayOfWeek(date: LocalDate): LocalDate =
        date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    fun heatmapDates(weeks: Int, endDate: LocalDate = today()): List<LocalDate> {
        require(weeks > 0)
        val gridEnd = endDate.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
        val gridStart = firstDayOfWeek(gridEnd.minusWeeks((weeks - 1).toLong()))
        return generateSequence(gridStart) { it.plusDays(1) }
            .takeWhile { !it.isAfter(gridEnd) }
            .toList()
    }
}
