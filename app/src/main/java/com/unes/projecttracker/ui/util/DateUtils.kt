package com.unes.projecttracker.ui.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object DateUtils {
    private const val MILLIS_PER_DAY = 86_400_000L

    fun todayEpochDay(
        nowMillis: Long = System.currentTimeMillis(),
        zone: TimeZone = TimeZone.getDefault()
    ): Long {
        return Math.floorDiv(nowMillis + zone.getOffset(nowMillis), MILLIS_PER_DAY)
    }

    fun getCurrentEpochDay(): Long {
        return todayEpochDay()
    }

    fun epochDayToMillis(epochDay: Long): Long {
        return epochDay * MILLIS_PER_DAY
    }

    fun millisToEpochDay(millis: Long): Long {
        return Math.floorDiv(millis, MILLIS_PER_DAY)
    }

    fun formatDate(epochDay: Long, locale: Locale = Locale.getDefault()): String {
        val todayEpochDay = todayEpochDay()
        when (epochDay) {
            todayEpochDay -> return "Today"
            todayEpochDay - 1 -> return "Yesterday"
        }

        val millis = epochDayToMillis(epochDay)
        val sdf = SimpleDateFormat("MMM dd, yyyy", locale).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return sdf.format(Date(millis))
    }
}
