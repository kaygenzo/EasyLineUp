/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.tournaments.list

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.telen.easylineup.R
import com.telen.easylineup.compose.DugoutCard
import com.telen.easylineup.compose.DugoutPreviews
import com.telen.easylineup.compose.DugoutSearchField
import com.telen.easylineup.compose.DugoutTheme
import com.telen.easylineup.compose.HeaderActionIconChip
import com.telen.easylineup.compose.ScreenHeader
import com.telen.easylineup.compose.buttonLabel
import com.telen.easylineup.compose.chipLabel
import com.telen.easylineup.compose.dashedBorder
import com.telen.easylineup.compose.dateDay
import com.telen.easylineup.compose.dateMonth
import com.telen.easylineup.compose.emptyStateTitle
import com.telen.easylineup.compose.isWide
import com.telen.easylineup.compose.label
import com.telen.easylineup.compose.message
import com.telen.easylineup.compose.rowSubtitle
import com.telen.easylineup.compose.rowTitle
import com.telen.easylineup.compose.sheetSubtitle
import com.telen.easylineup.compose.sheetTitle
import com.telen.easylineup.compose.uppercaseLocalized
import com.telen.easylineup.domain.model.DefenseStrategy
import com.telen.easylineup.domain.model.GeoLocation
import com.telen.easylineup.domain.model.Lineup
import com.telen.easylineup.domain.model.MatchType
import com.telen.easylineup.domain.model.PresetStrategies
import com.telen.easylineup.domain.model.Tournament
import com.telen.easylineup.domain.usecases.IsExtraHittersUnlimited
import com.telen.easylineup.utils.DATE_SKELETON_DAY
import com.telen.easylineup.utils.DATE_SKELETON_DAY_MONTH
import com.telen.easylineup.utils.DATE_SKELETON_MONTH
import com.telen.easylineup.utils.formatLocalizedDate
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.toImmutableMap

data class TournamentListState(
    val teamName: String,

    /** Every strategy the team's lineups point at, by id, for their badges. */
    val strategies: ImmutableMap<Long, DefenseStrategy>,
    val items: ImmutableList<TournamentItem>,
    val mapsByTournamentId: ImmutableMap<Long, GeoLocation>,
    val searchQuery: String
)

