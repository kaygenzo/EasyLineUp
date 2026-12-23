/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.lineup.defense

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.telen.easylineup.R
import com.telen.easylineup.compose.ConfirmSheet
import com.telen.easylineup.compose.DugoutCard
import com.telen.easylineup.compose.DugoutPreviews
import com.telen.easylineup.compose.DugoutTheme
import com.telen.easylineup.compose.ModeBadge
import com.telen.easylineup.compose.buttonLabel
import com.telen.easylineup.compose.chipLabel
import com.telen.easylineup.compose.footnote
import com.telen.easylineup.compose.message
import com.telen.easylineup.compose.rowSubtitle
import com.telen.easylineup.compose.rowTitle
import com.telen.easylineup.domain.model.DefenseStrategy
import com.telen.easylineup.domain.model.FieldPosition
import com.telen.easylineup.domain.model.FieldPositionCoordinate
import com.telen.easylineup.domain.model.MODE_DISABLED
import com.telen.easylineup.domain.model.MODE_ENABLED
import com.telen.easylineup.domain.model.MatchType
import com.telen.easylineup.domain.model.Player
import com.telen.easylineup.domain.model.PlayerFieldPosition
import com.telen.easylineup.domain.model.PlayerWithPosition
import com.telen.easylineup.domain.model.PresetStrategies
import com.telen.easylineup.domain.model.Sex
import com.telen.easylineup.domain.model.SubstituteBattingSlots
import com.telen.easylineup.domain.model.TeamType
import com.telen.easylineup.domain.model.coordinateOf
import com.telen.easylineup.domain.model.isBattingSubstitute
import com.telen.easylineup.domain.model.isDefensePlayer
import com.telen.easylineup.domain.model.isDpDh
import com.telen.easylineup.domain.model.isFlex
import com.telen.easylineup.domain.model.supportsDesignatedPlayer
import com.telen.easylineup.domain.model.toPlayer
import com.telen.easylineup.domain.usecases.GetSubstituteBattingSlots
import com.telen.easylineup.domain.usecases.SortSubstitutesForDisplay
import com.telen.easylineup.utils.StringResourcesProviderImpl
import com.telen.easylineup.utils.getColor
import com.telen.easylineup.views.StateDefense
import kotlin.math.roundToInt

private const val ICON_SIZE_SCALE = 0.12f

/** The column's vertical padding, plus the field card's bottom padding and border. */
private val FIELD_VERTICAL_CHROME = 44.dp

/** The column's horizontal padding, plus the field card's border. */
private val FIELD_HORIZONTAL_CHROME = 34.dp

/** Smallest field the height cap may shrink it to; a shorter pane scrolls instead. */
private val MIN_FIELD_SIZE = 180.dp

/** The size of the field a pane [paneHeight] tall shows when it has the width for it. */
private fun fieldSizeFor(paneHeight: Dp): Dp =
    maxOf(paneHeight - FIELD_VERTICAL_CHROME, MIN_FIELD_SIZE)

/**
 * How wide a [DefenseScreen] [paneHeight] tall needs to be for its field to fill its height:
 * any wider, and the square field leaves empty bands on its sides.
 */
internal fun defensePaneWidth(paneHeight: Dp): Dp =
    fieldSizeFor(paneHeight) + FIELD_HORIZONTAL_CHROME

private val TRASH_COORDINATE = FieldPositionCoordinate(100f, 100f)
private val DH_ROW_MIN_HEIGHT = 64.dp

internal data class DefenseMarkerSpec(
    val position: FieldPosition,
    val state: StateDefense,
    val player: PlayerWithPosition?,
    val borderColor: Color,
    val label: String?
)

/**
 * Semantics test tags for [DefenseScreen] - a position marker shows only initials or a DP/FLEX
 * label (see [com.telen.easylineup.lineup.defense.DefenseMarker]), never a player's full name,
 * so there's no stable text to find a specific position's marker by.
 */
