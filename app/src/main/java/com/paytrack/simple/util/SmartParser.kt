package com.paytrack.simple.util

import java.text.SimpleDateFormat
import java.util.*

data class ParsedShift(
    val startTime: String, // e.g., "18:30"
    val displayStartTime: String, // e.g., "6:30 PM"
    val endTime: String,
    val displayEndTime: String,
    val isValid: Boolean = true
)

data class ParsedWorkDay(
    val date: String, // YYYY-MM-DD
    val dayOfWeek: String, // e.g., "Thursday"
    val shifts: List<ParsedShift>,
    val isAlone: Boolean = false,
    val notes: String = "",
    val isUncertain: Boolean = false,
    val errorMessage: String = "",
    val originalLine: String
)

object SmartParser {

    /**
     * Parses bulk raw text notes into a list of [ParsedWorkDay].
     */
    fun parseRawText(text: String): List<ParsedWorkDay> {
        val lines = text.split("\n")
        val results = mutableListOf<ParsedWorkDay>()
        
        var currentDayName: String? = null
        var currentDateNum: Int? = null

        for (rawLine in lines) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue

            try {
                val parsed = parseLine(line, currentDayName, currentDateNum)
                results.add(parsed)
                
                // Keep track of contextual day/date in case subsequent split shifts don't declare them
                if (!parsed.isUncertain) {
                    currentDayName = parsed.dayOfWeek
                    currentDateNum = parsed.date.split("-").lastOrNull()?.toIntOrNull()
                }
            } catch (e: Exception) {
                results.add(
                    ParsedWorkDay(
                        date = DateTimeUtils.getCurrentDateStr(),
                        dayOfWeek = "",
                        shifts = emptyList(),
                        isAlone = false,
                        notes = "",
                        isUncertain = true,
                        errorMessage = "Unexpected error parsing line: ${e.localizedMessage}",
                        originalLine = line
                    )
                )
            }
        }
        return results
    }

    private fun parseLine(line: String, contextDay: String?, contextDateNum: Int?): ParsedWorkDay {
        var cleanLine = line.lowercase()

        // 1. Alone check
        val isAlone = cleanLine.contains("alone")
        if (isAlone) {
            cleanLine = cleanLine.replace("alone", "").trim()
        }

        // 2. Split by colon if present
        val hasColon = cleanLine.contains(":")
        val dateSegment: String
        val timeSegment: String

        if (hasColon) {
            val parts = cleanLine.split(":", limit = 2)
            dateSegment = parts[0].trim()
            timeSegment = parts[1].trim()
        } else {
            // No colon. Check if line starts with a day of week like "Thursday" or "Friday"
            val daysOfWeekPattern = listOf("thursday", "friday", "saturday", "sunday", "monday", "tuesday", "wednesday")
            var matchedDay: String? = null
            for (day in daysOfWeekPattern) {
                if (cleanLine.startsWith(day)) {
                    matchedDay = day
                    break
                }
            }

            if (matchedDay != null) {
                // If it starts with a day name, see where the times start. E.g. "thursday 14th 6:30pm"
                // Let's break parts
                dateSegment = cleanLine.substring(0, cleanLine.indexOf(matchedDay) + matchedDay.length + 10).trim()
                val remainder = cleanLine.substring(dateSegment.length).trim()
                timeSegment = remainder
            } else {
                dateSegment = ""
                timeSegment = cleanLine
            }
        }

        // 3. Parse date and day of week from date segment
        val (parsedDate, parsedDayName, dateUncertain) = parseDateAndDay(dateSegment, contextDay, contextDateNum)

        // 4. Parse shifts from time segment (e.g., "8am - 6:30 pm + 8pm - 8:45 pm")
        val parsedShifts = mutableListOf<ParsedShift>()
        var shiftsUncertain = false
        var errMsg = ""

        // Split shift ranges by "+"
        val shiftTokens = timeSegment.split("+")
        for (token in shiftTokens) {
            val cleanToken = token.trim()
            if (cleanToken.isEmpty()) continue

            val rangeParts = cleanToken.split(Regex(" - | to |-|—"))
            if (rangeParts.size != 2) {
                shiftsUncertain = true
                errMsg = "Could not identify start and end times in '$cleanToken'"
                break
            }

            val startRaw = rangeParts[0].trim()
            val endRaw = rangeParts[1].trim()

            val startMin = DateTimeUtils.parseTimeToMinutes(startRaw)
            val endMin = DateTimeUtils.parseTimeToMinutes(endRaw)

            if (startMin == -1 || endMin == -1) {
                shiftsUncertain = true
                errMsg = "Could not parse times in '$cleanToken' (start: '$startRaw', end: '$endRaw')"
                break
            }

            // Convert to clean display string
            val displayStart = formatMinutesToDisplay(startMin)
            val displayEnd = formatMinutesToDisplay(endMin)

            // Standard HH:MM strings
            val hhStart = String.format(Locale.US, "%02d:%02d", startMin / 60, startMin % 60)
            val hhEnd = String.format(Locale.US, "%02d:%02d", endMin / 60, endMin % 60)

            parsedShifts.add(
                ParsedShift(
                    startTime = hhStart,
                    displayStartTime = displayStart,
                    endTime = hhEnd,
                    displayEndTime = displayEnd,
                    isValid = true
                )
            )
        }

        if (parsedShifts.isEmpty() && !shiftsUncertain) {
            shiftsUncertain = true
            errMsg = "No time ranges found on this line"
        }

        val isUncertain = dateUncertain || shiftsUncertain

        return ParsedWorkDay(
            date = parsedDate,
            dayOfWeek = parsedDayName,
            shifts = parsedShifts,
            isAlone = isAlone,
            notes = if (isAlone) "Parsed automatically as 'Alone Shift'." else "",
            isUncertain = isUncertain,
            errorMessage = errMsg,
            originalLine = line
        )
    }

    private fun parseDateAndDay(segment: String, contextDay: String?, contextDateNum: Int?): Triple<String, String, Boolean> {
        val calendar = Calendar.getInstance()
        val currentYear = calendar.get(Calendar.YEAR)
        val currentMonth = calendar.get(Calendar.MONTH) // 0-indexed

        var dateNum: Int? = null
        var dayName: String? = null
        var uncertain = false

        if (segment.isNotEmpty()) {
            // Find numeric date (e.g., "14th" matches "14")
            val numberRegex = Regex("\\d+")
            val match = numberRegex.find(segment)
            if (match != null) {
                dateNum = match.value.toIntOrNull()
            }

            // Find Day of Week
            val days = listOf("sunday", "monday", "tuesday", "wednesday", "thursday", "friday", "saturday")
            for (d in days) {
                if (segment.contains(d)) {
                    dayName = d.replaceFirstChar { it.uppercase() }
                    break
                }
            }
        }

        // Apply contexts or fallbacks
        if (dateNum == null) {
            if (contextDateNum != null) {
                dateNum = contextDateNum
            } else {
                dateNum = calendar.get(Calendar.DAY_OF_MONTH)
                uncertain = true
            }
        }

        if (dayName == null) {
            if (contextDay != null) {
                dayName = contextDay
            } else {
                // Determine day from date
                val tempCal = Calendar.getInstance()
                tempCal.set(Calendar.DAY_OF_MONTH, dateNum)
                dayName = SimpleDateFormat("EEEE", Locale.US).format(tempCal.time)
            }
        }

        // Construct standard ISO date (yyyy-MM-dd)
        val targetCal = Calendar.getInstance()
        // Prevent out of bounds
        val maxDays = targetCal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val safeDay = if (dateNum > maxDays) maxDays else dateNum
        targetCal.set(Calendar.DAY_OF_MONTH, safeDay)

        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val formattedDate = sdf.format(targetCal.time)

        return Triple(formattedDate, dayName, uncertain)
    }

    private fun formatMinutesToDisplay(minutes: Int): String {
        var hours = minutes / 60
        val mins = minutes % 60
        val amPm = if (hours >= 12) "PM" else "AM"
        
        if (hours > 12) {
            hours -= 12
        } else if (hours == 0) {
            hours = 12
        }
        
        return if (mins > 0) {
            String.format(Locale.US, "%d:%02d %s", hours, mins, amPm)
        } else {
            String.format(Locale.US, "%d %s", hours, amPm)
        }
    }
}
