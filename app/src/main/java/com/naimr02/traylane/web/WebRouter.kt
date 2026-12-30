package com.naimr02.traylane.web

import com.naimr02.traylane.data.KanbanColumnEntity
import com.naimr02.traylane.data.TaskEntity
import com.naimr02.traylane.data.WebAccessMode
import com.naimr02.traylane.data.WebServerSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.transformWhile
import java.util.Locale

const val SESSION_COOKIE = "traylane_session"
private const val COOKIE_ATTRIBUTES = "HttpOnly; SameSite=Strict; Path=/"
private val TASK_PATH = Regex("/api/tasks/([0-9]+)(/move|/subtasks)?")

/** Static files by request path. A request path is never turned into a file path. */
val WEB_STATIC_FILES: Map<String, String> = mapOf(
    "/app.css" to "text/css; charset=utf-8",
    "/app.js" to "text/javascript; charset=utf-8",
    "/fonts/display.ttf" to "font/ttf",
    "/fonts/body.ttf" to "font/ttf",
    "/fonts/mono.ttf" to "font/ttf",
)

class BoardSnapshot(val columns: List<KanbanColumnEntity>, val tasks: List<TaskEntity>)

/**
 * [settings] is read again for every request and event, so a change on the phone applies at once;
 * [settingsChanges] only prompts open streams to look. [asset] returns the bytes for a fixed name
 * such as `/index.html`. [allowedHosts] can grow once Android has chosen a `.local` name.
 */