object DefenseTestTags {
    const val DH_TOGGLE = "defense_dh_toggle"
    fun marker(positionId: Int): String = "defense_marker_$positionId"
}

/**
 * The Defense (field diagram) screen - single composable for both fixed/view and editable
 * modes, matching [com.telen.easylineup.lineup.attack.AttackScreen]'s "one screen, branch on
 * `editable`" shape. Unlike the rest of the Dugout Card redesign, this screen deliberately keeps
 * the legacy screen's own visual language (vector field, circular player markers) instead of the
 * mockup's flat redesign - this was an explicit ask, not an oversight.
 */
@Composable
fun DefenseScreen(
    strategy: DefenseStrategy,
    players: List<PlayerWithPosition>,
    lineupMode: Int,
    teamType: TeamType,
    extraHitters: Int,
    editable: Boolean,
    onPositionClicked: (FieldPosition) -> Unit,
    onPlayersSwitched: (PlayerWithPosition, PlayerWithPosition) -> Unit,
    onPlayerReassigned: (PlayerWithPosition, FieldPosition) -> Unit,
    onPlayerSentToTrash: (Player, FieldPosition) -> Unit,
    onSubstituteLongClicked: (Player) -> Unit,
    onAddSubstitute: () -> Unit,
    onLineupModeChanged: (Boolean) -> Unit,
    isLoading: Boolean = false,
    sideBySide: Boolean = false,
    sortSubstitutesForDisplay: SortSubstitutesForDisplay = SortSubstitutesForDisplay()
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val horizontalPadding = 16.dp
        // As wide as the pane, but never taller than it: in landscape, where the lineup shows
        // defense and offense side by side, a field sized on the width alone ran off the bottom
        // of a short screen. The floor keeps the markers tappable; below it, the column scrolls.
        val fieldSize = minOf(maxWidth - FIELD_HORIZONTAL_CHROME, fieldSizeFor(maxHeight))
        val iconSize = fieldSize * ICON_SIZE_SCALE

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = horizontalPadding, vertical = 16.dp)
        ) {
            // Side by side, the lineup's header shows the one editing badge and the DP/DH toggle
            // sits above the batting order, so the field gets the pane's whole height.
            if (editable && !sideBySide) {
                ModeBadge(stringResource(R.string.defense_mode_badge_editing))
                Spacer(modifier = Modifier.height(12.dp))
                DhToggle(
                    strategy = strategy,
                    players = players,
                    teamType = teamType,
                    lineupMode = lineupMode,
                    onLineupModeChanged = onLineupModeChanged,
                    modifier = Modifier.padding(bottom = 12.dp),
                    enabled = !isLoading
                )
            }

            DugoutCard {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    DefenseField(
                        strategy = strategy,
                        players = players,
                        lineupMode = lineupMode,
                        teamType = teamType,
                        editable = editable,
                        fieldSize = fieldSize,
                        iconSize = iconSize,
                        onPositionClicked = onPositionClicked,
                        onPlayersSwitched = onPlayersSwitched,
                        onPlayerReassigned = onPlayerReassigned,
                        onPlayerSentToTrash = onPlayerSentToTrash
                    )
                }
            }

            if (editable && lineupMode == MODE_ENABLED) {
                Spacer(modifier = Modifier.height(12.dp))
                DpDhSlotRow(
                    players = players,
                    teamType = teamType,
                    onClick = { onPositionClicked(FieldPosition.DP_DH) }
                )
            }

            if (editable) {
                Spacer(modifier = Modifier.height(16.dp))
                SubstituteAddRow(
                    extraHitters = extraHitters,
                    players = players,
                    onClick = onAddSubstitute
                )
                val substitutes = sortSubstitutesForDisplay(players)
                if (substitutes.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    SubstitutesRow(
                        substitutes = substitutes,
                        iconSize = iconSize,
                        onSubstituteLongClicked = onSubstituteLongClicked
                    )
                }
            }
        }
    }
}

