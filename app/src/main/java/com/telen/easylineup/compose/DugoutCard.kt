/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.compose

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Shared flat card container for the Dugout Card design system - rounded corners, no elevation,
 * surface color, 1dp outline border (matches the mockup's `.card { border: 1px solid var(--line) }`
 * - elevation alone doesn't read as a boundary on a flat card). Used by every screen that groups
 * rows/content into a card (Settings, Team Details, ...). Extracted once a second screen needed
 * the same chrome, instead of re-copying a private composable.
 */
@Composable
fun DugoutCard(
    modifier: Modifier = Modifier,
    borderWidth: Dp = 1.dp,
    borderAlpha: Float = 0.6f,
    borderColor: Color? = null,
    content: @Composable () -> Unit
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(
            borderWidth,
            borderColor ?: MaterialTheme.colorScheme.outline.copy(alpha = borderAlpha)
        )
    ) {
        Column { content() }
    }
}

@DugoutPreviews
@Composable
private fun DugoutCardPreview() {
    DugoutTheme {
        DugoutCard {
            Text(text = "Sample card content", modifier = Modifier.padding(16.dp))
        }
    }
}