class WebRouter(
    private val settings: () -> WebServerSettings,
    private val settingsChanges: Flow<WebServerSettings>,
    private val allowedHosts: () -> Set<String>,
    private val board: Flow<BoardSnapshot>,
    private val editor: TaskEditor,
    private val asset: (String) -> ByteArray,
    private val sessions: SessionStore,
    private val rateLimiter: LoginRateLimiter,
    private val clients: ClientTracker,
) {
    suspend fun handle(request: HttpRequest): HttpResponse = try {
        route(request)
    } catch (e: HttpException) {
        HttpResponse.error(e.status, e.code)
    }

    private suspend fun route(request: HttpRequest): HttpResponse {
        // An unknown Host means the request came through a name this server never published.
        val host = request.header("host")?.lowercase(Locale.ROOT)
        if (host == null || host !in allowedHosts()) return HttpResponse.error(403, "bad_host")

        val current = settings()
        val authorized = isAuthorized(request, current)
        if (authorized) clients.markActive()

        return when (request.method) {
            "GET" -> get(request, host, current, authorized)
            "POST", "PUT", "PATCH", "DELETE" -> write(request, host, current, authorized)
            else -> HttpResponse.error(405, "method_not_allowed")
        }
    }

    private fun isAuthorized(request: HttpRequest, current: WebServerSettings): Boolean =
        !current.authEnabled || sessions.isValid(request.cookie(SESSION_COOKIE), current.password)

    private suspend fun get(
        request: HttpRequest,
        host: String,
        current: WebServerSettings,
        authorized: Boolean,
    ): HttpResponse {
        val path = request.path
        val origin = request.header("origin")
        WEB_STATIC_FILES[path]?.let { type -> return HttpResponse(200, type, asset(path)) }
        return when {
            path == "/" -> if (authorized) page("/index.html") else HttpResponse.redirect("/login")
            path == "/login" -> if (authorized) HttpResponse.redirect("/") else page("/login.html")
            !path.startsWith("/api/") -> HttpResponse.error(404, "not_found")
            // Another site cannot read these replies, but it could hold streams open.
            origin != null && origin != "http://$host" -> HttpResponse.error(403, "bad_origin")
            !authorized -> HttpResponse.error(401, "unauthorized")
            path == "/api/board" -> HttpResponse.json(200, encode(board.first(), current))
            path == "/api/events" -> HttpResponse.events(events(request))
            else -> HttpResponse.error(404, "not_found")
        }
    }

    private fun encode(snapshot: BoardSnapshot, current: WebServerSettings): String = BoardJson.encode(
        columns = snapshot.columns,
        tasks = snapshot.tasks,
        authRequired = current.authEnabled,
        readOnly = current.effectiveAccessMode != WebAccessMode.FULL_EDIT,
    )

    /** The board and access mode now and after each change. Ends once the session is no longer valid. */
    private fun events(request: HttpRequest): Flow<String> = clients.track(
        combine(board, settingsChanges, sessions.removals) { snapshot, _, _ -> snapshot }
            .transformWhile { snapshot ->
                val current = settings()
                val authorized = isAuthorized(request, current)
                if (authorized) emit(encode(snapshot, current))
                authorized
            }
            .distinctUntilChanged()
            .conflate(),
    )

    private suspend fun write(
        request: HttpRequest,
        host: String,
        current: WebServerSettings,
        authorized: Boolean,
    ): HttpResponse {
        if (request.header("origin") != "http://$host") return HttpResponse.error(403, "bad_origin")
        return when {
            request.method == "POST" && request.path == "/api/login" -> login(request, current)
            request.method == "POST" && request.path == "/api/logout" -> logout(request)
            !authorized -> HttpResponse.error(401, "unauthorized")
            current.effectiveAccessMode != WebAccessMode.FULL_EDIT -> HttpResponse.error(403, "read_only")
            else -> edit(request)
        }
    }

    private suspend fun edit(request: HttpRequest): HttpResponse {
        if (request.method == "POST" && request.path == "/api/tasks") {
            return HttpResponse.json(201, "{\"id\":${editor.create(jsonBody(request))}}")
        }
        val route = TASK_PATH.matchEntire(request.path) ?: throw HttpException(404, "not_found")
        val taskId = route.groupValues[1].toLongOrNull() ?: throw HttpException(404, "not_found")
        when (request.method + route.groupValues[2]) {
            "PATCH" -> editor.update(taskId, jsonBody(request))
            "DELETE" -> editor.delete(taskId)
            "POST/move" -> editor.move(taskId, jsonBody(request))
            "POST/subtasks" -> editor.setSubtaskDone(taskId, jsonBody(request))
            else -> throw HttpException(404, "not_found")
        }
        return HttpResponse.json(200, "{}")
    }

    private fun jsonBody(request: HttpRequest): Map<String, Any?> {
        val type = request.header("content-type")?.substringBefore(';')?.trim()
        if (!type.equals("application/json", ignoreCase = true)) throw HttpException(415, "json_required")
        return parseJsonObject(request.body)
    }

    private fun login(request: HttpRequest, current: WebServerSettings): HttpResponse {
        val password = jsonBody(request)["password"] as? String ?: throw HttpException(400)
        val attempt = rateLimiter.attempt(request.remoteAddress) {
            isPasswordMatch(password, current.password)
        }
        return when (attempt) {
            LoginAttempt.Accepted -> {
                val token = sessions.create(current.password)
                HttpResponse.json(
                    200,
                    "{}",
                    listOf("Set-Cookie" to "$SESSION_COOKIE=$token; $COOKIE_ATTRIBUTES"),
                )
            }
            LoginAttempt.Rejected -> HttpResponse.error(401, "wrong_password")
            is LoginAttempt.Locked -> HttpResponse.error(
                429,
                "too_many_attempts",
                listOf("Retry-After" to attempt.retryAfterSeconds.toString()),
            )
        }
    }

    private fun logout(request: HttpRequest): HttpResponse {
        sessions.remove(request.cookie(SESSION_COOKIE))
        return HttpResponse.json(
            200,
            "{}",
            listOf("Set-Cookie" to "$SESSION_COOKIE=; Max-Age=0; $COOKIE_ATTRIBUTES"),
        )
    }

    private fun page(name: String) = HttpResponse(200, "text/html; charset=utf-8", asset(name))
}
