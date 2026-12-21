/*
    Copyright (c) Karim Yarboua. 2010-2026
*/

package com.telen.easylineup.lineup.attack

import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import com.telen.easylineup.domain.model.BatterState
import com.telen.easylineup.domain.usecases.SwapBattersOrder
import kotlin.math.abs
import kotlin.math.sign
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * A batter dragged up or down the batting order: which one, how far its row is drawn from its
 * place in the list, and the batters' order as it changes under it. The row stays under the
 * finger: each time it passes the middle of its neighbor the two swap, and against the top or
 * the bottom of the list, the list scrolls.
 *
 * Every batter's key in [listState]'s list is its player id.
 */
@Stable
internal class BattingOrderDragState(
    initialBatters: List<BatterState>,
    private val listState: LazyListState,
    private val rowSpacingPx: Float,
    private val maxScrollPxPerSecond: Float,
    private val swapBattersOrder: SwapBattersOrder
) {
    var batters by mutableStateOf(initialBatters)
        private set

    var draggedId by mutableStateOf<Long?>(null)
        private set

    /** How far from its place in the list the dragged row is drawn. */
    var offsetPx by mutableFloatStateOf(0f)
        private set

    /**
     * Where the dragged row is drawn: under the finger, but never outside the list, where the
     * buttons around it would cover it.
     */
    val drawnOffsetPx: Float
        get() {
            val row = rowOf(draggedId) ?: return offsetPx
            val layout = listState.layoutInfo
            val highest = (layout.viewportStartOffset - row.offset).toFloat()
            val lowest = (layout.viewportEndOffset - row.offset - row.size).toFloat()
            return if (highest <= lowest) offsetPx.coerceIn(highest, lowest) else offsetPx
        }

    /** The list's layout the last swap was decided on: the next one waits for a new one. */
    private var swappedOn: LazyListLayoutInfo? = null

    /** How far the finger went, up or down, since the drag started. */
    private var travelPx by mutableFloatStateOf(0f)

    /** Whether the dragged row is held at an edge that still hides batters. */
    private val isAgainstEdge by derivedStateOf { edgeOverflowPx() != 0f }

    /** Takes the batters from outside, unless one is being dragged. */
    fun sync(newBatters: List<BatterState>) {
        if (draggedId == null) {
            batters = newBatters
        }
    }

    fun start(batter: BatterState) {
        if (batter.canMove) {
            draggedId = batter.playerId
            offsetPx = 0f
            travelPx = 0f
        }
    }

    fun dragBy(deltaPx: Float, onReorder: (List<BatterState>) -> Unit) {
        if (draggedId == null) {
            return
        }
        travelPx += deltaPx
        offsetPx += deltaPx
        swapPassedNeighbors(onReorder)
    }

    fun end() {
        draggedId = null
        offsetPx = 0f
        travelPx = 0f
        swappedOn = null
    }

    /**
     * For the whole drag: goes on swapping as the list lays its rows out anew, and scrolls it
     * whenever the dragged row is held against an edge. Never returns.
     */
    suspend fun followLayout(onReorder: (List<BatterState>) -> Unit) = coroutineScope {
        launch {
            snapshotFlow { listState.layoutInfo }.collect { swapPassedNeighbors(onReorder) }
        }
        while (true) {
            snapshotFlow { isAgainstEdge }.first { it }
            scrollWhileAgainstEdge(onReorder)
        }
    }

    private suspend fun scrollWhileAgainstEdge(onReorder: (List<BatterState>) -> Unit) {
        var lastFrame = withFrameNanos { it }
        while (isAgainstEdge) {
            val frame = withFrameNanos { it }
            val seconds = ((frame - lastFrame) / NANOS_PER_SECOND).coerceAtMost(MAX_FRAME_SECONDS)
            lastFrame = frame
            val row = rowOf(draggedId) ?: return
            // The further into the strip along the edge, the faster, up to a whole row.
            val speed = (edgeOverflowPx() / row.size).coerceIn(-1f, 1f) * maxScrollPxPerSecond
            // The list moves under the finger, which holds the row where it is on screen. Not
            // through scroll(): keeping the list still during a swap cancels any running one.
            offsetPx += listState.dispatchRawDelta(speed * seconds)
            swapPassedNeighbors(onReorder)
        }
    }

    /**
     * Swaps the dragged batter with the neighbor whose middle it passed. One swap per layout of
     * the list: the next one needs to know where the rows are now.
     */
    private fun swapPassedNeighbors(onReorder: (List<BatterState>) -> Unit) {
        if (listState.layoutInfo === swappedOn) {
            return
        }
        val index = batters.indexOfFirst { it.playerId == draggedId }
        val direction = sign(offsetPx).toInt()
        val neighbor = movableNeighbor(index, direction) ?: return
        val distance = (rowOf(neighbor.playerId) ?: return).size + rowSpacingPx
        if (abs(offsetPx) <= distance / 2) {
            return
        }
        // The list otherwise stays on its first visible row, following it if it's moved.
        listState.requestScrollToItem(
            listState.firstVisibleItemIndex,
            listState.firstVisibleItemScrollOffset
        )
        val (dragged, swapped) = swapBattersOrder(batters[index], neighbor)
        batters = batters.toMutableList().apply {
            this[index] = swapped
            this[index + direction] = dragged
        }
        offsetPx -= distance * direction
        swappedOn = listState.layoutInfo
        onReorder(listOf(dragged, swapped))
    }

    /**
     * How far the dragged row went into the strip along the bottom of the list, half a row
     * high, or along its top (negative): the list scrolls from there on.
     */
    private fun edgeOverflowPx(): Float {
        val row = rowOf(draggedId) ?: return 0f
        val index = batters.indexOfFirst { it.playerId == draggedId }
        val top = row.offset + offsetPx
        val strip = row.size / 2
        val below = top + row.size - (listState.layoutInfo.viewportEndOffset - strip)
        val above = top - (listState.layoutInfo.viewportStartOffset + strip)
        return when {
            travelPx > 0 && below > 0 && listState.canScrollForward &&
                movableNeighbor(index, 1) != null -> below
            travelPx < 0 && above < 0 && listState.canScrollBackward &&
                movableNeighbor(index, -1) != null -> above
            else -> 0f
        }
    }

    private fun movableNeighbor(index: Int, direction: Int): BatterState? =
        if (index < 0 || direction == 0) {
            null
        } else {
            batters.getOrNull(index + direction)?.takeIf { it.canMove }
        }

    private fun rowOf(playerId: Long?): LazyListItemInfo? =
        listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == playerId }

    private companion object {
        const val NANOS_PER_SECOND = 1_000_000_000f

        /** A slow frame must not make the list jump. */
        const val MAX_FRAME_SECONDS = 0.05f
    }
}
