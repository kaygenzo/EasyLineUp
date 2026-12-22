/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.ports

/**
 * Runs several repository writes as one database transaction.
 *
 * Readers observing the database see a single change once the transaction ends, instead of every
 * intermediate write. Calls nest: a use case running inside another one's transaction joins it
 * rather than opening a second one.
 */
interface TransactionRunner {
    /**
     * Runs [block] in a transaction: either all its writes land or, if it throws, none do.
     *
     * @param T the type of the result
     * @param block the reads and writes to run
     * @return the result of [block]
     * @throws Throwable whatever [block] throws, a coroutine cancellation included, once its writes
     *   are rolled back
     */
    suspend fun <T> inTransaction(block: suspend () -> T): T
}
