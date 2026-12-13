/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain

import com.telen.easylineup.domain.model.BatterState
import com.telen.easylineup.domain.model.FieldPosition
import com.telen.easylineup.domain.model.MODE_ENABLED
import com.telen.easylineup.domain.model.PlayerFieldPosition
import com.telen.easylineup.domain.model.PlayerWithPosition
import com.telen.easylineup.domain.model.DefenseStrategy
import com.telen.easylineup.domain.model.PresetStrategies
import com.telen.easylineup.domain.model.TeamType
import com.telen.easylineup.domain.usecases.GetBattersState
import com.telen.easylineup.domain.ports.StringResourcesProvider
import kotlinx.coroutines.test.runTest
import org.junit.Assert
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.Mockito
import org.mockito.junit.MockitoJUnitRunner

// /////////////////////////////////////////////////////////////////////////////////////////////////
////////////////////////////////////// EDITABLE ///////////////////////////////////////////////////
// /////////////////////////////////////////////////////////////////////////////////////////////////

@RunWith(MockitoJUnitRunner.Silent::class)
internal abstract class GetBattersStateEditableTests : GetBattersStateTests() {

    override fun init() {
        isEditable = true
        super.init()
    }

    @Test
    fun dpShowsIndexAndDescriptionAndMovesInExtraHittersWhenEditable() = runTest {
        addPlayers()
        addExtraHitters(extraHittersSize)
        players.edit(0) { copy(position = FieldPosition.DP_DH.id) }
        // switch order to be sure dp will be at the end of the list because it's sorted by order
        val old = players[0].order
        val new = players[players.size - 1].order
        players.edit(0) { copy(order = new) }
        players.edit(players.size - 1) { copy(order = old) }

        applyUserCase()

        val expected = BatterState(
            1L,
            PlayerFieldPosition.FLAG_NONE,
            new,
            "t1",
            "1",
            FieldPosition.DP_DH,
            playerPositionDesc = if (teamType == TeamType.BASEBALL) "DH" else "DP",
            canShowPosition = false,
            canMove = true,
            canShowDescription = true,
            canShowOrder = true,
            applyBackground = false,
            isEditable = isEditable
        )

        Assert.assertEquals(
            1,
            result.filter { it.playerPosition == FieldPosition.DP_DH }.size
        )
        Assert.assertEquals(
            expected,
            result.first { it.playerPosition == FieldPosition.DP_DH })
    }

    @Test
    fun flexShouldHaveBackgroundAndShowPositionInExtraHitterWhenLineupEditable() = runTest {
        addPlayers()
        addExtraHitters(extraHittersSize)

        val newFlexOrder = batterSize + extraHittersSize + 1
        players.edit(0) { copy(flags = PlayerFieldPosition.FLAG_FLEX, order = newFlexOrder) }

        applyUserCase()

        val expected = BatterState(
            1L,
            PlayerFieldPosition.FLAG_FLEX,
            newFlexOrder,
            "t1",
            "1",
            FieldPosition.PITCHER,
            playerPositionDesc = "P",
            canShowPosition = true,
            canMove = false,
            canShowDescription = false,
            canShowOrder = false,
            applyBackground = true,
            isEditable = isEditable
        )

        Assert.assertEquals(
            1,
            result.filter {
                it.playerFlag == PlayerFieldPosition.FLAG_FLEX
            }.size
        )
        Assert.assertEquals(
            expected,
            result.first { it.playerFlag == PlayerFieldPosition.FLAG_FLEX })
    }

    @Test
    fun defensePlayerShouldOnlyShowIndexAndShowPositionAndCanMoveWhenLineupEditable() = runTest {
        addPlayers()

        applyUserCase()

        var i = 1
        result.forEach { batterState ->
            val value = batterSize - i + 1
            // we don't test here the field position and desc, so let's use the same as the loop
            // object
            val expected = BatterState(
                value.toLong(),
                PlayerFieldPosition.FLAG_NONE,
                i,
                "t$value",
                value.toString(),
                batterState.playerPosition,
                playerPositionDesc = batterState.playerPositionDesc,
                canShowPosition = true,
                canMove = true,
                canShowDescription = false,
                canShowOrder = true,
                applyBackground = false,
                isEditable = isEditable
            )
            Assert.assertEquals(expected, batterState)
            i++
        }
    }

