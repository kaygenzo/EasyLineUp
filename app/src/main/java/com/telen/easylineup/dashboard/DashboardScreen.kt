/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.dashboard

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.telen.easylineup.R
import com.telen.easylineup.compose.DugoutAvatar
import com.telen.easylineup.compose.DugoutBottomSheet
import com.telen.easylineup.compose.DugoutPreviews
import com.telen.easylineup.compose.DugoutTheme
import com.telen.easylineup.compose.TwoPaneRow
import com.telen.easylineup.compose.chipLabel
import com.telen.easylineup.compose.dashedBorder
import com.telen.easylineup.compose.footnote
import com.telen.easylineup.compose.heroSubtitle
import com.telen.easylineup.compose.heroTitle
import com.telen.easylineup.compose.isWide
import com.telen.easylineup.compose.jerseyNumber
import com.telen.easylineup.compose.message
import com.telen.easylineup.compose.numberInput
import com.telen.easylineup.compose.rowMeta
import com.telen.easylineup.compose.rowSubtitle
import com.telen.easylineup.compose.rowTitle
import com.telen.easylineup.compose.sectionLabel
import com.telen.easylineup.compose.sheetSubtitle
import com.telen.easylineup.compose.sheetTitle
import com.telen.easylineup.compose.statLabel
import com.telen.easylineup.compose.tileValue
import com.telen.easylineup.compose.uppercaseLocalized
import com.telen.easylineup.domain.model.ShirtNumberEntry
import com.telen.easylineup.domain.model.TeamType
import com.telen.easylineup.utils.DATE_SKELETON_DAY_MONTH_YEAR
import com.telen.easylineup.utils.formatLocalizedDate
import com.telen.easylineup.utils.titleRes
import com.telen.easylineup.utils.shirtNumberLabel
import java.text.DateFormat
import java.util.Date

private val dashboardCardShape = RoundedCornerShape(16.dp)

/** Semantics test tags for [DashboardScreen] - only where no stable, unique text exists. */
internal object DashboardTestTags {
    const val SHIRT_NUMBER_FIELD = "dashboard_shirt_number_field"
}

/**
 * The one card look every box on this screen shares (hero, mini-tiles, lookup row) - same
 * border/radius/background everywhere, unlike the shared [com.telen.easylineup.compose.DugoutCard]
 * which bakes in its own bottom margin (fine for stacked screens, but fights this screen's own
 * explicit, uniform Arrangement.spacedBy gaps).
 */
private fun Modifier.dashboardCard(borderColor: Color, background: Color): Modifier = this
    .clip(dashboardCardShape)
    .background(background)
    .border(BorderStroke(1.dp, borderColor), dashboardCardShape)

data class MostUsedPlayerUi(val name: String, val shirtNumber: Int, val gamesPlayed: Int)

data class LastLineupUi(
    val lineupId: Long,
    val name: String,
    val eventTimeInMillis: Long,
    val tournamentName: String?
)

private fun formatLineupDate(eventTimeInMillis: Long, skeleton: String): String? =
    eventTimeInMillis.takeIf { it > 0 }?.let { formatLocalizedDate(it, skeleton) }

