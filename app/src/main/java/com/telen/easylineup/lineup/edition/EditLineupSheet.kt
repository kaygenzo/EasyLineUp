/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.lineup.edition

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.telen.easylineup.R
import com.telen.easylineup.compose.DugoutBottomSheet
import com.telen.easylineup.compose.DugoutPreviews
import com.telen.easylineup.compose.DugoutTheme
import com.telen.easylineup.compose.FormBar
import com.telen.easylineup.compose.FormLabel
import com.telen.easylineup.compose.HeaderIconChip
import com.telen.easylineup.compose.KeepInitialFocusOffTextFields
import com.telen.easylineup.compose.SelectField
import com.telen.easylineup.compose.fieldPlaceholder
import com.telen.easylineup.compose.fieldSupport
import com.telen.easylineup.compose.fieldText
import com.telen.easylineup.compose.footnote
import com.telen.easylineup.compose.sheetSubtitle
import com.telen.easylineup.compose.sheetTitle
import com.telen.easylineup.domain.model.Player
import com.telen.easylineup.domain.model.RosterPlayerStatus
import com.telen.easylineup.domain.model.TeamRosterSummary
import com.telen.easylineup.domain.model.TeamType
import com.telen.easylineup.domain.model.Tournament
import com.telen.easylineup.lineup.create.RosterPickerContent

enum class EditLineupStep { FIELDS, ROSTER }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditLineupSheet(
    name: String,
    nameError: String?,
    selectedTournament: Tournament?,
    tournamentError: String?,
    eventTimeMoveText: String?,
    roster: TeamRosterSummary,
    step: EditLineupStep,
    teamType: TeamType,
    onDismiss: () -> Unit,
    onNameChanged: (String) -> Unit,
    onTournamentClick: () -> Unit,
    onRosterClick: () -> Unit,
    onRosterBackClick: () -> Unit,
    onPlayerToggled: (Int, Boolean) -> Unit,
    onNumberChanged: (Int, Int) -> Unit,
    onToggleAll: () -> Unit,
    onCancelClick: () -> Unit,
    onSaveClick: () -> Unit
) {
    // Material3 hides the sheet internally as soon as the scrim is tapped or back
    // is pressed, before onDismissRequest even runs - intercepting the value change
    // here is the documented way to gate that on the dirty-check in onDismiss
    // instead, rather than letting the sheet vanish while a confirm sheet decides.
    val currentOnDismiss = rememberUpdatedState(onDismiss)
    val sheetState = rememberModalBottomSheetState(
        // Opens fully expanded: half-open, the sheet's last rows and its Done/Save button sat
        // below the screen, on a 360x640 dp phone even once dragged up.
        skipPartiallyExpanded = true,
        confirmValueChange = {
            if (it == SheetValue.Hidden) {
                currentOnDismiss.value()
                false
            } else {
                true
            }
        }
    )
    DugoutBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        KeepInitialFocusOffTextFields()
        when (step) {
            EditLineupStep.FIELDS -> EditLineupFieldsContent(
                name = name,
                nameError = nameError,
                selectedTournament = selectedTournament,
                tournamentError = tournamentError,
                eventTimeMoveText = eventTimeMoveText,
                roster = roster,
                onNameChanged = onNameChanged,
                onTournamentClick = onTournamentClick,
                onRosterClick = onRosterClick,
                onCancelClick = onCancelClick,
                onSaveClick = onSaveClick
            )

            EditLineupStep.ROSTER -> EditLineupRosterContent(
                roster = roster,
                teamType = teamType,
                onBackClick = onRosterBackClick,
                onPlayerToggled = onPlayerToggled,
                onNumberChanged = onNumberChanged,
                onToggleAll = onToggleAll
            )
        }
    }
}

private val EditLineupPreviewRoster = TeamRosterSummary(
    status = 1,
    players = listOf(
        RosterPlayerStatus(Player(1L, 1L, "Alex Rivera", 12, ""), true, null),
        RosterPlayerStatus(Player(2L, 1L, "Sam Cole", 7, ""), false, null)
    )
)

private val EditLineupPreviewTournament = Tournament(
    id = 1L,
    name = "Fall Classic",
    createdAt = 1760000000000L,
    startTime = 1760000000000L,
    endTime = 1760003600000L,
    address = "Riverside Park"
)

@DugoutPreviews
@Composable
private fun EditLineupSheetPreview() {
    DugoutTheme {
        EditLineupSheet(
            name = "Game 3 — Starters",
            nameError = null,
            selectedTournament = EditLineupPreviewTournament,
            tournamentError = null,
            eventTimeMoveText = null,
            roster = EditLineupPreviewRoster,
            step = EditLineupStep.FIELDS,
            teamType = TeamType.BASEBALL,
            onDismiss = {},
            onNameChanged = {},
            onTournamentClick = {},
            onRosterClick = {},
            onRosterBackClick = {},
            onPlayerToggled = { _, _ -> },
            onNumberChanged = { _, _ -> },
            onToggleAll = {},
            onCancelClick = {},
            onSaveClick = {}
        )
    }
}

