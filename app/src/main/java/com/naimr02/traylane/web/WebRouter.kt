package com.naimr02.traylane.web

import com.naimr02.traylane.data.WebServerSettings
import org.json.JSONException
import org.json.JSONObject
import java.util.Locale

const val SESSION_COOKIE = "traylane_session"
private const val COOKIE_ATTRIBUTES = "HttpOnly; SameSite=Strict; Path=/"

/** Static files by request path. A request path is never turned into a file path. */
val WEB_STATIC_FILES: Map<String, String> = mapOf(
    "/app.css" to "text/css; charset=utf-8",
    "/app.js" to "text/javascript; charset=utf-8",
    "/fonts/display.ttf" to "font/ttf",
    "/fonts/body.ttf" to "font/ttf",
    "/fonts/mono.ttf" to "font/ttf",
)

/** Read-only routes. [asset] returns the bytes for a fixed name such as `/index.html`. */
class WebRouter(
    private val settings: () -> WebServerSettings,
    private val allowedHosts: Set<String>,
    private val boardJson: suspend (authRequired: Boolean) -> String,
    private val asset: (String) -> ByteArray,
    private val sessions: SessionStore,
    private val rateLimiter: LoginRateLimiter,
    private val clients: ClientTracker,
) {
    suspend fun handle(request: HttpRequest): HttpResponse {
        // An unknown Host means the request came through a name this server never published.
        val host = request.header("host")?.lowercase(Locale.ROOT)
        if (host == null || host !in allowedHosts) return HttpResponse.error(403, "bad_host")

        val current = settings()
        val authorized = !current.authEnabled ||
            sessions.isValid(request.cookie(SESSION_COOKIE), current.password)

        return when (request.method) {
            "GET" -> get(request, current, authorized)
            "POST", "PUT", "PATCH", "DELETE" -> write(request, host, current, authorized)
            else -> HttpResponse.error(405, "method_not_allowed")
        }
    }

    private suspend fun get(request: HttpRequest, current: WebServerSettings, authorized: Boolean): HttpResponse {
        val path = request.path
        WEB_STATIC_FILES[path]?.let { type -> return HttpResponse(200, type, asset(path)) }
        return when {
            path == "/" -> if (authorized) page("/index.html") else HttpResponse.redirect("/login")
            path == "/login" -> if (authorized) HttpResponse.redirect("/") else page("/login.html")
            !path.startsWith("/api/") -> HttpResponse.error(404, "not_found")
            !authorized -> HttpResponse.error(401, "unauthorized")
            path == "/api/board" -> {
                clients.seen(request.remoteAddress)
                HttpResponse.json(200, boardJson(current.authEnabled))
            }
            else -> HttpResponse.error(404, "not_found")
        }
    }

    private fun write(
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
            else -> HttpResponse.error(403, "read_only")
        }
    }

    private fun login(request: HttpRequest, current: WebServerSettings): HttpResponse {
        if (request.header("content-type")?.startsWith("application/json") != true) {
            return HttpResponse.error(415, "json_required")
        }
        val password = try {
            JSONObject(String(request.body, Charsets.UTF_8)).getString("password")
        } catch (_: JSONException) {
            return HttpResponse.error(400, "bad_request")
        }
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
