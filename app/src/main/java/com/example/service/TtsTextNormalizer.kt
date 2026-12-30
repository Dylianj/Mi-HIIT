package com.example.service

object TtsTextNormalizer {

    private val slashBetweenTimes = Regex("""(?i)(\d+\s*(?:s|seg|m|min)\b)\s*/\s*(\d+\s*(?:s|seg|m|min)\b)""")
    private val secondsRegex = Regex("""(?i)\b(\d+)\s*s\b""")
    private val minutesRegex = Regex("""(?i)\b(\d+)\s*(?:m|min)\b""")
    private val repsRegex = Regex("""(?i)\breps\b""")
    private val singleRepRegex = Regex("""(?i)\brep\b""")
    private val multipleSpacesRegex = Regex("""\s{2,}""")

    fun normalize(raw: String): String {
        if (raw.isBlank()) return ""

        var text = raw.trim()

        // First expand "/" when separating time durations (e.g. "35s/25s" -> "35s y 25s")
        var previous: String
        do {
            previous = text
            text = slashBetweenTimes.replace(text) { match ->
                "${match.groupValues[1]} y ${match.groupValues[2]}"
            }
        } while (text != previous)

        // Expand seconds
        text = secondsRegex.replace(text) { match ->
            val value = match.groupValues[1]
            if (value == "1") "1 segundo" else "$value segundos"
        }

        // Expand minutes
        text = minutesRegex.replace(text) { match ->
            val value = match.groupValues[1]
            if (value == "1") "1 minuto" else "$value minutos"
        }

        // Expand repetitions
        text = repsRegex.replace(text, "repeticiones")
        text = singleRepRegex.replace(text, "repetición")

        return multipleSpacesRegex.replace(text, " ").trim()
    }
}