@Composable
fun DashboardScreen(
    state: DashboardUiState,
    onSwitchTeamClick: () -> Unit,
    onRosterClick: () -> Unit,
    onLastLineupClick: (Long) -> Unit,
    onShirtNumberQueryChanged: (String) -> Unit,
    onShirtNumberSearch: () -> Unit,
    onShirtNumberHistoryClick: () -> Unit
) {
    val shirtNumberResultText = when {
        !state.shirtNumberHasSearched -> null
        state.shirtNumberResult != null -> state.shirtNumberResult
        else -> stringResource(R.string.generic_not_found)
    }
    val hero: @Composable () -> Unit = {
        HeroLastLineupCard(lastLineup = state.lastLineup, onClick = onLastLineupClick)
    }
    val stats: @Composable () -> Unit = {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MiniStatCell(
                modifier = Modifier.weight(1f),
                label = stringResource(R.string.dashboard_mini_roster_size_label),
                value = state.teamSize?.toString() ?: "—",
                footer = if (state.teamType.titleRes() != 0) {
                    stringResource(state.teamType.titleRes())
                } else {
                    null
                },
                onClick = onRosterClick
            )
            MiniStatCell(
                modifier = Modifier.weight(1f),
                label = stringResource(R.string.dashboard_mini_most_used_label),
                value = state.mostUsedPlayer?.let {
                    shirtNumberLabel(it.shirtNumber)
                } ?: "—",
                footer = state.mostUsedPlayer?.name
            )
    }
    }
    val lookup: @Composable () -> Unit = {
        ShirtNumberLookupRow(
            query = state.shirtNumberQuery,
            result = shirtNumberResultText,
            history = state.shirtNumberHistory,
            onQueryChanged = onShirtNumberQueryChanged,
            onSearch = onShirtNumberSearch,
            onHistoryClick = onShirtNumberHistoryClick
        )
    }
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (isWide) {
            // The last lineup and the number lookup on the left, the numbers on the right:
            // the whole dashboard fits a landscape phone without scrolling.
            Column(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp)) {
                    TeamSwitchHeader(
                        teamName = state.teamName,
                        teamImageUri = state.teamImageUri,
                        onClick = onSwitchTeamClick
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                TwoPaneRow(
                    modifier = Modifier.weight(1f),
                    firstWeight = 1.15f,
                    spacing = 10.dp,
                    first = {
                        hero()
                        lookup()
                    },
                    second = { stats() }
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TeamSwitchHeader(
                    teamName = state.teamName,
                    teamImageUri = state.teamImageUri,
                    onClick = onSwitchTeamClick
                )
                hero()
                stats()
                lookup()
            }
        }
    }
}

/**
 * The mockup's own app bar (team avatar + name + chevron, tappable to switch team) - built now
 * as ordinary screen content, coexisting with the real drawer/toolbar that still owns team
 * switching today. Once the drawer is retired (a later, separate pass), this row is already
 * done and just needs to move up into the real app bar.
 */
@Composable
private fun TeamSwitchHeader(teamName: String, teamImageUri: Uri?, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        DugoutAvatar(name = teamName, imageUri = teamImageUri, size = 32.dp)
        Text(
            text = teamName,
            color = MaterialTheme.colorScheme.onBackground,
            style = MaterialTheme.typography.heroTitle,
            maxLines = 1
        )
        Icon(
            painter = painterResource(R.drawable.ic_arrow_right_white_24dp),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .size(16.dp)
                .graphicsLayer(rotationZ = 90f)
        )
    }
}

@DugoutPreviews
@Composable
private fun TeamSwitchHeaderPreview() {
    DugoutTheme {
        TeamSwitchHeader(teamName = "Riverside Hawks", teamImageUri = null, onClick = {})
    }
}

@Composable
private fun HeroLastLineupCard(lastLineup: LastLineupUi?, onClick: (Long) -> Unit) {
    val borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
    val background = MaterialTheme.colorScheme.surface

    if (lastLineup == null) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .dashboardCard(borderColor, background)
                .padding(20.dp)
        ) {
            Text(
                text = stringResource(R.string.dashboard_hero_empty_title),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.message
            )
        }
        return
    }

    val date = formatLineupDate(lastLineup.eventTimeInMillis, DATE_SKELETON_DAY_MONTH_YEAR)
    val subtitle = listOfNotNull(date, lastLineup.tournamentName).joinToString(" · ")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .dashboardCard(borderColor, background)
            .clickable { onClick(lastLineup.lineupId) }
            .padding(16.dp)
    ) {
        Text(
            text = stringResource(R.string.tile_last_lineup_header).uppercaseLocalized(),
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.sectionLabel
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = lastLineup.name,
            color = MaterialTheme.colorScheme.onBackground,
            style = MaterialTheme.typography.heroTitle
        )
        if (subtitle.isNotEmpty()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.heroSubtitle
            )
        }
    }
}

@DugoutPreviews
@Composable
private fun HeroLastLineupCardPreview() {
    DugoutTheme {
        HeroLastLineupCard(
            lastLineup = LastLineupUi(
                lineupId = 1L,
                name = "Fall Classic — Game 3",
                eventTimeInMillis = 1760000000000L,
                tournamentName = "Fall Classic"
            ),
            onClick = {}
        )
    }
}

@DugoutPreviews
@Composable
private fun HeroLastLineupCardEmptyPreview() {
    DugoutTheme {
        HeroLastLineupCard(lastLineup = null, onClick = {})
    }
}

