package com.example

import com.example.ui.util.formatDurationCompact
import com.example.ui.util.formatSessionDate
import com.example.ui.util.formatSessionTime
import com.example.ui.util.localDayKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.util.Locale
import java.util.TimeZone

class TimeFormatTest {

    @Test
    fun formatDurationCompact_handlesSecondsUnderMinuteWithoutMinSuffix() {
        assertEquals("0 s", formatDurationCompact(0))
        assertEquals("13 s", formatDurationCompact(13))
        assertEquals("59 s", formatDurationCompact(59))
    }

    @Test
    fun formatDurationCompact_handlesMinutesCorrectly() {
        assertEquals("1 min", formatDurationCompact(60))
        assertEquals("1:05 min", formatDurationCompact(65))
        assertEquals("30 min", formatDurationCompact(1800))
    }

    @Test
    fun formatSessionTime_respectsExplicitTimeZoneDifference() {
        // 2026-03-15T02:30:00Z
        val epochUtc = 1773541800000L
        val utc = TimeZone.getTimeZone("UTC")
        val guayaquil = TimeZone.getTimeZone("America/Guayaquil") // UTC-5

        assertEquals("02:30", formatSessionTime(epochUtc, utc, Locale.US))
        assertEquals("21:30", formatSessionTime(epochUtc, guayaquil, Locale.US))
    }

    @Test
    fun localDayKey_changesAcrossTimezoneMidnightBoundary() {
        // 2026-03-15T02:30:00Z is Mar 15 in UTC, Mar 14 in America/Guayaquil
        val epochUtc = 1773541800000L
        val utc = TimeZone.getTimeZone("UTC")
        val guayaquil = TimeZone.getTimeZone("America/Guayaquil")

        assertNotEquals(localDayKey(epochUtc, utc), localDayKey(epochUtc, guayaquil))
        val formattedUtc = formatSessionDate(epochUtc, utc, Locale.US)
        val formattedGye = formatSessionDate(epochUtc, guayaquil, Locale.US)
        assertNotEquals(formattedUtc, formattedGye)
    }
}
