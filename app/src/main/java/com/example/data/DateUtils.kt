package com.example.data

import java.util.Calendar
import java.util.Locale

object DateUtils {
    private val dateRegex = Regex("^\\d{4}-\\d{2}-\\d{2}$")

    fun isValidDateKey(value: String): Boolean = dateRegex.matches(value)

    fun todayCalendar(): Calendar = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }

    fun localDateKey(calendar: Calendar = Calendar.getInstance()): String {
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH) + 1
        val day = calendar.get(Calendar.DAY_OF_MONTH)
        return String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
    }

    /** Returns 0 = Sunday .. 6 = Saturday, matching JavaScript Date.getDay(). */
    fun dayOfWeekJs(calendar: Calendar = Calendar.getInstance()): Int {
        return calendar.get(Calendar.DAY_OF_WEEK) - 1
    }

    /** Returns a Calendar set to the Monday of the week containing [calendar]. */
    fun startOfWeekMonday(calendar: Calendar): Calendar {
        val result = (calendar.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val jsDay = dayOfWeekJs(result)
        val offsetToMonday = (jsDay + 6) % 7
        result.add(Calendar.DAY_OF_YEAR, -offsetToMonday)
        return result
    }

    fun addDays(calendar: Calendar, amount: Int): Calendar {
        val result = calendar.clone() as Calendar
        result.add(Calendar.DAY_OF_YEAR, amount)
        return result
    }

    fun currentWeekKeys(reference: Calendar = todayCalendar()): List<String> {
        val monday = startOfWeekMonday(reference)
        return (0..6).map { offset -> localDateKey(addDays(monday, offset)) }
    }

    fun parseDateKey(dateKey: String): Calendar? {
        if (!isValidDateKey(dateKey)) return null
        val parts = dateKey.split("-")
        val year = parts[0].toIntOrNull() ?: return null
        val month = parts[1].toIntOrNull() ?: return null
        val day = parts[2].toIntOrNull() ?: return null
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }

    fun daysAgo(dateKey: String, reference: Calendar = todayCalendar()): Int? {
        val parsed = parseDateKey(dateKey) ?: return null
        val diffMillis = reference.timeInMillis - parsed.timeInMillis
        return (diffMillis / (1000L * 60L * 60L * 24L)).toInt()
    }
}