/**
 * The DP/DH (softball: DP/Flex) on-off row, with the confirmation turning it off asks for: in
 * the defense screen in portrait, above the batting order when the lineup shows both side by
 * side ([compact]: no explanation line under it then). Nothing where the strategy has no DP/DH
 * (Baseball 5): hidden, not just disabled. Not [enabled], the switch is greyed out.
 */
@Composable
fun DhToggle(
    strategy: DefenseStrategy,
    players: List<PlayerWithPosition>,
    teamType: TeamType,
    lineupMode: Int,
    onLineupModeChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    enabled: Boolean = true
) {
    if (!strategy.supportsDesignatedPlayer()) {
        return
    }
    var showDisableDhConfirm by rememberSaveable { mutableStateOf(false) }
    val dpPlayer = players.firstOrNull { it.isDpDh() }
    DhToggleRow(
        teamType = teamType,
        checked = lineupMode == MODE_ENABLED,
        onCheckedChange = { checked ->
            // Without a DP/DH yet, nobody leaves the batting order: nothing to warn about.
            if (checked || dpPlayer == null) {
                onLineupModeChanged(checked)
            } else {
                showDisableDhConfirm = true
            }
        },
        showDescription = !compact,
        enabled = enabled,
        modifier = modifier
    )

    if (showDisableDhConfirm && dpPlayer != null) {
        val isSoftball = teamType == TeamType.SOFTBALL
        ConfirmSheet(
            title = stringResource(
                if (isSoftball) {
                    R.string.defense_turn_off_dh_title_softball
                } else {
                    R.string.defense_turn_off_dh_title_baseball
                }
            ),
            message = turnOffDhMessage(
                dpName = dpPlayer.playerName,
                flexName = players.firstOrNull { it.isFlex() }?.playerName,
                isSoftball = isSoftball
            ),
            confirmLabel = stringResource(R.string.defense_turn_off_dh_confirm),
            cancelLabel = stringResource(
                if (isSoftball) R.string.defense_keep_dp_flex_on else R.string.defense_keep_dh_on
            ),
            onDismiss = { showDisableDhConfirm = false },
            onConfirm = {
                showDisableDhConfirm = false
                onLineupModeChanged(false)
            }
        )
    }
}

/**
 * Who goes to the bench when the DP/DH is turned off: both of them in softball; in baseball the
 * DH only, as the pitcher, if there is one, keeps pitching and bats again.
 */
@Composable
private fun turnOffDhMessage(dpName: String, flexName: String?, isSoftball: Boolean): String {
    val benched = stringResource(R.string.defense_turn_off_dh_benched, dpName)
    return when {
        flexName == null -> benched
        isSoftball -> stringResource(R.string.defense_turn_off_dh_message, dpName, flexName)
        else -> stringResource(
            R.string.defense_turn_off_dh_pitcher_stays,
            flexName,
            dpName
        ) + "\n" + benched
    }
}

@Composable
private fun DhToggleRow(
    teamType: TeamType,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    showDescription: Boolean = true,
    enabled: Boolean = true
) {
    val isSoftball = teamType == TeamType.SOFTBALL
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = DH_ROW_MIN_HEIGHT)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(
                1.dp,
                MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                RoundedCornerShape(10.dp)
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        // A real gap between the explanation and the switch: with SpaceBetween alone the
        // wrapped text ran right up against the switch on small screens.
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(
                    if (isSoftball) R.string.action_add_dp_flex else R.string.action_add_dh
                ),
                style = MaterialTheme.typography.rowTitle,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (showDescription) {
                Text(
                    text = stringResource(
                        if (isSoftball) {
                            R.string.defense_dh_toggle_sub_softball
                        } else {
                            R.string.defense_dh_toggle_sub_baseball
                        }
                    ),
                    style = MaterialTheme.typography.rowSubtitle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            modifier = Modifier.testTag(DefenseTestTags.DH_TOGGLE)
        )
    }
}