@Composable
private fun MiniStatCell(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    footer: String?,
    onClick: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .dashboardCard(
                MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                MaterialTheme.colorScheme.surface
            )
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            )
            .padding(horizontal = 14.dp, vertical = 14.dp)
    ) {
        Text(
            text = label.uppercaseLocalized(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.statLabel
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = value,
            color = MaterialTheme.colorScheme.onBackground,
            style = MaterialTheme.typography.tileValue,
        )
        if (footer != null) {
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = footer,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.footnote,
                maxLines = 1
            )
        }
    }
}

@DugoutPreviews
@Composable
private fun MiniStatCellPreview() {
    DugoutTheme {
        MiniStatCell(
            label = "Roster size",
            value = "14",
            footer = "Baseball",
            onClick = {}
        )
    }
}

@Composable
private fun ShirtNumberLookupRow(
    query: String,
    result: String?,
    history: List<ShirtNumberEntry>,
    onQueryChanged: (String) -> Unit,
    onSearch: () -> Unit,
    onHistoryClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .dashboardCard(
                MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                MaterialTheme.colorScheme.surface
            )
            .clickable(enabled = history.isNotEmpty(), onClick = onHistoryClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ShirtNumberInputBox(query = query, onQueryChanged = onQueryChanged, onSearch = onSearch)

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.dashboard_lookup_hint).uppercaseLocalized(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.sectionLabel
            )
            if (result != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = result,
                    color = MaterialTheme.colorScheme.onBackground,
                    style = MaterialTheme.typography.rowTitle,
                    maxLines = 1
                )
            }
        }

        if (history.isNotEmpty()) {
            Icon(
                painter = painterResource(R.drawable.ic_arrow_right_white_24dp),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@DugoutPreviews
@Composable
private fun ShirtNumberLookupRowPreview() {
    DugoutTheme {
        ShirtNumberLookupRow(
            query = "07",
            result = "Jonas Alvarez",
            history = listOf(
                ShirtNumberEntry(
                    number = 7,
                    playerName = "Jonas Alvarez",
                    playerId = 1L,
                    eventTime = 1760000000000L,
                    createdAt = 1760000000000L,
                    lineupId = 1L,
                    lineupName = "Fall Classic — Game 3"
                )
            ),
            onQueryChanged = {},
            onSearch = {},
            onHistoryClick = {}
        )
    }
}

@Composable
private fun ShirtNumberInputBox(
    query: String,
    onQueryChanged: (String) -> Unit,
    onSearch: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
            .dashedBorder(MaterialTheme.colorScheme.outline.copy(alpha = 0.8f), 12.dp),
        contentAlignment = Alignment.Center
    ) {
        BasicTextField(
            value = query,
            onValueChange = onQueryChanged,
            singleLine = true,
            textStyle = MaterialTheme.typography.numberInput.copy(
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(onDone = { onSearch() }),
            modifier = Modifier.fillMaxWidth().testTag(DashboardTestTags.SHIRT_NUMBER_FIELD)
        )
    }
}

@DugoutPreviews
@Composable
private fun ShirtNumberInputBoxPreview() {
    DugoutTheme {
        ShirtNumberInputBox(query = "07", onQueryChanged = {}, onSearch = {})
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShirtNumberHistorySheet(history: List<ShirtNumberEntry>, onDismiss: () -> Unit) {
    val distinctPlayerCount = history.map { it.playerId }.distinct().size
    val number = history.firstOrNull()?.number?.let(::shirtNumberLabel).orEmpty()

    DugoutBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
        ) {
            Text(
                text = stringResource(R.string.shirt_number_history_title, number),
                color = MaterialTheme.colorScheme.onBackground,
                style = MaterialTheme.typography.sheetTitle
            )
            Text(
                text = pluralStringResource(
                    R.plurals.team_details_roster_count,
                    distinctPlayerCount,
                    distinctPlayerCount
                ) + " · " + pluralStringResource(
                    R.plurals.lineups_quantity,
                    history.size,
                    history.size
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.sheetSubtitle,
                modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
            )
            history.forEachIndexed { index, entry ->
                ShirtNumberHistoryRow(
                    entry = entry,
                    isCurrent = index == 0,
                    showDivider = index != history.lastIndex
                )
            }
            Text(
                text = stringResource(R.string.shirt_number_history_footnote),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.footnote,
                modifier = Modifier.padding(top = 10.dp, bottom = 18.dp)
            )
        }
    }
}

@DugoutPreviews
@Composable
private fun ShirtNumberHistorySheetPreview() {
    DugoutTheme {
        ShirtNumberHistorySheet(
            history = listOf(
                ShirtNumberEntry(
                    number = 7,
                    playerName = "Jonas Alvarez",
                    playerId = 1L,
                    eventTime = 1760000000000L,
                    createdAt = 1760000000000L,
                    lineupId = 1L,
                    lineupName = "Fall Classic — Game 3"
                ),
                ShirtNumberEntry(
                    number = 7,
                    playerName = "Marcus Bell",
                    playerId = 2L,
                    eventTime = 1750000000000L,
                    createdAt = 1750000000000L,
                    lineupId = 2L,
                    lineupName = "Spring Opener"
                )
            ),
            onDismiss = {}
        )
    }
}

@Composable
private fun ShirtNumberHistoryRow(
    entry: ShirtNumberEntry,
    isCurrent: Boolean,
    showDivider: Boolean
) {
    Column {
        Row(
            modifier = Modifier.padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(
                        1.dp,
                        if (isCurrent) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                        },
                        RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = shirtNumberLabel(entry.number),
                    color = if (isCurrent) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    style = MaterialTheme.typography.jerseyNumber
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.playerName,
                    color = MaterialTheme.colorScheme.onBackground,
                    style = MaterialTheme.typography.rowTitle,
                )
                Text(
                    text = entry.lineupName,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.rowSubtitle
                )
            }
            if (isCurrent) {
                CurrentPill()
            } else {
                val dateInMillis = entry.eventTime.takeIf { it > 0 } ?: entry.createdAt
                Text(
                    text = DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(dateInMillis)),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.rowMeta,
                )
            }
        }
        if (showDivider) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
        }
    }
}

