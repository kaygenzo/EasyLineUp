/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.model

/**
 * The strategies shipped with the app, the only source of truth for them: the database is
 * brought in line with this list every time it opens, so moving a coordinate here needs no
 * migration. Ids and hashes are fixed forever - lineups and exported files point at them - and
 * every id stays below [FIRST_CUSTOM_ID].
 */
object PresetStrategies {
    /** Ids below this one are reserved to presets; a team's own strategies get the next ones. */
    const val FIRST_CUSTOM_ID = 1_000L

    const val CLASSIC_ID = 1L
    const val FIVE_MAN_ID = 2L
    const val SLOWPITCH_ID = 3L
    const val BASEBALL_5_ID = 4L

    private val pitcher = FieldPosition.PITCHER at FieldPositionCoordinate(50f, 59f)
    private val catcher = FieldPosition.CATCHER at FieldPositionCoordinate(50f, 87f)
    private val firstBase = FieldPosition.FIRST_BASE at FieldPositionCoordinate(74f, 57f)
    private val secondBase = FieldPosition.SECOND_BASE at FieldPositionCoordinate(63f, 44f)
    private val thirdBase = FieldPosition.THIRD_BASE at FieldPositionCoordinate(27f, 57f)
    private val shortStop = FieldPosition.SHORT_STOP at FieldPositionCoordinate(37f, 44f)
    private val designatedPlayer = FieldPosition.DP_DH at FieldPositionCoordinate(0f, 100f)

    val CLASSIC = DefenseStrategy(
        id = CLASSIC_ID,
        hash = "preset-classic-classic",
        matchType = MatchType.CLASSIC,
        preset = PresetStrategy.CLASSIC,
        strategyPositions = listOf(
            pitcher, catcher, firstBase, secondBase, thirdBase, shortStop,
            FieldPosition.LEFT_FIELD at FieldPositionCoordinate(15f, 15f),
            FieldPosition.CENTER_FIELD at FieldPositionCoordinate(50f, 10f),
            FieldPosition.RIGHT_FIELD at FieldPositionCoordinate(85f, 15f),
            designatedPlayer
        )
    )

    val FIVE_MAN = DefenseStrategy(
        id = FIVE_MAN_ID,
        hash = "preset-classic-five-man",
        matchType = MatchType.CLASSIC,
        preset = PresetStrategy.FIVE_MAN,
        strategyPositions = listOf(
            catcher, pitcher, firstBase, secondBase, thirdBase, shortStop,
            FieldPosition.LEFT_FIELD at FieldPositionCoordinate(30f, 15f),
            FieldPosition.MID_FIELDER at FieldPositionCoordinate(50f, 35f),
            FieldPosition.RIGHT_FIELD at FieldPositionCoordinate(70f, 15f),
            designatedPlayer
        )
    )

    val SLOWPITCH = DefenseStrategy(
        id = SLOWPITCH_ID,
        hash = "preset-slowpitch-classic",
        matchType = MatchType.SLOWPITCH,
        preset = PresetStrategy.CLASSIC,
        strategyPositions = listOf(
            pitcher, catcher, firstBase, secondBase, thirdBase, shortStop,
            FieldPosition.SLOWPITCH_LF at FieldPositionCoordinate(14f, 20f),
            FieldPosition.SLOWPITCH_LCF at FieldPositionCoordinate(38f, 10f),
            FieldPosition.SLOWPITCH_RCF at FieldPositionCoordinate(62f, 10f),
            FieldPosition.SLOWPITCH_RF at FieldPositionCoordinate(86f, 20f),
            designatedPlayer
        )
    )

    val BASEBALL_5 = DefenseStrategy(
        id = BASEBALL_5_ID,
        hash = "preset-baseball5-classic",
        matchType = MatchType.BASEBALL_5,
        preset = PresetStrategy.CLASSIC,
        strategyPositions = listOf(
            FieldPosition.FIRST_BASE at FieldPositionCoordinate(73.8f, 11.9f),
            FieldPosition.SECOND_BASE at FieldPositionCoordinate(42.86f, 11.9f),
            FieldPosition.THIRD_BASE at FieldPositionCoordinate(11.9f, 73.8f),
            FieldPosition.SHORT_STOP at FieldPositionCoordinate(11.9f, 42.86f),
            FieldPosition.MID_FIELDER at FieldPositionCoordinate(11.9f, 11.9f)
        )
    )

    val all: List<DefenseStrategy> = listOf(CLASSIC, FIVE_MAN, SLOWPITCH, BASEBALL_5)

    fun getById(id: Long): DefenseStrategy? = all.firstOrNull { it.id == id }

    fun getByHash(hash: String?): DefenseStrategy? = all.firstOrNull { it.hash == hash }

    /** The preset classic strategy of [matchType]: the default for a new lineup. */
    fun defaultFor(matchType: MatchType): DefenseStrategy = when (matchType) {
        MatchType.CLASSIC -> CLASSIC
        MatchType.SLOWPITCH -> SLOWPITCH
        MatchType.BASEBALL_5 -> BASEBALL_5
    }

    /**
     * The preset a lineup's `strategy` from before match types and strategies were split stands
     * for (0 standard, 1 slowpitch, 2 baseball5, 3 five-man), as found in older exported files.
     * An unknown value falls back to [CLASSIC], as it always did.
     */
    fun fromLegacy(legacyStrategy: Int): DefenseStrategy = when (legacyStrategy) {
        LEGACY_SLOWPITCH -> SLOWPITCH
        LEGACY_BASEBALL_5 -> BASEBALL_5
        LEGACY_FIVE_MAN -> FIVE_MAN
        else -> CLASSIC
    }

    /**
     * The value an older version of the app reads in an exported file's `strategy`: the closest
     * one it knows, by match type for a strategy it never had.
     */
    fun toLegacy(strategy: DefenseStrategy): Int = when {
        strategy.matchType == MatchType.SLOWPITCH -> LEGACY_SLOWPITCH
        strategy.matchType == MatchType.BASEBALL_5 -> LEGACY_BASEBALL_5
        strategy.preset == PresetStrategy.FIVE_MAN -> LEGACY_FIVE_MAN
        else -> LEGACY_STANDARD
    }

    private const val LEGACY_STANDARD = 0
    private const val LEGACY_SLOWPITCH = 1
    private const val LEGACY_BASEBALL_5 = 2
    private const val LEGACY_FIVE_MAN = 3

    private infix fun FieldPosition.at(coordinate: FieldPositionCoordinate) =
        StrategyPosition(this, coordinate)
}
