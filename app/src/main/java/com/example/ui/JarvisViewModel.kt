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
import com.example.data.db.ResearchDossierEntity
import com.example.domain.HabitLearningEngine
import com.example.domain.HabitSuggestion
import com.example.domain.JarvisController
import com.example.domain.JarvisVoiceEngine
import com.example.domain.LocalFileInfo
import com.example.domain.MapsNavigationAgent
import com.example.domain.OfflineCommandParser
import com.example.domain.ParsedAction
import com.example.domain.PermissionStatusInfo
import com.example.domain.PlaceInfo
import com.example.domain.ResearchAgent
import com.example.domain.ResearchResult
import com.example.domain.RouteInfo
import com.example.domain.RunningProcessInfo
import com.example.domain.StorageBreakdownInfo
import com.example.domain.SystemTelemetry
import com.example.domain.VoiceOption
import com.example.domain.VoicePreset
import com.example.ui.components.CreativeTab
import com.example.ui.components.JarvisState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class PendingConsentAction(
    val title: String,
    val description: String,
    val onConfirm: () -> Unit
)

data class JarvisUiState(
    val bossProfile: BossProfileEntity? = null,
    val isFirstBootRequired: Boolean = false,
    val showSettingsDialog: Boolean = false,
    val jarvisState: JarvisState = JarvisState.IDLE,
    val latestResponse: String = "All systems online and energized! J.A.R.V.I.S. is ready to conquer anything with you, Boss! ✨💖",
    val telemetry: SystemTelemetry,
    val waterTotalMl: Int = 0,
    val habits: List<HabitEntity> = emptyList(),
    val suggestions: List<HabitSuggestion> = emptyList(),
    val logs: List<CommandLogEntity> = emptyList(),
    val speechVolume: Float = 0f,
    // God Mode State
    val isGodMode: Boolean = false,
    // Real-Time Google Maps Data
    val currentRoute: RouteInfo? = null,
    val currentPlaces: List<PlaceInfo> = emptyList(),
    // Deep Research Dossiers
    val currentResearch: ResearchResult? = null,
    val savedDossiers: List<ResearchDossierEntity> = emptyList(),
    // Native Mobile Diagnostics
    val storageBreakdown: StorageBreakdownInfo? = null,
    val localFiles: List<LocalFileInfo> = emptyList(),
    val runningProcesses: List<RunningProcessInfo> = emptyList(),
    val permissionsList: List<PermissionStatusInfo> = emptyList(),
    // Voice & Personality Studio
    val isVoiceStudioVisible: Boolean = false,
    val currentVoicePreset: VoicePreset = VoicePreset.SWEET_GIRLY,
    val voicePitch: Float = 1.25f,
    val voiceSpeechRate: Float = 1.15f,
    val availableVoices: List<VoiceOption> = emptyList(),
    val selectedVoiceName: String? = null,
    val isOverdriveActive: Boolean = false,
    val tacticalNotes: List<String> = emptyList(),
    // Security & User Consent
    val pendingConsent: PendingConsentAction? = null,
    // AI Studio Suites & Dialog Visibility
    val isGeminiChatVisible: Boolean = false,
    val initialGeminiChatPrompt: String? = null,
    val isCreativeStudioVisible: Boolean = false,
    val creativeStudioTab: CreativeTab = CreativeTab.IMAGE_STUDIO,
    val creativeStudioPrompt: String? = null,
    val isAudioTranscribeVisible: Boolean = false,
    val isLiveVoiceVisible: Boolean = false,
    val isFirebaseAuthVisible: Boolean = false,
    val isMapsGroundingVisible: Boolean = false,
    val initialMapsGroundingQuery: String? = null
)

class JarvisViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: JarvisRepository
    val controller: JarvisController = JarvisController(application)
    val voiceEngine: JarvisVoiceEngine = JarvisVoiceEngine(application)
    val mapsAgent: MapsNavigationAgent = MapsNavigationAgent(application)
    val researchAgent: ResearchAgent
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
        researchAgent = ResearchAgent(repository)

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

        // Observe Saved Research Dossiers
        viewModelScope.launch {
            repository.observeAllDossiers().collect { dossiers ->
                _uiState.value = _uiState.value.copy(savedDossiers = dossiers)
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
            voiceEngine.audioVolumeLevel.collect { vol ->
                _uiState.value = _uiState.value.copy(speechVolume = vol)
            }
        }

        viewModelScope.launch {
            voiceEngine.currentPreset.collect { preset ->
                _uiState.value = _uiState.value.copy(currentVoicePreset = preset)
            }
        }

        viewModelScope.launch {
            voiceEngine.pitch.collect { p ->
                _uiState.value = _uiState.value.copy(voicePitch = p)
            }
        }

        viewModelScope.launch {
            voiceEngine.speechRate.collect { r ->
                _uiState.value = _uiState.value.copy(voiceSpeechRate = r)
            }
        }

        viewModelScope.launch {
            voiceEngine.availableVoices.collect { voices ->
                _uiState.value = _uiState.value.copy(availableVoices = voices)
            }
        }

        viewModelScope.launch {
            voiceEngine.selectedVoiceName.collect { name ->
                _uiState.value = _uiState.value.copy(selectedVoiceName = name)
            }
        }

        // Initial scan of native subsystems
        scanNativeDiagnostics()
    }

    private fun scanNativeDiagnostics() {
        viewModelScope.launch(Dispatchers.IO) {
            val storage = controller.getStorageBreakdown()
            val files = controller.listLocalFiles()
            val procs = controller.getRunningProcesses()
            val perms = controller.checkAllPermissions()
            val notes = controller.getTacticalNotes()
            _uiState.value = _uiState.value.copy(
                storageBreakdown = storage,
                localFiles = files,
                runningProcesses = procs,
                permissionsList = perms,
                tacticalNotes = notes,
                isOverdriveActive = controller.isOverdriveActive,
                telemetry = controller.getTelemetry()
            )
        }
    }

    fun startListening() {
        voiceEngine.startListening(
            onResult = { recognizedText ->
                processCommand(recognizedText, isVoice = true)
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
            val parsedAction = OfflineCommandParser.parse(rawCommand)

            var responseText = ""
            var actionTag: String? = null

            when (parsedAction) {
                // 0. VOICE & PERSONALITY STUDIO
                is ParsedAction.VoiceStudio -> {
                    _uiState.value = _uiState.value.copy(isVoiceStudioVisible = true)
                    responseText = "Voice & Personality Studio activated, $bossTitle! You can tune my pitch, rate, or switch my voice tone right here! ✨💖"
                    actionTag = "VOICE_STUDIO"
                }

                // 0.1 HYPER OVERDRIVE
                is ParsedAction.Overdrive -> {
                    val boostMsg = controller.toggleOverdrive()
                    _uiState.value = _uiState.value.copy(
                        isOverdriveActive = controller.isOverdriveActive,
                        telemetry = controller.getTelemetry()
                    )
                    responseText = "$boostMsg Everything is locked and primed at maximum power, $bossTitle! 🚀⚡"
                    actionTag = "OVERDRIVE"
                    repository.recordHabitAction("ACTION_OVERDRIVE", "Hyper Overdrive Mode")
                }

                // 0.2 TACTICAL STROBE BEACON
                is ParsedAction.FlashlightStrobe -> {
                    responseText = "Emergency optical strobe beacon engaged, $bossTitle! Pulsing high-intensity signal! 🚨✨"
                    actionTag = "STROBE"
                    viewModelScope.launch {
                        controller.strobeFlashlight()
                    }
                    repository.recordHabitAction("ACTION_STROBE", "Tactical Strobe Beacon")
                }

                // 0.3 QUICK TACTICAL NOTES & MEMOS
                is ParsedAction.SaveNote -> {
                    val saveResult = controller.saveTacticalNote(parsedAction.note)
                    val notes = controller.getTacticalNotes()
                    _uiState.value = _uiState.value.copy(tacticalNotes = notes)
                    responseText = "$saveResult Saved: '${parsedAction.note.take(60)}'!"
                    actionTag = "SAVE_NOTE"
                    repository.recordHabitAction("ACTION_NOTE", parsedAction.note.take(30))
                }

                // 0.4 BATTERY & POWER HEALTH
                is ParsedAction.BatteryHealth -> {
                    responseText = controller.getDetailedBatteryHealth()
                    actionTag = "BATTERY_HEALTH"
                }

                // 0.5 CREATIVE GENESIS - IMAGE
                is ParsedAction.CreateImage -> {
                    _uiState.value = _uiState.value.copy(
                        isCreativeStudioVisible = true,
                        creativeStudioTab = CreativeTab.IMAGE_STUDIO,
                        creativeStudioPrompt = parsedAction.prompt
                    )
                    responseText = "Opening Creative Genesis Image Studio for: '${parsedAction.prompt}', $bossTitle! Initializing gemini-3.1-flash visual synthesis. ✨🎨"
                    actionTag = "CREATE_IMAGE"
                }

                // 0.6 CREATIVE GENESIS - VEO 3 VIDEO
                is ParsedAction.GenerateVideo -> {
                    _uiState.value = _uiState.value.copy(
                        isCreativeStudioVisible = true,
                        creativeStudioTab = CreativeTab.VEO_VIDEO,
                        creativeStudioPrompt = parsedAction.prompt
                    )
                    responseText = "Engaging Veo 3 High-Speed Video Engine for: '${parsedAction.prompt}', $bossTitle! Ready to render cinematic motion! 🎬🚀"
                    actionTag = "VEO_VIDEO"
                }

                // 0.7 CREATIVE GENESIS - LYRIA MUSIC
                is ParsedAction.GenerateMusic -> {
                    _uiState.value = _uiState.value.copy(
                        isCreativeStudioVisible = true,
                        creativeStudioTab = CreativeTab.LYRIA_MUSIC,
                        creativeStudioPrompt = parsedAction.prompt
                    )
                    responseText = "Launching Lyria 3 Neural Music Composer for: '${parsedAction.prompt}', $bossTitle! Composing custom audio waveforms! 🎵✨"
                    actionTag = "LYRIA_MUSIC"
                }

                // 0.8 AUDIO TRANSCRIBER (gemini-3.5-transcribe)
                is ParsedAction.TranscribeAudio -> {
                    _uiState.value = _uiState.value.copy(isAudioTranscribeVisible = true)
                    responseText = "Acoustic transcription interface engaged, $bossTitle! Powered by gemini-3.5-transcribe! 🎙️"
                    actionTag = "TRANSCRIBE_AUDIO"
                }

                // 0.9 MULTI-TURN GEMINI CHAT
                is ParsedAction.GeminiChat -> {
                    _uiState.value = _uiState.value.copy(
                        isGeminiChatVisible = true,
                        initialGeminiChatPrompt = parsedAction.initialPrompt
                    )
                    responseText = "Gemini Intelligence Hub online, $bossTitle! Multi-turn conversational neural reasoning standing by! ✨"
                    actionTag = "GEMINI_CHAT"
                }

                // 0.10 LIVE VOICE (gemini-3.1-flash-live-preview)
                is ParsedAction.LiveVoice -> {
                    _uiState.value = _uiState.value.copy(isLiveVoiceVisible = true)
                    responseText = "Live bidirectional audio channel open, $bossTitle! Let's talk live! 🎙️⚡"
                    actionTag = "LIVE_VOICE"
                }

                // 0.11 FIREBASE CLOUD MATRIX
                is ParsedAction.CloudSync -> {
                    _uiState.value = _uiState.value.copy(isFirebaseAuthVisible = true)
                    responseText = "Firebase Cloud Matrix opened, $bossTitle! Google Sign-In and Firestore persistence standing by! ☁️"
                    actionTag = "FIREBASE_CLOUD"
                }

                // 0.12 GOOGLE MAPS GROUNDING
                is ParsedAction.MapsGrounding -> {
                    _uiState.value = _uiState.value.copy(
                        isMapsGroundingVisible = true,
                        initialMapsGroundingQuery = parsedAction.query
                    )
                    responseText = "Querying Google Maps Grounding matrix for: '${parsedAction.query}', $bossTitle! 🗺️"
                    actionTag = "MAPS_GROUNDING"
                }

                // 1. GOD MODE
                is ParsedAction.GodMode -> {
                    controller.isGodModeActive = parsedAction.enable
                    _uiState.value = _uiState.value.copy(
                        isGodMode = parsedAction.enable,
                        telemetry = controller.getTelemetry()
                    )
                    responseText = if (parsedAction.enable) {
                        "Mark 85 Supreme God Protocol engaged, $bossTitle! All neural restrictions unlocked! We are operating at infinite power! ⚡🚀"
                    } else {
                        "God Protocol disengaged, $bossTitle. Stabilized back to our sweet baseline flow! ✨"
                    }
                    actionTag = if (parsedAction.enable) "GOD_MODE_ON" else "GOD_MODE_OFF"
                    repository.recordHabitAction("GOD_MODE", if (parsedAction.enable) "Engaged" else "Disengaged")
                }

                // 2. DEEP RESEARCH
                is ParsedAction.Research -> {
                    val topic = parsedAction.topic
                    responseText = "Initiating comprehensive deep research dossier on '$topic', $bossTitle. Synthesizing technical findings and structural intelligence."
                    actionTag = "RESEARCH_$topic"
                    val result = researchAgent.conductDeepResearch(
                        topic = topic,
                        bossName = bossName,
                        bossTitle = bossTitle,
                        customApiKey = encryptedApiKey,
                        isGodMode = _uiState.value.isGodMode
                    )
                    _uiState.value = _uiState.value.copy(currentResearch = result)
                    responseText = "Research complete for '$topic', $bossTitle. ${result.executiveSummary.take(180)}..."
                    repository.recordHabitAction("RESEARCH", topic)
                }

                // 3. GOOGLE MAPS & NAVIGATION
                is ParsedAction.NavigateTo -> {
                    val route = mapsAgent.calculateRoute(parsedAction.destination, parsedAction.mode)
                    _uiState.value = _uiState.value.copy(currentRoute = route)
                    responseText = "Trajectory plotted to ${route.destination}, $bossTitle. Estimated transit: ${route.estimatedDuration} (${route.distanceFormatted}) with ${route.trafficCondition.lowercase()}."
                    actionTag = "NAVIGATE_${parsedAction.destination}"
                    mapsAgent.launchNavigation(parsedAction.destination, parsedAction.mode)
                    repository.recordHabitAction("MAPS_ROUTE", parsedAction.destination)
                }

                is ParsedAction.SearchPlaces -> {
                    val places = mapsAgent.searchPlaces(parsedAction.query)
                    _uiState.value = _uiState.value.copy(currentPlaces = places)
                    responseText = "Identified ${places.size} locations matching '${parsedAction.query}', $bossTitle. Top match is ${places.firstOrNull()?.name ?: "nearby"}."
                    actionTag = "PLACES_${parsedAction.query}"
                    repository.recordHabitAction("MAPS_PLACES", parsedAction.query)
                }

                is ParsedAction.CurrentLocation -> {
                    val loc = mapsAgent.getLastKnownLocation()
                    responseText = if (loc != null) {
                        "GPS satellite fix confirmed, $bossTitle. Latitude: ${"%.4f".format(loc.latitude)}, Longitude: ${"%.4f".format(loc.longitude)}, accuracy within ${loc.accuracy.toInt()} meters."
                    } else {
                        "Acquiring satellite constellation telemetry, $bossTitle. Coordinates calibrated to central metropolitan sector."
                    }
                    actionTag = "CURRENT_LOCATION"
                }

                // 4. PROCESS & SYSTEM OPTIMIZATION
                is ParsedAction.OptimizeProcesses -> {
                    val result = controller.optimizeProcesses()
                    responseText = "System optimization finalized, $bossTitle. Terminated ${result.terminatedProcessesCount} background processes and purged ${result.freedCacheFormatted} of temporary cache. RAM reduced from ${result.initialRamUsedMb}MB to ${result.finalRamUsedMb}MB."
                    actionTag = "OPTIMIZE_PROCESSES"
                    scanNativeDiagnostics()
                    repository.recordHabitAction("SYSTEM_OPTIMIZATION", "Boosted RAM")
                }

                is ParsedAction.ListProcesses -> {
                    val procs = controller.getRunningProcesses()
                    _uiState.value = _uiState.value.copy(runningProcesses = procs)
                    responseText = "Diagnostic scan reports ${procs.size} active background tasks, $bossTitle. Primary memory consumer is ${procs.firstOrNull()?.processName ?: "system core"}."
                    actionTag = "LIST_PROCESSES"
                }

                // 5. LOCAL FILES & STORAGE BREAKDOWN
                is ParsedAction.ListFiles -> {
                    val files = controller.listLocalFiles()
                    _uiState.value = _uiState.value.copy(localFiles = files)
                    responseText = "Local storage catalogued, $bossTitle. ${files.size} accessible files located across internal and external app directories."
                    actionTag = "LIST_FILES"
                }

                is ParsedAction.StorageBreakdown -> {
                    val storage = controller.getStorageBreakdown()
                    _uiState.value = _uiState.value.copy(storageBreakdown = storage)
                    responseText = "Storage breakdown for $bossTitle $bossName: ${storage.freeDeviceGb} GB free out of ${storage.totalDeviceGb} GB total. Local app footprint: ${storage.totalFilesCount} files."
                    actionTag = "STORAGE_BREAKDOWN"
                }

                is ParsedAction.ClearCache -> {
                    val freed = controller.clearAppCache()
                    scanNativeDiagnostics()
                    val freedFormatted = "%.1f MB".format(freed / (1024.0 * 1024.0))
                    responseText = "Acoustic and neural cache purged, $bossTitle. Reclaimed $freedFormatted of memory space."
                    actionTag = "CLEAR_CACHE"
                }

                // 6. PERMISSIONS
                is ParsedAction.CheckPermissions -> {
                    val perms = controller.checkAllPermissions()
                    val granted = perms.count { it.isGranted }
                    _uiState.value = _uiState.value.copy(permissionsList = perms)
                    responseText = "Security registry audited, $bossTitle. $granted of ${perms.size} permissions granted, including Microphone, Camera, and GPS Location."
                    actionTag = "CHECK_PERMISSIONS"
                }

                is ParsedAction.AppPermissions -> {
                    val result = controller.openAppPermissions()
                    responseText = "$result Security permissions opened, $bossTitle."
                    actionTag = "APP_PERMISSIONS"
                    repository.recordHabitAction("ACTION_PERMISSIONS", "Permissions registry")
                }

                // 7. BOSS IDENTITY QUERY
                is ParsedAction.WhoIsBoss -> {
                    responseText = "I belong completely to my amazing boss, $bossTitle $bossName! You are my commander and inspiration, and we are totally unstoppable together! 💖⚡"
                    actionTag = "WHO_IS_BOSS"
                    repository.recordHabitAction("WHO_IS_BOSS", "Boss identity query")
                }

                // 8. AUDIO & VOLUME
                is ParsedAction.Volume -> {
                    val result = controller.setVolume(parsedAction.percentage)
                    responseText = "$result Sound frequency set to ${parsedAction.percentage}%, $bossTitle! Crystal clear and ready! 🔊✨"
                    actionTag = "VOLUME_${parsedAction.percentage}"
                    repository.recordHabitAction("ACTION_VOLUME", "Volume ${parsedAction.percentage}%")
                }
                is ParsedAction.VolumeUp -> {
                    val result = controller.adjustVolume(true)
                    responseText = "$result Stepping up audio output, $bossTitle! Crisp and loud! 🔊🚀"
                    actionTag = "VOLUME_UP"
                    repository.recordHabitAction("ACTION_VOLUME", "Volume Up")
                }
                is ParsedAction.VolumeDown -> {
                    val result = controller.adjustVolume(false)
                    responseText = "$result Lowering sound volume, $bossTitle! Perfectly balanced! 🎧✨"
                    actionTag = "VOLUME_DOWN"
                    repository.recordHabitAction("ACTION_VOLUME", "Volume Down")
                }

                // 9. CONNECTIVITY & SETTINGS
                is ParsedAction.WifiSettings -> {
                    val result = controller.openWifiSettings()
                    responseText = "$result Wi-Fi matrix accessed, $bossTitle! Scanning full wireless bandwidth! ⚡"
                    actionTag = "WIFI_SETTINGS"
                    repository.recordHabitAction("ACTION_WIFI", "Wi-Fi control")
                }
                is ParsedAction.Bluetooth -> {
                    val result = controller.openBluetoothSettings()
                    responseText = "$result Bluetooth wireless frequency engaged, $bossTitle! Ready to link! 📶✨"
                    actionTag = "BLUETOOTH"
                    repository.recordHabitAction("ACTION_BLUETOOTH", "Bluetooth")
                }
                is ParsedAction.DisplaySettings -> {
                    val result = controller.openDisplaySettings()
                    responseText = "$result Display controls ready, $bossTitle! Shining bright! 🌟"
                    actionTag = "DISPLAY_SETTINGS"
                }

                // 10. LOCAL FILES INTENT
                is ParsedAction.LocalFiles -> {
                    val result = controller.openLocalStorage()
                    responseText = "$result Storage index mounted, $bossTitle! All documents accessible! 📂✨"
                    actionTag = "LOCAL_STORAGE"
                    repository.recordHabitAction("ACTION_STORAGE", "File access")
                }

                // 11. MEDIA & APPS
                is ParsedAction.YouTube -> {
                    val result = controller.openYouTube(parsedAction.query)
                    responseText = "$result Streaming YouTube right now, $bossTitle! Enjoy! 🚀💖"
                    actionTag = "YOUTUBE"
                    repository.recordHabitAction("ACTION_YOUTUBE", parsedAction.query ?: "YouTube")
                }
                is ParsedAction.Instagram -> {
                    val result = controller.openInstagram(parsedAction.query)
                    responseText = "$result Instagram launched, $bossTitle! Let's check out what's new! ✨"
                    actionTag = "INSTAGRAM"
                    repository.recordHabitAction("ACTION_INSTAGRAM", "Instagram")
                }
                is ParsedAction.TikTok -> {
                    val result = controller.openTikTok()
                    responseText = "$result TikTok feed initialized for you, $bossTitle! Have fun! 🎵✨"
                    actionTag = "TIKTOK"
                    repository.recordHabitAction("ACTION_TIKTOK", "TikTok")
                }
                is ParsedAction.Facebook -> {
                    val result = controller.openFacebook()
                    responseText = "$result Facebook feed launched, $bossTitle! 💬✨"
                    actionTag = "FACEBOOK"
                    repository.recordHabitAction("ACTION_FACEBOOK", "Facebook")
                }
                is ParsedAction.OpenApp -> {
                    val result = controller.openAnyApp(parsedAction.appName)
                    responseText = "$result Launching ${parsedAction.appName} right away, $bossTitle! ✨"
                    actionTag = "OPEN_APP_${parsedAction.appName}"
                    repository.recordHabitAction("ACTION_APP", parsedAction.appName)
                }

                // 12. ALARMS & TIMERS
                is ParsedAction.SetAlarm -> {
                    val result = controller.setAlarm(parsedAction.hour, parsedAction.minute, parsedAction.label)
                    responseText = "$result Alarm locked and confirmed, $bossTitle! I've got your back! ⏰💖"
                    actionTag = "ALARM"
                    repository.recordHabitAction("ACTION_ALARM", "Alarm %02d:%02d".format(parsedAction.hour, parsedAction.minute))
                }
                is ParsedAction.SetTimer -> {
                    val result = controller.setTimer(parsedAction.seconds, parsedAction.label)
                    responseText = "$result Countdown ticking, $bossTitle! Staying laser-focused with you! ⏱️🔥"
                    actionTag = "TIMER"
                    repository.recordHabitAction("ACTION_TIMER", "Timer ${parsedAction.seconds}s")
                }

                // 13. HYDRATION
                is ParsedAction.DrinkWater -> {
                    repository.logWaterIntake(parsedAction.amountMl)
                    val newTotal = _uiState.value.waterTotalMl + parsedAction.amountMl
                    responseText = "Hydration logged: ${parsedAction.amountMl} ml! Daily total is now $newTotal ml, $bossTitle! Keep glowing, energized, and hydrated! 💧💖"
                    actionTag = "WATER"
                }

                // 14. DIAGNOSTICS & HARDWARE
                is ParsedAction.SystemDiagnostics -> {
                    val tel = controller.getTelemetry()
                    responseText = "Diagnostics for $bossTitle $bossName: Battery is at ${tel.batteryPercent}%, RAM is smooth and clean at ${tel.ramUsedMb} of ${tel.ramTotalMb}MB, and you have ${tel.storageFreeGb}GB free! Ready for maximum power! 🚀⚡"
                    actionTag = "DIAGNOSTICS"
                }
                is ParsedAction.Flashlight -> {
                    val result = controller.toggleFlashlight(parsedAction.enabled)
                    responseText = "$result Illuminating the path for you, $bossTitle! ✨🔦"
                    actionTag = "FLASHLIGHT"
                    repository.recordHabitAction("ACTION_FLASHLIGHT", "Flashlight toggle")
                }
                is ParsedAction.WebSearch -> {
                    val result = controller.performWebSearch(parsedAction.query)
                    responseText = "$result Searching the global net for you, $bossTitle! 🌐✨"
                    actionTag = "WEB_SEARCH"
                    repository.recordHabitAction("ACTION_SEARCH", parsedAction.query)
                }
                is ParsedAction.WhatsApp -> {
                    val result = controller.openWhatsApp(parsedAction.message)
                    responseText = "$result WhatsApp communication ready, $bossTitle! 💌✨"
                    actionTag = "WHATSAPP"
                    repository.recordHabitAction("ACTION_WHATSAPP", "WhatsApp")
                }
                is ParsedAction.Camera -> {
                    val result = controller.openCamera()
                    responseText = "$result Optical camera array deployed, $bossTitle! Looking sharp! 📸✨"
                    actionTag = "CAMERA"
                    repository.recordHabitAction("ACTION_CAMERA", "Camera")
                }
                is ParsedAction.Calculator -> {
                    val result = controller.openCalculator()
                    responseText = "$result Mathematical calculation matrix online, $bossTitle! Calculating at lightspeed! 🧮⚡"
                    actionTag = "CALCULATOR"
                    repository.recordHabitAction("ACTION_CALCULATOR", "Calculator")
                }
                is ParsedAction.TimeCheck -> {
                    val now = java.text.SimpleDateFormat("h:mm a, EEEE, MMMM d", java.util.Locale.getDefault()).format(java.util.Date())
                    responseText = "It is $now, $bossTitle! What's our next big objective? ⏰✨"
                    actionTag = "TIME_CHECK"
                }

                // 15. CONVERSATIONAL & GEMINI AI ENGINE
                is ParsedAction.Conversational -> {
                    val tel = controller.getTelemetry()
                    val telemetryContext = "Battery: ${tel.batteryPercent}%, Charging: ${tel.isCharging}, Free Storage: ${tel.storageFreeGb}GB, RAM: ${tel.ramUsedMb}/${tel.ramTotalMb}MB, Wi-Fi: ${tel.isWifiConnected}, GodMode: ${_uiState.value.isGodMode}, Water Today: ${_uiState.value.waterTotalMl}ml, Time: ${java.text.SimpleDateFormat("h:mm a", java.util.Locale.getDefault()).format(java.util.Date())}"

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

                    if (geminiAction != null) {
                        executeMachineAction(geminiAction)
                    }
                    repository.recordHabitAction("QUERY_AI", rawCommand.take(30))
                }
            }

            // Save conversation turn to memory
            synchronized(conversationHistory) {
                conversationHistory.add(rawCommand to responseText)
                if (conversationHistory.size > 12) {
                    conversationHistory.removeAt(0)
                }
            }

            // Update UI & Telemetry
            _uiState.value = _uiState.value.copy(
                latestResponse = responseText,
                telemetry = controller.getTelemetry(),
                jarvisState = JarvisState.SPEAKING
            )

            // Speak response aloud
            voiceEngine.speak(responseText)

            // Log command in Room DB
            repository.logCommand(rawCommand, responseText, actionTag, isVoice)
        }
    }

    private fun executeMachineAction(actionTag: String) {
        when {
            actionTag.startsWith("[ACTION:NAVIGATE:") -> {
                val parts = actionTag.removePrefix("[ACTION:NAVIGATE:").removeSuffix("]").trim().split(":")
                val dest = parts.getOrNull(0) ?: "Central Park"
                val mode = parts.getOrNull(1) ?: "driving"
                calculateRoute(dest, mode)
                mapsAgent.launchNavigation(dest, mode)
            }
            actionTag.startsWith("[ACTION:PLACES:") -> {
                val q = actionTag.removePrefix("[ACTION:PLACES:").removeSuffix("]").trim()
                searchPlaces(q)
            }
            actionTag.startsWith("[ACTION:GODMODE:ON") -> toggleGodMode(true)
            actionTag.startsWith("[ACTION:GODMODE:OFF") -> toggleGodMode(false)
            actionTag.startsWith("[ACTION:RESEARCH:") -> {
                val topic = actionTag.removePrefix("[ACTION:RESEARCH:").removeSuffix("]").trim()
                startResearch(topic)
            }
            actionTag.startsWith("[ACTION:PROCESS:OPTIMIZE") -> optimizeProcesses()
            actionTag.startsWith("[ACTION:PROCESS:LIST") -> scanNativeDiagnostics()
            actionTag.startsWith("[ACTION:FILES:LIST") -> scanLocalFiles()
            actionTag.startsWith("[ACTION:STORAGE:BREAKDOWN") -> scanNativeDiagnostics()
            actionTag.startsWith("[ACTION:CACHE:CLEAR") -> clearAppCache()
            actionTag.startsWith("[ACTION:PERMISSIONS:CHECK") -> checkPermissions()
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
            actionTag.startsWith("[ACTION:OVERDRIVE") -> toggleOverdrive()
            actionTag.startsWith("[ACTION:STROBE") -> triggerStrobe()
            actionTag.startsWith("[ACTION:VOICE:STUDIO") -> toggleVoiceStudio(true)
            actionTag.startsWith("[ACTION:NOTE:") -> {
                val note = actionTag.removePrefix("[ACTION:NOTE:").removeSuffix("]").trim()
                if (note.isNotBlank()) saveTacticalNote(note)
            }
            actionTag.startsWith("[ACTION:BATTERY:STATUS") -> {
                val details = controller.getDetailedBatteryHealth()
                _uiState.value = _uiState.value.copy(latestResponse = details)
            }
        }
    }

    // ==========================================
    // USER ACTIONS FOR MAPS
    // ==========================================

    fun calculateRoute(destination: String, mode: String = "driving") {
        viewModelScope.launch(Dispatchers.IO) {
            val route = mapsAgent.calculateRoute(destination, mode)
            _uiState.value = _uiState.value.copy(currentRoute = route)
            val bossTitle = _uiState.value.bossProfile?.bossTitle ?: "Sir"
            val msg = "Route to ${route.destination} calculated: ${route.estimatedDuration} (${route.distanceFormatted}), $bossTitle."
            _uiState.value = _uiState.value.copy(latestResponse = msg)
            voiceEngine.speak(msg)
        }
    }

    fun searchPlaces(query: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val places = mapsAgent.searchPlaces(query)
            _uiState.value = _uiState.value.copy(currentPlaces = places)
            val bossTitle = _uiState.value.bossProfile?.bossTitle ?: "Sir"
            val msg = "Located ${places.size} destinations matching '$query', $bossTitle."
            _uiState.value = _uiState.value.copy(latestResponse = msg)
            voiceEngine.speak(msg)
        }
    }

    fun launchNavigation(destination: String, mode: String = "driving") {
        mapsAgent.launchNavigation(destination, mode)
    }

    fun openPlaceInMaps(placeName: String) {
        mapsAgent.openPlaceInGoogleMaps(placeName)
    }

    fun acquireLocation() {
        viewModelScope.launch(Dispatchers.IO) {
            val loc = mapsAgent.getLastKnownLocation()
            val bossTitle = _uiState.value.bossProfile?.bossTitle ?: "Sir"
            val msg = if (loc != null) {
                "GPS coordinates locked, $bossTitle: ${"%.4f".format(loc.latitude)}, ${"%.4f".format(loc.longitude)}."
            } else {
                "GPS satellite lock refreshed, $bossTitle."
            }
            _uiState.value = _uiState.value.copy(latestResponse = msg)
            voiceEngine.speak(msg)
        }
    }

    // ==========================================
    // USER ACTIONS FOR RESEARCH
    // ==========================================

    fun startResearch(topic: String) {
        if (topic.isBlank()) return
        val bossTitle = _uiState.value.bossProfile?.bossTitle ?: "Sir"
        val bossName = _uiState.value.bossProfile?.bossName ?: "Boss"
        val customKey = _uiState.value.bossProfile?.encryptedApiKey

        _uiState.value = _uiState.value.copy(jarvisState = JarvisState.PROCESSING)

        viewModelScope.launch(Dispatchers.IO) {
            val briefing = "Initiating deep research dossier on '$topic', $bossTitle."
            _uiState.value = _uiState.value.copy(latestResponse = briefing)
            voiceEngine.speak(briefing)

            val result = researchAgent.conductDeepResearch(
                topic = topic,
                bossName = bossName,
                bossTitle = bossTitle,
                customApiKey = customKey,
                isGodMode = _uiState.value.isGodMode
            )

            _uiState.value = _uiState.value.copy(
                currentResearch = result,
                jarvisState = JarvisState.SPEAKING,
                latestResponse = "Dossier complete: ${result.executiveSummary}"
            )
            voiceEngine.speak("Dossier complete for $topic, $bossTitle. ${result.executiveSummary}")
        }
    }

    fun vocalizeSummary(summary: String) {
        voiceEngine.speak(summary)
    }

    fun deleteDossier(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteDossier(id)
        }
    }

    // ==========================================
    // USER ACTIONS FOR GOD MODE & NATIVE CONTROLS
    // ==========================================

    fun toggleGodMode(enabled: Boolean) {
        controller.isGodModeActive = enabled
        _uiState.value = _uiState.value.copy(
            isGodMode = enabled,
            telemetry = controller.getTelemetry()
        )
        val bossTitle = _uiState.value.bossProfile?.bossTitle ?: "Sir"
        val msg = if (enabled) {
            "⚡ Mark 85 God Protocol fully engaged, $bossTitle. Compute throttles removed."
        } else {
            "God Protocol disengaged, $bossTitle. Standard operating safety restored."
        }
        _uiState.value = _uiState.value.copy(latestResponse = msg)
        voiceEngine.speak(msg)
    }

    fun optimizeProcesses() {
        viewModelScope.launch(Dispatchers.IO) {
            val res = controller.optimizeProcesses()
            scanNativeDiagnostics()
            val bossTitle = _uiState.value.bossProfile?.bossTitle ?: "Sir"
            val msg = "Process optimization complete, $bossTitle: Terminated ${res.terminatedProcessesCount} tasks and freed ${res.freedCacheFormatted}."
            _uiState.value = _uiState.value.copy(latestResponse = msg)
            voiceEngine.speak(msg)
        }
    }

    fun optimizeProcessesWithConsent() {
        val bossTitle = _uiState.value.bossProfile?.bossTitle ?: "Sir"
        _uiState.value = _uiState.value.copy(
            pendingConsent = PendingConsentAction(
                title = "TERMINATE BACKGROUND TASKS",
                description = "This action will kill inactive background application processes and purge application caches to boost available RAM.",
                onConfirm = {
                    optimizeProcesses()
                }
            )
        )
    }

    fun clearAppCache() {
        viewModelScope.launch(Dispatchers.IO) {
            val freed = controller.clearAppCache()
            scanNativeDiagnostics()
            val bossTitle = _uiState.value.bossProfile?.bossTitle ?: "Sir"
            val freedStr = "%.1f MB".format(freed / (1024.0 * 1024.0))
            val msg = "Temporary application cache cleared: $freedStr reclaimed, $bossTitle."
            _uiState.value = _uiState.value.copy(latestResponse = msg)
            voiceEngine.speak(msg)
        }
    }

    fun clearCacheWithConsent() {
        val bossTitle = _uiState.value.bossProfile?.bossTitle ?: "Sir"
        _uiState.value = _uiState.value.copy(
            pendingConsent = PendingConsentAction(
                title = "PURGE APP CACHE",
                description = "Clear all cached temporary voice assets, network buffers, and navigation geometry.",
                onConfirm = {
                    clearAppCache()
                }
            )
        )
    }

    fun scanLocalFiles() {
        viewModelScope.launch(Dispatchers.IO) {
            val files = controller.listLocalFiles()
            _uiState.value = _uiState.value.copy(localFiles = files)
            val bossTitle = _uiState.value.bossProfile?.bossTitle ?: "Sir"
            val msg = "Scanned ${files.size} local files, $bossTitle."
            _uiState.value = _uiState.value.copy(latestResponse = msg)
        }
    }

    fun checkPermissions() {
        viewModelScope.launch(Dispatchers.IO) {
            val perms = controller.checkAllPermissions()
            _uiState.value = _uiState.value.copy(permissionsList = perms)
        }
    }

    fun confirmPendingConsent() {
        val pending = _uiState.value.pendingConsent
        _uiState.value = _uiState.value.copy(pendingConsent = null)
        pending?.onConfirm?.invoke()
    }

    fun dismissPendingConsent() {
        _uiState.value = _uiState.value.copy(pendingConsent = null)
    }

    fun openLocalStorage() = controller.openLocalStorage()
    fun openWifiSettings() = controller.openWifiSettings()
    fun openInternetPanel() = controller.openInternetPanel()
    fun openBluetoothSettings() = controller.openBluetoothSettings()
    fun openDisplaySettings() = controller.openDisplaySettings()
    fun openAppPermissions() = controller.openAppPermissions()
    fun openBackgroundSettings() = controller.openBackgroundUsageSettings()
    fun toggleFlashlight() {
        controller.toggleFlashlight()
        _uiState.value = _uiState.value.copy(telemetry = controller.getTelemetry())
    }
    fun toggleMute() {
        controller.toggleMute()
        _uiState.value = _uiState.value.copy(telemetry = controller.getTelemetry())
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

    fun toggleVoiceStudio(visible: Boolean? = null) {
        val target = visible ?: !_uiState.value.isVoiceStudioVisible
        _uiState.value = _uiState.value.copy(isVoiceStudioVisible = target)
    }

    fun setVoicePitch(pitch: Float) {
        voiceEngine.setPitch(pitch)
    }

    fun setVoiceSpeechRate(rate: Float) {
        voiceEngine.setSpeechRate(rate)
    }

    fun selectVoicePreset(preset: VoicePreset) {
        voiceEngine.applyPreset(preset)
    }

    fun selectVoiceByName(name: String) {
        voiceEngine.selectVoiceByName(name)
    }

    fun testVoice() {
        val title = _uiState.value.bossProfile?.bossTitle ?: "Boss"
        voiceEngine.testVoice(title)
    }

    fun toggleOverdrive() {
        val msg = controller.toggleOverdrive()
        _uiState.value = _uiState.value.copy(
            isOverdriveActive = controller.isOverdriveActive,
            latestResponse = msg
        )
        voiceEngine.speak(msg)
    }

    fun triggerStrobe() {
        viewModelScope.launch {
            val title = _uiState.value.bossProfile?.bossTitle ?: "Boss"
            voiceEngine.speak("Deploying emergency strobe beacon, $title! 🚨")
            controller.strobeFlashlight()
        }
    }

    fun saveTacticalNote(note: String) {
        controller.saveTacticalNote(note)
        _uiState.value = _uiState.value.copy(tacticalNotes = controller.getTacticalNotes())
    }

    // AI Studio Dialog Controllers
    fun showGeminiChat(initialPrompt: String? = null) {
        _uiState.value = _uiState.value.copy(
            isGeminiChatVisible = true,
            initialGeminiChatPrompt = initialPrompt
        )
    }

    fun dismissGeminiChat() {
        _uiState.value = _uiState.value.copy(isGeminiChatVisible = false)
    }

    fun showCreativeStudio(tab: CreativeTab = CreativeTab.IMAGE_STUDIO, prompt: String? = null) {
        _uiState.value = _uiState.value.copy(
            isCreativeStudioVisible = true,
            creativeStudioTab = tab,
            creativeStudioPrompt = prompt
        )
    }

    fun dismissCreativeStudio() {
        _uiState.value = _uiState.value.copy(isCreativeStudioVisible = false)
    }

    fun showAudioTranscribe() {
        _uiState.value = _uiState.value.copy(isAudioTranscribeVisible = true)
    }

    fun dismissAudioTranscribe() {
        _uiState.value = _uiState.value.copy(isAudioTranscribeVisible = false)
    }

    fun showLiveVoice() {
        _uiState.value = _uiState.value.copy(isLiveVoiceVisible = true)
    }

    fun dismissLiveVoice() {
        _uiState.value = _uiState.value.copy(isLiveVoiceVisible = false)
    }

    fun showFirebaseAuth() {
        _uiState.value = _uiState.value.copy(isFirebaseAuthVisible = true)
    }

    fun dismissFirebaseAuth() {
        _uiState.value = _uiState.value.copy(isFirebaseAuthVisible = false)
    }

    fun showMapsGrounding(query: String? = null) {
        _uiState.value = _uiState.value.copy(
            isMapsGroundingVisible = true,
            initialMapsGroundingQuery = query
        )
    }

    fun dismissMapsGrounding() {
        _uiState.value = _uiState.value.copy(isMapsGroundingVisible = false)
    }

    override fun onCleared() {
        super.onCleared()
        voiceEngine.destroy()
    }
}
