package com.telen.easylineup.domain.ports

/**
 * The localized texts the domain rules need.
 */
interface StringResourcesProvider {
    /**
     * Returns the short names of the field positions, such as "P" or "SS".
     *
     * @param teamType the id of a [com.telen.easylineup.domain.model.TeamType]
     * @return the names, indexed by the ordinal of
     *   [com.telen.easylineup.domain.model.FieldPosition]
     */
    fun positionShortNames(teamType: Int): Array<String>

    /**
     * Returns the name to show for a player whose own name is not known.
     *
     * @return the localized name
     */
    fun unknownPlayerName(): String
}
