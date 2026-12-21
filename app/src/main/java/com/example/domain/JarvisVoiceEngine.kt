package com.example.domain

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.os.Handler
import android.os.Looper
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

enum class AppLanguage(
    val id: String,
    val displayName: String,
    val shortBadge: String,
    val sttLocaleTag: String,
    val ttsLocale: Locale
) {
    BILINGUAL(
        id = "BILINGUAL",
        displayName = "বাংলা + English (Smart Auto)",
        shortBadge = "বাং+EN",
        sttLocaleTag = "bn-BD",
        ttsLocale = Locale("bn", "BD")
    ),
    BANGLA(
        id = "BANGLA",
        displayName = "শুধু বাংলা (Bangla)",
        shortBadge = "বাংলা",
        sttLocaleTag = "bn-BD",
        ttsLocale = Locale("bn", "BD")
    ),
    ENGLISH(
        id = "ENGLISH",
        displayName = "English Only",
        shortBadge = "EN",
        sttLocaleTag = "en-US",
        ttsLocale = Locale.US
    )
}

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
        speechRate = 1.12f,
        isFemaleVoicePreferred = true
    ),
    AI_PRODIGY(
        id = "AI_PRODIGY",
        title = "Youthful AI Prodigy",
        description = "Playful, bright, razor-sharp & fast-talking prodigy",
        pitch = 1.34f,
        speechRate = 1.18f,
        isFemaleVoicePreferred = true
    ),
    WARM_COMPANION(
        id = "WARM_COMPANION",
        title = "Warm & Sweet Companion",
        description = "Gentle, melodious, sweet & caring tone",
        pitch = 1.15f,
        speechRate = 1.04f,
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
    private val mainHandler = Handler(Looper.getMainLooper())

    private var tts: TextToSpeech? = null
    private var isTtsReady = false

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _speechRms = MutableStateFlow(0f)
    val speechRms: StateFlow<Float> = _speechRms.asStateFlow()
    val audioVolumeLevel: StateFlow<Float> get() = _speechRms.asStateFlow()

    private val _partialSpeech = MutableStateFlow("")
    val partialSpeech: StateFlow<String> = _partialSpeech.asStateFlow()

    private val _appLanguage = MutableStateFlow(
        AppLanguage.values().firstOrNull { it.id == prefs.getString("app_language", AppLanguage.BILINGUAL.id) }
            ?: AppLanguage.BILINGUAL
    )
    val appLanguage: StateFlow<AppLanguage> = _appLanguage.asStateFlow()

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
    private var cachedEnglishVoice: Voice? = null
    private var cachedBanglaVoice: Voice? = null

    init {
        mainHandler.post {
            tts = TextToSpeech(context.applicationContext, this)
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.setLanguage(_appLanguage.value.ttsLocale)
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

    private fun isFemaleVoiceCandidate(v: Voice): Boolean {
        val n = v.name.lowercase(Locale.US)
        return n.contains("female") ||
            n.contains("#female") ||
            n.contains("woman") ||
            n.contains("girl") ||
            n.contains("sfg") ||
            n.contains("tpf") ||
            n.contains("bnbd") ||
            n.contains("iol") ||
            v.features?.any { it.lowercase(Locale.US).contains("female") } == true
    }

    private fun discoverAndApplyBestVoice() {
        try {
            val voices = tts?.voices?.toList().orEmpty()
            val parsedOptions = voices.map { v ->
                val isFemale = isFemaleVoiceCandidate(v)
                VoiceOption(
                    name = v.name,
                    displayName = "${v.locale.displayLanguage} (${if (isFemale) "Sweet Female" else "Voice"})",
                    isFemale = isFemale,
                    locale = v.locale.toLanguageTag()
                )
            }
            _availableVoices.value = parsedOptions

            // Cache best Bangla voice (female preferred)
            val banglaVoices = voices.filter { it.locale.language.equals("bn", ignoreCase = true) }
            cachedBanglaVoice = banglaVoices.firstOrNull {
                isFemaleVoiceCandidate(it) && it.locale.country.equals("BD", ignoreCase = true)
            } ?: banglaVoices.firstOrNull {
                isFemaleVoiceCandidate(it)
            } ?: banglaVoices.firstOrNull {
                it.locale.country.equals("BD", ignoreCase = true)
            } ?: banglaVoices.firstOrNull()

            // Cache best English voice
            val savedVoiceName = _selectedVoiceName.value
            if (!savedVoiceName.isNullOrBlank()) {
                val matched = voices.firstOrNull { it.name == savedVoiceName }
                if (matched != null) {
                    cachedEnglishVoice = matched
                    if (!matched.locale.language.equals("bn", ignoreCase = true)) {
                        // Also keep Bangla voice cached separately
                    }
                    tts?.voice = matched
                    return
                }
            }

            if (_currentPreset.value.isFemaleVoicePreferred) {
                val femaleVoice = voices.firstOrNull { v ->
                    isFemaleVoiceCandidate(v) && v.locale.language.equals("en", ignoreCase = true)
                } ?: voices.firstOrNull { v ->
                    v.name.lowercase(Locale.US).contains("female")
                }

                if (femaleVoice != null) {
                    cachedEnglishVoice = femaleVoice
                    tts?.voice = if (_appLanguage.value == AppLanguage.BANGLA && cachedBanglaVoice != null) {
                        cachedBanglaVoice
                    } else {
                        femaleVoice
                    }
                    _selectedVoiceName.value = femaleVoice.name
                    prefs.edit().putString("selected_voice_name", femaleVoice.name).apply()
                }
            }
        } catch (e: Exception) {
            Log.w("JarvisVoice", "Voice discovery exception: ${e.message}")
        }
    }

    fun setAppLanguage(language: AppLanguage) {
        _appLanguage.value = language
        prefs.edit().putString("app_language", language.id).apply()
        if (isTtsReady) {
            val targetLocale = language.ttsLocale
            tts?.setLanguage(targetLocale)
        }
    }

    fun cycleLanguage(): AppLanguage {
        val next = when (_appLanguage.value) {
            AppLanguage.BILINGUAL -> AppLanguage.BANGLA
            AppLanguage.BANGLA -> AppLanguage.ENGLISH
            AppLanguage.ENGLISH -> AppLanguage.BILINGUAL
        }
        setAppLanguage(next)
        return next
    }

    fun isBanglaPreferred(): Boolean =
        _appLanguage.value == AppLanguage.BANGLA || _appLanguage.value == AppLanguage.BILINGUAL

    fun applyPreset(preset: VoicePreset) {
        _currentPreset.value = preset
        _pitch.value = preset.pitch
        _speechRate.value = preset.speechRate

        tts?.setPitch(preset.pitch)
        tts?.setSpeechRate(preset.speechRate)

        if (preset.isFemaleVoicePreferred) {
            val femaleVoice = tts?.voices?.firstOrNull { v ->
                isFemaleVoiceCandidate(v) && v.locale.language.equals("en", ignoreCase = true)
            } ?: tts?.voices?.firstOrNull { isFemaleVoiceCandidate(it) }
            if (femaleVoice != null) {
                cachedEnglishVoice = femaleVoice
                tts?.voice = femaleVoice
                _selectedVoiceName.value = femaleVoice.name
            }
        } else {
            val ukVoice = tts?.voices?.firstOrNull { it.locale.country.equals("GB", ignoreCase = true) }
            if (ukVoice != null) {
                cachedEnglishVoice = ukVoice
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
            if (target.locale.language.equals("bn", ignoreCase = true)) {
                cachedBanglaVoice = target
            } else {
                cachedEnglishVoice = target
            }
            tts?.voice = target
            _selectedVoiceName.value = voiceName
            prefs.edit().putString("selected_voice_name", voiceName).apply()
        }
    }

    fun testVoice(bossTitle: String = "Boss") {
        val greetings = if (isBanglaPreferred()) {
            listOf(
                "হ্যালো $bossTitle! আমি জার্ভিস, আপনার মিষ্টি ও এনার্জেটিক এআই অ্যাসিস্ট্যান্ট! বাংলা ও ইংরেজি দুই ভাষাতেই আমি পুরো মোবাইল চালাতে রেডি! 💖✨",
                "আমি একেবারে তৈরি, $bossTitle! বলুন কাকে কল করবো বা কোন অ্যাপ খুলবো? ফোকাস গার্ডও চালু আছে! 🚀💖"
            )
        } else {
            listOf(
                "Hey $bossTitle! Voice calibrated and sounding super sweet! All systems are online and running at full power! What's our next move? 💖",
                "Right here with you, $bossTitle! Energetic, powerful, and ready to roll! Let's conquer the day together! ✨"
            )
        }
        speak(greetings.random())
    }

    private fun containsBengaliScript(text: String): Boolean {
        for (ch in text) {
            if (ch in '\u0980'..'\u09FF') return true
        }
        return false
    }

    fun speak(text: String, onDone: (() -> Unit)? = null) {
        if (!isTtsReady || text.isBlank()) return
        // Strip machine action tags & emojis that might confuse Bangla TTS pronunciation
        val cleanText = text
            .replace(Regex("\\[ACTION:[^\\]]+\\]"), "")
            .replace(Regex("[\\uD83C-\\uDBFF\\uDC00-\\uDFFF]+"), "")
            .trim()
        if (cleanText.isBlank()) return

        mainHandler.post {
            try {
                val hasBangla = containsBengaliScript(cleanText)
                if (hasBangla) {
                    val bnVoice = cachedBanglaVoice
                    if (bnVoice != null) {
                        tts?.voice = bnVoice
                    } else {
                        val res = tts?.setLanguage(Locale("bn", "BD"))
                        if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                            tts?.setLanguage(Locale("bn", "IN"))
                        }
                    }
                } else {
                    val enVoice = cachedEnglishVoice
                    if (enVoice != null) {
                        tts?.voice = enVoice
                    } else {
                        tts?.setLanguage(Locale.US)
                    }
                }
                tts?.setPitch(_pitch.value)
                tts?.setSpeechRate(_speechRate.value)

                val utteranceId = "JARVIS_${System.currentTimeMillis()}"
                tts?.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
            } catch (e: Exception) {
                Log.w("JarvisVoice", "Speak error: ${e.message}")
            }
        }
    }

    fun stopSpeaking() {
        mainHandler.post {
            tts?.stop()
            _isSpeaking.value = false
        }
    }

    fun startListening(
        onResult: (String) -> Unit,
        onError: (String) -> Unit = {},
        onPartial: ((String) -> Unit)? = null
    ) {
        mainHandler.post {
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                val msg = if (isBanglaPreferred()) {
                    "এই ডিভাইসে স্পিচ রিকগনিশন সাপোর্ট পাওয়া যায়নি।"
                } else {
                    "Speech recognition hardware not available."
                }
                onError(msg)
                return@post
            }

            tts?.stop()
            _isSpeaking.value = false
            _partialSpeech.value = ""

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
                        val isBn = isBanglaPreferred()
                        val msg = when (error) {
                            SpeechRecognizer.ERROR_NO_MATCH ->
                                if (isBn) "কোনো কথা শোনা যায়নি, আবার বলুন বস!" else "No command detected."
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                                if (isBn) "শোনার সময় শেষ হয়েছে, আবার ট্যাপ করুন।" else "Listening timeout."
                            SpeechRecognizer.ERROR_AUDIO ->
                                if (isBn) "মাইক্রোফোন রেকর্ডিং সমস্যা।" else "Audio recording error."
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                                if (isBn) "মাইক্রোফোন পারমিশন দিন বস!" else "Microphone permission required."
                            else ->
                                if (isBn) "ভয়েস শোনা বিরতিতে আছে।" else "Speech recognition paused."
                        }
                        onError(msg)
                    }

                    override fun onResults(results: Bundle?) {
                        _isListening.value = false
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val text = matches?.firstOrNull() ?: ""
                        _partialSpeech.value = text
                        if (text.isNotBlank()) {
                            onResult(text)
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val partial = partialResults
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                        if (!partial.isNullOrBlank()) {
                            _partialSpeech.value = partial
                            onPartial?.invoke(partial)
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
            }

            val langTag = _appLanguage.value.sttLocaleTag
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, langTag)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, langTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            }

            try {
                speechRecognizer?.startListening(intent)
            } catch (e: Exception) {
                _isListening.value = false
                onError(
                    if (isBanglaPreferred()) "মাইক্রোফোন চালু করা যায়নি।"
                    else "Unable to engage microphone listener."
                )
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            speechRecognizer?.stopListening()
            _isListening.value = false
        }
    }

    fun destroy() {
        mainHandler.post {
            tts?.stop()
            tts?.shutdown()
            speechRecognizer?.destroy()
        }
    }
}
