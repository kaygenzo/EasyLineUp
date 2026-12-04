/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.lineup.create

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.telen.easylineup.R
import com.telen.easylineup.compose.DugoutBottomSheet
import com.telen.easylineup.compose.DugoutPreviews
import com.telen.easylineup.compose.DugoutSearchField
import com.telen.easylineup.compose.DugoutTheme
import com.telen.easylineup.compose.buttonLabel
import com.telen.easylineup.compose.jerseyNumber
import com.telen.easylineup.compose.rowSubtitle
import com.telen.easylineup.compose.rowTitle
import com.telen.easylineup.compose.sheetSubtitle
import com.telen.easylineup.compose.sheetTitle
import com.telen.easylineup.domain.model.FieldPosition
import com.telen.easylineup.domain.model.Player
import com.telen.easylineup.domain.model.TeamRosterSummary
import com.telen.easylineup.domain.model.TeamType
import com.telen.easylineup.domain.model.matchesSearch
import com.telen.easylineup.domain.model.nobodySelected
import com.telen.easylineup.domain.model.shirtNumberDigits
import com.telen.easylineup.utils.shirtNumberLabel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RosterPickerSheet(
    roster: TeamRosterSummary,
    teamType: TeamType,
    onDismiss: () -> Unit,
    onPlayerToggled: (Int, Boolean) -> Unit,
    onToggleAll: () -> Unit,
    onNumberChanged: ((Int, Int) -> Unit)? = null
) {
    // Fully expanded from the start, like EditLineupSheet: half-open, Done sat below the screen.
    DugoutBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        RosterPickerContent(
            roster = roster,
            teamType = teamType,
            onPlayerToggled = onPlayerToggled,
            onToggleAll = onToggleAll,
            onDoneClick = onDismiss,
            onNumberChanged = onNumberChanged
        )
    }
}

@DugoutPreviews
@Composable
private fun RosterPickerSheetPreview() {
    DugoutTheme {
        RosterPickerSheet(
            roster = LineupCreationPreviewRoster,
            teamType = TeamType.BASEBALL,
            onDismiss = {},
            onPlayerToggled = { _, _ -> },
            onToggleAll = {},
            onNumberChanged = { _, _ -> }
        )
    }
}

/**
 * The roster picker's content, without the `ModalBottomSheet` wrapper - extracted so
 * the Edit Lineup sheet can render it as a content-swap inside its own single sheet
 * (per the mockup, the roster step replaces the edit-lineup fields in place, it is
 * never a second sheet stacked on top), while `RosterPickerSheet` above still wraps
 * it in its own sheet for Create Lineup's usage.
 */
