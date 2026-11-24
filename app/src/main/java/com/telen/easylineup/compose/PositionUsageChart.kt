/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.telen.easylineup.R
import com.telen.easylineup.domain.model.FieldPosition
import com.telen.easylineup.domain.model.TeamType
import com.telen.easylineup.domain.model.getStrategies
import com.telen.easylineup.utils.StringResourcesProviderImpl

/**
 * A per-position usage bar chart - one bar per entry in [positions], tallest bar highlighted,
 * count printed above each bar. Originally built for the player-profile screen's all-time usage
 * (callers there pass `state.strategy.positions`, since a single strategy's columns is exactly
 * right once a selector resolves which strategy); the tournament statistics screen instead passes
 * the union of positions actually played across the tournament, since defaulting to one strategy's
 * column set would silently hide real data for a team that played under a different strategy
 * (e.g. softball's 4-outfielder Slowpitch vs the usual 3) or mixed strategies across lineups.
 */
@Composable
fun PositionUsageChart(
    positionsData: Map<FieldPosition, Int>,
    positions: List<FieldPosition>,
    teamType: TeamType
) {
    val context = LocalContext.current
    val positionNames = StringResourcesProviderImpl(context).positionShortNames(teamType.id)
    val maxCount = positionsData.values.maxOrNull()?.takeIf { it > 0 } ?: 1

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // The count label reserves its own space at the top of the chart area so the tallest
        // bar (+ its label) still fits exactly within chartHeight, but every other bar's label
        // floats right above that bar's own top edge instead of all labels lining up flush at
        // the chart's top regardless of height.
        val chartHeight = 88.dp
        val labelReserve = 18.dp
        val barMaxHeight = chartHeight - labelReserve

        positions.forEach { position ->
            val count = positionsData[position] ?: 0
            val isHighlighted = count > 0 && count == maxCount
            val barHeight = barMaxHeight * (count / maxCount.toFloat())
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(chartHeight),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (count > 0) {
                            Text(
                                text = count.toString(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.chartLabel
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(barHeight)
                                .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                                .background(
                                    if (isHighlighted) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    }
                                )
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = positionNames.getOrNull(position.id) ?: "",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.chartLabel
                )
            }
        }
    }
}

@DugoutPreviews
@Composable
private fun PositionUsageChartPreview() {
    DugoutTheme {
        PositionUsageChart(
            positionsData = mapOf(
                FieldPosition.SHORT_STOP to 15,
                FieldPosition.SECOND_BASE to 6,
                FieldPosition.THIRD_BASE to 3
            ),
            positions = TeamType.BASEBALL.getStrategies()[0].positions.toList(),
            teamType = TeamType.BASEBALL
        )
    }
}

/**
 * Dashed-outline "nothing to show yet" state for [PositionUsageChart], same empty-state language
 * as every other "nothing here yet" surface in this system. [message] defaults to the one about
 * a single player; a screen about the whole team passes its own.
 */
@Composable
fun PositionUsageEmptyState(
    message: String = stringResource(R.string.player_profile_empty_message)
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .dashedBorder(MaterialTheme.colorScheme.outline, cornerRadius = 12.dp)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.player_profile_empty_title),
            color = MaterialTheme.colorScheme.onBackground,
            style = MaterialTheme.typography.emptyStateTitle
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = message,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.message
        )
    }
}

@DugoutPreviews
@Composable
private fun PositionUsageEmptyStatePreview() {
    DugoutTheme {
        PositionUsageEmptyState()
    }
}
