/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.model

import com.telen.easylineup.domain.model.export.StrategyExport
import com.telen.easylineup.domain.model.export.StrategyPositionExport

/**
 * The key of a strategy shipped with the app: translated when shown, never stored as text.
 *
 * @property key the value stored in the `strategies` table, never to be renamed
 */
enum class PresetStrategy(val key: String) {
    CLASSIC("classic"),
    FIVE_MAN("five_man"),
    ;

    companion object {
        fun getByKey(key: String?): PresetStrategy? = entries.firstOrNull { it.key == key }
    }
}

/**
 * One position a strategy defends, and where it is drawn on the field.
 *
 * @property position
 * @property coordinate in percent of the field's width and height
 */
data class StrategyPosition(
    val position: FieldPosition,
    val coordinate: FieldPositionCoordinate
)

/**
 * How a lineup defends: which positions, and where each one stands. Either a preset shipped
 * with the app ([preset] set, shared by every team, never edited nor deleted by the user) or, in
 * a later version, a strategy a team creates ([name] and [teamId] set).
 *
 * @property id
 * @property hash identifies the strategy across devices, in exported files
 * @property matchType the only match type this strategy can be used for
 * @property preset
 * @property name
 * @property teamId null for a preset
 * @property archived a custom strategy still used by lineups is archived instead of deleted: it
 *   leaves the lists to pick from, but its lineups still show it
 * @property strategyPositions in display order
 */
data class DefenseStrategy(
    val id: Long,
    val hash: String,
    val matchType: MatchType,
    val preset: PresetStrategy?,
    val name: String? = null,
    val teamId: Long? = null,
    val archived: Boolean = false,
    val strategyPositions: List<StrategyPosition>
) {
    val isPreset: Boolean
        get() = preset != null

    val positions: List<FieldPosition>
        get() = strategyPositions.map { it.position }

    /** How many players bat before any extra hitter: one per defensive position. */
    val batterSize: Int
        get() = positions.count { it.isDefensePlayer() }
}

/**
 * Whether a lineup with this strategy can use a DP/DH (baseball) or DP/Flex (softball): only
 * strategies that have a DP_DH slot. Baseball 5 has none, so it never offers the toggle.
 */
fun DefenseStrategy.supportsDesignatedPlayer(): Boolean = FieldPosition.DP_DH in positions

fun DefenseStrategy.getDesignatedPlayerOrder(extraHitterSize: Int): Int {
    return batterSize + extraHitterSize + 1
}

/**
 * Where [position] is drawn on the field with this strategy. A substitute has no spot: it gets
 * the origin. Throws for a position this strategy doesn't defend.
 */
fun DefenseStrategy.coordinateOf(position: FieldPosition): FieldPositionCoordinate {
    if (position.isSubstitute()) {
        return FieldPositionCoordinate(0f, 0f)
    }
    return requireNotNull(strategyPositions.firstOrNull { it.position == position }) {
        "Not a valid position $position for strategy $hash"
    }.coordinate
}

/** Whether a lineup can be drawn with this strategy for a team of [teamType] and id [teamId]. */
fun DefenseStrategy.isUsableBy(teamType: TeamType, teamId: Long): Boolean {
    return matchType in teamType.matchTypes() && (isPreset || this.teamId == teamId)
}

/**
 * The strategy a lineup of a team of [teamType] and id [teamId] is drawn with: the first of
 * [candidates] the team can use, else the default one of its type. A file, an older database or
 * a team whose type changed can point a lineup at one the team can't use (a five-man defense
 * for a Baseball5 team), which would draw the wrong field and lose players from it.
 */
fun usableStrategyFor(
    teamType: TeamType,
    teamId: Long,
    vararg candidates: DefenseStrategy?
): DefenseStrategy {
    return candidates.firstOrNull { it?.isUsableBy(teamType, teamId) == true }
        ?: PresetStrategies.defaultFor(teamType.defaultMatchType)
}

