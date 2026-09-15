package com.example.domain

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

enum class VoicePreset(
    val id: String,
    val title: String,
    val description: String,
    val pitch: Float,
    val speechRate: Float,
    val isFemaleVoicePreferred: Boolean
) {
    SWEET_GIRLY(
        id = "SWEET_GIRLY",
        title = "Sweet & Energetic Girl",
        description = "Sweet, youthful, bubbly & enthusiastic (Mk-85 AI)",
        pitch = 1.25f,
        speechRate = 1.15f,
        isFemaleVoicePreferred = true
    ),
    AI_PRODIGY(
        id = "AI_PRODIGY",
        title = "Youthful AI Prodigy",
        description = "Playful, bright, razor-sharp & fast-talking prodigy",
        pitch = 1.34f,
        speechRate = 1.20f,
        isFemaleVoicePreferred = true
    ),
    WARM_COMPANION(
        id = "WARM_COMPANION",
        title = "Warm & Sweet Companion",
        description = "Gentle, melodious, sweet & caring tone",
        pitch = 1.15f,
        speechRate = 1.05f,
        isFemaleVoicePreferred = true
    ),
    CLASSIC_BUTLER(
        id = "CLASSIC_BUTLER",
        title = "Classic Tech Butler",
        description = "Deep, stoic British butler cadence",
        pitch = 0.92f,
        speechRate = 1.02f,
        isFemaleVoicePreferred = false
    )
}

data class VoiceOption(
    val name: String,
    val displayName: String,
    val isFemale: Boolean,
    val locale: String
)

class JarvisVoiceEngine(private val context: Context) : TextToSpeech.OnInitListener {

    private val prefs: SharedPreferences = context.getSharedPreferences("jarvis_voice_prefs", Context.MODE_PRIVATE)

    private var tts: TextToSpeech? = null
    private var isTtsReady = false

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _speechRms = MutableStateFlow(0f)
    val speechRms: StateFlow<Float> = _speechRms.asStateFlow()
    val audioVolumeLevel: StateFlow<Float> get() = _speechRms.asStateFlow()

    private val _currentPreset = MutableStateFlow(
        VoicePreset.values().firstOrNull { it.id == prefs.getString("preset_id", VoicePreset.SWEET_GIRLY.id) }
            ?: VoicePreset.SWEET_GIRLY
    )
    val currentPreset: StateFlow<VoicePreset> = _currentPreset.asStateFlow()

    private val _pitch = MutableStateFlow(prefs.getFloat("voice_pitch", VoicePreset.SWEET_GIRLY.pitch))
    val pitch: StateFlow<Float> = _pitch.asStateFlow()

    private val _speechRate = MutableStateFlow(prefs.getFloat("voice_rate", VoicePreset.SWEET_GIRLY.speechRate))
    val speechRate: StateFlow<Float> = _speechRate.asStateFlow()

    private val _availableVoices = MutableStateFlow<List<VoiceOption>>(emptyList())
    val availableVoices: StateFlow<List<VoiceOption>> = _availableVoices.asStateFlow()

    private val _selectedVoiceName = MutableStateFlow<String?>(prefs.getString("selected_voice_name", null))
    val selectedVoiceName: StateFlow<String?> = _selectedVoiceName.asStateFlow()

    private var speechRecognizer: SpeechRecognizer? = null

    init {
        tts = TextToSpeech(context.applicationContext, this)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val defaultLocale = Locale.US
            tts?.setLanguage(defaultLocale)

            discoverAndApplyBestVoice()

            tts?.setPitch(_pitch.value)
            tts?.setSpeechRate(_speechRate.value)

            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    _isSpeaking.value = true
                }

