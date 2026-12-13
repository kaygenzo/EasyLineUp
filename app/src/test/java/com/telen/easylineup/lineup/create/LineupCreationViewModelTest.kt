/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.lineup.create

import androidx.lifecycle.SavedStateHandle
import com.telen.easylineup.FakeStrategyRepository
import com.telen.easylineup.domain.Constants
import com.telen.easylineup.domain.model.Lineup
import com.telen.easylineup.domain.model.MatchType
import com.telen.easylineup.domain.model.Player
import com.telen.easylineup.domain.model.RosterPlayerStatus
import com.telen.easylineup.domain.model.Team
import com.telen.easylineup.domain.model.TeamRosterSummary
import com.telen.easylineup.domain.model.PresetStrategies
import com.telen.easylineup.domain.model.TeamType
import com.telen.easylineup.domain.model.Tournament
import com.telen.easylineup.domain.ports.Clock
import com.telen.easylineup.domain.usecases.ObserveStrategies
import com.telen.easylineup.domain.usecases.ToggleWholeRoster
import com.telen.easylineup.domain.usecases.CreateLineup
import com.telen.easylineup.domain.usecases.GetRoster
import com.telen.easylineup.domain.usecases.GetTeam
import com.telen.easylineup.domain.usecases.HasUnsavedLineupChanges
import com.telen.easylineup.domain.usecases.ObserveTournaments
import com.telen.easylineup.domain.usecases.ResolveLineupEventTime
import com.telen.easylineup.domain.usecases.CheckNewTournament
import com.telen.easylineup.domain.usecases.ToggleRosterPlayer
import com.telen.easylineup.domain.usecases.exceptions.AlreadyExistingTournamentException
import com.telen.easylineup.domain.usecases.exceptions.LineupIncompleteException
import com.telen.easylineup.domain.usecases.exceptions.TournamentEndBeforeStartException
import com.telen.easylineup.domain.usecases.exceptions.TournamentNameEmptyException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.Mockito
import org.mockito.junit.MockitoJUnitRunner
import org.mockito.kotlin.any
import org.mockito.kotlin.anyOrNull
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.eq
import org.mockito.kotlin.isNull

/**
 * Unit tests for [LineupCreationViewModel]. Every use case is mocked directly (each already has
 * its own domain-level test suite) - this only verifies the ViewModel's own orchestration and
 * state shaping.
 */
@RunWith(MockitoJUnitRunner::class)
internal class LineupCreationViewModelTest {
    @Mock lateinit var observeTournaments: ObserveTournaments
    @Mock lateinit var getTeam: GetTeam
    @Mock lateinit var getRoster: GetRoster
    @Mock lateinit var createLineup: CreateLineup
    @Mock lateinit var checkNewTournament: CheckNewTournament
    @Mock lateinit var toggleRosterPlayerUseCase: ToggleRosterPlayer
    @Mock lateinit var toggleWholeRosterUseCase: ToggleWholeRoster
    @Mock lateinit var resolveLineupEventTimeUseCase: ResolveLineupEventTime
    private val clock = Clock { NOW }

    private val tournamentsProcessor =
        MutableSharedFlow<List<Tournament>>(replay = 1, extraBufferCapacity = 1)

    lateinit var viewModel: LineupCreationViewModel

    private fun player(id: Long) = RosterPlayerStatus(
        Player(
            id = id,
            teamId = 1L,
            name = "p$id",
            shirtNumber = id.toInt(),
            licenseNumber = id.toString()
        ),
        status = true,
        playerNumberOverlay = null
    )