@DugoutPreviews
@Composable
private fun ShirtNumberHistoryRowPreview() {
    DugoutTheme {
        ShirtNumberHistoryRow(
            entry = ShirtNumberEntry(
                number = 7,
                playerName = "Jonas Alvarez",
                playerId = 1L,
                eventTime = 1760000000000L,
                createdAt = 1760000000000L,
                lineupId = 1L,
                lineupName = "Fall Classic — Game 3"
            ),
            isCurrent = true,
            showDivider = true
        )
    }
}

@Composable
private fun CurrentPill() {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = stringResource(R.string.switch_team_sheet_current).uppercaseLocalized(),
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.chipLabel
        )
    }
}

@DugoutPreviews
@Composable
private fun CurrentPillPreview() {
    DugoutTheme {
        CurrentPill()
    }
}

@DugoutPreviews
@Composable
private fun DashboardScreenPreview() {
    DugoutTheme {
        DashboardScreen(
            state = DashboardUiState(
                isLoading = false,
                teamName = "Riverside Hawks",
                teamImageUri = null,
                teamSize = 14,
                teamType = TeamType.BASEBALL,
                mostUsedPlayer = MostUsedPlayerUi("Jonas Alvarez", 7, 15),
                lastLineup = LastLineupUi(
                    1L,
                    "Fall Classic — Game 3",
                    1760000000000L,
                    "Fall Classic"
                ),
                shirtNumberQuery = "07",
                shirtNumberHasSearched = true,
                shirtNumberResult = "Jonas Alvarez"
            ),
            onSwitchTeamClick = {},
            onRosterClick = {},
            onLastLineupClick = {},
            onShirtNumberQueryChanged = {},
            onShirtNumberSearch = {},
            onShirtNumberHistoryClick = {}
        )
    }
}

@DugoutPreviews
@Composable
private fun DashboardScreenEmptyPreview() {
    DugoutTheme {
        DashboardScreen(
            state = DashboardUiState(
                isLoading = false,
                teamName = "Riverside Storm",
                teamImageUri = null,
                teamSize = 3,
                teamType = TeamType.SOFTBALL,
                mostUsedPlayer = null,
                lastLineup = null,
                shirtNumberQuery = ""
            ),
            onSwitchTeamClick = {},
            onRosterClick = {},
            onLastLineupClick = {},
            onShirtNumberQueryChanged = {},
            onShirtNumberSearch = {},
            onShirtNumberHistoryClick = {}
        )
    }
}
