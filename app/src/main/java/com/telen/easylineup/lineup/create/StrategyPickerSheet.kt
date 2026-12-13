/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.lineup.create

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.telen.easylineup.R
import com.telen.easylineup.compose.DugoutBottomSheet
import com.telen.easylineup.compose.DugoutPreviews
import com.telen.easylineup.compose.DugoutSearchField
import com.telen.easylineup.compose.DugoutTheme
import com.telen.easylineup.compose.label
import com.telen.easylineup.compose.rowTitle
import com.telen.easylineup.compose.sheetTitle
import com.telen.easylineup.domain.model.DefenseStrategy
import com.telen.easylineup.domain.model.MatchType
import com.telen.easylineup.domain.model.PresetStrategies
import com.telen.easylineup.domain.model.matchesSearch

/**
 * The strategies a lineup can be made with, in the order given (presets first, then the team's
 * own), filtered by a search on their name: a list that holds however many strategies a team
 * imported, where a row of chips shared one line's width.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StrategyPickerSheet(
    strategies: List<DefenseStrategy>,
    selectedStrategyId: Long,
    onDismiss: () -> Unit,
    onStrategySelected: (DefenseStrategy) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    // A preset's name is translated: the search runs on the name shown, not the stored one.
    val labelled = strategies.map { it to it.label() }
    val filtered = remember(query, labelled) {
        labelled.filter { (_, label) -> label.matchesSearch(query) }
    }
    // Each search starts at its first match, not where the longer list had been scrolled to.
    val listState = rememberLazyListState()
    LaunchedEffect(query) { listState.scrollToItem(0) }

    // Opened whole, never half: the list must not start cut off under the screen's edge.
    DugoutBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.lineup_creation_strategy_sheet_title),
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.sheetTitle,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))
            DugoutSearchField(
                value = query,
                onValueChange = { query = it },
                placeholder = stringResource(
                    R.string.lineup_creation_strategy_search_placeholder
                ),
                modifier = Modifier.padding(horizontal = 18.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            LazyColumn(state = listState, modifier = Modifier.heightIn(max = 400.dp)) {
                items(
                    items = filtered,
                    key = { (strategy, _) -> strategy.id }
                ) { (strategy, label) ->
                    StrategyPickerRow(
                        label = label,
                        isSelected = strategy.id == selectedStrategyId,
                        onClick = { onStrategySelected(strategy) }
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
private fun StrategyPickerSheetPreview() {
    DugoutTheme {
        StrategyPickerSheet(
            strategies = listOf(
                PresetStrategies.CLASSIC,
                PresetStrategies.FIVE_MAN,
                PreviewCustomStrategy
            ),
            selectedStrategyId = PreviewCustomStrategy.id,
            onDismiss = {},
            onStrategySelected = {}
        )
    }
}

@Composable
private fun StrategyPickerRow(label: String, isSelected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = label,
            color = MaterialTheme.colorScheme.onBackground,
            style = MaterialTheme.typography.rowTitle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (isSelected) {
            SelectedPill()
        }
    }
}

@DugoutPreviews
@Composable
private fun StrategyPickerRowPreview() {
    DugoutTheme {
        StrategyPickerRow(label = "Shift A", isSelected = true, onClick = {})
    }
}

private val PreviewCustomStrategy = DefenseStrategy(
    id = 1_001L,
    hash = "preview",
    matchType = MatchType.CLASSIC,
    preset = null,
    name = "Shift A",
    teamId = 1L,
    strategyPositions = PresetStrategies.CLASSIC.strategyPositions
)