    @Before
    fun setup() {
        // init{} eagerly subscribes to observeTournaments() and launches getTeam()/getRoster() -
        // all three need stubbing (even if only leniently) before construction.
        Dispatchers.setMain(UnconfinedTestDispatcher())
        Mockito.lenient().`when`(observeTournaments()).thenReturn(tournamentsProcessor)
        runBlocking {
            val team = Team(id = 1L, name = "Panthers", type = TeamType.BASEBALL.id)
            Mockito.lenient().`when`(getTeam()).thenReturn(Result.success(team))
            Mockito.lenient().`when`(getRoster())
                .thenReturn(Result.success(TeamRosterSummary(Constants.STATUS_ALL, emptyList())))
        }

        viewModel = LineupCreationViewModel(
            SavedStateHandle(),
            observeTournaments,
            getTeam,
            getRoster,
            createLineup,
            checkNewTournament,
            toggleRosterPlayerUseCase,
            toggleWholeRosterUseCase,
            resolveLineupEventTimeUseCase,
            HasUnsavedLineupChanges(),
            ObserveStrategies(FakeStrategyRepository()),
            clock
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun shouldLoadTeamTypeAndClassicMatchTypeAndStrategyOnInit() = runTest {
        advanceUntilIdle()

        assertEquals(TeamType.BASEBALL, viewModel.uiState.value.teamType)
        assertEquals(MatchType.CLASSIC, viewModel.uiState.value.matchType)
        assertEquals(PresetStrategies.CLASSIC, viewModel.uiState.value.strategy)
    }

    @Test
    fun shouldLoadRosterOnInitAndStopLoading() = runTest {
        val roster = TeamRosterSummary(Constants.STATUS_ALL, listOf(player(1L)))
        runBlocking { Mockito.`when`(getRoster()).thenReturn(Result.success(roster)) }

        viewModel = LineupCreationViewModel(
            SavedStateHandle(),
            observeTournaments,
            getTeam,
            getRoster,
            createLineup,
            checkNewTournament,
            toggleRosterPlayerUseCase,
            toggleWholeRosterUseCase,
            resolveLineupEventTimeUseCase,
            HasUnsavedLineupChanges(),
            ObserveStrategies(FakeStrategyRepository()),
            clock
        )
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals(roster, viewModel.uiState.value.roster)
    }

    @Test
    fun shouldReflectTournamentsEmittedByObserveTournaments() = runTest {
        val tournament =
            Tournament(id = 1L, name = "Cup", createdAt = 0L, startTime = 0L, endTime = 0L)

        tournamentsProcessor.tryEmit(listOf(tournament))
        advanceUntilIdle()

        assertEquals(listOf(tournament), viewModel.uiState.value.tournaments)
    }

    @Test
    fun shouldDelegateRosterToggleToUseCase() = runTest {
        val toggled = TeamRosterSummary(Constants.STATUS_PARTIAL, listOf(player(1L)))
        Mockito.`when`(toggleRosterPlayerUseCase(viewModel.uiState.value.roster, 0, true))
            .thenReturn(toggled)

        viewModel.onRosterPlayerToggled(0, true)

        assertEquals(toggled, viewModel.uiState.value.roster)
    }

    @Test
    fun shouldDelegateRosterClearToUseCase() = runTest {
        val cleared = TeamRosterSummary(Constants.STATUS_PARTIAL, emptyList())
        Mockito.`when`(toggleWholeRosterUseCase(viewModel.uiState.value.roster)).thenReturn(cleared)

        viewModel.onRosterToggleAll()

        assertEquals(cleared, viewModel.uiState.value.roster)
    }

    @Test
    fun shouldResolveEventTimeAndSelectTournamentOnTournamentSelected() = runTest {
        val tournament =
            Tournament(id = 1L, name = "Cup", createdAt = 0L, startTime = 10L, endTime = 20L)
        val currentEventTime = viewModel.uiState.value.eventTimeInMillis
        Mockito.`when`(resolveLineupEventTimeUseCase(tournament, currentEventTime)).thenReturn(15L)

        viewModel.onTournamentSelected(tournament)

        val state = viewModel.uiState.value
        assertEquals(tournament, state.selectedTournament)
        assertFalse(state.tournamentError)
        assertFalse(state.showTournamentSheet)
        assertEquals(15L, state.eventTimeInMillis)
    }

    @Test
    fun shouldSelectTheNewTournamentWithoutSavingIt() = runTest {
        viewModel.onNewTournamentNameChanged("Cup")
        val checked = Tournament(name = "Cup", createdAt = 0L, startTime = 0L, endTime = 0L)
        runBlocking {
            Mockito.`when`(checkNewTournament(any())).thenReturn(Result.success(checked))
        }
        Mockito.`when`(resolveLineupEventTimeUseCase(any(), any())).thenReturn(5L)

        viewModel.onAddNewTournament()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        // not saved yet: it is created along with the lineup, see CreateLineup
        assertEquals(checked, state.selectedTournament)
        assertEquals(checked, state.newTournament)
        assertEquals(checked, state.pickerTournaments.first())
        assertFalse(state.tournamentError)
        assertFalse(state.showNewTournamentSheet)
        assertEquals(5L, state.eventTimeInMillis)
    }

    @Test
    fun shouldCreateTheNewTournamentAlongWithTheLineup() = runTest {
        val checked = Tournament(name = "Cup", createdAt = 0L, startTime = 0L, endTime = 0L)
        runBlocking {
            Mockito.`when`(checkNewTournament(any())).thenReturn(Result.success(checked))
            Mockito.`when`(createLineup(any(), any(), anyOrNull()))
                .thenReturn(Result.success(Lineup(id = 3L)))
        }
        Mockito.`when`(resolveLineupEventTimeUseCase(any(), any())).thenReturn(5L)
        viewModel.onAddNewTournament()
        advanceUntilIdle()

        viewModel.onSaveClick()
        advanceUntilIdle()

        runBlocking { Mockito.verify(createLineup)(any(), any(), eq(checked)) }
    }

    @Test
    fun shouldKeepTheNewTournamentInThePickerOnceAnotherIsSelected() = runTest {
        val checked = Tournament(name = "Cup", createdAt = 0L, startTime = 0L, endTime = 0L)
        val existing =
            Tournament(id = 7L, name = "Open", createdAt = 1L, startTime = 0L, endTime = 0L)
        runBlocking {
            Mockito.`when`(checkNewTournament(any())).thenReturn(Result.success(checked))
            Mockito.`when`(createLineup(any(), any(), anyOrNull()))
                .thenReturn(Result.success(Lineup(id = 3L)))
        }
        Mockito.`when`(resolveLineupEventTimeUseCase(any(), any())).thenReturn(5L)
        viewModel.onAddNewTournament()
        advanceUntilIdle()

        viewModel.onTournamentSelected(existing)
        viewModel.onSaveClick()
        advanceUntilIdle()

        assertEquals(checked, viewModel.uiState.value.pickerTournaments.first())
        runBlocking { Mockito.verify(createLineup)(any(), any(), isNull()) }
    }

    @Test
    fun shouldReopenTheNewTournamentSheetWhenItsNameIsTakenOnSave() = runTest {
        val checked = Tournament(
            name = "Cup",
            createdAt = 0L,
            startTime = 1L,
            endTime = 2L,
            address = "Stadium"
        )
        runBlocking {
            Mockito.`when`(checkNewTournament(any())).thenReturn(Result.success(checked))
            Mockito.`when`(createLineup(any(), any(), anyOrNull()))
                .thenReturn(Result.failure(AlreadyExistingTournamentException()))
        }
        Mockito.`when`(resolveLineupEventTimeUseCase(any(), any())).thenReturn(5L)
        viewModel.onAddNewTournament()
        advanceUntilIdle()

        viewModel.onSaveClick()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.showNewTournamentSheet)
        assertEquals("Cup", state.newTournamentName)
        assertEquals("Stadium", state.newTournamentAddress)
        assertEquals(1L, state.newTournamentStartTime)
        assertEquals(NewTournamentError.NameTaken, state.newTournamentError)
    }

    @Test
    fun shouldRestoreTheNewTournamentAfterTheProcessWasKilled() = runTest {
        val handle = SavedStateHandle()
        val roster = TeamRosterSummary(Constants.STATUS_ALL, listOf(player(1L)))
        runBlocking { Mockito.`when`(getRoster()).thenReturn(Result.success(roster)) }
        val checked = Tournament(name = "Cup", createdAt = 0L, startTime = 0L, endTime = 0L)
        runBlocking {
            Mockito.`when`(checkNewTournament(any())).thenReturn(Result.success(checked))
        }
        Mockito.`when`(resolveLineupEventTimeUseCase(any(), any())).thenReturn(5L)
        viewModelWith(handle).onAddNewTournament()
        advanceUntilIdle()

        val state = viewModelWith(handle).uiState.value

        assertEquals(checked, state.selectedTournament)
        assertEquals(checked, state.pickerTournaments.first())
    }

    @Test
    fun shouldAllowImmediateCancelWhenNothingWasEntered() = runTest {
        val result = viewModel.onCancelRequested()

        assertTrue(result)
        assertFalse(viewModel.uiState.value.showDiscardSheet)
    }

    @Test
    fun shouldRequestDiscardConfirmationWhenNameWasEntered() = runTest {
        viewModel.onNameChanged("My lineup")

        val result = viewModel.onCancelRequested()

        assertFalse(result)
        assertTrue(viewModel.uiState.value.showDiscardSheet)
    }

    @Test
    fun shouldSendLineupSavedEventOnSaveSuccess() = runTest {
        viewModel.onNameChanged("My lineup")
        runBlocking {
            Mockito.`when`(createLineup(any(), any(), anyOrNull()))
                .thenReturn(Result.success(Lineup(id = 42L)))
        }

        val events = mutableListOf<LineupCreationEvent>()
        val job = launch { viewModel.events.collect { events.add(it) } }

        viewModel.onSaveClick()
        advanceUntilIdle()

        assertEquals(listOf(LineupSaved(42L)), events)
        job.cancel()
    }

    @Test
    fun shouldFlagNameErrorWhenLineupNameIsEmpty() = runTest {
        runBlocking {
            Mockito.`when`(createLineup(any(), any(), anyOrNull()))
                .thenReturn(
                    Result.failure(
                        LineupIncompleteException(nameMissing = true, tournamentMissing = false)
                    )
                )
        }

        viewModel.onSaveClick()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.nameError)
        assertFalse(viewModel.uiState.value.tournamentError)
    }

