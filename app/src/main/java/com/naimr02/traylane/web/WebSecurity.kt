package com.naimr02.traylane.web

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update
import java.security.MessageDigest
import java.security.SecureRandom

private const val TOKEN_BYTES = 32
private const val MAX_SESSIONS = 32

private fun digest(value: String): ByteArray =
    MessageDigest.getInstance("SHA-256").digest(value.toByteArray())

/** Compares fixed-length digests, so timing reveals neither content nor length. */
fun isPasswordMatch(candidate: String, expected: String): Boolean =
    MessageDigest.isEqual(digest(candidate), digest(expected))

/** In-memory sessions. Each one ends when the password it was created with changes. */
class SessionStore(private val random: SecureRandom = SecureRandom()) {
    private val sessions = LinkedHashMap<String, ByteArray>()
    private val mutableRemovals = MutableStateFlow(0)

    /** Changes whenever a session ends, so open streams can check whether theirs still counts. */
    val removals: StateFlow<Int> = mutableRemovals.asStateFlow()

    @Synchronized
    fun create(password: String): String {
        if (sessions.size >= MAX_SESSIONS) remove(sessions.keys.first())
        val bytes = ByteArray(TOKEN_BYTES).also(random::nextBytes)
        val token = bytes.joinToString("") { "%02x".format(it.toInt() and 0xFF) }
        sessions[token] = digest(password)
        return token
    }

    @Synchronized
    fun isValid(token: String?, password: String): Boolean {
        val created = sessions[token ?: return false] ?: return false
        return MessageDigest.isEqual(created, digest(password))
    }

    @Synchronized
    fun remove(token: String?) {
        if (token != null && sessions.remove(token) != null) mutableRemovals.update { it + 1 }
    }
}

sealed interface LoginAttempt {
    data object Accepted : LoginAttempt
    data object Rejected : LoginAttempt
    data class Locked(val retryAfterSeconds: Long) : LoginAttempt
}

/**
 * Five wrong passwords lock an address for 30 seconds, doubling up to 15 minutes. A second limit
 * covers guessing from many addresses at once.
 */
class LoginRateLimiter(private val clock: () -> Long) {
    private class Record(var failures: Int = 0, var lockouts: Int = 0, var lockedUntil: Long = 0L)

    private val records = HashMap<String, Record>()
    private val recentFailures = ArrayDeque<Long>()
    private var globalLockedUntil = 0L

    /** The check, the verification and the bookkeeping run as one step, so parallel guesses count. */
    @Synchronized
    fun attempt(address: String, verify: () -> Boolean): LoginAttempt {
        val now = clock()
        val record = records.getOrPut(address) { Record() }
        val lockedUntil = maxOf(record.lockedUntil, globalLockedUntil)
        if (now < lockedUntil) return LoginAttempt.Locked((lockedUntil - now + 999) / 1000)
        if (verify()) {
            records.remove(address)
            return LoginAttempt.Accepted
        }
        record.failures++
        if (record.failures >= MAX_FAILURES) {
            record.failures = 0
            record.lockedUntil = now + minOf(FIRST_LOCK_MILLIS shl record.lockouts, MAX_LOCK_MILLIS)
            record.lockouts = minOf(record.lockouts + 1, MAX_DOUBLINGS)
        }
        recentFailures.addLast(now)
        while (recentFailures.first() <= now - GLOBAL_WINDOW_MILLIS) recentFailures.removeFirst()
        if (recentFailures.size >= GLOBAL_MAX_FAILURES) {
            globalLockedUntil = now + GLOBAL_LOCK_MILLIS
            recentFailures.clear()
        }
        return LoginAttempt.Rejected
    }

    private companion object {
        const val MAX_FAILURES = 5
        const val FIRST_LOCK_MILLIS = 30_000L
        const val MAX_LOCK_MILLIS = 15 * 60_000L
        const val MAX_DOUBLINGS = 5
        const val GLOBAL_MAX_FAILURES = 20
        const val GLOBAL_WINDOW_MILLIS = 60_000L
        const val GLOBAL_LOCK_MILLIS = 60_000L
    }
}

/** Counts the browser tabs that currently hold a live stream, and knows when one was last active. */
class ClientTracker(private val clock: () -> Long) {
    private val mutableCount = MutableStateFlow(0)

    @Volatile
    private var lastActive = clock()

    val count: StateFlow<Int> = mutableCount.asStateFlow()

    fun <T> track(events: Flow<T>): Flow<T> = flow {
        mutableCount.update { it + 1 }
        try {
            emitAll(events)
        } finally {
            markActive()
            mutableCount.update { it - 1 }
        }
    }

    fun markActive() {
        lastActive = clock()
    }

    /** When the last activity ended, or null while a tab is connected. */
    fun idleSince(): Long? = if (count.value > 0) null else lastActive
}
