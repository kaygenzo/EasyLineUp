package com.telen.easylineup.domain.ports

interface StringResourcesProvider {
    fun positionShortNames(teamType: Int): Array<String>
    fun unknownPlayerName(): String
}