@Composable
private fun DpDhSlotRow(
    players: List<PlayerWithPosition>,
    teamType: TeamType,
    onClick: () -> Unit
) {
    val dpPlayer = players.firstOrNull { it.isDpDh() }
    val flexPlayer = players.firstOrNull { it.isFlex() }
    val isSoftball = teamType == TeamType.SOFTBALL
    val badgeLabel = stringResource(
        if (isSoftball) R.string.field_position_dp else R.string.field_position_dh
    )
    val gold = if (isSystemInDarkTheme()) Color(0xFFE8B93F) else Color(0xFFB7860B)
    val context = LocalContext.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = DH_ROW_MIN_HEIGHT)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.5.dp, gold, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(gold.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = badgeLabel,
                color = gold,
                style = MaterialTheme.typography.chipLabel
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            if (dpPlayer != null) {
                Text(
                    text = dpPlayer.playerName,
                    style = MaterialTheme.typography.rowTitle,
                    color = MaterialTheme.colorScheme.onBackground
                )
                val flexPosition = flexPlayer?.let {
                    FieldPosition.getFieldPositionById(it.position)
                }
                val flexPositionShort = flexPosition?.let {
                    StringResourcesProviderImpl(context)
                        .positionShortNames(teamType.id)
                        .getOrNull(it.ordinal)
                }
                if (flexPlayer != null && flexPositionShort != null) {
                    Text(
                        text = stringResource(
                            R.string.defense_dh_slot_batting_format,
                            flexPlayer.playerName,
                            flexPositionShort,
                            dpPlayer.order
                        ),
                        style = MaterialTheme.typography.rowSubtitle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
            } else {
                Text(
                    text = badgeLabel,
                    style = MaterialTheme.typography.rowTitle,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = stringResource(R.string.defense_dh_slot_unassigned),
                    style = MaterialTheme.typography.rowSubtitle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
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
}

@Composable
private fun SubstituteAddRow(
    extraHitters: Int,
    players: List<PlayerWithPosition>,
    onClick: () -> Unit,
    getSubstituteBattingSlots: GetSubstituteBattingSlots = GetSubstituteBattingSlots()
) {
    val hint = when (val slots = getSubstituteBattingSlots(players, extraHitters)) {
        SubstituteBattingSlots.Unlimited ->
            stringResource(R.string.defense_substitute_slots_unlimited)

        is SubstituteBattingSlots.Limited ->
            stringResource(R.string.defense_substitute_slots_free, slots.remaining, slots.total)
    }
    // Side by side, the slots hint takes what the button leaves: in a narrow pane (a small
    // screen in landscape, where the field takes half the width) that was a column a few
    // letters wide, breaking words in the middle. There it goes under the button instead.
    BoxWithConstraints(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        if (maxWidth < SUBSTITUTE_ROW_MIN_WIDTH) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SubstituteAddButton()
                SubstituteSlotsHint(hint, TextAlign.Start)
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                // Same as the DP toggle: keep the slots hint off the button's label.
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                SubstituteAddButton()
                SubstituteSlotsHint(hint, TextAlign.End, Modifier.weight(1f))
            }
        }
    }
}

private val SUBSTITUTE_ROW_MIN_WIDTH = 320.dp

@Composable
private fun SubstituteAddButton() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_add_white_24dp),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = stringResource(R.string.defense_add_substitute_content_description),
            style = MaterialTheme.typography.buttonLabel,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun SubstituteSlotsHint(
    hint: String,
    textAlign: TextAlign,
    modifier: Modifier = Modifier
) {
    Text(
        text = hint,
        style = MaterialTheme.typography.footnote,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
        textAlign = textAlign,
        modifier = modifier
    )
}

@Composable
private fun DefenseField(
    strategy: DefenseStrategy,
    players: List<PlayerWithPosition>,
    lineupMode: Int,
    teamType: TeamType,
    editable: Boolean,
    fieldSize: Dp,
    iconSize: Dp,
    onPositionClicked: (FieldPosition) -> Unit,
    onPlayersSwitched: (PlayerWithPosition, PlayerWithPosition) -> Unit,
    onPlayerReassigned: (PlayerWithPosition, FieldPosition) -> Unit,
    onPlayerSentToTrash: (Player, FieldPosition) -> Unit
) {
    val fieldRes = if (strategy.matchType == MatchType.BASEBALL_5) {
        R.drawable.baseball5_field
    } else {
        R.drawable.baseball_field
    }
    val dpDhLabel = stringResource(
        if (teamType == TeamType.SOFTBALL) {
            R.string.field_position_dp
        } else {
            R.string.field_position_dh
        }
    )
    val markerSpecs = remember(strategy, players, lineupMode, editable, dpDhLabel) {
        buildMarkerSpecs(strategy, players, lineupMode, editable, dpDhLabel)
    }
    val currentMarkerSpecs by rememberUpdatedState(markerSpecs)

    var draggedPosition by remember { mutableStateOf<FieldPosition?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    var isOverTrash by remember { mutableStateOf(false) }

    val density = LocalDensity.current
    val containerSizePx = with(density) { fieldSize.toPx() }
    val iconSizePx = with(density) { iconSize.toPx() }

    val targets = remember(markerSpecs, containerSizePx, iconSizePx) {
        markerSpecs.map {
            it.position to percentToPx(
                strategy.coordinateOf(it.position),
                containerSizePx,
                iconSizePx
            )
        }
    }
    val trashCenter = remember(containerSizePx, iconSizePx) {
        percentToPx(TRASH_COORDINATE, containerSizePx, iconSizePx)
    }

    Box(modifier = Modifier.size(fieldSize)) {
        Image(
            painter = painterResource(fieldRes),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )

        markerSpecs.forEach { spec ->
            val center = targets.first { it.first == spec.position }.second
            val isDragged = draggedPosition == spec.position

            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (center.x - iconSizePx / 2).roundToInt(),
                            (center.y - iconSizePx / 2).roundToInt()
                        )
                    }
                    .size(iconSize)
                    .zIndex(if (isDragged) 10f else 1f)
                    .graphicsLayer {
                        if (isDragged) {
                            translationX = dragOffset.x
                            translationY = dragOffset.y
                        }
                    }
                    .then(
                        if (editable && spec.state == StateDefense.PLAYER) {
                            Modifier.pointerInput(spec.position, spec.player?.playerId) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = {
                                        draggedPosition = spec.position
                                        dragOffset = Offset.Zero
                                        isOverTrash = false
                                    },
                                    onDrag = { change, amount ->
                                        change.consume()
                                        dragOffset += amount
                                        val point = center + dragOffset
                                        isOverTrash =
                                            (point - trashCenter).getDistance() < iconSizePx
                                    },
                                    onDragEnd = {
                                        resolveDrop(
                                            source = spec,
                                            dropPoint = center + dragOffset,
                                            targets = targets,
                                            trashCenter = trashCenter,
                                            hitRadius = iconSizePx,
                                            currentSpecs = currentMarkerSpecs,
                                            onPlayersSwitched = onPlayersSwitched,
                                            onPlayerReassigned = onPlayerReassigned,
                                            onPlayerSentToTrash = onPlayerSentToTrash
                                        )
                                        draggedPosition = null
                                        dragOffset = Offset.Zero
                                        isOverTrash = false
                                    },
                                    onDragCancel = {
                                        draggedPosition = null
                                        dragOffset = Offset.Zero
                                        isOverTrash = false
                                    }
                                )
                            }
                        } else {
                            Modifier
                        }
                    )
            ) {
                DefenseMarker(
                    state = spec.state,
                    imageUri = spec.player?.image?.let(Uri::parse),
                    fallbackName = spec.player?.playerName.orEmpty(),
                    size = iconSize,
                    borderColor = spec.borderColor,
                    label = spec.label,
                    onClick = if (editable) {
                        { onPositionClicked(spec.position) }
                    } else {
                        {}
                    },
                    modifier = Modifier.testTag(DefenseTestTags.marker(spec.position.id))
                )
                if (spec.state == StateDefense.PLAYER && spec.player != null) {
                    val context = LocalContext.current
                    val dotSize = iconSize / 3
                    SexIndicatorDot(
                        color = Color(Sex.getById(spec.player.playerSex).getColor(context)),
                        dotSize = dotSize,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = dotSize / 2, y = -(dotSize / 2))
                    )
                }
            }
        }

        if (editable) {
            DefenseTrashButton(
                size = iconSize,
                isDragTarget = isOverTrash,
                modifier = Modifier.offset {
                    IntOffset(
                        (trashCenter.x - iconSizePx / 2).roundToInt(),
                        (trashCenter.y - iconSizePx / 2).roundToInt()
                    )
                }
            )
        }
    }
}

