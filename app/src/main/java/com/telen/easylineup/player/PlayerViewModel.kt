/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.player

import android.net.Uri
import androidx.core.net.toUri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.telen.easylineup.domain.model.DefenseStrategy
import com.telen.easylineup.domain.model.FieldPosition
import com.telen.easylineup.domain.model.Player
import com.telen.easylineup.domain.model.PlayerSide
import com.telen.easylineup.domain.model.PresetStrategies
import com.telen.easylineup.domain.model.Sex
import com.telen.easylineup.domain.model.TeamType
import com.telen.easylineup.domain.model.availableFor
import com.telen.easylineup.domain.model.defaultMatchType
import com.telen.easylineup.domain.model.matches
import com.telen.easylineup.domain.model.shirtNumberDigits
import com.telen.easylineup.domain.model.toPositionsMask
import com.telen.easylineup.domain.usecases.DecodePlayerSideFlag
import com.telen.easylineup.domain.usecases.DeletePlayer
import com.telen.easylineup.domain.usecases.EncodePlayerSideFlag
import com.telen.easylineup.domain.usecases.GetPositionsSummaryForPlayer
import com.telen.easylineup.domain.usecases.GetTeam
import com.telen.easylineup.domain.usecases.ObservePlayer
import com.telen.easylineup.domain.usecases.ObserveStrategies
import com.telen.easylineup.domain.usecases.SavePlayer
import com.telen.easylineup.domain.usecases.StorePickedImage
import com.telen.easylineup.domain.usecases.ToggleFavoritePosition
import com.telen.easylineup.domain.usecases.exceptions.InvalidEmailException
import com.telen.easylineup.domain.usecases.exceptions.InvalidPhoneException
import com.telen.easylineup.domain.usecases.exceptions.NameEmptyException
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

/**
 * Everything a player's profile view and its edit form need - one ViewModel instance per
 * destination (Koin scopes it to the NavBackStackEntry), so [PlayerDetailsRoute] and
 * [PlayerEditRoute] never share state, only the same shape of it.
 */
data class PlayerUiState(
    val isLoading: Boolean = true,
    val name: String = "",
    val nameError: Boolean = false,
    val shirtNumberText: String = "",
    val licenseNumberText: String = "",
    val imageUri: Uri? = null,
    val sex: Sex = Sex.UNKNOWN,
    val battingLeft: Boolean = false,
    val battingRight: Boolean = false,
    val pitchingLeft: Boolean = false,
    val pitchingRight: Boolean = false,
    val selectedPositions: Set<FieldPosition> = emptySet(),
    val email: String = "",
    val emailError: Boolean = false,
    val phone: String = "",
    val phoneError: Boolean = false,
    val positionsData: Map<FieldPosition, Int> = emptyMap(),
    val gamesPlayed: Int = 0,
    val teamType: TeamType = TeamType.getTypeById(0),

    /** The strategies the position chart can show, every match type of the team's type. */
    val strategies: ImmutableList<DefenseStrategy> = persistentListOf(),
    val strategy: DefenseStrategy = PresetStrategies.CLASSIC,
    val battingSide: PlayerSide? = null,
    val pitchingSide: PlayerSide? = null
) {
    val shirtNumber: Int get() = shirtNumberText.toIntOrNull() ?: 0
}

/**
 * The form fields a user may have typed, kept in [SavedStateHandle] so they survive Android
 * killing the app in the background. Only plain serializable values, unlike [PlayerUiState].
 */
private data class PlayerFormDraft(
    val name: String,
    val shirtNumberText: String,
    val licenseNumberText: String,
    val image: String?,
    val sex: Int,
    val battingLeft: Boolean,
    val battingRight: Boolean,
    val pitchingLeft: Boolean,
    val pitchingRight: Boolean,
    val positions: List<Int>,
    val email: String,
    val phone: String
) : Serializable