@Composable
fun TournamentListScreen(
    state: TournamentListState,
    onBackClick: () -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onCreateLineupClick: () -> Unit,
    onLineupClick: (Lineup) -> Unit,
    onEditLineupClick: (Lineup) -> Unit,
    onStatsClick: (Tournament) -> Unit,
    onDeleteClick: (Tournament) -> Unit,
    onMapClick: (GeoLocation) -> Unit,
    revealLineupId: Long? = null,
    onLineupRevealed: () -> Unit = {}
) {
    // Wide, the list is a list-detail: tapping a ticket shows its lineups in the other pane
    // instead of expanding it in place, which pushed every other tournament off the screen.
    var selectedTournamentId by rememberSaveable { mutableStateOf<Long?>(null) }
    val listState = rememberLazyListState()
    // A lineup just created: its tournament opens (selected, when wide) and scrolls into view,
    // however far down an old tournament sits.
    val revealIndex = revealLineupId?.let { lineupId ->
        state.items.indexOfFirst { item -> item.lineups.any { it.id == lineupId } }
    }?.takeIf { it >= 0 }
    LaunchedEffect(revealIndex) {
        if (revealIndex != null) {
            selectedTournamentId = state.items[revealIndex].tournament.id
            listState.scrollToItem(revealIndex)
        }
    }
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val wide = isWide
        val shown = state.items.firstOrNull { it.tournament.id == selectedTournamentId }
            ?: state.items.firstOrNull()
        val list: @Composable () -> Unit = {
            Box(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    ScreenHeader(
                        icon = R.drawable.ic_arrow_left_white_24dp,
                        onIconClick = onBackClick,
                        iconContentDescription = stringResource(R.string.generic_back),
                        eyebrow = state.teamName,
                        title = stringResource(R.string.tournaments_list_header_title),
                        modifier = Modifier.padding(bottom = 14.dp)
                    )

                    DugoutSearchField(
                        value = state.searchQuery,
                        onValueChange = onSearchQueryChanged,
                        placeholder = stringResource(R.string.tournaments_list_search_placeholder),
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    if (state.items.isEmpty()) {
                        TournamentsEmptyState(isSearching = state.searchQuery.isNotBlank())
                    } else {
                        LazyColumn(
                            state = listState,
                            verticalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            items(items = state.items, key = { it.tournament.id }) { item ->
                                TournamentTicketCard(
                                    item = item,
                                    revealLineupId = revealLineupId,
                                    onLineupRevealed = onLineupRevealed,
                                    strategies = state.strategies,
                                    mapLocation = state.mapsByTournamentId[item.tournament.id],
                                    onLineupClick = onLineupClick,
                                    onEditLineupClick = onEditLineupClick,
                                    onStatsClick = { onStatsClick(item.tournament) },
                                    onDeleteClick = { onDeleteClick(item.tournament) },
                                    onMapClick = onMapClick,
                                    selected = wide && item == shown,
                                    onSelect = if (wide) {
                                        { selectedTournamentId = item.tournament.id }
                                    } else {
                                        null
                                    }
                                )
                            }
                            item { Spacer(modifier = Modifier.height(72.dp)) }
                        }
                    }
                }

                FloatingActionButton(
                    onClick = onCreateLineupClick,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(24.dp),
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_add_white_24dp),
                        contentDescription = stringResource(
                            R.string.tournaments_list_create_lineup_content_description
                        )
                    )
                }
            }
        }
        if (wide && shown != null) {
            Row(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.weight(0.95f)) { list() }
                TournamentLineupsPane(
                    item = shown,
                    strategies = state.strategies,
                    onLineupClick = onLineupClick,
                    onEditLineupClick = onEditLineupClick,
                    modifier = Modifier
                        .weight(1.05f)
                        .padding(top = 16.dp, end = 16.dp, bottom = 16.dp)
                )
            }
        } else {
            list()
        }
    }
}

/**
 * The tournament the wide list-detail's other pane shows: its name and every one of its
 * lineups, scrolling on its own next to the tickets.
 */
@Composable
private fun TournamentLineupsPane(
    item: TournamentItem,
    strategies: ImmutableMap<Long, DefenseStrategy>,
    onLineupClick: (Lineup) -> Unit,
    onEditLineupClick: (Lineup) -> Unit,
    modifier: Modifier = Modifier
) {
    DugoutCard(modifier = modifier) {
        Column(modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 14.dp)) {
            Text(
                text = item.tournament.name,
                color = MaterialTheme.colorScheme.onBackground,
                style = MaterialTheme.typography.sheetTitle
            )
            Text(
                text = pluralStringResource(
                    R.plurals.tournaments_list_lineups_count,
                    item.lineups.size,
                    item.lineups.size
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                style = MaterialTheme.typography.sheetSubtitle
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        LazyColumn {
            itemsIndexed(items = item.lineups, key = { _, lineup -> lineup.id }) { index, lineup ->
                if (index > 0) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                }
                LineupRow(
                    lineup = lineup,
                    strategy = strategies[lineup.strategyId],
                    onClick = { onLineupClick(lineup) },
                    onEditClick = { onEditLineupClick(lineup) }
                )
            }
        }
    }
}

@Composable
private fun TournamentsEmptyState(isSearching: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .dashedBorder(MaterialTheme.colorScheme.outline, cornerRadius = 16.dp)
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(
                if (isSearching) {
                    R.string.tournaments_list_empty_search_title
                } else {
                    R.string.tournaments_list_empty_title
                }
            ),
            color = MaterialTheme.colorScheme.onBackground,
            style = MaterialTheme.typography.emptyStateTitle
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(
                if (isSearching) {
                    R.string.tournaments_list_empty_search_subtitle
                } else {
                    R.string.tournaments_list_empty_subtitle
                }
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            style = MaterialTheme.typography.message
        )
    }
}

