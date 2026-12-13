/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.model.export

import com.telen.easylineup.domain.model.PresetStrategies

data class LineupExport(
    val id: String,
    val name: String,
    val eventTime: Long,
    val createdAt: Long,
    val editedAt: Long,
    val mode: Int,
    /** The strategy as an older version of the app reads it: see [PresetStrategies.toLegacy]. */
    val strategy: Int,
    /** The strategy's hash; null in a file from before strategies were split from match types. */
    val strategyHash: String? = null,
    val extraHitters: Int,
    val roster: List<String>?,
    val playerPositions: List<PlayerPositionExport>,
    val playerNumberOverlays: List<PlayerNumberOverlayExport>
)