    @Test
    fun shouldFlagTournamentErrorWhenTournamentIsMissing() = runTest {
        viewModel.onNameChanged("My lineup")
        runBlocking {
            Mockito.`when`(createLineup(any(), any(), anyOrNull()))
                .thenReturn(
                    Result.failure(
                        LineupIncompleteException(nameMissing = false, tournamentMissing = true)
                    )
                )
        }

        viewModel.onSaveClick()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.tournamentError)
        assertFalse(viewModel.uiState.value.nameError)
    }

    @Test
    fun shouldOpenNewTournamentSheetResettingFields() = runTest {
        viewModel.onNewTournamentNameChanged("stale")

        viewModel.onNewTournamentSheetOpen()

        assertEquals("", viewModel.uiState.value.newTournamentName)
        assertEquals(NOW, viewModel.uiState.value.newTournamentStartTime)
        assertEquals(NOW, viewModel.uiState.value.newTournamentEndTime)
        assertTrue(viewModel.uiState.value.showNewTournamentSheet)
        assertFalse(viewModel.uiState.value.showTournamentSheet)
    }

    @Test
    fun shouldStartTheNewTournamentFromTheSearchedName() = runTest {
        viewModel.onNewTournamentSheetOpen("Spring Cup")

        assertEquals("Spring Cup", viewModel.uiState.value.newTournamentName)
        assertTrue(viewModel.uiState.value.showNewTournamentSheet)
    }

    @Test
    fun shouldStartTheEventTimeAtNow() = runTest {
        assertEquals(NOW, viewModel.uiState.value.eventTimeInMillis)
    }

    @Test
    fun shouldDismissNewTournamentSheet() = runTest {
        viewModel.onNewTournamentSheetOpen()

        viewModel.onNewTournamentSheetDismiss()

        assertFalse(viewModel.uiState.value.showNewTournamentSheet)
    }

    @Test
    fun shouldOpenTournamentSheet() = runTest {
        viewModel.onTournamentSheetOpen()

        assertTrue(viewModel.uiState.value.showTournamentSheet)
    }

    @Test
    fun shouldDismissTournamentSheet() = runTest {
        viewModel.onTournamentSheetOpen()

        viewModel.onTournamentSheetDismiss()

        assertFalse(viewModel.uiState.value.showTournamentSheet)
    }

    @Test
    fun shouldUpdateEventTimeFromTheEventDatePicker() = runTest {
        viewModel.onTournamentSelected(
            Tournament(id = 1L, name = "Cup", createdAt = 0L, startTime = 0L, endTime = 0L)
        )

        viewModel.onEventDateClick()
        assertEquals(LineupDatePicker.EVENT, viewModel.uiState.value.openDatePicker)
        viewModel.onDatePicked(1_700_000_000_000L)

        assertEquals(1_700_000_000_000L, viewModel.uiState.value.eventTimeInMillis)
        assertNull(viewModel.uiState.value.openDatePicker)
    }

    @Test
    fun shouldNotOpenTheEventDatePickerBeforeATournamentIsChosen() = runTest {
        viewModel.onEventDateClick()

        assertNull(viewModel.uiState.value.openDatePicker)
    }

    @Test
    fun shouldKeepTheDatesWhenTheDatePickerIsDismissed() = runTest {
        val before = viewModel.uiState.value
        viewModel.onNewTournamentStartDateClick()

        viewModel.onDatePickerDismiss()

        val after = viewModel.uiState.value
        assertNull(after.openDatePicker)
        assertEquals(before.newTournamentStartTime, after.newTournamentStartTime)
    }

    @Test
    fun shouldOpenRosterSheet() = runTest {
        viewModel.onRosterSheetOpen()

        assertTrue(viewModel.uiState.value.showRosterSheet)
    }

    @Test
    fun shouldDismissRosterSheet() = runTest {
        viewModel.onRosterSheetOpen()

        viewModel.onRosterSheetDismiss()

        assertFalse(viewModel.uiState.value.showRosterSheet)
    }

    @Test
    fun shouldUpdateStrategyAndCloseItsSheet() = runTest {
        viewModel.onStrategySheetOpen()
        assertTrue(viewModel.uiState.value.showStrategySheet)

        viewModel.onStrategySelected(PresetStrategies.FIVE_MAN)

        assertEquals(PresetStrategies.FIVE_MAN, viewModel.uiState.value.strategy)
        assertFalse(viewModel.uiState.value.showStrategySheet)
    }

    @Test
    fun shouldDismissStrategySheetKeepingTheStrategy() = runTest {
        viewModel.onStrategySheetOpen()

        viewModel.onStrategySheetDismiss()

        assertFalse(viewModel.uiState.value.showStrategySheet)
        assertEquals(PresetStrategies.CLASSIC, viewModel.uiState.value.strategy)
    }

    @Test
    fun baseballOffersClassicAndSlowpitchMatchTypes() = runTest {
        advanceUntilIdle()

        assertEquals(
            listOf(MatchType.CLASSIC, MatchType.SLOWPITCH),
            viewModel.uiState.value.matchTypes
        )
        assertEquals(
            listOf(PresetStrategies.CLASSIC, PresetStrategies.FIVE_MAN),
            viewModel.uiState.value.availableStrategies
        )
    }

    @Test
    fun slowpitchOnlyOffersItsClassicStrategy() = runTest {
        advanceUntilIdle()
        viewModel.onStrategySelected(PresetStrategies.FIVE_MAN)

        viewModel.onMatchTypeSelected(MatchType.SLOWPITCH)

        assertEquals(PresetStrategies.SLOWPITCH, viewModel.uiState.value.strategy)
        assertEquals(
            listOf(PresetStrategies.SLOWPITCH),
            viewModel.uiState.value.availableStrategies
        )
    }

    @Test
    fun backToClassicGivesTheClassicStrategy() = runTest {
        advanceUntilIdle()
        viewModel.onMatchTypeSelected(MatchType.SLOWPITCH)

        viewModel.onMatchTypeSelected(MatchType.CLASSIC)

        assertEquals(MatchType.CLASSIC, viewModel.uiState.value.matchType)
        assertEquals(PresetStrategies.CLASSIC, viewModel.uiState.value.strategy)
    }

    @Test
    fun shouldUpdateExtraHitters() = runTest {
        viewModel.onExtraHittersSelected(2)

        assertEquals(2, viewModel.uiState.value.extraHitters)
    }

    @Test
    fun shouldUpdateNewTournamentAddress() = runTest {
        viewModel.onNewTournamentAddressChanged("12 Diamond Way")

        assertEquals("12 Diamond Way", viewModel.uiState.value.newTournamentAddress)
    }

    @Test
    fun shouldUpdateNewTournamentStartTime() = runTest {
        viewModel.onNewTournamentStartDateClick()
        viewModel.onDatePicked(1_700_000_000_000L)

        assertEquals(1_700_000_000_000L, viewModel.uiState.value.newTournamentStartTime)
    }

    @Test
    fun shouldUpdateNewTournamentEndTime() = runTest {
        viewModel.onNewTournamentEndDateClick()
        viewModel.onDatePicked(1_700_100_000_000L)

        assertEquals(1_700_100_000_000L, viewModel.uiState.value.newTournamentEndTime)
    }

    @Test
    fun shouldDismissDiscardSheet() = runTest {
        viewModel.onNameChanged("My lineup")
        viewModel.onCancelRequested()

        viewModel.onDiscardDismiss()

        assertFalse(viewModel.uiState.value.showDiscardSheet)
    }

    private fun buildViewModel() = LineupCreationViewModel(
        SavedStateHandle(),
        observeTournaments,
        getTeam,
        getRoster,
        createLineup,
        checkNewTournament,
        toggleRosterPlayerUseCase,
        toggleWholeRosterUseCase,
        resolveLineupEventTimeUseCase,
        HasUnsavedLineupChanges(),
        ObserveStrategies(FakeStrategyRepository()),
        clock
    )

    @Test
    fun shouldStopLoadingWhenTheRosterCannotBeRead() = runTest {
        runBlocking {
            Mockito.`when`(getRoster()).thenReturn(Result.failure(Exception("boom")))
        }

        val state = buildViewModel().uiState.value

        assertFalse(state.isLoading)
        assertTrue(state.roster.players.isEmpty())
    }

    @Test
    fun shouldKeepTheDefaultStrategyWhenTheTeamCannotBeRead() = runTest {
        runBlocking {
            Mockito.`when`(getTeam()).thenReturn(Result.failure(Exception("boom")))
        }

        assertEquals(PresetStrategies.CLASSIC, buildViewModel().uiState.value.strategy)
    }

    @Test
    fun shouldSaveANewTournamentWithItsAddress() = runTest {
        val captor = argumentCaptor<Tournament>()
        val saved = Tournament(id = 7L, name = "Cup", createdAt = 1L, startTime = 0L, endTime = 0L)
        runBlocking { Mockito.`when`(checkNewTournament(any())).thenReturn(Result.success(saved)) }
        Mockito.`when`(resolveLineupEventTimeUseCase(any(), any())).thenReturn(5L)
        viewModel.onNewTournamentNameChanged("Cup")
        viewModel.onNewTournamentAddressChanged("Stadium")

        viewModel.onAddNewTournament()
        advanceUntilIdle()

        runBlocking { Mockito.verify(checkNewTournament)(captor.capture()) }
        assertEquals("Stadium", captor.firstValue.address)
    }

    @Test
    fun shouldSaveABlankAddressAsNoAddress() = runTest {
        val captor = argumentCaptor<Tournament>()
        val saved = Tournament(id = 7L, name = "Cup", createdAt = 1L, startTime = 0L, endTime = 0L)
        runBlocking { Mockito.`when`(checkNewTournament(any())).thenReturn(Result.success(saved)) }
        Mockito.`when`(resolveLineupEventTimeUseCase(any(), any())).thenReturn(5L)
        viewModel.onNewTournamentAddressChanged("   ")

        viewModel.onAddNewTournament()
        advanceUntilIdle()

        runBlocking { Mockito.verify(checkNewTournament)(captor.capture()) }
        assertNull(captor.firstValue.address)
    }

    @Test
    fun shouldKeepTheSheetOpenWhenSavingANewTournamentFails() = runTest {
        runBlocking {
            Mockito.`when`(checkNewTournament(any())).thenReturn(Result.failure(Exception("boom")))
        }
        viewModel.onNewTournamentSheetOpen()
        viewModel.onNewTournamentNameChanged("Cup")
        val events = mutableListOf<LineupCreationEvent>()
        val job = launch { viewModel.events.collect { events.add(it) } }

        viewModel.onAddNewTournament()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.showNewTournamentSheet)
        assertNull(state.selectedTournament)
        assertNull(state.newTournamentError)
        assertEquals(listOf(NewTournamentSaveFailed), events)
        job.cancel()
    }

    @Test
    fun shouldShowAnEmptyNameErrorInTheNewTournamentSheet() = runTest {
        runBlocking {
            Mockito.`when`(checkNewTournament(any()))
                .thenReturn(Result.failure(TournamentNameEmptyException()))
        }
        viewModel.onNewTournamentSheetOpen()

        viewModel.onAddNewTournament()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.showNewTournamentSheet)
        assertEquals(NewTournamentError.NameEmpty, state.newTournamentError)
    }

    @Test
    fun shouldShowATakenNameErrorInTheNewTournamentSheet() = runTest {
        runBlocking {
            Mockito.`when`(checkNewTournament(any()))
                .thenReturn(Result.failure(AlreadyExistingTournamentException()))
        }
        viewModel.onNewTournamentSheetOpen()
        viewModel.onNewTournamentNameChanged("Cup")

        viewModel.onAddNewTournament()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.showNewTournamentSheet)
        assertEquals(NewTournamentError.NameTaken, state.newTournamentError)
    }

    @Test
    fun shouldShowAnEndBeforeStartErrorUntilADateIsPickedAgain() = runTest {
        // Refused by CheckNewTournament, it used to go to the log only: Add did nothing visible.
        runBlocking {
            Mockito.`when`(checkNewTournament(any()))
                .thenReturn(Result.failure(TournamentEndBeforeStartException()))
        }
        viewModel.onNewTournamentSheetOpen()
        viewModel.onNewTournamentNameChanged("Cup")

        viewModel.onAddNewTournament()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.showNewTournamentSheet)
        assertEquals(NewTournamentError.EndBeforeStart, viewModel.uiState.value.newTournamentError)

        viewModel.onNewTournamentEndDateClick()
        viewModel.onDatePicked(1_700_100_000_000L)

        assertEquals(null, viewModel.uiState.value.newTournamentError)
    }

    @Test
    fun shouldClearTheNewTournamentErrorOnceTheNameIsEdited() = runTest {
        runBlocking {
            Mockito.`when`(checkNewTournament(any()))
                .thenReturn(Result.failure(AlreadyExistingTournamentException()))
        }
        viewModel.onNewTournamentSheetOpen()
        viewModel.onNewTournamentNameChanged("Cup")
        viewModel.onAddNewTournament()
        advanceUntilIdle()

        viewModel.onNewTournamentNameChanged("Cup 2")

        assertNull(viewModel.uiState.value.newTournamentError)
    }

    @Test
    fun shouldNotCarryANewTournamentErrorIntoTheNextSheet() = runTest {
        runBlocking {
            Mockito.`when`(checkNewTournament(any()))
                .thenReturn(Result.failure(TournamentNameEmptyException()))
        }
        viewModel.onNewTournamentSheetOpen()
        viewModel.onAddNewTournament()
        advanceUntilIdle()
        viewModel.onNewTournamentSheetDismiss()

        viewModel.onNewTournamentSheetOpen()

        assertNull(viewModel.uiState.value.newTournamentError)
    }

    @Test
    fun shouldRequestDiscardConfirmationWhenATournamentWasPicked() = runTest {
        Mockito.`when`(resolveLineupEventTimeUseCase(any(), any())).thenReturn(5L)
        viewModel.onTournamentSelected(
            Tournament(id = 7L, name = "Cup", createdAt = 1L, startTime = 0L, endTime = 0L)
        )

        assertFalse(viewModel.onCancelRequested())
        assertTrue(viewModel.uiState.value.showDiscardSheet)
    }

    @Test
    fun shouldSaveTheLineupUnderTheSelectedTournament() = runTest {
        val captor = argumentCaptor<Lineup>()
        Mockito.`when`(resolveLineupEventTimeUseCase(any(), any())).thenReturn(5L)
        runBlocking {
            Mockito.`when`(createLineup(any(), any(), anyOrNull()))
                .thenReturn(Result.success(Lineup(id = 3L)))
        }
        viewModel.onTournamentSelected(
            Tournament(id = 7L, name = "Cup", createdAt = 1L, startTime = 0L, endTime = 0L)
        )

        viewModel.onSaveClick()
        advanceUntilIdle()

        runBlocking { Mockito.verify(createLineup)(captor.capture(), any(), anyOrNull()) }
        assertEquals(7L, captor.firstValue.tournamentId)
    }

    @Test
    fun shouldFlagNoFieldWhenSavingFailsForAnotherReason() = runTest {
        runBlocking {
            Mockito.`when`(createLineup(any(), any(), anyOrNull()))
                .thenReturn(Result.failure(IllegalStateException("db error")))
        }

        val events = mutableListOf<LineupCreationEvent>()
        val job = launch { viewModel.events.collect { events.add(it) } }

        viewModel.onSaveClick()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.nameError)
        assertFalse(viewModel.uiState.value.tournamentError)
        assertEquals(listOf(LineupSaveFailed), events)
        job.cancel()
    }

    private fun viewModelWith(handle: SavedStateHandle) = LineupCreationViewModel(
        handle,
        observeTournaments,
        getTeam,
        getRoster,
        createLineup,
        checkNewTournament,
        ToggleRosterPlayer(),
        toggleWholeRosterUseCase,
        resolveLineupEventTimeUseCase,
        HasUnsavedLineupChanges(),
        ObserveStrategies(FakeStrategyRepository()),
        clock
    )

    @Test
    fun shouldRestoreEveryChoiceAfterTheProcessWasKilled() = runTest {
        val handle = SavedStateHandle()
        val tournament =
            Tournament(id = 7L, name = "Cup", createdAt = 1L, startTime = 0L, endTime = 0L)
        val roster = TeamRosterSummary(Constants.STATUS_ALL, listOf(player(1L), player(2L)))
        runBlocking { Mockito.`when`(getRoster()).thenReturn(Result.success(roster)) }
        Mockito.`when`(resolveLineupEventTimeUseCase(any(), any())).thenReturn(5L)
        viewModelWith(handle).apply {
            onNameChanged("Scrimmage")
            onTournamentSelected(tournament)
            onMatchTypeSelected(MatchType.SLOWPITCH)
            onExtraHittersSelected(2)
            onRosterPlayerToggled(1, false)
        }

        val state = viewModelWith(handle).uiState.value

        assertEquals("Scrimmage", state.name)
        assertEquals(7L, state.selectedTournament?.id)
        assertEquals(5L, state.eventTimeInMillis)
        assertEquals(MatchType.SLOWPITCH, state.matchType)
        assertEquals(PresetStrategies.SLOWPITCH, state.strategy)
        assertEquals(2, state.extraHitters)
        assertEquals(listOf(true, false), state.roster.players.map { it.status })
        assertEquals(Constants.STATUS_PARTIAL, state.roster.status)
    }

    @Test
    fun shouldUseTheTeamsDefaultStrategyWithoutASavedForm() = runTest {
        runBlocking {
            val team = Team(id = 1L, name = "B5", type = TeamType.BASEBALL_5.id)
            Mockito.`when`(getTeam()).thenReturn(Result.success(team))
        }

        assertEquals(
            PresetStrategies.BASEBALL_5,
            viewModelWith(SavedStateHandle()).uiState.value.strategy
        )
    }

    private companion object {
        const val NOW = 1_760_000_000_000L
    }

    @Test
    fun shouldCreateTheLineupOnceOnADoubleTap() = runTest {
        runBlocking {
            Mockito.`when`(createLineup(any(), any(), anyOrNull()))
                .thenReturn(Result.success(Lineup(id = 3L)))
        }

        viewModel.onSaveClick()
        viewModel.onSaveClick()
        advanceUntilIdle()

        runBlocking { Mockito.verify(createLineup, Mockito.times(1))(any(), any(), anyOrNull()) }
    }

    @Test
    fun shouldSaveAgainAfterAFailure() = runTest {
        runBlocking {
            Mockito.`when`(createLineup(any(), any(), anyOrNull()))
                .thenReturn(
                    Result.failure(
                        LineupIncompleteException(nameMissing = true, tournamentMissing = false)
                    )
                )
        }

        viewModel.onSaveClick()
        viewModel.onSaveClick()
        advanceUntilIdle()

        runBlocking { Mockito.verify(createLineup, Mockito.times(2))(any(), any(), anyOrNull()) }
    }
}
