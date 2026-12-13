/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain

import com.telen.easylineup.domain.usecases.ApplyRosterToLineup
import com.telen.easylineup.domain.usecases.AssignPlayerFieldPosition
import com.telen.easylineup.domain.usecases.CheckHashData
import com.telen.easylineup.domain.usecases.CheckNewTournament
import com.telen.easylineup.domain.usecases.CheckTeam
import com.telen.easylineup.domain.usecases.ToggleWholeRoster
import com.telen.easylineup.domain.usecases.CopyGalleryImages
import com.telen.easylineup.domain.usecases.CreateDashboardTiles
import com.telen.easylineup.domain.usecases.CreateLineup
import com.telen.easylineup.domain.usecases.DecodePlayerSideFlag
import com.telen.easylineup.domain.usecases.DeleteAllData
import com.telen.easylineup.domain.usecases.DeleteLineup
import com.telen.easylineup.domain.usecases.DeleteOrphanImages
import com.telen.easylineup.domain.usecases.DeleteOrphanStrategies
import com.telen.easylineup.domain.usecases.DeletePlayer
import com.telen.easylineup.domain.usecases.DeletePlayerFieldPosition
import com.telen.easylineup.domain.usecases.DeleteTeam
import com.telen.easylineup.domain.usecases.DeleteTournamentLineups
import com.telen.easylineup.domain.usecases.EncodePlayerSideFlag
import com.telen.easylineup.domain.usecases.ExportData
import com.telen.easylineup.domain.usecases.GenerateExportFileName
import com.telen.easylineup.domain.usecases.GetAllTeams
import com.telen.easylineup.domain.usecases.GetBattersState
import com.telen.easylineup.domain.usecases.GetDashboardTiles
import com.telen.easylineup.domain.usecases.GetLineupStrategy
import com.telen.easylineup.domain.usecases.IsTeamTypeChangeAffectingLineups
import com.telen.easylineup.domain.usecases.GetDpAndFlexFromPlayersInField
import com.telen.easylineup.domain.usecases.GetLineupById
import com.telen.easylineup.domain.usecases.GetListAvailablePlayersForSelection
import com.telen.easylineup.domain.usecases.GetMostPlayedPosition
import com.telen.easylineup.domain.usecases.GetOnlyPlayersInField
import com.telen.easylineup.domain.usecases.GetPlayer
import com.telen.easylineup.domain.usecases.GetPlayers
import com.telen.easylineup.domain.usecases.GetPlayingTimeSummary
import com.telen.easylineup.domain.usecases.GetPositionsSummaryForPlayer
import com.telen.easylineup.domain.usecases.GetRoster
import com.telen.easylineup.domain.usecases.GetShirtNumberHistory
import com.telen.easylineup.domain.usecases.GetSubstituteBattingSlots
import com.telen.easylineup.domain.usecases.GetTeam
import com.telen.easylineup.domain.usecases.GetTournamentDisplayStart
import com.telen.easylineup.domain.usecases.GetTournamentMapLink
import com.telen.easylineup.domain.usecases.GetTournamentPlayerStats
import com.telen.easylineup.domain.usecases.GetTournamentPlayerStatsWithProfiles
import com.telen.easylineup.domain.usecases.HasUnsavedLineupChanges
import com.telen.easylineup.domain.usecases.HasUnsavedLineupEdits
import com.telen.easylineup.domain.usecases.ImportData
import com.telen.easylineup.domain.usecases.SeedDemoData
import com.telen.easylineup.domain.usecases.IsEmailValid
import com.telen.easylineup.domain.usecases.IsExtraHittersUnlimited
import com.telen.easylineup.domain.usecases.IsPlayingTimeUnderused
import com.telen.easylineup.domain.usecases.IsValidPhoneNumber
import com.telen.easylineup.domain.usecases.ObserveAllTournamentsWithLineups
import com.telen.easylineup.domain.usecases.ObserveCurrentTeam
import com.telen.easylineup.domain.usecases.ObserveDashboardTiles
import com.telen.easylineup.domain.usecases.ObserveLineupById
import com.telen.easylineup.domain.usecases.ObservePlayer
import com.telen.easylineup.domain.usecases.ObservePlayerNumberOverlays
import com.telen.easylineup.domain.usecases.ObservePlayers
import com.telen.easylineup.domain.usecases.ObserveTeamPlayersAndMaybePositionsForLineup
import com.telen.easylineup.domain.usecases.ObserveTournaments
import com.telen.easylineup.domain.usecases.ObserveStrategies
import com.telen.easylineup.domain.usecases.OverrideRosterPlayerNumber
import com.telen.easylineup.domain.usecases.ResolveLineupEventTime
import com.telen.easylineup.domain.usecases.SaveBattingOrderAndPositions
import com.telen.easylineup.domain.usecases.SaveCurrentTeam
import com.telen.easylineup.domain.usecases.SaveDpAndFlex
import com.telen.easylineup.domain.usecases.SaveLineupChanges
import com.telen.easylineup.domain.usecases.SaveLineupDraft
import com.telen.easylineup.domain.usecases.SavePlayer
import com.telen.easylineup.domain.usecases.SavePlayerNumberOverlay
import com.telen.easylineup.domain.usecases.SaveTeam
import com.telen.easylineup.domain.usecases.SaveTournament
import com.telen.easylineup.domain.usecases.SetLineupMode
import com.telen.easylineup.domain.usecases.SortPlayers
import com.telen.easylineup.domain.usecases.SortPlayersByPlayingTime
import com.telen.easylineup.domain.usecases.SortSubstitutesForDisplay
import com.telen.easylineup.domain.usecases.StorePickedImage
import com.telen.easylineup.domain.usecases.SwapBattersOrder
import com.telen.easylineup.domain.usecases.SwitchPlayersPosition
import com.telen.easylineup.domain.usecases.ToggleFavoritePosition
import com.telen.easylineup.domain.usecases.ToggleRosterPlayer
import com.telen.easylineup.domain.usecases.UpdateLineup
import com.telen.easylineup.domain.usecases.UpdateLineupRoster
import com.telen.easylineup.domain.usecases.UpdatePlayersWithBatters
import com.telen.easylineup.domain.usecases.UpdatePlayersWithLineupMode
import org.koin.dsl.module