    @Test
    fun substituteShouldInExtraHittersBoundsToBatWhenLineupEditable() = runTest {
        addPlayers()
        addExtraHitters(extraHittersSize)
        addSubstitutes()

        applyUserCase()

        var i = batterSize + 1
        // the substitutes on the bench, order 0, come after: not what this test looks at
        result.filter { it.playerPosition == FieldPosition.SUBSTITUTE && it.playerOrder > 0 }
            .forEach { batterState ->
                // we don't test here the field position and desc, so let's use the same as the loop
                // object
                val subAllowBatting = i <= batterSize + extraHittersSize
                val expected = BatterState(
                    i.toLong(),
                    PlayerFieldPosition.FLAG_NONE,
                    i,
                    "t$i",
                    i.toString(),
                    FieldPosition.SUBSTITUTE,
                    playerPositionDesc = "SUB",
                    canShowPosition = false,
                    canMove = subAllowBatting,
                    canShowDescription = true,
                    canShowOrder = subAllowBatting,
                    applyBackground = false,
                    isEditable = isEditable
                )
                Assert.assertEquals(expected, batterState)
                i++
            }
    }

    @Test
    fun substituteShouldNotBatIfIndexGreaterThanExtraHittersSizeWhenLineupEditable() = runTest {
        addExtraHitters(extraHittersSize)
        addSubstitutes()

        applyUserCase()

        var i = 1
        // the substitutes on the bench, order 0, come after: not what this test looks at
        result.filter { it.playerPosition == FieldPosition.SUBSTITUTE && it.playerOrder > 0 }
            .forEach { batterState ->
                // we don't test here the field position and desc, so let's use the same as the loop
                // object
                val subAllowBatting = i <= extraHittersSize
                val expected = BatterState(
                    i.toLong(),
                    PlayerFieldPosition.FLAG_NONE,
                    i,
                    "t$i",
                    i.toString(),
                    FieldPosition.SUBSTITUTE,
                    playerPositionDesc = "SUB",
                    canShowPosition = false,
                    canMove = subAllowBatting,
                    canShowDescription = true,
                    canShowOrder = subAllowBatting,
                    applyBackground = false,
                    isEditable = isEditable
                )
                Assert.assertEquals(expected, batterState)
                i++
            }
    }

    @Test
    fun shouldNotShowSubstitutesOrderIfCannotMoveWhenLineupEditable() = runTest {
        addPlayers()
        addSubstitutes(0)
        for (i in batterSize until (batterSize + extraHittersSize)) {
            players.edit(i) { copy(order = i + 1) }
        }
        players.removeAt(0)
        applyUserCase()

        var i = batterSize + 1
        result.filter { it.playerPosition == FieldPosition.SUBSTITUTE }
            .forEach { batterState ->
                // we don't test here the field position and desc, so let's use the same as the loop
                // object
                val subAllowBatting = i <= batterSize + extraHittersSize
                val expected = BatterState(
                    i.toLong(),
                    PlayerFieldPosition.FLAG_NONE,
                    if (subAllowBatting) i else 0,
                    "t$i",
                    i.toString(),
                    FieldPosition.SUBSTITUTE,
                    playerPositionDesc = "SUB",
                    canShowPosition = false,
                    canMove = subAllowBatting,
                    canShowDescription = true,
                    canShowOrder = subAllowBatting,
                    applyBackground = false,
                    isEditable = isEditable
                )
                Assert.assertEquals(expected, batterState)
                i++
            }
    }
}

////////////// EDITABLE NO HITTER SIZE //////////////

@RunWith(MockitoJUnitRunner.Silent::class)
internal class GetBattersStateBaseballStandardEditableTests : GetBattersStateEditableTests() {
    override fun initParameters() {
        teamType = TeamType.BASEBALL
        strategy = PresetStrategies.CLASSIC
        extraHittersSize = 0
    }
}

@RunWith(MockitoJUnitRunner.Silent::class)
internal class GetBattersStateSoftballStandardEditableTests : GetBattersStateEditableTests() {
    override fun initParameters() {
        teamType = TeamType.SOFTBALL
        strategy = PresetStrategies.CLASSIC
        extraHittersSize = 0
    }
}

@RunWith(MockitoJUnitRunner.Silent::class)
internal class GetBattersStateBaseball5ManEditableTests : GetBattersStateEditableTests() {
    override fun initParameters() {
        teamType = TeamType.BASEBALL
        strategy = PresetStrategies.FIVE_MAN
        extraHittersSize = 0
    }
}

