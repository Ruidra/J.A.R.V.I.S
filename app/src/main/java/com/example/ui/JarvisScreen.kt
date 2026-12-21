package com.example.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.ArcReactorVisualizer
import com.example.ui.components.AiStudioDeck
import com.example.ui.components.AudioTranscribeDialog
import com.example.ui.components.BackgroundOrbControlWidget
import com.example.ui.components.ConsentDialog
import com.example.ui.components.CreativeStudioDialog
import com.example.ui.components.CreativeTab
import com.example.ui.components.DeviceCockpitWidget
import com.example.ui.components.FirebaseAuthDialog
import com.example.ui.components.FirstBootDialog
import com.example.ui.components.FocusGuardWidget
import com.example.ui.components.GeminiChatDialog
import com.example.ui.components.GodModeBanner
import com.example.ui.components.HabitInsightsWidget
import com.example.ui.components.HydrationWidget
import com.example.ui.components.JarvisState
import com.example.ui.components.LiveVoiceDialog
import com.example.ui.components.MapsGroundingDialog
import com.example.ui.components.MapsNavigationWidget
import com.example.ui.components.NativeControlHub
import com.example.ui.components.ResearchDossierWidget
import com.example.ui.components.TacticalPowerBar
import com.example.ui.components.TelemetryHeader
import com.example.ui.components.VoiceCommandBar
import com.example.ui.components.VoiceStudioDialog
import com.example.ui.theme.JarvisBackground
import com.example.ui.theme.JarvisBorder
import com.example.ui.theme.JarvisCyan
import com.example.ui.theme.JarvisCyanBright
import com.example.ui.theme.JarvisGodBackground
import com.example.ui.theme.JarvisGodBorder
import com.example.ui.theme.JarvisGodGold
import com.example.ui.theme.JarvisGold
import com.example.ui.theme.JarvisSurfaceVariant
import com.example.ui.theme.JarvisTeal
import com.example.ui.theme.JarvisTextPrimary
import com.example.ui.theme.JarvisTextSecondary

