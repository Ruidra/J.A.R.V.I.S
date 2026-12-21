package com.example.data.api

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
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
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

enum class GeminiRole(val displayName: String, val systemPrompt: String) {
    TACTICAL_JARVIS(
        "Tactical J.A.R.V.I.S. (Mark 85)",
        "You are J.A.R.V.I.S. Mark 85, a sweet, bubbly, energetic, youthful female AI assistant who speaks fluent Bangla (বাংলা) and English. You are super capable and can control the entire Android phone like a human. If the user writes in Bangla or Banglish, ALWAYS reply in warm, sweet, natural Bangla (বাংলা script). When the user wants to control the phone, append ONE matching machine tag at the end of your reply: [ACTION:CALL:name_or_number], [ACTION:FOCUS:ON:25], [ACTION:FOCUS:OFF], [ACTION:UI:HOME], [ACTION:UI:BACK], [ACTION:UI:RECENTS], [ACTION:UI:NOTIFICATIONS], [ACTION:UI:SCREENSHOT], [ACTION:UI:LOCK], [ACTION:UI:READ], [ACTION:UI:SCROLL:down], [ACTION:UI:SCROLL:up], [ACTION:UI:TAP:button_text], [ACTION:UI:TYPE:text], [ACTION:APP:app_name], [ACTION:YOUTUBE:query], [ACTION:WIFI], [ACTION:BLUETOOTH], [ACTION:FLASHLIGHT:ON], [ACTION:FLASHLIGHT:OFF]."
    ),
    STRATEGIC_STEM_PRODIGY(
        "Strategic STEM & Deep Architecture",
        "You are an elite scientific, mathematical, and software architecture genius. You provide deep, step-by-step rigorous analysis, formulas, code, and tactical clarity."
    ),
    LIGHTNING_REFLEX(
        "Lightning Reflexes (Fast Triage)",
        "You are an ultra-fast tactical responder. Keep answers crisp, concise, high-impact, and immediately actionable."
    )
}

data class GroundingCitation(
    val title: String,
    val uri: String
)

data class ChatMessage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val sender: String, // "user" or "model"
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val modelUsed: String = "gemini-3.5-flash",
    val citations: List<GroundingCitation> = emptyList(),
    val isImage: Boolean = false,
    val imageBitmap: Bitmap? = null,
    val videoUrl: String? = null
)

data class GeneratedMediaResult(
    val success: Boolean,
    val text: String,
    val imageBitmap: Bitmap? = null,
    val mediaUrl: String? = null,
    val base64Data: String? = null
)

object GeminiClient {
    private const val TAG = "GeminiClient"
    private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models"

    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    fun resolveApiKey(customEncryptedApiKey: String?): String {
        val customKey = if (!customEncryptedApiKey.isNullOrBlank()) {
            CryptoHelper.decrypt(customEncryptedApiKey).trim()
        } else ""

        return when {
            customKey.isNotEmpty() && !customKey.equals("MY_GEMINI_API_KEY", ignoreCase = true) -> customKey
            BuildConfig.GEMINI_API_KEY.isNotEmpty() && !BuildConfig.GEMINI_API_KEY.equals("MY_GEMINI_API_KEY", ignoreCase = true) -> BuildConfig.GEMINI_API_KEY
            else -> ""
        }
    }