@RunWith(MockitoJUnitRunner.Silent::class)
internal class GetBattersStateSoftballSlowpitchEditableTests : GetBattersStateEditableTests() {
    override fun initParameters() {
        teamType = TeamType.SOFTBALL
        strategy = PresetStrategies.SLOWPITCH
        extraHittersSize = 0
    }
}

@RunWith(MockitoJUnitRunner.Silent::class)
internal class GetBattersStateSoftball5ManEditableTests : GetBattersStateEditableTests() {
    override fun initParameters() {
        teamType = TeamType.SOFTBALL
        strategy = PresetStrategies.FIVE_MAN
        extraHittersSize = 0
    }
}

////////////// EDITABLE CUSTOM HITTER SIZE //////////////

@RunWith(MockitoJUnitRunner.Silent::class)
internal class GetBattersStateBaseballCustomStandardEditableTests : GetBattersStateEditableTests() {
    override fun initParameters() {
        teamType = TeamType.BASEBALL
        strategy = PresetStrategies.CLASSIC
        extraHittersSize = 3
    }
}

@RunWith(MockitoJUnitRunner.Silent::class)
internal class GetBattersStateSoftballCustomStandardEditableTests : GetBattersStateEditableTests() {
    override fun initParameters() {
        teamType = TeamType.SOFTBALL
        strategy = PresetStrategies.CLASSIC
        extraHittersSize = 3
    }
}

@RunWith(MockitoJUnitRunner.Silent::class)
internal class GetBattersStateBaseballCustom5ManEditableTests : GetBattersStateEditableTests() {
    override fun initParameters() {
        teamType = TeamType.BASEBALL
        strategy = PresetStrategies.FIVE_MAN
        extraHittersSize = 3
    }
}

@RunWith(MockitoJUnitRunner.Silent::class)
internal class GetBattersStateSoftballCustomSlowpitchEditableTests :
    GetBattersStateEditableTests() {
    override fun initParameters() {
        teamType = TeamType.SOFTBALL
        strategy = PresetStrategies.SLOWPITCH
        extraHittersSize = 3
    }
}

@RunWith(MockitoJUnitRunner.Silent::class)
internal class GetBattersStateSoftballCustom5ManEditableTests : GetBattersStateEditableTests() {
    override fun initParameters() {
        teamType = TeamType.SOFTBALL
        strategy = PresetStrategies.FIVE_MAN
        extraHittersSize = 3
    }
}

// /////////////////////////////////////////////////////////////////////////////////////////////////
/////////////////////////////////////////// NOT EDITABLE //////////////////////////////////////////
// /////////////////////////////////////////////////////////////////////////////////////////////////

@RunWith(MockitoJUnitRunner.Silent::class)
internal abstract class GetBattersStateNotEditableTests : GetBattersStateTests() {

    override fun init() {
        isEditable = false
        super.init()
    }

    @Test
    fun dpShouldOnlyShowIndexAndShowDescriptionWhenLineupNotEditable() = runTest {
        addPlayers()
        addExtraHitters(extraHittersSize)
        players.edit(0) { copy(position = FieldPosition.DP_DH.id) }
        // switch order to be sure dp will be at the end of the list because it's sorted by order
        val old = players[0].order
        val new = players[players.size - 1].order
        players.edit(0) { copy(order = new) }
        players.edit(players.size - 1) { copy(order = old) }

        applyUserCase()

        val expected = BatterState(
            1L,
            PlayerFieldPosition.FLAG_NONE,
            new,
            "t1",
            "1",
            FieldPosition.DP_DH,
            playerPositionDesc = if (teamType == TeamType.BASEBALL) "DH" else "DP",
            canShowPosition = false,
            canMove = false,
            canShowDescription = true,
            canShowOrder = true,
            applyBackground = false,
            isEditable = isEditable
        )

        Assert.assertEquals(
            1,
            result.filter { it.playerPosition == FieldPosition.DP_DH }.size
        )
        Assert.assertEquals(
            expected,
            result.first { it.playerPosition == FieldPosition.DP_DH })
    }