@Composable
fun JarvisScreen(
    viewModel: JarvisViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val scrollState = rememberLazyListState()
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshAutomationCapabilities()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Location permission request flow for real-time Google Maps
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (fineGranted || coarseGranted) {
            viewModel.acquireLocation()
        }
    }

    // Call & Contacts runtime permission launcher
    val callContactsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.onCallContactsPermissionsUpdated()
    }

    val screenBg = if (uiState.isGodMode) {
        Color(0xFF0D0306)
    } else {
        JarvisBackground
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(screenBg),
        containerColor = screenBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .windowInsetsPadding(WindowInsets.statusBars)
                .navigationBarsPadding()
        ) {
            LazyColumn(
                state = scrollState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Top Telemetry Header
                item {
                    TelemetryHeader(
                        bossName = uiState.bossProfile?.bossName ?: "Unassigned",
                        bossTitle = uiState.bossProfile?.bossTitle ?: "Sir",
                        telemetry = uiState.telemetry,
                        onOpenSettings = { viewModel.openSettingsDialog() },
                        modifier = Modifier.testTag("telemetry_header")
                    )
                }

                // 2. GOD MODE BANNER & OVERRIDE SWITCH
                item {
                    GodModeBanner(
                        isGodMode = uiState.isGodMode,
                        onToggleGodMode = { viewModel.toggleGodMode(it) },
                        modifier = Modifier.testTag("god_mode_banner")
                    )
                }

                // 3. Arc Reactor Visualizer & State Badge
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        ArcReactorVisualizer(
                            state = uiState.jarvisState,
                            speechVolume = uiState.speechVolume,
                            onClick = { viewModel.toggleListening() }
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // State Label
                        val (statusText, statusColor) = if (uiState.isGodMode) {
                            when (uiState.jarvisState) {
                                JarvisState.LISTENING -> "⚡ GOD MATRIX: LISTENING ⚡" to JarvisGodGold
                                JarvisState.PROCESSING -> "⚡ UNRESTRICTED NEURAL PROCESSING ⚡" to JarvisGodGold
                                JarvisState.SPEAKING -> "⚡ GOD SYNTHESIZER ACTIVE ⚡" to JarvisGodGold
                                JarvisState.IDLE -> "⚡ GOD PROTOCOL ARMED - UNRESTRICTED" to JarvisGodGold
                            }
                        } else {
                            when (uiState.jarvisState) {
                                JarvisState.LISTENING -> "VOICE STREAM ACTIVE - LISTENING" to JarvisGold
                                JarvisState.PROCESSING -> "NEURAL CORE PROCESSING" to JarvisCyanBright
                                JarvisState.SPEAKING -> "VOCALIZING RESPONSE" to JarvisTeal
                                JarvisState.IDLE -> "JARVIS ONLINE - TAP REACTOR TO SPEAK" to JarvisCyan
                            }
                        }

                        Text(
                            text = statusText,
                            color = statusColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 1.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("reactor_status_label")
                        )
                    }
                }

                // 4. Spoken Response / Transmission Display
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(JarvisSurfaceVariant)
                            .border(
                                1.dp,
                                if (uiState.isGodMode) JarvisGodGold.copy(alpha = 0.5f) else JarvisBorder,
                                RoundedCornerShape(16.dp)
                            )
                            .padding(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.ChatBubbleOutline,
                                    contentDescription = null,
                                    tint = if (uiState.isGodMode) JarvisGodGold else JarvisCyan,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(
                                    text = if (uiState.isGodMode) "GOD PROTOCOL TRANSMISSION" else "JARVIS TRANSMISSION",
                                    color = if (uiState.isGodMode) JarvisGodGold else JarvisCyan,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    letterSpacing = 0.5.sp
                                )
                            }
                            Text(
                                text = if (uiState.isGodMode) "QUANTUM LINK" else "ENCRYPTED",
                                color = if (uiState.isGodMode) JarvisGodGold else JarvisTeal,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = uiState.latestResponse,
                            color = JarvisTextPrimary,
                            fontSize = 13.sp,
                            fontFamily = FontFamily.Monospace,
                            lineHeight = 18.sp,
                            modifier = Modifier.testTag("latest_response_text")
                        )
                    }
                }

                // 5. Voice & Command Input Bar
                item {
                    VoiceCommandBar(
                        isListening = uiState.jarvisState == JarvisState.LISTENING,
                        onStartListening = { viewModel.startListening() },
                        onStopListening = { viewModel.stopListening() },
                        onSubmitCommand = { viewModel.processCommand(it, isVoice = false) },
                        modifier = Modifier.testTag("voice_command_bar")
                    )
                }

                // 5.1 Tactical Overdrive, Voice Studio, Strobe & Notes Bar
                item {
                    TacticalPowerBar(
                        isOverdriveActive = uiState.isOverdriveActive,
                        currentVoicePreset = uiState.currentVoicePreset,
                        tacticalNotes = uiState.tacticalNotes,
                        onToggleOverdrive = { viewModel.toggleOverdrive() },
                        onOpenVoiceStudio = { viewModel.toggleVoiceStudio(true) },
                        onTriggerStrobe = { viewModel.triggerStrobe() },
                        onSaveNote = { viewModel.saveTacticalNote(it) },
                        modifier = Modifier.testTag("tactical_power_bar")
                    )
                }

                // 5.15 Bangla Voice, Floating One-Click Orb, Human Control & Calling Center
                item {
                    BackgroundOrbControlWidget(
                        appLanguage = uiState.appLanguage,
                        isOverlayGranted = uiState.isOverlayGranted,
                        isFloatingOrbVisible = uiState.isFloatingOrbVisible,
                        isBackgroundRunning = uiState.isBackgroundServiceRunning,
                        isAutoRunBoot = uiState.isAutoRunOnBoot,
                        isAccessibilityConnected = uiState.isAccessibilityConnected,
                        hasCallAndContactsPermission = uiState.hasCallAndContactsPermission,
                        contacts = uiState.contacts,
                        isGodMode = uiState.isGodMode,
                        onSelectLanguage = { viewModel.selectLanguage(it) },
                        onToggleFloatingOrb = { viewModel.toggleFloatingOrb() },
                        onToggleBackgroundService = { viewModel.toggleBackgroundService(it) },
                        onToggleAutoRunBoot = { viewModel.setAutoRunOnBoot(it) },
                        onOpenAccessibilitySettings = { viewModel.openAccessibilitySettings() },
                        onRequestCallContactsPermission = {
                            callContactsPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.CALL_PHONE,
                                    Manifest.permission.READ_CONTACTS
                                )
                            )
                        },
                        onCallTarget = { viewModel.callTarget(it) },
                        onRunHumanCommand = { viewModel.processCommand(it, isVoice = false) }
                    )
                }

                // 5.18 Focus Guard Pro (Pomodoro + Distraction Shield + App Blocker)
                item {
                    FocusGuardWidget(
                        focusState = uiState.focusGuardState,
                        blockableApps = uiState.blockableApps,
                        isAccessibilityConnected = uiState.isAccessibilityConnected,
                        onSelectProfile = { viewModel.selectFocusProfile(it) },
                        onSelectDuration = { viewModel.setFocusDuration(it) },
                        onToggleStrictMode = { viewModel.setFocusStrictMode(it) },
                        onStartFocus = { viewModel.startFocusSession() },
                        onStopFocus = { viewModel.stopFocusSession() },
                        onToggleBlockedApp = { viewModel.toggleBlockedApp(it) },
                        onOpenAccessibilitySettings = { viewModel.openAccessibilitySettings() }
                    )
                }

                // 5.2 Flagship Neural Genesis & Cloud Matrix Deck
                item {
                    AiStudioDeck(
                        isGodMode = uiState.isGodMode,
                        onOpenGeminiChat = { viewModel.showGeminiChat() },
                        onOpenImageStudio = { viewModel.showCreativeStudio(CreativeTab.IMAGE_STUDIO) },
                        onOpenVeoVideo = { viewModel.showCreativeStudio(CreativeTab.VEO_VIDEO) },
                        onOpenLyriaMusic = { viewModel.showCreativeStudio(CreativeTab.LYRIA_MUSIC) },
                        onOpenLiveVoice = { viewModel.showLiveVoice() },
                        onOpenAudioTranscribe = { viewModel.showAudioTranscribe() },
                        onOpenMapsGrounding = { viewModel.showMapsGrounding() },
                        onOpenFirebaseCloud = { viewModel.showFirebaseAuth() }
                    )
                }

                // 6. REAL-TIME GOOGLE MAPS INTELLIGENCE & NAVIGATION
                item {
                    MapsNavigationWidget(
                        currentRoute = uiState.currentRoute,
                        currentPlaces = uiState.currentPlaces,
                        isGodMode = uiState.isGodMode,
                        onSearchPlaces = { viewModel.searchPlaces(it) },
                        onCalculateRoute = { dest, mode -> viewModel.calculateRoute(dest, mode) },
                        onLaunchNavigation = { dest, mode -> viewModel.launchNavigation(dest, mode) },
                        onOpenPlaceInMaps = { viewModel.openPlaceInMaps(it) },
                        onAcquireLocation = {
                            locationPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        },
                        modifier = Modifier.testTag("maps_navigation_section")
                    )
                }

                // 7. DEEP RESEARCH DOSSIER ENGINE
                item {
                    ResearchDossierWidget(
                        currentResearch = uiState.currentResearch,
                        savedDossiers = uiState.savedDossiers,
                        isGodMode = uiState.isGodMode,
                        onStartResearch = { viewModel.startResearch(it) },
                        onVocalizeSummary = { viewModel.vocalizeSummary(it) },
                        onDeleteDossier = { viewModel.deleteDossier(it) },
                        modifier = Modifier.testTag("research_dossier_section")
                    )
                }

                // 8. NATIVE DEVICE SUBSYSTEMS & MOBILE CONTROLS
                item {
                    NativeControlHub(
                        telemetry = uiState.telemetry,
                        storageBreakdown = uiState.storageBreakdown,
                        localFiles = uiState.localFiles,
                        runningProcesses = uiState.runningProcesses,
                        permissionsList = uiState.permissionsList,
                        isGodMode = uiState.isGodMode,
                        onSetVolume = { viewModel.setVolume(it) },
                        onToggleMute = { viewModel.toggleMute() },
                        onOpenWifi = { viewModel.openWifiSettings() },
                        onOpenInternetPanel = { viewModel.openInternetPanel() },
                        onOpenBluetooth = { viewModel.openBluetoothSettings() },
                        onOpenDisplaySettings = { viewModel.openDisplaySettings() },
                        onToggleFlashlight = { viewModel.toggleFlashlight() },
                        onOpenStorage = { viewModel.openLocalStorage() },
                        onScanFiles = { viewModel.scanLocalFiles() },
                        onOptimizeProcesses = { viewModel.optimizeProcessesWithConsent() },
                        onClearCache = { viewModel.clearCacheWithConsent() },
                        onOpenPermissions = { viewModel.openAppPermissions() },
                        onOpenBackgroundSettings = { viewModel.openBackgroundSettings() },
                        onSetAlarm = { h, m -> viewModel.controller.setAlarm(h, m, "Jarvis Alarm") },
                        onSetTimer = { sec -> viewModel.controller.setTimer(sec, "Jarvis Timer") },
                        modifier = Modifier.testTag("native_control_hub_section")
                    )
                }

                // 9. Quick Media & App Launcher Cockpit
                item {
                    DeviceCockpitWidget(
                        currentVolume = uiState.telemetry.volumePercent,
                        onSetVolume = { viewModel.setVolume(it) },
                        onOpenWifi = { viewModel.openWifiSettings() },
                        onOpenPermissions = { viewModel.openAppPermissions() },
                        onOpenStorage = { viewModel.openLocalStorage() },
                        onOpenYouTube = { viewModel.controller.openYouTube() },
                        onOpenInstagram = { viewModel.controller.openInstagram() },
                        onOpenTikTok = { viewModel.controller.openTikTok() },
                        onOpenFacebook = { viewModel.controller.openFacebook() },
                        onOpenWhatsApp = { viewModel.controller.openWhatsApp() },
                        onToggleFlashlight = { viewModel.toggleFlashlight() },
                        onOpenBluetooth = { viewModel.openBluetoothSettings() },
                        onOpenCamera = { viewModel.controller.openCamera() },
                        onOpenCalculator = { viewModel.controller.openCalculator() },
                        isFlashlightOn = uiState.telemetry.isFlashlightActive,
                        onSetAlarm = { viewModel.controller.setAlarm(7, 0, "Jarvis Alarm") },
                        onSetTimer = { viewModel.controller.setTimer(300, "5 Min Timer") },
                        modifier = Modifier.testTag("device_cockpit")
                    )
                }

                // 10. Hydration Protocol Widget
                item {
                    HydrationWidget(
                        waterTotalMl = uiState.waterTotalMl,
                        onLogWater = { viewModel.logWater(it) },
                        onTriggerVoiceReminder = { viewModel.triggerWaterReminder() },
                        modifier = Modifier.testTag("hydration_widget")
                    )
                }

                // 11. Neural Habit Learning Widget
                item {
                    HabitInsightsWidget(
                        habitCount = uiState.habits.size,
                        suggestions = uiState.suggestions,
                        onExecuteSuggestion = { viewModel.processCommand(it, isVoice = false) },
                        modifier = Modifier.testTag("habit_widget")
                    )
                }

                // 12. Command Protocol History Log
                if (uiState.logs.isNotEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(JarvisSurfaceVariant)
                                .border(1.dp, JarvisBorder, RoundedCornerShape(16.dp))
                                .padding(14.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.History,
                                    contentDescription = null,
                                    tint = if (uiState.isGodMode) JarvisGodGold else JarvisCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(
                                    text = "COMMAND PROTOCOL LOGS",
                                    color = if (uiState.isGodMode) JarvisGodGold else JarvisCyan,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    letterSpacing = 0.5.sp
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            uiState.logs.take(5).forEach { log ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "> ${log.command}",
                                        color = if (uiState.isGodMode) JarvisGodGold else JarvisCyanBright,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    Text(
                                        text = log.response,
                                        color = JarvisTextSecondary,
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace,
                                        maxLines = 2
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // User Security Consent Dialog for Sensitive Native Actions
            uiState.pendingConsent?.let { consent ->
                ConsentDialog(
                    title = consent.title,
                    description = consent.description,
                    bossTitle = uiState.bossProfile?.bossTitle ?: "Sir",
                    onConfirm = { viewModel.confirmPendingConsent() },
                    onDismiss = { viewModel.dismissPendingConsent() }
                )
            }

            // First Boot / Settings Dialog
            if (uiState.isFirstBootRequired || uiState.showSettingsDialog) {
                FirstBootDialog(
                    onSaveBossProfile = { name, title, passcode, apiKey, details ->
                        viewModel.saveBossProfile(name, title, passcode, apiKey, details)
                    },
                    initialName = uiState.bossProfile?.bossName ?: "",
                    initialTitle = uiState.bossProfile?.bossTitle ?: "Sir",
                    initialDetails = uiState.bossProfile?.bossDetails ?: "",
                    isUpdateMode = !uiState.isFirstBootRequired,
                    onDismiss = { viewModel.closeSettingsDialog() }
                )
            }

            // Voice & Personality Studio Dialog
            if (uiState.isVoiceStudioVisible) {
                VoiceStudioDialog(
                    currentPreset = uiState.currentVoicePreset,
                    currentLanguage = uiState.appLanguage,
                    pitch = uiState.voicePitch,
                    speechRate = uiState.voiceSpeechRate,
                    availableVoices = uiState.availableVoices,
                    selectedVoiceName = uiState.selectedVoiceName,
                    onSelectPreset = { viewModel.selectVoicePreset(it) },
                    onSelectLanguage = { viewModel.selectLanguage(it) },
                    onSetPitch = { viewModel.setVoicePitch(it) },
                    onSetSpeechRate = { viewModel.setVoiceSpeechRate(it) },
                    onSelectVoiceByName = { viewModel.selectVoiceByName(it) },
                    onTestVoice = { viewModel.testVoice() },
                    onDismiss = { viewModel.toggleVoiceStudio(false) }
                )
            }

            // Gemini Multi-Turn Intelligence Hub
            if (uiState.isGeminiChatVisible) {
                GeminiChatDialog(
                    initialPrompt = uiState.initialGeminiChatPrompt,
                    bossName = uiState.bossProfile?.bossName ?: "Boss",
                    bossTitle = uiState.bossProfile?.bossTitle ?: "Sir",
                    customEncryptedApiKey = uiState.bossProfile?.encryptedApiKey,
                    onSpeak = { viewModel.voiceEngine.speak(it) },
                    onDismiss = { viewModel.dismissGeminiChat() }
                )
            }

            // Creative Genesis Studio (Image, Veo 3 Video, Lyria Music)
            if (uiState.isCreativeStudioVisible) {
                CreativeStudioDialog(
                    initialTab = uiState.creativeStudioTab,
                    initialPrompt = uiState.creativeStudioPrompt,
                    bossTitle = uiState.bossProfile?.bossTitle ?: "Sir",
                    customEncryptedApiKey = uiState.bossProfile?.encryptedApiKey,
                    onSaveNote = { viewModel.saveTacticalNote(it) },
                    onDismiss = { viewModel.dismissCreativeStudio() }
                )
            }

            // Live Voice Realtime Dialog (gemini-3.1-flash-live-preview)
            if (uiState.isLiveVoiceVisible) {
                LiveVoiceDialog(
                    bossName = uiState.bossProfile?.bossName ?: "Boss",
                    bossTitle = uiState.bossProfile?.bossTitle ?: "Sir",
                    customEncryptedApiKey = uiState.bossProfile?.encryptedApiKey,
                    onSpeak = { viewModel.voiceEngine.speak(it) },
                    onDismiss = { viewModel.dismissLiveVoice() }
                )
            }

            // Audio Transcribe Dialog (gemini-3.5-transcribe)
            if (uiState.isAudioTranscribeVisible) {
                AudioTranscribeDialog(
                    bossTitle = uiState.bossProfile?.bossTitle ?: "Sir",
                    customEncryptedApiKey = uiState.bossProfile?.encryptedApiKey,
                    onExecuteCommand = { cmd -> viewModel.processCommand(cmd, isVoice = true) },
                    onDismiss = { viewModel.dismissAudioTranscribe() }
                )
            }

            // Firebase Auth & Cloud Firestore Persistence
            if (uiState.isFirebaseAuthVisible) {
                FirebaseAuthDialog(
                    bossName = uiState.bossProfile?.bossName ?: "Boss",
                    bossTitle = uiState.bossProfile?.bossTitle ?: "Sir",
                    hydrationMl = uiState.waterTotalMl,
                    onDismiss = { viewModel.dismissFirebaseAuth() }
                )
            }

            // Google Maps Grounding Matrix (gemini-3.5-flash with googleMaps tool)
            if (uiState.isMapsGroundingVisible) {
                MapsGroundingDialog(
                    initialQuery = uiState.initialMapsGroundingQuery,
                    bossTitle = uiState.bossProfile?.bossTitle ?: "Sir",
                    customEncryptedApiKey = uiState.bossProfile?.encryptedApiKey,
                    onDismiss = { viewModel.dismissMapsGrounding() }
                )
            }
        }
    }
}
