package com.telen.easylineup.domain.ports

import com.telen.easylineup.domain.model.GeoLocation

/**
 * Turns addresses into coordinates.
 */
interface GeocodingProvider {
    /**
     * Looks up the coordinates of an address.
     *
     * @param address the address, as typed by the user
     * @return the coordinates of the best match, or null if there is none, [address] is blank, or
     *   the lookup is unavailable (no geocoding service, no network)
     */
    suspend fun getLocationFromAddress(address: String): GeoLocation?
}
