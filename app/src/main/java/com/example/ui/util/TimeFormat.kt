package com.example.ui.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

fun formatMmSs(totalSec: Int): String {
    val safe = totalSec.coerceAtLeast(0)
    val minutes = safe / 60
    val seconds = safe % 60
    return "%02d:%02d".format(minutes, seconds)
}

fun formatDurationCompact(totalSec: Int): String {
    val safe = totalSec.coerceAtLeast(0)
    val minutes = safe / 60
    val seconds = safe % 60
    return when {
        safe < 60 -> "$safe s"
        seconds == 0 -> "$minutes min"
        else -> "%d:%02d min".format(minutes, seconds)
    }
}

fun formatSessionDate(
    timestampMs: Long,
    timeZone: TimeZone = TimeZone.getDefault(),
    locale: Locale = Locale.getDefault()
): String {
    val formatter = SimpleDateFormat("EEE d MMM · HH:mm", locale).apply {
        this.timeZone = timeZone
    }
    return formatter.format(Date(timestampMs)).replaceFirstChar { it.uppercase(locale) }
}

fun formatSessionTime(
    timestampMs: Long,
    timeZone: TimeZone = TimeZone.getDefault(),
    locale: Locale = Locale.getDefault()
): String {
    val formatter = SimpleDateFormat("HH:mm", locale).apply {
        this.timeZone = timeZone
    }
    return formatter.format(Date(timestampMs))
}

fun localDayKey(
    timestampMs: Long,
    timeZone: TimeZone = TimeZone.getDefault()
): String {
    val cal = Calendar.getInstance(timeZone).apply {
        timeInMillis = timestampMs
    }
    return "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.DAY_OF_YEAR)}"
}
