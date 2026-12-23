package com.example.domain

import com.example.data.model.CriteriaState
import com.example.data.model.FilterCriteriaState
import com.example.data.model.PerfumeBottle
import com.example.data.model.ScenarioRule
import com.example.data.model.ScoredBottle
import com.example.data.model.TimeOfDay
import java.util.concurrent.TimeUnit

object SelectorEngine {

    /**
     * Evaluates all bottles against inclusive/exclusive criteria, climate selection,
     * and scenario climate override rules.
     */
    fun evaluate(
        bottles: List<PerfumeBottle>,
        criteria: FilterCriteriaState,
        scenario: ScenarioRule?,
        nowEpochMs: Long = System.currentTimeMillis()
    ): List<ScoredBottle> {
        val includeNotes = criteria.noteCriteria.filterValues { it == CriteriaState.INCLUDE }.keys
            .map { it.lowercase() }
        val excludeNotes = criteria.noteCriteria.filterValues { it == CriteriaState.EXCLUDE }.keys
            .map { it.lowercase() }

        val includeAccords = criteria.accordCriteria.filterValues { it == CriteriaState.INCLUDE }.keys
            .map { it.lowercase() }
        val excludeAccords = criteria.accordCriteria.filterValues { it == CriteriaState.EXCLUDE }.keys
            .map { it.lowercase() }

        val includeHouses = criteria.houseCriteria.filterValues { it == CriteriaState.INCLUDE }.keys
            .map { it.lowercase() }
        val excludeHouses = criteria.houseCriteria.filterValues { it == CriteriaState.EXCLUDE }.keys
            .map { it.lowercase() }

        val scenarioOverrideActive = scenario != null && criteria.overrideClimateEnabled

        return bottles.mapNotNull { bottle ->
            val bottleNotes = bottle.allNotes.map { it.lowercase() }
            val bottleAccords = bottle.parsedAccords.associate { it.name.lowercase() to it.strength }
            val bottleHouse = bottle.house.lowercase()
            val reasons = mutableListOf<String>()

            // Strict House exclusions / inclusions
            if (excludeHouses.any { it == bottleHouse }) return@mapNotNull null
            if (includeHouses.isNotEmpty() && includeHouses.none { it == bottleHouse }) return@mapNotNull null
            if (includeHouses.isNotEmpty()) reasons.add("House match: ${bottle.house}")

            // Strict Note exclusions / inclusions (substring-friendly so "Rose" matches "Bulgarian Rose", "Oud" matches "Borneo Oud")
            if (excludeNotes.any { ex -> bottleNotes.any { it.contains(ex) } || bottleAccords.keys.any { it.contains(ex) } }) {
                return@mapNotNull null
            }
            if (includeNotes.any { inc -> bottleNotes.none { it.contains(inc) } && bottleAccords.keys.none { it.contains(inc) } }) {
                return@mapNotNull null
            }
            includeNotes.forEach { inc ->
                val matched = bottle.allNotes.firstOrNull { it.lowercase().contains(inc) }
                    ?: bottle.parsedAccords.firstOrNull { it.name.lowercase().contains(inc) }?.name
                if (matched != null) reasons.add("Has $matched")
            }

            // Strict Accord exclusions / inclusions
            if (excludeAccords.any { ex -> bottleAccords.keys.any { it.contains(ex) } }) {
                return@mapNotNull null
            }
            if (includeAccords.any { inc -> bottleAccords.keys.none { it.contains(inc) } }) {
                return@mapNotNull null
            }
            includeAccords.forEach { inc ->
                val matched = bottle.parsedAccords.firstOrNull { it.name.lowercase().contains(inc) }?.name
                if (matched != null) reasons.add("$matched accord")
            }

            // Favorites filter
            if (criteria.favoritesOnly && !bottle.favorite) return@mapNotNull null

            // Time of day filter
            if (criteria.timeOfDayFilter != null &&
                criteria.timeOfDayFilter != TimeOfDay.ANY &&
                bottle.timeOfDayTag != TimeOfDay.ANY &&
                bottle.timeOfDayTag != criteria.timeOfDayFilter
            ) {
                return@mapNotNull null
            }

            // Sillage bounds
            if (bottle.sillage < criteria.minSillage || bottle.sillage > criteria.maxSillage) {
                return@mapNotNull null
            }

            // Recently worn cooldown
            if (criteria.excludeWornLastDays > 0 && bottle.lastWornAt != null) {
                val daysSince = TimeUnit.MILLISECONDS.toDays(nowEpochMs - bottle.lastWornAt.toDate().time)
                if (daysSince < criteria.excludeWornLastDays) {
                    return@mapNotNull null
                }
            }

            // Climate vs Scenario Climate Override logic
            var usedOverride = false
            val targetClimate = criteria.selectedClimate
            if (targetClimate != null) {
                val exactMatch = bottle.climateTag == targetClimate
                val versatileBridge = bottle.climateTag == com.example.data.model.ClimateTag.VERSATILE

                if (!exactMatch && !versatileBridge) {
                    if (scenarioOverrideActive && scenario != null) {
                        val occasionMatches = bottle.occasions.any { it.equals(scenario.name, ignoreCase = true) }
                        val accordAffinity = scenario.includedAccords.any { pref ->
                            bottleAccords.keys.any { it.contains(pref.lowercase()) }
                        }
                        val sillageInScenario = bottle.sillage in scenario.sillageMin..scenario.sillageMax
                        // Override allows opposite-climate bottles matching the scenario mood
                        if (occasionMatches || accordAffinity || sillageInScenario) {
                            usedOverride = true
                            reasons.add("Override: ${scenario.name} unlocks ${bottle.climateTag.symbol} ${bottle.climateTag.label}")
                        } else {
                            return@mapNotNull null
                        }
                    } else {
                        return@mapNotNull null
                    }
                } else if (exactMatch) {
                    reasons.add("${bottle.climateTag.symbol} ${bottle.climateTag.label} climate fit")
                } else {
                    reasons.add("⚖️ Versatile across climates")
                }
            }

            // Compute Ranking Score
            var score = 50.0

            if (targetClimate != null && bottle.climateTag == targetClimate) {
                score += 18.0
            } else if (usedOverride) {
                score += 10.0 // Still ranks high when scenario explicitly overrides climate
            }

            if (scenario != null) {
                if (bottle.occasions.any { it.equals(scenario.name, ignoreCase = true) }) {
                    score += 22.0
                    reasons.add("Curated for ${scenario.name}")
                }
                if (bottle.sillage in scenario.sillageMin..scenario.sillageMax) {
                    score += 8.0
                } else {
                    score -= 6.0
                }
                val accordBoost = scenario.includedAccords.sumOf { pref ->
                    val match = bottleAccords.entries.firstOrNull { it.key.contains(pref.lowercase()) }
                    if (match != null) (match.value / 15.0) else 0.0
                }
                score += accordBoost.coerceAtMost(18.0)

                val scenarioPenalty = scenario.excludedAccords.count { ex ->
                    bottleAccords.keys.any { it.contains(ex.lowercase()) }
                } * 14.0
                score -= scenarioPenalty
            }

            // Boost explicit include matches
            score += (includeNotes.size + includeAccords.size) * 6.0

            // Subtle rotation fairness: slightly favor bottles worn less recently
            if (bottle.lastWornAt == null) {
                score += 6.0
                if (reasons.size < 3) reasons.add("Fresh in rotation")
            } else {
                val daysSince = TimeUnit.MILLISECONDS.toDays(nowEpochMs - bottle.lastWornAt.toDate().time)
                score += daysSince.coerceAtMost(14).toDouble() * 0.4
            }

            if (bottle.favorite) {
                score += 5.0
                if (reasons.size < 4) reasons.add("Favorite bottle")
            }

            ScoredBottle(
                bottle = bottle,
                score = score,
                usedClimateOverride = usedOverride,
                matchReasons = reasons.distinct().take(4)
            )
        }.sortedByDescending { it.score }
    }
}
