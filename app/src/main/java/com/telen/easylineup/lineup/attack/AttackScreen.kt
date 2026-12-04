/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.lineup.attack

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.telen.easylineup.R
import com.telen.easylineup.compose.DugoutPreviews
import com.telen.easylineup.compose.DugoutTheme
import com.telen.easylineup.compose.ModeBadge
import com.telen.easylineup.compose.battingOrder
import com.telen.easylineup.compose.buttonLabel
import com.telen.easylineup.compose.dialogTitle
import com.telen.easylineup.compose.jerseyNumber
import com.telen.easylineup.compose.message
import com.telen.easylineup.compose.rowSubtitle
import com.telen.easylineup.compose.rowTitle
import com.telen.easylineup.domain.model.BatterState
import com.telen.easylineup.domain.model.FieldPosition
import com.telen.easylineup.domain.model.isExtraHitter
import com.telen.easylineup.domain.usecases.SwapBattersOrder
import com.telen.easylineup.utils.shirtNumberLabel

/**
 * The drag handle has no text or content description of its own to find it by; the list is
 * lazy, so a test scrolls it to reach a batter who isn't on screen yet.
 */
internal object AttackTestTags {
    const val BATTING_ORDER = "attack_batting_order"

    fun dragHandle(playerId: Long): String = "attack_drag_handle_$playerId"
}

/**
 * The batting-order list - one composable for both the fixed and the editable mode, branching
 * on `editable`: "not draggable" and "no handle drawn" are the same fact, not two independently
 * toggled ones.
 */
@Composable
fun AttackScreen(
    batters: List<BatterState>,
    editable: Boolean,
    onReorder: (List<BatterState>) -> Unit,
    sideBySide: Boolean = false,
    legendAvailable: Boolean = true,
    header: (@Composable RowScope.() -> Unit)? = null,
    swapBattersOrder: SwapBattersOrder = SwapBattersOrder()
) {
    var localBatters by remember { mutableStateOf(batters) }
    var draggedId by remember { mutableStateOf<Long?>(null) }
    var dragOffsetPx by remember { mutableFloatStateOf(0f) }
    var rowHeightPx by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(batters) {
        if (draggedId == null) {
            localBatters = batters
        }
    }

    var showLegend by rememberSaveable { mutableStateOf(false) }

    if (showLegend) {
        PositionLegendDialog(editable = editable, onDismiss = { showLegend = false })
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Side by side, the lineup's header shows the one editing badge, and the legend button
        // is left out: its row would take height from the batters for a hint. The row then only
        // holds [header] (the DP/DH toggle), and isn't there at all without one. Without a
        // legend to offer (Baseball5: no position under the names, no DP), a fixed list has no
        // row either.
        val showLegendButton = !sideBySide && legendAvailable
        if (header != null || showLegendButton || (!sideBySide && editable)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = 16.dp,
                        end = if (sideBySide) 16.dp else 4.dp,
                        top = 8.dp,
                        bottom = 4.dp
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                when {
                    header != null -> Row(modifier = Modifier.weight(1f)) { header() }
                    editable -> ModeBadge(stringResource(R.string.attack_editing_order_badge))
                    else -> Box {}
                }
                if (showLegendButton) {
                    IconButton(onClick = { showLegend = true }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_settings_info),
                            contentDescription = stringResource(
                                R.string.attack_legend_content_description
                            ),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag(AttackTestTags.BATTING_ORDER),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(localBatters, key = { batter -> batter.playerId }) { batter ->
                val isDragged = batter.playerId == draggedId
                BatterRow(
                    batter = batter,
                    editable = editable,
                    modifier = Modifier
                        .onGloballyPositioned { coordinates ->
                            if (rowHeightPx == 0f) {
                                rowHeightPx = coordinates.size.height.toFloat()
                            }
                        }
                        .zIndex(if (isDragged) 1f else 0f)
                        .graphicsLayer {
                            translationY = if (isDragged) dragOffsetPx else 0f
                        }
                        .then(if (isDragged) Modifier else Modifier.animateItem()),
                    onDragStart = {
                        if (batter.canMove) {
                            draggedId = batter.playerId
                            dragOffsetPx = 0f
                        }
                    },
                    onDrag = { delta ->
                        if (draggedId == null || rowHeightPx == 0f) return@BatterRow
                        dragOffsetPx += delta
                        while (true) {
                            val fromIndex =
                                localBatters.indexOfFirst { it.playerId == draggedId }
                            val direction = if (dragOffsetPx > 0) 1 else -1
                            val targetIndex = fromIndex + direction
                            if (fromIndex == -1 ||
                                targetIndex !in localBatters.indices ||
                                kotlin.math.abs(dragOffsetPx) < rowHeightPx
                            ) {
                                break
                            }
                            val fromBatter = localBatters[fromIndex]
                            val targetBatter = localBatters[targetIndex]
                            if (fromBatter.canMove && targetBatter.canMove) {
                                val (swappedFrom, swappedTarget) =
                                    swapBattersOrder(fromBatter, targetBatter)
                                localBatters = localBatters.toMutableList().apply {
                                    this[fromIndex] = swappedTarget
                                    this[targetIndex] = swappedFrom
                                }
                                onReorder(listOf(swappedFrom, swappedTarget))
                            }
                            dragOffsetPx -= rowHeightPx * direction
                        }
                    },
                    onDragEnd = {
                        draggedId = null
                        dragOffsetPx = 0f
                    }
                )
            }
        }
    }
}

@Composable
private fun PositionLegendDialog(editable: Boolean, onDismiss: () -> Unit) {
    // The edit-mode paragraph comes after the others, separated the same way.
    val body = listOfNotNull(
        stringResource(R.string.attack_legend_body),
        stringResource(R.string.attack_legend_body_editable_suffix).takeIf { editable }
    ).joinToString("\n\n")
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    stringResource(android.R.string.ok),
                    style = MaterialTheme.typography.buttonLabel
                )
            }
        },
        title = {
            Text(
                stringResource(R.string.attack_legend_title),
                style = MaterialTheme.typography.dialogTitle
            )
        },
        // Several paragraphs: on a small screen, in landscape, they scroll inside the dialog.
        text = {
            Text(
                body,
                style = MaterialTheme.typography.message,
                modifier = Modifier.verticalScroll(rememberScrollState())
            )
        }
    )
}

