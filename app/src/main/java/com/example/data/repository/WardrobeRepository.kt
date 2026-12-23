package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.ClimateTag
import com.example.data.model.PerfumeBottle
import com.example.data.model.ScenarioRule
import com.example.data.model.TimeOfDay
import com.example.data.model.WearLog
import com.example.data.seed.DefaultCollection
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class WardrobeRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to access your fragrance vault.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    fun observePerfumes(): Flow<List<PerfumeBottle>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/perfumes"
        emitAll(
            userDoc(uid).collection("perfumes")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PerfumeBottle::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(compareBy({ it.house.lowercase() }, { it.name.lowercase() }))
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeScenarios(): Flow<List<ScenarioRule>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/scenarios"
        emitAll(
            userDoc(uid).collection("scenarios")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ScenarioRule::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(compareBy({ it.custom }, { it.name.lowercase() }))
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeWearLogs(): Flow<List<WearLog>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/wearLogs"
        emitAll(
            userDoc(uid).collection("wearLogs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        WearLog::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    /**
     * Seeds the user's 24-bottle collection and 8 default scenarios once on first sign-in.
     */
    suspend fun seedInitialWardrobeIfNeeded(): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        return try {
            val perfumesRef = userDoc(uid).collection("perfumes")
            val existingPerfumes = perfumesRef.limit(1).get().await()
            val batch = db.batch()
            var hasWrites = false

            if (existingPerfumes.isEmpty) {
                DefaultCollection.bottles.forEach { bottle ->
                    val ref = perfumesRef.document(bottle.id)
                    batch.set(ref, bottleToCreateMap(uid, bottle))
                    hasWrites = true
                }
            }

            val scenariosRef = userDoc(uid).collection("scenarios")
            val existingScenarios = scenariosRef.limit(1).get().await()
            if (existingScenarios.isEmpty) {
                DefaultCollection.scenarios.forEach { scenario ->
                    val ref = scenariosRef.document(scenario.id)
                    batch.set(ref, scenarioToCreateMap(uid, scenario))
                    hasWrites = true
                }
            }

            if (hasWrites) {
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun addBottle(bottle: PerfumeBottle): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/perfumes"
        return try {
            val uid = requireUserId()
            require(bottle.house.isNotBlank() && bottle.name.isNotBlank()) {
                "House and perfume name are required."
            }
            val safeId = sanitizeId("${bottle.house}_${bottle.name}")
            val docId = if (safeId.isNotBlank()) "${safeId}_${UUID.randomUUID().toString().take(6)}" else "bottle_${UUID.randomUUID().toString().take(8)}"
            val ref = userDoc(uid).collection("perfumes").document(docId)
            path = ref.path
            ref.set(bottleToCreateMap(uid, bottle)).await()
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateBottleDetails(
        bottleId: String,
        climate: ClimateTag,
        favorite: Boolean,
        userNotes: String,
        sillage: Int,
        longevity: Int,
        timeOfDay: TimeOfDay,
        occasions: List<String>
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/perfumes/$bottleId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("perfumes").document(bottleId)
            path = ref.path
            val payload = mapOf(
                "climate" to climate.name,
                "favorite" to favorite,
                "userNotes" to userNotes.take(1000),
                "sillage" to sillage.coerceIn(1, 10),
                "longevity" to longevity.coerceIn(1, 10),
                "timeOfDay" to timeOfDay.name,
                "occasions" to occasions.take(20),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleFavorite(bottleId: String, favorite: Boolean): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/perfumes/$bottleId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("perfumes").document(bottleId)
            path = ref.path
            ref.update(
                mapOf(
                    "favorite" to favorite,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteBottle(bottleId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/perfumes/$bottleId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("perfumes").document(bottleId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun logWear(
        bottle: PerfumeBottle,
        scenarioName: String,
        climate: ClimateTag,
        wasOverride: Boolean,
        note: String = ""
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/wearLogs"
        return try {
            val uid = requireUserId()
            require(bottle.id.isNotBlank()) { "Bottle ID missing." }
            val logId = "log_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
            val logRef = userDoc(uid).collection("wearLogs").document(logId)
            val bottleRef = userDoc(uid).collection("perfumes").document(bottle.id)
            path = logRef.path

            val batch = db.batch()
            batch.set(
                logRef,
                mapOf(
                    "userId" to uid,
                    "bottleId" to bottle.id,
                    "bottleName" to bottle.name.take(120),
                    "house" to bottle.house.take(100),
                    "scenarioName" to scenarioName.ifBlank { "Freestyle" }.take(60),
                    "climate" to climate.name,
                    "wasOverride" to wasOverride,
                    "note" to note.take(500),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                bottleRef,
                mapOf(
                    "wearCount" to FieldValue.increment(1L),
                    "lastWornAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteWearLog(logId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/wearLogs/$logId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("wearLogs").document(logId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun updateScenarioOverride(scenarioId: String, overrideClimate: Boolean): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/scenarios/$scenarioId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("scenarios").document(scenarioId)
            path = ref.path
            ref.update(
                mapOf(
                    "overrideClimate" to overrideClimate,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveScenario(scenario: ScenarioRule, isNew: Boolean): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/scenarios"
        return try {
            val uid = requireUserId()
            require(scenario.name.isNotBlank()) { "Scenario name is required." }
            val docId = if (isNew || scenario.id.isBlank()) {
                val base = sanitizeId(scenario.name)
                if (base.isNotBlank()) "${base}_${UUID.randomUUID().toString().take(5)}"
                else "scenario_${UUID.randomUUID().toString().take(6)}"
            } else {
                scenario.id
            }
            val ref = userDoc(uid).collection("scenarios").document(docId)
            path = ref.path
            if (isNew || scenario.id.isBlank()) {
                ref.set(scenarioToCreateMap(uid, scenario)).await()
            } else {
                val sMin = scenario.sillageMin.coerceIn(1, 10)
                val sMax = scenario.sillageMax.coerceIn(sMin, 10)
                ref.update(
                    mapOf(
                        "name" to scenario.name.trim().take(60),
                        "description" to scenario.description.trim().take(240),
                        "iconKey" to scenario.iconKey.take(40),
                        "overrideClimate" to scenario.overrideClimate,
                        "preferredClimates" to scenario.preferredClimates.take(3),
                        "sillageMin" to sMin,
                        "sillageMax" to sMax,
                        "includedAccords" to scenario.includedAccords.take(15),
                        "excludedAccords" to scenario.excludedAccords.take(15),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteScenario(scenarioId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/scenarios/$scenarioId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("scenarios").document(scenarioId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun bottleToCreateMap(uid: String, bottle: PerfumeBottle): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "userId" to uid,
            "house" to bottle.house.trim().take(100),
            "name" to bottle.name.trim().take(120),
            "climate" to ClimateTag.fromRaw(bottle.climate).name,
            "year" to bottle.year.coerceIn(1900, 2100),
            "perfumer" to bottle.perfumer.trim().take(120),
            "concentration" to bottle.concentration.trim().ifBlank { "Eau de Parfum" }.take(60),
            "family" to bottle.family.trim().ifBlank { "Amber Woody" }.take(80),
            "topNotes" to bottle.topNotes.take(30),
            "heartNotes" to bottle.heartNotes.take(30),
            "baseNotes" to bottle.baseNotes.take(30),
            "accordTags" to bottle.accordTags.take(20),
            "longevity" to bottle.longevity.coerceIn(1, 10),
            "sillage" to bottle.sillage.coerceIn(1, 10),
            "timeOfDay" to TimeOfDay.fromRaw(bottle.timeOfDay).name,
            "occasions" to bottle.occasions.take(20),
            "visualGroup" to ClimateTag.fromRaw(bottle.visualGroup).name,
            "accentHueHex" to bottle.accentHueHex.take(10).ifBlank { "#D4AF63" },
            "referenceSource" to bottle.referenceSource.take(60).ifBlank { "Fragrantica / Parfumo" },
            "wearCount" to bottle.wearCount.coerceAtLeast(0),
            "favorite" to bottle.favorite,
            "userNotes" to bottle.userNotes.take(1000),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }

    private fun scenarioToCreateMap(uid: String, scenario: ScenarioRule): Map<String, Any> {
        val sMin = scenario.sillageMin.coerceIn(1, 10)
        val sMax = scenario.sillageMax.coerceIn(sMin, 10)
        return mapOf(
            "userId" to uid,
            "name" to scenario.name.trim().take(60),
            "description" to scenario.description.trim().take(240),
            "iconKey" to scenario.iconKey.take(40).ifBlank { "auto_awesome" },
            "overrideClimate" to scenario.overrideClimate,
            "preferredClimates" to scenario.preferredClimates.take(3),
            "sillageMin" to sMin,
            "sillageMax" to sMax,
            "includedAccords" to scenario.includedAccords.take(15),
            "excludedAccords" to scenario.excludedAccords.take(15),
            "custom" to scenario.custom,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    private fun sanitizeId(raw: String): String =
        raw.lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(60)
}
