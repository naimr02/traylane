package com.naimr02.traylane.web

import kotlinx.coroutines.delay

const val IDLE_LIMIT_MILLIS = 30 * 60_000L
const val SESSION_LIMIT_MILLIS = 8 * 60 * 60_000L
private const val CHECK_INTERVAL_MILLIS = 60_000L

/**
 * Returns the reason once the server has gone unused for [IDLE_LIMIT_MILLIS] or has run for
 * [SESSION_LIMIT_MILLIS]. [clock] must keep counting while the phone sleeps. [pause] does not, so
 * it is kept short and the time is read again after each one.
 */
suspend fun awaitAutoStop(
    clients: ClientTracker,
    clock: () -> Long,
    pause: suspend (Long) -> Unit = { delay(it) },
): WebServerError {
    val started = clock()
    while (true) {
        val now = clock()
        val sessionLeft = started + SESSION_LIMIT_MILLIS - now
        val idleLeft = clients.idleSince()?.let { it + IDLE_LIMIT_MILLIS - now } ?: Long.MAX_VALUE
        if (sessionLeft <= 0) return WebServerError.SESSION_LIMIT
        if (idleLeft <= 0) return WebServerError.IDLE
        pause(minOf(sessionLeft, idleLeft, CHECK_INTERVAL_MILLIS))
    }
}