@Composable
private fun SubstitutesRow(
    substitutes: List<PlayerWithPosition>,
    iconSize: Dp,
    onSubstituteLongClicked: (Player) -> Unit
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        substitutes.forEach { substitute ->
            Box(
                // combinedClickable's long-press has normal touch-slop tolerance (unlike
                // detectDragGesturesAfterLongPress, which cancels on any finger drift since
                // it's built to recognize a drag starting, not just a hold). DefenseMarker's
                // own clickable is disabled here so it doesn't consume the down event first.
                modifier = Modifier.combinedClickable(
                    onClick = {},
                    onLongClick = { onSubstituteLongClicked(substitute.toPlayer()) }
                )
            ) {
                // Same orange/gray coding as the "Will bat"/"Bench only" pill in the add-
                // substitute sheet, but reflecting this substitute's actual current state
                // rather than a prediction.
                val isBatting = substitute.isBattingSubstitute()
                DefenseMarker(
                    state = StateDefense.PLAYER,
                    imageUri = substitute.image?.let(Uri::parse),
                    fallbackName = substitute.playerName,
                    size = iconSize,
                    borderColor = if (isBatting) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    label = null,
                    onClick = {},
                    enableClick = false
                )
            }
        }
    }
}

private fun buildMarkerSpecs(
    strategy: DefenseStrategy,
    players: List<PlayerWithPosition>,
    lineupMode: Int,
    editable: Boolean,
    dpDhLabel: String
): List<DefenseMarkerSpec> {
    return strategy.positions.map { position ->
        if (position == FieldPosition.DP_DH) {
            val dpPlayer = players.firstOrNull { it.isDpDh() }
            when {
                lineupMode == MODE_DISABLED ->
                    DefenseMarkerSpec(position, StateDefense.NONE, null, Color.Black, null)

                dpPlayer != null ->
                    DefenseMarkerSpec(position, StateDefense.PLAYER, dpPlayer, Color.Red, null)

                editable ->
                    DefenseMarkerSpec(position, StateDefense.DP_DH, null, Color.Black, dpDhLabel)

                else ->
                    DefenseMarkerSpec(position, StateDefense.EMPTY, null, Color.Black, null)
            }
        } else {
            val player = players.firstOrNull {
                it.isDefensePlayer() && FieldPosition.getFieldPositionById(it.position) == position
            }
            when {
                player != null -> {
                    val needsRedBorder = lineupMode == MODE_ENABLED && player.isFlex()
                    DefenseMarkerSpec(
                        position,
                        StateDefense.PLAYER,
                        player,
                        if (needsRedBorder) Color.Red else Color.Black,
                        null
                    )
                }

                editable ->
                    DefenseMarkerSpec(position, StateDefense.ADD_PLAYER, null, Color.Black, null)

                else ->
                    DefenseMarkerSpec(position, StateDefense.EMPTY, null, Color.Black, null)
            }
        }
    }
}

