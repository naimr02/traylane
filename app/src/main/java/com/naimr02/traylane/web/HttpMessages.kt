package com.naimr02.traylane.web

import kotlinx.coroutines.flow.Flow
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.Locale

const val MAX_HEADER_BYTES = 16 * 1024
const val MAX_BODY_BYTES = 256 * 1024

/** A request this server refuses. [code] is a fixed identifier that is safe to send back. */
class HttpException(val status: Int, val code: String = "bad_request") : Exception()

class HttpRequest(
    val method: String,
    val path: String,
    val headers: Map<String, String>,
    val body: ByteArray = ByteArray(0),
    val remoteAddress: String = "",
) {
    fun header(name: String): String? = headers[name.lowercase(Locale.ROOT)]

    fun cookie(name: String): String? = header("cookie")
        ?.split(';')
        ?.map { it.trim() }
        ?.firstOrNull { it.startsWith("$name=") }
        ?.substring(name.length + 1)
}

/** With [events] set, the connection stays open and sends each value as a server-sent event. */
class HttpResponse(
    val status: Int,
    val contentType: String? = null,
    val body: ByteArray = ByteArray(0),
    val headers: List<Pair<String, String>> = emptyList(),
    val events: Flow<String>? = null,
) {
    fun writeTo(output: OutputStream) {
        val head = StringBuilder("HTTP/1.1 ").append(status).append(' ').append(reason(status)).append("\r\n")
        fun line(name: String, value: String) {
            head.append(name).append(": ").append(value).append("\r\n")
        }
        contentType?.let { line("Content-Type", it) }
        if (events == null) line("Content-Length", body.size.toString())
        line("Connection", "close")
        line("X-Content-Type-Options", "nosniff")
        line("X-Frame-Options", "DENY")
        line("Referrer-Policy", "no-referrer")
        line("Content-Security-Policy", CONTENT_SECURITY_POLICY)
        if (headers.none { it.first == "Cache-Control" }) line("Cache-Control", "no-store")
        headers.forEach { (name, value) -> line(name, value) }
        head.append("\r\n")
        output.write(head.toString().toByteArray(Charsets.ISO_8859_1))
        output.write(body)
        output.flush()
    }

    companion object {
        private const val CONTENT_SECURITY_POLICY =
            "default-src 'none'; script-src 'self'; style-src 'self'; font-src 'self'; " +
                "img-src data:; connect-src 'self'; form-action 'self'; base-uri 'none'; frame-ancestors 'none'"

        fun json(status: Int, json: String, headers: List<Pair<String, String>> = emptyList()) =
            HttpResponse(status, "application/json; charset=utf-8", json.toByteArray(), headers)

        /** [code] is a fixed identifier, so no internal detail reaches the client. */
        fun error(status: Int, code: String, headers: List<Pair<String, String>> = emptyList()) =
            json(status, "{\"error\":\"$code\"}", headers)

        fun events(events: Flow<String>) = HttpResponse(200, "text/event-stream", events = events)

        fun redirect(location: String) = HttpResponse(303, headers = listOf("Location" to location))

        private fun reason(status: Int): String = when (status) {
            200 -> "OK"
            201 -> "Created"
            303 -> "See Other"
            400 -> "Bad Request"
            401 -> "Unauthorized"
            403 -> "Forbidden"
            404 -> "Not Found"
            405 -> "Method Not Allowed"
            413 -> "Content Too Large"
            415 -> "Unsupported Media Type"
            429 -> "Too Many Requests"
            431 -> "Request Header Fields Too Large"
            501 -> "Not Implemented"
            503 -> "Service Unavailable"
            else -> "Internal Server Error"
        }
    }
}

/** Parses the small subset of HTTP/1.x that the bundled web page sends. */
object HttpParser {
    private const val MAX_LENGTH_DIGITS = 9

    /** Returns null when the peer closes the connection without sending anything. */
    fun parse(input: InputStream, remoteAddress: String = ""): HttpRequest? {
        val lines = readHead(input)?.split("\r\n") ?: return null

        val requestLine = lines.first().split(' ')
        if (requestLine.size != 3) throw HttpException(400)
        val (method, target, version) = requestLine
        if (method.isEmpty() || method.any { it !in 'A'..'Z' }) throw HttpException(400)
        if (!target.startsWith('/') || !version.startsWith("HTTP/1.")) throw HttpException(400)

        val headers = HashMap<String, String>()
        lines.drop(1).forEach { line ->
            val colon = line.indexOf(':')
            if (colon <= 0) throw HttpException(400)
            val name = line.substring(0, colon)
            if (name.any { it.isWhitespace() }) throw HttpException(400)
            val key = name.lowercase(Locale.ROOT)
            val value = line.substring(colon + 1).trim()
            val previous = headers[key]
            if (previous != null && (key == "host" || key == "content-length")) throw HttpException(400)
            headers[key] = when {
                previous == null -> value
                key == "cookie" -> "$previous; $value"
                else -> "$previous, $value"
            }
        }

        if ("transfer-encoding" in headers) throw HttpException(501)
        return HttpRequest(
            method = method,
            path = target.substringBefore('?'),
            headers = headers,
            body = readBody(input, headers["content-length"]),
            remoteAddress = remoteAddress,
        )
    }

    private fun readHead(input: InputStream): String? {
        val buffer = ByteArrayOutputStream()
        var matched = 0
        while (matched < 4) {
            val next = input.read()
            if (next == -1) {
                if (buffer.size() == 0) return null
                throw HttpException(400)
            }
            buffer.write(next)
            if (buffer.size() > MAX_HEADER_BYTES) throw HttpException(431)
            val expected = if (matched % 2 == 0) '\r'.code else '\n'.code
            matched = when (next) {
                expected -> matched + 1
                '\r'.code -> 1
                else -> 0
            }
        }
        val head = String(buffer.toByteArray(), Charsets.ISO_8859_1)
        return head.substring(0, head.length - 4)
    }

    private fun readBody(input: InputStream, contentLength: String?): ByteArray {
        if (contentLength == null) return ByteArray(0)
        if (contentLength.isEmpty() || contentLength.any { it !in '0'..'9' }) throw HttpException(400)
        if (contentLength.length > MAX_LENGTH_DIGITS) throw HttpException(413)
        val length = contentLength.toInt()
        if (length > MAX_BODY_BYTES) throw HttpException(413)
        val body = ByteArray(length)
        var read = 0
        while (read < length) {
            val count = input.read(body, read, length - read)
            if (count == -1) throw HttpException(400)
            read += count
        }
        return body
    }
}
