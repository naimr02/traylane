package com.naimr02.traylane

import com.naimr02.traylane.data.WebServerSettings
import com.naimr02.traylane.web.ClientTracker
import com.naimr02.traylane.web.HttpRequest
import com.naimr02.traylane.web.HttpResponse
import com.naimr02.traylane.web.LoginAttempt
import com.naimr02.traylane.web.LoginRateLimiter
import com.naimr02.traylane.web.SessionStore
import com.naimr02.traylane.web.WebRouter
import com.naimr02.traylane.web.isPasswordMatch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val HOST = "192.168.1.20:8080"
private const val PEER = "192.168.1.30"

/** Covers authentication, rate limiting and the read-only routes. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WebRouterTest {

    private var now = 0L
    private var settings = WebServerSettings(password = "correct-horse")
    private val clients = ClientTracker({ now })
    private val router = WebRouter(
        settings = { settings },
        allowedHosts = setOf(HOST, "127.0.0.1:8080", "localhost:8080"),
        boardJson = { "{\"board\":true}" },
        asset = { it.toByteArray() },
        sessions = SessionStore(),
        rateLimiter = LoginRateLimiter { now },
        clients = clients,
    )

    private fun send(
        method: String,
        path: String,
        cookie: String? = null,
        body: String = "",
        host: String? = HOST,
        origin: String? = "http://$HOST",
        contentType: String? = "application/json",
    ): HttpResponse {
        val headers = buildMap {
            host?.let { put("host", it) }
            if (method != "GET") origin?.let { put("origin", it) }
            cookie?.let { put("cookie", it) }
            contentType?.let { put("content-type", it) }
        }
        val request = HttpRequest(method, path, headers, body.toByteArray(), PEER)
        return runBlocking { router.handle(request) }
    }

    private fun HttpResponse.header(name: String) = headers.firstOrNull { it.first == name }?.second

    private fun login(password: String) = send("POST", "/api/login", body = "{\"password\":\"$password\"}")

    private fun signedInCookie(): String =
        login("correct-horse").header("Set-Cookie")!!.substringBefore(';')

    @Test
    fun boardNeedsASession() {
        assertEquals(401, send("GET", "/api/board").status)
        assertEquals(401, send("GET", "/api/board", cookie = "traylane_session=forged").status)
        assertEquals(303, send("GET", "/").status)
        assertEquals("/login", send("GET", "/").header("Location"))
        assertEquals(200, send("GET", "/login").status)
        assertEquals(200, send("GET", "/app.js").status)
        assertEquals(401, send("GET", "/api/anything").status)
    }

    @Test
    fun loginSetsAStrictCookieThatOpensTheBoard() {
        val setCookie = login("correct-horse").header("Set-Cookie")!!

        assertTrue(setCookie.contains("HttpOnly"))
        assertTrue(setCookie.contains("SameSite=Strict"))
        val cookie = setCookie.substringBefore(';')
        assertEquals(200, send("GET", "/api/board", cookie = cookie).status)
        assertEquals(200, send("GET", "/", cookie = cookie).status)
        assertEquals(1, clients.count())
    }

    @Test
    fun wrongPasswordsLockTheAddress() {
        repeat(5) { assertEquals(401, login("wrong-guess").status) }

        val locked = login("correct-horse")

        assertEquals(429, locked.status)
        assertEquals("30", locked.header("Retry-After"))
        now += 30_000
        assertEquals(200, login("correct-horse").status)
    }

    @Test
    fun loginRejectsOtherContentTypesAndBadBodies() {
        assertEquals(415, send("POST", "/api/login", contentType = "text/plain").status)
        assertEquals(400, send("POST", "/api/login", body = "not json").status)
    }

    @Test
    fun unknownHostAndForeignOriginAreRefused() {
        val cookie = signedInCookie()

        assertEquals(403, send("GET", "/api/board", cookie = cookie, host = "evil.example").status)
        assertEquals(403, send("GET", "/", host = null).status)
        assertEquals(403, send("POST", "/api/login", origin = "http://evil.example").status)
        assertEquals(403, send("POST", "/api/logout", cookie = cookie, origin = null).status)
    }

    @Test
    fun everyWriteIsRefused() {
        val cookie = signedInCookie()
        listOf("POST", "PUT", "PATCH", "DELETE").forEach { method ->
            listOf("/api/board", "/api/tasks", "/api/tasks/1", "/api/columns").forEach { path ->
                assertEquals("$method $path", 401, send(method, path).status)
                assertEquals("$method $path", 403, send(method, path, cookie = cookie).status)
            }
        }
        assertEquals(405, send("OPTIONS", "/api/board", cookie = cookie).status)
        assertEquals(404, send("GET", "/api/tasks", cookie = cookie).status)
        assertEquals(404, send("GET", "/../secret", cookie = cookie).status)
    }

    @Test
    fun withoutAuthenticationTheBoardIsOpenAndStillReadOnly() {
        settings = settings.copy(authEnabled = false)

        assertEquals(200, send("GET", "/api/board").status)
        assertEquals(403, send("POST", "/api/tasks").status)
    }

    @Test
    fun logoutAndPasswordChangeEndSessions() {
        val first = signedInCookie()
        send("POST", "/api/logout", cookie = first)
        assertEquals(401, send("GET", "/api/board", cookie = first).status)

        val second = signedInCookie()
        settings = settings.copy(password = "new-password")
        assertEquals(401, send("GET", "/api/board", cookie = second).status)
    }

    @Test
    fun sessionTokensAreLongAndUnique() {
        val store = SessionStore()
        val one = store.create("password")
        val two = store.create("password")

        assertEquals(64, one.length)
        assertNotEquals(one, two)
        assertTrue(store.isValid(one, "password"))
        assertFalse(store.isValid(null, "password"))
        assertTrue(isPasswordMatch("abc123", "abc123"))
        assertFalse(isPasswordMatch("abc12", "abc123"))
    }

    @Test
    fun lockTimeDoublesUpToFifteenMinutes() {
        val limiter = LoginRateLimiter { now }
        val waits = (1..7).map {
            repeat(5) { limiter.attempt(PEER) { false } }
            val wait = (limiter.attempt(PEER) { true } as LoginAttempt.Locked).retryAfterSeconds
            now += maxOf(wait * 1000, 60_000L)
            wait
        }

        assertEquals(listOf(30L, 60L, 120L, 240L, 480L, 900L, 900L), waits)
    }

    @Test
    fun guessesFromManyAddressesHitTheSharedLimit() {
        val limiter = LoginRateLimiter { now }
        repeat(20) { limiter.attempt("10.0.0.$it") { false } }

        assertTrue(limiter.attempt("10.0.0.99") { true } is LoginAttempt.Locked)
        now += 60_000
        assertEquals(LoginAttempt.Accepted, limiter.attempt("10.0.0.99") { true })
    }

    @Test
    fun clientsAreCountedForAShortWindow() {
        clients.seen("a")
        clients.seen("a")
        clients.seen("b")
        assertEquals(2, clients.count())

        now += 30_001

        assertEquals(0, clients.count())
    }
}
