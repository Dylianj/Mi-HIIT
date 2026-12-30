package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AudioPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.audioPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "pulso_audio_preferences"
)

class AudioPreferencesRepository(private val context: Context) {

    private object Keys {
        val BEEPS_ENABLED = booleanPreferencesKey("beeps_enabled")
        val TTS_ENABLED = booleanPreferencesKey("tts_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val TTS_VOICE_NAME = stringPreferencesKey("tts_voice_name")
        val TTS_SPEECH_RATE = floatPreferencesKey("tts_speech_rate")
    }

    val preferencesFlow: Flow<AudioPreferences> = context.audioPrefsDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            AudioPreferences(
                beepsEnabled = prefs[Keys.BEEPS_ENABLED] ?: true,
                ttsEnabled = prefs[Keys.TTS_ENABLED] ?: true,
                hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
                ttsVoiceName = prefs[Keys.TTS_VOICE_NAME]?.takeIf { it.isNotBlank() },
                ttsSpeechRate = (prefs[Keys.TTS_SPEECH_RATE] ?: 0.95f).coerceIn(0.8f, 1.3f)
            )
        }

    suspend fun save(preferences: AudioPreferences) {
        context.audioPrefsDataStore.edit { prefs ->
            prefs[Keys.BEEPS_ENABLED] = preferences.beepsEnabled
            prefs[Keys.TTS_ENABLED] = preferences.ttsEnabled
            prefs[Keys.HAPTICS_ENABLED] = preferences.hapticsEnabled
            val voice = preferences.ttsVoiceName
            if (voice.isNullOrBlank()) {
                prefs.remove(Keys.TTS_VOICE_NAME)
            } else {
                prefs[Keys.TTS_VOICE_NAME] = voice
            }
            prefs[Keys.TTS_SPEECH_RATE] = preferences.ttsSpeechRate.coerceIn(0.8f, 1.3f)
        }
    }
}
