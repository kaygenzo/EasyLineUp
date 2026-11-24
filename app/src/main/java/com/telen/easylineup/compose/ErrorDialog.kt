/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.compose

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.telen.easylineup.R

/** A failure the user can only acknowledge: a warning icon, [title], [message] and one OK. */
@Composable
fun ErrorDialog(title: String, message: String, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                painter = painterResource(R.drawable.ic_warning_red_24dp),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
        },
        title = { Text(title, style = MaterialTheme.typography.dialogTitle) },
        text = { Text(message, style = MaterialTheme.typography.message) },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    stringResource(android.R.string.ok),
                    style = MaterialTheme.typography.buttonLabel
                )
            }
        }
    )
}

@DugoutPreviews
@Composable
private fun ErrorDialogPreview() {
    DugoutTheme {
        ErrorDialog(
            title = "Import failed",
            message = "The file could not be read.",
            onDismiss = {}
        )
    }
}
