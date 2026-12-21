package com.example.domain

import java.util.Locale

sealed class ParsedAction {
    data class Volume(val percentage: Int) : ParsedAction()
    object VolumeUp : ParsedAction()
    object VolumeDown : ParsedAction()
    object WifiSettings : ParsedAction()
    object AppPermissions : ParsedAction()
    object LocalFiles : ParsedAction()
    data class YouTube(val query: String?) : ParsedAction()
    data class Instagram(val query: String?) : ParsedAction()
    object TikTok : ParsedAction()
    object Facebook : ParsedAction()
    data class OpenApp(val appName: String) : ParsedAction()
    data class SetAlarm(val hour: Int, val minute: Int, val label: String) : ParsedAction()
    data class SetTimer(val seconds: Int, val label: String) : ParsedAction()
    data class DrinkWater(val amountMl: Int) : ParsedAction()
    object WhoIsBoss : ParsedAction()
    object SystemDiagnostics : ParsedAction()
    data class Flashlight(val enabled: Boolean? = null) : ParsedAction()
    object Bluetooth : ParsedAction()
    data class WebSearch(val query: String) : ParsedAction()
    data class WhatsApp(val message: String? = null) : ParsedAction()
    object Camera : ParsedAction()
    object Calculator : ParsedAction()
    object TimeCheck : ParsedAction()

    // New Native Feature & Agent Controls
    data class GodMode(val enable: Boolean) : ParsedAction()
    data class Research(val topic: String) : ParsedAction()
    data class NavigateTo(val destination: String, val mode: String = "driving") : ParsedAction()
    data class SearchPlaces(val query: String) : ParsedAction()
    object CurrentLocation : ParsedAction()
    object OptimizeProcesses : ParsedAction()
    object ListProcesses : ParsedAction()
    object ListFiles : ParsedAction()
    object StorageBreakdown : ParsedAction()
    object ClearCache : ParsedAction()
    object CheckPermissions : ParsedAction()
    object DisplaySettings : ParsedAction()

    // Advanced Capabilities & Voice Controls
    object Overdrive : ParsedAction()
    object FlashlightStrobe : ParsedAction()
    object VoiceStudio : ParsedAction()
    data class SaveNote(val note: String) : ParsedAction()
    object BatteryHealth : ParsedAction()

    // Creative & AI Studio Suites
    data class CreateImage(val prompt: String) : ParsedAction()
    data class GenerateVideo(val prompt: String) : ParsedAction()
    data class GenerateMusic(val prompt: String) : ParsedAction()
    object TranscribeAudio : ParsedAction()
    data class GeminiChat(val initialPrompt: String? = null) : ParsedAction()
    object LiveVoice : ParsedAction()
    object CloudSync : ParsedAction()
    data class MapsGrounding(val query: String) : ParsedAction()

    // Phone Calling, Focus Guard, Human-Like UI Automation & Language
    data class CallContact(val target: String) : ParsedAction()
    data class FocusGuardControl(val enable: Boolean, val durationMinutes: Int = 25, val profile: FocusProfile? = null) : ParsedAction()
    data class BlockApp(val appName: String) : ParsedAction()
    data class UiTap(val targetText: String) : ParsedAction()
    data class UiTypeText(val text: String) : ParsedAction()
    data class UiScroll(val direction: String) : ParsedAction()
    object UiHome : ParsedAction()
    object UiBack : ParsedAction()
    object UiRecents : ParsedAction()
    object UiNotifications : ParsedAction()
    object UiQuickSettings : ParsedAction()
    object UiScreenshot : ParsedAction()
    object UiLockScreen : ParsedAction()
    object UiReadScreen : ParsedAction()
    data class SwitchLanguage(val languageCode: String) : ParsedAction()
    object ShowFloatingOrb : ParsedAction()

    data class Conversational(val text: String) : ParsedAction()
}

object OfflineCommandParser {

    fun normalizeDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                '০' -> sb.append('0')
                '১' -> sb.append('1')
                '২' -> sb.append('2')
                '৩' -> sb.append('3')
                '৪' -> sb.append('4')
                '৫' -> sb.append('5')
                '৬' -> sb.append('6')
                '৭' -> sb.append('7')
                '৮' -> sb.append('8')
                '৯' -> sb.append('9')
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun containsBangla(text: String): Boolean = text.any { it in '\u0980'..'\u09FF' }