private fun percentToPx(
    coordinate: FieldPositionCoordinate,
    containerSizePx: Float,
    iconSizePx: Float
): Offset {
    var x = coordinate.x * containerSizePx / 100f
    var y = coordinate.y * containerSizePx / 100f

    if (x + iconSizePx / 2 > containerSizePx) x = containerSizePx - iconSizePx / 2
    if (x - iconSizePx / 2 < 0) x = iconSizePx / 2
    if (y - iconSizePx / 2 < 0) y = iconSizePx / 2
    if (y + iconSizePx / 2 > containerSizePx) y = containerSizePx - iconSizePx / 2

    return Offset(x, y)
}

private fun resolveDrop(
    source: DefenseMarkerSpec,
    dropPoint: Offset,
    targets: List<Pair<FieldPosition, Offset>>,
    trashCenter: Offset,
    hitRadius: Float,
    currentSpecs: List<DefenseMarkerSpec>,
    onPlayersSwitched: (PlayerWithPosition, PlayerWithPosition) -> Unit,
    onPlayerReassigned: (PlayerWithPosition, FieldPosition) -> Unit,
    onPlayerSentToTrash: (Player, FieldPosition) -> Unit
) {
    val sourcePlayer = source.player ?: return
    val trashDistance = (dropPoint - trashCenter).getDistance()
    val nearestTarget = targets.minByOrNull { (_, center) ->
        (dropPoint - center).getDistance()
    } ?: return
    val nearestTargetDistance = (dropPoint - nearestTarget.second).getDistance()

    if (trashDistance > hitRadius && nearestTargetDistance > hitRadius) {
        return
    }

    if (trashDistance <= nearestTargetDistance) {
        onPlayerSentToTrash(sourcePlayer.toPlayer(), source.position)
        return
    }

    if (nearestTarget.first == source.position) {
        return
    }

    val targetPlayer = currentSpecs.firstOrNull { it.position == nearestTarget.first }?.player
    if (targetPlayer != null && targetPlayer.playerId != sourcePlayer.playerId) {
        onPlayersSwitched(sourcePlayer, targetPlayer)
    } else {
        onPlayerReassigned(sourcePlayer, nearestTarget.first)
    }
}

