package com.example.data

import android.content.Context
import android.util.Log
import com.example.core.firebase.FirebaseAvailability
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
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
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

data class GeneratedCallSummaryResult(
    val summaryText: String,
    val actionItems: List<String>,
    val sentiment: String,
)

class AiCallSummaryRepository(
    private val context: Context? = null,
) {

    private val summarySchema = Schema.obj(
        properties = mapOf(
            "summaryText" to Schema.string(description = "Concise 2-3 sentence summary of the phone call"),
            "actionItems" to Schema.array(
                items = Schema.string(),
                description = "Up to 4 clear follow-up action items from the call"
            ),
            "sentiment" to Schema.enumeration(
                values = listOf("Positive", "Neutral", "Urgent", "Warning"),
                description = "Overall tone of the conversation"
            ),
        ),
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = summarySchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val systemPrompt = content {
        text(
            "You are Callix AI Call Assistant. Summarize phone call transcripts accurately, " +
                "extract concrete follow-up action items, and classify the call sentiment."
        )
    }

    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt,
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt,
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; falling back to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; falling back to gemini-3.5-flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun summarizeCall(
        contactName: String,
        phoneNumber: String,
        transcript: String,
        languageCode: String,
    ): GeneratedCallSummaryResult {
        val firebaseReady = context?.let { FirebaseAvailability.isFirebaseAvailable(it) } ?: false
        if (!firebaseReady) {
            return buildOfflineFallbackSummary(contactName, phoneNumber, transcript, languageCode)
        }

        val langInstruction = if (languageCode == "ar") {
            "Respond in Arabic for summaryText and actionItems, keeping sentiment as one of Positive, Neutral, Urgent, Warning."
        } else {
            "Respond in crisp, natural English."
        }
        val prompt = """
            Caller / Contact: $contactName ($phoneNumber)
            $langInstruction
            Call Transcript / Notes:
            $transcript
        """.trimIndent()

        return try {
            val rawJson = runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString()
            }

            if (rawJson.isBlank()) {
                throw IllegalStateException("AI model returned an empty summary.")
            }

            val obj = JSONObject(rawJson)
            val summaryText = obj.getString("summaryText")
            val sentiment = obj.optString("sentiment", "Neutral")
            val itemsArray = obj.optJSONArray("actionItems")
            val items = buildList {
                if (itemsArray != null) {
                    for (i in 0 until itemsArray.length()) {
                        val item = itemsArray.optString(i)
                        if (item.isNotBlank()) add(item)
                    }
                }
            }
            GeneratedCallSummaryResult(
                summaryText = summaryText,
                actionItems = items,
                sentiment = sentiment,
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Cloud AI unavailable or offline; using local summary fallback", e)
            buildOfflineFallbackSummary(contactName, phoneNumber, transcript, languageCode)
        }
    }

    private fun buildOfflineFallbackSummary(
        contactName: String,
        phoneNumber: String,
        transcript: String,
        languageCode: String,
    ): GeneratedCallSummaryResult {
        val cleanSnippet = transcript.trim().take(220)
        val isSpamLike = listOf("warranty", "urgent", "otp", "reward", "suspended", "claim")
            .any { cleanSnippet.lowercase().contains(it) }

        return if (languageCode == "ar") {
            GeneratedCallSummaryResult(
                summaryText = "ملخص محلي (بدون اتصال Firebase): مكالمة مع $contactName ($phoneNumber). $cleanSnippet",
                actionItems = if (isSpamLike) {
                    listOf("مراجعة الرقم في قائمة الحظر", "عدم مشاركة أي رموز تحقق")
                } else {
                    listOf("متابعة النقاط المتفق عليها مع $contactName", "جدولة تذكير اتصال إذا لزم الأمر")
                },
                sentiment = if (isSpamLike) "Warning" else "Neutral",
            )
        } else {
            GeneratedCallSummaryResult(
                summaryText = "Local offline summary for call with $contactName ($phoneNumber): $cleanSnippet",
                actionItems = if (isSpamLike) {
                    listOf("Verify caller before answering again", "Block or report number if unsolicited")
                } else {
                    listOf("Follow up with $contactName on discussed topics", "Schedule a callback reminder if needed")
                },
                sentiment = if (isSpamLike) "Warning" else "Neutral",
            )
        }
    }

    private companion object {
        const val TAG = "AiCallSummaryRepo"
        const val PRIMARY_TIMEOUT_MS = 25_000L
        const val FALLBACK_TIMEOUT_MS = 35_000L
        val TRANSIENT_REGEX = Regex("\\b(?:429|503|504)\\b")
        val NON_TRANSIENT_REGEX = Regex("\\b(?:400|401|403)\\b")
        val TRANSIENT_PHRASES = listOf(
            "unavailable", "overloaded", "high demand", "resource exhausted",
            "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
        )
    }
}
