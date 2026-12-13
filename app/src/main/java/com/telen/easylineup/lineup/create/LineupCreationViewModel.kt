/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.lineup.create

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.telen.easylineup.domain.Constants
import com.telen.easylineup.domain.model.DefenseStrategy
import com.telen.easylineup.domain.model.Lineup
import com.telen.easylineup.domain.model.MatchType
import com.telen.easylineup.domain.model.PresetStrategies
import com.telen.easylineup.domain.model.TeamRosterSummary
import com.telen.easylineup.domain.model.TeamType
import com.telen.easylineup.domain.model.Tournament
import com.telen.easylineup.domain.model.availableFor
import com.telen.easylineup.domain.model.defaultMatchType
import com.telen.easylineup.domain.model.matchTypes
import com.telen.easylineup.domain.model.strategyFor
import com.telen.easylineup.domain.ports.Clock
import com.telen.easylineup.domain.usecases.CheckNewTournament
import com.telen.easylineup.domain.usecases.CreateLineup
import com.telen.easylineup.domain.usecases.GetRoster
import com.telen.easylineup.domain.usecases.GetTeam
import com.telen.easylineup.domain.usecases.HasUnsavedLineupChanges
import com.telen.easylineup.domain.usecases.ObserveStrategies
import com.telen.easylineup.domain.usecases.ObserveTournaments
import com.telen.easylineup.domain.usecases.ResolveLineupEventTime
import com.telen.easylineup.domain.usecases.ToggleRosterPlayer
import com.telen.easylineup.domain.usecases.ToggleWholeRoster
import com.telen.easylineup.domain.usecases.exceptions.AlreadyExistingTournamentException
import com.telen.easylineup.domain.usecases.exceptions.LineupIncompleteException
import com.telen.easylineup.domain.usecases.exceptions.TournamentEndBeforeStartException
import com.telen.easylineup.domain.usecases.exceptions.TournamentNameEmptyException
import java.io.Serializable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.filterNot
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber

/** One-shot, non-render actions - everything else lives in [LineupCreationUiState]. */
sealed class LineupCreationEvent
data class LineupSaved(val lineupId: Long) : LineupCreationEvent()

/** Writing the lineup failed for a reason the form can't point at: nothing was saved. */
data object LineupSaveFailed : LineupCreationEvent()

/** Checking the new tournament failed for a reason its sheet can't point at. */
data object NewTournamentSaveFailed : LineupCreationEvent()

/** Why the new tournament sheet refused its name - [LineupCreationRoute] resolves the text. */
sealed interface NewTournamentError {
    data object NameEmpty : NewTournamentError
    data object NameTaken : NewTournamentError
    data object EndBeforeStart : NewTournamentError
}

/** Which of the screen's dates a date picker is open on. */
enum class LineupDatePicker { EVENT, NEW_TOURNAMENT_START, NEW_TOURNAMENT_END }

/** Everything [LineupCreationScreen] and its sheets need to render. */
data class LineupCreationUiState(
    val isLoading: Boolean = true,
    val teamType: TeamType = TeamType.UNKNOWN,
    val name: String = "",
    val nameError: Boolean = false,
    val tournaments: ImmutableList<Tournament> = persistentListOf(),

    /**
     * The tournament added from the new tournament sheet: not saved yet (its id is 0), it is
     * created along with the lineup, so abandoning the form leaves no tournament behind.
     */
    val newTournament: Tournament? = null,
    val selectedTournament: Tournament? = null,
    val tournamentError: Boolean = false,
    val eventTimeInMillis: Long = 0L,
    val roster: TeamRosterSummary = TeamRosterSummary(Constants.STATUS_ALL, emptyList()),
    val matchType: MatchType = MatchType.CLASSIC,

    /** Every strategy the team's lineups can point at, archived ones included. */
    val strategies: ImmutableList<DefenseStrategy> = persistentListOf(),
    val strategy: DefenseStrategy = PresetStrategies.CLASSIC,
    val extraHitters: Int = 0,
    val showTournamentSheet: Boolean = false,
    val showRosterSheet: Boolean = false,
    val showStrategySheet: Boolean = false,
    val showDiscardSheet: Boolean = false,
    val showNewTournamentSheet: Boolean = false,
    val newTournamentName: String = "",
    val newTournamentStartTime: Long = 0L,
    val newTournamentEndTime: Long = 0L,
    val newTournamentAddress: String = "",
    val newTournamentError: NewTournamentError? = null,
    val openDatePicker: LineupDatePicker? = null
) {
    /** The match types to pick from: a choice only when there is more than one. */
    val matchTypes: List<MatchType>
        get() = teamType.matchTypes()

    /** The strategies to pick from for [matchType]: a choice only when there is more than one. */
    val availableStrategies: List<DefenseStrategy>
        get() = strategies.availableFor(matchType)

    /** The picker's choices: the new tournament, while there is one, first. */
    val pickerTournaments: ImmutableList<Tournament>
        get() = (listOfNotNull(newTournament) + tournaments).toImmutableList()
}

