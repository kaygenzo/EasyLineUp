/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.lineup.create

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.integerArrayResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.telen.easylineup.R
import com.telen.easylineup.compose.DugoutPreviews
import com.telen.easylineup.compose.DugoutTheme
import com.telen.easylineup.compose.FormBar
import com.telen.easylineup.compose.HeaderPill
import com.telen.easylineup.compose.FormLabel
import com.telen.easylineup.compose.ScreenHeader
import com.telen.easylineup.compose.SelectField
import com.telen.easylineup.compose.TwoPaneRow
import com.telen.easylineup.compose.fieldPlaceholder
import com.telen.easylineup.compose.fieldSupport
import com.telen.easylineup.compose.fieldText
import com.telen.easylineup.compose.isWide
import com.telen.easylineup.compose.label
import com.telen.easylineup.domain.Constants
import com.telen.easylineup.domain.model.Player
import com.telen.easylineup.domain.model.RosterPlayerStatus
import com.telen.easylineup.domain.model.TeamRosterSummary
import com.telen.easylineup.domain.model.MatchType
import com.telen.easylineup.domain.model.PresetStrategies
import com.telen.easylineup.domain.model.TeamType
import com.telen.easylineup.domain.model.Tournament
import com.telen.easylineup.domain.model.hasDateWindow
import com.telen.easylineup.utils.DATE_SKELETON_WEEKDAY_DAY_MONTH
import com.telen.easylineup.utils.formatLocalizedDate
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList

/** Preview data shared by the lineup creation flow's files: its screen and its sheets. */
internal val LineupCreationPreviewTournament = Tournament(
    id = 1L,
    name = "Fall Classic",
    createdAt = 1760000000000L,
    startTime = 1760000000000L,
    endTime = 1760003600000L,
    address = "Riverside Park"
)

internal val LineupCreationPreviewRoster = TeamRosterSummary(
    status = Constants.STATUS_PARTIAL,
    players = listOf(
        RosterPlayerStatus(Player(1L, 1L, "Alex Rivera", 12, ""), true, null),
        RosterPlayerStatus(Player(2L, 1L, "Sam Cole", 7, ""), false, null)
    )
)

@Composable
fun LineupCreationScreen(
    state: LineupCreationUiState,
    onBackClick: () -> Unit,
    onNameChanged: (String) -> Unit,
    onTournamentClick: () -> Unit,
    onDateClick: () -> Unit,
    onRosterClick: () -> Unit,
    onMatchTypeSelected: (MatchType) -> Unit,
    onStrategyClick: () -> Unit,
    onExtraHittersSelected: (Int) -> Unit,
    onCancelClick: () -> Unit,
    onSaveClick: () -> Unit
) {
    val nameErrorText = if (state.nameError) {
        stringResource(R.string.lineup_creation_error_name_empty)
    } else {
        null
    }
    val tournamentErrorText = if (state.tournamentError) {
        stringResource(R.string.lineup_creation_error_tournament_missing)
    } else {
        null
    }

    // The game (name, tournament, date), then the team for it (roster, match type, strategy,
    // extra hitters): one scrolling column when tall, one group per pane when wide.
    val gameFields: @Composable ColumnScope.() -> Unit = {
        FormLabel(stringResource(R.string.dialog_create_lineup_name), required = true)
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
            value = state.name,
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
            isError = state.nameError,
            supportingText = nameErrorText?.let {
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
            value = state.selectedTournament?.name,
            placeholder = stringResource(R.string.lineup_creation_tournament_placeholder),
            subLabel = state.selectedTournament?.address,
            isError = state.tournamentError,
            errorText = tournamentErrorText,
            onClick = onTournamentClick
        )
        Spacer(modifier = Modifier.height(20.dp))

        val dateEnabled = state.selectedTournament != null
        SelectField(
            label = stringResource(R.string.form_lineup_creation_date_label),
            value = if (dateEnabled) {
                formatLocalizedDate(state.eventTimeInMillis, DATE_SKELETON_WEEKDAY_DAY_MONTH)
            } else {
                null
            },
            placeholder = stringResource(R.string.lineup_creation_date_disabled_hint),
            subLabel = state.selectedTournament?.takeIf { it.hasDateWindow() }
                ?.let { stringResource(R.string.lineup_creation_date_sub_within, it.name) },
            enabled = dateEnabled,
            onClick = onDateClick
        )
        Spacer(modifier = Modifier.height(20.dp))

    }
    val teamFields: @Composable ColumnScope.() -> Unit = {
        val rosterSummary = stringResource(
            R.string.lineup_creation_roster_selected_format,
            state.roster.players.count { it.status },
            state.roster.players.size
        )
        SelectField(
            label = stringResource(R.string.form_lineup_creation_roster_label),
            value = rosterSummary,
            placeholder = rosterSummary,
            subLabel = null,
            onClick = onRosterClick
        )
        Spacer(modifier = Modifier.height(20.dp))

        val matchTypes = state.matchTypes
        if (matchTypes.size > 1) {
            SegmentedRow(
                label = stringResource(R.string.form_lineup_creation_match_type_label),
                options = matchTypes.map { it.label() },
                selectedIndex = matchTypes.indexOf(state.matchType).coerceAtLeast(0),
                onSelect = { index -> onMatchTypeSelected(matchTypes[index]) }
            )
            Spacer(modifier = Modifier.height(20.dp))
        }

        // A field opening a searchable sheet, not a row of chips: a team may have imported
        // more strategies than one line's width holds.
        if (state.availableStrategies.size > 1) {
            val strategyLabel = state.strategy.label()
            SelectField(
                label = stringResource(R.string.form_lineup_creation_strategy_label),
                value = strategyLabel,
                placeholder = strategyLabel,
                subLabel = null,
                // A name is one line, however long the file it came from made it.
                singleLineValue = true,
                onClick = onStrategyClick
            )
            Spacer(modifier = Modifier.height(20.dp))
        }

        val extraHittersLabels = stringArrayResource(R.array.extra_hitters_labels)
        val extraHittersValues = integerArrayResource(R.array.extra_hitters_values)
        SegmentedRow(
            label = stringResource(R.string.form_lineup_creation_extra_hitters_label),
            options = extraHittersLabels.toList(),
            selectedIndex = extraHittersValues.indexOf(state.extraHitters).coerceAtLeast(0),
            onSelect = { index -> onExtraHittersSelected(extraHittersValues[index]) }
        )
        Spacer(modifier = Modifier.height(20.dp))
    }
    val header: @Composable (Boolean) -> Unit = { wide ->
        ScreenHeader(
            icon = R.drawable.ic_close_24dp,
            onIconClick = onBackClick,
            iconContentDescription = stringResource(R.string.generic_close),
            eyebrow = stringResource(R.string.lineup_creation_header_eyebrow),
            title = stringResource(R.string.lineup_creation_header_title),
            actions = if (wide) {
                {
                    HeaderPill(
                        label = stringResource(R.string.lineup_creation_save),
                        onClick = onSaveClick
                    )
                }
            } else {
                null
            }
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (isWide) {
            // Create moves into the header (the close icon already cancels): no bottom bar
            // taking the little height a landscape phone has.
            Column(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp)) {
                    header(true)
                }
                Spacer(modifier = Modifier.height(16.dp))
                TwoPaneRow(
                    modifier = Modifier.weight(1f),
                    spacing = 0.dp,
                    first = gameFields,
                    second = teamFields
                )
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                ) {
                    Spacer(modifier = Modifier.height(16.dp))
                    header(false)
                    Spacer(modifier = Modifier.height(26.dp))
                    gameFields()
                    teamFields()
                }

                FormBar(
                    cancelLabel = stringResource(R.string.cancel_button),
                    saveLabel = stringResource(R.string.lineup_creation_save),
                    onCancel = onCancelClick,
                    onSave = onSaveClick
                )
            }
        }
    }
}

