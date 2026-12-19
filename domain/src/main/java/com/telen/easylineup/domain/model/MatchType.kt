/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.model

/**
 * The kind of game a lineup is made for: it decides how many players defend and on which field.
 * Independent of the team's type - a lineup keeps its match type when its team's type changes -
 * since baseball and softball share the same fields and positions; only the label of the
 * designated player (DP/DH or DP/Flex) follows the team's type.
 *
 * @property id the value stored in the `strategies` table, never to be renumbered
 */
enum class MatchType(val id: Int) {
    /** Fastpitch: 9 players on defense. */
    CLASSIC(0),

    /** 10 players on defense, 4 of them in the outfield. */
    SLOWPITCH(1),

    /** 5 players on defense, on a Baseball5 field. */
    BASEBALL_5(2),
    ;

    companion object {
        fun getById(id: Int): MatchType = entries.firstOrNull { it.id == id } ?: CLASSIC
    }
}

/** The match types a lineup of a team of this type can be made for, the default one first. */
fun TeamType.matchTypes(): List<MatchType> = when (this) {
    TeamType.BASEBALL_5 -> listOf(MatchType.BASEBALL_5)
    else -> listOf(MatchType.CLASSIC, MatchType.SLOWPITCH)
}

/**
 * Whether this type of team's statistics count some positions together (see
 * [statisticsPosition]): only where slowpitch, with its own outfield, can be played.
 */
val TeamType.groupsStatisticsPositions: Boolean
    get() = MatchType.SLOWPITCH in matchTypes()

/** The match type a new lineup of a team of this type starts with. */
val TeamType.defaultMatchType: MatchType
    get() = matchTypes().first()
