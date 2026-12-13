/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.tournaments.list

import android.content.Intent
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.flowWithLifecycle
import androidx.navigation.NavController
import com.telen.easylineup.R
import com.telen.easylineup.compose.ConfirmSheet
import com.telen.easylineup.compose.LoadFailedState
import com.telen.easylineup.domain.model.Tournament
import com.telen.easylineup.lineup.create.TournamentPickerSheet
import com.telen.easylineup.lineup.edition.EditLineupSheet
import com.telen.easylineup.lineup.edition.LineupEditionViewModel
import com.telen.easylineup.lineup.edition.LineupLoadFailed
import com.telen.easylineup.lineup.edition.LineupUpdateFailed
import com.telen.easylineup.navigation.Routes
import com.telen.easylineup.team.TeamViewModel
import com.telen.easylineup.utils.AnalyticsTracker
import com.telen.easylineup.utils.DATE_SKELETON_WEEKDAY_DAY_MONTH
import com.telen.easylineup.utils.formatLocalizedDate
import com.telen.easylineup.utils.startActivityOrNotify
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

/**
 * Set on this destination's saved state by a lineup saved right after its creation: the list
 * opens that lineup's tournament and scrolls to it, wherever it sits (an old tournament too).
 */
internal const val REVEAL_LINEUP_ID_KEY = "reveal_lineup_id"

/** The tournaments and their lineups, the `navigation_lineups` root tab. */
@Composable
fun TournamentListRoute(navController: NavController, savedState: SavedStateHandle) {
    val analytics = koinInject<AnalyticsTracker>()
    val viewModel = koinViewModel<LineupListViewModel>()
    val teamViewModel = koinViewModel<TeamViewModel>()
    val editionViewModel = koinViewModel<LineupEditionViewModel>()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val teamUiState by teamViewModel.uiState.collectAsStateWithLifecycle()
    val editionUiState by editionViewModel.uiState.collectAsStateWithLifecycle()

    var tournamentPendingDeletion by rememberSaveable { mutableStateOf<Tournament?>(null) }
    val revealLineupId by savedState.getStateFlow<Long?>(REVEAL_LINEUP_ID_KEY, null)
        .collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.events
            .flowWithLifecycle(lifecycleOwner.lifecycle, Lifecycle.State.STARTED)
            .collect {
                Toast.makeText(context, R.string.error_tournament_delete_failed, Toast.LENGTH_LONG)
                    .show()
            }
    }

    LaunchedEffect(editionViewModel) {
        editionViewModel.events
            .flowWithLifecycle(lifecycleOwner.lifecycle, Lifecycle.State.STARTED)
            .collect { event ->
                when (event) {
                    LineupUpdateFailed -> Toast.makeText(
                        context,
                        R.string.error_lineup_save_failed,
                        Toast.LENGTH_LONG
                    ).show()
                    LineupLoadFailed -> Toast.makeText(
                        context,
                        R.string.error_lineup_load_failed,
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
    }

    if (uiState.loadFailed) {
        LoadFailedState(onRetry = viewModel::onRetryLoad)
        return
    }

    TournamentListScreen(
        state = TournamentListState(
            teamName = teamUiState.teamName,
            strategies = uiState.strategies,
            items = uiState.tournamentItems,
            mapsByTournamentId = uiState.mapsByTournamentId,
            searchQuery = uiState.searchQuery
        ),
        revealLineupId = revealLineupId,
        onLineupRevealed = { savedState[REVEAL_LINEUP_ID_KEY] = null },
        onBackClick = { navController.navigateUp() },
        onSearchQueryChanged = viewModel::onSearchQueryChanged,
        onCreateLineupClick = {
            analytics.onClick("click_tournaments_create")
            navController.navigate(Routes.LineupCreation)
        },
        onLineupClick = { lineup ->
            analytics.onClick("click_tournaments_lineup_selected")
            navController.navigate(Routes.Lineup(lineupId = lineup.id, editable = false))
        },
        onEditLineupClick = { lineup -> editionViewModel.onEditLineup(lineup.id) },
        onStatsClick = { tournament ->
            analytics.onClick("click_tournaments_stats")
            navController.navigate(
                Routes.TournamentStatistics(
                    tournamentId = tournament.id,
                    tournamentName = tournament.name,
                    teamType = uiState.teamType.id
                )
            )
        },
        onDeleteClick = { tournamentPendingDeletion = it },
        onMapClick = { location ->
            val urlString = "geo:${location.latitude},${location.longitude}"
            context.startActivityOrNotify(Intent(Intent.ACTION_VIEW, urlString.toUri()))
        }
    )

    tournamentPendingDeletion?.let { tournament ->
        ConfirmSheet(
            title = stringResource(R.string.dialog_delete_tournament_title, tournament.name),
            message = stringResource(R.string.dialog_delete_cannot_undo_message),
            confirmLabel = stringResource(R.string.action_delete),
            cancelLabel = stringResource(R.string.cancel_button),
            onDismiss = { tournamentPendingDeletion = null },
            onConfirm = {
                analytics.onClick("click_tournaments_delete")
                viewModel.onDeleteTournament(tournament)
            }
        )
    }

    editionUiState.form?.let { form ->
        EditLineupSheet(
            name = form.name,
            nameError = stringResource(R.string.lineup_creation_error_name_empty)
                .takeIf { form.nameError },
            selectedTournament = form.tournament,
            tournamentError = stringResource(R.string.lineup_creation_error_tournament_missing)
                .takeIf { form.tournamentError },
            eventTimeMoveText = form.eventTimeMove?.let { move ->
                stringResource(
                    R.string.edit_lineup_event_time_moved,
                    formatLocalizedDate(move.fromMillis, DATE_SKELETON_WEEKDAY_DAY_MONTH),
                    formatLocalizedDate(move.toMillis, DATE_SKELETON_WEEKDAY_DAY_MONTH)
                )
            },
            roster = form.roster,
            step = form.step,
            teamType = uiState.teamType,
            onDismiss = editionViewModel::onCancel,
            onNameChanged = editionViewModel::onNameChanged,
            onTournamentClick = editionViewModel::onTournamentClick,
            onRosterClick = editionViewModel::onRosterClick,
            onRosterBackClick = editionViewModel::onRosterBackClick,
            onPlayerToggled = editionViewModel::onPlayerToggled,
            onNumberChanged = editionViewModel::onNumberChanged,
            onToggleAll = editionViewModel::onToggleAll,
            onCancelClick = editionViewModel::onCancel,
            onSaveClick = editionViewModel::onSave
        )

        if (form.showTournamentSheet) {
            TournamentPickerSheet(
                tournaments = editionUiState.tournaments,
                selectedTournamentId = form.tournament?.id,
                onDismiss = editionViewModel::onTournamentSheetDismiss,
                onTournamentSelected = editionViewModel::onTournamentSelected
            )
        }

        if (form.showDiscardSheet) {
            ConfirmSheet(
                title = stringResource(R.string.discard_change_title),
                message = stringResource(R.string.discard_change_message),
                confirmLabel = stringResource(R.string.action_discard),
                cancelLabel = stringResource(R.string.action_keep_editing),
                onDismiss = editionViewModel::onDiscardDismiss,
                onConfirm = editionViewModel::onDiscardConfirm
            )
        }
    }
}