@DugoutPreviews
@Composable
private fun LineupCreationScreenPreview() {
    DugoutTheme {
        LineupCreationScreen(
            state = LineupCreationUiState(
                isLoading = false,
                teamType = TeamType.BASEBALL,
                name = "Game 3 — Starters",
                tournaments = persistentListOf(
                    Tournament(
                        id = 1L,
                        name = "Fall Classic",
                        createdAt = 1760000000000L,
                        startTime = 1760000000000L,
                        endTime = 1760003600000L,
                        address = "Riverside Park"
                    )
                ),
                selectedTournament = Tournament(
                    id = 1L,
                    name = "Fall Classic",
                    createdAt = 1760000000000L,
                    startTime = 1760000000000L,
                    endTime = 1760003600000L,
                    address = "Riverside Park"
                ),
                eventTimeInMillis = 1760000000000L,
                roster = TeamRosterSummary(
                    Constants.STATUS_PARTIAL,
                    listOf(
                        RosterPlayerStatus(
                            Player(1L, 1L, "Alex Rivera", 12, ""),
                            true,
                            null
                        ),
                        RosterPlayerStatus(
                            Player(2L, 1L, "Sam Cole", 7, ""),
                            false,
                            null
                        )
                    )
                ),
                strategies = PresetStrategies.all.toImmutableList(),
                strategy = PresetStrategies.FIVE_MAN,
                extraHitters = 1
            ),
            onBackClick = {},
            onNameChanged = {},
            onTournamentClick = {},
            onDateClick = {},
            onRosterClick = {},
            onMatchTypeSelected = {},
            onStrategyClick = {},
            onExtraHittersSelected = {},
            onCancelClick = {},
            onSaveClick = {}
        )
    }
}

@DugoutPreviews
@Composable
private fun LineupCreationScreenEmptyPreview() {
    DugoutTheme {
        LineupCreationScreen(
            state = LineupCreationUiState(
                isLoading = false,
                teamType = TeamType.BASEBALL,
                name = "",
                selectedTournament = null,
                eventTimeInMillis = 1760000000000L,
                roster = TeamRosterSummary(Constants.STATUS_ALL, emptyList()),
                strategies = PresetStrategies.all.toImmutableList(),
                strategy = PresetStrategies.CLASSIC,
                extraHitters = 0
            ),
            onBackClick = {},
            onNameChanged = {},
            onTournamentClick = {},
            onDateClick = {},
            onRosterClick = {},
            onMatchTypeSelected = {},
            onStrategyClick = {},
            onExtraHittersSelected = {},
            onCancelClick = {},
            onSaveClick = {}
        )
    }
}
