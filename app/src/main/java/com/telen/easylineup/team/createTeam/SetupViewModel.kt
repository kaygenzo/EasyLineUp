/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.team.createTeam

import android.net.Uri
import androidx.core.net.toUri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.telen.easylineup.domain.model.Team
import com.telen.easylineup.domain.model.TeamType
import com.telen.easylineup.domain.usecases.IsTeamTypeChangeAffectingLineups
import com.telen.easylineup.domain.usecases.SaveTeam
import com.telen.easylineup.domain.usecases.StorePickedImage
import com.telen.easylineup.domain.usecases.exceptions.NameEmptyException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import timber.log.Timber

/** One-shot outcomes of [SetupViewModel.onSaveClicked], for the Activity to finish or warn. */
sealed interface SetupEvent {
    data object TeamSaved : SetupEvent
    data object TeamNameEmpty : SetupEvent

    /** Saving failed for a reason the form can't point at: nothing was written. */
    data object TeamSaveFailed : SetupEvent

    /** The picked image couldn't be copied: the previous one, if any, is still there. */
    data object ImageCopyFailed : SetupEvent

    /**
     * Nothing saved yet: the edited team changes type while it has lineups, which keep the
     * type they were made for. Saving goes on with [SetupViewModel.onTypeChangeConfirmed].
     */
    data object TypeChangeAffectsLineups : SetupEvent
}

/**
 * Backs both team creation and team edition - [setTeam] receives `null` for a new team, or the
 * real [Team] being edited, and that's the only distinction the rest of the flow needs: the same
 * screen, the same [onSaveClicked] call ([SaveTeam] itself branches on `Team.id` to insert or
 * update).
 *
 * Every setter re-emits [currentTeam] through [_team] - the Compose screen is fully state-driven
 * (unlike the old View-based form, whose widgets held their own visual state locally), so a
 * mutation that isn't re-emitted never becomes visible.
 */
class SetupViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val saveTeam: SaveTeam,
    private val storePickedImage: StorePickedImage,
    private val isTeamTypeChangeAffectingLineups: IsTeamTypeChangeAffectingLineups
) : ViewModel() {
    private val _team: MutableSharedFlow<Team> =
        MutableSharedFlow(replay = 1, extraBufferCapacity = 1)

    private val _events = Channel<SetupEvent>(Channel.BUFFERED)
    val events: Flow<SetupEvent> = _events.receiveAsFlow()
    // Defaults to BASEBALL, not UNKNOWN, so a new team's type picker shows a selection
    // from the start - SaveTeam falls back to BASEBALL anyway when type is left UNKNOWN,
    // this just makes that same default visible instead of implicit.
    // Kept in SavedStateHandle so the form survives Android killing the app in the background.
    private var currentTeam: Team
        get() = savedStateHandle[KEY_TEAM] ?: Team(0, "", null, TeamType.BASEBALL.id, true)
        set(value) {
            savedStateHandle[KEY_TEAM] = value
        }

    private var imageCopyJob: Job? = null
    private var saveStarted = false

    fun observeTeamName(): Flow<String> {
        return _team.map { it.name }
    }

    fun observeTeamType(): Flow<TeamType> {
        return _team.map { TeamType.getTypeById(it.type) }
    }

    fun observeTeamImage(): Flow<Uri?> {
        return _team.map { team -> team.image?.toUri() }
    }

    fun setTeamName(name: String) {
        currentTeam = currentTeam.copy(name = name)
        _team.tryEmit(currentTeam)
    }

    /** Copies the image in, in this ViewModel's scope: a rotation can't cancel it halfway. */
    fun onImagePicked(uri: String) {
        imageCopyJob?.cancel()
        imageCopyJob = viewModelScope.launch {
            storePickedImage(uri)
                .onSuccess(::setTeamImage)
                .onFailure {
                    Timber.w(it)
                    _events.send(SetupEvent.ImageCopyFailed)
                }
        }
    }

    fun onImageRemoved() {
        imageCopyJob?.cancel()
        setTeamImage(null)
    }

    private fun setTeamImage(image: String?) {
        currentTeam = currentTeam.copy(image = image)
        _team.tryEmit(currentTeam)
    }

    fun setTeamType(teamType: TeamType) {
        currentTeam = currentTeam.copy(type = teamType.id)
        _team.tryEmit(currentTeam)
    }

    /**
     * Saves in this ViewModel's scope, so a rotation or leaving can't cancel it halfway. Waits
     * for a picked image still being copied, or it would be left out. Ignored once a save is
     * running or done: a second tap meanwhile would add a new team twice. A type change that
     * affects the team's lineups asks first ([SetupEvent.TypeChangeAffectsLineups]).
     */
    fun onSaveClicked() {
        save(confirmTypeChange = false)
    }

    /** The user accepted that the team's lineups keep their former type: saves. */
    fun onTypeChangeConfirmed() {
        save(confirmTypeChange = true)
    }

    private fun save(confirmTypeChange: Boolean) {
        if (saveStarted) {
            return
        }
        saveStarted = true
        viewModelScope.launch {
            imageCopyJob?.join()
            val team = currentTeam
            if (!confirmTypeChange &&
                isTeamTypeChangeAffectingLineups(team, originalType).getOrDefault(false)
            ) {
                saveStarted = false
                _events.send(SetupEvent.TypeChangeAffectsLineups)
                return@launch
            }
            saveTeam(team)
                .onSuccess { _events.send(SetupEvent.TeamSaved) }
                .onFailure { throwable ->
                    saveStarted = false
                    if (throwable is NameEmptyException) {
                        _events.send(SetupEvent.TeamNameEmpty)
                    } else {
                        Timber.e(throwable)
                        _events.send(SetupEvent.TeamSaveFailed)
                    }
                }
        }
    }

    /**
     * Called on every Activity creation: ignored once the form has started, so neither a
     * rotation nor a return after the process was killed resets what the user typed.
     */
    fun setTeam(team: Team?) {
        if (!savedStateHandle.contains(KEY_TEAM)) {
            team?.let {
                currentTeam = it
                savedStateHandle[KEY_ORIGINAL_TYPE] = it.type
            }
        }
        _team.tryEmit(currentTeam)
    }

    /** The edited team's type when the form opened; `null` for a new team. */
    private val originalType: Int?
        get() = savedStateHandle[KEY_ORIGINAL_TYPE]

    private companion object {
        const val KEY_TEAM = "team"
        const val KEY_ORIGINAL_TYPE = "originalType"
    }
}
