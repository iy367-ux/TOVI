package com.example.platform

import com.example.data.local.InterventionScheduleEntity
import com.example.data.model.InterruptionStyle
import java.util.Calendar
import java.util.Locale

data class ActiveScheduleMatch(
    val schedule: InterventionScheduleEntity,
    val style: InterruptionStyle
)

object ScheduleEvaluator {

    private val shortDayNames = mapOf(
        1 to "Mon",
        2 to "Tue",
        3 to "Wed",
        4 to "Thu",
        5 to "Fri",
        6 to "Sat",
        7 to "Sun"
    )

    /** Converts Calendar.DAY_OF_WEEK (Sun=1..Sat=7) into ISO day (Mon=1..Sun=7). */
    fun toIsoDay(calendarDayOfWeek: Int): Int = when (calendarDayOfWeek) {
        Calendar.MONDAY -> 1
        Calendar.TUESDAY -> 2
        Calendar.WEDNESDAY -> 3
        Calendar.THURSDAY -> 4
        Calendar.FRIDAY -> 5
        Calendar.SATURDAY -> 6
        Calendar.SUNDAY -> 7
        else -> 1
    }

    fun currentIsoDay(nowMillis: Long = System.currentTimeMillis()): Int {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        return toIsoDay(cal.get(Calendar.DAY_OF_WEEK))
    }

    fun currentMinuteOfDay(nowMillis: Long = System.currentTimeMillis()): Int {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    }

    fun parseDays(daysCsv: String): Set<Int> {
        return daysCsv.split(',')
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in 1..7 }
            .toSet()
    }

    /**
     * Checks whether [minuteOfDay] falls inside [startMinute]..[endMinute],
     * accurately handling overnight windows such as 22:00 (1320) -> 07:00 (420).
     */
    fun isTimeInWindow(minuteOfDay: Int, startMinute: Int, endMinute: Int): Boolean {
        val m = minuteOfDay.coerceIn(0, 1439)
        val s = startMinute.coerceIn(0, 1439)
        val e = endMinute.coerceIn(0, 1439)
        return if (s == e) {
            true // Full 24h window
        } else if (s < e) {
            m in s until e
        } else {
            m >= s || m < e
        }
    }

    /**
     * Checks whether a given [schedule] applies right now (handling overnight windows
     * starting on the previous day).
     */
    fun isScheduleActiveAt(
        schedule: InterventionScheduleEntity,
        isoDay: Int,
        minuteOfDay: Int
    ): Boolean {
        if (!schedule.isEnabled) return false
        val days = parseDays(schedule.daysCsv)
        if (days.isEmpty()) return false

        val s = schedule.startMinuteOfDay.coerceIn(0, 1439)
        val e = schedule.endMinuteOfDay.coerceIn(0, 1439)

        return if (s <= e) {
            isoDay in days && isTimeInWindow(minuteOfDay, s, e)
        } else {
            // Overnight: either today >= start OR yesterday was enabled and today < end
            val yesterday = if (isoDay == 1) 7 else isoDay - 1
            (isoDay in days && minuteOfDay >= s) || (yesterday in days && minuteOfDay < e)
        }
    }

    fun findActiveSchedule(
        schedules: List<InterventionScheduleEntity>,
        nowMillis: Long = System.currentTimeMillis()
    ): ActiveScheduleMatch? {
        val isoDay = currentIsoDay(nowMillis)
        val minuteOfDay = currentMinuteOfDay(nowMillis)
        val match = schedules.firstOrNull { isScheduleActiveAt(it, isoDay, minuteOfDay) }
            ?: return null
        val style = InterruptionStyle.entries.firstOrNull { it.name == match.preferredStyle }
            ?: InterruptionStyle.BREATHE
        return ActiveScheduleMatch(schedule = match, style = style)
    }

    fun isWithinQuietHours(
        enabled: Boolean,
        startMinute: Int,
        endMinute: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        if (!enabled) return false
        return isTimeInWindow(currentMinuteOfDay(nowMillis), startMinute, endMinute)
    }

    /**
     * Computes the timestamp for the start of the current daily wallet cycle,
     * respecting a custom reset hour (e.g., 00:00 or 04:00).
     */
    fun startOfCurrentWalletDayMillis(
        resetHour: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        val safeHour = resetHour.coerceIn(0, 23)
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, safeHour)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis > nowMillis) {
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        return cal.timeInMillis
    }

    fun formatMinuteOfDay(minuteOfDay: Int): String {
        val safe = minuteOfDay.coerceIn(0, 1439)
        val hour24 = safe / 60
        val min = safe % 60
        val suffix = if (hour24 >= 12) "PM" else "AM"
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return String.format(Locale.US, "%d:%02d %s", hour12, min, suffix)
    }

    fun formatResetHour(resetHour: Int): String = formatMinuteOfDay(resetHour.coerceIn(0, 23) * 60)

    fun formatDaysSummary(daysCsv: String): String {
        val days = parseDays(daysCsv).sorted()
        return when {
            days.size == 7 -> "Every day"
            days == listOf(1, 2, 3, 4, 5) -> "Weekdays"
            days == listOf(6, 7) -> "Weekends"
            days.isEmpty() -> "No days selected"
            else -> days.mapNotNull { shortDayNames[it] }.joinToString(", ")
        }
    }

    fun labelForIsoDay(isoDay: Int): String = shortDayNames[isoDay] ?: "Day"
}
