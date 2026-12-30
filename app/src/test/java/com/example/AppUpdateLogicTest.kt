package com.example

import com.example.service.AppUpdateLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateLogicTest {

    @Test
    fun semVer_comparesNumericSegmentsNotLexicographically() {
        assertTrue(AppUpdateLogic.isNewerVersion("1.2.0", "1.10.0"))
        assertTrue(AppUpdateLogic.isNewerVersion("1.2.0", "v1.10.0"))
        assertFalse(AppUpdateLogic.isNewerVersion("1.10.0", "1.2.0"))
        assertFalse(AppUpdateLogic.isNewerVersion("1.2.0", "v1.2.0"))
        assertTrue(AppUpdateLogic.isNewerVersion("1.2.3", "2.0.0"))
        assertTrue(AppUpdateLogic.isNewerVersion("1.0", "1.0.1"))
        assertNull(AppUpdateLogic.parseSemVer("not-a-version"))
    }

    @Test
    fun shouldPromptForUpdate_respectsSevenDaySnooze() {
        val now = 1_700_000_000_000L
        val snoozeUntil = AppUpdateLogic.computeSnoozeUntil(now)
        assertEquals(now + 7L * 24L * 60L * 60L * 1000L, snoozeUntil)

        // Inside snooze window -> do not prompt
        assertFalse(
            AppUpdateLogic.shouldPromptForUpdate(
                currentVersion = "1.0.0",
                latestTag = "v1.1.0",
                snoozeUntilEpochMs = snoozeUntil,
                ignoredVersionTag = null,
                nowEpochMs = now + 6L * 24L * 60L * 60L * 1000L
            )
        )

        // After snooze expires -> prompt again
        assertTrue(
            AppUpdateLogic.shouldPromptForUpdate(
                currentVersion = "1.0.0",
                latestTag = "v1.1.0",
                snoozeUntilEpochMs = snoozeUntil,
                ignoredVersionTag = null,
                nowEpochMs = snoozeUntil + 1_000L
            )
        )
    }

    @Test
    fun shouldPromptForUpdate_respectsIgnoredVersionTagAndRealertsOnNewerRelease() {
        val now = 1_700_000_000_000L

        assertFalse(
            AppUpdateLogic.shouldPromptForUpdate(
                currentVersion = "1.0.0",
                latestTag = "v1.2.0",
                snoozeUntilEpochMs = 0L,
                ignoredVersionTag = "1.2.0",
                nowEpochMs = now
            )
        )

        assertTrue(
            AppUpdateLogic.shouldPromptForUpdate(
                currentVersion = "1.0.0",
                latestTag = "v1.3.0",
                snoozeUntilEpochMs = 0L,
                ignoredVersionTag = "v1.2.0",
                nowEpochMs = now
            )
        )
    }
}
