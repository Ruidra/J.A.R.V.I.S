package com.example.ui

import android.app.Application
import android.content.Context
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.BossProfileEntity
import com.example.data.db.CommandLogEntity
import com.example.data.db.HabitEntity
import com.example.data.db.ResearchDossierEntity
import com.example.domain.AppLanguage
import com.example.domain.BlockableAppInfo
import com.example.domain.ContactEntry
import com.example.domain.FocusGuardState
import com.example.domain.FocusProfile
import com.example.domain.HabitLearningEngine
import com.example.domain.HabitSuggestion
import com.example.domain.JarvisAutomationBridge
import com.example.domain.JarvisRuntimeCore
import com.example.domain.LocalFileInfo
import com.example.domain.PermissionStatusInfo
import com.example.domain.PlaceInfo
import com.example.domain.ResearchResult
import com.example.domain.RouteInfo
import com.example.domain.RunningProcessInfo
import com.example.domain.StorageBreakdownInfo
import com.example.domain.SystemTelemetry
import com.example.domain.UiNavigationEvent
import com.example.domain.VoiceOption
import com.example.domain.VoicePreset
import com.example.service.JarvisBackgroundService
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
    val latestResponse: String = "হ্যালো বস! আমি জার্ভিস — বাংলা ও ইংরেজি দুই ভাষাতেই আমি কথা বলতে, কল করতে এবং পুরো ফোন চালাতে তৈরি! 💖✨",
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
    val appLanguage: AppLanguage = AppLanguage.BILINGUAL,
    val voicePitch: Float = 1.25f,
    val voiceSpeechRate: Float = 1.12f,
    val availableVoices: List<VoiceOption> = emptyList(),
    val selectedVoiceName: String? = null,
    val isOverdriveActive: Boolean = false,
    val tacticalNotes: List<String> = emptyList(),
    // Background, Floating Orb, Human Accessibility, Calling & Focus Guard
    val isOverlayGranted: Boolean = false,
    val isFloatingOrbVisible: Boolean = false,
    val isBackgroundServiceRunning: Boolean = false,
    val isAutoRunOnBoot: Boolean = true,
    val isAccessibilityConnected: Boolean = false,
    val hasCallAndContactsPermission: Boolean = false,
    val contacts: List<ContactEntry> = emptyList(),
    val focusGuardState: FocusGuardState = FocusGuardState(),
    val blockableApps: List<BlockableAppInfo> = emptyList(),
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

    private val runtimeCore = JarvisRuntimeCore.getInstance(application)
    private val bgPrefs = application.getSharedPreferences("jarvis_background_prefs", Context.MODE_PRIVATE)

    val controller = runtimeCore.controller
    val voiceEngine = runtimeCore.voiceEngine
    val mapsAgent = runtimeCore.mapsAgent
    val researchAgent = runtimeCore.researchAgent
    private val repository = runtimeCore.repository
    private val focusGuardManager = runtimeCore.focusGuardManager
    private val contactController = runtimeCore.contactController

    private val _uiState = MutableStateFlow(
        JarvisUiState(
            telemetry = controller.getTelemetry(),
            isAutoRunOnBoot = bgPrefs.getBoolean("auto_run_on_boot", true),
            focusGuardState = focusGuardManager.state.value
        )
    )
    val uiState: StateFlow<JarvisUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.bossProfile.collect { profile ->
                val isFirstBoot = profile == null || !profile.isConfigured
                _uiState.value = _uiState.value.copy(
                    bossProfile = profile,
                    isFirstBootRequired = isFirstBoot
                )
                if (isFirstBoot) {
                    delay(800)
                    voiceEngine.speak("হ্যালো! আমি জার্ভিস। আপনার নাম ও পরিচয় সেট করুন, বস!")
                }
            }
        }

        viewModelScope.launch {
            repository.habits.collect { habits ->
                val suggestions = HabitLearningEngine.generateContextualSuggestions(
                    habits = habits,
                    telemetry = _uiState.value.telemetry,
                    waterTotalTodayMl = _uiState.value.waterTotalMl,
                    bossTitle = _uiState.value.bossProfile?.bossTitle ?: "Sir"
                )
                _uiState.value = _uiState.value.copy(habits = habits, suggestions = suggestions)
            }
        }

        viewModelScope.launch {
            repository.getTodayWaterLogs().collect { logs ->
                _uiState.value = _uiState.value.copy(waterTotalMl = logs.sumOf { it.amountMl })
            }
        }

        viewModelScope.launch {
            repository.recentLogs.collect { logs ->
                _uiState.value = _uiState.value.copy(logs = logs)
            }
        }

        viewModelScope.launch {
            repository.observeAllDossiers().collect { dossiers ->
                _uiState.value = _uiState.value.copy(savedDossiers = dossiers)
            }
        }

        viewModelScope.launch {
            runtimeCore.jarvisState.collect { st ->
                _uiState.value = _uiState.value.copy(jarvisState = st)
            }
        }

        viewModelScope.launch {
            runtimeCore.latestResponse.collect { resp ->
                _uiState.value = _uiState.value.copy(latestResponse = resp)
            }
        }

        viewModelScope.launch {
            voiceEngine.audioVolumeLevel.collect { vol ->
                _uiState.value = _uiState.value.copy(speechVolume = vol)
            }
        }

        viewModelScope.launch {
            voiceEngine.appLanguage.collect { lang ->
                _uiState.value = _uiState.value.copy(appLanguage = lang)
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

        viewModelScope.launch {
            focusGuardManager.state.collect { fgState ->
                _uiState.value = _uiState.value.copy(focusGuardState = fgState)
            }
        }

        viewModelScope.launch {
            JarvisAutomationBridge.isAccessibilityConnected.collect { connected ->
                _uiState.value = _uiState.value.copy(isAccessibilityConnected = connected)
            }
        }

        viewModelScope.launch {
            JarvisAutomationBridge.isOverlayGranted.collect { granted ->
                _uiState.value = _uiState.value.copy(isOverlayGranted = granted)
            }
        }

        viewModelScope.launch {
            JarvisAutomationBridge.isBackgroundServiceRunning.collect { running ->
                _uiState.value = _uiState.value.copy(isBackgroundServiceRunning = running)
            }
        }

        viewModelScope.launch {
            JarvisAutomationBridge.isFloatingOrbVisible.collect { visible ->
                _uiState.value = _uiState.value.copy(isFloatingOrbVisible = visible)
            }
        }

        viewModelScope.launch {
            runtimeCore.uiEvents.collect { event ->
                when (event) {
                    is UiNavigationEvent.OpenVoiceStudio -> _uiState.value = _uiState.value.copy(isVoiceStudioVisible = true)
                    is UiNavigationEvent.OpenGeminiChat -> showGeminiChat(event.initialPrompt)
                    is UiNavigationEvent.OpenCreativeStudio -> showCreativeStudio(event.tab, event.prompt)
                    is UiNavigationEvent.OpenAudioTranscribe -> showAudioTranscribe()
                    is UiNavigationEvent.OpenLiveVoice -> showLiveVoice()
                    is UiNavigationEvent.OpenFirebaseAuth -> showFirebaseAuth()
                    is UiNavigationEvent.OpenMapsGrounding -> showMapsGrounding(event.query)
                    is UiNavigationEvent.UpdateRoute -> _uiState.value = _uiState.value.copy(currentRoute = event.route)
                    is UiNavigationEvent.UpdatePlaces -> _uiState.value = _uiState.value.copy(currentPlaces = event.places)
                    is UiNavigationEvent.UpdateResearch -> _uiState.value = _uiState.value.copy(currentResearch = event.research)
                    is UiNavigationEvent.RefreshDiagnostics -> scanNativeDiagnostics()
                }
            }
        }

        scanNativeDiagnostics()
        refreshAutomationCapabilities()
    }

    fun scanNativeDiagnostics() {
        viewModelScope.launch(Dispatchers.IO) {
            val storage = controller.getStorageBreakdown()
            val files = controller.listLocalFiles()
            val procs = controller.getRunningProcesses()
            val perms = controller.checkAllPermissions()
            val notes = controller.getTacticalNotes()
            val apps = focusGuardManager.getInstallableBlockApps()
            val contacts = contactController.getAllContacts()
            _uiState.value = _uiState.value.copy(
                storageBreakdown = storage,
                localFiles = files,
                runningProcesses = procs,
                permissionsList = perms,
                tacticalNotes = notes,
                isOverdriveActive = controller.isOverdriveActive,
                isGodMode = controller.isGodModeActive,
                telemetry = controller.getTelemetry(),
                blockableApps = apps,
                contacts = contacts,
                hasCallAndContactsPermission = contactController.hasCallPermission() && contactController.hasContactsPermission()
            )
        }
    }

    fun refreshAutomationCapabilities() {
        val ctx = getApplication<Application>()
        JarvisAutomationBridge.refreshSystemCapabilities(ctx)
        viewModelScope.launch(Dispatchers.IO) {
            val hasPerm = contactController.hasCallPermission() && contactController.hasContactsPermission()
            val contacts = if (contactController.hasContactsPermission()) contactController.getAllContacts() else emptyList()
            val apps = focusGuardManager.getInstallableBlockApps()
            _uiState.value = _uiState.value.copy(
                hasCallAndContactsPermission = hasPerm,
                contacts = contacts,
                blockableApps = apps,
                isOverlayGranted = Settings.canDrawOverlays(ctx),
                isAccessibilityConnected = JarvisAutomationBridge.humanController != null ||
                    JarvisAutomationBridge.isAccessibilityServiceEnabledInSettings(ctx)
            )
        }
    }

    // ====================================================
    // BANGLA, FLOATING ORB, BACKGROUND, ACCESSIBILITY, CALLS, FOCUS GUARD
    // ====================================================

    fun selectLanguage(lang: AppLanguage) {
        voiceEngine.setAppLanguage(lang)
        val msg = when (lang) {
            AppLanguage.BANGLA -> "বাংলা মোড চালু হয়েছে, বস! এখন বাংলায় বলুন বা লিখুন! 💖"
            AppLanguage.ENGLISH -> "English voice mode active, Boss! ✨"
            AppLanguage.BILINGUAL -> "স্মার্ট বাংলা + English দুই ভাষাই চালু আছে! 🚀"
        }
        runtimeCore.setLatestResponse(msg)
        voiceEngine.speak(msg)
    }

    fun toggleFloatingOrb() {
        val ctx = getApplication<Application>()
        if (!Settings.canDrawOverlays(ctx)) {
            JarvisAutomationBridge.openOverlayPermissionSettings(ctx)
            return
        }
        if (_uiState.value.isFloatingOrbVisible) {
            JarvisBackgroundService.start(ctx, showOrb = false)
        } else {
            JarvisBackgroundService.start(ctx, showOrb = true)
            val msg = if (voiceEngine.isBanglaPreferred()) {
                "ফ্লোটিং বাটন স্ক্রিনে চালু হয়েছে! এখন অ্যাপ বন্ধ করলেও এক ক্লিকেই আমাকে পাবেন! ✨"
            } else {
                "Floating J.A.R.V.I.S. Orb active! Tap it anytime on any screen! ✨"
            }
            runtimeCore.setLatestResponse(msg)
            voiceEngine.speak(msg)
        }
    }

    fun toggleBackgroundService(enabled: Boolean) {
        val ctx = getApplication<Application>()
        if (enabled) {
            JarvisBackgroundService.start(ctx, showOrb = Settings.canDrawOverlays(ctx))
        } else {
            JarvisBackgroundService.stop(ctx)
        }
    }

    fun setAutoRunOnBoot(enabled: Boolean) {
        bgPrefs.edit().putBoolean("auto_run_on_boot", enabled).apply()
        _uiState.value = _uiState.value.copy(isAutoRunOnBoot = enabled)
    }

    fun openAccessibilitySettings() {
        JarvisAutomationBridge.openAccessibilitySettings(getApplication())
    }

    fun onCallContactsPermissionsUpdated() {
        refreshAutomationCapabilities()
    }

    fun callTarget(target: String) {
        if (target.isBlank()) return
        runtimeCore.processCommand("কল করো $target", isVoice = false)
    }

    fun selectFocusProfile(profile: FocusProfile) {
        focusGuardManager.selectProfile(profile)
    }

    fun setFocusDuration(minutes: Int) {
        focusGuardManager.setDurationMinutes(minutes)
    }

    fun setFocusStrictMode(enabled: Boolean) {
        focusGuardManager.setStrictMode(enabled)
    }

    fun startFocusSession() {
        val mins = _uiState.value.focusGuardState.durationMinutes
        focusGuardManager.startFocusSession(mins)
        val msg = if (voiceEngine.isBanglaPreferred()) {
            "$mins মিনিটের ফোকাস গার্ড চালু হয়েছে, বস! মন দিয়ে কাজ করুন, আমি পাহারা দিচ্ছি! 🛡️✨"
        } else {
            "Focus Guard active for $mins minutes! Distracting apps are shielded! 🛡️✨"
        }
        runtimeCore.setLatestResponse(msg)
        voiceEngine.speak(msg)
    }

    fun stopFocusSession() {
        val stopped = focusGuardManager.stopFocusSession(forceOverride = false)
        val msg = if (stopped) {
            if (voiceEngine.isBanglaPreferred()) "ফোকাস গার্ড সেশন বন্ধ করা হয়েছে, বস!" else "Focus Guard session ended, Boss."
        } else {
            if (voiceEngine.isBanglaPreferred()) "স্ট্রিক্ট মোড লক আছে! সময় শেষ না হওয়া পর্যন্ত বন্ধ করা যাবে না! 🔒" else "Strict Mode is locked until timer completes! 🔒"
        }
        runtimeCore.setLatestResponse(msg)
        voiceEngine.speak(msg)
    }

    fun toggleBlockedApp(packageName: String) {
        focusGuardManager.togglePackageBlocked(packageName)
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.value = _uiState.value.copy(blockableApps = focusGuardManager.getInstallableBlockApps())
        }
    }

    // ====================================================
    // CORE COMMAND & SUBSYSTEM ACTIONS
    // ====================================================

    fun startListening() = runtimeCore.startListening()
    fun stopListening() = runtimeCore.stopListening()
    fun toggleListening() = runtimeCore.toggleListening()
    fun processCommand(rawCommand: String, isVoice: Boolean = true) = runtimeCore.processCommand(rawCommand, isVoice)

    fun calculateRoute(destination: String, mode: String = "driving") {
        viewModelScope.launch(Dispatchers.IO) {
            val route = mapsAgent.calculateRoute(destination, mode)
            _uiState.value = _uiState.value.copy(currentRoute = route)
            val bossTitle = _uiState.value.bossProfile?.bossTitle ?: "Sir"
            val msg = "Route to ${route.destination} calculated: ${route.estimatedDuration} (${route.distanceFormatted}), $bossTitle."
            runtimeCore.setLatestResponse(msg)
            voiceEngine.speak(msg)
        }
    }

    fun searchPlaces(query: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val places = mapsAgent.searchPlaces(query)
            _uiState.value = _uiState.value.copy(currentPlaces = places)
            val bossTitle = _uiState.value.bossProfile?.bossTitle ?: "Sir"
            val msg = "Located ${places.size} destinations matching '$query', $bossTitle."
            runtimeCore.setLatestResponse(msg)
            voiceEngine.speak(msg)
        }
    }

    fun launchNavigation(destination: String, mode: String = "driving") = mapsAgent.launchNavigation(destination, mode)
    fun openPlaceInMaps(placeName: String) = mapsAgent.openPlaceInGoogleMaps(placeName)

    fun acquireLocation() {
        viewModelScope.launch(Dispatchers.IO) {
            val loc = mapsAgent.getLastKnownLocation()
            val bossTitle = _uiState.value.bossProfile?.bossTitle ?: "Sir"
            val msg = if (loc != null) {
                "GPS coordinates locked, $bossTitle: ${"%.4f".format(loc.latitude)}, ${"%.4f".format(loc.longitude)}."
            } else {
                "GPS satellite lock refreshed, $bossTitle."
            }
            runtimeCore.setLatestResponse(msg)
            voiceEngine.speak(msg)
        }
    }

    fun startResearch(topic: String) {
        if (topic.isBlank()) return
        val bossTitle = _uiState.value.bossProfile?.bossTitle ?: "Sir"
        val bossName = _uiState.value.bossProfile?.bossName ?: "Boss"
        val customKey = _uiState.value.bossProfile?.encryptedApiKey
        runtimeCore.setJarvisState(JarvisState.PROCESSING)

        viewModelScope.launch(Dispatchers.IO) {
            val briefing = "Initiating deep research dossier on '$topic', $bossTitle."
            runtimeCore.setLatestResponse(briefing)
            voiceEngine.speak(briefing)

            val result = researchAgent.conductDeepResearch(
                topic = topic,
                bossName = bossName,
                bossTitle = bossTitle,
                customApiKey = customKey,
                isGodMode = _uiState.value.isGodMode
            )

            _uiState.value = _uiState.value.copy(currentResearch = result)
            runtimeCore.setJarvisState(JarvisState.SPEAKING)
            val summaryMsg = "Dossier complete: ${result.executiveSummary}"
            runtimeCore.setLatestResponse(summaryMsg)
            voiceEngine.speak("Dossier complete for $topic, $bossTitle. ${result.executiveSummary}")
        }
    }

    fun vocalizeSummary(summary: String) = voiceEngine.speak(summary)
    fun deleteDossier(id: Long) { viewModelScope.launch(Dispatchers.IO) { repository.deleteDossier(id) } }

    fun toggleGodMode(enabled: Boolean) {
        controller.isGodModeActive = enabled
        runtimeCore.isGodMode = enabled
        _uiState.value = _uiState.value.copy(isGodMode = enabled, telemetry = controller.getTelemetry())
        val bossTitle = _uiState.value.bossProfile?.bossTitle ?: "Sir"
        val msg = if (enabled) {
            "⚡ Mark 85 God Protocol fully engaged, $bossTitle. Compute throttles removed."
        } else {
            "God Protocol disengaged, $bossTitle. Standard operating safety restored."
        }
        runtimeCore.setLatestResponse(msg)
        voiceEngine.speak(msg)
    }

    fun optimizeProcesses() {
        viewModelScope.launch(Dispatchers.IO) {
            val res = controller.optimizeProcesses()
            scanNativeDiagnostics()
            val bossTitle = _uiState.value.bossProfile?.bossTitle ?: "Sir"
            val msg = "Process optimization complete, $bossTitle: Terminated ${res.terminatedProcessesCount} tasks and freed ${res.freedCacheFormatted}."
            runtimeCore.setLatestResponse(msg)
            voiceEngine.speak(msg)
        }
    }

    fun optimizeProcessesWithConsent() {
        _uiState.value = _uiState.value.copy(
            pendingConsent = PendingConsentAction(
                title = "TERMINATE BACKGROUND TASKS",
                description = "This action will kill inactive background application processes and purge application caches to boost available RAM.",
                onConfirm = { optimizeProcesses() }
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
            runtimeCore.setLatestResponse(msg)
            voiceEngine.speak(msg)
        }
    }

    fun clearCacheWithConsent() {
        _uiState.value = _uiState.value.copy(
            pendingConsent = PendingConsentAction(
                title = "PURGE APP CACHE",
                description = "Clear all cached temporary voice assets, network buffers, and navigation geometry.",
                onConfirm = { clearAppCache() }
            )
        )
    }

    fun scanLocalFiles() {
        viewModelScope.launch(Dispatchers.IO) {
            val files = controller.listLocalFiles()
            _uiState.value = _uiState.value.copy(localFiles = files)
            val bossTitle = _uiState.value.bossProfile?.bossTitle ?: "Sir"
            runtimeCore.setLatestResponse("Scanned ${files.size} local files, $bossTitle.")
        }
    }

    fun checkPermissions() {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.value = _uiState.value.copy(permissionsList = controller.checkAllPermissions())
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
        val reminderSpeech = if (voiceEngine.isBanglaPreferred()) {
            "$bossTitle, এক গ্লাস পানি খাওয়ার সময় হয়েছে! সুস্থ থাকতে নিয়মিত পানি খান! 💧💖"
        } else {
            "Hydration protocol alert, $bossTitle: It is time for a glass of water."
        }
        runtimeCore.setLatestResponse(reminderSpeech)
        voiceEngine.speak(reminderSpeech)
    }

    fun logWater(amountMl: Int) {
        viewModelScope.launch {
            repository.logWaterIntake(amountMl)
            val bossTitle = _uiState.value.bossProfile?.bossTitle ?: "Sir"
            val msg = if (voiceEngine.isBanglaPreferred()) {
                "+$amountMl মিলি পানি যোগ হয়েছে, $bossTitle! আজ মোট ${_uiState.value.waterTotalMl + amountMl} মিলি। 💧"
            } else {
                "+$amountMl ml logged, $bossTitle. Total today is ${_uiState.value.waterTotalMl + amountMl} ml."
            }
            runtimeCore.setLatestResponse(msg)
            voiceEngine.speak(msg)
        }
    }

    fun saveBossProfile(name: String, title: String, passcode: String, apiKey: String, details: String) {
        viewModelScope.launch {
            repository.saveBossProfile(name, title, passcode, apiKey, details)
            _uiState.value = _uiState.value.copy(isFirstBootRequired = false, showSettingsDialog = false)
            val greeting = if (voiceEngine.isBanglaPreferred()) {
                "স্বাগতম $title $name! আমি জার্ভিস, এখন বাংলা ও ইংরেজি দুই ভাষাতেই আপনার জন্য পুরোপুরি তৈরি! 💖✨"
            } else {
                "Identity bonded successfully. Welcome back, $title $name. Jarvis mobile systems are fully operational."
            }
            runtimeCore.setLatestResponse(greeting)
            voiceEngine.speak(greeting)
        }
    }

    fun openSettingsDialog() { _uiState.value = _uiState.value.copy(showSettingsDialog = true) }
    fun closeSettingsDialog() { _uiState.value = _uiState.value.copy(showSettingsDialog = false) }

    fun setVolume(percentage: Int) {
        val result = controller.setVolume(percentage)
        _uiState.value = _uiState.value.copy(telemetry = controller.getTelemetry())
        runtimeCore.setLatestResponse(result)
    }

    fun toggleVoiceStudio(visible: Boolean? = null) {
        _uiState.value = _uiState.value.copy(isVoiceStudioVisible = visible ?: !_uiState.value.isVoiceStudioVisible)
    }

    fun setVoicePitch(pitch: Float) = voiceEngine.setPitch(pitch)
    fun setVoiceSpeechRate(rate: Float) = voiceEngine.setSpeechRate(rate)
    fun selectVoicePreset(preset: VoicePreset) = voiceEngine.applyPreset(preset)
    fun selectVoiceByName(name: String) = voiceEngine.selectVoiceByName(name)
    fun testVoice() = voiceEngine.testVoice(_uiState.value.bossProfile?.bossTitle ?: "Boss")

    fun toggleOverdrive() {
        val msg = controller.toggleOverdrive()
        _uiState.value = _uiState.value.copy(isOverdriveActive = controller.isOverdriveActive)
        runtimeCore.setLatestResponse(msg)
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

    fun showGeminiChat(initialPrompt: String? = null) {
        _uiState.value = _uiState.value.copy(isGeminiChatVisible = true, initialGeminiChatPrompt = initialPrompt)
    }
    fun dismissGeminiChat() { _uiState.value = _uiState.value.copy(isGeminiChatVisible = false) }

    fun showCreativeStudio(tab: CreativeTab = CreativeTab.IMAGE_STUDIO, prompt: String? = null) {
        _uiState.value = _uiState.value.copy(
            isCreativeStudioVisible = true,
            creativeStudioTab = tab,
            creativeStudioPrompt = prompt
        )
    }
    fun dismissCreativeStudio() { _uiState.value = _uiState.value.copy(isCreativeStudioVisible = false) }

    fun showAudioTranscribe() { _uiState.value = _uiState.value.copy(isAudioTranscribeVisible = true) }
    fun dismissAudioTranscribe() { _uiState.value = _uiState.value.copy(isAudioTranscribeVisible = false) }

    fun showLiveVoice() { _uiState.value = _uiState.value.copy(isLiveVoiceVisible = true) }
    fun dismissLiveVoice() { _uiState.value = _uiState.value.copy(isLiveVoiceVisible = false) }

    fun showFirebaseAuth() { _uiState.value = _uiState.value.copy(isFirebaseAuthVisible = true) }
    fun dismissFirebaseAuth() { _uiState.value = _uiState.value.copy(isFirebaseAuthVisible = false) }

    fun showMapsGrounding(query: String? = null) {
        _uiState.value = _uiState.value.copy(isMapsGroundingVisible = true, initialMapsGroundingQuery = query)
    }
    fun dismissMapsGrounding() { _uiState.value = _uiState.value.copy(isMapsGroundingVisible = false) }
}
