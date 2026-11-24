/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.telen.easylineup.R

/**
 * Shared flat search field - panel-2 background, no border, matching the mockup's
 * `.search-field` (and the ticket's own date-chip background). Extracted once a second screen
 * (a bottom-sheet picker) needed the exact same chrome as the Tournament list's own search box.
 */
@Composable
fun DugoutSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    // It's often the only text field of a sheet (the roster and tournament pickers).
    KeepInitialFocusOffTextFields()
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        textStyle = MaterialTheme.typography.fieldText,
        placeholder = { Text(placeholder, style = MaterialTheme.typography.fieldPlaceholder) },
        leadingIcon = {
            Icon(
                painter = painterResource(R.drawable.ic_baseline_search_24),
                contentDescription = null
            )
        },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            unfocusedBorderColor = Color.Transparent,
            focusedBorderColor = Color.Transparent
        )
    )
}

@DugoutPreviews
@Composable
private fun DugoutSearchFieldPreview() {
    DugoutTheme {
        DugoutSearchField(
            value = "Hawks",
            onValueChange = {},
            placeholder = "Search teams"
        )
    }
}
