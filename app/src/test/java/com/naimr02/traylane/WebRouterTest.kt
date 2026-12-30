package com.naimr02.traylane

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.naimr02.traylane.data.KanbanColumnEntity
import com.naimr02.traylane.data.KanbanRepository
import com.naimr02.traylane.data.Priority
import com.naimr02.traylane.data.TaskEntity
import com.naimr02.traylane.data.TraylaneDatabase
import com.naimr02.traylane.data.WebAccessMode
import com.naimr02.traylane.data.WebServerSettings
import com.naimr02.traylane.web.BoardSnapshot
import com.naimr02.traylane.web.ClientTracker
import com.naimr02.traylane.web.HttpRequest
import com.naimr02.traylane.web.HttpResponse
import com.naimr02.traylane.web.LoginAttempt
import com.naimr02.traylane.web.LoginRateLimiter
import com.naimr02.traylane.web.SessionStore
import com.naimr02.traylane.web.TaskEditor
import com.naimr02.traylane.web.WebRouter
import com.naimr02.traylane.web.isPasswordMatch
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val HOST = "192.168.1.20:8080"
private const val PEER = "192.168.1.30"

/** Covers authentication, rate limiting, the task routes and the event stream. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WebRouterTest {

    private var now = 0L
    private val settingsFlow = MutableStateFlow(WebServerSettings(password = "correct-horse"))
    private var settings by settingsFlow::value
    private var localName: String? = null
    private val clients = ClientTracker { now }
    private val database = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext<Context>(),
        TraylaneDatabase::class.java,
    ).allowMainThreadQueries().build()
    private val repository = KanbanRepository(database)
    private val router = WebRouter(
        settings = { settings },
        settingsChanges = settingsFlow,
        allowedHosts = { setOfNotNull(HOST, "127.0.0.1:8080", "localhost:8080", localName) },
        board = combine(repository.columns, repository.tasks, ::BoardSnapshot),
        editor = TaskEditor(repository),
        asset = { it.toByteArray() },
        sessions = SessionStore(),
        rateLimiter = LoginRateLimiter { now },
        clients = clients,
    )

    @Before
    fun seedBoard() = runBlocking {
        database.columnDao().insertColumns(
            listOf(
                KanbanColumnEntity(id = 1, title = "To do", position = 0),
                KanbanColumnEntity(id = 2, title = "Done", position = 1, isDoneColumn = true),
            ),
        )
        database.taskDao().insertTasks(
            listOf(
                TaskEntity(
                    id = 10,
                    columnId = 1,
                    title = "First",
                    description = "Kept",
                    subtasksJson = "[{\"id\":\"s1\",\"title\":\"Step\",\"isDone\":false}]",
                    position = 0,
                ),
                TaskEntity(id = 11, columnId = 1, title = "Second", position = 1),
                TaskEntity(id = 12, columnId = 1, title = "Old", position = 0, isArchived = true, archivedAt = 5),
            ),
        )
    }

    @After
    fun closeDatabase() = database.close()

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
    fun everyWriteIsRefusedInReadOnly() {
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

    private fun allowEditing(): String {
        settings = settings.copy(accessMode = WebAccessMode.FULL_EDIT)
        return signedInCookie()
    }

    private fun task(id: Long): TaskEntity? = runBlocking { database.taskDao().getTaskById(id) }

    private fun titles(columnId: Long): List<String> = runBlocking {
        val tasks = database.taskDao().getTasksForColumnSync(columnId)
        assertEquals(tasks.indices.toList(), tasks.map { it.position })
        tasks.map { it.title }
    }

    private fun HttpResponse.error(): String = JSONObject(String(body)).getString("error")

    @Test
    fun everyTaskRouteNeedsASessionFullEditAndTheSameOrigin() {
        val routes = listOf(
            Triple("POST", "/api/tasks", "{\"columnId\":1,\"title\":\"New\"}"),
            Triple("PATCH", "/api/tasks/10", "{\"title\":\"Changed\"}"),
            Triple("POST", "/api/tasks/10/move", "{\"columnId\":2,\"position\":0}"),
            Triple("POST", "/api/tasks/10/subtasks", "{\"id\":\"s1\",\"done\":true}"),
            Triple("DELETE", "/api/tasks/10", ""),
        )
        val cookie = allowEditing()
        val before = task(10)
        routes.forEach { (method, path, body) ->
            fun attempt(cookie: String?, origin: String? = "http://$HOST", host: String = HOST) =
                send(method, path, cookie = cookie, body = body, origin = origin, host = host)

            val name = "$method $path"
            settings = settings.copy(accessMode = WebAccessMode.FULL_EDIT, authEnabled = true)
            assertEquals(name, 401, attempt(null).status)
            assertEquals(name, "bad_origin", attempt(cookie, origin = "http://192.168.1.20:9000").error())
            assertEquals(name, "bad_origin", attempt(cookie, origin = "null").error())
            assertEquals(name, "bad_origin", attempt(cookie, origin = null).error())
            assertEquals(name, "bad_host", attempt(cookie, host = "evil.example").error())
            settings = settings.copy(accessMode = WebAccessMode.READ_ONLY)
            assertEquals(name, 403, attempt(cookie).status)
            assertEquals(name, "read_only", attempt(cookie).error())
            settings = settings.copy(accessMode = WebAccessMode.FULL_EDIT, authEnabled = false)
            assertEquals(name, 403, attempt(null).status)
            assertEquals(name, "read_only", attempt(null).error())
        }
        assertEquals(before, task(10))
        assertEquals(listOf("First", "Second"), titles(1))
    }

    @Test
    fun localhostOnlyAllowsEditingWithoutAPassword() {
        settings = settings.copy(accessMode = WebAccessMode.FULL_EDIT, authEnabled = false, localhostOnly = true)

        assertEquals(200, send("DELETE", "/api/tasks/10").status)
        assertEquals(listOf("Second"), titles(1))
    }

    @Test
    fun tasksCanBeCreatedEditedMovedAndDeleted() {
        val cookie = allowEditing()
        val created = send(
            "POST",
            "/api/tasks",
            cookie = cookie,
            body = "{\"columnId\":1,\"title\":\" New \",\"priority\":\"HIGH\",\"dueDate\":\"Today\"," +
                "\"tags\":[\"a\",\"b\"],\"effort\":3,\"subtasks\":[{\"title\":\"One\",\"done\":false}]}",
        )
        assertEquals(201, created.status)
        val id = JSONObject(String(created.body)).getLong("id")
        val task = task(id)!!
        assertEquals(listOf("New", "First", "Second"), titles(1))
        assertEquals(Priority.HIGH, task.priority)
        assertEquals("Today", task.dueDateLabel)
        assertEquals(listOf("a", "b"), task.tagList)
        assertEquals(3, task.effortPoints)
        assertEquals("One", task.subtasks.single().title)

        assertEquals(200, send("PATCH", "/api/tasks/10", cookie = cookie, body = "{\"title\":\"Renamed\"}").status)
        assertEquals("Renamed", task(10)!!.title)
        assertEquals("Kept", task(10)!!.description)
        assertEquals("s1", task(10)!!.subtasks.single().id)

        send("POST", "/api/tasks/10/subtasks", cookie = cookie, body = "{\"id\":\"s1\",\"done\":true}")
        assertTrue(task(10)!!.subtasks.single().isDone)

        send("POST", "/api/tasks/10/move", cookie = cookie, body = "{\"columnId\":1,\"position\":99}")
        assertEquals(listOf("New", "Second", "Renamed"), titles(1))
        send("POST", "/api/tasks/$id/move", cookie = cookie, body = "{\"columnId\":2,\"position\":0}")
        assertEquals(listOf("Second", "Renamed"), titles(1))
        assertEquals(listOf("New"), titles(2))
        assertTrue(task(id)!!.completedAt != null)

        assertEquals(200, send("DELETE", "/api/tasks/$id", cookie = cookie).status)
        assertEquals(null, task(id))
        assertEquals(404, send("DELETE", "/api/tasks/$id", cookie = cookie).status)
    }

    @Test
    fun badTaskInputIsRefusedAndChangesNothing() {
        val cookie = allowEditing()
        val before = task(10)
        mapOf(
            "not json" to "bad_request",
            "[]" to "bad_request",
            "{\"title\":\"a\"} trailing" to "bad_request",
            "{\"tags\":${"[".repeat(50_000)}" to "bad_request",
            "{\"title\":\"  \"}" to "invalid_title",
            "{\"title\":7}" to "invalid_title",
            "{\"title\":\"${"a".repeat(201)}\"}" to "invalid_title",
            "{\"title\":\"a\\nb\"}" to "invalid_title",
            "{\"description\":\"${"a".repeat(10_001)}\"}" to "invalid_description",
            "{\"priority\":\"SOON\"}" to "invalid_priority",
            "{\"effort\":4}" to "invalid_effort",
            "{\"tags\":[\"a,b\"]}" to "invalid_tags",
            "{\"subtasks\":[{\"title\":\"x\"}]}" to "invalid_subtasks",
            "{\"columnId\":99}" to "invalid_columnId",
            "{\"isArchived\":true}" to "unknown_field",
        ).forEach { (body, code) ->
            val reply = send("PATCH", "/api/tasks/10", cookie = cookie, body = body)
            assertEquals(code, 400, reply.status)
            assertEquals(code, reply.error())
        }
        assertEquals(415, send("PATCH", "/api/tasks/10", cookie = cookie, body = "{}", contentType = "text/plain").status)
        assertEquals("invalid_position", send("POST", "/api/tasks/10/move", cookie = cookie, body = "{\"columnId\":1,\"position\":-1}").error())
        assertEquals(before, task(10))
    }

    @Test
    fun stagesArchiveAndBackupHaveNoRoutes() {
        val cookie = allowEditing()
        listOf("/api/columns", "/api/columns/1", "/api/archive", "/api/backup", "/api/tasks/10/archive").forEach { path ->
            listOf("POST", "PUT", "PATCH", "DELETE").forEach { method ->
                assertEquals("$method $path", 404, send(method, path, cookie = cookie, body = "{}").status)
            }
        }
        // Task 12 is archived, so a browser can neither see nor change it.
        assertEquals(404, send("PATCH", "/api/tasks/12", cookie = cookie, body = "{\"title\":\"x\"}").status)
        assertEquals(404, send("DELETE", "/api/tasks/12", cookie = cookie).status)
        assertFalse(String(send("GET", "/api/board", cookie = cookie).body).contains("Old"))
    }

    @Test
    fun eventsFollowTheBoardAndTheModeAndEndWithTheSession() = runBlocking {
        assertEquals(401, send("GET", "/api/events").status)
        val cookie = allowEditing()
        val events = send("GET", "/api/events", cookie = cookie).events!!
        assertEquals(0, clients.count.value)
        val received = Channel<JSONObject>(Channel.UNLIMITED)
        val stream = CoroutineScope(Dispatchers.IO).launch { events.collect { received.send(JSONObject(it)) } }

        suspend fun awaitEvent(matches: (JSONObject) -> Boolean) = withTimeout(5_000) {
            while (!matches(received.receive())) Unit
        }

        awaitEvent { !it.getBoolean("readOnly") }
        assertEquals(1, clients.count.value)
        repository.deleteTask(11)
        awaitEvent { !it.toString().contains("Second") }
        settings = settings.copy(accessMode = WebAccessMode.READ_ONLY)
        awaitEvent { it.getBoolean("readOnly") }
        settings = settings.copy(accessMode = WebAccessMode.FULL_EDIT)
        awaitEvent { !it.getBoolean("readOnly") }

        settings = settings.copy(password = "new-password")
        withTimeout(5_000) {
            stream.join()
            clients.count.first { it == 0 }
        }
        Unit
    }

    @Test
    fun theLocalNameWorksOnlyOnceItIsKnown() {
        val host = "android_1a2b.local:8080"
        assertEquals("bad_host", send("GET", "/login", host = host).error())

        localName = host

        assertEquals(200, send("GET", "/login", host = host).status)
        val login = send("POST", "/api/login", body = "{\"password\":\"correct-horse\"}", origin = "http://$host", host = host)
        assertEquals(200, login.status)
    }

    @Test
    fun onlyAuthorizedRequestsKeepTheServerAwake() {
        val cookie = signedInCookie()
        val before = clients.idleSince()
        now += 60_000

        send("GET", "/login")
        send("GET", "/api/board")
        assertEquals(before, clients.idleSince())

        send("GET", "/api/board", cookie = cookie)
        assertEquals(now, clients.idleSince())
    }

    @Test
    fun signingOutEndsTheStream() = runBlocking {
        val cookie = signedInCookie()
        val events = send("GET", "/api/events", cookie = cookie).events!!
        val stream = CoroutineScope(Dispatchers.IO).launch { events.collect {} }
        withTimeout(5_000) { clients.count.first { it == 1 } }

        send("POST", "/api/logout", cookie = cookie)

        withTimeout(5_000) { stream.join() }
    }
}
