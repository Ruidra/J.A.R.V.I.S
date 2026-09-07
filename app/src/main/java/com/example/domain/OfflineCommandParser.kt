package com.example.domain

import java.util.Calendar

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
    data class Conversational(val text: String) : ParsedAction()
}

object OfflineCommandParser {

    fun parse(rawText: String): ParsedAction {
        val text = rawText.lowercase().trim()

        // 1. Boss identity query
        if (text.contains("who is your boss") ||
            text.contains("who is his boss") ||
            text.contains("who do you work for") ||
            text.contains("who is the boss") ||
            text.contains("who created you")
        ) {
            return ParsedAction.WhoIsBoss
        }

        // 2. Volume controls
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

        // 3. Wi-Fi
        if (text.contains("wifi") || text.contains("wi-fi") || text.contains("wireless")) {
            return ParsedAction.WifiSettings
        }

        // 4. Permissions
        if (text.contains("permission") || text.contains("app permission") || text.contains("manage permissions")) {
            return ParsedAction.AppPermissions
        }

        // 5. Local files & storage
        if (text.contains("file") || text.contains("local file") || text.contains("storage") || text.contains("documents") || text.contains("downloads")) {
            return ParsedAction.LocalFiles
        }

        // 6. Water reminder & intake
        if (text.contains("water") || text.contains("drink water") || text.contains("hydrate") || text.contains("remind me to drink")) {
            val amount = if (text.contains("500")) 500 else 250
            return ParsedAction.DrinkWater(amount)
        }

        // 7. YouTube playback & search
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

        // 8. Instagram
        if (text.contains("instagram") || text.contains("insta") || text.contains("reels")) {
            val query = text.replace("open", "").replace("play", "").replace("instagram", "").replace("insta", "").trim()
            return ParsedAction.Instagram(query.ifBlank { null })
        }

        // 9. TikTok
        if (text.contains("tiktok") || text.contains("tik tok")) {
            return ParsedAction.TikTok
        }

        // 10. Facebook
        if (text.contains("facebook") || text.contains("fb")) {
            return ParsedAction.Facebook
        }

        // 11. Alarm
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

        // 12. Timer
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

        // 13. System diagnostics
        if (text.contains("diagnostic") || text.contains("battery") || text.contains("status") || text.contains("telemetry") || text.contains("system report")) {
            return ParsedAction.SystemDiagnostics
        }

        // 14. Flashlight / Torch
        if (text.contains("torch") || text.contains("flashlight")) {
            val enable = when {
                text.contains("off") || text.contains("disable") || text.contains("stop") -> false
                text.contains("on") || text.contains("enable") || text.contains("turn on") -> true
                else -> null
            }
            return ParsedAction.Flashlight(enable)
        }

        // 15. Bluetooth
        if (text.contains("bluetooth") || text.contains("blue tooth")) {
            return ParsedAction.Bluetooth
        }

        // 16. WhatsApp
        if (text.contains("whatsapp") || text.contains("whats app")) {
            val msg = text.replace("open whatsapp", "")
                .replace("send whatsapp", "")
                .replace("whatsapp", "")
                .trim()
            return ParsedAction.WhatsApp(msg.ifBlank { null })
        }

        // 17. Camera
        if (text.contains("camera") || text.contains("take photo") || text.contains("take picture")) {
            return ParsedAction.Camera
        }

        // 18. Calculator
        if (text.contains("calculator") || text.contains("calculate")) {
            return ParsedAction.Calculator
        }

        // 19. Time / Date Check
        if (text.contains("what time is it") || text.contains("current time") || text.contains("what's the time") || text.contains("tell me the time") || text.contains("what date is it") || text.contains("today's date")) {
            return ParsedAction.TimeCheck
        }

        // 20. Web Search
        if (text.startsWith("search for ") || text.startsWith("search ") || text.startsWith("google ")) {
            val query = text.removePrefix("search for ").removePrefix("search ").removePrefix("google ").trim()
            if (query.isNotBlank()) {
                return ParsedAction.WebSearch(query)
            }
        }

        // 21. Generic Open App
        if (text.startsWith("open ") || text.startsWith("launch ") || text.startsWith("start ")) {
            val appTarget = text.removePrefix("open ").removePrefix("launch ").removePrefix("start ").trim()
            return ParsedAction.OpenApp(appTarget)
        }

        return ParsedAction.Conversational(rawText)
    }
}