@Composable
fun RosterPickerContent(
    roster: TeamRosterSummary,
    teamType: TeamType,
    onPlayerToggled: (Int, Boolean) -> Unit,
    onToggleAll: () -> Unit,
    onDoneClick: () -> Unit,
    onNumberChanged: ((Int, Int) -> Unit)? = null
) {
    var query by rememberSaveable { mutableStateOf("") }
    val indexedPlayers = remember(roster) { roster.players.withIndex().toList() }
    val filtered = remember(query, indexedPlayers) {
        indexedPlayers.filter { it.value.player.name.matchesSearch(query) }
    }
    val summary = stringResource(
        R.string.lineup_creation_roster_selected_format,
        roster.players.count { it.status },
        roster.players.size
    )

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column {
                Text(
                    text = stringResource(R.string.form_lineup_creation_roster_label),
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.sheetTitle
                )
                Text(
                    text = summary,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    style = MaterialTheme.typography.sheetSubtitle
                )
            }
            Text(
                text = stringResource(
                    if (roster.nobodySelected()) {
                        R.string.lineup_creation_roster_select_all
                    } else {
                        R.string.lineup_creation_roster_clear_all
                    }
                ),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.buttonLabel,
                modifier = Modifier.clickable(onClick = onToggleAll)
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        DugoutSearchField(
            value = query,
            onValueChange = { query = it },
            placeholder = stringResource(R.string.lineup_creation_roster_search_placeholder),
            modifier = Modifier.padding(horizontal = 18.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
        // The list gives up height first, so Done below it stays on screen when the sheet
        // is shorter than the list's 360 dp plus the header, search field and button.
        LazyColumn(
            modifier = Modifier
                .weight(1f, fill = false)
                .heightIn(max = 360.dp)
        ) {
            itemsIndexed(
                items = filtered,
                key = { _, indexed -> indexed.index }
            ) { position, (index, rosterPlayer) ->
                RosterPickerRow(
                    player = rosterPlayer.player,
                    teamType = teamType,
                    checked = rosterPlayer.status,
                    onCheckedChange = { checked -> onPlayerToggled(index, checked) },
                    overrideNumber = rosterPlayer.playerNumberOverlay?.number,
                    onNumberChange = onNumberChanged?.let { callback ->
                        { number: Int -> callback(index, number) }
                    }
                )
                if (position != filtered.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
        Button(
            onClick = onDoneClick,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                text = "${stringResource(R.string.lineup_creation_roster_done)} · $summary",
                style = MaterialTheme.typography.buttonLabel
            )
        }
    }
}

@DugoutPreviews
@Composable
private fun RosterPickerContentPreview() {
    DugoutTheme {
        RosterPickerContent(
            roster = LineupCreationPreviewRoster,
            teamType = TeamType.BASEBALL,
            onPlayerToggled = { _, _ -> },
            onToggleAll = {},
            onDoneClick = {},
            onNumberChanged = { _, _ -> }
        )
    }
}

/** Mockup's `--gold` token (line ~24 of the CSS) - no bridged M3 role covers it. */
private val RosterNumberOverrideColor = Color(0xFFE8B93F)

@Composable
private fun RosterPickerRow(
    player: Player,
    teamType: TeamType,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    overrideNumber: Int? = null,
    onNumberChange: ((Int) -> Unit)? = null
) {
    val positionLabel = primaryPositionLabel(player.positions, teamType)
    val isOverridden = overrideNumber != null && overrideNumber != player.shirtNumber
    val statusText = if (checked) {
        if (isOverridden) {
            stringResource(
                R.string.lineup_creation_roster_status_override,
                shirtNumberLabel(overrideNumber)
            )
        } else {
            stringResource(
                R.string.lineup_creation_roster_status_default,
                shirtNumberLabel(player.shirtNumber)
            )
        }
    } else {
        stringResource(R.string.lineup_creation_roster_status_sitting_out)
    }
    val numberTint = if (isOverridden) {
        RosterNumberOverrideColor
    } else {
        MaterialTheme.colorScheme.primary
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (checked) 1f else 0.45f)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        RosterCheckbox(checked = checked, onCheckedChange = onCheckedChange)
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .border(
                    1.5.dp,
                    numberTint.copy(alpha = if (isOverridden) 1f else 0.6f),
                    RoundedCornerShape(12.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (onNumberChange != null) {
                val shownNumber = overrideNumber ?: player.shirtNumber
                // Keyed on the player only: every keystroke reports a new override, and keying
                // on it too would rebuild this state mid-typing ("1" reformatted to "01", cursor
                // moved), which made the field nearly impossible to type into.
                // The cursor stays at the end: a tap anywhere in two or three digits lands after
                // them, so typing replaces the number from where it reads instead of mid-number.
                var text by remember(player.id) {
                    mutableStateOf(atEnd("%02d".format(shownNumber)))
                }
                // Still follow a number changed from outside the field (e.g. the roster being
                // reset), but never fight what the user is typing.
                LaunchedEffect(shownNumber) {
                    if (text.text.toIntOrNull() != shownNumber) {
                        text = atEnd("%02d".format(shownNumber))
                    }
                }
                BasicTextField(
                    value = text,
                    onValueChange = { newValue ->
                        val digitsOnly = shirtNumberDigits(newValue.text)
                        text = atEnd(digitsOnly)
                        digitsOnly.toIntOrNull()?.let(onNumberChange)
                    },
                    modifier = Modifier.width(40.dp),
                    singleLine = true,
                    // Shown as "#07" like every other shirt number; only the digits are typed.
                    visualTransformation = ShirtNumberPrefix,
                    textStyle = MaterialTheme.typography.jerseyNumber.copy(
                        color = numberTint,
                        textAlign = TextAlign.Center
                    ),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    cursorBrush = SolidColor(numberTint)
                )
            } else {
                Text(
                    text = shirtNumberLabel(player.shirtNumber),
                    color = numberTint,
                    style = MaterialTheme.typography.jerseyNumber
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = player.name,
                color = MaterialTheme.colorScheme.onBackground,
                style = MaterialTheme.typography.rowTitle
            )
            Text(
                text = if (positionLabel != null) "$positionLabel · $statusText" else statusText,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                style = MaterialTheme.typography.rowSubtitle
            )
        }
    }
}

/** [text] with the cursor after its last character. */
private fun atEnd(text: String) = TextFieldValue(text, TextRange(text.length))

@DugoutPreviews
@Composable
private fun RosterPickerRowPreview() {
    DugoutTheme {
        RosterPickerRow(
            player = Player(1L, 1L, "Alex Rivera", 12, ""),
            teamType = TeamType.BASEBALL,
            checked = true,
            onCheckedChange = {},
            overrideNumber = 24,
            onNumberChange = {}
        )
    }
}

@Composable
private fun RosterCheckbox(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val borderColor = if (checked) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
    }
    Box(
        modifier = Modifier
            .size(20.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (checked) MaterialTheme.colorScheme.primary else Color.Transparent)
            .border(1.5.dp, borderColor, RoundedCornerShape(6.dp))
            .clickable { onCheckedChange(!checked) },
        contentAlignment = Alignment.Center
    ) {
        if (checked) {
            Icon(
                painter = painterResource(R.drawable.ic_check_green_24dp),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(13.dp)
            )
        }
    }
}

@DugoutPreviews
@Composable
private fun RosterCheckboxPreview() {
    DugoutTheme {
        RosterCheckbox(checked = true, onCheckedChange = {})
    }
}

@Composable
private fun primaryPositionLabel(positions: Int, teamType: TeamType): String? {
    if (positions == 0) return null
    val names = if (teamType == TeamType.SOFTBALL) {
        stringArrayResource(R.array.field_positions_softball_list)
    } else {
        stringArrayResource(R.array.field_positions_baseball_list)
    }
    val match = FieldPosition.findPrimaryDefensePosition(positions) ?: return null
    return names.getOrNull(match.id)
}

@DugoutPreviews
@Composable
private fun PrimaryPositionLabelPreview() {
    DugoutTheme {
        Text(
            text = primaryPositionLabel(
                positions = FieldPosition.SHORT_STOP.mask,
                teamType = TeamType.BASEBALL
            ).orEmpty()
        )
    }
}

/** Prints the "#" of a shirt number in front of the digits a number field holds. */
private val ShirtNumberPrefix = VisualTransformation { text ->
    TransformedText(
        AnnotatedString("#") + text,
        object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int = offset + 1

            override fun transformedToOriginal(offset: Int): Int = (offset - 1).coerceAtLeast(0)
        }
    )
}