/**
 * The strategies to pick from for a lineup of [matchType], archived ones left out: presets
 * first, in the order they were given, then the team's own by name, case and accents aside
 * (see [searchTextOrder]), so a long list reads alphabetically.
 */
fun List<DefenseStrategy>.availableFor(matchType: MatchType): List<DefenseStrategy> {
    val (presets, customs) = filter { it.matchType == matchType && !it.archived }
        .partition { it.isPreset }
    return presets + customs.sortedWith(compareBy(searchTextOrder) { it.name.orEmpty() })
}

/**
 * The strategy to keep when a lineup's match type changes to [matchType]: [current] if it is
 * still available, otherwise the first one available (the preset classic one).
 */
fun List<DefenseStrategy>.strategyFor(
    matchType: MatchType,
    current: DefenseStrategy?
): DefenseStrategy? {
    val available = availableFor(matchType)
    return available.firstOrNull { it.id == current?.id } ?: available.firstOrNull()
}

/**
 * Every strategy a lineup of a team of [teamType] can be made with, match type after match type
 * (each one's presets first), archived ones left out.
 */
fun List<DefenseStrategy>.availableFor(teamType: TeamType): List<DefenseStrategy> {
    return teamType.matchTypes().flatMap { availableFor(it) }
}

fun DefenseStrategy.toStrategyExport(): StrategyExport = StrategyExport(
    id = hash,
    name = name,
    matchType = matchType.id,
    archived = archived,
    positions = strategyPositions.map {
        StrategyPositionExport(it.position.id, it.coordinate.x, it.coordinate.y)
    }
)

/**
 * Whether [name] can name a team's own strategy: something to show in a list and find by a
 * search, so not missing, empty or only whitespace. The rule a strategy read from a file must
 * meet, and the one a form creating a strategy checks before saving it.
 */
fun isValidStrategyName(name: String?): Boolean = !name.isNullOrBlank()

/**
 * Whether this strategy can be drawn for its match type: it places the same defenders as one of
 * that match type's predefined strategies - only where they stand may differ - each inside the
 * field (0 to 100 on both axes). The DP is optional, and only allowed where that predefined
 * strategy has one: a defender missing would leave its player off the field, one too many
 * would draw a spot the game doesn't have.
 */
fun DefenseStrategy.hasValidLayout(): Boolean {
    val inField = strategyPositions.all {
        it.coordinate.x in 0f..100f && it.coordinate.y in 0f..100f
    }
    val onlySpots = positions.none { it.isSubstitute() }
    val defenders = positions.filter { it.isDefensePlayer() }.toSet()
    return inField && onlySpots && PresetStrategies.all.any { preset ->
        preset.matchType == matchType &&
            preset.positions.filter { it.isDefensePlayer() }.toSet() == defenders &&
            (!supportsDesignatedPlayer() || preset.supportsDesignatedPlayer())
    }
}

/**
 * The strategy a file describes, as a new one of team [teamId] (its id is left to the database),
 * or null when it isn't valid: a match type or position this version of the app doesn't know, a
 * position given twice or a substitute, a layout it can't draw (see [hasValidLayout]), or a
 * name missing or blank (see [isValidStrategyName]). The name is kept without the whitespace
 * around it, which would only shift it in a list and sort it first.
 */
fun StrategyExport.toDefenseStrategy(teamId: Long): DefenseStrategy? {
    if (!isValidStrategyName(name)) return null
    val matchType = MatchType.entries.firstOrNull { it.id == matchType } ?: return null
    val strategyPositions = positions.map { export ->
        val position = FieldPosition.getFieldPositionById(export.position) ?: return null
        StrategyPosition(position, FieldPositionCoordinate(export.x, export.y))
    }
    if (strategyPositions.isEmpty() ||
        strategyPositions.distinctBy { it.position }.size != strategyPositions.size
    ) {
        return null
    }
    return DefenseStrategy(
        id = 0L,
        hash = id,
        matchType = matchType,
        preset = null,
        name = name?.trim(),
        teamId = teamId,
        archived = archived,
        strategyPositions = strategyPositions
    ).takeIf { it.hasValidLayout() }
}
