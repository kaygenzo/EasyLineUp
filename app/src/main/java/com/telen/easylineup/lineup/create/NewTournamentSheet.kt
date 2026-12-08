/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.lineup.create

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.telen.easylineup.R
import com.telen.easylineup.compose.DugoutBottomSheet
import com.telen.easylineup.compose.DugoutPreviews
import com.telen.easylineup.compose.DugoutTheme
import com.telen.easylineup.compose.FormBar
import com.telen.easylineup.compose.KeepInitialFocusOffTextFields
import com.telen.easylineup.compose.FormLabel
import com.telen.easylineup.compose.SelectField
import com.telen.easylineup.compose.fieldPlaceholder
import com.telen.easylineup.compose.fieldSupport
import com.telen.easylineup.compose.fieldText
import com.telen.easylineup.compose.sheetSubtitle
import com.telen.easylineup.compose.sheetTitle
import com.telen.easylineup.utils.DATE_SKELETON_WEEKDAY_DAY_MONTH
import com.telen.easylineup.utils.formatLocalizedDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewTournamentSheet(
    name: String,
    nameErrorText: String?,
    datesErrorText: String?,
    startTimeInMillis: Long,
    endTimeInMillis: Long,
    address: String,
    onNameChanged: (String) -> Unit,
    onStartDateClick: () -> Unit,
    onEndDateClick: () -> Unit,
    onAddressChanged: (String) -> Unit,
    onDismiss: () -> Unit,
    onAddClick: () -> Unit
) {
    // Opened whole, never half: half open, a small screen left its Add button out of sight.
    DugoutBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        KeepInitialFocusOffTextFields()
        Column(modifier = Modifier.fillMaxWidth()) {
            // The fields scroll and take only the height left over once the action bar is
            // measured: on a small screen with the keyboard up, a plain Column squeezed the
            // FormBar to 0 px, leaving "Add" unreachable.
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp)
            ) {
                Text(
                    text = stringResource(R.string.lineup_creation_new_tournament_title),
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.sheetTitle
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.lineup_creation_new_tournament_subtitle),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    style = MaterialTheme.typography.sheetSubtitle
                )
                Spacer(modifier = Modifier.height(16.dp))

                FormLabel(
                    stringResource(R.string.lineup_creation_new_tournament_name_label),
                    required = true
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = onNameChanged,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp),
                    placeholder = {
                        Text(
                            stringResource(
                                R.string.lineup_creation_new_tournament_name_placeholder
                            ),
                            style = MaterialTheme.typography.fieldPlaceholder
                        )
                    },
                    singleLine = true,
                    isError = nameErrorText != null,
                    supportingText = nameErrorText?.let {
                        { Text(it, style = MaterialTheme.typography.fieldSupport) }
                    },
                    textStyle = MaterialTheme.typography.fieldText,
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                        focusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                    )
                )
                Spacer(modifier = Modifier.height(20.dp))

                val dateText = { millis: Long ->
                    formatLocalizedDate(millis, DATE_SKELETON_WEEKDAY_DAY_MONTH)
                }
                val pickDatePlaceholder =
                    stringResource(R.string.lineup_creation_new_tournament_pick_date)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SelectField(
                        label = stringResource(
                            R.string.lineup_creation_new_tournament_starts_label
                        ),
                        value = dateText(startTimeInMillis),
                        placeholder = pickDatePlaceholder,
                        subLabel = null,
                        modifier = Modifier.weight(1f),
                        onClick = onStartDateClick
                    )
                    SelectField(
                        label = stringResource(
                            R.string.lineup_creation_new_tournament_ends_label
                        ),
                        value = dateText(endTimeInMillis),
                        placeholder = pickDatePlaceholder,
                        subLabel = null,
                        modifier = Modifier.weight(1f),
                        onClick = onEndDateClick
                    )
                }
                datesErrorText?.let {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = it,
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.fieldSupport
                    )
                }
                Spacer(modifier = Modifier.height(20.dp))

                FormLabel(stringResource(R.string.lineup_creation_new_tournament_location_label))
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = address,
                    onValueChange = onAddressChanged,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp),
                    placeholder = {
                        Text(
                            stringResource(
                                R.string.lineup_creation_new_tournament_location_placeholder
                            ),
                            style = MaterialTheme.typography.fieldPlaceholder
                        )
                    },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.fieldText,
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                        focusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                    )
                )
                Spacer(modifier = Modifier.height(16.dp))
            }

            FormBar(
                cancelLabel = stringResource(R.string.cancel_button),
                saveLabel = stringResource(R.string.lineup_creation_new_tournament_save),
                onCancel = onDismiss,
                onSave = onAddClick
            )
        }
    }
}

@DugoutPreviews
@Composable
private fun NewTournamentSheetPreview() {
    DugoutTheme {
        NewTournamentSheet(
            name = "Fall Classic",
            nameErrorText = null,
            datesErrorText = null,
            startTimeInMillis = 1760000000000L,
            endTimeInMillis = 1760003600000L,
            address = "Riverside Park",
            onNameChanged = {},
            onStartDateClick = {},
            onEndDateClick = {},
            onAddressChanged = {},
            onDismiss = {},
            onAddClick = {}
        )
    }
}

@DugoutPreviews
@Composable
private fun NewTournamentSheetNameTakenPreview() {
    DugoutTheme {
        NewTournamentSheet(
            name = "Fall Classic",
            nameErrorText = stringResource(R.string.lineup_creation_error_tournament_name_taken),
            datesErrorText = null,
            startTimeInMillis = 1760000000000L,
            endTimeInMillis = 1760003600000L,
            address = "",
            onNameChanged = {},
            onStartDateClick = {},
            onEndDateClick = {},
            onAddressChanged = {},
            onDismiss = {},
            onAddClick = {}
        )
    }
}

@DugoutPreviews
@Composable
private fun NewTournamentSheetEndBeforeStartPreview() {
    DugoutTheme {
        NewTournamentSheet(
            name = "Fall Classic",
            nameErrorText = null,
            datesErrorText = stringResource(
                R.string.lineup_creation_error_tournament_end_before_start
            ),
            startTimeInMillis = 1760003600000L,
            endTimeInMillis = 1760000000000L,
            address = "",
            onNameChanged = {},
            onStartDateClick = {},
            onEndDateClick = {},
            onAddressChanged = {},
            onDismiss = {},
            onAddClick = {}
        )
    }
}