@Composable
private fun BatterRow(
    batter: BatterState,
    editable: Boolean,
    modifier: Modifier = Modifier,
    onDragStart: () -> Unit,
    onDrag: (Float) -> Unit,
    onDragEnd: () -> Unit
) {
    val isExtraHitter = batter.isExtraHitter()
    val positionNumber = batter.playerPosition.position.takeIf { batter.canShowPosition }
    val positionDesc = if (batter.canShowPosition || batter.canShowDescription) {
        batter.playerPositionDesc.takeIf { it.isNotBlank() }
    } else {
        null
    }
    val positionText = when {
        positionNumber != null && positionDesc != null -> "$positionNumber · $positionDesc"
        positionNumber != null -> positionNumber.toString()
        else -> positionDesc
    }
    val subtitle = listOfNotNull(
        positionText,
        stringResource(R.string.attack_extra_hitter_suffix).takeIf { isExtraHitter }
    ).joinToString(" · ").takeIf { it.isNotBlank() }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(11.dp))
            .background(
                if (batter.applyBackground) {
                    MaterialTheme.colorScheme.tertiaryContainer
                } else {
                    MaterialTheme.colorScheme.surface
                }
            )
            .border(
                1.dp,
                MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                RoundedCornerShape(11.dp)
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (editable) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .then(
                        if (batter.canMove) {
                            Modifier
                                .testTag(AttackTestTags.dragHandle(batter.playerId))
                                .pointerInput(batter.playerId) {
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = { onDragStart() },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            onDrag(dragAmount.y)
                                        },
                                        onDragEnd = { onDragEnd() },
                                        onDragCancel = { onDragEnd() }
                                    )
                                }
                        } else {
                            Modifier
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (batter.canMove) {
                    Icon(
                        painter = painterResource(R.drawable.ic_drag_handle_grip_24dp),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
            }
        }

        if (batter.canShowOrder) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = batter.playerOrder.toString(),
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.battingOrder
                )
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = batter.playerName,
                color = MaterialTheme.colorScheme.onBackground,
                style = MaterialTheme.typography.rowTitle
            )
            subtitle?.let {
                Text(
                    text = it,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                    style = MaterialTheme.typography.rowSubtitle
                )
            }
        }

        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .border(
                    2.dp,
                    MaterialTheme.colorScheme.outline,
                    RoundedCornerShape(10.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = shirtNumberLabel(batter.playerNumber),
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.jerseyNumber
            )
        }
    }
}

private val AttackScreenPreviewBatters = listOf(
    BatterState(
        playerId = 1L,
        playerFlag = 0,
        playerOrder = 1,
        playerName = "Mia Chen",
        playerNumber = "7",
        playerPosition = FieldPosition.PITCHER,
        playerPositionDesc = "Pitcher",
        canShowPosition = true,
        canMove = true,
        canShowDescription = true,
        canShowOrder = true,
        applyBackground = false,
        isEditable = true
    ),
    BatterState(
        playerId = 2L,
        playerFlag = 0,
        playerOrder = 2,
        playerName = "Jordan Lee",
        playerNumber = "12",
        playerPosition = FieldPosition.SHORT_STOP,
        playerPositionDesc = "Shortstop",
        canShowPosition = true,
        canMove = true,
        canShowDescription = true,
        canShowOrder = true,
        applyBackground = false,
        isEditable = true
    ),
    BatterState(
        playerId = 3L,
        playerFlag = 0,
        playerOrder = 10,
        playerName = "Ava Brooks",
        playerNumber = "23",
        playerPosition = FieldPosition.SUBSTITUTE,
        playerPositionDesc = "",
        canShowPosition = false,
        canMove = false,
        canShowDescription = false,
        canShowOrder = true,
        applyBackground = true,
        isEditable = true
    )
)

@DugoutPreviews
@Composable
private fun AttackScreenPreview() {
    DugoutTheme {
        AttackScreen(
            batters = AttackScreenPreviewBatters,
            editable = true,
            onReorder = {}
        )
    }
}

@DugoutPreviews
@Composable
private fun PositionLegendDialogPreview() {
    DugoutTheme {
        PositionLegendDialog(editable = true, onDismiss = {})
    }
}

@DugoutPreviews
@Composable
private fun BatterRowPreview() {
    DugoutTheme {
        BatterRow(
            batter = BatterState(
                playerId = 1L,
                playerFlag = 0,
                playerOrder = 3,
                playerName = "Mia Chen",
                playerNumber = "7",
                playerPosition = FieldPosition.SHORT_STOP,
                playerPositionDesc = "Shortstop",
                canShowPosition = true,
                canMove = true,
                canShowDescription = true,
                canShowOrder = true,
                applyBackground = false,
                isEditable = true
            ),
            editable = true,
            onDragStart = {},
            onDrag = {},
            onDragEnd = {}
        )
    }
}
