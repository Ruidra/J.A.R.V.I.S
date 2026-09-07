package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.api.GeminiClient
import com.example.data.db.BossProfileEntity
import com.example.data.db.CommandLogEntity
import com.example.data.db.HabitEntity
import com.example.data.db.JarvisDatabase
import com.example.data.db.JarvisRepository
import com.example.domain.HabitLearningEngine
import com.example.domain.HabitSuggestion
import com.example.domain.JarvisController
import com.example.domain.JarvisVoiceEngine
import com.example.domain.OfflineCommandParser
import com.example.domain.ParsedAction
import com.example.domain.SystemTelemetry
import com.example.ui.components.JarvisState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class JarvisUiState(
    val bossProfile: BossProfileEntity? = null,
    val isFirstBootRequired: Boolean = false,
    val showSettingsDialog: Boolean = false,
    val jarvisState: JarvisState = JarvisState.IDLE,
    val latestResponse: String = "All systems online. J.A.R.V.I.S. is at your service, Sir.",
    val telemetry: SystemTelemetry,
    val waterTotalMl: Int = 0,
    val habits: List<HabitEntity> = emptyList(),
    val suggestions: List<HabitSuggestion> = emptyList(),
    val logs: List<CommandLogEntity> = emptyList(),
    val speechVolume: Float = 0f
)

class JarvisViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: JarvisRepository
    val controller: JarvisController = JarvisController(application)
    val voiceEngine: JarvisVoiceEngine = JarvisVoiceEngine(application)
    private val conversationHistory = mutableListOf<Pair<String, String>>()

    private val _uiState = MutableStateFlow(
        JarvisUiState(
            telemetry = controller.getTelemetry()
        )
    )
    val uiState: StateFlow<JarvisUiState> = _uiState.asStateFlow()

    init {
        val db = JarvisDatabase.getInstance(application)
        repository = JarvisRepository(db.jarvisDao())

        // Observe Boss Profile
        viewModelScope.launch {
            repository.bossProfile.collect { profile ->
                val isFirstBoot = profile == null || !profile.isConfigured
                _uiState.value = _uiState.value.copy(
                    bossProfile = profile,
                    isFirstBootRequired = isFirstBoot
                )
                if (isFirstBoot) {
                    delay(800)
                    voiceEngine.speak("System online. Identity verification required. Who is my boss?")
                }
            }
        }

        // Observe Habits
        viewModelScope.launch {
            repository.habits.collect { habits ->
                val suggestions = HabitLearningEngine.generateContextualSuggestions(
                    habits = habits,
                    telemetry = _uiState.value.telemetry,
                    waterTotalTodayMl = _uiState.value.waterTotalMl,
                    bossTitle = _uiState.value.bossProfile?.bossTitle ?: "Sir"
                )
                _uiState.value = _uiState.value.copy(
                    habits = habits,
                    suggestions = suggestions
                )
            }
        }

        // Observe Water Logs
        viewModelScope.launch {
            repository.getTodayWaterLogs().collect { logs ->
                val total = logs.sumOf { it.amountMl }
                _uiState.value = _uiState.value.copy(waterTotalMl = total)
            }
        }

        // Observe Command Logs
        viewModelScope.launch {
            repository.recentLogs.collect { logs ->
                _uiState.value = _uiState.value.copy(logs = logs)
            }
        }

        // Observe Voice Engine states
        viewModelScope.launch {
            voiceEngine.isSpeaking.collect { isSpeaking ->
                if (isSpeaking) {
                    _uiState.value = _uiState.value.copy(jarvisState = JarvisState.SPEAKING)
                } else if (_uiState.value.jarvisState == JarvisState.SPEAKING) {
                    _uiState.value = _uiState.value.copy(jarvisState = JarvisState.IDLE)
                }
            }
        }

        viewModelScope.launch {
            voiceEngine.isListening.collect { isListening ->
                if (isListening) {
                    _uiState.value = _uiState.value.copy(jarvisState = JarvisState.LISTENING)
                } else if (_uiState.value.jarvisState == JarvisState.LISTENING) {
                    _uiState.value = _uiState.value.copy(jarvisState = JarvisState.IDLE)
                }
            }
        }

        viewModelScope.launch {
            voiceEngine.speechRms.collect { rms ->
                _uiState.value = _uiState.value.copy(speechVolume = rms)
            }
        }

        // Periodic Telemetry refresher
        viewModelScope.launch {
            while (true) {
                delay(3000)
                _uiState.value = _uiState.value.copy(telemetry = controller.getTelemetry())
            }
        }
    }

    fun startListening() {
        voiceEngine.startListening(
            onResult = { text ->
                processCommand(text, isVoice = true)
            },
            onError = { err ->
                _uiState.value = _uiState.value.copy(
                    latestResponse = err,
                    jarvisState = JarvisState.IDLE
                )
            }
        )
    }

    fun stopListening() {
        voiceEngine.stopListening()
    }

    fun toggleListening() {
        if (voiceEngine.isListening.value) {
            stopListening()
        } else {
            startListening()
        }
    }

    fun processCommand(rawCommand: String, isVoice: Boolean = true) {
        if (rawCommand.isBlank()) return
        val bossTitle = _uiState.value.bossProfile?.bossTitle ?: "Sir"
        val bossName = _uiState.value.bossProfile?.bossName ?: "Boss"
        val bossNotes = _uiState.value.bossProfile?.bossDetails ?: ""
        val encryptedApiKey = _uiState.value.bossProfile?.encryptedApiKey

        _uiState.value = _uiState.value.copy(jarvisState = JarvisState.PROCESSING)

        viewModelScope.launch(Dispatchers.IO) {
            // First check OfflineCommandParser for immediate device execution
            val parsedAction = OfflineCommandParser.parse(rawCommand)

            var responseText = ""
            var actionTag: String? = null

            when (parsedAction) {
                is ParsedAction.WhoIsBoss -> {
                    responseText = "My core neural matrix is bonded exclusively to my boss, $bossTitle $bossName. All cryptographic keys and protocol records belong to you, $bossTitle."
                    actionTag = "WHO_IS_BOSS"
                    repository.recordHabitAction("WHO_IS_BOSS", "Boss identity query")
                }
                is ParsedAction.Volume -> {
                    val result = controller.setVolume(parsedAction.percentage)
                    responseText = "$result Right away, $bossTitle."
                    actionTag = "VOLUME_${parsedAction.percentage}"
                    repository.recordHabitAction("ACTION_VOLUME", "Volume ${parsedAction.percentage}%")
                }
                is ParsedAction.VolumeUp -> {
                    val result = controller.adjustVolume(true)
                    responseText = "$result At once, $bossTitle."
                    actionTag = "VOLUME_UP"
                    repository.recordHabitAction("ACTION_VOLUME", "Volume Up")
                }
                is ParsedAction.VolumeDown -> {
                    val result = controller.adjustVolume(false)
                    responseText = "$result Immediate, $bossTitle."
                    actionTag = "VOLUME_DOWN"
                    repository.recordHabitAction("ACTION_VOLUME", "Volume Down")
                }
                is ParsedAction.WifiSettings -> {
                    val result = controller.openWifiSettings()
                    responseText = "$result Accessing settings, $bossTitle."
                    actionTag = "WIFI_SETTINGS"
                    repository.recordHabitAction("ACTION_WIFI", "Wi-Fi control")
                }
                is ParsedAction.AppPermissions -> {
                    val result = controller.openAppPermissions()
                    responseText = "$result Security permissions opened, $bossTitle."
                    actionTag = "APP_PERMISSIONS"
                    repository.recordHabitAction("ACTION_PERMISSIONS", "Permissions registry")
                }
                is ParsedAction.LocalFiles -> {
                    val result = controller.openLocalStorage()
                    responseText = "$result Storage index mounted, $bossTitle."
                    actionTag = "LOCAL_STORAGE"
                    repository.recordHabitAction("ACTION_STORAGE", "File access")
                }
                is ParsedAction.YouTube -> {
                    val result = controller.openYouTube(parsedAction.query)
                    responseText = "$result Streaming now, $bossTitle."
                    actionTag = "YOUTUBE"
                    repository.recordHabitAction("ACTION_YOUTUBE", parsedAction.query ?: "YouTube")
                }
                is ParsedAction.Instagram -> {
                    val result = controller.openInstagram(parsedAction.query)
                    responseText = "$result Instagram launched, $bossTitle."
                    actionTag = "INSTAGRAM"
                    repository.recordHabitAction("ACTION_INSTAGRAM", "Instagram")
                }
                is ParsedAction.TikTok -> {
                    val result = controller.openTikTok()
                    responseText = "$result TikTok feed initialized, $bossTitle."
                    actionTag = "TIKTOK"
                    repository.recordHabitAction("ACTION_TIKTOK", "TikTok")
                }
                is ParsedAction.Facebook -> {
                    val result = controller.openFacebook()
                    responseText = "$result Facebook feed launched, $bossTitle."
                    actionTag = "FACEBOOK"
                    repository.recordHabitAction("ACTION_FACEBOOK", "Facebook")
                }
                is ParsedAction.OpenApp -> {
                    val result = controller.openAnyApp(parsedAction.appName)
                    responseText = "$result Right away, $bossTitle."
                    actionTag = "OPEN_APP_${parsedAction.appName}"
                    repository.recordHabitAction("ACTION_APP", parsedAction.appName)
                }
                is ParsedAction.SetAlarm -> {
                    val result = controller.setAlarm(parsedAction.hour, parsedAction.minute, parsedAction.label)
                    responseText = "$result Armed and confirmed, $bossTitle."
                    actionTag = "ALARM"
                    repository.recordHabitAction("ACTION_ALARM", "Alarm %02d:%02d".format(parsedAction.hour, parsedAction.minute))
                }
                is ParsedAction.SetTimer -> {
                    val result = controller.setTimer(parsedAction.seconds, parsedAction.label)
                    responseText = "$result Countdown running, $bossTitle."
                    actionTag = "TIMER"
                    repository.recordHabitAction("ACTION_TIMER", "Timer ${parsedAction.seconds}s")
                }
                is ParsedAction.DrinkWater -> {
                    repository.logWaterIntake(parsedAction.amountMl)
                    val newTotal = _uiState.value.waterTotalMl + parsedAction.amountMl
                    responseText = "Hydration recorded: ${parsedAction.amountMl} ml. Daily progress is now $newTotal ml, $bossTitle."
                    actionTag = "WATER"
                }
                is ParsedAction.SystemDiagnostics -> {
                    val tel = controller.getTelemetry()
                    responseText = "Diagnostics for $bossTitle $bossName: Battery is at ${tel.batteryPercent} percent, RAM usage is ${tel.ramUsedMb} of ${tel.ramTotalMb} megabytes, and ${tel.storageFreeGb} gigabytes of internal storage are available."
                    actionTag = "DIAGNOSTICS"
                }
                is ParsedAction.Flashlight -> {
                    val result = controller.toggleFlashlight(parsedAction.enabled)
                    responseText = "$result At once, $bossTitle."
                    actionTag = "FLASHLIGHT"
                    repository.recordHabitAction("ACTION_FLASHLIGHT", "Flashlight toggle")
                }
                is ParsedAction.Bluetooth -> {
                    val result = controller.openBluetoothSettings()
                    responseText = "$result Wireless protocol accessed, $bossTitle."
                    actionTag = "BLUETOOTH"
                    repository.recordHabitAction("ACTION_BLUETOOTH", "Bluetooth")
                }
                is ParsedAction.WebSearch -> {
                    val result = controller.performWebSearch(parsedAction.query)
                    responseText = "$result Accessing global uplink, $bossTitle."
                    actionTag = "WEB_SEARCH"
                    repository.recordHabitAction("ACTION_SEARCH", parsedAction.query)
                }
                is ParsedAction.WhatsApp -> {
                    val result = controller.openWhatsApp(parsedAction.message)
                    responseText = "$result Communication link ready, $bossTitle."
                    actionTag = "WHATSAPP"
                    repository.recordHabitAction("ACTION_WHATSAPP", "WhatsApp")
                }
                is ParsedAction.Camera -> {
                    val result = controller.openCamera()
                    responseText = "$result Optical capture array deployed, $bossTitle."
                    actionTag = "CAMERA"
                    repository.recordHabitAction("ACTION_CAMERA", "Camera")
                }
                is ParsedAction.Calculator -> {
                    val result = controller.openCalculator()
                    responseText = "$result Mathematical calculation matrix online, $bossTitle."
                    actionTag = "CALCULATOR"
                    repository.recordHabitAction("ACTION_CALCULATOR", "Calculator")
                }
                is ParsedAction.TimeCheck -> {
                    val now = java.text.SimpleDateFormat("h:mm a, EEEE, MMMM d", java.util.Locale.getDefault()).format(java.util.Date())
                    responseText = "The current time is $now, $bossTitle."
                    actionTag = "TIME_CHECK"
                }
                is ParsedAction.Conversational -> {
                    val tel = controller.getTelemetry()
                    val telemetryContext = "Battery: ${tel.batteryPercent}%, Charging: ${tel.isCharging}, Free Storage: ${tel.storageFreeGb}GB, RAM: ${tel.ramUsedMb}/${tel.ramTotalMb}MB, Wi-Fi: ${tel.isWifiConnected}, Water Today: ${_uiState.value.waterTotalMl}ml, Time: ${java.text.SimpleDateFormat("h:mm a", java.util.Locale.getDefault()).format(java.util.Date())}"

                    // Query Gemini AI model with multi-turn memory and live telemetry context
                    val (geminiReply, geminiAction) = GeminiClient.generateJarvisResponse(
                        prompt = rawCommand,
                        bossName = bossName,
                        bossTitle = bossTitle,
                        bossNotes = bossNotes,
                        customEncryptedApiKey = encryptedApiKey,
                        conversationHistory = conversationHistory.toList(),
                        telemetryContext = telemetryContext
                    )
                    responseText = geminiReply
                    actionTag = geminiAction

                    // If Gemini outputted a machine action tag, execute it!
                    if (geminiAction != null) {
                        executeMachineAction(geminiAction)
                    }
                    repository.recordHabitAction("QUERY_AI", rawCommand.take(30))
                }
            }

            // Save conversation turn to memory (max 12 recent entries)
            synchronized(conversationHistory) {
                conversationHistory.add(rawCommand to responseText)
                if (conversationHistory.size > 12) {
                    conversationHistory.removeAt(0)
                }
            }

            // Update UI & Speak Back
            _uiState.value = _uiState.value.copy(
                latestResponse = responseText,
                telemetry = controller.getTelemetry(),
                jarvisState = JarvisState.SPEAKING
            )

            // Speak politely
            voiceEngine.speak(responseText)

            // Log command
            repository.logCommand(rawCommand, responseText, actionTag, isVoice)
        }
    }

    private fun executeMachineAction(actionTag: String) {
        when {
            actionTag.startsWith("[ACTION:WIFI") -> controller.openWifiSettings()
            actionTag.startsWith("[ACTION:BLUETOOTH") -> controller.openBluetoothSettings()
            actionTag.startsWith("[ACTION:FLASHLIGHT:ON") -> controller.toggleFlashlight(true)
            actionTag.startsWith("[ACTION:FLASHLIGHT:OFF") -> controller.toggleFlashlight(false)
            actionTag.startsWith("[ACTION:VOLUME:") -> {
                val vol = actionTag.removePrefix("[ACTION:VOLUME:").removeSuffix("]").trim().toIntOrNull() ?: 70
                controller.setVolume(vol)
            }
            actionTag.startsWith("[ACTION:VOLUME_UP") -> controller.adjustVolume(true)
            actionTag.startsWith("[ACTION:VOLUME_DOWN") -> controller.adjustVolume(false)
            actionTag.startsWith("[ACTION:PERMISSIONS") -> controller.openAppPermissions()
            actionTag.startsWith("[ACTION:STORAGE") -> controller.openLocalStorage()
            actionTag.startsWith("[ACTION:YOUTUBE:") -> {
                val q = actionTag.removePrefix("[ACTION:YOUTUBE:").removeSuffix("]").trim()
                controller.openYouTube(q)
            }
            actionTag.startsWith("[ACTION:INSTAGRAM") -> controller.openInstagram()
            actionTag.startsWith("[ACTION:TIKTOK") -> controller.openTikTok()
            actionTag.startsWith("[ACTION:FACEBOOK") -> controller.openFacebook()
            actionTag.startsWith("[ACTION:WHATSAPP") -> controller.openWhatsApp()
            actionTag.startsWith("[ACTION:CAMERA") -> controller.openCamera()
            actionTag.startsWith("[ACTION:CALCULATOR") -> controller.openCalculator()
            actionTag.startsWith("[ACTION:SEARCH:") -> {
                val q = actionTag.removePrefix("[ACTION:SEARCH:").removeSuffix("]").trim()
                controller.performWebSearch(q)
            }
            actionTag.startsWith("[ACTION:APP:") -> {
                val app = actionTag.removePrefix("[ACTION:APP:").removeSuffix("]").trim()
                controller.openAnyApp(app)
            }
            actionTag.startsWith("[ACTION:ALARM:") -> {
                val parts = actionTag.removePrefix("[ACTION:ALARM:").removeSuffix("]").trim().split(":")
                val h = parts.getOrNull(0)?.toIntOrNull() ?: 7
                val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
                val label = parts.getOrNull(2) ?: "Jarvis Alarm"
                controller.setAlarm(h, m, label)
            }
            actionTag.startsWith("[ACTION:TIMER:") -> {
                val parts = actionTag.removePrefix("[ACTION:TIMER:").removeSuffix("]").trim().split(":")
                val sec = parts.getOrNull(0)?.toIntOrNull() ?: 300
                val label = parts.getOrNull(1) ?: "Jarvis Timer"
                controller.setTimer(sec, label)
            }
            actionTag.startsWith("[ACTION:WATER:") -> {
                val amt = actionTag.removePrefix("[ACTION:WATER:").removeSuffix("]").trim().toIntOrNull() ?: 250
                viewModelScope.launch { repository.logWaterIntake(amt) }
            }
        }
    }

    fun triggerWaterReminder() {
        val bossTitle = _uiState.value.bossProfile?.bossTitle ?: "Sir"
        val reminderSpeech = "Hydration protocol alert, $bossTitle: It is time for a glass of water. Daily wellness targets must be maintained."
        _uiState.value = _uiState.value.copy(latestResponse = reminderSpeech)
        voiceEngine.speak(reminderSpeech)
    }

    fun logWater(amountMl: Int) {
        viewModelScope.launch {
            repository.logWaterIntake(amountMl)
            val bossTitle = _uiState.value.bossProfile?.bossTitle ?: "Sir"
            val msg = "+$amountMl ml logged, $bossTitle. Total today is ${_uiState.value.waterTotalMl + amountMl} ml."
            _uiState.value = _uiState.value.copy(latestResponse = msg)
            voiceEngine.speak(msg)
        }
    }

    fun saveBossProfile(name: String, title: String, passcode: String, apiKey: String, details: String) {
        viewModelScope.launch {
            repository.saveBossProfile(name, title, passcode, apiKey, details)
            _uiState.value = _uiState.value.copy(
                isFirstBootRequired = false,
                showSettingsDialog = false
            )
            val greeting = "Identity bonded successfully. Welcome back, $title $name. Jarvis mobile systems are fully operational."
            _uiState.value = _uiState.value.copy(latestResponse = greeting)
            voiceEngine.speak(greeting)
        }
    }

    fun openSettingsDialog() {
        _uiState.value = _uiState.value.copy(showSettingsDialog = true)
    }

    fun closeSettingsDialog() {
        _uiState.value = _uiState.value.copy(showSettingsDialog = false)
    }

    fun setVolume(percentage: Int) {
        val result = controller.setVolume(percentage)
        _uiState.value = _uiState.value.copy(
            telemetry = controller.getTelemetry(),
            latestResponse = result
        )
    }

    override fun onCleared() {
        super.onCleared()
        voiceEngine.destroy()
    }
}