@DugoutPreviews
@Composable
private fun TournamentsEmptyStatePreview() {
    DugoutTheme {
        TournamentsEmptyState(isSearching = false)
    }
}

/** The narrowest ticket with its actions beside its text, rather than under it. */
private val TICKET_INLINE_ACTIONS_MIN_WIDTH = 330.dp

@Composable
private fun TournamentTicketCard(
    item: TournamentItem,
    strategies: ImmutableMap<Long, DefenseStrategy>,
    mapLocation: GeoLocation?,
    onLineupClick: (Lineup) -> Unit,
    onEditLineupClick: (Lineup) -> Unit,
    onStatsClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onMapClick: (GeoLocation) -> Unit,
    selected: Boolean = false,
    onSelect: (() -> Unit)? = null,
    revealLineupId: Long? = null,
    onLineupRevealed: () -> Unit = {}
) {
    // With an [onSelect] (wide list-detail), a tap selects the ticket for the other pane to show
    // its lineups, instead of expanding it in place.
    var expanded by rememberSaveable { mutableStateOf(false) }
    var showAllLineups by rememberSaveable { mutableStateOf(false) }
    // A lineup just created in this tournament opens it, past "show more" if it's further down.
    val revealedIndex = item.lineups.indexOfFirst { it.id == revealLineupId }
    LaunchedEffect(revealedIndex) {
        if (revealedIndex >= 0) {
            expanded = true
            if (revealedIndex >= 2) {
                showAllLineups = true
            }
            onLineupRevealed()
        }
    }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "chevron-rotation"
    )

    DugoutCard(
        borderWidth = if (selected) 2.dp else 1.5.dp,
        borderAlpha = 0.85f,
        borderColor = if (selected) MaterialTheme.colorScheme.primary else null
    ) {
        BoxWithConstraints {
            // Beside the text, the actions left a landscape phone's narrow pane so little room
            // that words broke in the middle: there they go under it.
            val actionsBelow = maxWidth < TICKET_INLINE_ACTIONS_MIN_WIDTH
            val actions: @Composable () -> Unit = {
                TicketActions(
                    onStatsClick = onStatsClick,
                    onDeleteClick = onDeleteClick,
                    chevronRotation = if (onSelect == null) chevronRotation else null
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .clickable { if (onSelect != null) onSelect() else expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically
            ) {
                TicketDateChip(item.getStart())

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 12.dp, horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        TicketText(item = item, mapLocation = mapLocation, onMapClick = onMapClick)
                        if (actionsBelow) {
                            Spacer(modifier = Modifier.height(10.dp))
                            actions()
                        }
                    }
                    if (!actionsBelow) {
                        actions()
                    }
                }
            }
        }

        if (expanded && onSelect == null) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
            val visibleLineups = if (showAllLineups || item.lineups.size <= 2) {
                item.lineups
            } else {
                item.lineups.take(2)
            }
            val showMore = !showAllLineups && item.lineups.size > 2
            visibleLineups.forEachIndexed { index, lineup ->
                LineupRow(
                    lineup = lineup,
                    strategy = strategies[lineup.strategyId],
                    onClick = { onLineupClick(lineup) },
                    onEditClick = { onEditLineupClick(lineup) }
                )
                if (index != visibleLineups.lastIndex || showMore) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                }
            }
            if (showMore) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showAllLineups = true }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = pluralStringResource(
                            R.plurals.tournaments_list_show_more,
                            item.lineups.size - 2,
                            item.lineups.size - 2
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.buttonLabel
                    )
                    Icon(
                        painter = painterResource(R.drawable.ic_chevron_down_24dp),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@DugoutPreviews
@Composable
private fun TournamentTicketCardPreview() {
    DugoutTheme {
        TournamentTicketCard(
            item = TournamentItem(
                tournament = Tournament(
                    id = 1L,
                    name = "Fall Classic",
                    createdAt = 1760000000000L,
                    startTime = 1760000000000L,
                    endTime = 1760003600000L,
                    address = "Riverside Park"
                ),
                lineups = persistentListOf(
                    Lineup(
                        id = 1L,
                        name = "Game 3 — Starters",
                        eventTimeInMillis = 1760000000000L,
                        extraHitters = 1
                    )
                )
            ),
            strategies = PREVIEW_STRATEGIES,
            mapLocation = GeoLocation(41.0, -74.0),
            onLineupClick = {},
            onEditLineupClick = {},
            onStatsClick = {},
            onDeleteClick = {},
            onMapClick = {}
        )
    }
}

/** In a landscape phone's narrow pane: the actions under the text. */
@DugoutPreviews
@Composable
private fun TournamentTicketCardNarrowPreview() {
    DugoutTheme {
        Box(modifier = Modifier.width(240.dp)) {
            TournamentTicketCard(
                item = PREVIEW_TOURNAMENT_ITEM,
                strategies = PREVIEW_STRATEGIES,
                mapLocation = null,
                onLineupClick = {},
                onEditLineupClick = {},
                onStatsClick = {},
                onDeleteClick = {},
                onMapClick = {},
                selected = true,
                onSelect = {}
            )
        }
    }
}

/** Selected in the wide list-detail: highlighted, and no expand chevron. */
@DugoutPreviews
@Composable
private fun TournamentTicketCardSelectedPreview() {
    DugoutTheme {
        TournamentTicketCard(
            item = PREVIEW_TOURNAMENT_ITEM,
            strategies = PREVIEW_STRATEGIES,
            mapLocation = null,
            onLineupClick = {},
            onEditLineupClick = {},
            onStatsClick = {},
            onDeleteClick = {},
            onMapClick = {},
            selected = true,
            onSelect = {}
        )
    }
}

@DugoutPreviews
@Composable
private fun TournamentLineupsPanePreview() {
    DugoutTheme {
        TournamentLineupsPane(
            item = PREVIEW_TOURNAMENT_ITEM,
            strategies = PREVIEW_STRATEGIES,
            onLineupClick = {},
            onEditLineupClick = {}
        )
    }
}

private val PREVIEW_TOURNAMENT_ITEM = TournamentItem(
    tournament = Tournament(
        id = 1L,
        name = "Fall Classic",
        createdAt = 1760000000000L,
        startTime = 1760000000000L,
        endTime = 1760003600000L,
        address = "Riverside Park"
    ),
    lineups = persistentListOf(
        Lineup(id = 1L, name = "Game 3 — Starters", eventTimeInMillis = 1760000000000L),
        Lineup(id = 2L, name = "Game 2 — Bench heavy", eventTimeInMillis = 1759400000000L)
    )
)

/** A tournament just created, with no lineup yet and no dates: still listed. */
@DugoutPreviews
@Composable
private fun TournamentTicketCardEmptyPreview() {
    DugoutTheme {
        TournamentTicketCard(
            item = TournamentItem(
                tournament = Tournament(
                    id = 2L,
                    name = "Spring Cup",
                    createdAt = 1760000000000L,
                    startTime = 0L,
                    endTime = 0L
                ),
                lineups = persistentListOf()
            ),
            strategies = PREVIEW_STRATEGIES,
            mapLocation = null,
            onLineupClick = {},
            onEditLineupClick = {},
            onStatsClick = {},
            onDeleteClick = {},
            onMapClick = {}
        )
    }
}

/** The tournament's name, its number of lineups and, if it has one, its address. */
@Composable
private fun TicketText(
    item: TournamentItem,
    mapLocation: GeoLocation?,
    onMapClick: (GeoLocation) -> Unit
) {
    Column {
        Text(
            text = item.tournament.name,
            color = MaterialTheme.colorScheme.onBackground,
            style = MaterialTheme.typography.rowTitle
        )
        Text(
            text = pluralStringResource(
                R.plurals.tournaments_list_lineups_count,
                item.lineups.size,
                item.lineups.size
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            style = MaterialTheme.typography.rowSubtitle
        )
        item.tournament.address?.let { address ->
            Row(
                modifier = Modifier
                    .clickable(enabled = mapLocation != null) {
                        mapLocation?.let(onMapClick)
                    }
                    .padding(top = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_place_outline_24dp),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = address,
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.rowSubtitle,
                )
            }
        }
    }
}

@DugoutPreviews
@Composable
private fun TicketTextPreview() {
    DugoutTheme {
        TicketText(item = PREVIEW_TOURNAMENT_ITEM, mapLocation = null, onMapClick = {})
    }
}

/** A ticket's buttons, then the expand chevron unless [chevronRotation] is null. */
@Composable
private fun TicketActions(
    onStatsClick: () -> Unit,
    onDeleteClick: () -> Unit,
    chevronRotation: Float?
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HeaderActionIconChip(
            icon = R.drawable.ic_show_chart_outline_24dp,
            contentDescription = stringResource(
                R.string.tournaments_list_stats_content_description
            ),
            onClick = onStatsClick
        )
        HeaderActionIconChip(
            icon = R.drawable.ic_delete_outline_24dp,
            contentDescription = stringResource(R.string.action_delete),
            onClick = onDeleteClick
        )
        chevronRotation?.let { rotation ->
            Icon(
                painter = painterResource(R.drawable.ic_chevron_down_24dp),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(16.dp)
                    .rotate(rotation)
            )
        }
    }
}

