/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.compose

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.telen.easylineup.R
import com.telen.easylineup.domain.model.FieldPosition
import com.telen.easylineup.domain.model.PresetStrategies
import com.telen.easylineup.domain.model.TeamType
import com.telen.easylineup.utils.StringResourcesProviderImpl
import kotlinx.coroutines.launch

/**
 * The title of a [PositionUsageChart]'s card. [showGroupingInfo] adds an information icon next to
 * it: a tap explains, in a bubble, that the chart counts some positions together.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PositionUsageTitle(showGroupingInfo: Boolean) {
    Row(
        // the icon's height, with or without it: the title never moves when it comes and goes
        modifier = Modifier.heightIn(min = 24.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.player_profile_position_usage_label)
                .uppercaseLocalized(),
            modifier = Modifier.weight(1f, fill = false),
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.sectionLabel
        )
        if (showGroupingInfo) {
            // persistent: it stays until the next tap rather than for a second and a half
            val tooltipState = rememberTooltipState(isPersistent = true)
            val scope = rememberCoroutineScope()
            Spacer(modifier = Modifier.width(6.dp))
            TooltipBox(
                positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                    TooltipAnchorPosition.Above
                ),
                // a window of its own, which the screen's scale doesn't reach
                tooltip = { AdaptiveScale { PositionGroupingTooltip() } },
                state = tooltipState,
                focusable = true
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_settings_info),
                    contentDescription = stringResource(R.string.position_usage_grouping_action),
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button) { scope.launch { tooltipState.show() } }
                        .padding(3.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@DugoutPreviews
@Composable
private fun PositionUsageTitlePreview() {
    DugoutTheme {
        PositionUsageTitle(showGroupingInfo = true)
    }
}

@Composable
private fun PositionGroupingTooltip() {
    Text(
        text = stringResource(R.string.position_usage_grouping_message),
        modifier = Modifier
            // around the bubble: pushed back into the screen, it would touch its edge
            .padding(horizontal = 12.dp)
            .widthIn(max = 300.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.inverseSurface)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        color = MaterialTheme.colorScheme.inverseOnSurface,
        style = MaterialTheme.typography.tooltip
    )
}

@DugoutPreviews
@Composable
private fun PositionGroupingTooltipPreview() {
    DugoutTheme {
        PositionGroupingTooltip()
    }
}

/**
 * A per-position usage bar chart - one bar per entry in [positions], tallest bar highlighted,
 * count printed above each bar. Callers pass the positions actually played, every strategy
 * together, rather than one strategy's columns, which would silently hide the others' data: the
 * player's own on their profile, anyone's in the tournament on its statistics.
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
                                .widthIn(max = 40.dp)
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
            positions = PresetStrategies.CLASSIC.positions,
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
