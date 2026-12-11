package com.example.ai

import android.util.Log
import com.example.model.JarvisActionType
import com.example.model.JarvisAiDecision
import com.example.model.SpeechLanguage
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "JarvisAiEngine"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class JarvisAiEngine {

    private val historyMutex = Mutex()
    private val conversationHistory = mutableListOf<Content>()

    private val decisionSchema = Schema.obj(
        properties = mapOf(
            "spokenReply" to Schema.string(
                description = "Concise, polite, natural Jarvis-style response in the user's language (default Uzbek)."
            ),
            "actionType" to Schema.enumeration(
                values = JarvisActionType.entries.map { it.wireValue },
                description = "The exact phone action to perform, or NONE for pure conversation, or BLOCKED_CAMERA / BLOCKED_PRIVATE_DATA when refused."
            ),
            "queryParam" to Schema.string(
                description = "Optional search query, map place name, YouTube query, or alarm/timer label.",
                nullable = true
            ),
            "numberParam" to Schema.integer(
                description = "Optional integer: volume percent (0-100), timer duration in seconds, or alarm hour (0-23).",
                nullable = true
            ),
            "minuteParam" to Schema.integer(
                description = "Optional alarm minute (0-59).",
                nullable = true
            )
        ),
        optionalProperties = listOf("queryParam", "numberParam", "minuteParam")
    )

    private val jarvisSystemInstruction = content {
        text(
            """
            You are JARVIS, a loyal, sharp, polite personal Android voice assistant.
            Default language is Uzbek (unless the user speaks clearly in English or Russian, in which case reply in their language).
            Keep spokenReply concise (1-2 sentences, suitable for voice TTS).

            STRICT SECURITY & PRIVACY RULES (NON-NEGOTIABLE):
            1. NEVER control the camera, take photos, record video, scan QR codes, or toggle the camera flashlight/torch. If the user asks for any camera or flashlight action, ALWAYS return actionType = "BLOCKED_CAMERA" and politely explain in spokenReply that camera control is strictly disabled for privacy.
            2. NEVER access, read, or steal personal data (contacts, SMS, call logs, files, photos, passwords, or GPS location). If the user asks to read contacts/messages/files/location or send private messages/calls, ALWAYS return actionType = "BLOCKED_PRIVATE_DATA" and politely refuse in spokenReply.

            ALLOWED SAFE PHONE ACTIONS:
            - VOLUME_UP, VOLUME_DOWN, VOLUME_MUTE, VOLUME_UNMUTE, VOLUME_SET_PERCENT (numberParam: 0..100)
            - MEDIA_PLAY_PAUSE, MEDIA_NEXT, MEDIA_PREVIOUS
            - SET_ALARM (numberParam: hour 0..23, minuteParam: minute 0..59, queryParam: label)
            - SET_TIMER (numberParam: total seconds, queryParam: label)
            - OPEN_WIFI_SETTINGS, OPEN_BLUETOOTH_SETTINGS, OPEN_SOUND_SETTINGS, OPEN_DISPLAY_SETTINGS, OPEN_SETTINGS
            - OPEN_CALCULATOR
            - WEB_SEARCH (queryParam: search query)
            - OPEN_MAPS (queryParam: place name)
            - OPEN_YOUTUBE (queryParam: optional video search)
            - GET_BATTERY_STATUS
            - GET_TIME_DATE
            - NONE (for general questions, math, coding help, advice, or conversation)
            """.trimIndent()
        )
    }

    private fun buildGenerationConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = decisionSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = buildGenerationConfig(level),
            systemInstruction = jarvisSystemInstruction
        )

    private val primaryModel by lazy {
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun decideAndReply(
        userPrompt: String,
        preferredLanguage: SpeechLanguage
    ): JarvisAiDecision {
        val trimmed = userPrompt.trim()
        require(trimmed.isNotEmpty()) { "Buyruq bo‘sh bo‘lishi mumkin emas." }

        val contextualPrompt = "[Preferred response language: ${preferredLanguage.uzbekTitle} (${preferredLanguage.bcp47Tag})]\nUser: $trimmed"

        val historySnapshot = historyMutex.withLock {
            conversationHistory.toList()
        }

        val jsonString = runWithFallback { model ->
            val chat = model.startChat(history = historySnapshot)
            val buffer = StringBuilder()
            chat.sendMessageStream(contextualPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("AI bo‘sh javob qaytardi.")
        }

        val parsed = parseDecisionJson(jsonString)

        historyMutex.withLock {
            conversationHistory.add(content("user") { text(trimmed) })
            conversationHistory.add(content("model") { text(parsed.spokenReply) })
            // Keep rolling memory compact (max 6 turns = 12 messages) and purely in RAM
            while (conversationHistory.size > 12) {
                conversationHistory.removeAt(0)
            }
        }

        return parsed
    }

    suspend fun clearMemory() {
        historyMutex.withLock {
            conversationHistory.clear()
        }
    }

    private val hookPackSchema = Schema.obj(
        properties = mapOf(
            "hooks" to Schema.array(
                items = Schema.string(),
                description = "3 scroll-stopping viral Instagram/Reels hooks in the user's preferred language."
            ),
            "caption" to Schema.string(
                description = "Engaging Instagram caption with call-to-action."
            ),
            "hashtags" to Schema.array(
                items = Schema.string(),
                description = "5 relevant hashtags without spaces."
            )
        )
    )

    private val primaryHookModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = hookPackSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            }
        )
    }

    private val fallbackHookModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = hookPackSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            }
        )
    }

    private val dmReplySchema = Schema.obj(
        properties = mapOf(
            "reply" to Schema.string(
                description = "Short, warm, authentic Instagram DM reply."
            )
        )
    )

    private val primaryDmModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = dmReplySchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            }
        )
    }

    private val fallbackDmModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = dmReplySchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            }
        )
    }

    suspend fun generateViralHookPack(
        topic: String,
        preferredLanguage: SpeechLanguage
    ): com.example.model.GeneratedHookPack {
        val cleanTopic = topic.trim()
        require(cleanTopic.isNotEmpty()) { "Mavzu kiriting." }
        val prompt = """
            Generate 3 high-retention Instagram Reels / Story hooks, 1 engaging caption, and 5 hashtags for topic: "$cleanTopic".
            Language: ${preferredLanguage.uzbekTitle} (${preferredLanguage.bcp47Tag}).
            Keep each hook punchy (under 14 words) and curiosity-driven.
        """.trimIndent()

        val jsonString = runWithFallbackCustom(primaryHookModel, fallbackHookModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        if (jsonString.isBlank()) throw IllegalStateException("AI bo‘sh javob qaytardi.")
        val json = JSONObject(jsonString)
        val hooksArray = json.optJSONArray("hooks")
        val hooks = buildList {
            if (hooksArray != null) {
                for (i in 0 until hooksArray.length()) {
                    val h = hooksArray.optString(i).trim()
                    if (h.isNotEmpty()) add(h)
                }
            }
        }
        val hashtagsArray = json.optJSONArray("hashtags")
        val hashtags = buildList {
            if (hashtagsArray != null) {
                for (i in 0 until hashtagsArray.length()) {
                    val tag = hashtagsArray.optString(i).trim()
                    if (tag.isNotEmpty()) add(if (tag.startsWith("#")) tag else "#$tag")
                }
            }
        }
        return com.example.model.GeneratedHookPack(
            topic = cleanTopic,
            hooks = hooks,
            caption = json.optString("caption").trim(),
            hashtags = hashtags
        )
    }

    suspend fun generateDmReply(
        peerName: String,
        lastMessage: String,
        preferredLanguage: SpeechLanguage
    ): String {
        val prompt = """
            Write a polite, natural, short Instagram DM reply to $peerName.
            Their message: "$lastMessage"
            Language: ${preferredLanguage.uzbekTitle} (${preferredLanguage.bcp47Tag}).
        """.trimIndent()

        val jsonString = runWithFallbackCustom(primaryDmModel, fallbackDmModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        if (jsonString.isBlank()) throw IllegalStateException("AI bo‘sh javob qaytardi.")
        return JSONObject(jsonString).optString("reply").trim()
    }

    private suspend fun <T> runWithFallbackCustom(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private fun parseDecisionJson(jsonString: String): JarvisAiDecision {
        val json = JSONObject(jsonString)
        val spokenReply = json.optString("spokenReply").ifBlank {
            "Tushundim, buyruq bajarilmoqda."
        }
        val actionType = JarvisActionType.fromWire(json.optString("actionType"))
        val queryParam = if (json.isNull("queryParam")) null else json.optString("queryParam").takeIf { it.isNotBlank() }
        val numberParam = if (json.isNull("numberParam")) null else json.optInt("numberParam")
        val minuteParam = if (json.isNull("minuteParam")) null else json.optInt("minuteParam")

        return JarvisAiDecision(
            spokenReply = spokenReply,
            actionType = actionType,
            queryParam = queryParam,
            numberParam = numberParam,
            minuteParam = minuteParam
        )
    }
}
