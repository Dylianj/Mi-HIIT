package com.example.service

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import com.example.data.local.AudioPreferencesRepository
import com.example.data.model.AudioPreferences
import com.example.data.model.TtsVoiceOption
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Locale

enum class CueType {
    WORK_START,
    REST_START,
    ACTIVE_RECOVERY_START,
    WARMUP_START,
    COOLDOWN_START,
    COUNTDOWN_TICK,
    HARDWARE_SWAP,
    WORKOUT_COMPLETED
}

/**
 * Motor de audio y hápticos offline-first.
 * Nota arquitectónica: preparado para incorporar en futuras iteraciones un proveedor
 * opcional de clips pregrabados en `res/raw/` antes de recurrir a síntesis TTS.
 */
class AudioHapticEngine(
    context: Context,
    private val preferencesRepository: AudioPreferencesRepository
) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    private var toneGenerator: ToneGenerator? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var cachedVoices: List<Voice> = emptyList()
    private var focusRequest: AudioFocusRequest? = null

    private val _preferences = MutableStateFlow(AudioPreferences())
    val preferences: StateFlow<AudioPreferences> = _preferences.asStateFlow()

    private val _availableSpanishVoices = MutableStateFlow<List<TtsVoiceOption>>(emptyList())
    val availableSpanishVoices: StateFlow<List<TtsVoiceOption>> = _availableSpanishVoices.asStateFlow()

    private val _suggestGoogleVoiceUpdate = MutableStateFlow(false)
    val suggestGoogleVoiceUpdate: StateFlow<Boolean> = _suggestGoogleVoiceUpdate.asStateFlow()

    private val _audioFocusLost = MutableStateFlow(false)
    val audioFocusLost: StateFlow<Boolean> = _audioFocusLost.asStateFlow()

    private val _audioWarning = MutableStateFlow<String?>(null)
    val audioWarning: StateFlow<String?> = _audioWarning.asStateFlow()

    private val focusChangeListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                _audioFocusLost.value = true
                tts?.stop()
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                _audioFocusLost.value = false
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                _audioFocusLost.value = false
            }
        }
    }

    init {
        initToneGenerator()
        scope.launch {
            val loaded = preferencesRepository.preferencesFlow.first()
            _preferences.value = loaded
            applyTtsSettings(loaded)
        }
        initTtsPreferringGoogle()
    }

    private fun initToneGenerator() {
        try {
            toneGenerator = ToneGenerator(AudioManager.STREAM_MUSIC, 86)
        } catch (rt: RuntimeException) {
            _audioWarning.value = "Beeps no disponibles en este dispositivo (${rt.localizedMessage ?: "ToneGenerator"})."
        }
    }

    private fun initTtsPreferringGoogle() {
        try {
            tts = TextToSpeech(appContext, { status ->
                if (status == TextToSpeech.SUCCESS) {
                    onTtsEngineReady()
                } else {
                    tts?.shutdown()
                    tts = null
                    initFallbackTts()
                }
            }, GOOGLE_TTS_PACKAGE)
        } catch (se: SecurityException) {
            initFallbackTts()
        } catch (rt: RuntimeException) {
            initFallbackTts()
        }
    }

    private fun initFallbackTts() {
        try {
            tts = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    onTtsEngineReady()
                } else {
                    ttsReady = false
                    _suggestGoogleVoiceUpdate.value = true
                    _audioWarning.value = "Motor TTS no inicializado (código $status)."
                }
            }
        } catch (se: SecurityException) {
            ttsReady = false
            _suggestGoogleVoiceUpdate.value = true
            _audioWarning.value = "Permiso denegado para motor TTS."
        }
    }

    private fun onTtsEngineReady() {
        val engine = tts ?: return
        discoverSpanishVoices(engine)
        val esResult = engine.setLanguage(Locale.forLanguageTag("es-ES"))
        if (esResult == TextToSpeech.LANG_MISSING_DATA || esResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            val fallback = engine.setLanguage(Locale.getDefault())
            ttsReady = fallback != TextToSpeech.LANG_MISSING_DATA &&
                fallback != TextToSpeech.LANG_NOT_SUPPORTED
            _suggestGoogleVoiceUpdate.value = true
            if (!ttsReady) {
                _audioWarning.value = "Este dispositivo no tiene voces en español instaladas; se usarán solo beeps y vibración."
            }
        } else {
            ttsReady = true
        }
        applyTtsSettings(_preferences.value)
    }

    private fun discoverSpanishVoices(engine: TextToSpeech) {
        try {
            val spanish = engine.voices
                ?.filter { it.locale?.language.equals("es", ignoreCase = true) }
                ?.sortedWith(
                    compareByDescending<Voice> { it.quality }
                        .thenBy { it.isNetworkConnectionRequired }
                        .thenBy { it.name }
                )
                .orEmpty()

            cachedVoices = spanish
            _availableSpanishVoices.value = spanish.mapIndexed { idx, voice ->
                val locale = voice.locale
                val country = locale.displayCountry.takeIf { it.isNotBlank() } ?: locale.country.ifBlank { "ES" }
                val qualityLabel = when {
                    voice.quality >= Voice.QUALITY_HIGH -> "Alta"
                    voice.quality >= Voice.QUALITY_NORMAL -> "Normal"
                    else -> "Básica"
                }
                TtsVoiceOption(
                    name = voice.name,
                    displayLabel = "Español ($country) · Voz ${idx + 1}",
                    localeTag = locale.toLanguageTag(),
                    qualityLabel = qualityLabel,
                    isHighQuality = voice.quality >= Voice.QUALITY_HIGH,
                    isOffline = !voice.isNetworkConnectionRequired
                )
            }
            val hasOfflineHighQuality = spanish.any {
                it.quality >= Voice.QUALITY_HIGH && !it.isNetworkConnectionRequired
            }
            _suggestGoogleVoiceUpdate.value = spanish.isEmpty() || !hasOfflineHighQuality
        } catch (rt: RuntimeException) {
            cachedVoices = emptyList()
            _availableSpanishVoices.value = emptyList()
            _suggestGoogleVoiceUpdate.value = true
            _audioWarning.value = "No se pudo consultar la lista de voces TTS del sistema."
        }
    }

    private fun applyTtsSettings(prefs: AudioPreferences) {
        val engine = tts ?: return
        if (!ttsReady) return
        val rate = prefs.ttsSpeechRate.coerceIn(0.8f, 1.3f)
        try {
            engine.setSpeechRate(rate)
            engine.setPitch(DEFAULT_TTS_PITCH)
            val targetName = prefs.ttsVoiceName
            val selected = if (!targetName.isNullOrBlank()) {
                cachedVoices.firstOrNull { it.name == targetName }
            } else {
                cachedVoices.firstOrNull()
            }
            if (selected != null) {
                engine.voice = selected
            }
        } catch (rt: RuntimeException) {
            _audioWarning.value = "No se pudo aplicar la voz seleccionada (${rt.localizedMessage ?: "TTS"})."
        }
    }

    fun updatePreferences(updated: AudioPreferences) {
        val sanitized = updated.copy(ttsSpeechRate = updated.ttsSpeechRate.coerceIn(0.8f, 1.3f))
        _preferences.value = sanitized
        applyTtsSettings(sanitized)
        if (!sanitized.ttsEnabled) {
            tts?.stop()
        }
        scope.launch {
            preferencesRepository.save(sanitized)
        }
    }

    fun speakTestSample() {
        val prefs = _preferences.value
        if (!ttsReady) {
            _audioWarning.value = "No hay voz en español lista para probar en este dispositivo."
            return
        }
        val normalized = TtsTextNormalizer.normalize("Siguiente ejercicio: Plancha, 30s")
        applyTtsSettings(prefs)
        if (requestAudioFocusForCue(forceForTest = true)) {
            tts?.speak(normalized, TextToSpeech.QUEUE_FLUSH, null, "pulso_test_${System.nanoTime()}")
        }
    }

    fun clearWarning() {
        _audioWarning.value = null
    }

    fun requestAudioFocusForCue(forceForTest: Boolean = false): Boolean {
        val prefs = _preferences.value
        if (!forceForTest && !prefs.beepsEnabled && !prefs.ttsEnabled) return false

        val granted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val attributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(attributes)
                .setOnAudioFocusChangeListener(focusChangeListener)
                .build()
            focusRequest = req
            audioManager.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        } else {
            @Suppress("DEPRECATION")
            audioManager.requestAudioFocus(
                focusChangeListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
            ) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        }
        _audioFocusLost.value = !granted
        return granted
    }

    fun abandonAudioFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
            focusRequest = null
        } else {
            @Suppress("DEPRECATION")
            audioManager.abandonAudioFocus(focusChangeListener)
        }
    }

    fun playCue(cue: CueType, spokenText: String? = null) {
        val prefs = _preferences.value
        if (prefs.hapticsEnabled) {
            triggerHaptic(cue)
        }

        val normalizedSpeech = spokenText?.let { TtsTextNormalizer.normalize(it) }.orEmpty()
        val canPlayAudio = (prefs.beepsEnabled || (prefs.ttsEnabled && normalizedSpeech.isNotBlank())) &&
            requestAudioFocusForCue()

        if (!canPlayAudio) return

        if (prefs.beepsEnabled) {
            playBeep(cue)
        }
        if (prefs.ttsEnabled && ttsReady && normalizedSpeech.isNotBlank()) {
            tts?.speak(normalizedSpeech, TextToSpeech.QUEUE_FLUSH, null, "pulso_${cue.name}_${System.nanoTime()}")
        }
    }

    private fun playBeep(cue: CueType) {
        val tg = toneGenerator ?: return
        val (tone, durationMs) = when (cue) {
            CueType.WORK_START -> ToneGenerator.TONE_PROP_BEEP2 to 260
            CueType.REST_START -> ToneGenerator.TONE_PROP_ACK to 190
            CueType.ACTIVE_RECOVERY_START -> ToneGenerator.TONE_PROP_BEEP to 170
            CueType.WARMUP_START -> ToneGenerator.TONE_PROP_BEEP to 150
            CueType.COOLDOWN_START -> ToneGenerator.TONE_SUP_PIP to 220
            CueType.COUNTDOWN_TICK -> ToneGenerator.TONE_CDMA_PIP to 110
            CueType.HARDWARE_SWAP -> ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD to 420
            CueType.WORKOUT_COMPLETED -> ToneGenerator.TONE_PROP_BEEP2 to 500
        }
        try {
            tg.startTone(tone, durationMs)
        } catch (rt: RuntimeException) {
            _audioWarning.value = "Error reproduciendo tono: ${rt.localizedMessage ?: "ToneGenerator"}"
        }
    }

    private fun triggerHaptic(cue: CueType) {
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = when (cue) {
                    CueType.COUNTDOWN_TICK -> VibrationEffect.createOneShot(45L, VibrationEffect.DEFAULT_AMPLITUDE)
                    CueType.WORK_START -> VibrationEffect.createWaveform(longArrayOf(0, 120, 60, 140), -1)
                    CueType.HARDWARE_SWAP -> VibrationEffect.createWaveform(longArrayOf(0, 220, 100, 220, 100, 260), -1)
                    CueType.WORKOUT_COMPLETED -> VibrationEffect.createWaveform(longArrayOf(0, 180, 90, 240), -1)
                    else -> VibrationEffect.createOneShot(110L, VibrationEffect.DEFAULT_AMPLITUDE)
                }
                vib.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(if (cue == CueType.COUNTDOWN_TICK) 45L else 140L)
            }
        } catch (se: SecurityException) {
            _audioWarning.value = "Vibración bloqueada por el sistema."
        }
    }

    fun release() {
        abandonAudioFocus()
        tts?.stop()
        tts?.shutdown()
        tts = null
        toneGenerator?.release()
        toneGenerator = null
        scope.cancel()
    }

    companion object {
        const val GOOGLE_TTS_PACKAGE = "com.google.android.tts"
        const val DEFAULT_TTS_PITCH = 1.0f
    }
}
