/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Label + bordered value box shared by any screen that groups raw stats into quiet "info cells"
 * (Team Details, Player profile) instead of competing plain data rows. [tabular] picks the bigger
 * monospace style for a number meant to be scanned at a glance; off for free-text values (an
 * email, a formatted date).
 */
@Composable
fun InfoCell(modifier: Modifier = Modifier, label: String, value: String, tabular: Boolean = true) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(
                1.dp,
                MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                RoundedCornerShape(10.dp)
            )
            .padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
        Text(
            text = label.uppercaseLocalized(),
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            style = MaterialTheme.typography.statLabel
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = value,
            color = MaterialTheme.colorScheme.onBackground,
            style = if (tabular) {
                MaterialTheme.typography.infoNumber
            } else {
                MaterialTheme.typography.infoValue
            }
        )
    }
}

@DugoutPreviews
@Composable
private fun InfoCellPreview() {
    DugoutTheme {
        InfoCell(label = "Games played", value = "128")
    }
}

/**
 * A single number-over-label chip, 3 side by side in a `.stat-row` (team roster's gender
 * breakdown, this screen's avg/low/high) - the mockup's `.stat-chip`.
 */
@Composable
fun StatChip(
    modifier: Modifier = Modifier,
    value: Int,
    label: String,
    color: Color = MaterialTheme.colorScheme.onBackground
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 8.dp, vertical = 8.dp)
    ) {
        Text(
            text = value.toString(),
            color = color,
            style = MaterialTheme.typography.statValue
        )
        Text(
            text = label.uppercaseLocalized(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.statLabel,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

@DugoutPreviews
@Composable
private fun StatChipPreview() {
    DugoutTheme {
        StatChip(value = 12, label = "Avg games")
    }
}