@DugoutPreviews
@Composable
private fun TicketActionsPreview() {
    DugoutTheme {
        TicketActions(onStatsClick = {}, onDeleteClick = {}, chevronRotation = 0f)
    }
}

@Composable
private fun TicketDateChip(startMillis: Long?) {
    val notchColor = MaterialTheme.colorScheme.background
    val dividerColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .width(68.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .drawWithContent {
                drawContent()
                drawLine(
                    color = dividerColor,
                    start = Offset(size.width, 0f),
                    end = Offset(size.width, size.height),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))
                )
                val notchRadius = 10.dp.toPx()
                drawCircle(
                    color = notchColor,
                    radius = notchRadius,
                    center = Offset(size.width, 0f)
                )
                drawCircle(
                    color = notchColor,
                    radius = notchRadius,
                    center = Offset(size.width, size.height)
                )
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (startMillis != null) {
            val day = remember(startMillis) { formatLocalizedDate(startMillis, DATE_SKELETON_DAY) }
        val month = remember(startMillis) {
            formatLocalizedDate(startMillis, DATE_SKELETON_MONTH).uppercaseLocalized()
        }
            Text(
                text = day,
                color = MaterialTheme.colorScheme.onBackground,
                style = MaterialTheme.typography.dateDay,
            )
            Text(
                text = month,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                style = MaterialTheme.typography.dateMonth
            )
        } else {
            Text(
                text = "—",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.dateDay
            )
        }
    }
}

