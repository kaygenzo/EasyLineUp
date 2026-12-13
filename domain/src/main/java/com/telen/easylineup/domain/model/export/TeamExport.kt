/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.model.export

data class TeamExport(
    val id: String,
    val name: String,
    val image: String?,
    val type: Int,
    val main: Boolean,
    val createdAt: Long = 0L,
    val players: List<PlayerExport>,
    val tournaments: List<TournamentExport>,
    /** The team's own strategies, presets left out: see [StrategyExport]. */
    val strategies: List<StrategyExport> = emptyList()
)