/**
 * The choices a user may have made, kept in [SavedStateHandle] so they survive Android killing
 * the app in the background. The roster is kept as the players left out, since the roster
 * itself is reloaded from the database.
 */
private data class LineupCreationDraft(
    val name: String,
    val tournament: Tournament?,
    val eventTimeInMillis: Long,
    val matchType: Int,
    val strategyId: Long,
    val extraHitters: Int,
    val playersLeftOut: List<Long>
) : Serializable

class LineupCreationViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val observeTournaments: ObserveTournaments,
    private val getTeam: GetTeam,
    private val getRoster: GetRoster,
    private val createLineup: CreateLineup,
    private val checkNewTournament: CheckNewTournament,
    private val toggleRosterPlayerUseCase: ToggleRosterPlayer,
    private val toggleWholeRosterUseCase: ToggleWholeRoster,
    private val resolveLineupEventTimeUseCase: ResolveLineupEventTime,
    private val hasUnsavedLineupChanges: HasUnsavedLineupChanges,
    private val observeStrategies: ObserveStrategies,
    private val clock: Clock
) : ViewModel() {
    private val _uiState =
        MutableStateFlow(LineupCreationUiState(eventTimeInMillis = clock.nowMillis()))
    val uiState: StateFlow<LineupCreationUiState> = _uiState.asStateFlow()

    private val _events = Channel<LineupCreationEvent>(Channel.BUFFERED)
    val events: Flow<LineupCreationEvent> = _events.receiveAsFlow()

    /** Read once: saving below overwrites it before the team and roster finish loading. */
    private val restoredDraft: LineupCreationDraft? = savedStateHandle[KEY_DRAFT]

    private var addTournamentJob: Job? = null
    private var saveStarted = false

    init {
        restoredDraft?.let { draft ->
            _uiState.update {
                it.copy(
                    name = draft.name,
                    newTournament = draft.tournament?.takeIf { t -> t.id == 0L },
                    selectedTournament = draft.tournament,
                    eventTimeInMillis = draft.eventTimeInMillis,
                    extraHitters = draft.extraHitters
                )
            }
        }
        // Not before the first load, which would save an empty form over the database.
        _uiState
            .filterNot { it.isLoading }
            .onEach { savedStateHandle[KEY_DRAFT] = it.toDraft() }
            .launchIn(viewModelScope)

        observeTournaments().catch { Timber.e(it) }
            .onEach { tournaments ->
                _uiState.update { it.copy(tournaments = tournaments.toImmutableList()) }
            }
            .launchIn(viewModelScope)

        viewModelScope.launch {
            getTeam()
                .onSuccess { team ->
                    val resolvedType = TeamType.getTypeById(team.type)
                    // The pickers only show when there is a choice (never for Baseball5): the
                    // defaults below must already be right for the team's type.
                    val matchType = restoredDraft
                        ?.let { MatchType.getById(it.matchType) }
                        ?.takeIf { it in resolvedType.matchTypes() }
                        ?: resolvedType.defaultMatchType
                    val draftStrategy = restoredDraft
                        ?.let { PresetStrategies.getById(it.strategyId) }
                    _uiState.update {
                        it.copy(
                            teamType = resolvedType,
                            matchType = matchType,
                            strategy = draftStrategy ?: PresetStrategies.defaultFor(matchType)
                        )
                    }
                    observeStrategies(team.id).catch { Timber.e(it) }
                        .onEach { strategies ->
                            _uiState.update { state ->
                                val kept = strategies.firstOrNull {
                                    it.id == restoredDraft?.strategyId
                                } ?: state.strategy
                                state.copy(
                                    strategies = strategies.toImmutableList(),
                                    strategy = strategies.strategyFor(state.matchType, kept)
                                        ?: state.strategy
                                )
                            }
                        }
                        .launchIn(viewModelScope)
                }
                .onFailure { Timber.e(it) }
        }

        viewModelScope.launch {
            getRoster()
                .onSuccess { roster ->
                    val restoredRoster = restoredDraft?.let { roster.withPlayersLeftOut(it) }
                    _uiState.update {
                        it.copy(isLoading = false, roster = restoredRoster ?: roster)
                    }
                }
                .onFailure {
                    Timber.e(it)
                    _uiState.update { state -> state.copy(isLoading = false) }
                }
        }
    }

    fun onNameChanged(name: String) {
        _uiState.update { it.copy(name = name, nameError = false) }
    }

    fun onTournamentSheetOpen() {
        _uiState.update { it.copy(showTournamentSheet = true) }
    }

    fun onTournamentSheetDismiss() {
        _uiState.update { it.copy(showTournamentSheet = false) }
    }

    fun onTournamentSelected(tournament: Tournament) {
        _uiState.update {
            it.copy(
                selectedTournament = tournament,
                tournamentError = false,
                eventTimeInMillis = resolveLineupEventTimeUseCase(tournament, it.eventTimeInMillis),
                showTournamentSheet = false
            )
        }
    }

    /** The event date can only be picked once a tournament is chosen: its days bound it. */
    fun onEventDateClick() {
        if (_uiState.value.selectedTournament == null) return
        _uiState.update { it.copy(openDatePicker = LineupDatePicker.EVENT) }
    }

    fun onNewTournamentStartDateClick() {
        _uiState.update { it.copy(openDatePicker = LineupDatePicker.NEW_TOURNAMENT_START) }
    }

    fun onNewTournamentEndDateClick() {
        _uiState.update { it.copy(openDatePicker = LineupDatePicker.NEW_TOURNAMENT_END) }
    }

    fun onDatePickerDismiss() {
        _uiState.update { it.copy(openDatePicker = null) }
    }

    /** [millis] is a local time, the date the open picker was set to. */
    fun onDatePicked(millis: Long) {
        _uiState.update {
            when (it.openDatePicker) {
                LineupDatePicker.EVENT -> it.copy(eventTimeInMillis = millis)
                LineupDatePicker.NEW_TOURNAMENT_START -> it.copy(newTournamentStartTime = millis)
                LineupDatePicker.NEW_TOURNAMENT_END -> it.copy(newTournamentEndTime = millis)
                null -> it
            }.copy(
                openDatePicker = null,
                // a date picked again may well fix the order, the next Add checks it anew
                newTournamentError = it.newTournamentError
                    .takeUnless { error -> error == NewTournamentError.EndBeforeStart }
            )
        }
    }

    fun onRosterSheetOpen() {
        _uiState.update { it.copy(showRosterSheet = true) }
    }

    fun onRosterSheetDismiss() {
        _uiState.update { it.copy(showRosterSheet = false) }
    }

    fun onRosterPlayerToggled(position: Int, checked: Boolean) {
        _uiState.update {
            it.copy(roster = toggleRosterPlayerUseCase(it.roster, position, checked))
        }
    }

    fun onRosterToggleAll() {
        _uiState.update { it.copy(roster = toggleWholeRosterUseCase(it.roster)) }
    }

    /** A strategy picked that doesn't fit [matchType] gives way to the classic one. */
    fun onMatchTypeSelected(matchType: MatchType) {
        _uiState.update {
            it.copy(
                matchType = matchType,
                strategy = it.strategies.strategyFor(matchType, it.strategy)
                    ?: PresetStrategies.defaultFor(matchType)
            )
        }
    }

    fun onStrategySheetOpen() {
        _uiState.update { it.copy(showStrategySheet = true) }
    }

    fun onStrategySheetDismiss() {
        _uiState.update { it.copy(showStrategySheet = false) }
    }

    fun onStrategySelected(strategy: DefenseStrategy) {
        _uiState.update { it.copy(strategy = strategy, showStrategySheet = false) }
    }

    fun onExtraHittersSelected(count: Int) {
        _uiState.update { it.copy(extraHitters = count) }
    }

    /** [name]: the picker's search when it found nothing, to start the new tournament from. */
    fun onNewTournamentSheetOpen(name: String = "") {
        val now = clock.nowMillis()
        _uiState.update {
            it.copy(
                showTournamentSheet = false,
                showNewTournamentSheet = true,
                newTournamentName = name,
                newTournamentStartTime = now,
                newTournamentEndTime = now,
                newTournamentAddress = "",
                newTournamentError = null
            )
        }
    }

    fun onNewTournamentSheetDismiss() {
        _uiState.update { it.copy(showNewTournamentSheet = false) }
    }

    fun onNewTournamentNameChanged(name: String) {
        _uiState.update { it.copy(newTournamentName = name, newTournamentError = null) }
    }

    fun onNewTournamentAddressChanged(address: String) {
        _uiState.update { it.copy(newTournamentAddress = address) }
    }

    /**
     * Checks the new tournament and selects it, without saving it: [onSaveClick] creates it along
     * with the lineup. Ignored while one is being checked. A tournament added again replaces it.
     */
    fun onAddNewTournament() {
        if (addTournamentJob?.isActive == true) {
            return
        }
        val current = _uiState.value
        // createdAt is a placeholder - SaveTournament stamps the real insertion time itself.
        val tournament = Tournament(
            name = current.newTournamentName,
            createdAt = 0L,
            startTime = current.newTournamentStartTime,
            endTime = current.newTournamentEndTime,
            address = current.newTournamentAddress.takeIf { it.isNotBlank() }
        )
        addTournamentJob = viewModelScope.launch {
            checkNewTournament(tournament)
                .onSuccess { checked ->
                    _uiState.update {
                        it.copy(
                            newTournament = checked,
                            selectedTournament = checked,
                            tournamentError = false,
                            eventTimeInMillis = resolveLineupEventTimeUseCase(
                                checked,
                                it.eventTimeInMillis
                            ),
                            showNewTournamentSheet = false
                        )
                    }
                }
                .onFailure { throwable ->
                    newTournamentError(throwable)?.let { showNewTournamentError(it) } ?: run {
                        Timber.e(throwable)
                        _events.send(NewTournamentSaveFailed)
                    }
                }
        }
    }

    private fun newTournamentError(throwable: Throwable): NewTournamentError? =
        when (throwable) {
            is TournamentNameEmptyException -> NewTournamentError.NameEmpty
            is AlreadyExistingTournamentException -> NewTournamentError.NameTaken
            is TournamentEndBeforeStartException -> NewTournamentError.EndBeforeStart
            else -> null
        }

    private fun showNewTournamentError(error: NewTournamentError) {
        _uiState.update { it.copy(newTournamentError = error) }
    }

    /** The new tournament was refused when saved: its sheet opens again, saying why. */
    private fun reopenNewTournamentSheet(tournament: Tournament, error: NewTournamentError) {
        _uiState.update {
            it.copy(
                showNewTournamentSheet = true,
                newTournamentName = tournament.name,
                newTournamentStartTime = tournament.startTime,
                newTournamentEndTime = tournament.endTime,
                newTournamentAddress = tournament.address.orEmpty(),
                newTournamentError = error
            )
        }
    }

    /** Returns whether it is safe to leave immediately (no unsaved changes to discard). */
    fun onCancelRequested(): Boolean {
        val current = _uiState.value
        return if (hasUnsavedLineupChanges(current.name, current.selectedTournament)) {
            _uiState.update { it.copy(showDiscardSheet = true) }
            false
        } else {
            true
        }
    }

    fun onDiscardDismiss() {
        _uiState.update { it.copy(showDiscardSheet = false) }
    }

    /** Ignored once a save is running or done: a second tap would create the lineup twice. */
    fun onSaveClick() {
        if (saveStarted) {
            return
        }
        saveStarted = true
        val current = _uiState.value
        val newTournament = current.selectedTournament?.takeIf { it.id == 0L }
        val lineup = Lineup(
            name = current.name,
            tournamentId = current.selectedTournament?.id ?: 0,
            strategyId = current.strategy.id,
            extraHitters = current.extraHitters,
            eventTimeInMillis = current.eventTimeInMillis
        )
        viewModelScope.launch {
            createLineup(lineup, current.roster.players, newTournament)
                .onSuccess { _events.send(LineupSaved(it.id)) }
                .onFailure {
                    saveStarted = false
                    val tournamentError = newTournamentError(it)
                    when {
                        newTournament != null && tournamentError != null ->
                            reopenNewTournamentSheet(newTournament, tournamentError)
                        it is LineupIncompleteException -> _uiState.update { state ->
                            state.copy(
                                nameError = it.nameMissing,
                                tournamentError = it.tournamentMissing
                            )
                        }
                        else -> {
                            Timber.e(it)
                            _events.send(LineupSaveFailed)
                        }
                    }
                }
        }
    }

    private fun TeamRosterSummary.withPlayersLeftOut(draft: LineupCreationDraft) =
        players.foldIndexed(this) { index, roster, status ->
            if (status.player.id in draft.playersLeftOut) {
                toggleRosterPlayerUseCase(roster, index, false)
            } else {
                roster
            }
        }

    private fun LineupCreationUiState.toDraft() = LineupCreationDraft(
        name = name,
        tournament = selectedTournament,
        eventTimeInMillis = eventTimeInMillis,
        matchType = matchType.id,
        strategyId = strategy.id,
        extraHitters = extraHitters,
        playersLeftOut = roster.players.filterNot { it.status }.map { it.player.id }
    )

    private companion object {
        const val KEY_DRAFT = "lineup_creation_draft"
    }
}
