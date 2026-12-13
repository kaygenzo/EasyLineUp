/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.telen.easylineup.R

/**
 * Shared form chrome - promoted here once the Edit Lineup sheet needed the exact
 * same name-field/select-field/cancel+save-formbar pieces the Create Lineup
 * screen already built, per this file's own promotion rule: extracted once a
 * second screen needed the same chrome.
 */
@Composable
fun FormLabel(text: String, required: Boolean = false) {
    Row {
        Text(
            text = text.uppercaseLocalized(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.fieldLabel,
        )
        if (required) {
            Text(
                text = " *",
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.fieldLabel,
            )
        }
    }
}

@DugoutPreviews
@Composable
private fun FormLabelPreview() {
    DugoutTheme {
        FormLabel(text = "Team name", required = true)
    }
}

@Composable
fun SelectField(
    label: String,
    value: String?,
    placeholder: String,
    subLabel: String?,
    modifier: Modifier = Modifier,
    required: Boolean = false,
    enabled: Boolean = true,
    isError: Boolean = false,
    errorText: String? = null,
    singleLineValue: Boolean = false,
    onClick: () -> Unit
) {
    Column(modifier = modifier) {
        if (label.isNotBlank()) {
            FormLabel(label, required)
            Spacer(modifier = Modifier.height(6.dp))
        }
        val borderColor = if (isError) {
            MaterialTheme.colorScheme.error
        } else {
            MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .alpha(if (enabled) 1f else 0.45f)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, borderColor, RoundedCornerShape(10.dp))
                .clickable(enabled = enabled, onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = value ?: placeholder,
                    color = if (value != null) {
                        MaterialTheme.colorScheme.onBackground
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    style = if (value != null) {
                        MaterialTheme.typography.fieldText
                    } else {
                        MaterialTheme.typography.fieldPlaceholder
                    },
                    maxLines = if (singleLineValue) 1 else Int.MAX_VALUE,
                    overflow = TextOverflow.Ellipsis
                )
                subLabel?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        style = MaterialTheme.typography.fieldSupport
                    )
                }
            }
            Icon(
                painter = painterResource(R.drawable.ic_chevron_down_24dp),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(16.dp)
                    .rotate(-90f)
            )
        }
        if (isError && errorText != null) {
            Text(
                text = errorText,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.fieldSupport,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@DugoutPreviews
@Composable
private fun SelectFieldPreview() {
    DugoutTheme {
        SelectField(
            label = "Team",
            value = "Riverside Hawks",
            placeholder = "Select a team",
            subLabel = "Tap to change",
            required = true,
            onClick = {}
        )
    }
}

/**
 * For the narrow third-width button of a form bar: the default 24dp side padding leaves too
 * little room for a translated "Cancel", which then breaks mid-word.
 */
val NARROW_BUTTON_PADDING = PaddingValues(horizontal = 8.dp, vertical = 8.dp)

@Composable
fun FormBar(
    cancelLabel: String,
    saveLabel: String,
    onCancel: () -> Unit,
    onSave: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                contentPadding = NARROW_BUTTON_PADDING
            ) {
                Text(
                    text = cancelLabel,
                    style = MaterialTheme.typography.buttonLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Button(
                onClick = onSave,
                modifier = Modifier.weight(2f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = saveLabel,
                    style = MaterialTheme.typography.buttonLabel
                )
            }
        }
    }
}

@DugoutPreviews
@Composable
private fun FormBarPreview() {
    DugoutTheme {
        FormBar(
            cancelLabel = "Cancel",
            saveLabel = "Save",
            onCancel = {},
            onSave = {}
        )
    }
}