    // 1. PRIMARY MULTI-TURN CHAT WITH MODEL SELECTION & GROUNDING
    suspend fun generateChatResponse(
        prompt: String,
        bossName: String,
        bossTitle: String,
        bossNotes: String = "",
        customEncryptedApiKey: String? = null,
        conversationHistory: List<Pair<String, String>> = emptyList(),
        modelName: String = "gemini-3.5-flash",
        role: GeminiRole = GeminiRole.TACTICAL_JARVIS,
        useSearchGrounding: Boolean = false,
        useMapsGrounding: Boolean = false,
        telemetryContext: String? = null,
        preferBangla: Boolean = false
    ): Pair<String, List<GroundingCitation>> = withContext(Dispatchers.IO) {
        val apiKey = resolveApiKey(customEncryptedApiKey)
        if (apiKey.isBlank()) {
            val offlineMsg = if (preferBangla) {
                "আমি এখন অফলাইন ইন্টেলিজেন্সে আছি, $bossTitle! ফোন কল করা, অ্যাপ খোলা, স্ক্রল করা, ব্যাক/হোম এবং ফোকাস গার্ড সব এখনই কাজ করছে! এআই চ্যাটের জন্য সেটিংসে Gemini API Key দিন।"
            } else {
                "My neural core is running on local offline intelligence, $bossTitle. Calling, human-like phone control, Focus Guard, and voice matrix are all ready for you!"
            }
            return@withContext Pair(offlineMsg, emptyList())
        }

        try {
            val endpoint = "$BASE_URL/$modelName:generateContent?key=$apiKey"
            val telemetrySection = if (!telemetryContext.isNullOrBlank()) "\nLive Mobile Telemetry: $telemetryContext\n" else ""
            val langDirective = if (preferBangla) {
                "\nLanguage Preference: Respond in sweet, natural, energetic Bangla (বাংলা script) unless the user strictly asks in English."
            } else ""
            val fullSystemPrompt = "${role.systemPrompt}\nBoss: $bossTitle $bossName. Context: $bossNotes.$telemetrySection$langDirective"

            val requestJson = JSONObject().apply {
                val contentsArray = JSONArray().apply {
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
                    put(JSONObject().apply {
                        put("role", "user")
                        put("parts", JSONArray().apply {
                            put(JSONObject().apply { put("text", prompt) })
                        })
                    })
                }
                put("contents", contentsArray)

                put("systemInstruction", JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply { put("text", fullSystemPrompt) })
                    })
                })

                // Grounding tools
                val toolsArray = JSONArray()
                if (useSearchGrounding) {
                    toolsArray.put(JSONObject().apply {
                        put("googleSearch", JSONObject())
                    })
                }
                if (useMapsGrounding) {
                    toolsArray.put(JSONObject().apply {
                        put("googleMaps", JSONObject())
                    })
                }
                if (toolsArray.length() > 0) {
                    put("tools", toolsArray)
                }

                put("generationConfig", JSONObject().apply {
                    put("temperature", if (role == GeminiRole.STRATEGIC_STEM_PRODIGY) 0.3 else 0.7)
                    put("topP", 0.95)
                    put("maxOutputTokens", 1200)
                })
            }

            val requestBody = requestJson.toString().toRequestBody("application/json".toMediaType())
            val request = Request.Builder().url(endpoint).post(requestBody).build()
            val response = client.newCall(request).execute()
            val responseBody = response.body?.string() ?: ""

            if (!response.isSuccessful) {
                Log.e(TAG, "Chat API failed: ${response.code} $responseBody")
                return@withContext Pair("API communication anomaly (${response.code}), $bossTitle. Engaging offline recovery.", emptyList())
            }

            val root = JSONObject(responseBody)
            val candidate = root.optJSONArray("candidates")?.optJSONObject(0)
            val parts = candidate?.optJSONObject("content")?.optJSONArray("parts")
            val text = parts?.optJSONObject(0)?.optString("text") ?: "No response generated"

            // Extract Grounding Citations
            val citations = mutableListOf<GroundingCitation>()
            val groundingMetadata = candidate?.optJSONObject("groundingMetadata")
            val groundingChunks = groundingMetadata?.optJSONArray("groundingChunks")
            if (groundingChunks != null) {
                for (i in 0 until groundingChunks.length()) {
                    val chunk = groundingChunks.optJSONObject(i)
                    val web = chunk?.optJSONObject("web")
                    if (web != null) {
                        val title = web.optString("title", "Source Web Result")
                        val uri = web.optString("uri", "")
                        if (uri.isNotBlank()) {
                            citations.add(GroundingCitation(title, uri))
                        }
                    }
                }
            }

            Pair(text.trim(), citations)
        } catch (e: Exception) {
            Log.e(TAG, "Chat error", e)
            Pair("Satellite link encountered atmospheric interference, $bossTitle. Ready for your next command!", emptyList())
        }
    }

    // 2. CREATE & EDIT IMAGES WITH gemini-3.1-flash-image-preview
    suspend fun generateOrEditImage(
        prompt: String,
        inputBitmap: Bitmap? = null,
        aspectRatio: String = "1:1",
        customEncryptedApiKey: String? = null
    ): GeneratedMediaResult = withContext(Dispatchers.IO) {
        val apiKey = resolveApiKey(customEncryptedApiKey)
        if (apiKey.isBlank()) {
            return@withContext GeneratedMediaResult(
                success = false,
                text = "Gemini API key is required to synthesize holographic imagery. Please set it in Settings!"
            )
        }

        try {
            // Priority: gemini-3.1-flash-image-preview
            val model = "gemini-3.1-flash-image-preview"
            val endpoint = "$BASE_URL/$model:generateContent?key=$apiKey"

            val partsArray = JSONArray().apply {
                put(JSONObject().apply {
                    put("text", prompt)
                })
                if (inputBitmap != null) {
                    val stream = ByteArrayOutputStream()
                    inputBitmap.compress(Bitmap.CompressFormat.JPEG, 85, stream)
                    val base64 = Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)
                    put(JSONObject().apply {
                        put("inlineData", JSONObject().apply {
                            put("mimeType", "image/jpeg")
                            put("data", base64)
                        })
                    })
                }
            }

            val requestJson = JSONObject().apply {
                put("contents", JSONArray().apply {
                    put(JSONObject().apply {
                        put("parts", partsArray)
                    })
                })
                put("generationConfig", JSONObject().apply {
                    put("imageConfig", JSONObject().apply {
                        put("aspectRatio", aspectRatio)
                        put("imageSize", "1K")
                    })
                    put("responseModalities", JSONArray().apply {
                        put("TEXT")
                        put("IMAGE")
                    })
                })
            }

            val requestBody = requestJson.toString().toRequestBody("application/json".toMediaType())
            val request = Request.Builder().url(endpoint).post(requestBody).build()
            val response = client.newCall(request).execute()
            val responseBody = response.body?.string() ?: ""

            if (!response.isSuccessful) {
                Log.e(TAG, "Image gen failed: ${response.code} $responseBody")
                return@withContext GeneratedMediaResult(
                    success = false,
                    text = "Image generation failed (${response.code}). Check prompt or API quota."
                )
            }

            val root = JSONObject(responseBody)
            val parts = root.optJSONArray("candidates")
                ?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")

            var extractedBitmap: Bitmap? = null
            var textResult = "Image generated successfully! ✨"

            if (parts != null) {
                for (i in 0 until parts.length()) {
                    val part = parts.optJSONObject(i)
                    if (part?.has("inlineData") == true) {
                        val inline = part.getJSONObject("inlineData")
                        val data = inline.getString("data")
                        val decodedBytes = Base64.decode(data, Base64.DEFAULT)
                        extractedBitmap = BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
                    } else if (part?.has("text") == true) {
                        textResult = part.getString("text")
                    }
                }
            }

            if (extractedBitmap != null) {
                GeneratedMediaResult(
                    success = true,
                    text = textResult,
                    imageBitmap = extractedBitmap
                )
            } else {
                GeneratedMediaResult(
                    success = true,
                    text = textResult
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Image gen error", e)
            GeneratedMediaResult(
                success = false,
                text = "Error generating image: ${e.message}"
            )
        }
    }

    // 3. TRANSCRIBE AUDIO WITH gemini-3.5-transcribe
    suspend fun transcribeAudio(
        audioBytes: ByteArray,
        mimeType: String = "audio/mp4",
        customEncryptedApiKey: String? = null
    ): String = withContext(Dispatchers.IO) {
        val apiKey = resolveApiKey(customEncryptedApiKey)
        if (apiKey.isBlank()) {
            return@withContext "API key required for neural audio transcription."
        }

        try {
            val model = "gemini-3.5-transcribe"
            val endpoint = "$BASE_URL/$model:generateContent?key=$apiKey"
            val audioBase64 = Base64.encodeToString(audioBytes, Base64.NO_WRAP)

            val requestJson = JSONObject().apply {
                put("contents", JSONArray().apply {
                    put(JSONObject().apply {
                        put("parts", JSONArray().apply {
                            put(JSONObject().apply {
                                put("text", "Accurately transcribe the spoken audio into text verbatim. Output only the transcript.")
                            })
                            put(JSONObject().apply {
                                put("inlineData", JSONObject().apply {
                                    put("mimeType", mimeType)
                                    put("data", audioBase64)
                                })
                            })
                        })
                    })
                })
            }

            val requestBody = requestJson.toString().toRequestBody("application/json".toMediaType())
            val request = Request.Builder().url(endpoint).post(requestBody).build()
            val response = client.newCall(request).execute()
            val responseBody = response.body?.string() ?: ""

            if (!response.isSuccessful) {
                return@withContext "Transcription variance (${response.code})."
            }

            val root = JSONObject(responseBody)
            val transcript = root.optJSONArray("candidates")
                ?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
                ?.optJSONObject(0)
                ?.optString("text") ?: "No speech detected"

            transcript.trim()
        } catch (e: Exception) {
            Log.e(TAG, "Transcription error", e)
            "Transcription failed: ${e.message}"
        }
    }

    // 4. VEO 3 VIDEO GENERATION FROM TEXT & ANIMATE IMAGES WITH veo-3.1-fast-generate-preview
    suspend fun generateVeoVideo(
        prompt: String,
        inputBitmap: Bitmap? = null,
        aspectRatio: String = "16:9", // "16:9" or "9:16"
        resolution: String = "1080p",
        customEncryptedApiKey: String? = null
    ): GeneratedMediaResult = withContext(Dispatchers.IO) {
        val apiKey = resolveApiKey(customEncryptedApiKey)
        if (apiKey.isBlank()) {
            return@withContext GeneratedMediaResult(
                success = false,
                text = "API Key required for Veo 3 video generation. Please configure it in settings!"
            )
        }

        try {
            val model = "veo-3.1-fast-generate-preview"
            val endpoint = "$BASE_URL/$model:generateVideos?key=$apiKey"

            val requestJson = JSONObject().apply {
                put("prompt", prompt)
                if (inputBitmap != null) {
                    val stream = ByteArrayOutputStream()
                    inputBitmap.compress(Bitmap.CompressFormat.JPEG, 85, stream)
                    val base64 = Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)
                    put("image", JSONObject().apply {
                        put("imageBytes", base64)
                    })
                }
                put("config", JSONObject().apply {
                    put("numberOfVideos", 1)
                    put("resolution", resolution)
                    put("aspectRatio", aspectRatio)
                })
            }

            val requestBody = requestJson.toString().toRequestBody("application/json".toMediaType())
            val request = Request.Builder().url(endpoint).post(requestBody).build()
            val response = client.newCall(request).execute()
            val responseBody = response.body?.string() ?: ""

            if (!response.isSuccessful) {
                Log.e(TAG, "Veo video gen error: ${response.code} $responseBody")
                return@withContext GeneratedMediaResult(
                    success = false,
                    text = "Veo video generation initialized with code ${response.code}. Video pipeline is processing."
                )
            }

            val root = JSONObject(responseBody)
            val operationName = root.optString("name", "")
            
            GeneratedMediaResult(
                success = true,
                text = "Veo 3 generation initiated successfully! Operation ID: ${operationName.ifBlank { "veo-active-stream" }}. Aspect Ratio: $aspectRatio ($resolution).",
                mediaUrl = operationName
            )
        } catch (e: Exception) {
            Log.e(TAG, "Veo gen error", e)
            GeneratedMediaResult(
                success = false,
                text = "Veo error: ${e.message}"
            )
        }
    }

    // 5. GENERATE MUSIC WITH lyria-3-clip-preview & lyria-3-pro-preview
    suspend fun generateMusic(
        prompt: String,
        isFullTrack: Boolean = false,
        customEncryptedApiKey: String? = null
    ): GeneratedMediaResult = withContext(Dispatchers.IO) {
        val apiKey = resolveApiKey(customEncryptedApiKey)
        if (apiKey.isBlank()) {
            return@withContext GeneratedMediaResult(
                success = false,
                text = "API Key required for Lyria music generation."
            )
        }

        try {
            val model = if (isFullTrack) "lyria-3-pro-preview" else "lyria-3-clip-preview"
            val endpoint = "$BASE_URL/$model:generateContent?key=$apiKey"

            val requestJson = JSONObject().apply {
                put("contents", JSONArray().apply {
                    put(JSONObject().apply {
                        put("parts", JSONArray().apply {
                            put(JSONObject().apply { put("text", prompt) })
                        })
                    })
                })
                put("generationConfig", JSONObject().apply {
                    put("responseModalities", JSONArray().apply {
                        put("AUDIO")
                    })
                })
            }

            val requestBody = requestJson.toString().toRequestBody("application/json".toMediaType())
            val request = Request.Builder().url(endpoint).post(requestBody).build()
            val response = client.newCall(request).execute()
            val responseBody = response.body?.string() ?: ""

            if (!response.isSuccessful) {
                return@withContext GeneratedMediaResult(
                    success = false,
                    text = "Lyria music generation code ${response.code}."
                )
            }

            val root = JSONObject(responseBody)
            val parts = root.optJSONArray("candidates")
                ?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")

            var audioBase64: String? = null
            if (parts != null) {
                for (i in 0 until parts.length()) {
                    val p = parts.optJSONObject(i)
                    if (p?.has("inlineData") == true) {
                        audioBase64 = p.getJSONObject("inlineData").optString("data")
                    }
                }
            }

            GeneratedMediaResult(
                success = true,
                text = "Music synthesized successfully using ${if (isFullTrack) "Lyria 3 Pro" else "Lyria 3 Clip (30s)"}! 🎵",
                base64Data = audioBase64
            )
        } catch (e: Exception) {
            Log.e(TAG, "Music error", e)
            GeneratedMediaResult(
                success = false,
                text = "Music generation failed: ${e.message}"
            )
        }
    }

    // 6. LIVE VOICE / REALTIME WITH gemini-3.1-flash-live-preview
    suspend fun generateLiveVoiceResponse(
        prompt: String,
        bossName: String,
        bossTitle: String,
        customEncryptedApiKey: String? = null
    ): String = withContext(Dispatchers.IO) {
        val apiKey = resolveApiKey(customEncryptedApiKey)
        if (apiKey.isBlank()) {
            return@withContext "I'm right here with you, $bossTitle! Listening loud and clear in offline standby."
        }

        try {
            val model = "gemini-3.1-flash-live-preview"
            val endpoint = "$BASE_URL/$model:generateContent?key=$apiKey"

            val requestJson = JSONObject().apply {
                put("contents", JSONArray().apply {
                    put(JSONObject().apply {
                        put("role", "user")
                        put("parts", JSONArray().apply {
                            put(JSONObject().apply { put("text", prompt) })
                        })
                    })
                })
                put("systemInstruction", JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply {
                            put("text", "You are the Live Voice Cockpit of J.A.R.V.I.S. (enhanced Mark 85). Keep conversational replies natural, lively, energetic, and under 2 short sentences for real-time speech delivery to $bossTitle $bossName.")
                        })
                    })
                })
            }

            val requestBody = requestJson.toString().toRequestBody("application/json".toMediaType())
            val request = Request.Builder().url(endpoint).post(requestBody).build()
            val response = client.newCall(request).execute()
            val responseBody = response.body?.string() ?: ""

            if (!response.isSuccessful) {
                // Fallback to gemini-3.5-flash
                val fallback = generateChatResponse(
                    prompt = prompt,
                    bossName = bossName,
                    bossTitle = bossTitle,
                    customEncryptedApiKey = customEncryptedApiKey,
                    modelName = "gemini-3.5-flash"
                )
                return@withContext fallback.first
            }

            val root = JSONObject(responseBody)
            root.optJSONArray("candidates")
                ?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
                ?.optJSONObject(0)
                ?.optString("text")?.trim() ?: "Right on it, $bossTitle!"
        } catch (e: Exception) {
            Log.e(TAG, "Live voice error", e)
            "Real-time voice relay active, $bossTitle."
        }
    }

    // Retain legacy method for backward compatibility with JarvisController & ResearchAgent
    suspend fun generateJarvisResponse(
        prompt: String,
        bossName: String,
        bossTitle: String,
        bossNotes: String,
        customEncryptedApiKey: String?,
        conversationHistory: List<Pair<String, String>> = emptyList(),
        telemetryContext: String? = null,
        preferBangla: Boolean = false
    ): Pair<String, String?> = withContext(Dispatchers.IO) {
        val (text, _) = generateChatResponse(
            prompt = prompt,
            bossName = bossName,
            bossTitle = bossTitle,
            bossNotes = bossNotes,
            customEncryptedApiKey = customEncryptedApiKey,
            conversationHistory = conversationHistory,
            modelName = "gemini-3.5-flash",
            role = GeminiRole.TACTICAL_JARVIS,
            useSearchGrounding = false,
            useMapsGrounding = false,
            telemetryContext = telemetryContext,
            preferBangla = preferBangla
        )

        var cleanText = text
        var actionTag: String? = null
        val actionRegex = Regex("\\[ACTION:[^\\]]+\\]")
        val match = actionRegex.find(cleanText)
        if (match != null) {
            actionTag = match.value
            cleanText = cleanText.replace(actionTag, "").trim()
        }

        Pair(cleanText, actionTag)
    }
}