                override fun onDone(utteranceId: String?) {
                    _isSpeaking.value = false
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    _isSpeaking.value = false
                }
            })
            isTtsReady = true
        } else {
            Log.e("JarvisVoice", "TTS initialization failed with code $status.")
        }
    }

    private fun discoverAndApplyBestVoice() {
        try {
            val voices = tts?.voices?.toList().orEmpty()
            val parsedOptions = voices.map { v ->
                val nameLower = v.name.lowercase(Locale.US)
                val isFemale = nameLower.contains("female") ||
                        nameLower.contains("#female") ||
                        nameLower.contains("woman") ||
                        nameLower.contains("girl") ||
                        nameLower.contains("sfg") ||
                        nameLower.contains("tpf") ||
                        v.features?.any { it.lowercase(Locale.US).contains("female") } == true
                VoiceOption(
                    name = v.name,
                    displayName = "${v.locale.displayLanguage} (${if (isFemale) "Sweet Female" else "Voice"})",
                    isFemale = isFemale,
                    locale = v.locale.toLanguageTag()
                )
            }
            _availableVoices.value = parsedOptions

            val savedVoiceName = _selectedVoiceName.value
            if (!savedVoiceName.isNullOrBlank()) {
                val matched = voices.firstOrNull { it.name == savedVoiceName }
                if (matched != null) {
                    tts?.voice = matched
                    return
                }
            }

            // Auto-select sweet female voice if preferred
            if (_currentPreset.value.isFemaleVoicePreferred) {
                val femaleVoice = voices.firstOrNull { v ->
                    val n = v.name.lowercase(Locale.US)
                    (n.contains("female") || n.contains("#female") || n.contains("sfg") || n.contains("tpf")) &&
                            v.locale.language.equals("en", ignoreCase = true)
                } ?: voices.firstOrNull { v ->
                    v.name.lowercase(Locale.US).contains("female")
                }

                if (femaleVoice != null) {
                    tts?.voice = femaleVoice
                    _selectedVoiceName.value = femaleVoice.name
                    prefs.edit().putString("selected_voice_name", femaleVoice.name).apply()
                }
            }
        } catch (e: Exception) {
            Log.w("JarvisVoice", "Voice discovery exception: ${e.message}")
        }
    }

    fun applyPreset(preset: VoicePreset) {
        _currentPreset.value = preset
        _pitch.value = preset.pitch
        _speechRate.value = preset.speechRate

        tts?.setPitch(preset.pitch)
        tts?.setSpeechRate(preset.speechRate)

        if (preset.isFemaleVoicePreferred) {
            val femaleVoice = tts?.voices?.firstOrNull { v ->
                val n = v.name.lowercase(Locale.US)
                n.contains("female") || n.contains("#female") || n.contains("sfg") || n.contains("tpf")
            }
            if (femaleVoice != null) {
                tts?.voice = femaleVoice
                _selectedVoiceName.value = femaleVoice.name
            }
        } else {
            // Classic butler prefers UK English or deeper voice
            val ukVoice = tts?.voices?.firstOrNull { it.locale.country.equals("GB", ignoreCase = true) }
            if (ukVoice != null) {
                tts?.voice = ukVoice
                _selectedVoiceName.value = ukVoice.name
            }
        }

        prefs.edit()
            .putString("preset_id", preset.id)
            .putFloat("voice_pitch", preset.pitch)
            .putFloat("voice_rate", preset.speechRate)
            .putString("selected_voice_name", _selectedVoiceName.value)
            .apply()
    }

    fun setPitch(pitchValue: Float) {
        val clamped = pitchValue.coerceIn(0.7f, 1.8f)
        _pitch.value = clamped
        tts?.setPitch(clamped)
        prefs.edit().putFloat("voice_pitch", clamped).apply()
    }

    fun setSpeechRate(rateValue: Float) {
        val clamped = rateValue.coerceIn(0.7f, 1.8f)
        _speechRate.value = clamped
        tts?.setSpeechRate(clamped)
        prefs.edit().putFloat("voice_rate", clamped).apply()
    }

    fun selectVoiceByName(voiceName: String) {
        val target = tts?.voices?.firstOrNull { it.name == voiceName }
        if (target != null) {
            tts?.voice = target
            _selectedVoiceName.value = voiceName
            prefs.edit().putString("selected_voice_name", voiceName).apply()
        }
    }

    fun testVoice(bossTitle: String = "Boss") {
        val greetings = listOf(
            "Hey $bossTitle! Voice calibrated and sounding super sweet! All systems are online and running at full power! What's our next move? 💖",
            "Right here with you, $bossTitle! Energetic, powerful, and ready to roll! Let's conquer the day together! ✨",
            "Acoustic frequency tuned to absolute perfection! How do I sound, $bossTitle? Let's take down some goals! 🚀"
        )
        speak(greetings.random())
    }

    fun speak(text: String, onDone: (() -> Unit)? = null) {
        if (!isTtsReady || text.isBlank()) return
        // Strip out machine action tags so voice output remains natural, expressive and clean
        val cleanText = text.replace(Regex("\\[ACTION:[^\\]]+\\]"), "").trim()
        if (cleanText.isBlank()) return
        val utteranceId = "JARVIS_${System.currentTimeMillis()}"
        tts?.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
    }

    fun stopSpeaking() {
        tts?.stop()
        _isSpeaking.value = false
    }

    fun startListening(
        onResult: (String) -> Unit,
        onError: (String) -> Unit = {}
    ) {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onError("Speech recognition hardware not available.")
            return
        }

        stopSpeaking()

        speechRecognizer?.destroy()
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _isListening.value = true
                }

                override fun onBeginningOfSpeech() {}

                override fun onRmsChanged(rmsdB: Float) {
                    _speechRms.value = rmsdB.coerceIn(0f, 10f) / 10f
                }

                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    _isListening.value = false
                }

                override fun onError(error: Int) {
                    _isListening.value = false
                    val msg = when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH -> "No command detected."
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Listening timeout."
                        SpeechRecognizer.ERROR_AUDIO -> "Audio recording error."
                        else -> "Speech recognition paused."
                    }
                    onError(msg)
                }

                override fun onResults(results: Bundle?) {
                    _isListening.value = false
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val text = matches?.firstOrNull() ?: ""
                    if (text.isNotBlank()) {
                        onResult(text)
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }

        try {
            speechRecognizer?.startListening(intent)
        } catch (e: Exception) {
            _isListening.value = false
            onError("Unable to engage microphone listener.")
        }
    }

    fun stopListening() {
        speechRecognizer?.stopListening()
        _isListening.value = false
    }

    fun destroy() {
        tts?.stop()
        tts?.shutdown()
        speechRecognizer?.destroy()
    }
}

