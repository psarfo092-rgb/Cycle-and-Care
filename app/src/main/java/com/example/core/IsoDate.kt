package com.example.core

import java.util.Calendar
import java.util.TimeZone

/**
 * Pure Kotlin proleptic Gregorian calendar date value compatible with Android API 24+
 * without requiring core library desugaring. Always stores yyyy-MM-dd cleanly.
 */
data class IsoDate(val year: Int, val month: Int, val day: Int) : Comparable<IsoDate> {

    init {
        require(month in 1..12) { "Month must be 1..12, got $month" }
        val maxDay = daysInMonth(year, month)
        require(day in 1..maxDay) { "Day must be 1..$maxDay for $year-$month, got $day" }
    }

    override fun compareTo(other: IsoDate): Int {
        if (year != other.year) return year.compareTo(other.year)
        if (month != other.month) return month.compareTo(other.month)
        return day.compareTo(other.day)
    }

    fun toIsoString(): String = "%04d-%02d-%02d".format(year, month, day)

    fun toEpochDay(): Long {
        val y = year.toLong()
        val m = month.toLong()
        val d = day.toLong()
        val adjY = if (m <= 2) y - 1 else y
        val era = if (adjY >= 0) adjY / 400 else (adjY - 399) / 400
        val yoe = adjY - era * 400
        val adjM = if (m > 2) m - 3 else m + 9
        val doy = (153 * adjM + 2) / 5 + d - 1
        val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
        return era * 146097 + doe - 719468
    }

    fun daysUntil(other: IsoDate): Int = (other.toEpochDay() - this.toEpochDay()).toInt()

    fun plusDays(days: Int): IsoDate = fromEpochDay(toEpochDay() + days.toLong())

    fun minusDays(days: Int): IsoDate = plusDays(-days)

    /** 1 = Monday .. 7 = Sunday */
    fun dayOfWeekIso(): Int {
        val e = toEpochDay()
        // 1970-01-01 was Thursday (4)
        val mod = ((e + 3) % 7 + 7) % 7
        return mod.toInt() + 1
    }

    /** 0 = Sunday .. 6 = Saturday */
    fun dayOfWeekSundayZero(): Int = dayOfWeekIso() % 7

    fun toUtcMillis(): Long {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        cal.clear()
        cal.set(year, month - 1, day, 12, 0, 0)
        return cal.timeInMillis
    }

    fun formatShort(): String = "${monthShortName(month)} $day, $year"

    fun formatFull(): String {
        val dow = dayOfWeekName(dayOfWeekIso())
        return "$dow, ${monthName(month)} $day, $year"
    }

    fun formatMonthYear(): String = "${monthName(month)} $year"

    fun formatDayMonth(): String = "${monthShortName(month)} $day"

    fun toYearMonthKey(): String = "%04d-%02d".format(year, month)

    fun plusMonths(delta: Int): IsoDate {
        val total = (year * 12) + (month - 1) + delta
        val newY = Math.floorDiv(total, 12)
        val newM = Math.floorMod(total, 12) + 1
        val newD = day.coerceAtMost(daysInMonth(newY, newM))
        return IsoDate(newY, newM, newD)
    }

    fun firstOfMonth(): IsoDate = IsoDate(year, month, 1)

    companion object {
        fun today(): IsoDate {
            val cal = Calendar.getInstance()
            return IsoDate(
                year = cal.get(Calendar.YEAR),
                month = cal.get(Calendar.MONTH) + 1,
                day = cal.get(Calendar.DAY_OF_MONTH)
            )
        }

        fun fromUtcMillis(millis: Long): IsoDate {
            val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
            cal.timeInMillis = millis
            return IsoDate(
                year = cal.get(Calendar.YEAR),
                month = cal.get(Calendar.MONTH) + 1,
                day = cal.get(Calendar.DAY_OF_MONTH)
            )
        }

        fun fromEpochDay(epochDay: Long): IsoDate {
            var z = epochDay + 719468
            val era = if (z >= 0) z / 146097 else (z - 146096) / 146097
            val doe = z - era * 146097
            val yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365
            var y = yoe + era * 400
            val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
            val mp = (5 * doy + 2) / 153
            val d = doy - (153 * mp + 2) / 5 + 1
            val m = if (mp < 10) mp + 3 else mp - 9
            if (m <= 2) y += 1
            return IsoDate(y.toInt(), m.toInt(), d.toInt())
        }

        fun parse(value: String): IsoDate? {
            val parts = value.trim().split("-")
            if (parts.size != 3) return null
            val y = parts[0].toIntOrNull() ?: return null
            val m = parts[1].toIntOrNull() ?: return null
            val d = parts[2].toIntOrNull() ?: return null
            return runCatching { IsoDate(y, m, d) }.getOrNull()
        }

        fun isLeapYear(year: Int): Boolean =
            (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)

        fun daysInMonth(year: Int, month: Int): Int = when (month) {
            1, 3, 5, 7, 8, 10, 12 -> 31
            4, 6, 9, 11 -> 30
            2 -> if (isLeapYear(year)) 29 else 28
            else -> 30
        }

        fun monthName(month: Int): String = when (month) {
            1 -> "January"; 2 -> "February"; 3 -> "March"; 4 -> "April"
            5 -> "May"; 6 -> "June"; 7 -> "July"; 8 -> "August"
            9 -> "September"; 10 -> "October"; 11 -> "November"; 12 -> "December"
            else -> ""
        }

        fun monthShortName(month: Int): String = monthName(month).take(3)

        fun dayOfWeekName(isoDow: Int): String = when (isoDow) {
            1 -> "Monday"; 2 -> "Tuesday"; 3 -> "Wednesday"; 4 -> "Thursday"
            5 -> "Friday"; 6 -> "Saturday"; 7 -> "Sunday"
            else -> ""
        }
    }
}