object DomainModule {
    val domainModules = module {
        single { GetTeam(get(), get()) }
        single { GetAllTeams(get(), get()) }
        single { SaveCurrentTeam(get(), get()) }
        single { GetDashboardTiles(get(), get(), get(), get(), get(), get(), get(), get()) }
        single { ObserveDashboardTiles(get(), get(), get(), get()) }
        single { CreateDashboardTiles(get(), get()) }
        single { CreateLineup(get(), get(), get(), get(), get(), get(), get()) }
        single { ObserveAllTournamentsWithLineups(get(), get(), get()) }
        single { DeleteTournamentLineups(get(), get(), get(), get(), get(), get()) }
        single { GetPlayer(get(), get()) }
        single { DeletePlayer(get(), get(), get()) }
        single { SavePlayer(get(), get(), get(), get(), get()) }
        single { GetPositionsSummaryForPlayer(get(), get()) }
        single { GetPlayers(get(), get(), get()) }
        single { ObservePlayer(get()) }
        single { ObservePlayers(get()) }
        single { ObservePlayerNumberOverlays(get()) }
        single { SaveTeam(get(), get(), get(), get(), get(), get()) }
        single { CheckTeam(get()) }
        single { ObserveCurrentTeam(get()) }
        single { AssignPlayerFieldPosition(get(), get()) }
        single { DeletePlayerFieldPosition(get()) }
        single { GetListAvailablePlayersForSelection(get()) }
        single { SaveBattingOrderAndPositions(get(), get(), get(), get(), get()) }
        single { IsTeamTypeChangeAffectingLineups(get(), get()) }
        single { DeleteLineup(get(), get(), get()) }
        single { DeleteOrphanStrategies(get(), get()) }
        single { GetLineupStrategy(get(), get()) }
        single { ObserveStrategies(get()) }
        single { SetLineupMode(get(), get(), get()) }
        single { UpdatePlayersWithLineupMode(get()) }
        single { GetRoster(get(), get(), get(), get(), get()) }
        single { ApplyRosterToLineup(get()) }
        single { UpdateLineupRoster(get(), get(), get(), get(), get(), get(), get()) }
        single { DeleteTeam(get(), get(), get()) }
        single { SwitchPlayersPosition(get(), get()) }
        single { DeleteAllData(get(), get(), get(), get()) }
        single { DeleteOrphanImages(get(), get(), get(), get(), get()) }
        single { CopyGalleryImages(get(), get(), get(), get(), get()) }
        single { StorePickedImage(get(), get()) }
        single { GetTournamentPlayerStats(get(), get(), get(), get()) }
        single { CheckHashData(get(), get(), get(), get(), get(), get(), get()) }
        single { ExportData(get(), get(), get(), get(), get(), get(), get(), get(), get()) }
        single { ImportData(get(), get(), get(), get(), get(), get(), get(), get(), get()) }
        single { SeedDemoData(get(), get(), get(), get(), get()) }
        single { GetOnlyPlayersInField(get()) }
        single { GetDpAndFlexFromPlayersInField(get(), get()) }
        single { SaveDpAndFlex(get()) }
        single { SavePlayerNumberOverlay(get(), get(), get()) }
        single { GetShirtNumberHistory(get(), get(), get(), get()) }
        single { IsEmailValid() }
        single { IsValidPhoneNumber(get()) }
        single { GetBattersState(get(), get()) }
        single { UpdateLineup(get(), get(), get()) }
        single { SaveLineupChanges(get(), get(), get(), get(), get()) }
        single { SaveLineupDraft(get(), get(), get(), get()) }
        single { UpdatePlayersWithBatters(get()) }
        single { CheckNewTournament(get(), get(), get()) }
        single { SaveTournament(get(), get(), get(), get()) }
        single { GetTournamentMapLink(get(), get()) }
        single { ObserveTournaments(get(), get()) }
        single { ObserveLineupById(get()) }
        single { GetLineupById(get(), get()) }
        single { ObserveTeamPlayersAndMaybePositionsForLineup(get()) }
        single { ToggleRosterPlayer() }
        single { ToggleWholeRoster() }
        single { OverrideRosterPlayerNumber() }
        single { ResolveLineupEventTime(get()) }
        single { HasUnsavedLineupChanges() }
        single { HasUnsavedLineupEdits() }
        single { ToggleFavoritePosition() }
        single { EncodePlayerSideFlag() }
        single { DecodePlayerSideFlag() }
        single { SortPlayers() }
        single { IsExtraHittersUnlimited() }
        single { GetSubstituteBattingSlots(get()) }
        single { GetTournamentDisplayStart() }
        single { GetTournamentPlayerStatsWithProfiles(get(), get()) }
        single { GenerateExportFileName(get()) }
        single { GetPlayingTimeSummary() }
        single { IsPlayingTimeUnderused() }
        single { SortPlayersByPlayingTime() }
        single { SwapBattersOrder() }
        single { SortSubstitutesForDisplay() }
        single { GetMostPlayedPosition() }
    }
}
