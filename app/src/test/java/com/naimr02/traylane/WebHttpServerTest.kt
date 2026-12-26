package com.naimr02.traylane

import com.naimr02.traylane.web.HttpException
import com.naimr02.traylane.web.HttpParser
import com.naimr02.traylane.web.HttpResponse
import com.naimr02.traylane.web.LanHttpServer
import com.naimr02.traylane.web.MAX_BODY_BYTES
import com.naimr02.traylane.web.MAX_HEADER_BYTES
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket

/** Covers request parsing and the socket server over real loopback connections. */
class WebHttpServerTest {

    private val loopback: InetAddress = InetAddress.getByAddress(byteArrayOf(127, 0, 0, 1))

    private fun parse(raw: String) = HttpParser.parse(raw.byteInputStream(Charsets.ISO_8859_1))

    private fun statusFor(raw: String): Int =
        assertThrows(HttpException::class.java) { parse(raw) }.status

    private fun exchange(port: Int, raw: String): String = Socket(loopback, port).use { socket ->
        socket.soTimeout = 5_000
        socket.getOutputStream().write(raw.toByteArray(Charsets.ISO_8859_1))
        socket.getInputStream().readBytes().toString(Charsets.UTF_8)
    }

    @Test
    fun parser_readsRequestLineHeadersAndBody() {
        val request = parse(
            "POST /api/login?next=1 HTTP/1.1\r\nHost: a:8080\r\nContent-Length: 4\r\n" +
                "Cookie: one=1; traylane_session=abc\r\n\r\nbodyEXTRA",
        )!!

        assertEquals("POST", request.method)
        assertEquals("/api/login", request.path)
        assertEquals("a:8080", request.header("HOST"))
        assertEquals("abc", request.cookie("traylane_session"))
        assertEquals("body", String(request.body))
    }

    @Test
    fun parser_returnsNullForAnEmptyConnection() {
        assertNull(parse(""))
    }

    @Test
    fun parser_refusesMalformedAndOversizedRequests() {
        assertEquals(400, statusFor("nonsense\r\n\r\n"))
        assertEquals(400, statusFor("GET http://example.com/ HTTP/1.1\r\n\r\n"))
        assertEquals(400, statusFor("GET / HTTP/1.1\r\nno-colon\r\n\r\n"))
        assertEquals(400, statusFor("GET / HTTP/1.1\r\nHost: a\r\nHost: b\r\n\r\n"))
        assertEquals(400, statusFor("GET / HTTP/1.1\r\nHost : a\r\n\r\n"))
        assertEquals(400, statusFor("GET / HTTP/1.1\r\n"))
        assertEquals(400, statusFor("POST / HTTP/1.1\r\nContent-Length: -1\r\n\r\n"))
        assertEquals(400, statusFor("POST / HTTP/1.1\r\nContent-Length: 10\r\n\r\nshort"))
        assertEquals(413, statusFor("POST / HTTP/1.1\r\nContent-Length: ${MAX_BODY_BYTES + 1}\r\n\r\n"))
        assertEquals(413, statusFor("POST / HTTP/1.1\r\nContent-Length: 99999999999\r\n\r\n"))
        assertEquals(431, statusFor("GET / HTTP/1.1\r\nX: ${"a".repeat(MAX_HEADER_BYTES)}\r\n\r\n"))
        assertEquals(501, statusFor("POST / HTTP/1.1\r\nTransfer-Encoding: chunked\r\n\r\n"))
    }

    @Test
    fun server_answersOneRequestWithSecurityHeaders() {
        LanHttpServer(handler = { HttpResponse.json(200, "{\"path\":\"${it.path}\"}") }).use { server ->
            val port = server.start(listOf(loopback), 0)

            val reply = exchange(port, "GET /hello HTTP/1.1\r\nHost: x\r\n\r\n")

            assertTrue(reply.startsWith("HTTP/1.1 200 OK\r\n"))
            assertTrue(reply.contains("Connection: close"))
            assertTrue(reply.contains("X-Content-Type-Options: nosniff"))
            assertTrue(reply.contains("Content-Security-Policy: default-src 'none'"))
            assertTrue(reply.endsWith("{\"path\":\"/hello\"}"))
        }
    }

    @Test
    fun server_reportsBadRequestsAndHandlerFailuresWithoutDetail() {
        LanHttpServer(handler = { error("secret detail") }).use { server ->
            val port = server.start(listOf(loopback), 0)

            assertTrue(exchange(port, "bad\r\n\r\n").startsWith("HTTP/1.1 400"))
            val failure = exchange(port, "GET / HTTP/1.1\r\n\r\n")
            assertTrue(failure.startsWith("HTTP/1.1 500"))
            assertTrue(!failure.contains("secret detail"))
        }
    }

    @Test
    fun server_dropsASlowRequest() {
        LanHttpServer(handler = { HttpResponse(200) }, readTimeoutMillis = 200).use { server ->
            val port = server.start(listOf(loopback), 0)

            assertEquals("", exchange(port, "GET / HTTP/1.1\r\n"))
        }
    }

    @Test
    fun server_closesPeersOutsideTheAllowedRangeWithoutAnswering() {
        LanHttpServer(handler = { HttpResponse(200) }, isPeerAllowed = { false }).use { server ->
            val port = server.start(listOf(loopback), 0)

            val reply = try {
                exchange(port, "GET / HTTP/1.1\r\n\r\n")
            } catch (_: IOException) {
                ""
            }
            assertEquals("", reply)
        }
    }

    @Test
    fun server_failsWhenThePortIsTakenAndStopsListeningOnClose() {
        val first = LanHttpServer(handler = { HttpResponse(200) })
        val port = first.start(listOf(loopback), 0)

        LanHttpServer(handler = { HttpResponse(200) }).use { second ->
            assertThrows(IOException::class.java) { second.start(listOf(loopback), port) }
        }
        first.close()

        assertThrows(IOException::class.java) { Socket(loopback, port).close() }
    }

    @Test
    fun server_releasesThePortBeforeCloseReturns() {
        // Repeated because a late release only shows up when the accept thread is slow to wake.
        repeat(200) {
            val server = LanHttpServer(handler = { HttpResponse(200) })
            val port = server.start(listOf(loopback), 0)
            Thread.sleep(1)

            server.close()

            ServerSocket(port, 1, loopback).close()
        }
    }
}
