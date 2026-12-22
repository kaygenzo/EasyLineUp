/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.ports

import kotlinx.coroutines.CoroutineDispatcher

/**
 * The coroutine dispatchers, injected so tests can replace them.
 */
interface DispatcherProvider {
    /**
     * Returns the dispatcher for blocking work: database, files, network.
     *
     * @return the I/O dispatcher
     */
    fun io(): CoroutineDispatcher

    /**
     * Returns the dispatcher for work on the UI thread.
     *
     * @return the main dispatcher
     */
    fun main(): CoroutineDispatcher

    /**
     * Returns the dispatcher for CPU-intensive work.
     *
     * @return the default dispatcher
     */
    fun default(): CoroutineDispatcher
}
