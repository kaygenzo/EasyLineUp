/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain

import com.telen.easylineup.domain.model.Player
import com.telen.easylineup.domain.model.Team
import com.telen.easylineup.domain.ports.StoredImages
import com.telen.easylineup.domain.ports.repository.PlayerRepository
import com.telen.easylineup.domain.ports.repository.TeamRepository
import com.telen.easylineup.domain.usecases.CopyGalleryImages
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.Mockito
import org.mockito.junit.MockitoJUnitRunner
import org.mockito.kotlin.any
import org.mockito.kotlin.never
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

@RunWith(MockitoJUnitRunner::class)
internal class CopyGalleryImagesTests {
    @Mock lateinit var playerRepo: PlayerRepository
    @Mock lateinit var teamRepo: TeamRepository
    @Mock lateinit var storedImages: StoredImages
    private val transactionRunner = TestTransactionRunner()
    private lateinit var copyGalleryImages: CopyGalleryImages

    private val link = "content://gallery/1"
    private val copy = "file:///images/1.jpg"

    @Before
    fun init() {
        copyGalleryImages = CopyGalleryImages(
            playerRepo,
            teamRepo,
            storedImages,
            transactionRunner,
            testDispatcherProvider()
        )
    }

    private fun player(id: Long, image: String?) = Player(
        id = id,
        teamId = 1,
        name = "P$id",
        shirtNumber = 1,
        licenseNumber = "1",
        image = image,
        hash = "player-$id"
    )

    private fun team(image: String?) = Team(1, "T", image, 0, true, hash = "team")

    @Test
    fun pointsEveryPlayerAndTeamOfALinkAtItsOneCopy() = runTest {
        whenever(playerRepo.getPlayers())
            .thenReturn(listOf(player(1, link), player(2, link), player(3, null)))
        whenever(teamRepo.getTeams()).thenReturn(listOf(team(link)))
        whenever(storedImages.copyIn(link)).thenReturn(copy)

        assertEquals(1, copyGalleryImages())

        verify(storedImages, times(1)).copyIn(link)
        verify(playerRepo).updatePlayersWithRowCount(listOf(player(1, copy), player(2, copy)))
        verify(teamRepo).updateTeams(listOf(team(copy)))
        assertEquals(1, transactionRunner.transactions)
    }

    @Test
    fun leavesTheAppsOwnCopiesAndWebLinksAlone() = runTest {
        whenever(playerRepo.getPlayers())
            .thenReturn(listOf(player(1, copy), player(2, "https://example.com/a.jpg")))
        whenever(teamRepo.getTeams()).thenReturn(listOf(team(null)))

        assertEquals(0, copyGalleryImages())

        verify(storedImages, never()).copyIn(any())
    }

    @Test
    fun keepsTheLinkOfAPhotoThatCannotBeRead() = runTest {
        whenever(playerRepo.getPlayers()).thenReturn(listOf(player(1, link)))
        whenever(teamRepo.getTeams()).thenReturn(emptyList())
        whenever(storedImages.copyIn(link)).thenReturn(null)

        assertEquals(0, copyGalleryImages())

        verify(playerRepo, never()).updatePlayersWithRowCount(any())
    }

    @Test
    fun keepsAnEditMadeWhileThePhotoWasBeingCopied() = runTest {
        val renamed = player(1, link).copy(name = "Renamed meanwhile")
        whenever(playerRepo.getPlayers())
            .thenReturn(listOf(player(1, link), player(2, link)))
            .thenReturn(listOf(renamed, player(2, "file:///images/other.jpg")))
        whenever(teamRepo.getTeams()).thenReturn(emptyList())
        whenever(storedImages.copyIn(link)).thenReturn(copy)

        copyGalleryImages()

        verify(playerRepo).updatePlayersWithRowCount(listOf(renamed.copy(image = copy)))
    }
}