    @Test
    fun flexHasBackgroundAndShowsPositionAndDescriptionWhenNotEditable() = runTest {
        addPlayers()
        addExtraHitters(extraHittersSize)

        val newFlexOrder = batterSize + extraHittersSize + 1
        players.edit(0) { copy(flags = PlayerFieldPosition.FLAG_FLEX, order = newFlexOrder) }

        applyUserCase()

        val expected = BatterState(
            1L,
            PlayerFieldPosition.FLAG_FLEX,
            newFlexOrder,
            "t1",
            "1",
            FieldPosition.PITCHER,
            playerPositionDesc = "P",
            canShowPosition = true,
            canMove = false,
            canShowDescription = true,
            canShowOrder = false,
            applyBackground = true,
            isEditable = isEditable
        )

        Assert.assertEquals(
            1,
            result.filter {
                it.playerFlag == PlayerFieldPosition.FLAG_FLEX
            }.size
        )
        Assert.assertEquals(
            expected,
            result.first { it.playerFlag == PlayerFieldPosition.FLAG_FLEX })
    }

    @Test
    fun defensePlayerShowsIndexPositionAndDescriptionWhenEditable() = runTest {
        addPlayers()

        applyUserCase()

        var i = 1
        result.forEach { batterState ->
            val value = batterSize - i + 1
            // we don't test here the field position and desc, so let's use the same as the loop
            // object
            val expected = BatterState(
                value.toLong(),
                PlayerFieldPosition.FLAG_NONE,
                i,
                "t$value",
                value.toString(),
                batterState.playerPosition,
                playerPositionDesc = batterState.playerPositionDesc,
                canShowPosition = true,
                canMove = false,
                canShowDescription = true,
                canShowOrder = true,
                applyBackground = false,
                isEditable = isEditable
            )
            Assert.assertEquals(expected, batterState)
            i++
        }
    }

    @Test
    fun substituteShouldInExtraHittersBoundsToBatWhenLineupEditable() = runTest {
        addPlayers()
        addExtraHitters(extraHittersSize)
        addSubstitutes()

        applyUserCase()

        var i = batterSize + 1
        // the substitutes on the bench, order 0, come after: not what this test looks at
        result.filter { it.playerPosition == FieldPosition.SUBSTITUTE && it.playerOrder > 0 }
            .forEach { batterState ->
                // we don't test here the field position and desc, so let's use the same as the loop
                // object
                val subAllowBatting = i <= batterSize + extraHittersSize
                val expected = BatterState(
                    i.toLong(),
                    PlayerFieldPosition.FLAG_NONE,
                    i,
                    "t$i",
                    i.toString(),
                    FieldPosition.SUBSTITUTE,
                    playerPositionDesc = "SUB",
                    canShowPosition = false,
                    canMove = false,
                    canShowDescription = true,
                    canShowOrder = subAllowBatting,
                    applyBackground = false,
                    isEditable = isEditable
                )
                Assert.assertEquals(expected, batterState)
                i++
            }
    }

    @Test
    fun substituteShouldNotBatIfIndexGreaterThanExtraHittersSizeWhenLineupEditable() = runTest {
        addExtraHitters(extraHittersSize)
        addSubstitutes()

        applyUserCase()

        var i = 1
        // the substitutes on the bench, order 0, come after: not what this test looks at
        result.filter { it.playerPosition == FieldPosition.SUBSTITUTE && it.playerOrder > 0 }
            .forEach { batterState ->
                // we don't test here the field position and desc, so let's use the same as the loop
                // object
                val subAllowBatting = i <= extraHittersSize
                val expected = BatterState(
                    i.toLong(),
                    PlayerFieldPosition.FLAG_NONE,
                    i,
                    "t$i",
                    i.toString(),
                    FieldPosition.SUBSTITUTE,
                    playerPositionDesc = "SUB",
                    canShowPosition = false,
                    canMove = false,
                    canShowDescription = true,
                    canShowOrder = subAllowBatting,
                    applyBackground = false,
                    isEditable = isEditable
                )
                Assert.assertEquals(expected, batterState)
                i++
            }
    }

    @Test
    fun shouldNotShowSubstitutesOrderIfCannotMove() = runTest {
        addPlayers()
        addSubstitutes(0)
        for (i in batterSize until (batterSize + extraHittersSize)) {
            players.edit(i) { copy(order = i + 1) }
        }
        players.removeAt(0)
        applyUserCase()

        var i = batterSize + 1
        result.filter { it.playerPosition == FieldPosition.SUBSTITUTE }
            .forEach { batterState ->
                // we don't test here the field position and desc, so let's use the same as the loop
                // object
                val subAllowBatting = i <= batterSize + extraHittersSize
                val expected = BatterState(
                    i.toLong(),
                    PlayerFieldPosition.FLAG_NONE,
                    if (subAllowBatting) i else 0,
                    "t$i",
                    i.toString(),
                    FieldPosition.SUBSTITUTE,
                    playerPositionDesc = "SUB",
                    canShowPosition = false,
                    canMove = false,
                    canShowDescription = true,
                    canShowOrder = subAllowBatting,
                    applyBackground = false,
                    isEditable = isEditable
                )
                Assert.assertEquals(expected, batterState)
                i++
            }
    }
}

