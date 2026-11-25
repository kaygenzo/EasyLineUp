/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.usecases

import com.telen.easylineup.domain.ports.DispatcherProvider
import com.telen.easylineup.domain.ports.StoredImages
import com.telen.easylineup.domain.ports.TransactionRunner
import com.telen.easylineup.domain.ports.repository.PlayerRepository
import com.telen.easylineup.domain.ports.repository.TeamRepository
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/**
 * Copies into the app the photos picked before it kept its own copies, still links to the
 * gallery's files, and points their players and teams at the copies. A photo that can't be read
 * any more keeps its link. Returns how many photos were copied.
 */
class CopyGalleryImages(
    private val playerRepo: PlayerRepository,
    private val teamRepo: TeamRepository,
    private val storedImages: StoredImages,
    private val transactionRunner: TransactionRunner,
    private val dispatchers: DispatcherProvider
) {
    suspend operator fun invoke(): Int = withContext(dispatchers.io()) {
        val images = playerRepo.getPlayers().map { it.image } +
            teamRepo.getTeams().map { it.image }
        val links = images.filterNotNull().filter { it.startsWith(GALLERY_SCHEME) }.distinct()
        links.count { link ->
            ensureActive()
            val copy = storedImages.copyIn(link)
            if (copy != null) {
                replace(link, copy)
            }
            copy != null
        }
    }

    /** Reads the rows again: copying takes time, and the user may have edited them meanwhile. */
    private suspend fun replace(link: String, copy: String) = transactionRunner.inTransaction {
        val players = playerRepo.getPlayers().filter { it.image == link }
        if (players.isNotEmpty()) {
            playerRepo.updatePlayersWithRowCount(players.map { it.copy(image = copy) })
        }
        val teams = teamRepo.getTeams().filter { it.image == link }
        if (teams.isNotEmpty()) {
            teamRepo.updateTeams(teams.map { it.copy(image = copy) })
        }
    }

    private companion object {
        const val GALLERY_SCHEME = "content://"
    }
}