/**
 * One-shot outcomes of saving or deleting a player. The work behind them runs in the
 * ViewModel's own scope, so leaving the screen or rotating it never cancels it halfway.
 */
sealed interface PlayerEvent {
    data object Saved : PlayerEvent

    /** Validation failed: [PlayerUiState]'s error flags say which field. */
    data object SaveRejected : PlayerEvent

    /** Saving failed for a reason no field can point at: nothing was written. */
    data object SaveFailed : PlayerEvent

    /** The picked photo couldn't be copied: the previous one, if any, is still there. */
    data object ImageCopyFailed : PlayerEvent
    data object Deleted : PlayerEvent
    data object DeleteFailed : PlayerEvent
}

/**
 * [playerId] is `0` for a new player. It comes in through Koin's parameters, not the route's
 * [SavedStateHandle]: the profile pager hosts one instance per player in a single destination.
 */
class PlayerViewModel(
    private val playerId: Long,
    private val savedStateHandle: SavedStateHandle,
    private val getTeamUseCase: GetTeam,
    private val observePlayer: ObservePlayer,
    private val savePlayerUseCase: SavePlayer,
    private val deletePlayerUseCase: DeletePlayer,
    private val getPlayerPositionsSummaryUseCase: GetPositionsSummaryForPlayer,
    private val encodePlayerSideFlagUseCase: EncodePlayerSideFlag,
    private val decodePlayerSideFlagUseCase: DecodePlayerSideFlag,
    private val toggleFavoritePositionUseCase: ToggleFavoritePosition,
    private val storePickedImage: StorePickedImage,
    private val observeStrategies: ObserveStrategies
) : ViewModel() {
    private val _uiState = MutableStateFlow(PlayerUiState())
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    private val _events = Channel<PlayerEvent>(Channel.BUFFERED)
    val events: Flow<PlayerEvent> = _events.receiveAsFlow()

    /** What the form held when the process was killed, applied once instead of the database. */
    private var restoredDraft: PlayerFormDraft? = savedStateHandle[KEY_DRAFT]

    /** The form as last read from the database: differing from it, it holds unsaved edits. */
    private var loadedDraft: PlayerFormDraft? = null
    private var imageCopyJob: Job? = null
    private var saveStarted = false

    init {
        restoredDraft?.let { draft -> _uiState.update { it.withDraft(draft) } }
        // Not before the first load, which would save an empty form over the database.
        _uiState
            .filterNot { it.isLoading }
            .onEach { savedStateHandle[KEY_DRAFT] = it.toDraft() }
            .launchIn(viewModelScope)

        viewModelScope.launch {
            getTeamUseCase()
                .onSuccess { team ->
                    val resolvedType = TeamType.getTypeById(team.type)
                    _uiState.update {
                        it.copy(
                            teamType = resolvedType,
                            strategy = PresetStrategies.defaultFor(resolvedType.defaultMatchType)
                        )
                    }
                    observeStrategies(team.id).catch { Timber.e(it) }
                        .onEach { all ->
                            val strategies = all.availableFor(resolvedType)
                            _uiState.update { state ->
                                state.copy(
                                    strategies = strategies.toImmutableList(),
                                    strategy = strategies.firstOrNull { it.id == state.strategy.id }
                                        ?: strategies.firstOrNull()
                                        ?: state.strategy
                                )
                            }
                        }
                        .launchIn(viewModelScope)
                }
                .onFailure { Timber.e(it) }
        }
        loadPlayer(playerId)
    }

    private fun loadPlayer(id: Long) {
        if (id <= 0) {
            restoredDraft = null
            _uiState.update { it.copy(isLoading = false) }
            return
        }
        observePlayer(id)
            .catch { Timber.e(it) }
            .onEach { player ->
                val current = _uiState.value
                // Any write to the players makes the database emit again, the daily photo copy's
                // included: it must not replace what the user is typing.
                if (loadedDraft != null && current.toDraft() != loadedDraft) {
                    return@onEach
                }
                val loaded = current.withPlayer(player)
                val shown = restoredDraft?.let { loaded.withDraft(it) } ?: loaded
                restoredDraft = null
                loadedDraft = loaded.toDraft()
                _uiState.update { shown.copy(isLoading = false) }
            }
            .launchIn(viewModelScope)

        viewModelScope.launch {
            getPlayerPositionsSummaryUseCase(id)
                .onSuccess { summary ->
                    _uiState.update {
                        it.copy(
                            positionsData = summary.positionCounts,
                            gamesPlayed = summary.gamesPlayed
                        )
                    }
                }
                .onFailure { Timber.e(it) }
        }
    }

    fun onNameChanged(name: String) {
        _uiState.update { it.copy(name = name, nameError = false) }
    }

    fun onShirtNumberChanged(text: String) {
        _uiState.update { it.copy(shirtNumberText = shirtNumberDigits(text)) }
    }

    fun onLicenseNumberChanged(text: String) {
        // Free text: federations issue alphanumeric license numbers.
        _uiState.update { it.copy(licenseNumberText = text) }
    }

    /** Copies the photo in, in this ViewModel's scope: a rotation can't cancel it halfway. */
    fun onImagePicked(uri: String) {
        imageCopyJob?.cancel()
        imageCopyJob = viewModelScope.launch {
            storePickedImage(uri)
                .onSuccess { copy -> _uiState.update { it.copy(imageUri = copy.toUri()) } }
                .onFailure {
                    Timber.w(it)
                    _events.send(PlayerEvent.ImageCopyFailed)
                }
        }
    }

    fun onImageRemoved() {
        imageCopyJob?.cancel()
        _uiState.update { it.copy(imageUri = null) }
    }

    fun onSexSelected(sex: Sex) {
        _uiState.update { it.copy(sex = sex) }
    }

    fun onBattingLeftToggled() {
        _uiState.update {
            val left = !it.battingLeft
            it.copy(
                battingLeft = left,
                battingSide = encodedSide(left, it.battingRight)
            )
        }
    }

    fun onBattingRightToggled() {
        _uiState.update {
            val right = !it.battingRight
            it.copy(
                battingRight = right,
                battingSide = encodedSide(it.battingLeft, right)
            )
        }
    }

    fun onPitchingLeftToggled() {
        _uiState.update {
            val left = !it.pitchingLeft
            it.copy(
                pitchingLeft = left,
                pitchingSide = encodedSide(left, it.pitchingRight)
            )
        }
    }

    fun onPitchingRightToggled() {
        _uiState.update {
            val right = !it.pitchingRight
            it.copy(
                pitchingRight = right,
                pitchingSide = encodedSide(it.pitchingLeft, right)
            )
        }
    }

    private fun encodedSide(left: Boolean, right: Boolean): PlayerSide? =
        PlayerSide.getSideByValue(encodePlayerSideFlagUseCase(left, right))

    fun onPositionToggled(position: FieldPosition) {
        _uiState.update {
            it.copy(
                selectedPositions = toggleFavoritePositionUseCase(it.selectedPositions, position)
            )
        }
    }

    fun onEmailChanged(email: String) {
        _uiState.update { it.copy(email = email, emailError = false) }
    }

    fun onPhoneChanged(phone: String) {
        _uiState.update { it.copy(phone = phone, phoneError = false) }
    }

    fun onStrategySelected(strategy: DefenseStrategy) {
        _uiState.update { it.copy(strategy = strategy) }
    }

    /**
     * Waits for a picked photo still being copied, or it would be left out. Ignored once a save
     * is running or done: a second tap meanwhile would add a new player twice.
     */
    fun onSaveClick() {
        if (saveStarted) {
            return
        }
        saveStarted = true
        viewModelScope.launch {
            imageCopyJob?.join()
            val current = _uiState.value
            savePlayerUseCase(
                playerId,
                current.name,
                current.shirtNumberText.toIntOrNull(),
                current.licenseNumberText,
                current.imageUri?.toString(),
                current.selectedPositions.toPositionsMask(),
                encodePlayerSideFlagUseCase(current.pitchingLeft, current.pitchingRight),
                encodePlayerSideFlagUseCase(current.battingLeft, current.battingRight),
                current.email,
                current.phone,
                current.sex.id
            )
                .onSuccess { _events.send(PlayerEvent.Saved) }
                .onFailure { throwable ->
                    saveStarted = false
                    _uiState.update {
                        it.copy(
                            nameError = throwable is NameEmptyException,
                            emailError = throwable is InvalidEmailException,
                            phoneError = throwable is InvalidPhoneException
                        )
                    }
                    if (throwable is NameEmptyException ||
                        throwable is InvalidEmailException ||
                        throwable is InvalidPhoneException
                    ) {
                        _events.send(PlayerEvent.SaveRejected)
                    } else {
                        Timber.e(throwable)
                        _events.send(PlayerEvent.SaveFailed)
                    }
                }
        }
    }

    fun onDeleteConfirmed() {
        viewModelScope.launch {
            deletePlayerUseCase(playerId)
                .onSuccess { _events.send(PlayerEvent.Deleted) }
                .onFailure {
                    Timber.e(it)
                    _events.send(PlayerEvent.DeleteFailed)
                }
        }
    }

    private fun PlayerUiState.toDraft() = PlayerFormDraft(
        name = name,
        shirtNumberText = shirtNumberText,
        licenseNumberText = licenseNumberText,
        image = imageUri?.toString(),
        sex = sex.id,
        battingLeft = battingLeft,
        battingRight = battingRight,
        pitchingLeft = pitchingLeft,
        pitchingRight = pitchingRight,
        positions = selectedPositions.map { it.id },
        email = email,
        phone = phone
    )

    private fun PlayerUiState.withPlayer(player: Player): PlayerUiState {
        val battingSelection = decodePlayerSideFlagUseCase(player.batting)
        val pitchingSelection = decodePlayerSideFlagUseCase(player.pitching)
        return copy(
            name = player.name,
            shirtNumberText = player.shirtNumber.takeIf { it > 0 }?.toString() ?: "",
            licenseNumberText = player.licenseNumber,
            imageUri = player.image?.let(Uri::parse),
            sex = Sex.getById(player.sex),
            battingLeft = battingSelection.left,
            battingRight = battingSelection.right,
            pitchingLeft = pitchingSelection.left,
            pitchingRight = pitchingSelection.right,
            selectedPositions = FieldPosition.availablePositions
                .filter { it.matches(player.positions) }
                .toSet(),
            email = player.email ?: "",
            phone = player.phone ?: "",
            battingSide = PlayerSide.getSideByValue(player.batting),
            pitchingSide = PlayerSide.getSideByValue(player.pitching)
        )
    }

    private fun PlayerUiState.withDraft(draft: PlayerFormDraft) = copy(
        name = draft.name,
        shirtNumberText = draft.shirtNumberText,
        licenseNumberText = draft.licenseNumberText,
        imageUri = draft.image?.let(Uri::parse),
        sex = Sex.getById(draft.sex),
        battingLeft = draft.battingLeft,
        battingRight = draft.battingRight,
        pitchingLeft = draft.pitchingLeft,
        pitchingRight = draft.pitchingRight,
        battingSide = encodedSide(draft.battingLeft, draft.battingRight),
        pitchingSide = encodedSide(draft.pitchingLeft, draft.pitchingRight),
        selectedPositions = draft.positions.mapNotNull(FieldPosition::getFieldPositionById).toSet(),
        email = draft.email,
        phone = draft.phone
    )

    private companion object {
        const val KEY_DRAFT = "player_form_draft"
    }
}