@Composable
private fun EditLineupFieldsContent(
    name: String,
    nameError: String?,
    selectedTournament: Tournament?,
    tournamentError: String?,
    eventTimeMoveText: String?,
    roster: TeamRosterSummary,
    onNameChanged: (String) -> Unit,
    onTournamentClick: () -> Unit,
    onRosterClick: () -> Unit,
    onCancelClick: () -> Unit,
    onSaveClick: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        // The fields scroll in the height the action bar leaves them, so that Save stays in
        // reach on a small landscape screen.
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
        ) {
            Text(
                text = stringResource(R.string.edit_lineup_title),
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.sheetTitle
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = selectedTournament?.name.orEmpty(),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                style = MaterialTheme.typography.sheetSubtitle
            )
            Spacer(modifier = Modifier.height(16.dp))

            FormLabel(
                stringResource(R.string.dialog_create_lineup_name),
                required = true
            )
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = name,
                onValueChange = onNameChanged,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp),
                placeholder = {
                    Text(
                        stringResource(R.string.lineup_creation_name_placeholder),
                        style = MaterialTheme.typography.fieldPlaceholder
                    )
                },
                singleLine = true,
                isError = nameError != null,
                supportingText = nameError?.let {
                    { Text(it, style = MaterialTheme.typography.fieldSupport) }
                },
                textStyle = MaterialTheme.typography.fieldText,
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                    focusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                )
            )
            Spacer(modifier = Modifier.height(20.dp))

            SelectField(
                label = stringResource(R.string.dialog_create_lineup_tournament),
                required = true,
                value = selectedTournament?.name,
                placeholder = stringResource(R.string.lineup_creation_tournament_placeholder),
                subLabel = selectedTournament?.address,
                isError = tournamentError != null,
                errorText = tournamentError,
                onClick = onTournamentClick
            )
            eventTimeMoveText?.let {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = it,
                    color = MaterialTheme.colorScheme.tertiary,
                    style = MaterialTheme.typography.fieldSupport
                )
            }
            Spacer(modifier = Modifier.height(20.dp))

            val rosterSummary = stringResource(
                R.string.lineup_creation_roster_selected_format,
                roster.players.count { it.status },
                roster.players.size
            )
            SelectField(
                label = stringResource(R.string.form_lineup_creation_roster_label),
                value = rosterSummary,
                placeholder = rosterSummary,
                subLabel = null,
                onClick = onRosterClick
            )
            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = stringResource(R.string.edit_lineup_footnote),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                style = MaterialTheme.typography.footnote
            )
            Spacer(modifier = Modifier.height(16.dp))
        }

        FormBar(
            cancelLabel = stringResource(R.string.cancel_button),
            saveLabel = stringResource(R.string.edit_lineup_save_changes),
            onCancel = onCancelClick,
            onSave = onSaveClick
        )
    }
}

@DugoutPreviews
@Composable
private fun EditLineupFieldsContentPreview() {
    DugoutTheme {
        EditLineupFieldsContent(
            name = "Game 3 — Starters",
            nameError = null,
            selectedTournament = EditLineupPreviewTournament,
            tournamentError = null,
            eventTimeMoveText = null,
            roster = EditLineupPreviewRoster,
            onNameChanged = {},
            onTournamentClick = {},
            onRosterClick = {},
            onCancelClick = {},
            onSaveClick = {}
        )
    }
}

@DugoutPreviews
@Composable
private fun EditLineupFieldsContentDateMovedPreview() {
    DugoutTheme {
        EditLineupFieldsContent(
            name = "Game 3 — Starters",
            nameError = null,
            selectedTournament = EditLineupPreviewTournament,
            tournamentError = null,
            eventTimeMoveText = stringResource(
                R.string.edit_lineup_event_time_moved,
                "Sat, Dec 12",
                "Sat, Nov 28"
            ),
            roster = EditLineupPreviewRoster,
            onNameChanged = {},
            onTournamentClick = {},
            onRosterClick = {},
            onCancelClick = {},
            onSaveClick = {}
        )
    }
}

@Composable
private fun EditLineupRosterContent(
    roster: TeamRosterSummary,
    teamType: TeamType,
    onBackClick: () -> Unit,
    onPlayerToggled: (Int, Boolean) -> Unit,
    onNumberChanged: (Int, Int) -> Unit,
    onToggleAll: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HeaderIconChip(
                icon = R.drawable.ic_arrow_left_white_24dp,
                contentDescription = stringResource(R.string.generic_back),
                onClick = onBackClick
            )
        }
        RosterPickerContent(
            roster = roster,
            teamType = teamType,
            onPlayerToggled = onPlayerToggled,
            onToggleAll = onToggleAll,
            onDoneClick = onBackClick,
            onNumberChanged = onNumberChanged
        )
    }
}

@DugoutPreviews
@Composable
private fun EditLineupRosterContentPreview() {
    DugoutTheme {
        EditLineupRosterContent(
            roster = EditLineupPreviewRoster,
            teamType = TeamType.BASEBALL,
            onBackClick = {},
            onPlayerToggled = { _, _ -> },
            onNumberChanged = { _, _ -> },
            onToggleAll = {}
        )
    }
}
