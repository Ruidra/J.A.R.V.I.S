package com.example.domain

import android.content.Context
import android.os.Build
import com.example.data.api.GeminiClient
import com.example.data.db.BossProfileEntity
import com.example.data.db.JarvisDatabase
import com.example.data.db.JarvisRepository
import com.example.ui.components.CreativeTab
import com.example.ui.components.JarvisState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed class UiNavigationEvent {
    object OpenVoiceStudio : UiNavigationEvent()
    data class OpenGeminiChat(val initialPrompt: String?) : UiNavigationEvent()
    data class OpenCreativeStudio(val tab: CreativeTab, val prompt: String?) : UiNavigationEvent()
    object OpenAudioTranscribe : UiNavigationEvent()
    object OpenLiveVoice : UiNavigationEvent()
    object OpenFirebaseAuth : UiNavigationEvent()
    data class OpenMapsGrounding(val query: String) : UiNavigationEvent()
    data class UpdateRoute(val route: RouteInfo) : UiNavigationEvent()
    data class UpdatePlaces(val places: List<PlaceInfo>) : UiNavigationEvent()
    data class UpdateResearch(val research: ResearchResult) : UiNavigationEvent()
    object RefreshDiagnostics : UiNavigationEvent()
}

class JarvisRuntimeCore private constructor(private val appContext: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val controller = JarvisController(appContext)
    val voiceEngine = JarvisVoiceEngine(appContext)
    val contactController = ContactPhoneController(appContext)
    val focusGuardManager = FocusGuardManager.getInstance(appContext)
    val mapsAgent = MapsNavigationAgent(appContext)
    val repository: JarvisRepository
    val researchAgent: ResearchAgent

    private val conversationHistory = mutableListOf<Pair<String, String>>()

    @Volatile
    var currentBossProfile: BossProfileEntity? = null

    @Volatile
    var isGodMode: Boolean = false

    @Volatile
    var waterTotalTodayMl: Int = 0

    private val _jarvisState = MutableStateFlow(JarvisState.IDLE)
    val jarvisState: StateFlow<JarvisState> = _jarvisState.asStateFlow()

    private val _latestResponse = MutableStateFlow(
        "হ্যালো বস! আমি জার্ভিস — বাংলা ও ইংরেজি দুই ভাষাতেই আমি কথা বলতে, কল করতে এবং পুরো ফোন চালাতে তৈরি! 💖✨"
    )
    val latestResponse: StateFlow<String> = _latestResponse.asStateFlow()

    private val _lastRecognizedCommand = MutableStateFlow("")
    val lastRecognizedCommand: StateFlow<String> = _lastRecognizedCommand.asStateFlow()

    private val _uiEvents = MutableSharedFlow<UiNavigationEvent>(extraBufferCapacity = 16)
    val uiEvents: SharedFlow<UiNavigationEvent> = _uiEvents.asSharedFlow()

    init {
        val db = JarvisDatabase.getInstance(appContext)
        repository = JarvisRepository(db.jarvisDao())
        researchAgent = ResearchAgent(repository)

        scope.launch {
            repository.bossProfile.collect { profile ->
                currentBossProfile = profile
            }
        }

        scope.launch {
            repository.getTodayWaterLogs().collect { logs ->
                waterTotalTodayMl = logs.sumOf { it.amountMl }
            }
        }

        scope.launch {
            voiceEngine.isSpeaking.collect { speaking ->
                if (speaking) {
                    _jarvisState.value = JarvisState.SPEAKING
                } else if (_jarvisState.value == JarvisState.SPEAKING) {
                    _jarvisState.value = JarvisState.IDLE
                }
            }
        }

        scope.launch {
            voiceEngine.isListening.collect { listening ->
                if (listening) {
                    _jarvisState.value = JarvisState.LISTENING
                } else if (_jarvisState.value == JarvisState.LISTENING) {
                    _jarvisState.value = JarvisState.IDLE
                }
            }
        }

        focusGuardManager.onFocusAlertCallback = { msg ->
            _latestResponse.value = msg
            voiceEngine.speak(msg)
        }
    }

    fun startListening() {
        voiceEngine.startListening(
            onResult = { recognizedText ->
                _lastRecognizedCommand.value = recognizedText
                processCommand(recognizedText, isVoice = true)
            },
            onError = { err ->
                _latestResponse.value = err
                _jarvisState.value = JarvisState.IDLE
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

    fun setLatestResponse(msg: String) {
        _latestResponse.value = msg
    }

    fun setJarvisState(state: JarvisState) {
        _jarvisState.value = state
    }

    fun processCommand(rawCommand: String, isVoice: Boolean = true) {
        if (rawCommand.isBlank()) return
        _lastRecognizedCommand.value = rawCommand

        val bossTitle = currentBossProfile?.bossTitle ?: "Boss"
        val bossName = currentBossProfile?.bossName ?: "Commander"
        val bossNotes = currentBossProfile?.bossDetails ?: ""
        val encryptedApiKey = currentBossProfile?.encryptedApiKey
        val preferBangla = voiceEngine.isBanglaPreferred() || OfflineCommandParser.containsBangla(rawCommand)

        _jarvisState.value = JarvisState.PROCESSING

        scope.launch {
            val parsedAction = OfflineCommandParser.parse(rawCommand)
            var responseText = ""
            var actionTag: String? = null

            when (parsedAction) {
                // ======================================================
                // LANGUAGE SWITCH
                // ======================================================
                is ParsedAction.SwitchLanguage -> {
                    val targetLang = when (parsedAction.languageCode) {
                        "bn" -> AppLanguage.BANGLA
                        "en" -> AppLanguage.ENGLISH
                        else -> AppLanguage.BILINGUAL
                    }
                    voiceEngine.setAppLanguage(targetLang)
                    responseText = when (targetLang) {
                        AppLanguage.BANGLA -> "ঠিক আছে $bossTitle! এখন থেকে আমি মিষ্টি বাংলায় কথা বলবো এবং আপনার সব বাংলা কমান্ড শুনবো! 💖✨"
                        AppLanguage.ENGLISH -> "Switched to English voice & recognition mode, $bossTitle! Ready at full power! ✨"
                        AppLanguage.BILINGUAL -> "স্মার্ট বাংলা + ইংরেজি মোড চালু হয়েছে, $bossTitle! যেকোনো ভাষায় বলুন! 💖🚀"
                    }
                    actionTag = "LANG_${targetLang.id}"
                }

                // ======================================================
                // FLOATING ORB
                // ======================================================
                is ParsedAction.ShowFloatingOrb -> {
                    responseText = if (preferBangla) {
                        "ফ্লোটিং জার্ভিস বাটন স্ক্রিনে চালু করা হচ্ছে, $bossTitle! এক ক্লিকেই আমাকে ডাকতে পারবেন! ✨"
                    } else {
                        "Activating the floating J.A.R.V.I.S. orb on your screen, $bossTitle! ✨"
                    }
                    actionTag = "FLOATING_ORB"
                    try {
                        val intent = android.content.Intent().apply {
                            setClassName(appContext.packageName, "com.example.service.JarvisBackgroundService")
                            action = "ACTION_START_ORB"
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            appContext.startForegroundService(intent)
                        } else {
                            appContext.startService(intent)
                        }
                    } catch (_: Exception) {}
                }

                // ======================================================
                // PHONE CALLING & CONTACTS
                // ======================================================
                is ParsedAction.CallContact -> {
                    when (val res = contactController.placeCall(parsedAction.target, preferBangla)) {
                        is CallDispatchResult.Success -> responseText = res.message
                        is CallDispatchResult.NeedsPermission -> responseText = res.message
                        is CallDispatchResult.NotFound -> responseText = res.message
                    }
                    actionTag = "CALL_${parsedAction.target}"
                    repository.recordHabitAction("ACTION_CALL", parsedAction.target)
                }

                // ======================================================
                // FOCUS GUARD PRO
                // ======================================================
                is ParsedAction.FocusGuardControl -> {
                    if (parsedAction.enable) {
                        val profile = parsedAction.profile ?: focusGuardManager.state.value.profile
                        focusGuardManager.startFocusSession(parsedAction.durationMinutes, profile)
                        val accConnected = JarvisAutomationBridge.humanController != null
                        responseText = if (preferBangla) {
                            val accHint = if (!accConnected) " (অ্যাপ ব্লকিং অটো চালু করতে Accessibility পারমিশন অন করুন)" else ""
                            "ফোকাস গার্ড চালু হয়েছে ${parsedAction.durationMinutes} মিনিটের জন্য, $bossTitle! বিভ্রান্তিকর অ্যাপ এখন লক থাকবে! 🛡️✨$accHint"
                        } else {
                            "Focus Guard engaged for ${parsedAction.durationMinutes} minutes (${profile.title}), $bossTitle! Distracting apps are shielded! 🛡️"
                        }
                        actionTag = "FOCUS_ON_${parsedAction.durationMinutes}"
                    } else {
                        val stopped = focusGuardManager.stopFocusSession(forceOverride = false)
                        responseText = if (stopped) {
                            if (preferBangla) "ফোকাস গার্ড সেশন বন্ধ করা হয়েছে, $bossTitle! ✨"
                            else "Focus Guard deactivated, $bossTitle."
                        } else {
                            if (preferBangla) "স্ট্রিক্ট মোড চালু আছে, $bossTitle! সময় শেষ না হওয়া পর্যন্ত ফোকাস মোড লক থাকবে! 🔒"
                            else "Strict Mode is active, $bossTitle! Focus Guard cannot be turned off early."
                        }
                        actionTag = "FOCUS_OFF"
                    }
                }

                is ParsedAction.BlockApp -> {
                    val blockedName = focusGuardManager.blockAppByName(parsedAction.appName)
                    responseText = if (blockedName != null) {
                        if (preferBangla) "$blockedName অ্যাপটি ফোকাস গার্ড ব্লক লিস্টে যোগ করা হয়েছে, $bossTitle! 🛡️"
                        else "Added $blockedName to Focus Guard block list, $bossTitle! 🛡️"
                    } else {
                        if (preferBangla) "'${parsedAction.appName}' অ্যাপটি খুঁজে পাওয়া যায়নি।"
                        else "Could not locate '${parsedAction.appName}' to block."
                    }
                    actionTag = "BLOCK_APP_${parsedAction.appName}"
                }

                // ======================================================
                // HUMAN-LIKE DEVICE AUTOMATION (ACCESSIBILITY SERVICE)
                // ======================================================
                is ParsedAction.UiHome -> {
                    val ok = JarvisAutomationBridge.humanController?.performGlobalHome() == true
                    responseText = humanActionMsg(ok, preferBangla, "হোম স্ক্রিনে যাচ্ছি, $bossTitle! 🏠", "Going to Home Screen, $bossTitle! 🏠")
                    actionTag = "UI_HOME"
                }
                is ParsedAction.UiBack -> {
                    val ok = JarvisAutomationBridge.humanController?.performGlobalBack() == true
                    responseText = humanActionMsg(ok, preferBangla, "পেছনে ফিরে যাচ্ছি, $bossTitle!", "Going back, $bossTitle!")
                    actionTag = "UI_BACK"
                }
                is ParsedAction.UiRecents -> {
                    val ok = JarvisAutomationBridge.humanController?.performGlobalRecents() == true
                    responseText = humanActionMsg(ok, preferBangla, "রিসেন্ট অ্যাপগুলো দেখাচ্ছি, $bossTitle!", "Opening recent apps, $bossTitle!")
                    actionTag = "UI_RECENTS"
                }
                is ParsedAction.UiNotifications -> {
                    val ok = JarvisAutomationBridge.humanController?.performGlobalNotifications() == true
                    responseText = humanActionMsg(ok, preferBangla, "নোটিফিকেশন প্যানেল নামাচ্ছি, $bossTitle!", "Opening notifications panel, $bossTitle!")
                    actionTag = "UI_NOTIFICATIONS"
                }
                is ParsedAction.UiQuickSettings -> {
                    val ok = JarvisAutomationBridge.humanController?.performGlobalQuickSettings() == true
                    responseText = humanActionMsg(ok, preferBangla, "কুইক সেটিংস খুলছি, $bossTitle!", "Opening Quick Settings, $bossTitle!")
                    actionTag = "UI_QUICK_SETTINGS"
                }
                is ParsedAction.UiScreenshot -> {
                    val ok = JarvisAutomationBridge.humanController?.performGlobalScreenshot() == true
                    responseText = humanActionMsg(ok, preferBangla, "স্ক্রিনশট তুলে ফেলেছি, $bossTitle! 📸✨", "Screenshot captured, $bossTitle! 📸✨")
                    actionTag = "UI_SCREENSHOT"
                }
                is ParsedAction.UiLockScreen -> {
                    val ok = JarvisAutomationBridge.humanController?.performGlobalLockScreen() == true
                    responseText = humanActionMsg(ok, preferBangla, "ফোনের স্ক্রিন লক করছি, $bossTitle! 🔒", "Locking phone screen, $bossTitle! 🔒")
                    actionTag = "UI_LOCK"
                }
                is ParsedAction.UiScroll -> {
                    val ok = JarvisAutomationBridge.humanController?.scroll(parsedAction.direction) == true
                    val bnMsg = when (parsedAction.direction) {
                        "up" -> "উপরে স্ক্রল করছি, $bossTitle! ⬆️"
                        "left" -> "বামে স্লাইড করছি, $bossTitle! ⬅️"
                        "right" -> "ডানে স্লাইড করছি, $bossTitle! ➡️"
                        else -> "নিচে স্ক্রল করছি, $bossTitle! ⬇️"
                    }
                    responseText = humanActionMsg(ok, preferBangla, bnMsg, "Scrolling ${parsedAction.direction}, $bossTitle!")
                    actionTag = "UI_SCROLL_${parsedAction.direction}"
                }
                is ParsedAction.UiTap -> {
                    val human = JarvisAutomationBridge.humanController
                    if (human == null) {
                        responseText = accessibilityRequiredMsg(preferBangla)
                    } else {
                        val tapped = human.tapByText(parsedAction.targetText)
                        responseText = if (tapped) {
                            if (preferBangla) "'${parsedAction.targetText}' বাটনে ট্যাপ করেছি, $bossTitle! 👆✨"
                            else "Tapped on '${parsedAction.targetText}', $bossTitle! 👆✨"
                        } else {
                            if (preferBangla) "স্ক্রিনে '${parsedAction.targetText}' লেখাটি খুঁজে পাইনি, $bossTitle।"
                            else "Couldn't find '${parsedAction.targetText}' visible on screen, $bossTitle."
                        }
                    }
                    actionTag = "UI_TAP_${parsedAction.targetText}"
                }
                is ParsedAction.UiTypeText -> {
                    val human = JarvisAutomationBridge.humanController
                    if (human == null) {
                        responseText = accessibilityRequiredMsg(preferBangla)
                    } else {
                        val typed = human.typeText(parsedAction.text)
                        responseText = if (typed) {
                            if (preferBangla) "লিখে দিয়েছি: '${parsedAction.text}', $bossTitle! ⌨️✨"
                            else "Typed '${parsedAction.text}', $bossTitle! ⌨️✨"
                        } else {
                            if (preferBangla) "কোনো লেখার বক্স সিলেক্ট করা নেই, $bossTitle। আগে ইনপুট বক্সে ট্যাপ করুন!"
                            else "No editable text field found on screen, $bossTitle."
                        }
                    }
                    actionTag = "UI_TYPE"
                }
                is ParsedAction.UiReadScreen -> {
                    val human = JarvisAutomationBridge.humanController
                    if (human == null) {
                        responseText = accessibilityRequiredMsg(preferBangla)
                    } else {
                        val summary = human.readScreenSummary()
                        responseText = if (summary.isBlank()) {
                            if (preferBangla) "স্ক্রিনে পড়ার মতো কোনো টেক্সট পাওয়া যায়নি।" else "No readable text detected on screen."
                        } else {
                            if (preferBangla) "স্ক্রিনে দেখা যাচ্ছে: $summary" else "Screen content: $summary"
                        }
                    }
                    actionTag = "UI_READ_SCREEN"
                }

                // ======================================================
                // EXISTING NATIVE CONTROLS & AI SUITES
                // ======================================================
                is ParsedAction.VoiceStudio -> {
                    _uiEvents.tryEmit(UiNavigationEvent.OpenVoiceStudio)
                    responseText = if (preferBangla) {
                        "ভয়েস ও পার্সোনালিটি স্টুডিও চালু হয়েছে, $bossTitle! আমার গলার মিষ্টি স্বর ও ভাষা এখান থেকে সেট করুন! 💖✨"
                    } else {
                        "Voice & Personality Studio activated, $bossTitle! Tune my pitch, rate, or language right here! ✨💖"
                    }
                    actionTag = "VOICE_STUDIO"
                }

                is ParsedAction.Overdrive -> {
                    val boostMsg = controller.toggleOverdrive()
                    _uiEvents.tryEmit(UiNavigationEvent.RefreshDiagnostics)
                    responseText = if (preferBangla) {
                        "হাইপার ওভারড্রাইভ চালু! ব্যাকগ্রাউন্ড র‍্যাম ক্লিন করে ফোন সুপার ফাস্ট করা হয়েছে, $bossTitle! 🚀⚡"
                    } else {
                        "$boostMsg Everything is locked and primed at maximum power, $bossTitle! 🚀⚡"
                    }
                    actionTag = "OVERDRIVE"
                }

                is ParsedAction.FlashlightStrobe -> {
                    responseText = if (preferBangla) {
                        "ইমারজেন্সি ফ্ল্যাশলাইট সিগন্যাল চালু করছি, $bossTitle! 🚨✨"
                    } else {
                        "Emergency optical strobe beacon engaged, $bossTitle! 🚨✨"
                    }
                    actionTag = "STROBE"
                    scope.launch { controller.strobeFlashlight() }
                }

                is ParsedAction.SaveNote -> {
                    controller.saveTacticalNote(parsedAction.note)
                    _uiEvents.tryEmit(UiNavigationEvent.RefreshDiagnostics)
                    responseText = if (preferBangla) {
                        "নোট সেভ করা হয়েছে, $bossTitle: '${parsedAction.note.take(60)}'! 📝💖"
                    } else {
                        "Tactical note saved: '${parsedAction.note.take(60)}'!"
                    }
                    actionTag = "SAVE_NOTE"
                }

                is ParsedAction.BatteryHealth -> {
                    responseText = controller.getDetailedBatteryHealth()
                    actionTag = "BATTERY_HEALTH"
                }

                is ParsedAction.CreateImage -> {
                    _uiEvents.tryEmit(UiNavigationEvent.OpenCreativeStudio(CreativeTab.IMAGE_STUDIO, parsedAction.prompt))
                    responseText = if (preferBangla) {
                        "'${parsedAction.prompt}'-এর ছবি তৈরি করতে ইমেজ স্টুডিও খুলছি, $bossTitle! ✨🎨"
                    } else {
                        "Opening Creative Genesis Image Studio for '${parsedAction.prompt}', $bossTitle! ✨🎨"
                    }
                    actionTag = "CREATE_IMAGE"
                }

                is ParsedAction.GenerateVideo -> {
                    _uiEvents.tryEmit(UiNavigationEvent.OpenCreativeStudio(CreativeTab.VEO_VIDEO, parsedAction.prompt))
                    responseText = "Engaging Veo 3 Video Engine for '${parsedAction.prompt}', $bossTitle! 🎬🚀"
                    actionTag = "VEO_VIDEO"
                }

                is ParsedAction.GenerateMusic -> {
                    _uiEvents.tryEmit(UiNavigationEvent.OpenCreativeStudio(CreativeTab.LYRIA_MUSIC, parsedAction.prompt))
                    responseText = "Launching Lyria 3 Music Composer for '${parsedAction.prompt}', $bossTitle! 🎵✨"
                    actionTag = "LYRIA_MUSIC"
                }

                is ParsedAction.TranscribeAudio -> {
                    _uiEvents.tryEmit(UiNavigationEvent.OpenAudioTranscribe)
                    responseText = "Audio transcription interface engaged, $bossTitle! 🎙️"
                    actionTag = "TRANSCRIBE_AUDIO"
                }

                is ParsedAction.GeminiChat -> {
                    _uiEvents.tryEmit(UiNavigationEvent.OpenGeminiChat(parsedAction.initialPrompt))
                    responseText = "Gemini Intelligence Hub online, $bossTitle! ✨"
                    actionTag = "GEMINI_CHAT"
                }

                is ParsedAction.LiveVoice -> {
                    _uiEvents.tryEmit(UiNavigationEvent.OpenLiveVoice)
                    responseText = "Live bidirectional audio channel open, $bossTitle! 🎙️⚡"
                    actionTag = "LIVE_VOICE"
                }

                is ParsedAction.CloudSync -> {
                    _uiEvents.tryEmit(UiNavigationEvent.OpenFirebaseAuth)
                    responseText = "Firebase Cloud Matrix opened, $bossTitle! ☁️"
                    actionTag = "FIREBASE_CLOUD"
                }

                is ParsedAction.MapsGrounding -> {
                    _uiEvents.tryEmit(UiNavigationEvent.OpenMapsGrounding(parsedAction.query))
                    responseText = "Querying Google Maps Grounding for '${parsedAction.query}', $bossTitle! 🗺️"
                    actionTag = "MAPS_GROUNDING"
                }

                is ParsedAction.GodMode -> {
                    controller.isGodModeActive = parsedAction.enable
                    isGodMode = parsedAction.enable
                    _uiEvents.tryEmit(UiNavigationEvent.RefreshDiagnostics)
                    responseText = if (parsedAction.enable) {
                        if (preferBangla) "মার্ক ৮৫ গড মোড চালু হয়েছে, $bossTitle! সর্বোচ্চ শক্তিতে কাজ করছি! ⚡🚀"
                        else "Mark 85 Supreme God Protocol engaged, $bossTitle! ⚡🚀"
                    } else {
                        if (preferBangla) "গড মোড বন্ধ করে সাধারণ মোডে ফিরে এসেছি, $bossTitle! ✨"
                        else "God Protocol disengaged, $bossTitle. ✨"
                    }
                    actionTag = if (parsedAction.enable) "GOD_MODE_ON" else "GOD_MODE_OFF"
                }

                is ParsedAction.Research -> {
                    val result = researchAgent.conductDeepResearch(
                        topic = parsedAction.topic,
                        bossName = bossName,
                        bossTitle = bossTitle,
                        customApiKey = encryptedApiKey,
                        isGodMode = isGodMode
                    )
                    _uiEvents.tryEmit(UiNavigationEvent.UpdateResearch(result))
                    responseText = "Research complete for '${parsedAction.topic}', $bossTitle. ${result.executiveSummary.take(180)}..."
                    actionTag = "RESEARCH_${parsedAction.topic}"
                }

                is ParsedAction.NavigateTo -> {
                    val route = mapsAgent.calculateRoute(parsedAction.destination, parsedAction.mode)
                    _uiEvents.tryEmit(UiNavigationEvent.UpdateRoute(route))
                    mapsAgent.launchNavigation(parsedAction.destination, parsedAction.mode)
                    responseText = if (preferBangla) {
                        "${route.destination}-এর রাস্তা গুগল ম্যাপে খুলে দিয়েছি, $bossTitle! সময় লাগবে প্রায় ${route.estimatedDuration}। 🗺️"
                    } else {
                        "Route plotted to ${route.destination}, $bossTitle. Estimated transit: ${route.estimatedDuration}."
                    }
                    actionTag = "NAVIGATE_${parsedAction.destination}"
                }

                is ParsedAction.SearchPlaces -> {
                    val places = mapsAgent.searchPlaces(parsedAction.query)
                    _uiEvents.tryEmit(UiNavigationEvent.UpdatePlaces(places))
                    responseText = "Found ${places.size} places for '${parsedAction.query}', $bossTitle."
                    actionTag = "PLACES_${parsedAction.query}"
                }

                is ParsedAction.CurrentLocation -> {
                    val loc = mapsAgent.getLastKnownLocation()
                    responseText = if (loc != null) {
                        "GPS Fix: ${"%.4f".format(loc.latitude)}, ${"%.4f".format(loc.longitude)}, $bossTitle."
                    } else {
                        "Acquiring GPS telemetry, $bossTitle."
                    }
                    actionTag = "CURRENT_LOCATION"
                }

                is ParsedAction.OptimizeProcesses -> {
                    val res = controller.optimizeProcesses()
                    _uiEvents.tryEmit(UiNavigationEvent.RefreshDiagnostics)
                    responseText = if (preferBangla) {
                        "র‍্যাম অপটিমাইজ সম্পন্ন! ${res.terminatedProcessesCount}টি ব্যাকগ্রাউন্ড প্রসেস বন্ধ করে ${res.freedCacheFormatted} ক্যাশ খালি করেছি, $bossTitle! ⚡"
                    } else {
                        "Terminated ${res.terminatedProcessesCount} background tasks and freed ${res.freedCacheFormatted}, $bossTitle."
                    }
                    actionTag = "OPTIMIZE_PROCESSES"
                }

                is ParsedAction.ListProcesses -> {
                    val procs = controller.getRunningProcesses()
                    _uiEvents.tryEmit(UiNavigationEvent.RefreshDiagnostics)
                    responseText = "Active background processes: ${procs.size}, $bossTitle."
                    actionTag = "LIST_PROCESSES"
                }

                is ParsedAction.ListFiles -> {
                    val files = controller.listLocalFiles()
                    _uiEvents.tryEmit(UiNavigationEvent.RefreshDiagnostics)
                    responseText = "Located ${files.size} accessible local files, $bossTitle."
                    actionTag = "LIST_FILES"
                }

                is ParsedAction.StorageBreakdown -> {
                    val storage = controller.getStorageBreakdown()
                    _uiEvents.tryEmit(UiNavigationEvent.RefreshDiagnostics)
                    responseText = if (preferBangla) {
                        "আপনার ফোনে ${storage.freeDeviceGb} GB স্টোরেজ খালি আছে, মোট ${storage.totalDeviceGb} GB-র মধ্যে, $bossTitle!"
                    } else {
                        "Storage: ${storage.freeDeviceGb} GB free out of ${storage.totalDeviceGb} GB, $bossTitle."
                    }
                    actionTag = "STORAGE_BREAKDOWN"
                }

                is ParsedAction.ClearCache -> {
                    val freed = controller.clearAppCache()
                    _uiEvents.tryEmit(UiNavigationEvent.RefreshDiagnostics)
                    val freedStr = "%.1f MB".format(freed / (1024.0 * 1024.0))
                    responseText = if (preferBangla) "ক্যাশ পরিষ্কার করে $freedStr খালি করা হয়েছে, $bossTitle!" else "Cleared $freedStr of cache, $bossTitle."
                    actionTag = "CLEAR_CACHE"
                }

                is ParsedAction.CheckPermissions -> {
                    val perms = controller.checkAllPermissions()
                    val granted = perms.count { it.isGranted }
                    _uiEvents.tryEmit(UiNavigationEvent.RefreshDiagnostics)
                    responseText = "$granted of ${perms.size} core permissions granted, $bossTitle."
                    actionTag = "CHECK_PERMISSIONS"
                }

                is ParsedAction.AppPermissions -> {
                    controller.openAppPermissions()
                    responseText = if (preferBangla) "অ্যাপ পারমিশন সেটিংস খুলছি, $bossTitle।" else "Opening app permissions, $bossTitle."
                    actionTag = "APP_PERMISSIONS"
                }

                is ParsedAction.WhoIsBoss -> {
                    responseText = if (preferBangla) {
                        "আমার একমাত্র ও প্রিয় বস হলেন $bossTitle $bossName! আমি সবসময় আপনার সাহায্য করার জন্য তৈরি আছি! 💖⚡"
                    } else {
                        "I belong completely to my amazing boss, $bossTitle $bossName! 💖⚡"
                    }
                    actionTag = "WHO_IS_BOSS"
                }

                is ParsedAction.Volume -> {
                    controller.setVolume(parsedAction.percentage)
                    responseText = if (preferBangla) "সাউন্ড ভলিউম ${parsedAction.percentage}% করা হয়েছে, $bossTitle! 🔊" else "Volume set to ${parsedAction.percentage}%, $bossTitle! 🔊"
                    actionTag = "VOLUME_${parsedAction.percentage}"
                }

                is ParsedAction.VolumeUp -> {
                    controller.adjustVolume(true)
                    responseText = if (preferBangla) "সাউন্ড বাড়ানো হয়েছে, $bossTitle! 🔊" else "Volume turned up, $bossTitle! 🔊"
                    actionTag = "VOLUME_UP"
                }

                is ParsedAction.VolumeDown -> {
                    controller.adjustVolume(false)
                    responseText = if (preferBangla) "সাউন্ড কমানো হয়েছে, $bossTitle! 🎧" else "Volume lowered, $bossTitle! 🎧"
                    actionTag = "VOLUME_DOWN"
                }

                is ParsedAction.WifiSettings -> {
                    controller.openWifiSettings()
                    responseText = if (preferBangla) "ওয়াইফাই সেটিংস খুলছি, $bossTitle! 📶" else "Opening Wi-Fi settings, $bossTitle!"
                    actionTag = "WIFI_SETTINGS"
                }

                is ParsedAction.Bluetooth -> {
                    controller.openBluetoothSettings()
                    responseText = if (preferBangla) "ব্লুটুথ সেটিংস খুলছি, $bossTitle! 📶" else "Opening Bluetooth settings, $bossTitle!"
                    actionTag = "BLUETOOTH"
                }

                is ParsedAction.DisplaySettings -> {
                    controller.openDisplaySettings()
                    responseText = if (preferBangla) "ডিসপ্লে সেটিংস খুলছি, $bossTitle! 🌟" else "Opening Display settings, $bossTitle!"
                    actionTag = "DISPLAY_SETTINGS"
                }

                is ParsedAction.LocalFiles -> {
                    controller.openLocalStorage()
                    responseText = if (preferBangla) "ফাইল ম্যানেজার খুলছি, $bossTitle! 📂" else "Opening local storage, $bossTitle!"
                    actionTag = "LOCAL_STORAGE"
                }

                is ParsedAction.YouTube -> {
                    controller.openYouTube(parsedAction.query)
                    responseText = if (preferBangla) {
                        if (!parsedAction.query.isNullOrBlank()) "ইউটিউবে '${parsedAction.query}' চালাচ্ছি, $bossTitle! 🚀"
                        else "ইউটিউব খুলছি, $bossTitle! 🚀💖"
                    } else {
                        "Launching YouTube right now, $bossTitle! 🚀💖"
                    }
                    actionTag = "YOUTUBE"
                }

                is ParsedAction.Instagram -> {
                    controller.openInstagram(parsedAction.query)
                    responseText = if (preferBangla) "ইনস্টাগ্রাম খুলছি, $bossTitle! ✨" else "Launching Instagram, $bossTitle! ✨"
                    actionTag = "INSTAGRAM"
                }

                is ParsedAction.TikTok -> {
                    controller.openTikTok()
                    responseText = if (preferBangla) "টিকটক খুলছি, $bossTitle! 🎵" else "Opening TikTok, $bossTitle! 🎵"
                    actionTag = "TIKTOK"
                }

                is ParsedAction.Facebook -> {
                    controller.openFacebook()
                    responseText = if (preferBangla) "ফেসবুক খুলছি, $bossTitle! 💬" else "Opening Facebook, $bossTitle! 💬"
                    actionTag = "FACEBOOK"
                }

                is ParsedAction.WhatsApp -> {
                    controller.openWhatsApp(parsedAction.message)
                    responseText = if (preferBangla) "হোয়াটসঅ্যাপ খুলছি, $bossTitle! 💌" else "Opening WhatsApp, $bossTitle! 💌"
                    actionTag = "WHATSAPP"
                }

                is ParsedAction.OpenApp -> {
                    val result = controller.openAnyApp(parsedAction.appName)
                    responseText = if (preferBangla && !result.contains("did not locate")) {
                        "${parsedAction.appName} অ্যাপ চালু করছি, $bossTitle! ✨"
                    } else {
                        result
                    }
                    actionTag = "OPEN_APP_${parsedAction.appName}"
                }

                is ParsedAction.SetAlarm -> {
                    controller.setAlarm(parsedAction.hour, parsedAction.minute, parsedAction.label)
                    responseText = if (preferBangla) {
                        "%02d:%02d-এ অ্যালার্ম সেট করা হয়েছে, $bossTitle! ⏰💖".format(parsedAction.hour, parsedAction.minute)
                    } else {
                        "Alarm armed for %02d:%02d, $bossTitle! ⏰💖".format(parsedAction.hour, parsedAction.minute)
                    }
                    actionTag = "ALARM"
                }

                is ParsedAction.SetTimer -> {
                    controller.setTimer(parsedAction.seconds, parsedAction.label)
                    responseText = if (preferBangla) {
                        "${parsedAction.seconds} সেকেন্ডের টাইমার চালু হয়েছে, $bossTitle! ⏱️"
                    } else {
                        "Timer set for ${parsedAction.seconds} seconds, $bossTitle! ⏱️"
                    }
                    actionTag = "TIMER"
                }

                is ParsedAction.DrinkWater -> {
                    repository.logWaterIntake(parsedAction.amountMl)
                    val newTotal = waterTotalTodayMl + parsedAction.amountMl
                    responseText = if (preferBangla) {
                        "দারুণ! ${parsedAction.amountMl} মিলিলিটার পানি যোগ হয়েছে। আজ মোট $newTotal মিলি হলো, $bossTitle! 💧💖"
                    } else {
                        "Hydration logged: ${parsedAction.amountMl} ml! Today's total is $newTotal ml, $bossTitle! 💧💖"
                    }
                    actionTag = "WATER"
                }

                is ParsedAction.SystemDiagnostics -> {
                    val tel = controller.getTelemetry()
                    responseText = if (preferBangla) {
                        "বস $bossName, ব্যাটারি আছে ${tel.batteryPercent}%, র‍্যাম ব্যবহৃত ${tel.ramUsedMb}/${tel.ramTotalMb} MB, এবং ফ্রি স্টোরেজ ${tel.storageFreeGb} GB! 🚀⚡"
                    } else {
                        "Diagnostics for $bossTitle $bossName: Battery ${tel.batteryPercent}%, RAM ${tel.ramUsedMb}/${tel.ramTotalMb}MB, Free Storage ${tel.storageFreeGb}GB!"
                    }
                    actionTag = "DIAGNOSTICS"
                }

                is ParsedAction.Flashlight -> {
                    val result = controller.toggleFlashlight(parsedAction.enabled)
                    responseText = if (preferBangla) {
                        if (parsedAction.enabled == false) "ফ্ল্যাশলাইট বন্ধ করা হয়েছে, $bossTitle!"
                        else "ফ্ল্যাশলাইট টর্চ চালু করেছি, $bossTitle! 🔦✨"
                    } else {
                        "$result ✨🔦"
                    }
                    actionTag = "FLASHLIGHT"
                }

                is ParsedAction.WebSearch -> {
                    controller.performWebSearch(parsedAction.query)
                    responseText = if (preferBangla) {
                        "'${parsedAction.query}' গুগলে সার্চ করছি, $bossTitle! 🌐✨"
                    } else {
                        "Searching Google for '${parsedAction.query}', $bossTitle! 🌐✨"
                    }
                    actionTag = "WEB_SEARCH"
                }

                is ParsedAction.Camera -> {
                    controller.openCamera()
                    responseText = if (preferBangla) "ক্যামেরা চালু করছি, $bossTitle! 📸✨" else "Opening camera, $bossTitle! 📸✨"
                    actionTag = "CAMERA"
                }

                is ParsedAction.Calculator -> {
                    controller.openCalculator()
                    responseText = if (preferBangla) "ক্যালকুলেটর খুলছি, $bossTitle! 🧮" else "Opening calculator, $bossTitle! 🧮"
                    actionTag = "CALCULATOR"
                }

                is ParsedAction.TimeCheck -> {
                    val now = SimpleDateFormat("h:mm a, EEEE, MMMM d", Locale.getDefault()).format(Date())
                    responseText = if (preferBangla) {
                        "এখন সময় $now, $bossTitle! ⏰✨"
                    } else {
                        "It is $now, $bossTitle! ⏰✨"
                    }
                    actionTag = "TIME_CHECK"
                }

                is ParsedAction.Conversational -> {
                    val tel = controller.getTelemetry()
                    val telemetryContext = "Battery: ${tel.batteryPercent}%, Charging: ${tel.isCharging}, Free Storage: ${tel.storageFreeGb}GB, RAM: ${tel.ramUsedMb}/${tel.ramTotalMb}MB, Wi-Fi: ${tel.isWifiConnected}, FocusGuardActive: ${focusGuardManager.state.value.isActive}, AccessibilityEnabled: ${JarvisAutomationBridge.humanController != null}, Time: ${SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())}"
                    val (geminiReply, geminiAction) = GeminiClient.generateJarvisResponse(
                        prompt = rawCommand,
                        bossName = bossName,
                        bossTitle = bossTitle,
                        bossNotes = bossNotes,
                        customEncryptedApiKey = encryptedApiKey,
                        conversationHistory = conversationHistory.toList(),
                        telemetryContext = telemetryContext,
                        preferBangla = preferBangla
                    )
                    responseText = geminiReply
                    actionTag = geminiAction
                    if (geminiAction != null) {
                        executeMachineAction(geminiAction, preferBangla)
                    }
                    repository.recordHabitAction("QUERY_AI", rawCommand.take(30))
                }
            }

            synchronized(conversationHistory) {
                conversationHistory.add(rawCommand to responseText)
                if (conversationHistory.size > 12) conversationHistory.removeAt(0)
            }

            _latestResponse.value = responseText
            _jarvisState.value = JarvisState.SPEAKING
            _uiEvents.tryEmit(UiNavigationEvent.RefreshDiagnostics)

            voiceEngine.speak(responseText)
            repository.logCommand(rawCommand, responseText, actionTag, isVoice)
        }
    }

    private fun humanActionMsg(ok: Boolean, preferBangla: Boolean, bnText: String, enText: String): String {
        return if (ok) {
            if (preferBangla) bnText else enText
        } else {
            accessibilityRequiredMsg(preferBangla)
        }
    }

    private fun accessibilityRequiredMsg(preferBangla: Boolean): String {
        return if (preferBangla) {
            "মানুষের মতো ফোন কন্ট্রোল করতে Accessibility সার্ভিসটি অন করুন, বস! মেইন স্ক্রিন থেকে 'Human Control' বাটনে চাপ দিন।"
        } else {
            "Enable J.A.R.V.I.S. Accessibility Service so I can tap, scroll, and control the phone like a human, Boss!"
        }
    }

    fun executeMachineAction(actionTag: String, preferBangla: Boolean = voiceEngine.isBanglaPreferred()) {
        when {
            actionTag.startsWith("[ACTION:CALL:") -> {
                val target = actionTag.removePrefix("[ACTION:CALL:").removeSuffix("]").trim()
                if (target.isNotBlank()) contactController.placeCall(target, preferBangla)
            }
            actionTag.startsWith("[ACTION:FOCUS:ON") -> {
                val mins = actionTag.removePrefix("[ACTION:FOCUS:ON").removePrefix(":").removeSuffix("]").trim().toIntOrNull() ?: 25
                focusGuardManager.startFocusSession(mins)
            }
            actionTag.startsWith("[ACTION:FOCUS:OFF") -> {
                focusGuardManager.stopFocusSession(forceOverride = false)
            }
            actionTag.startsWith("[ACTION:UI:HOME") -> JarvisAutomationBridge.humanController?.performGlobalHome()
            actionTag.startsWith("[ACTION:UI:BACK") -> JarvisAutomationBridge.humanController?.performGlobalBack()
            actionTag.startsWith("[ACTION:UI:RECENTS") -> JarvisAutomationBridge.humanController?.performGlobalRecents()
            actionTag.startsWith("[ACTION:UI:NOTIFICATIONS") -> JarvisAutomationBridge.humanController?.performGlobalNotifications()
            actionTag.startsWith("[ACTION:UI:SCREENSHOT") -> JarvisAutomationBridge.humanController?.performGlobalScreenshot()
            actionTag.startsWith("[ACTION:UI:LOCK") -> JarvisAutomationBridge.humanController?.performGlobalLockScreen()
            actionTag.startsWith("[ACTION:UI:SCROLL:") -> {
                val dir = actionTag.removePrefix("[ACTION:UI:SCROLL:").removeSuffix("]").trim().lowercase(Locale.US)
                JarvisAutomationBridge.humanController?.scroll(dir)
            }
            actionTag.startsWith("[ACTION:UI:TAP:") -> {
                val target = actionTag.removePrefix("[ACTION:UI:TAP:").removeSuffix("]").trim()
                JarvisAutomationBridge.humanController?.tapByText(target)
            }
            actionTag.startsWith("[ACTION:UI:TYPE:") -> {
                val txt = actionTag.removePrefix("[ACTION:UI:TYPE:").removeSuffix("]").trim()
                JarvisAutomationBridge.humanController?.typeText(txt)
            }
            actionTag.startsWith("[ACTION:NAVIGATE:") -> {
                val parts = actionTag.removePrefix("[ACTION:NAVIGATE:").removeSuffix("]").trim().split(":")
                val dest = parts.getOrNull(0) ?: "Central Park"
                val mode = parts.getOrNull(1) ?: "driving"
                scope.launch {
                    val route = mapsAgent.calculateRoute(dest, mode)
                    _uiEvents.tryEmit(UiNavigationEvent.UpdateRoute(route))
                    mapsAgent.launchNavigation(dest, mode)
                }
            }
            actionTag.startsWith("[ACTION:PLACES:") -> {
                val q = actionTag.removePrefix("[ACTION:PLACES:").removeSuffix("]").trim()
                scope.launch {
                    val places = mapsAgent.searchPlaces(q)
                    _uiEvents.tryEmit(UiNavigationEvent.UpdatePlaces(places))
                }
            }
            actionTag.startsWith("[ACTION:GODMODE:ON") -> {
                controller.isGodModeActive = true
                isGodMode = true
            }
            actionTag.startsWith("[ACTION:GODMODE:OFF") -> {
                controller.isGodModeActive = false
                isGodMode = false
            }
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
            actionTag.startsWith("[ACTION:WATER:") -> {
                val amt = actionTag.removePrefix("[ACTION:WATER:").removeSuffix("]").trim().toIntOrNull() ?: 250
                scope.launch { repository.logWaterIntake(amt) }
            }
        }
    }

    companion object {
        @Volatile
        private var INSTANCE: JarvisRuntimeCore? = null

        fun getInstance(context: Context): JarvisRuntimeCore {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: JarvisRuntimeCore(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}
