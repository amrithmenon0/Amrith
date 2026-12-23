package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ClimateTag(val label: String, val symbol: String, val shortLabel: String) {
    WARM("Warm", "☀️", "Warm"),
    VERSATILE("Versatile", "⚖️", "Versatile"),
    COOL("Cool", "❄️", "Cool");

    companion object {
        fun fromRaw(raw: String?): ClimateTag =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: VERSATILE
    }
}

enum class TimeOfDay(val label: String) {
    DAY("Day"),
    NIGHT("Night"),
    ANY("Day & Night");

    companion object {
        fun fromRaw(raw: String?): TimeOfDay =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ANY
    }
}

enum class CriteriaState {
    NEUTRAL,
    INCLUDE,
    EXCLUDE;

    fun next(): CriteriaState = when (this) {
        NEUTRAL -> INCLUDE
        INCLUDE -> EXCLUDE
        EXCLUDE -> NEUTRAL
    }
}

data class AccordEntry(val name: String, val strength: Int)

@Keep
@IgnoreExtraProperties
data class PerfumeBottle(
    @DocumentId val id: String = "",
    val userId: String = "",
    val house: String = "",
    val name: String = "",
    val climate: String = ClimateTag.VERSATILE.name,
    val year: Int = 2020,
    val perfumer: String = "",
    val concentration: String = "Eau de Parfum",
    val family: String = "",
    val topNotes: List<String> = emptyList(),
    val heartNotes: List<String> = emptyList(),
    val baseNotes: List<String> = emptyList(),
    val accordTags: List<String> = emptyList(),
    val longevity: Int = 7,
    val sillage: Int = 7,
    val timeOfDay: String = TimeOfDay.ANY.name,
    val occasions: List<String> = emptyList(),
    val visualGroup: String = ClimateTag.VERSATILE.name,
    val accentHueHex: String = "#D4AF63",
    val referenceSource: String = "Fragrantica / Parfumo",
    val wearCount: Int = 0,
    val favorite: Boolean = false,
    val userNotes: String = "",
    val lastWornAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val climateTag: ClimateTag get() = ClimateTag.fromRaw(climate)
    val visualClimate: ClimateTag get() = ClimateTag.fromRaw(visualGroup)
    val timeOfDayTag: TimeOfDay get() = TimeOfDay.fromRaw(timeOfDay)
    val fullTitle: String get() = "$house $name".trim()

    val parsedAccords: List<AccordEntry>
        get() = accordTags.mapNotNull { raw ->
            val parts = raw.split(":")
            if (parts.isEmpty()) return@mapNotNull null
            val accordName = parts[0].trim()
            val strength = parts.getOrNull(1)?.trim()?.toIntOrNull()?.coerceIn(10, 100) ?: 65
            if (accordName.isEmpty()) null else AccordEntry(accordName, strength)
        }

    val allNotes: List<String>
        get() = (topNotes + heartNotes + baseNotes).distinct()

    val monogram: String
        get() = house.split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifEmpty { "S" }
}

@Keep
@IgnoreExtraProperties
data class ScenarioRule(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val description: String = "",
    val iconKey: String = "auto_awesome",
    val overrideClimate: Boolean = false,
    val preferredClimates: List<String> = listOf("WARM", "VERSATILE", "COOL"),
    val sillageMin: Int = 1,
    val sillageMax: Int = 10,
    val includedAccords: List<String> = emptyList(),
    val excludedAccords: List<String> = emptyList(),
    val custom: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WearLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val bottleId: String = "",
    val bottleName: String = "",
    val house: String = "",
    val scenarioName: String = "",
    val climate: String = ClimateTag.VERSATILE.name,
    val wasOverride: Boolean = false,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class FilterCriteriaState(
    val selectedClimate: ClimateTag? = null,
    val activeScenarioId: String? = null,
    val overrideClimateEnabled: Boolean = false,
    val noteCriteria: Map<String, CriteriaState> = emptyMap(),
    val accordCriteria: Map<String, CriteriaState> = emptyMap(),
    val houseCriteria: Map<String, CriteriaState> = emptyMap(),
    val timeOfDayFilter: TimeOfDay? = null,
    val minSillage: Int = 1,
    val maxSillage: Int = 10,
    val excludeWornLastDays: Int = 0,
    val favoritesOnly: Boolean = false
) {
    val activeIncludeCount: Int
        get() = noteCriteria.values.count { it == CriteriaState.INCLUDE } +
            accordCriteria.values.count { it == CriteriaState.INCLUDE } +
            houseCriteria.values.count { it == CriteriaState.INCLUDE }

    val activeExcludeCount: Int
        get() = noteCriteria.values.count { it == CriteriaState.EXCLUDE } +
            accordCriteria.values.count { it == CriteriaState.EXCLUDE } +
            houseCriteria.values.count { it == CriteriaState.EXCLUDE }

    val hasActiveFilters: Boolean
        get() = selectedClimate != null ||
            activeIncludeCount > 0 ||
            activeExcludeCount > 0 ||
            timeOfDayFilter != null ||
            minSillage > 1 ||
            maxSillage < 10 ||
            excludeWornLastDays > 0 ||
            favoritesOnly
}

data class ScoredBottle(
    val bottle: PerfumeBottle,
    val score: Double,
    val usedClimateOverride: Boolean,
    val matchReasons: List<String>
)

data class ConciergeRecommendation(
    val selectedBottleId: String,
    val spokenReply: String,
    val reasoning: String,
    val appliedOverride: Boolean,
    val overrideExplanation: String,
    val suggestedIncludes: List<String>,
    val suggestedExcludes: List<String>,
    val alternativeBottleIds: List<String>
)

data class ConciergeMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val recommendation: ConciergeRecommendation? = null,
    val isError: Boolean = false
)

sealed interface DataUiState<out T> {
    data object Loading : DataUiState<Nothing>
    data class Success<T>(val data: T) : DataUiState<T>
    data class Error(val message: String) : DataUiState<Nothing>
}

sealed interface ConciergeStatus {
    data object Idle : ConciergeStatus
    data object Listening : ConciergeStatus
    data object Thinking : ConciergeStatus
    data class Streaming(val partialText: String) : ConciergeStatus
    data object Speaking : ConciergeStatus
    data class Error(val message: String) : ConciergeStatus
}
