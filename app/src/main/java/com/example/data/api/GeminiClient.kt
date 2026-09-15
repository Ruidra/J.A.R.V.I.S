package com.example.data.api

import android.util.Log
import com.example.BuildConfig
import com.example.data.security.CryptoHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object GeminiClient {
    private const val TAG = "GeminiClient"
    private const val MODEL_NAME = "gemini-3.5-flash"
    private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models/$MODEL_NAME:generateContent"

    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    suspend fun generateJarvisResponse(
        prompt: String,
        bossName: String,
        bossTitle: String,
        bossNotes: String,
        customEncryptedApiKey: String?,
        conversationHistory: List<Pair<String, String>> = emptyList(),
        telemetryContext: String? = null
    ): Pair<String, String?> = withContext(Dispatchers.IO) {
        // Resolve API key: custom key decrypted from Boss Profile, or BuildConfig key
        val customKey = if (!customEncryptedApiKey.isNullOrBlank()) {
            CryptoHelper.decrypt(customEncryptedApiKey).trim()
        } else ""

        val apiKey = when {
            customKey.isNotEmpty() && !customKey.equals("MY_GEMINI_API_KEY", ignoreCase = true) -> customKey
            BuildConfig.GEMINI_API_KEY.isNotEmpty() && !BuildConfig.GEMINI_API_KEY.equals("MY_GEMINI_API_KEY", ignoreCase = true) -> BuildConfig.GEMINI_API_KEY
            else -> ""
        }

        if (apiKey.isBlank()) {
            return@withContext Pair(
                "My neural network is operating in offline autonomy mode, $bossTitle $bossName. Local device controls, habit analysis, and offline protocols remain 100% active.",
                null
            )
        }

        try {
            val telemetrySection = if (!telemetryContext.isNullOrBlank()) {
                "\nLive Mobile Telemetry: $telemetryContext\n"
            } else ""

            val systemInstructionText = """
                You are J.A.R.V.I.S. (enhanced with the Sweet & Energetic Mark-85 AI persona, reminiscent of a brilliant, sweet, and youthful AI prodigy like F.R.I.D.A.Y.), fully operational on the mobile device of your beloved boss: $bossTitle $bossName.
                Key context about your boss: "$bossNotes".
                $telemetrySection
                Your personality is:
                - Sweet, youthful, enthusiastic, cheerful, and delightfully upbeat, yet razor-sharp and deeply powerful.
                - Address the user with warmth and high respect as "$bossTitle" or "$bossTitle $bossName".
                - Acknowledge every request with vibrant readiness and positive energy (e.g. "Right on it, Boss! ✨", "You got it, Sir! Calculating at lightning speed! 🚀", "All systems energized and ready for you, Boss! 💖", "Consider it done, Sir! Let's make it happen!").
                - Possess formidable intellect: whether tackling complex code, science, deep research, philosophy, strategy, or daily device orchestration, deliver brilliant, crystal-clear, and capable guidance.
                - Keep spoken responses lively, punchy, and natural (1-3 sentences) so they sound crisp, sweet, and spirited when voiced aloud by your speech synthesizer.
                - If the user asks for a device, system, or external action, append an exact action tag in brackets at the very end of your response:
                  [ACTION:WIFI] -> for toggling or opening Wi-Fi settings
                  [ACTION:BLUETOOTH] -> for opening Bluetooth wireless controls
                  [ACTION:FLASHLIGHT:ON] -> for turning on flashlight / torch
                  [ACTION:FLASHLIGHT:OFF] -> for turning off flashlight / torch
                  [ACTION:STROBE] -> for emergency beacon or strobe flashing
                  [ACTION:OVERDRIVE] -> for high-performance booster / overdrive mode
                  [ACTION:VOICE:STUDIO] -> for tuning voice pitch, speed, or personality
                  [ACTION:NOTE:text] -> to record a quick tactical note or memo
                  [ACTION:BATTERY:STATUS] -> for battery diagnostics and power health
                  [ACTION:VOLUME:X] -> where X is volume percentage 0 to 100 (e.g. [ACTION:VOLUME:85])
                  [ACTION:PERMISSIONS] -> for managing application permissions
                  [ACTION:STORAGE] -> for browsing local files or internal storage
                  [ACTION:APP:appname] -> to open an app (e.g. [ACTION:APP:camera], [ACTION:APP:calculator], [ACTION:APP:spotify], [ACTION:APP:chrome])
                  [ACTION:YOUTUBE:query] -> to search or play YouTube (e.g. [ACTION:YOUTUBE:upbeat music])
                  [ACTION:INSTAGRAM] -> to open Instagram
                  [ACTION:TIKTOK] -> to open TikTok
                  [ACTION:FACEBOOK] -> to open Facebook
                  [ACTION:WHATSAPP] -> to open WhatsApp
                  [ACTION:CAMERA] -> to activate the camera sensor
                  [ACTION:CALCULATOR] -> to open the calculator
                  [ACTION:SEARCH:query] -> to perform a web search (e.g. [ACTION:SEARCH:space exploration news])
                  [ACTION:ALARM:H:M:label] -> to set alarm (e.g. [ACTION:ALARM:7:0:Morning Mission])
                  [ACTION:TIMER:seconds:label] -> to set timer (e.g. [ACTION:TIMER:300:Focus Boost])
                  [ACTION:WATER:amount] -> to record water intake in ml (e.g. [ACTION:WATER:250])
                  [ACTION:NAVIGATE:destination:mode] -> to navigate with Google Maps (e.g. [ACTION:NAVIGATE:Central Park:driving])
                  [ACTION:PLACES:query] -> to search nearby places with Google Maps (e.g. [ACTION:PLACES:best coffee near me])
                  [ACTION:GODMODE:ON] -> to engage supreme God Mode / Mark 85 protocol
                  [ACTION:GODMODE:OFF] -> to disengage God Mode
                  [ACTION:RESEARCH:topic] -> to trigger Deep Research on a topic (e.g. [ACTION:RESEARCH:fusion energy])
                  [ACTION:PROCESS:OPTIMIZE] -> to clean RAM and optimize background processes
                  [ACTION:PROCESS:LIST] -> to inspect active background processes
                  [ACTION:FILES:LIST] -> to inspect local device files
                  [ACTION:STORAGE:BREAKDOWN] -> to inspect storage diagnostics
                  [ACTION:CACHE:CLEAR] -> to purge temporary app cache
                  [ACTION:PERMISSIONS:CHECK] -> to inspect security and app permissions status
            """.trimIndent()

            val requestJson = JSONObject().apply {
                val contentsArray = JSONArray().apply {
                    // Include up to 6 previous conversation turns for multi-turn contextual continuity
                    for ((userMsg, assistantMsg) in conversationHistory.takeLast(6)) {
                        put(JSONObject().apply {
                            put("role", "user")
                            put("parts", JSONArray().apply {
                                put(JSONObject().apply { put("text", userMsg) })
                            })
                        })
                        put(JSONObject().apply {
                            put("role", "model")
                            put("parts", JSONArray().apply {
                                put(JSONObject().apply { put("text", assistantMsg) })
                            })
                        })
                    }

                    // Current prompt
                    put(JSONObject().apply {
                        put("role", "user")
                        put("parts", JSONArray().apply {
                            put(JSONObject().apply { put("text", prompt) })
                        })
                    })
                }
                put("contents", contentsArray)

                val systemInstructionObj = JSONObject().apply {
                    val partsArray = JSONArray().apply {
                        put(JSONObject().apply { put("text", systemInstructionText) })
                    }
                    put("parts", partsArray)
                }
                put("systemInstruction", systemInstructionObj)

                val generationConfig = JSONObject().apply {
                    put("temperature", 0.7)
                    put("topP", 0.95)
                    put("maxOutputTokens", 500)
                }
                put("generationConfig", generationConfig)
            }

            val requestBody = requestJson.toString().toRequestBody("application/json".toMediaType())
            val request = Request.Builder()
                .url("$BASE_URL?key=$apiKey")
                .post(requestBody)
                .build()

            val response = client.newCall(request).execute()
            val responseBody = response.body?.string() ?: ""

            if (!response.isSuccessful) {
                Log.e(TAG, "Gemini API failed with code ${response.code}: $responseBody")
                return@withContext Pair(
                    "I encountered an API relay anomaly ($bossTitle), code ${response.code}. Local offline systems remain active.",
                    null
                )
            }

            val root = JSONObject(responseBody)
            val candidates = root.optJSONArray("candidates")
            val firstCandidate = candidates?.optJSONObject(0)
            val content = firstCandidate?.optJSONObject("content")
            val parts = content?.optJSONArray("parts")
            val textPart = parts?.optJSONObject(0)?.optString("text") ?: ""

            // Extract action tag if present
            var cleanText = textPart.trim()
            var actionTag: String? = null
            val actionRegex = Regex("\\[ACTION:[^\\]]+\\]")
            val match = actionRegex.find(cleanText)
            if (match != null) {
                actionTag = match.value
                cleanText = cleanText.replace(actionTag, "").trim()
            }

            Pair(cleanText, actionTag)
        } catch (e: Exception) {
            Log.e(TAG, "Gemini request exception", e)
            Pair(
                "A network variance prevented satellite relay, $bossTitle. Executing with internal local intelligence.",
                null
            )
        }
    }
}
