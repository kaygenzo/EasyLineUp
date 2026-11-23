/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.team.details

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.flowWithLifecycle
import androidx.navigation.NavController
import com.telen.easylineup.R
import com.telen.easylineup.compose.ConfirmSheet
import com.telen.easylineup.domain.Constants
import com.telen.easylineup.domain.model.Sex
import com.telen.easylineup.login.LoginActivity
import com.telen.easylineup.team.TeamEvent
import com.telen.easylineup.team.TeamViewModel
import com.telen.easylineup.team.createTeam.TeamCreationActivity
import com.telen.easylineup.tournaments.list.LineupListViewModel
import com.telen.easylineup.utils.AnalyticsTracker
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

/**
 * The current team's details: a screen of its own, or Settings' detail pane on a wide screen
 * ([inPane]: no back arrow, and nothing to pop once the team is deleted).
 */
@Composable
fun TeamDetailsRoute(navController: NavController, inPane: Boolean = false) {
    val analytics = koinInject<AnalyticsTracker>()
    val teamViewModel = koinViewModel<TeamViewModel>()
    val lineupListViewModel = koinViewModel<LineupListViewModel>()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val teamUiState by teamViewModel.uiState.collectAsStateWithLifecycle()
    val lineupListUiState by lineupListViewModel.uiState.collectAsStateWithLifecycle()

    // TeamViewModel follows the current team: the edited one shows up without being reloaded.
    val editTeam = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {}

    var showDeleteSheet by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(teamViewModel) {
        teamViewModel.events
            .flowWithLifecycle(lifecycleOwner.lifecycle, Lifecycle.State.STARTED)
            .collect { event ->
                when (event) {
                    TeamEvent.TeamDeleted -> if (!inPane) navController.popBackStack()
                    TeamEvent.LastTeamDeleted -> {
                        // Nothing left to show here: start over, as after deleting all data.
                        val intent = Intent(context, LoginActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        }
                        context.startActivity(intent)
                    }
                    TeamEvent.TeamDeleteFailed -> Toast.makeText(
                        context,
                        R.string.error_when_deleting_team,
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
    }

    val lineupsBuilt = remember(lineupListUiState.tournamentItems) {
        lineupListUiState.tournamentItems.sumOf { it.lineups.count() }
    }

    TeamDetailsScreen(
        state = TeamDetailsState(
            teamName = teamUiState.teamName,
            teamType = teamUiState.teamType,
            teamImageUri = teamUiState.teamImageUri,
            rosterSize = teamUiState.players.size,
            lineupsBuilt = lineupsBuilt,
            tournamentsCount = lineupListUiState.tournamentItems.size,
            maleCount = teamUiState.players.count { it.sex == Sex.MALE.id },
            femaleCount = teamUiState.players.count { it.sex == Sex.FEMALE.id },
            unsetCount = teamUiState.players.count { it.sex == Sex.UNKNOWN.id },
            createdAt = teamUiState.teamCreatedAt
        ),
        onBackClick = if (inPane) null else { { navController.navigateUp() } },
        onEditClick = {
            analytics.onClick("click_team_details_edit")
            teamViewModel.team?.let { team ->
                analytics.startTutorial(false)
                val intent = Intent(context, TeamCreationActivity::class.java)
                intent.putExtra(Constants.EXTRA_TEAM, team)
                editTeam.launch(intent)
            }
        },
        onDeleteClick = { showDeleteSheet = true }
    )

    if (showDeleteSheet) {
        ConfirmSheet(
            title = stringResource(R.string.dialog_delete_team_title, teamUiState.teamName),
            message = stringResource(R.string.dialog_delete_cannot_undo_message),
            confirmLabel = stringResource(R.string.action_delete),
            cancelLabel = stringResource(R.string.cancel_button),
            onDismiss = { showDeleteSheet = false },
            onConfirm = {
                teamViewModel.team?.let { team ->
                    analytics.onClick("click_team_details_delete")
                    teamViewModel.onDeleteTeam(team)
                }
            }
        )
    }
}