////////////// NOT EDITABLE NO HITTER SIZE //////////////

@RunWith(MockitoJUnitRunner.Silent::class)
internal class GetBattersStateBaseballStandardNotEditableTests : GetBattersStateNotEditableTests() {
    override fun initParameters() {
        teamType = TeamType.BASEBALL
        strategy = PresetStrategies.CLASSIC
        extraHittersSize = 0
    }
}

@RunWith(MockitoJUnitRunner.Silent::class)
internal class GetBattersStateSoftballStandardNotEditableTests : GetBattersStateNotEditableTests() {
    override fun initParameters() {
        teamType = TeamType.SOFTBALL
        strategy = PresetStrategies.CLASSIC
        extraHittersSize = 0
    }
}

@RunWith(MockitoJUnitRunner.Silent::class)
internal class GetBattersStateBaseball5ManNotEditableTests : GetBattersStateNotEditableTests() {
    override fun initParameters() {
        teamType = TeamType.BASEBALL
        strategy = PresetStrategies.FIVE_MAN
        extraHittersSize = 0
    }
}

@RunWith(MockitoJUnitRunner.Silent::class)
internal class GetBattersStateSoftballSlowpitchNotEditableTests :
    GetBattersStateNotEditableTests() {
    override fun initParameters() {
        teamType = TeamType.SOFTBALL
        strategy = PresetStrategies.SLOWPITCH
        extraHittersSize = 0
    }
}

@RunWith(MockitoJUnitRunner.Silent::class)
internal class GetBattersStateSoftball5ManNotEditableTests : GetBattersStateNotEditableTests() {
    override fun initParameters() {
        teamType = TeamType.SOFTBALL
        strategy = PresetStrategies.FIVE_MAN
        extraHittersSize = 0
    }
}

////////////// NOT EDITABLE CUSTOM HITTER SIZE //////////////

@RunWith(MockitoJUnitRunner.Silent::class)
internal class GetBattersStateBaseballCustomStandardNotEditableTests :
    GetBattersStateNotEditableTests() {
    override fun initParameters() {
        teamType = TeamType.BASEBALL
        strategy = PresetStrategies.CLASSIC
        extraHittersSize = 3
    }
}

@RunWith(MockitoJUnitRunner.Silent::class)
internal class GetBattersStateSoftballCustomStandardNotEditableTests :
    GetBattersStateNotEditableTests() {
    override fun initParameters() {
        teamType = TeamType.SOFTBALL
        strategy = PresetStrategies.CLASSIC
        extraHittersSize = 3
    }
}

@RunWith(MockitoJUnitRunner.Silent::class)
internal class GetBattersStateBaseballCustom5ManNotEditableTests :
    GetBattersStateNotEditableTests() {
    override fun initParameters() {
        teamType = TeamType.BASEBALL
        strategy = PresetStrategies.FIVE_MAN
        extraHittersSize = 3
    }
}

@RunWith(MockitoJUnitRunner.Silent::class)
internal class GetBattersStateSoftballCustomSlowpitchNotEditableTests :
    GetBattersStateNotEditableTests() {
    override fun initParameters() {
        teamType = TeamType.SOFTBALL
        strategy = PresetStrategies.SLOWPITCH
        extraHittersSize = 3
    }
}

@RunWith(MockitoJUnitRunner.Silent::class)
internal class GetBattersStateSoftballCustom5ManNotEditableTests :
    GetBattersStateNotEditableTests() {
    override fun initParameters() {
        teamType = TeamType.SOFTBALL
        strategy = PresetStrategies.FIVE_MAN
        extraHittersSize = 3
    }
}

// /////////////////////////////////////////////////////////////////////////////////////////////////
///////////////////////////////////////////// BASE ////////////////////////////////////////////////
// /////////////////////////////////////////////////////////////////////////////////////////////////

/**
 * @property teamType
 * @property strategy
 * @property batterSize
 * @property extraHittersSize
 * @property isEditable
 */
internal abstract class GetBattersStateTests {

    protected lateinit var teamType: TeamType
    protected lateinit var strategy: DefenseStrategy
    protected var batterSize: Int = 0
    protected var extraHittersSize: Int = 0
    protected var isEditable: Boolean = false

