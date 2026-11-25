/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain

import com.telen.easylineup.domain.model.Player
import com.telen.easylineup.domain.model.Team
import com.telen.easylineup.domain.ports.StoredImage
import com.telen.easylineup.domain.ports.StoredImages
import com.telen.easylineup.domain.ports.repository.PlayerRepository
import com.telen.easylineup.domain.ports.repository.TeamRepository
import com.telen.easylineup.domain.usecases.DeleteOrphanImages
import com.telen.easylineup.domain.usecases.DeleteOrphanImages.Companion.GRACE_PERIOD_MILLIS
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.Mockito
import org.mockito.junit.MockitoJUnitRunner

@RunWith(MockitoJUnitRunner::class)
internal class DeleteOrphanImagesTests {
    @Mock lateinit var playerRepo: PlayerRepository
    @Mock lateinit var teamRepo: TeamRepository
    private val store = FakeStoredImages()
    private lateinit var deleteOrphanImages: DeleteOrphanImages

    private val old = TEST_NOW - GRACE_PERIOD_MILLIS - 1

    @Before
    fun init() {
        deleteOrphanImages = DeleteOrphanImages(
            playerRepo,
            teamRepo,
            store,
            fixedClock(),
            testDispatcherProvider()
        )
    }

    @Test
    fun deletesOnlyTheOldPhotosNobodyPointsAt() = runTest {
        store.images += listOf(
            StoredImage("file:///player.jpg", old),
            StoredImage("file:///team.png", old),
            StoredImage("file:///orphan.jpg", old)
        )
        Mockito.`when`(playerRepo.getPlayers())
            .thenReturn(listOf(player("file:///player.jpg"), player(null)))
        Mockito.`when`(teamRepo.getTeams()).thenReturn(listOf(team("file:///team.png")))

        assertEquals(1, deleteOrphanImages())
        assertEquals(
            listOf("file:///player.jpg", "file:///team.png"),
            store.images.map { it.uri }
        )
    }

    @Test
    fun keepsAnOrphanStoredWithinTheGracePeriod() = runTest {
        store.images += listOf(
            StoredImage("file:///just-picked.jpg", TEST_NOW - GRACE_PERIOD_MILLIS + 1),
            StoredImage("file:///at-the-limit.jpg", TEST_NOW - GRACE_PERIOD_MILLIS)
        )
        Mockito.`when`(playerRepo.getPlayers()).thenReturn(emptyList())
        Mockito.`when`(teamRepo.getTeams()).thenReturn(emptyList())

        assertEquals(0, deleteOrphanImages())
        assertEquals(2, store.images.size)
    }

    @Test
    fun keepsAPhotoStillPointedAtByItsPathInAnotherFolder() = runTest {
        store.images += StoredImage("file:///new/files/images/abc.jpg", old)
        Mockito.`when`(playerRepo.getPlayers())
            .thenReturn(listOf(player("file:///old/files/images/abc.jpg")))
        Mockito.`when`(teamRepo.getTeams()).thenReturn(emptyList())

        assertEquals(0, deleteOrphanImages())
        assertEquals(1, store.images.size)
    }

    @Test
    fun deletesNothingWhenNothingIsStored() = runTest {
        Mockito.`when`(playerRepo.getPlayers()).thenReturn(listOf(player("content://gallery/1")))
        Mockito.`when`(teamRepo.getTeams()).thenReturn(emptyList())

        assertEquals(0, deleteOrphanImages())
    }

    @Test
    fun countsOnlyTheDeletionsThatWorked() = runTest {
        store.images += StoredImage("file:///locked.jpg", old)
        store.failing += "file:///locked.jpg"
        Mockito.`when`(playerRepo.getPlayers()).thenReturn(emptyList())
        Mockito.`when`(teamRepo.getTeams()).thenReturn(emptyList())

        assertEquals(0, deleteOrphanImages())
    }

    private fun player(image: String?) =
        Player(teamId = 1, name = "P", shirtNumber = 1, licenseNumber = "1", image = image)

    private fun team(image: String?) = Team(1, "T", image, 0, true)

    private class FakeStoredImages : StoredImages {
        val images = mutableListOf<StoredImage>()
        val failing = mutableSetOf<String>()

        override fun copyIn(uri: String): String? = null

        override fun list(): List<StoredImage> = images.toList()

        override fun delete(uri: String): Boolean {
            if (uri in failing) {
                return false
            }
            return images.removeAll { it.uri == uri }
        }
    }
}
