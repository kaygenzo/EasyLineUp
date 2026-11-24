/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.usecases

import com.telen.easylineup.domain.ports.Clock
import com.telen.easylineup.domain.ports.DispatcherProvider
import com.telen.easylineup.domain.ports.StoredImages
import com.telen.easylineup.domain.ports.repository.PlayerRepository
import com.telen.easylineup.domain.ports.repository.TeamRepository
import kotlinx.coroutines.withContext

/**
 * Deletes the stored photos no player or team points at any more: replaced, or their player or
 * team deleted. A photo stored less than [GRACE_PERIOD_MILLIS] ago is kept even so: it may be
 * one just picked in a form not saved yet, or brought by an import still being previewed.
 * Returns how many were deleted.
 */
class DeleteOrphanImages(
    private val playerRepo: PlayerRepository,
    private val teamRepo: TeamRepository,
    private val storedImages: StoredImages,
    private val clock: Clock,
    private val dispatchers: DispatcherProvider
) {
    suspend operator fun invoke(): Int = withContext(dispatchers.io()) {
        val referenced = buildSet {
            playerRepo.getPlayers().mapNotNullTo(this) { it.image }
            teamRepo.getTeams().mapNotNullTo(this) { it.image }
        }
        val oldEnough = clock.nowMillis() - GRACE_PERIOD_MILLIS
        storedImages.list()
            .filter { it.uri !in referenced && it.modifiedMillis < oldEnough }
            .count { storedImages.delete(it.uri) }
    }

    companion object {
        const val GRACE_PERIOD_MILLIS = 24L * 60 * 60 * 1000
    }
}