@DugoutPreviews
@Composable
private fun TicketDateChipPreview() {
    DugoutTheme {
        TicketDateChip(startMillis = 1760000000000L)
    }
}

@Composable
private fun LineupRow(
    lineup: Lineup,
    strategy: DefenseStrategy?,
    onClick: () -> Unit,
    onEditClick: () -> Unit,
    isExtraHittersUnlimited: IsExtraHittersUnlimited = IsExtraHittersUnlimited()
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = lineup.name,
                color = MaterialTheme.colorScheme.onBackground,
                style = MaterialTheme.typography.rowTitle,
            )
            // Badges that don't fit go to a next line, whole, rather than shrink and break.
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                itemVerticalAlignment = Alignment.CenterVertically
            ) {
                val eventDate = lineup.eventTimeInMillis.takeIf { it > 0L }
                    ?: lineup.createdTimeInMillis
                Text(
                    text = formatLocalizedDate(eventDate, DATE_SKELETON_DAY_MONTH),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    style = MaterialTheme.typography.rowSubtitle
                )
                // Baseball5 has a single match type and strategy: nothing to tell apart
                strategy?.takeIf { it.matchType != MatchType.BASEBALL_5 }?.let {
                    LineupBadge(text = it.matchType.label())
                    LineupBadge(text = it.label())
                }
                lineup.extraHitters.takeIf { it > 0 }?.let { extraHitters ->
                    val value = if (isExtraHittersUnlimited(extraHitters)) {
                        stringResource(R.string.generic_infinite)
                    } else {
                        extraHitters.toString()
                    }
                    LineupBadge(text = "+$value")
                }
            }
        }
        HeaderActionIconChip(
            icon = R.drawable.ic_edit_outline_24dp,
            contentDescription = stringResource(R.string.action_edit),
            onClick = onEditClick
        )
    }
}

