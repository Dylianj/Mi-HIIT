package com.example.service

object AppUpdateLogic {

    const val SNOOZE_DURATION_MS: Long = 7L * 24L * 60L * 60L * 1000L

    data class SemVer(
        val major: Int,
        val minor: Int,
        val patch: Int
    ) : Comparable<SemVer> {
        override fun compareTo(other: SemVer): Int {
            if (major != other.major) return major.compareTo(other.major)
            if (minor != other.minor) return minor.compareTo(other.minor)
            return patch.compareTo(other.patch)
        }
    }

    fun normalizeTag(rawTag: String): String =
        rawTag.trim().removePrefix("v").removePrefix("V")

    fun parseSemVer(rawTag: String): SemVer? {
        val cleaned = normalizeTag(rawTag)
            .substringBefore('-')
            .substringBefore('+')
            .trim()
        if (cleaned.isEmpty()) return null
        val parts = cleaned.split('.')
        val major = parts.getOrNull(0)?.toIntOrNull() ?: return null
        val minor = parts.getOrNull(1)?.toIntOrNull() ?: 0
        val patch = parts.getOrNull(2)?.toIntOrNull() ?: 0
        if (major < 0 || minor < 0 || patch < 0) return null
        return SemVer(major, minor, patch)
    }

    fun isNewerVersion(currentVersion: String, latestTag: String): Boolean {
        val current = parseSemVer(currentVersion) ?: return false
        val latest = parseSemVer(latestTag) ?: return false
        return latest > current
    }

    fun computeSnoozeUntil(nowEpochMs: Long): Long = nowEpochMs + SNOOZE_DURATION_MS

    fun shouldPromptForUpdate(
        currentVersion: String,
        latestTag: String,
        snoozeUntilEpochMs: Long,
        ignoredVersionTag: String?,
        nowEpochMs: Long
    ): Boolean {
        if (!isNewerVersion(currentVersion, latestTag)) return false
        if (nowEpochMs < snoozeUntilEpochMs) return false
        if (!ignoredVersionTag.isNullOrBlank() &&
            normalizeTag(ignoredVersionTag) == normalizeTag(latestTag)
        ) {
            return false
        }
        return true
    }
}
