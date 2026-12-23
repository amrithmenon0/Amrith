package com.example.data.ai

import android.util.Log
import com.example.data.model.ClimateTag
import com.example.data.model.ConciergeRecommendation
import com.example.data.model.PerfumeBottle
import com.example.data.model.ScenarioRule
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
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

class ConciergeService {

    companion object {
        private const val TAG = "SillageConcierge"
        private const val PRIMARY_BUDGET_MS = 25_000L
        private const val SECONDARY_BUDGET_MS = 35_000L
        private val RETRYABLE_CODES = Regex("\\b(429|503|504)\\b")
        private val FATAL_CODES = Regex("\\b(400|401|403)\\b")
        private val RETRYABLE_TERMS = listOf(
            "unavailable", "overloaded", "high demand",
            "resource_exhausted", "resource exhausted", "quota",
            "rate limit", "too many requests", "deadline exceeded"
        )
    }

    private val outputSchema = Schema.obj(
        properties = mapOf(
            "selectedBottleId" to Schema.string(description = "Matching bottle id from the catalog"),
            "spokenReply" to Schema.string(description = "Natural 2-3 sentence spoken answer"),
            "reasoning" to Schema.string(description = "Concise note, accord, and scenario rationale"),
            "appliedOverride" to Schema.boolean(description = "True when occasion overrode climate"),
            "overrideExplanation" to Schema.string(description = "Short explanation when appliedOverride is true"),
            "suggestedIncludes" to Schema.array(Schema.string(), description = "Desired accords or notes"),
            "suggestedExcludes" to Schema.array(Schema.string(), description = "Avoided accords or notes"),
            "alternativeBottleIds" to Schema.array(Schema.string(), description = "Up to 2 backup bottle ids")
        )
    )