    protected val players: MutableList<PlayerWithPosition> = mutableListOf()
    val lineupMode = MODE_ENABLED
    lateinit var result: List<BatterState>

    @Mock
    lateinit var stringResourcesProvider: StringResourcesProvider
    lateinit var getBattersState: GetBattersState

    protected abstract fun initParameters()

    @Before
    open fun init() {
        initParameters()
        getBattersState = GetBattersState(stringResourcesProvider, testDispatcherProvider())
        batterSize = strategy.batterSize

        Mockito.`when`(stringResourcesProvider.positionShortNames(TeamType.BASEBALL.id)).thenReturn(
            arrayOf(
                "SUB",
                "P",
                "C",
                "1B",
                "2B",
                "3B",
                "SS",
                "LF",
                "CF",
                "RF",
                "DH",
                "LF",
                "LCF",
                "RCF",
                "RF",
                "MF",
                "SUB"
            )
        )

        Mockito.`when`(stringResourcesProvider.positionShortNames(TeamType.SOFTBALL.id)).thenReturn(
            arrayOf(
                "SUB",
                "P",
                "C",
                "1B",
                "2B",
                "3B",
                "SS",
                "LF",
                "CF",
                "RF",
                "DP",
                "LF",
                "LCF",
                "RCF",
                "RF",
                "MF",
                "SUB"
            )
        )
    }

    protected fun addPlayers() {
        var i = 1
        teamType.getValidPositions(strategy).forEach {
            players.add(
                PlayerWithPosition(
                    playerName = "t$i",
                    playerSex = 0,
                    shirtNumber = i,
                    licenseNumber = i.toString(),
                    teamId = 1,
                    image = null,
                    position = it.id,
                    x = 0f, y = 0f,
                    flags = PlayerFieldPosition.FLAG_NONE,
                    order = batterSize - i + 1,
                    fieldPositionId = i.toLong(),
                    playerId = i.toLong(),
                    lineupId = 1,
                    playerPositions = 1
                )
            )
            i++
        }
    }

    protected fun addSubstitutes(order: Int = 0) {
        val fromIndex = players.size + 1
        for (j in fromIndex..fromIndex + 9) {
            players.add(
                PlayerWithPosition(
                    playerName = "t$j",
                    playerSex = 0,
                    shirtNumber = j,
                    licenseNumber = j.toString(),
                    teamId = 1,
                    image = null,
                    position = FieldPosition.SUBSTITUTE.id,
                    x = 0f, y = 0f,
                    flags = PlayerFieldPosition.FLAG_NONE,
                    order = order,
                    fieldPositionId = j.toLong(),
                    playerId = j.toLong(),
                    lineupId = 1,
                    playerPositions = 1
                )
            )
        }
    }

    protected fun addExtraHitters(extraHitters: Int) {
        val fromIndex = players.size + 1
        for (j in fromIndex until fromIndex + extraHitters) {
            players.add(
                PlayerWithPosition(
                    playerName = "t$j",
                    playerSex = 0,
                    shirtNumber = j,
                    licenseNumber = j.toString(),
                    teamId = 1,
                    image = null,
                    position = FieldPosition.SUBSTITUTE.id,
                    x = 0f, y = 0f,
                    flags = PlayerFieldPosition.FLAG_NONE,
                    order = j,
                    fieldPositionId = j.toLong(),
                    playerId = j.toLong(),
                    lineupId = 1,
                    playerPositions = 1
                )
            )
        }
    }

    protected suspend fun applyUserCase() {
        result = getBattersState(
            players,
            teamType.id,
            batterSize,
            extraHittersSize,
            isEditable
        ).getOrThrow()
    }

    @Test
    fun benchSubstitutesComeAfterTheBattersWithoutAnOrder() = runTest {
        // on the bench only: order 0, no spot in the batting order, listed after those who bat
        addPlayers()
        addSubstitutes()
        applyUserCase()
        Assert.assertEquals(batterSize + 10, result.count())
        Assert.assertTrue(result.take(batterSize).all { it.playerOrder > 0 })
        result.drop(batterSize).forEach {
            Assert.assertEquals(FieldPosition.SUBSTITUTE, it.playerPosition)
            Assert.assertEquals(0, it.playerOrder)
            Assert.assertFalse(it.canShowOrder)
            Assert.assertFalse(it.canMove)
        }
    }
}