@DugoutPreviews
@Composable
private fun LineupRowPreview() {
    DugoutTheme {
        LineupRow(
            lineup = Lineup(
                id = 1L,
                name = "Game 3 — Starters",
                eventTimeInMillis = 1760000000000L,
                strategyId = PresetStrategies.FIVE_MAN_ID,
                extraHitters = 2
            ),
            strategy = PresetStrategies.FIVE_MAN,
            onClick = {},
            onEditClick = {}
        )
    }
}

@Composable
private fun LineupBadge(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.chipLabel,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@DugoutPreviews
@Composable
private fun LineupBadgePreview() {
    DugoutTheme {
        LineupBadge(text = "+2")
    }
}

@DugoutPreviews
@Composable
private fun TournamentListScreenPreview() {
    DugoutTheme {
        TournamentListScreen(
            state = TournamentListState(
                teamName = "Riverside Hawks",
                strategies = PREVIEW_STRATEGIES,
                items = persistentListOf(
                    TournamentItem(
                        tournament = Tournament(
                            id = 1L,
                            name = "Fall Classic",
                            createdAt = 1760000000000L,
                            startTime = 1760000000000L,
                            endTime = 1760003600000L,
                            address = "Riverside Park"
                        ),
                        lineups = persistentListOf(
                            Lineup(
                                id = 1L,
                                name = "Game 3 — Starters",
                                eventTimeInMillis = 1760000000000L,
                                extraHitters = 1
                            ),
                            Lineup(
                                id = 2L,
                                name = "Game 2 — Bench heavy",
                                eventTimeInMillis = 1759000000000L,
                                strategyId = PresetStrategies.FIVE_MAN_ID,
                                extraHitters = 99
                            )
                        )
                    ),
                    TournamentItem(
                        tournament = Tournament(
                            id = 2L,
                            name = "Elm Street Invitational",
                            createdAt = 1758000000000L,
                            startTime = 1758000000000L,
                            endTime = 1758003600000L,
                            address = null
                        ),
                        lineups = persistentListOf()
                    )
                ),
                mapsByTournamentId = persistentMapOf(1L to GeoLocation(41.0, -74.0)),
                searchQuery = ""
            ),
            onBackClick = {},
            onSearchQueryChanged = {},
            onCreateLineupClick = {},
            onLineupClick = {},
            onEditLineupClick = {},
            onStatsClick = {},
            onDeleteClick = {},
            onMapClick = {}
        )
    }
}

@DugoutPreviews
@Composable
private fun TournamentListScreenEmptyPreview() {
    DugoutTheme {
        TournamentListScreen(
            state = TournamentListState(
                teamName = "Riverside Hawks",
                strategies = PREVIEW_STRATEGIES,
                items = persistentListOf(),
                mapsByTournamentId = persistentMapOf(),
                searchQuery = ""
            ),
            onBackClick = {},
            onSearchQueryChanged = {},
            onCreateLineupClick = {},
            onLineupClick = {},
            onEditLineupClick = {},
            onStatsClick = {},
            onDeleteClick = {},
            onMapClick = {}
        )
    }
}

private val PREVIEW_STRATEGIES: ImmutableMap<Long, DefenseStrategy> =
    PresetStrategies.all.associateBy { it.id }.toImmutableMap()
