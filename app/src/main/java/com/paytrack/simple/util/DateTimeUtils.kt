package com.paytrack.simple.util

import java.text.SimpleDateFormat
import java.util.*

object DateTimeUtils {

    // Output formatters
    private val dbDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val displayDateFormat = SimpleDateFormat("EEE, MMM dd, yyyy", Locale.US)
    private val dayOfWeekFormat = SimpleDateFormat("EEEE", Locale.US)

    fun getCurrentDateStr(): String {
        return dbDateFormat.format(Date())
    }

    fun getDayOfWeek(dateStr: String): String {
        return try {
            val date = dbDateFormat.parse(dateStr) ?: return ""
            dayOfWeekFormat.format(date)
        } catch (e: Exception) {
            ""
        }
    }

    fun formatDisplayDate(dateStr: String): String {
        return try {
            val date = dbDateFormat.parse(dateStr) ?: return dateStr
            displayDateFormat.format(date)
        } catch (e: Exception) {
            dateStr
        }
    }

    fun formatMinutesToHrsMins(totalMinutes: Int): String {
        val hrs = totalMinutes / 60
        val mins = totalMinutes % 60
        return if (hrs > 0) {
            if (mins > 0) "$hrs hrs $mins min" else "$hrs hrs"
        } else {
            "$mins min"
        }
    }

    /**
     * Parses time strings such as "8:30 AM", "6 pm", "8pm", "20:00", "08:30"
     * Returns total minutes from start of day (0 to 1439), or -1 if invalid.
     */
    fun parseTimeToMinutes(timeStr: String): Int {
        val cleanTime = timeStr.trim().lowercase()
        if (cleanTime.isEmpty()) return -1

        try {
            // Check for AM/PM
            val isPm = cleanTime.contains("pm")
            val isAm = cleanTime.contains("am")
            val baseTime = cleanTime.replace("am", "").replace("pm", "").trim()

            val parts = baseTime.split(":")
            var hour = 0
            var minute = 0

            if (parts.size == 1) {
                hour = parts[0].toIntOrNull() ?: return -1
                minute = 0
            } else if (parts.size >= 2) {
                hour = parts[0].toIntOrNull() ?: return -1
                minute = parts[1].toIntOrNull() ?: return -1
            }

            if (isPm && hour < 12) {
                hour += 12
            } else if (isAm && hour == 12) {
                hour = 0
            }

            if (hour !in 0..23 || minute !notIn 0..59) {
                // Return checked bounds helper
                if (hour < 0 || hour > 23 || minute < 0 || minute > 59) return -1
            }

            return hour * 60 + minute
        } catch (e: Exception) {
            return -1
        }
    }

    private infix fun Int.notIn(range: IntRange): Boolean = this !in range

    /**
     * Calculates duration handling midnight wrapping
     */
    fun calculateDurationMinutes(startMinutes: Int, endMinutes: Int): Int {
        if (startMinutes < 0 || endMinutes < 0) return 0
        return if (endMinutes >= startMinutes) {
            endMinutes - startMinutes
        } else {
            // Crossed midnight: e.g. 11:00 PM (1380) to 1:00 AM (60)
            // (1440 - 1380) + 60 = 120 minutes
            (1440 - startMinutes) + endMinutes
        }
    }

    fun calculateDecimalHours(totalMinutes: Int, roundingMethod: String): Double {
        val rawHours = totalMinutes.toDouble() / 60.0
        return when (roundingMethod) {
            "15_minutes" -> {
                // Round to nearest 15 mins (0.25 hours)
                val quarters = Math.round(rawHours * 4.0) / 4.0
                quarters
            }
            "2_decimals" -> {
                // Round to 2 decimal places
                Math.round(rawHours * 100.0) / 100.0
            }
            else -> {
                // Exact representation (or standard double precision)
                rawHours
            }
        }
    }

    fun formatDecimalHoursDisplay(decimalHours: Double): String {
        return String.format(Locale.US, "%.2f", decimalHours)
    }

    fun formatMoney(amount: Double, currency: String): String {
        return String.format(Locale.US, "%s%.2f", currency, amount)
    }
}
