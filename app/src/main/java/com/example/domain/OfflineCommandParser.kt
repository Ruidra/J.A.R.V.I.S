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

    data class Conversational(val text: String) : ParsedAction()
}

object OfflineCommandParser {

    fun parse(rawText: String): ParsedAction {
        val text = rawText.lowercase(Locale.US).trim()

        // 0. VOICE & PERSONALITY STUDIO
        if (text.contains("voice studio") || text.contains("voice setting") || text.contains("change voice") || 
            text.contains("sweet voice") || text.contains("girly voice") || text.contains("tune voice") || 
            text.contains("voice profile") || text.contains("how do you sound")
        ) {
            return ParsedAction.VoiceStudio
        }

        // 0.1 OVERDRIVE / HYPER BOOST
        if (text.contains("overdrive") || text.contains("boost performance") || text.contains("hyper boost") || 
            text.contains("maximum power") || text.contains("turbo mode") || text.contains("overclock") || text.contains("boost phone")
        ) {
            return ParsedAction.Overdrive
        }

        // 0.2 EMERGENCY BEACON / STROBE
        if (text.contains("strobe") || text.contains("emergency beacon") || text.contains("sos light") || 
            text.contains("beacon light") || text.contains("blink light") || text.contains("flashing light")
        ) {
            return ParsedAction.FlashlightStrobe
        }

        // 0.3 QUICK TACTICAL NOTES & MEMOS
        if (text.startsWith("take a note ") || text.startsWith("take note ") || text.startsWith("save note ") || text.startsWith("quick note ") || 
            text.startsWith("remember that ") || text.startsWith("note down ") || text.startsWith("write down ") || text.startsWith("note ")
        ) {
            val noteContent = text
                .removePrefix("take a note ")
                .removePrefix("take note ")
                .removePrefix("save note ")
                .removePrefix("quick note ")
                .removePrefix("remember that ")
                .removePrefix("note down ")
                .removePrefix("write down ")
                .removePrefix("note ")
                .trim()
            if (noteContent.isNotBlank()) {
                return ParsedAction.SaveNote(noteContent)
            }
        }

        // 0.4 BATTERY HEALTH
        if (text.contains("battery health") || text.contains("battery status") || text.contains("power level") || text.contains("power stats")) {
            return ParsedAction.BatteryHealth
        }

        // 0.5 CREATE & EDIT IMAGES (gemini-3.1-flash-image-preview)
        if (text.startsWith("create image ") || text.startsWith("generate image ") || text.startsWith("create an image of ") ||
            text.startsWith("generate an image of ") || text.startsWith("draw ") || text.startsWith("make an image of ") ||
            text.startsWith("edit image ") || text.startsWith("hologram image ")
        ) {
            val prompt = text
                .removePrefix("create an image of ")
                .removePrefix("generate an image of ")
                .removePrefix("make an image of ")
                .removePrefix("create image ")
                .removePrefix("generate image ")
                .removePrefix("edit image ")
                .removePrefix("hologram image ")
                .removePrefix("draw ")
                .trim()
            if (prompt.isNotBlank()) return ParsedAction.CreateImage(prompt)
        }

        // 0.6 VEO 3 VIDEO GENERATION (veo-3.1-fast-generate-preview)
        if (text.startsWith("generate video ") || text.startsWith("create video ") || text.startsWith("make a video of ") ||
            text.startsWith("generate a video of ") || text.startsWith("veo video ") || text.startsWith("animate photo ") ||
            text.startsWith("create a video ")
        ) {
            val prompt = text
                .removePrefix("generate a video of ")
                .removePrefix("create a video of ")
                .removePrefix("make a video of ")
                .removePrefix("generate video ")
                .removePrefix("create video ")
                .removePrefix("veo video ")
                .removePrefix("animate photo ")
                .removePrefix("create a video ")
                .trim()
            if (prompt.isNotBlank()) return ParsedAction.GenerateVideo(prompt)
        }

        // 0.7 GENERATE MUSIC (Lyria 3)
        if (text.startsWith("generate music ") || text.startsWith("make music ") || text.startsWith("compose music ") ||
            text.startsWith("create a song ") || text.startsWith("generate song ") || text.startsWith("play lyria ") ||
            text.startsWith("lyria music ")
        ) {
            val prompt = text
                .removePrefix("generate music ")
                .removePrefix("make music ")
                .removePrefix("compose music ")
                .removePrefix("create a song ")
                .removePrefix("generate song ")
                .removePrefix("play lyria ")
                .removePrefix("lyria music ")
                .trim()
            if (prompt.isNotBlank()) return ParsedAction.GenerateMusic(prompt)
        }

        // 0.8 TRANSCRIBE AUDIO (gemini-3.5-transcribe)
        if (text.contains("transcribe audio") || text.contains("transcribe my voice") || text.contains("speech to text") ||
            text.contains("audio transcription") || text.contains("record and transcribe")
        ) {
            return ParsedAction.TranscribeAudio
        }

        // 0.9 GEMINI MULTI-TURN CHAT & LIVE VOICE
        if (text == "live voice" || text.contains("start live voice") || text.contains("live conversation") || text.contains("talk live")) {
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
            text.contains("cloud sync") || text.contains("backup to cloud") || text.contains("sync firestore")
        ) {
            return ParsedAction.CloudSync
        }

        // 1. GOD MODE CONTROLS
        if (text.contains("god mode") || text.contains("god protocol") || text.contains("supreme protocol") || text.contains("mark 85")) {
            val enable = when {
                text.contains("off") || text.contains("deactivate") || text.contains("disengage") || text.contains("disable") || text.contains("exit") -> false
                else -> true
            }
            return ParsedAction.GodMode(enable)
        }

        // 2. RESEARCH MODE CONTROLS
        if (text.startsWith("research ") || text.startsWith("deep research ") || text.startsWith("investigate ") || text.startsWith("analyze topic ") || text.startsWith("conduct research on ")) {
            val topic = text
                .removePrefix("deep research on ")
                .removePrefix("deep research ")
                .removePrefix("conduct research on ")
                .removePrefix("research on ")
                .removePrefix("research ")
                .removePrefix("investigate ")
                .removePrefix("analyze topic ")
                .trim()
            if (topic.isNotBlank()) {
                return ParsedAction.Research(topic)
            }
        }

        // 3. GOOGLE MAPS & NAVIGATION CONTROLS
        if (text.startsWith("navigate to ") || text.startsWith("directions to ") || text.startsWith("route to ") || text.startsWith("how to get to ") || text.startsWith("take me to ")) {
            val destination = text
                .removePrefix("navigate to ")
                .removePrefix("directions to ")
                .removePrefix("route to ")
                .removePrefix("how to get to ")
                .removePrefix("take me to ")
                .trim()
            val mode = when {
                text.contains("walk") || text.contains("walking") -> "walking"
                text.contains("bike") || text.contains("bicycling") -> "bicycling"
                text.contains("bus") || text.contains("transit") || text.contains("train") -> "transit"
                else -> "driving"
            }
            if (destination.isNotBlank()) {
                return ParsedAction.NavigateTo(destination, mode)
            }
        }

        if (text.contains("where am i") || text.contains("current location") || text.contains("my coordinates") || text.contains("gps location")) {
            return ParsedAction.CurrentLocation
        }

        if (text.startsWith("find nearby ") || text.startsWith("find ") || text.startsWith("search places ") || text.startsWith("nearest ") || text.contains("near me")) {
            val query = text
                .removePrefix("find nearby ")
                .removePrefix("find ")
                .removePrefix("search places ")
                .trim()
            if (query.isNotBlank()) {
                return ParsedAction.SearchPlaces(query)
            }
        }

        // 4. PROCESS & SYSTEM OPTIMIZATION
        if (text.contains("optimize process") || text.contains("kill background") || text.contains("clean ram") || text.contains("free ram") || text.contains("boost system") || text.contains("boost ram") || text.contains("optimize memory")) {
            return ParsedAction.OptimizeProcesses
        }

        if (text.contains("running process") || text.contains("list process") || text.contains("active processes") || text.contains("process list")) {
            return ParsedAction.ListProcesses
        }

        // 5. LOCAL FILES & STORAGE BREAKDOWN
        if (text.contains("clean cache") || text.contains("clear cache") || text.contains("purge cache")) {
            return ParsedAction.ClearCache
        }

        if (text.contains("storage breakdown") || text.contains("storage stats") || text.contains("storage diagnostics") || text.contains("storage report")) {
            return ParsedAction.StorageBreakdown
        }

        if (text.contains("list files") || text.contains("show files") || text.contains("local files") || text.contains("scan files")) {
            return ParsedAction.ListFiles
        }

        // 6. PERMISSIONS
        if (text.contains("check permission") || text.contains("audit permission") || text.contains("permission status") || text.contains("verify permissions")) {
            return ParsedAction.CheckPermissions
        }
        if (text.contains("permission") || text.contains("app permission") || text.contains("manage permissions")) {
            return ParsedAction.AppPermissions
        }

        // 7. BOSS IDENTITY QUERY
        if (text.contains("who is your boss") ||
            text.contains("who is his boss") ||
            text.contains("who do you work for") ||
            text.contains("who is the boss") ||
            text.contains("who created you")
        ) {
            return ParsedAction.WhoIsBoss
        }

        // 8. VOLUME & AUDIO
        val volRegex = Regex(".*(volume|sound).*?(\\d{1,3})\\s*(%|percent)?")
        val volMatch = volRegex.find(text)
        if (volMatch != null) {
            val level = volMatch.groupValues[2].toIntOrNull()?.coerceIn(0, 100) ?: 50
            return ParsedAction.Volume(level)
        }
        if (text.contains("volume up") || text.contains("increase volume") || text.contains("louder")) {
            return ParsedAction.VolumeUp
        }
        if (text.contains("volume down") || text.contains("decrease volume") || text.contains("quieter") || text.contains("lower volume")) {
            return ParsedAction.VolumeDown
        }
        if (text.contains("mute") || text.contains("silence")) {
            return ParsedAction.Volume(0)
        }

        // 9. CONNECTIVITY & HARDWARE
        if (text.contains("wifi") || text.contains("wi-fi") || text.contains("wireless")) {
            return ParsedAction.WifiSettings
        }

        if (text.contains("bluetooth") || text.contains("blue tooth")) {
            return ParsedAction.Bluetooth
        }

        if (text.contains("display") || text.contains("brightness")) {
            return ParsedAction.DisplaySettings
        }

        if (text.contains("torch") || text.contains("flashlight")) {
            val enable = when {
                text.contains("off") || text.contains("disable") || text.contains("stop") -> false
                text.contains("on") || text.contains("enable") || text.contains("turn on") -> true
                else -> null
            }
            return ParsedAction.Flashlight(enable)
        }

        // 10. ALARM & TIMER
        if (text.contains("alarm")) {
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

        if (text.contains("timer") || text.contains("countdown")) {
            val numRegex = Regex("(\\d+)\\s*(minute|min|second|sec)")
            val match = numRegex.find(text)
            if (match != null) {
                val value = match.groupValues[1].toIntOrNull() ?: 5
                val unit = match.groupValues[2]
                val seconds = if (unit.startsWith("min")) value * 60 else value
                return ParsedAction.SetTimer(seconds, "Jarvis Timer")
            }
            return ParsedAction.SetTimer(300, "Jarvis 5-Min Timer")
        }

        // 11. HYDRATION
        if (text.contains("water") || text.contains("drink water") || text.contains("hydrate") || text.contains("remind me to drink")) {
            val amount = if (text.contains("500")) 500 else 250
            return ParsedAction.DrinkWater(amount)
        }

        // 12. APPS & MEDIA
        if (text.contains("youtube")) {
            val cleanQuery = text
                .replace("play on youtube", "")
                .replace("play", "")
                .replace("youtube", "")
                .replace("on", "")
                .replace("search", "")
                .trim()
            return ParsedAction.YouTube(cleanQuery.ifBlank { null })
        }

        if (text.contains("instagram") || text.contains("insta") || text.contains("reels")) {
            val query = text.replace("open", "").replace("play", "").replace("instagram", "").replace("insta", "").trim()
            return ParsedAction.Instagram(query.ifBlank { null })
        }

        if (text.contains("tiktok") || text.contains("tik tok")) {
            return ParsedAction.TikTok
        }

        if (text.contains("facebook") || text.contains("fb")) {
            return ParsedAction.Facebook
        }

        if (text.contains("whatsapp") || text.contains("whats app")) {
            val msg = text.replace("open whatsapp", "")
                .replace("send whatsapp", "")
                .replace("whatsapp", "")
                .trim()
            return ParsedAction.WhatsApp(msg.ifBlank { null })
        }

        if (text.contains("camera") || text.contains("take photo") || text.contains("take picture")) {
            return ParsedAction.Camera
        }

        if (text.contains("calculator") || text.contains("calculate")) {
            return ParsedAction.Calculator
        }

        if (text.contains("what time is it") || text.contains("current time") || text.contains("what's the time") || text.contains("tell me the time") || text.contains("what date is it") || text.contains("today's date")) {
            return ParsedAction.TimeCheck
        }

        if (text.contains("diagnostic") || text.contains("telemetry") || text.contains("system report")) {
            return ParsedAction.SystemDiagnostics
        }

        if (text.startsWith("search for ") || text.startsWith("search ") || text.startsWith("google ")) {
            val query = text.removePrefix("search for ").removePrefix("search ").removePrefix("google ").trim()
            if (query.isNotBlank()) {
                return ParsedAction.WebSearch(query)
            }
        }

        if (text.startsWith("open ") || text.startsWith("launch ") || text.startsWith("start ")) {
            val appTarget = text.removePrefix("open ").removePrefix("launch ").removePrefix("start ").trim()
            return ParsedAction.OpenApp(appTarget)
        }

        return ParsedAction.Conversational(rawText)
    }
}