@DugoutPreviews
@Composable
private fun DefenseScreenEditablePreview() {
    DugoutTheme {
        DefenseScreen(
            strategy = PresetStrategies.CLASSIC,
            players = emptyList(),
            lineupMode = MODE_ENABLED,
            teamType = TeamType.BASEBALL,
            extraHitters = 1,
            editable = true,
            onPositionClicked = {},
            onPlayersSwitched = { _, _ -> },
            onPlayerReassigned = { _, _ -> },
            onPlayerSentToTrash = { _, _ -> },
            onSubstituteLongClicked = {},
            onAddSubstitute = {},
            onLineupModeChanged = {}
        )
    }
}

@DugoutPreviews
@Composable
private fun DefenseScreenFixedPreview() {
    DugoutTheme {
        DefenseScreen(
            strategy = PresetStrategies.CLASSIC,
            players = emptyList(),
            lineupMode = MODE_ENABLED,
            teamType = TeamType.BASEBALL,
            extraHitters = 1,
            editable = false,
            onPositionClicked = {},
            onPlayersSwitched = { _, _ -> },
            onPlayerReassigned = { _, _ -> },
            onPlayerSentToTrash = { _, _ -> },
            onSubstituteLongClicked = {},
            onAddSubstitute = {},
            onLineupModeChanged = {}
        )
    }
}

private fun previewPlayer(
    id: Long,
    name: String,
    position: FieldPosition,
    order: Int,
    flags: Int = PlayerFieldPosition.FLAG_NONE
) = PlayerWithPosition(
    playerName = name,
    playerSex = 0,
    shirtNumber = id.toInt() + 6,
    licenseNumber = "$id",
    teamId = 1L,
    image = null,
    position = position.id,
    flags = flags,
    order = order,
    fieldPositionId = id,
    playerId = id,
    lineupId = 1L,
    playerPositions = position.mask
)