    private val conciergePersona = content {
        text(
            "You are the personal fragrance advisor inside Sillage. " +
                "Recommend strictly from the collector's listed bottles using their exact id. " +
                "Always obey excluded notes, accords, and houses. " +
                "Match the requested climate unless climate override is allowed by the user or scenario, " +
                "in which case set appliedOverride to true and explain why in overrideExplanation. " +
                "Write spokenReply in 2 to 3 crisp, elegant sentences suited for voice playback, " +
                "weaving in key notes, perfumer, and performance details."
        )
    }

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = outputSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryClient by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = conciergePersona
        )
    }

    private val backupClient by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = conciergePersona
        )
    }

    private val turnHistory = mutableListOf<Content>()

    fun resetConversation() {
        turnHistory.clear()
    }

    private fun canFailover(error: Exception): Boolean {
        if (error is RequestTimeoutException || error is QuotaExceededException) return true
        if (error is ServerException) {
            val lower = error.message.orEmpty().lowercase()
            if ("app check" in lower || FATAL_CODES.containsMatchIn(lower)) return false
            return RETRYABLE_CODES.containsMatchIn(lower) || RETRYABLE_TERMS.any { it in lower }
        }
        return false
    }

    private suspend fun <T> executeWithFailover(action: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_BUDGET_MS) { action(primaryClient) }
        } catch (timeout: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary timed out; switching to flash-lite backup", timeout)
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (error: Exception) {
            if (!canFailover(error)) throw error
            Log.w(TAG, "Primary transient failure; switching to flash-lite backup", error)
        }
        return withTimeout(SECONDARY_BUDGET_MS) { action(backupClient) }
    }

    suspend fun askConcierge(
        userPrompt: String,
        bottles: List<PerfumeBottle>,
        activeClimate: ClimateTag?,
        activeScenario: ScenarioRule?,
        overrideClimateEnabled: Boolean,
        activeIncludes: List<String>,
        activeExcludes: List<String>,
        onStreamingText: (String) -> Unit
    ): ConciergeRecommendation {
        val inventorySummary = bottles.joinToString("\n") { bottle ->
            val accords = bottle.parsedAccords.joinToString(", ") { "${it.name}:${it.strength}" }
            val notes = bottle.allNotes.take(10).joinToString(", ")
            val occ = bottle.occasions.joinToString(", ")
            "id=${bottle.id} | ${bottle.house} ${bottle.name} (${bottle.year}, ${bottle.perfumer}) | " +
                "climate=${bottle.climate} | sillage=${bottle.sillage} longevity=${bottle.longevity} | " +
                "time=${bottle.timeOfDay} | accords=[$accords] | notes=[$notes] | occasions=[$occ] | worn=${bottle.wearCount}"
        }

        val requestPayload = buildString {
            appendLine("Request: $userPrompt")
            appendLine("Climate filter: ${activeClimate?.label ?: "Any"}")
            appendLine("Scenario: ${activeScenario?.name ?: "None"}")
            appendLine("Climate override allowed: $overrideClimateEnabled")
            if (activeIncludes.isNotEmpty()) appendLine("Include: ${activeIncludes.joinToString(", ")}")
            if (activeExcludes.isNotEmpty()) appendLine("Exclude: ${activeExcludes.joinToString(", ")}")
            appendLine("Wardrobe (${bottles.size} bottles):")
            appendLine(inventorySummary)
        }

        val jsonOutput = executeWithFailover { model ->
            val chat = model.startChat(history = turnHistory.toList())
            val sb = StringBuilder()
            chat.sendMessageStream(requestPayload).collect { chunk ->
                val text = chunk.text
                if (!text.isNullOrEmpty()) {
                    sb.append(text)
                    onStreamingText(previewSpokenField(sb.toString()))
                }
            }
            sb.toString()
        }

        if (jsonOutput.isBlank()) {
            throw IllegalStateException("The advisor returned an empty reply. Please try again.")
        }

        val recommendation = decodeRecommendation(jsonOutput, bottles)
        turnHistory.add(content("user") { text(userPrompt) })
        turnHistory.add(content("model") { text("Selected ${recommendation.selectedBottleId}. ${recommendation.spokenReply}") })
        while (turnHistory.size > 10) {
            turnHistory.removeAt(0)
        }
        return recommendation
    }

    private fun previewSpokenField(raw: String): String {
        val key = "\"spokenReply\""
        val start = raw.indexOf(key)
        if (start < 0) return "Reviewing your wardrobe…"
        val colon = raw.indexOf(':', start + key.length)
        if (colon < 0) return "Reviewing your wardrobe…"
        val quote = raw.indexOf('"', colon + 1)
        if (quote < 0) return "Reviewing your wardrobe…"
        val tail = raw.substring(quote + 1)
        val closing = tail.indexOf('"')
        val visible = if (closing >= 0) tail.substring(0, closing) else tail
        return visible.replace("\\n", " ").replace("\\\"", "\"").ifBlank { "Composing your pick…" }
    }

    private fun decodeRecommendation(raw: String, bottles: List<PerfumeBottle>): ConciergeRecommendation {
        val obj = JSONObject(raw)
        val ids = bottles.map { it.id }.toSet()
        val chosen = obj.optString("selectedBottleId")
        val resolvedId = if (chosen in ids) {
            chosen
        } else {
            bottles.firstOrNull {
                it.id.equals(chosen, ignoreCase = true) || chosen.contains(it.name, ignoreCase = true)
            }?.id ?: bottles.firstOrNull()?.id.orEmpty()
        }

        fun readList(key: String, limit: Int): List<String> {
            val arr = obj.optJSONArray(key) ?: return emptyList()
            return buildList {
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i).trim()
                    if (v.isNotEmpty() && size < limit) add(v)
                }
            }
        }

        val alts = readList("alternativeBottleIds", 4)
            .filter { it in ids && it != resolvedId }
            .distinct()
            .take(2)

        return ConciergeRecommendation(
            selectedBottleId = resolvedId,
            spokenReply = obj.optString("spokenReply", "Here is a curated selection from your wardrobe."),
            reasoning = obj.optString("reasoning", ""),
            appliedOverride = obj.optBoolean("appliedOverride", false),
            overrideExplanation = obj.optString("overrideExplanation", ""),
            suggestedIncludes = readList("suggestedIncludes", 3),
            suggestedExcludes = readList("suggestedExcludes", 3),
            alternativeBottleIds = alts
        )
    }
}
