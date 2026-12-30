package com.example

import com.example.service.TtsTextNormalizer
import org.junit.Assert.assertEquals
import org.junit.Test

class TtsTextNormalizerTest {

    @Test
    fun expandsSingularAndPluralSeconds() {
        assertEquals("1 segundo", TtsTextNormalizer.normalize("1s"))
        assertEquals("30 segundos", TtsTextNormalizer.normalize("30s"))
        assertEquals("Siguiente ejercicio: Plancha, 30 segundos", TtsTextNormalizer.normalize("Siguiente ejercicio: Plancha, 30s"))
    }

    @Test
    fun expandsSingularAndPluralMinutes() {
        assertEquals("1 minuto", TtsTextNormalizer.normalize("1m"))
        assertEquals("1 minuto", TtsTextNormalizer.normalize("1 min"))
        assertEquals("5 minutos", TtsTextNormalizer.normalize("5m"))
        assertEquals("10 minutos", TtsTextNormalizer.normalize("10 min"))
    }

    @Test
    fun expandsRepsAndSlashesBetweenDurations() {
        assertEquals("12 repeticiones", TtsTextNormalizer.normalize("12 reps"))
        assertEquals("35 segundos y 25 segundos", TtsTextNormalizer.normalize("35s/25s"))
        assertEquals("2 minutos y 30 segundos", TtsTextNormalizer.normalize("2 min / 30 s"))
    }

    @Test
    fun handlesMixedPhraseAndBlankInput() {
        assertEquals(
            "Ronda 1: 4 repeticiones, descanso 60 segundos",
            TtsTextNormalizer.normalize("Ronda 1: 4 reps, descanso 60s")
        )
        assertEquals("", TtsTextNormalizer.normalize("   "))
    }
}
