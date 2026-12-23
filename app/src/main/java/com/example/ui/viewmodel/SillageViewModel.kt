package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.ConciergeService
import com.example.data.model.ClimateTag
import com.example.data.model.ConciergeMessage
import com.example.data.model.ConciergeRecommendation
import com.example.data.model.ConciergeStatus
import com.example.data.model.CriteriaState
import com.example.data.model.DataUiState
import com.example.data.model.FilterCriteriaState
import com.example.data.model.PerfumeBottle
import com.example.data.model.ScenarioRule
import com.example.data.model.ScoredBottle
import com.example.data.model.TimeOfDay
import com.example.data.model.WearLog
import com.example.data.repository.WardrobeRepository
import com.example.data.voice.VoiceEngine
import com.example.domain.SelectorEngine
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.random.Random

class SillageViewModel(
    private val repository: WardrobeRepository,
    val voiceEngine: VoiceEngine,
    private val conciergeService: ConciergeService = ConciergeService()
) : ViewModel() {

    private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

    private val _isSeeding = MutableStateFlow(false)
    val isSeeding: StateFlow<Boolean> = _isSeeding.asStateFlow()

    val perfumesState: StateFlow<DataUiState<List<PerfumeBottle>>> = repository.observePerfumes()
        .map<List<PerfumeBottle>, DataUiState<List<PerfumeBottle>>> { DataUiState.Success(it) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            emit(DataUiState.Error((fsError ?: error).message ?: "Failed to load fragrance vault."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = DataUiState.Loading
        )

    val scenariosState: StateFlow<DataUiState<List<ScenarioRule>>> = repository.observeScenarios()
        .map<List<ScenarioRule>, DataUiState<List<ScenarioRule>>> { DataUiState.Success(it) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            emit(DataUiState.Error((fsError ?: error).message ?: "Failed to load scenarios."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = DataUiState.Loading
        )

    val wearLogsState: StateFlow<DataUiState<List<WearLog>>> = repository.observeWearLogs()
        .map<List<WearLog>, DataUiState<List<WearLog>>> { DataUiState.Success(it) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            emit(DataUiState.Error((fsError ?: error).message ?: "Failed to load wear history."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = DataUiState.Loading
        )

    private val _criteria = MutableStateFlow(FilterCriteriaState())
    val criteria: StateFlow<FilterCriteriaState> = _criteria.asStateFlow()

    private val _pickedBottle = MutableStateFlow<ScoredBottle?>(null)
    val pickedBottle: StateFlow<ScoredBottle?> = _pickedBottle.asStateFlow()

    private val _runnerUps = MutableStateFlow<List<ScoredBottle>>(emptyList())
    val runnerUps: StateFlow<List<ScoredBottle>> = _runnerUps.asStateFlow()

    private val _conciergeStatus = MutableStateFlow<ConciergeStatus>(ConciergeStatus.Idle)
    val conciergeStatus: StateFlow<ConciergeStatus> = _conciergeStatus.asStateFlow()

    private val _conciergeMessages = MutableStateFlow<List<ConciergeMessage>>(
        listOf(
            ConciergeMessage(
                id = "welcome",
                isUser = false,
                text = "Welcome to Sillage. Tell me your occasion, weather, or notes you want to wear or avoid—and whether the occasion can override your climate tags."
            )
        )
    )
    val conciergeMessages: StateFlow<List<ConciergeMessage>> = _conciergeMessages.asStateFlow()

    private val _selectedDetailBottleId = MutableStateFlow<String?>(null)
    val selectedDetailBottleId: StateFlow<String?> = _selectedDetailBottleId.asStateFlow()

    val matchingBottles: StateFlow<List<ScoredBottle>> = combine(
        perfumesState,
        scenariosState,
        _criteria
    ) { pState, sState, crit ->
        val bottles = (pState as? DataUiState.Success)?.data ?: return@combine emptyList()
        val scenarios = (sState as? DataUiState.Success)?.data.orEmpty()
        val activeScenario = scenarios.firstOrNull { it.id == crit.activeScenarioId }
        SelectorEngine.evaluate(bottles, crit, activeScenario)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList()
    )

    init {
        viewModelScope.launch {
            _isSeeding.value = true
            repository.seedInitialWardrobeIfNeeded().onFailure { e ->
                _snackbarMessage.tryEmit(e.message ?: "Unable to initialize wardrobe.")
            }
            _isSeeding.value = false
        }
        viewModelScope.launch {
            voiceEngine.isSpeaking.collect { speaking ->
                if (!speaking && _conciergeStatus.value is ConciergeStatus.Speaking) {
                    _conciergeStatus.value = ConciergeStatus.Idle
                }
            }
        }
    }

    // ---- Criteria & Scenario Controls ----

    fun selectClimate(climate: ClimateTag?) {
        _criteria.update { current ->
            current.copy(selectedClimate = if (current.selectedClimate == climate) null else climate)
        }
        _pickedBottle.value = null
    }

    fun selectScenario(scenario: ScenarioRule?) {
        _criteria.update { current ->
            if (scenario == null || current.activeScenarioId == scenario.id) {
                current.copy(activeScenarioId = null, overrideClimateEnabled = false)
            } else {
                current.copy(
                    activeScenarioId = scenario.id,
                    overrideClimateEnabled = scenario.overrideClimate
                )
            }
        }
        _pickedBottle.value = null
    }

    fun setOverrideClimateEnabled(enabled: Boolean) {
        _criteria.update { it.copy(overrideClimateEnabled = enabled) }
        _pickedBottle.value = null
    }

    fun cycleAccordCriteria(accord: String) {
        _criteria.update { current ->
            val map = current.accordCriteria.toMutableMap()
            val next = (map[accord] ?: CriteriaState.NEUTRAL).next()
            if (next == CriteriaState.NEUTRAL) map.remove(accord) else map[accord] = next
            current.copy(accordCriteria = map)
        }
        _pickedBottle.value = null
    }

    fun cycleNoteCriteria(note: String) {
        _criteria.update { current ->
            val map = current.noteCriteria.toMutableMap()
            val next = (map[note] ?: CriteriaState.NEUTRAL).next()
            if (next == CriteriaState.NEUTRAL) map.remove(note) else map[note] = next
            current.copy(noteCriteria = map)
        }
        _pickedBottle.value = null
    }

    fun cycleHouseCriteria(house: String) {
        _criteria.update { current ->
            val map = current.houseCriteria.toMutableMap()
            val next = (map[house] ?: CriteriaState.NEUTRAL).next()
            if (next == CriteriaState.NEUTRAL) map.remove(house) else map[house] = next
            current.copy(houseCriteria = map)
        }
        _pickedBottle.value = null
    }

    fun setTimeOfDayFilter(time: TimeOfDay?) {
        _criteria.update { it.copy(timeOfDayFilter = time) }
        _pickedBottle.value = null
    }

    fun setSillageRange(min: Int, max: Int) {
        _criteria.update { it.copy(minSillage = min.coerceIn(1, 10), maxSillage = max.coerceIn(min, 10)) }
        _pickedBottle.value = null
    }

    fun setCooldownDays(days: Int) {
        _criteria.update { it.copy(excludeWornLastDays = days.coerceAtLeast(0)) }
        _pickedBottle.value = null
    }

    fun toggleFavoritesOnly() {
        _criteria.update { it.copy(favoritesOnly = !it.favoritesOnly) }
        _pickedBottle.value = null
    }

    fun clearCriteria() {
        _criteria.value = FilterCriteriaState()
        _pickedBottle.value = null
        _runnerUps.value = emptyList()
    }

    fun applyConciergeCriteria(rec: ConciergeRecommendation) {
        _criteria.update { current ->
            val accords = current.accordCriteria.toMutableMap()
            rec.suggestedIncludes.forEach { accords[it] = CriteriaState.INCLUDE }
            rec.suggestedExcludes.forEach { accords[it] = CriteriaState.EXCLUDE }
            current.copy(accordCriteria = accords)
        }
        _snackbarMessage.tryEmit("Applied concierge criteria to Selector.")
    }

    // ---- Deterministic Pick ----

    fun pickBestScent(surprise: Boolean = false) {
        val candidates = matchingBottles.value
        if (candidates.isEmpty()) {
            _pickedBottle.value = null
            _runnerUps.value = emptyList()
            _snackbarMessage.tryEmit("No bottles match your filters. Try relaxing an exclusion or enabling Climate Override.")
            return
        }
        val currentId = _pickedBottle.value?.bottle?.id
        val pool = if (surprise && candidates.size > 1) {
            candidates.filter { it.bottle.id != currentId }
        } else if (candidates.size > 1 && currentId == candidates.first().bottle.id) {
            candidates.drop(1)
        } else {
            candidates
        }

        val winner = if (surprise) {
            pool[Random.nextInt(pool.size.coerceAtMost(6))]
        } else {
            pool.first()
        }
        _pickedBottle.value = winner
        _runnerUps.value = candidates.filter { it.bottle.id != winner.bottle.id }.take(3)
    }

    fun speakPickedBottle() {
        val scored = _pickedBottle.value ?: return
        val b = scored.bottle
        val overrideNote = if (scored.usedClimateOverride) {
            val activeName = currentScenario()?.name ?: "your scenario"
            " This uses your $activeName climate override, unlocking a ${b.climateTag.label.lowercase()} bottle."
        } else {
            ""
        }
        val topNotes = b.topNotes.take(3).joinToString(", ")
        val speech = "Today I recommend ${b.house} ${b.name}. Opening with $topNotes, it offers ${b.sillage} out of 10 sillage and ${b.longevity} out of 10 longevity.$overrideNote"
        voiceEngine.speak(speech, force = true)
    }

    // ---- Two-Way AI Voice Concierge ----

    fun startVoiceInput() {
        _conciergeStatus.value = ConciergeStatus.Listening
        voiceEngine.startListening(
            onFinalResult = { transcript ->
                askConcierge(transcript)
            },
            onError = { message ->
                _conciergeStatus.value = ConciergeStatus.Error(message)
            }
        )
    }

    fun stopVoiceInput() {
        voiceEngine.stopListening()
        if (_conciergeStatus.value is ConciergeStatus.Listening) {
            _conciergeStatus.value = ConciergeStatus.Idle
        }
    }

    fun askConcierge(prompt: String) {
        val cleaned = prompt.trim()
        if (cleaned.isEmpty()) return
        val bottles = (perfumesState.value as? DataUiState.Success)?.data.orEmpty()
        if (bottles.isEmpty()) {
            _conciergeStatus.value = ConciergeStatus.Error("Your wardrobe is still loading. Please try again in a moment.")
            return
        }

        val crit = _criteria.value
        val activeScenario = currentScenario()
        val includes = (crit.accordCriteria + crit.noteCriteria)
            .filterValues { it == CriteriaState.INCLUDE }.keys.toList()
        val excludes = (crit.accordCriteria + crit.noteCriteria)
            .filterValues { it == CriteriaState.EXCLUDE }.keys.toList()

        _conciergeMessages.update {
            it + ConciergeMessage(
                id = UUID.randomUUID().toString(),
                isUser = true,
                text = cleaned
            )
        }
        _conciergeStatus.value = ConciergeStatus.Thinking

        viewModelScope.launch {
            try {
                val recommendation = conciergeService.askConcierge(
                    userPrompt = cleaned,
                    bottles = bottles,
                    activeClimate = crit.selectedClimate,
                    activeScenario = activeScenario,
                    overrideClimateEnabled = crit.overrideClimateEnabled,
                    activeIncludes = includes,
                    activeExcludes = excludes,
                    onStreamingText = { partial ->
                        _conciergeStatus.value = ConciergeStatus.Streaming(partial)
                    }
                )
                _conciergeMessages.update {
                    it + ConciergeMessage(
                        id = UUID.randomUUID().toString(),
                        isUser = false,
                        text = recommendation.spokenReply,
                        recommendation = recommendation
                    )
                }
                if (voiceEngine.voiceRepliesEnabled.value) {
                    _conciergeStatus.value = ConciergeStatus.Speaking
                    voiceEngine.speak(recommendation.spokenReply)
                } else {
                    _conciergeStatus.value = ConciergeStatus.Idle
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("SillageViewModel", "Concierge request failed", e)
                val msg = e.localizedMessage ?: "The voice concierge encountered an error."
                _conciergeStatus.value = ConciergeStatus.Error(msg)
                _conciergeMessages.update {
                    it + ConciergeMessage(
                        id = UUID.randomUUID().toString(),
                        isUser = false,
                        text = msg,
                        isError = true
                    )
                }
            }
        }
    }

    fun resetConciergeChat() {
        voiceEngine.stopSpeaking()
        conciergeService.resetConversation()
        _conciergeStatus.value = ConciergeStatus.Idle
        _conciergeMessages.value = listOf(
            ConciergeMessage(
                id = "welcome_${System.currentTimeMillis()}",
                isUser = false,
                text = "Fresh session ready. What mood, weather, or occasion are we dressing for?"
            )
        )
    }

    // ---- Vault & History Mutations ----

    fun openBottleDetail(bottleId: String?) {
        _selectedDetailBottleId.value = bottleId
    }

    fun toggleFavorite(bottle: PerfumeBottle) {
        viewModelScope.launch {
            repository.toggleFavorite(bottle.id, !bottle.favorite)
                .onFailure { _snackbarMessage.tryEmit(it.message ?: "Failed to update favorite.") }
        }
    }

    fun logWear(bottle: PerfumeBottle, wasOverride: Boolean, note: String = "") {
        val scenarioName = currentScenario()?.name ?: "Freestyle"
        val activeClimate = _criteria.value.selectedClimate ?: bottle.climateTag
        viewModelScope.launch {
            repository.logWear(bottle, scenarioName, activeClimate, wasOverride, note)
                .onSuccess {
                    val overrideTag = if (wasOverride) " (override)" else ""
                    _snackbarMessage.tryEmit("Logged ${bottle.house} ${bottle.name}$overrideTag")
                }
                .onFailure { _snackbarMessage.tryEmit(it.message ?: "Failed to log wear.") }
        }
    }

    fun deleteWearLog(logId: String) {
        viewModelScope.launch {
            repository.deleteWearLog(logId)
                .onSuccess { _snackbarMessage.tryEmit("Removed wear log entry.") }
                .onFailure { _snackbarMessage.tryEmit(it.message ?: "Failed to remove entry.") }
        }
    }

    fun updateBottleDetails(
        bottleId: String,
        climate: ClimateTag,
        favorite: Boolean,
        userNotes: String,
        sillage: Int,
        longevity: Int,
        timeOfDay: TimeOfDay,
        occasions: List<String>
    ) {
        viewModelScope.launch {
            repository.updateBottleDetails(
                bottleId, climate, favorite, userNotes, sillage, longevity, timeOfDay, occasions
            ).onSuccess {
                _snackbarMessage.tryEmit("Saved bottle details.")
            }.onFailure {
                _snackbarMessage.tryEmit(it.message ?: "Failed to save bottle.")
            }
        }
    }

    fun addBottle(bottle: PerfumeBottle) {
        viewModelScope.launch {
            repository.addBottle(bottle)
                .onSuccess { _snackbarMessage.tryEmit("Added ${bottle.house} ${bottle.name} to vault.") }
                .onFailure { _snackbarMessage.tryEmit(it.message ?: "Failed to add bottle.") }
        }
    }

    fun deleteBottle(bottle: PerfumeBottle) {
        viewModelScope.launch {
            repository.deleteBottle(bottle.id)
                .onSuccess {
                    _selectedDetailBottleId.value = null
                    _snackbarMessage.tryEmit("Removed ${bottle.name} from vault.")
                }
                .onFailure { _snackbarMessage.tryEmit(it.message ?: "Failed to remove bottle.") }
        }
    }

    fun toggleScenarioOverrideDefault(scenario: ScenarioRule) {
        val next = !scenario.overrideClimate
        viewModelScope.launch {
            repository.updateScenarioOverride(scenario.id, next)
                .onSuccess {
                    if (_criteria.value.activeScenarioId == scenario.id) {
                        _criteria.update { it.copy(overrideClimateEnabled = next) }
                    }
                    _snackbarMessage.tryEmit(
                        if (next) "${scenario.name} can now override climate tags."
                        else "${scenario.name} now respects climate tags."
                    )
                }
                .onFailure { _snackbarMessage.tryEmit(it.message ?: "Failed to update scenario.") }
        }
    }

    fun saveScenario(scenario: ScenarioRule, isNew: Boolean) {
        viewModelScope.launch {
            repository.saveScenario(scenario, isNew)
                .onSuccess { _snackbarMessage.tryEmit("Saved ${scenario.name} scenario.") }
                .onFailure { _snackbarMessage.tryEmit(it.message ?: "Failed to save scenario.") }
        }
    }

    fun deleteScenario(scenario: ScenarioRule) {
        viewModelScope.launch {
            repository.deleteScenario(scenario.id)
                .onSuccess {
                    if (_criteria.value.activeScenarioId == scenario.id) {
                        _criteria.update { it.copy(activeScenarioId = null, overrideClimateEnabled = false) }
                    }
                    _snackbarMessage.tryEmit("Deleted ${scenario.name}.")
                }
                .onFailure { _snackbarMessage.tryEmit(it.message ?: "Failed to delete scenario.") }
        }
    }

    fun currentScenario(): ScenarioRule? {
        val id = _criteria.value.activeScenarioId ?: return null
        val list = (scenariosState.value as? DataUiState.Success)?.data.orEmpty()
        return list.firstOrNull { it.id == id }
    }

    override fun onCleared() {
        voiceEngine.release()
        super.onCleared()
    }
}