private val DefensePreviewPlayers = listOf(
    previewPlayer(1L, "Mia Chen", FieldPosition.PITCHER, 9, PlayerFieldPosition.FLAG_FLEX),
    previewPlayer(2L, "Jordan Lee", FieldPosition.SHORT_STOP, 2),
    previewPlayer(3L, "Sam Rivera", FieldPosition.DP_DH, 3),
    previewPlayer(4L, "Alex Kim", FieldPosition.SUBSTITUTE, 10),
    previewPlayer(5L, "Noa Martin", FieldPosition.SUBSTITUTE, 0)
)

@DugoutPreviews
@Composable
private fun TurnOffDhMessagePreview() {
    DugoutTheme {
        Text(
            text = turnOffDhMessage("Sam Rivera", "Mia Chen", isSoftball = false),
            style = MaterialTheme.typography.message
        )
    }
}

@DugoutPreviews
@Composable
private fun DhToggleRowPreview() {
    DugoutTheme {
        DhToggleRow(teamType = TeamType.BASEBALL, checked = true, onCheckedChange = {})
    }
}

@DugoutPreviews
@Composable
private fun DhToggleRowDisabledPreview() {
    DugoutTheme {
        DhToggleRow(
            teamType = TeamType.BASEBALL,
            checked = false,
            onCheckedChange = {},
            enabled = false
        )
    }
}

@DugoutPreviews
@Composable
private fun DhToggleCompactPreview() {
    DugoutTheme {
        DhToggle(
            strategy = PresetStrategies.CLASSIC,
            players = DefensePreviewPlayers,
            teamType = TeamType.SOFTBALL,
            lineupMode = MODE_ENABLED,
            onLineupModeChanged = {},
            compact = true
        )
    }
}

@DugoutPreviews
@Composable
private fun DpDhSlotRowAssignedPreview() {
    DugoutTheme {
        DpDhSlotRow(
            players = DefensePreviewPlayers,
            teamType = TeamType.SOFTBALL,
            onClick = {}
        )
    }
}

@DugoutPreviews
@Composable
private fun DpDhSlotRowUnassignedPreview() {
    DugoutTheme {
        DpDhSlotRow(players = emptyList(), teamType = TeamType.BASEBALL, onClick = {})
    }
}

@DugoutPreviews
@Composable
private fun SubstituteAddRowPreview() {
    DugoutTheme {
        SubstituteAddRow(extraHitters = 2, players = DefensePreviewPlayers, onClick = {})
    }
}

@DugoutPreviews
@Composable
private fun SubstituteAddRowNarrowPreview() {
    DugoutTheme {
        // The field's half of a small screen in landscape.
        Box(modifier = Modifier.width(260.dp)) {
            SubstituteAddRow(extraHitters = 2, players = DefensePreviewPlayers, onClick = {})
        }
    }
}

@DugoutPreviews
@Composable
private fun SubstituteAddButtonPreview() {
    DugoutTheme {
        SubstituteAddButton()
    }
}

@DugoutPreviews
@Composable
private fun SubstituteSlotsHintPreview() {
    DugoutTheme {
        SubstituteSlotsHint("Free extra hitter slots: 1 of 2", TextAlign.Start)
    }
}

@DugoutPreviews
@Composable
private fun DefenseFieldPreview() {
    DugoutTheme {
        DefenseField(
            strategy = PresetStrategies.CLASSIC,
            players = DefensePreviewPlayers,
            lineupMode = MODE_ENABLED,
            teamType = TeamType.BASEBALL,
            editable = true,
            fieldSize = 320.dp,
            iconSize = 40.dp,
            onPositionClicked = {},
            onPlayersSwitched = { _, _ -> },
            onPlayerReassigned = { _, _ -> },
            onPlayerSentToTrash = { _, _ -> }
        )
    }
}

@DugoutPreviews
@Composable
private fun SubstitutesRowPreview() {
    DugoutTheme {
        SubstitutesRow(
            substitutes = DefensePreviewPlayers.filter {
                it.position == FieldPosition.SUBSTITUTE.id
            },
            iconSize = 40.dp,
            onSubstituteLongClicked = {}
        )
    }
}
