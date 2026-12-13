/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.model

/**
 * @property id
 * @property position
 */
enum class TeamType(val id: Int, val position: Int) {
    UNKNOWN(0, -1),
    BASEBALL(1, 0),
    SOFTBALL(2, 1),
    BASEBALL_5(3, 2),
    ;

    companion object {
        fun getTypeById(id: Int): TeamType {
            entries.forEach {
                if (it.id == id) {
                    return it
                }
            }
            return UNKNOWN
        }
    }
}