    fun parse(rawText: String): ParsedAction {
        val normalizedInput = normalizeDigits(rawText).trim()
        val text = normalizedInput.lowercase(Locale.getDefault()).trim()

        // ============================================================
        // A. LANGUAGE SWITCHING (BANGLA / ENGLISH / BILINGUAL)
        // ============================================================
        if (text.contains("বাংলায় কথা বলো") || text.contains("বাংলা চালু করো") || text.contains("বাংলা মোড") ||
            text.contains("speak bangla") || text.contains("speak in bangla") || text.contains("bangla mode") ||
            text.contains("bangla te kotha bolo") || text.contains("bengali mode")
        ) {
            return ParsedAction.SwitchLanguage("bn")
        }
        if (text.contains("speak english") || text.contains("english mode") || text.contains("ইংরেজিতে কথা বলো") ||
            text.contains("ইংরেজি মোড")
        ) {
            return ParsedAction.SwitchLanguage("en")
        }
        if (text.contains("bilingual") || text.contains("auto language") || text.contains("দুই ভাষায়")) {
            return ParsedAction.SwitchLanguage("auto")
        }

        // ============================================================
        // B. FLOATING ORB / BACKGROUND MODE
        // ============================================================
        if (text.contains("floating button") || text.contains("floating orb") || text.contains("ফ্লোটিং বাটন") ||
            text.contains("ভাসমান বাটন") || text.contains("শো বাটন")
        ) {
            return ParsedAction.ShowFloatingOrb
        }

        // ============================================================
        // C. CALLING CONTACTS & NUMBERS (BANGLA + BANGLISH + ENGLISH)
        // ============================================================
        val callPrefixes = listOf(
            "make a call to ", "call to ", "phone call ", "dial ", "call ",
            "কল করো ", "কল দাও ", "ফোন করো ", "ফোন দাও ", "কল লাগাও ",
            "call koro ", "call dao ", "phone koro ", "phone dao "
        )
        for (prefix in callPrefixes) {
            if (text.startsWith(prefix)) {
                val target = normalizedInput.substring(prefix.length)
                    .replace("কে", "")
                    .replace("রে", "")
                    .trim()
                if (target.isNotBlank()) return ParsedAction.CallContact(target)
            }
        }
        // Suffix patterns like "আম্মুকে কল দাও", "রাহুল কে ফোন করো", "ammu ke call dao"
        val banglaCallRegex = Regex("^(.+?)\\s*(?:কে|রে|ke)\\s+(?:কল করো|কল দাও|ফোন করো|ফোন দাও|কল লাগাও|call koro|call dao|phone koro|phone dao|call|phone)$")
        banglaCallRegex.find(text)?.let { match ->
            val target = match.groupValues[1].trim()
            if (target.isNotBlank()) return ParsedAction.CallContact(target)
        }
        val banglaJoinedCallRegex = Regex("^(.+?)(?:কে|রে)\\s+(?:কল করো|কল দাও|ফোন করো|ফোন দাও|কল লাগাও)$")
        banglaJoinedCallRegex.find(text)?.let { match ->
            val target = match.groupValues[1].trim()
            if (target.isNotBlank()) return ParsedAction.CallContact(target)
        }

        // ============================================================
        // D. FOCUS GUARD (APP BLOCKER & POMODORO FOCUS SHIELD)
        // ============================================================
        if (text.contains("focus guard") || text.contains("focus mode") || text.contains("ফোকাস গার্ড") ||
            text.contains("ফোকাস মোড") || text.contains("পড়াশোনা মোড") || text.contains("পড়াশোনা মোড") ||
            text.contains("study mode") || text.contains("deep work") || text.contains("focus koro") ||
            text.contains("ফোকাস করো")
        ) {
            val disable = text.contains("off") || text.contains("stop") || text.contains("disable") ||
                text.contains("বন্ধ") || text.contains("অফ") || text.contains("bondho")
            val minRegex = Regex("(\\d{1,3})\\s*(?:min|minute|minutes|মিনিট|m)")
            val mins = minRegex.find(text)?.groupValues?.get(1)?.toIntOrNull() ?: 25
            val profile = when {
                text.contains("study") || text.contains("পড়া") || text.contains("পড়া") -> FocusProfile.DEEP_STUDY
                text.contains("sleep") || text.contains("ঘুম") -> FocusProfile.SLEEP_SHIELD
                text.contains("detox") || text.contains("social") -> FocusProfile.SOCIAL_DETOX
                else -> FocusProfile.WORK_SPRINT
            }
            return ParsedAction.FocusGuardControl(enable = !disable, durationMinutes = mins, profile = profile)
        }

        if (text.startsWith("block ") || text.endsWith("ব্লক করো") || text.endsWith("লক করো")) {
            val appTarget = text
                .removePrefix("block ")
                .removeSuffix("ব্লক করো")
                .removeSuffix("লক করো")
                .trim()
            if (appTarget.isNotBlank() && !appTarget.contains("screen") && !appTarget.contains("স্ক্রিন") && !appTarget.contains("ফোন")) {
                return ParsedAction.BlockApp(appTarget)
            }
        }

        // ============================================================
        // E. HUMAN-LIKE DEVICE AUTOMATION (ACCESSIBILITY SERVICE)
        // ============================================================
        if (text == "home" || text == "go home" || text == "home screen" || text.contains("হোম স্ক্রিনে যাও") ||
            text.contains("হোমে যাও") || text == "হোম" || text.contains("home e jao") || text.contains("home screen e jao")
        ) {
            return ParsedAction.UiHome
        }
        if (text == "back" || text == "go back" || text.contains("ব্যাক করো") || text == "ব্যাক" ||
            text.contains("পেছনে যাও") || text.contains("পিছনে যাও") || text.contains("back koro") || text.contains("pichone jao")
        ) {
            return ParsedAction.UiBack
        }
        if (text.contains("recent apps") || text == "recents" || text.contains("রিসেন্ট অ্যাপ") ||
            text.contains("রিসেন্ট দেখাও") || text.contains("recent dekhao")
        ) {
            return ParsedAction.UiRecents
        }
        if (text.contains("open notification") || text.contains("pull notification") || text.contains("notifications") ||
            text.contains("নোটিফিকেশন নামাও") || text.contains("নোটিফিকেশন দেখাও") || text.contains("notification dekhao")
        ) {
            return ParsedAction.UiNotifications
        }
        if (text.contains("quick settings") || text.contains("কুইক সেটিংস")) {
            return ParsedAction.UiQuickSettings
        }
        if (text.contains("screenshot") || text.contains("স্ক্রিনশট")) {
            return ParsedAction.UiScreenshot
        }
        if (text.contains("lock screen") || text.contains("lock phone") || text.contains("স্ক্রিন লক করো") ||
            text.contains("ফোন লক করো") || text.contains("phone lock koro")
        ) {
            return ParsedAction.UiLockScreen
        }
        if (text.contains("read screen") || text.contains("what is on screen") || text.contains("what's on screen") ||
            text.contains("স্ক্রিন পড়ো") || text.contains("স্ক্রিন পড়ো") || text.contains("স্ক্রিনে কী আছে") ||
            text.contains("পড়ে শোনাও") || text.contains("পড়ে শোনাও")
        ) {
            return ParsedAction.UiReadScreen
        }
        if (text.contains("scroll down") || text.contains("swipe up") || text.contains("নিচে স্ক্রল") ||
            text.contains("নিচে যাও") || text.contains("niche scroll") || text.contains("niche jao")
        ) {
            return ParsedAction.UiScroll("down")
        }
        if (text.contains("scroll up") || text.contains("swipe down") || text.contains("উপরে স্ক্রল") ||
            text.contains("উপরে যাও") || text.contains("upore scroll") || text.contains("upore jao")
        ) {
            return ParsedAction.UiScroll("up")
        }
        if (text.contains("swipe left") || text.contains("বামে স্লাইড") || text.contains("বামে যাও")) {
            return ParsedAction.UiScroll("left")
        }
        if (text.contains("swipe right") || text.contains("ডানে স্লাইড") || text.contains("ডানে যাও")) {
            return ParsedAction.UiScroll("right")
        }

        val tapPrefixes = listOf("tap on ", "click on ", "press on ", "tap ", "click ", "press ", "ক্লিক করো ", "ট্যাপ করো ", "চাপ দাও ")
        for (prefix in tapPrefixes) {
            if (text.startsWith(prefix)) {
                val target = normalizedInput.substring(prefix.length).trim()
                if (target.isNotBlank()) return ParsedAction.UiTap(target)
            }
        }
        val banglaTapSuffixRegex = Regex("^(.+?)\\s*(?:তে|এ|য়ে|e|te)?\\s*(?:ক্লিক করো|ট্যাপ করো|চাপ দাও|click koro|tap koro)$")
        banglaTapSuffixRegex.find(text)?.let { m ->
            val target = m.groupValues[1].trim()
            if (target.isNotBlank()) return ParsedAction.UiTap(target)
        }

        val typePrefixes = listOf("type text ", "type ", "write ", "টাইপ করো ", "লিখো ", "লেখো ")
        for (prefix in typePrefixes) {
            if (text.startsWith(prefix) && !text.startsWith("write down ")) {
                val content = normalizedInput.substring(prefix.length).trim()
                if (content.isNotBlank()) return ParsedAction.UiTypeText(content)
            }
        }

        // ============================================================
        // 0. VOICE & PERSONALITY STUDIO
        // ============================================================
        if (text.contains("voice studio") || text.contains("voice setting") || text.contains("change voice") ||
            text.contains("sweet voice") || text.contains("girly voice") || text.contains("tune voice") ||
            text.contains("voice profile") || text.contains("how do you sound") ||
            text.contains("ভয়েস স্টুডিও") || text.contains("ভয়েস সেটিং") || text.contains("গলার স্বর")
        ) {
            return ParsedAction.VoiceStudio
        }

        // 0.1 OVERDRIVE / HYPER BOOST
        if (text.contains("overdrive") || text.contains("boost performance") || text.contains("hyper boost") ||
            text.contains("maximum power") || text.contains("turbo mode") || text.contains("overclock") ||
            text.contains("boost phone") || text.contains("ফোন বুস্ট") || text.contains("সুপার স্পিড")
        ) {
            return ParsedAction.Overdrive
        }

        // 0.2 EMERGENCY BEACON / STROBE
        if (text.contains("strobe") || text.contains("emergency beacon") || text.contains("sos light") ||
            text.contains("beacon light") || text.contains("blink light") || text.contains("flashing light") ||
            text.contains("ইমারজেন্সি লাইট")
        ) {
            return ParsedAction.FlashlightStrobe
        }

        // 0.3 QUICK TACTICAL NOTES & MEMOS
        if (text.startsWith("take a note ") || text.startsWith("take note ") || text.startsWith("save note ") || text.startsWith("quick note ") ||
            text.startsWith("remember that ") || text.startsWith("note down ") || text.startsWith("write down ") || text.startsWith("note ") ||
            text.startsWith("নোট রাখো ") || text.startsWith("নোট করো ") || text.startsWith("মনে রাখো ")
        ) {
            val noteContent = normalizedInput
                .replace(Regex("^(take a note |take note |save note |quick note |remember that |note down |write down |note |নোট রাখো |নোট করো |মনে রাখো )", RegexOption.IGNORE_CASE), "")
                .trim()
            if (noteContent.isNotBlank()) {
                return ParsedAction.SaveNote(noteContent)
            }
        }

        // 0.4 BATTERY HEALTH
        if (text.contains("battery health") || text.contains("battery status") || text.contains("power level") ||
            text.contains("power stats") || text.contains("ব্যাটারি কত") || text.contains("চার্জ কত") || text.contains("ব্যাটারি হেলথ")
        ) {
            return ParsedAction.BatteryHealth
        }

        // 0.5 CREATE & EDIT IMAGES
        if (text.startsWith("create image ") || text.startsWith("generate image ") || text.startsWith("create an image of ") ||
            text.startsWith("generate an image of ") || text.startsWith("draw ") || text.startsWith("make an image of ") ||
            text.startsWith("edit image ") || text.startsWith("hologram image ") ||
            text.startsWith("ছবি বানাও ") || text.startsWith("ছবি আঁকো ")
        ) {
            val prompt = normalizedInput
                .replace(Regex("^(create an image of |generate an image of |make an image of |create image |generate image |edit image |hologram image |draw |ছবি বানাও |ছবি আঁকো )", RegexOption.IGNORE_CASE), "")
                .trim()
            if (prompt.isNotBlank()) return ParsedAction.CreateImage(prompt)
        }

        // 0.6 VEO 3 VIDEO GENERATION
        if (text.startsWith("generate video ") || text.startsWith("create video ") || text.startsWith("make a video of ") ||
            text.startsWith("generate a video of ") || text.startsWith("veo video ") || text.startsWith("animate photo ") ||
            text.startsWith("create a video ") || text.startsWith("ভিডিও বানাও ")
        ) {
            val prompt = normalizedInput
                .replace(Regex("^(generate a video of |create a video of |make a video of |generate video |create video |veo video |animate photo |create a video |ভিডিও বানাও )", RegexOption.IGNORE_CASE), "")
                .trim()
            if (prompt.isNotBlank()) return ParsedAction.GenerateVideo(prompt)
        }

        // 0.7 GENERATE MUSIC
        if (text.startsWith("generate music ") || text.startsWith("make music ") || text.startsWith("compose music ") ||
            text.startsWith("create a song ") || text.startsWith("generate song ") || text.startsWith("play lyria ") ||
            text.startsWith("lyria music ") || text.startsWith("গান বানাও ") || text.startsWith("মিউজিক বানাও ")
        ) {
            val prompt = normalizedInput
                .replace(Regex("^(generate music |make music |compose music |create a song |generate song |play lyria |lyria music |গান বানাও |মিউজিক বানাও )", RegexOption.IGNORE_CASE), "")
                .trim()
            if (prompt.isNotBlank()) return ParsedAction.GenerateMusic(prompt)
        }

        // 0.8 TRANSCRIBE AUDIO
        if (text.contains("transcribe audio") || text.contains("transcribe my voice") || text.contains("speech to text") ||
            text.contains("audio transcription") || text.contains("record and transcribe")
        ) {
            return ParsedAction.TranscribeAudio
        }

        // 0.9 GEMINI MULTI-TURN CHAT & LIVE VOICE
        if (text == "live voice" || text.contains("start live voice") || text.contains("live conversation") || text.contains("talk live") ||
            text.contains("লাইভ কথা বলো")
        ) {
            return ParsedAction.LiveVoice
        }

        if (text.startsWith("chat with gemini") || text.startsWith("open chat") || text.startsWith("ask gemini pro ") ||
            text.startsWith("gemini chat") || text == "chatbot" || text.startsWith("ask gemini ")
        ) {
            val initial = text
                .removePrefix("ask gemini pro ")
                .removePrefix("ask gemini ")
                .removePrefix("chat with gemini ")
                .removePrefix("gemini chat ")
                .trim()
            return ParsedAction.GeminiChat(if (initial.isNotBlank() && initial != "chatbot" && initial != "open chat") initial else null)
        }

        // 0.10 FIREBASE & CLOUD AUTH / SYNC
        if (text.contains("google sign in") || text.contains("sign in with google") || text.contains("firebase") ||
            text.contains("cloud sync") || text.contains("backup to cloud") || text.contains("sync firestore") ||
            text.contains("ক্লাউড সিঙ্ক")
        ) {
            return ParsedAction.CloudSync
        }

        // 1. GOD MODE CONTROLS
        if (text.contains("god mode") || text.contains("god protocol") || text.contains("supreme protocol") ||
            text.contains("mark 85") || text.contains("গড মোড")
        ) {
            val enable = when {
                text.contains("off") || text.contains("deactivate") || text.contains("disengage") ||
                    text.contains("disable") || text.contains("exit") || text.contains("বন্ধ") -> false
                else -> true
            }
            return ParsedAction.GodMode(enable)
        }

        // 2. RESEARCH MODE CONTROLS
        if (text.startsWith("research ") || text.startsWith("deep research ") || text.startsWith("investigate ") ||
            text.startsWith("analyze topic ") || text.startsWith("conduct research on ") || text.startsWith("রিসার্চ করো ")
        ) {
            val topic = normalizedInput
                .replace(Regex("^(deep research on |deep research |conduct research on |research on |research |investigate |analyze topic |রিসার্চ করো )", RegexOption.IGNORE_CASE), "")
                .trim()
            if (topic.isNotBlank()) return ParsedAction.Research(topic)
        }

        // 3. GOOGLE MAPS & NAVIGATION CONTROLS
        if (text.startsWith("navigate to ") || text.startsWith("directions to ") || text.startsWith("route to ") ||
            text.startsWith("how to get to ") || text.startsWith("take me to ") || text.startsWith("রাস্তা দেখাও ")
        ) {
            val destination = normalizedInput
                .replace(Regex("^(navigate to |directions to |route to |how to get to |take me to |রাস্তা দেখাও )", RegexOption.IGNORE_CASE), "")
                .trim()
            val mode = when {
                text.contains("walk") || text.contains("walking") || text.contains("হেঁটে") -> "walking"
                text.contains("bike") || text.contains("bicycling") || text.contains("সাইকেল") -> "bicycling"
                text.contains("bus") || text.contains("transit") || text.contains("train") || text.contains("বাস") -> "transit"
                else -> "driving"
            }
            if (destination.isNotBlank()) return ParsedAction.NavigateTo(destination, mode)
        }

        if (text.contains("where am i") || text.contains("current location") || text.contains("my coordinates") ||
            text.contains("gps location") || text.contains("আমি কোথায়") || text.contains("আমার লোকেশন")
        ) {
            return ParsedAction.CurrentLocation
        }

        if (text.startsWith("find nearby ") || text.startsWith("find ") || text.startsWith("search places ") ||
            text.startsWith("nearest ") || text.contains("near me") || text.contains("কাছাকাছি")
        ) {
            val query = text
                .removePrefix("find nearby ")
                .removePrefix("find ")
                .removePrefix("search places ")
                .trim()
            if (query.isNotBlank()) return ParsedAction.SearchPlaces(query)
        }

        // 4. PROCESS & SYSTEM OPTIMIZATION
        if (text.contains("optimize process") || text.contains("kill background") || text.contains("clean ram") ||
            text.contains("free ram") || text.contains("boost system") || text.contains("boost ram") ||
            text.contains("optimize memory") || text.contains("র‍্যাম ক্লিন") || text.contains("র‍্যাম খালি")
        ) {
            return ParsedAction.OptimizeProcesses
        }

        if (text.contains("running process") || text.contains("list process") || text.contains("active processes") || text.contains("process list")) {
            return ParsedAction.ListProcesses
        }

        // 5. LOCAL FILES & STORAGE BREAKDOWN
        if (text.contains("clean cache") || text.contains("clear cache") || text.contains("purge cache") || text.contains("ক্যাশ ক্লিন")) {
            return ParsedAction.ClearCache
        }
        if (text.contains("storage breakdown") || text.contains("storage stats") || text.contains("storage diagnostics") ||
            text.contains("storage report") || text.contains("স্টোরেজ কত")
        ) {
            return ParsedAction.StorageBreakdown
        }
        if (text.contains("list files") || text.contains("show files") || text.contains("local files") || text.contains("scan files")) {
            return ParsedAction.ListFiles
        }

        // 6. PERMISSIONS
        if (text.contains("check permission") || text.contains("audit permission") || text.contains("permission status") || text.contains("verify permissions")) {
            return ParsedAction.CheckPermissions
        }
        if (text.contains("permission") || text.contains("app permission") || text.contains("manage permissions") || text.contains("পারমিশন")) {
            return ParsedAction.AppPermissions
        }

        // 7. BOSS IDENTITY QUERY
        if (text.contains("who is your boss") ||
            text.contains("who is his boss") ||
            text.contains("who do you work for") ||
            text.contains("who is the boss") ||
            text.contains("who created you") ||
            text.contains("তোমার বস কে") ||
            text.contains("তুমি কে")
        ) {
            return ParsedAction.WhoIsBoss
        }

        // 8. VOLUME & AUDIO (BANGLA + ENGLISH)
        val volRegex = Regex(".*(volume|sound|ভলিউম|সাউন্ড|আওয়াজ|আওয়াজ).*?(\\d{1,3})\\s*(%|percent)?")
        val volMatch = volRegex.find(text)
        if (volMatch != null) {
            val level = volMatch.groupValues[2].toIntOrNull()?.coerceIn(0, 100) ?: 50
            return ParsedAction.Volume(level)
        }
        if (text.contains("volume up") || text.contains("increase volume") || text.contains("louder") ||
            text.contains("ভলিউম বাড়াও") || text.contains("ভলিউম বাড়াও") || text.contains("আওয়াজ বাড়াও") || text.contains("সাউন্ড বাড়াও")
        ) {
            return ParsedAction.VolumeUp
        }
        if (text.contains("volume down") || text.contains("decrease volume") || text.contains("quieter") ||
            text.contains("lower volume") || text.contains("ভলিউম কমাও") || text.contains("আওয়াজ কমাও") || text.contains("সাউন্ড কমাও")
        ) {
            return ParsedAction.VolumeDown
        }
        if (text.contains("mute") || text.contains("silence") || text.contains("মিউট করো") || text.contains("সাইলেন্ট করো")) {
            return ParsedAction.Volume(0)
        }

        // 9. CONNECTIVITY & HARDWARE
        if (text.contains("wifi") || text.contains("wi-fi") || text.contains("wireless") || text.contains("ওয়াইফাই") || text.contains("ওয়াইফাই")) {
            return ParsedAction.WifiSettings
        }
        if (text.contains("bluetooth") || text.contains("blue tooth") || text.contains("ব্লুটুথ")) {
            return ParsedAction.Bluetooth
        }
        if (text.contains("display") || text.contains("brightness") || text.contains("ব্রাইটনেস")) {
            return ParsedAction.DisplaySettings
        }
        if (text.contains("torch") || text.contains("flashlight") || text.contains("টর্চ") ||
            text.contains("ফ্ল্যাশলাইট") || text.contains("লাইট জ্বালাও") || text.contains("লাইট অন") || text.contains("লাইট বন্ধ")
        ) {
            val enable = when {
                text.contains("off") || text.contains("disable") || text.contains("stop") ||
                    text.contains("বন্ধ") || text.contains("অফ") -> false
                text.contains("on") || text.contains("enable") || text.contains("turn on") ||
                    text.contains("জ্বালাও") || text.contains("চালু") || text.contains("অন") -> true
                else -> null
            }
            return ParsedAction.Flashlight(enable)
        }

        // 10. ALARM & TIMER
        if (text.contains("alarm") || text.contains("অ্যালার্ম") || text.contains("এলার্ম")) {
            val timeRegex = Regex("(\\d{1,2})[:.]?(\\d{2})?\\s*(am|pm)?")
            val match = timeRegex.find(text)
            if (match != null) {
                var hour = match.groupValues[1].toIntOrNull() ?: 7
                val minute = match.groupValues[2].toIntOrNull() ?: 0
                val amPm = match.groupValues[3]
                if (amPm == "pm" && hour < 12) hour += 12
                if (amPm == "am" && hour == 12) hour = 0
                return ParsedAction.SetAlarm(hour, minute, "Jarvis Alarm")
            }
            return ParsedAction.SetAlarm(7, 0, "Jarvis Morning Routine")
        }

        if (text.contains("timer") || text.contains("countdown") || text.contains("টাইমার")) {
            val numRegex = Regex("(\\d+)\\s*(minute|min|second|sec|মিনিট|সেকেন্ড)")
            val match = numRegex.find(text)
            if (match != null) {
                val value = match.groupValues[1].toIntOrNull() ?: 5
                val unit = match.groupValues[2]
                val seconds = if (unit.startsWith("min") || unit == "মিনিট") value * 60 else value
                return ParsedAction.SetTimer(seconds, "Jarvis Timer")
            }
            return ParsedAction.SetTimer(300, "Jarvis 5-Min Timer")
        }

        // 11. HYDRATION
        if (text.contains("water") || text.contains("drink water") || text.contains("hydrate") ||
            text.contains("remind me to drink") || text.contains("পানি খেয়েছি") || text.contains("পানি খেয়েছি") || text.contains("পানি খাও")
        ) {
            val amount = if (text.contains("500")) 500 else 250
            return ParsedAction.DrinkWater(amount)
        }

        // 12. APPS & MEDIA (BANGLA + BANGLISH + ENGLISH)
        if (text.contains("youtube") || text.contains("ইউটিউব")) {
            val cleanQuery = text
                .replace("play on youtube", "")
                .replace("youtube", "")
                .replace("ইউটিউব", "")
                .replace("খোলো", "")
                .replace("চালু করো", "")
                .replace("ওপেন করো", "")
                .replace("দেখাও", "")
                .replace("open", "")
                .replace("play", "")
                .replace("on", "")
                .replace("search", "")
                .trim()
            return ParsedAction.YouTube(cleanQuery.ifBlank { null })
        }

        if (text.contains("instagram") || text.contains("insta") || text.contains("reels") || text.contains("ইনস্টাগ্রাম")) {
            val query = text.replace("open", "").replace("play", "").replace("instagram", "")
                .replace("insta", "").replace("ইনস্টাগ্রাম", "").replace("খোলো", "").trim()
            return ParsedAction.Instagram(query.ifBlank { null })
        }

        if (text.contains("tiktok") || text.contains("tik tok") || text.contains("টিকটক")) {
            return ParsedAction.TikTok
        }

        if (text.contains("facebook") || text.contains("fb") || text.contains("ফেসবুক")) {
            return ParsedAction.Facebook
        }

        if (text.contains("whatsapp") || text.contains("whats app") || text.contains("হোয়াটসঅ্যাপ") || text.contains("হোয়াটসঅ্যাপ")) {
            val msg = text.replace("open whatsapp", "")
                .replace("send whatsapp", "")
                .replace("whatsapp", "")
                .replace("হোয়াটসঅ্যাপ", "")
                .replace("হোয়াটসঅ্যাপ", "")
                .replace("খোলো", "")
                .trim()
            return ParsedAction.WhatsApp(msg.ifBlank { null })
        }

        if (text.contains("camera") || text.contains("take photo") || text.contains("take picture") ||
            text.contains("ক্যামেরা") || text.contains("ছবি তোলো")
        ) {
            return ParsedAction.Camera
        }

        if (text.contains("calculator") || text.contains("calculate") || text.contains("ক্যালকুলেটর")) {
            return ParsedAction.Calculator
        }

        if (text.contains("what time is it") || text.contains("current time") || text.contains("what's the time") ||
            text.contains("tell me the time") || text.contains("what date is it") || text.contains("today's date") ||
            text.contains("কয়টা বাজে") || text.contains("কয়টা বাজে") || text.contains("সময় কত") || text.contains("সময় কত") ||
            text.contains("আজকের তারিখ")
        ) {
            return ParsedAction.TimeCheck
        }

        if (text.contains("diagnostic") || text.contains("telemetry") || text.contains("system report") || text.contains("ফোন স্ট্যাটাস")) {
            return ParsedAction.SystemDiagnostics
        }

        if (text.startsWith("search for ") || text.startsWith("search ") || text.startsWith("google ") ||
            text.startsWith("সার্চ করো ") || text.startsWith("গুগল করো ")
        ) {
            val query = normalizedInput
                .replace(Regex("^(search for |search |google |সার্চ করো |গুগল করো )", RegexOption.IGNORE_CASE), "")
                .trim()
            if (query.isNotBlank()) return ParsedAction.WebSearch(query)
        }

        if (text.startsWith("open ") || text.startsWith("launch ") || text.startsWith("start ") ||
            text.endsWith(" খোলো") || text.endsWith(" ওপেন করো") || text.endsWith(" চালু করো") ||
            text.endsWith(" kholo") || text.endsWith(" open koro")
        ) {
            val appTarget = normalizedInput
                .replace(Regex("^(open |launch |start )", RegexOption.IGNORE_CASE), "")
                .replace(Regex("( খোলো| ওপেন করো| চালু করো| kholo| open koro)$", RegexOption.IGNORE_CASE), "")
                .trim()
            if (appTarget.isNotBlank()) return ParsedAction.OpenApp(appTarget)
        }

        return ParsedAction.Conversational(rawText)
    }
}
