/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.lineup.create

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.telen.easylineup.R
import com.telen.easylineup.compose.DugoutBottomSheet
import com.telen.easylineup.compose.DugoutPreviews
import com.telen.easylineup.compose.DugoutSearchField
import com.telen.easylineup.compose.DugoutTheme
import com.telen.easylineup.compose.chipLabel
import com.telen.easylineup.compose.compactDateDay
import com.telen.easylineup.compose.compactDateMonth
import com.telen.easylineup.compose.dashedBorder
import com.telen.easylineup.compose.rowGlyph
import com.telen.easylineup.compose.rowSubtitle
import com.telen.easylineup.compose.rowTitle
import com.telen.easylineup.compose.sheetTitle
import com.telen.easylineup.compose.uppercaseLocalized
import com.telen.easylineup.domain.model.Tournament
import com.telen.easylineup.domain.model.matchesSearch
import com.telen.easylineup.utils.DATE_SKELETON_DAY
import com.telen.easylineup.utils.DATE_SKELETON_MONTH
import com.telen.easylineup.utils.formatLocalizedDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TournamentPickerSheet(
    tournaments: List<Tournament>,
    selectedTournamentId: Long?,
    onDismiss: () -> Unit,
    onTournamentSelected: (Tournament) -> Unit,
    onCreateTournamentClick: ((name: String) -> Unit)? = null
) {
    var query by rememberSaveable { mutableStateOf("") }
    val filtered = remember(query, tournaments) {
        tournaments.filter { it.name.matchesSearch(query) }
    }
    // A search finding nothing is likely a tournament still to create: offered by its name.
    val nameToCreate = query.trim().takeIf { it.isNotEmpty() && filtered.isEmpty() }

    // Opened whole, never half: the list must not start cut off under the screen's edge.
    DugoutBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.lineup_creation_tournament_sheet_title),
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.sheetTitle,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))
            DugoutSearchField(
                value = query,
                onValueChange = { query = it },
                placeholder = stringResource(
                    R.string.lineup_creation_tournament_search_placeholder
                ),
                modifier = Modifier.padding(horizontal = 18.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            // Above the list rather than its last row: reachable without a scroll, however many
            // tournaments the team has.
            if (onCreateTournamentClick != null) {
                CreateTournamentRow(
                    name = nameToCreate,
                    onClick = { onCreateTournamentClick(nameToCreate.orEmpty()) }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 18.dp),
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                )
            }
            LazyColumn(modifier = Modifier.heightIn(max = 400.dp)) {
                items(items = filtered, key = { it.id }) { tournament ->
                    TournamentPickerRow(
                        tournament = tournament,
                        isSelected = tournament.id == selectedTournamentId,
                        onClick = { onTournamentSelected(tournament); onDismiss() }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 18.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@DugoutPreviews
@Composable
private fun TournamentPickerSheetPreview() {
    DugoutTheme {
        TournamentPickerSheet(
            tournaments = listOf(LineupCreationPreviewTournament),
            selectedTournamentId = LineupCreationPreviewTournament.id,
            onDismiss = {},
            onTournamentSelected = {},
            onCreateTournamentClick = {}
        )
    }
}

@Composable
private fun TournamentPickerRow(
    tournament: Tournament,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        MiniDateChip(tournament.startTime.takeIf { it > 0 } ?: tournament.createdAt)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = tournament.name,
                color = MaterialTheme.colorScheme.onBackground,
                style = MaterialTheme.typography.rowTitle
            )
            tournament.address?.let {
                Text(
                    text = it,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    style = MaterialTheme.typography.rowSubtitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (isSelected) {
            SelectedPill()
        }
    }
}

@DugoutPreviews
@Composable
private fun TournamentPickerRowPreview() {
    DugoutTheme {
        TournamentPickerRow(
            tournament = LineupCreationPreviewTournament,
            isSelected = true,
            onClick = {}
        )
    }
}

@Composable
private fun MiniDateChip(startMillis: Long) {
    val day = remember(startMillis) { formatLocalizedDate(startMillis, DATE_SKELETON_DAY) }
    val month = remember(startMillis) {
        formatLocalizedDate(startMillis, DATE_SKELETON_MONTH).uppercaseLocalized()
    }
    Column(
        modifier = Modifier
            .width(44.dp)
            .height(44.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = day,
            color = MaterialTheme.colorScheme.onBackground,
            style = MaterialTheme.typography.compactDateDay,
        )
        Text(
            text = month,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            style = MaterialTheme.typography.compactDateMonth
        )
    }
}

@DugoutPreviews
@Composable
private fun MiniDateChipPreview() {
    DugoutTheme {
        MiniDateChip(startMillis = 1760000000000L)
    }
}

@Composable
internal fun SelectedPill() {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = stringResource(R.string.lineup_creation_tournament_selected_pill),
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.chipLabel
        )
    }
}

@DugoutPreviews
@Composable
private fun SelectedPillPreview() {
    DugoutTheme {
        SelectedPill()
    }
}

@Composable
private fun CreateTournamentRow(name: String?, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .dashedBorder(MaterialTheme.colorScheme.outline, cornerRadius = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "+",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.rowGlyph
            )
        }
        Text(
            text = name
                ?.let { stringResource(R.string.lineup_creation_tournament_create_named_row, it) }
                ?: stringResource(R.string.lineup_creation_tournament_create_row),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.rowTitle
        )
    }
}

@DugoutPreviews
@Composable
private fun CreateTournamentRowPreview() {
    DugoutTheme {
        CreateTournamentRow(name = null, onClick = {})
    }
}

@DugoutPreviews
@Composable
private fun CreateTournamentRowNamedPreview() {
    DugoutTheme {
        CreateTournamentRow(name = "Spring Cup", onClick = {})
    }
}
