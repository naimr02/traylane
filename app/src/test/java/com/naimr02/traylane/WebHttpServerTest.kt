package com.naimr02.traylane

import com.naimr02.traylane.web.HttpException
import com.naimr02.traylane.web.HttpParser
import com.naimr02.traylane.web.HttpRequest
import com.naimr02.traylane.web.HttpResponse
import com.naimr02.traylane.web.LanHttpServer
import com.naimr02.traylane.web.MAX_BODY_BYTES
import com.naimr02.traylane.web.MAX_HEADER_BYTES
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketTimeoutException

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

    private fun openStream(port: Int): Socket = Socket(loopback, port).apply {
        soTimeout = 5_000
        getOutputStream().write("GET /api/events HTTP/1.1\r\n\r\n".toByteArray())
    }

    private fun Socket.readUntil(text: String): String {
        val seen = StringBuilder()
        while (!seen.endsWith(text)) {
            val next = getInputStream().read()
            if (next == -1) throw IOException("Closed after: $seen")
            seen.append(next.toChar())
        }
        return seen.toString()
    }

    private fun Socket.isCutOff(): Boolean = try {
        while (getInputStream().read() != -1) Unit
        true
    } catch (_: SocketTimeoutException) {
        false
    } catch (_: IOException) {
        true
    }

    private fun millisToClose(server: LanHttpServer): Long {
        val started = System.nanoTime()
        server.close()
        return (System.nanoTime() - started) / 1_000_000
    }

    @Test
    fun stream_sendsEachEventAndHeartbeats() {
        val events = MutableStateFlow("{\"n\":1}")
        LanHttpServer(handler = { HttpResponse.events(events) }, heartbeatMillis = 100).use { server ->
            openStream(server.start(listOf(loopback), 0)).use { client ->
                val head = client.readUntil("data: {\"n\":1}\n\n")
                assertTrue(head.startsWith("HTTP/1.1 200 OK\r\nContent-Type: text/event-stream\r\n"))
                assertTrue(!head.contains("Content-Length"))

                client.readUntil("event: ping\ndata: 1\n\n")
                events.value = "{\"n\":2}"
                client.readUntil("data: {\"n\":2}\n\n")
            }
        }
    }

    @Test
    fun stream_endsWhenItsEventsEnd() {
        LanHttpServer(handler = { HttpResponse.events(flowOf("last")) }).use { server ->
            openStream(server.start(listOf(loopback), 0)).use { client ->
                client.readUntil("data: last\n\n")
                assertTrue(client.isCutOff())
            }
        }
    }

    @Test
    fun stream_noticesAClosedTabAndAStalledReader() = runBlocking {
        val open = MutableStateFlow(0)
        val body = "x".repeat(16 * 1024 * 1024)
        val handler: suspend (HttpRequest) -> HttpResponse = {
            HttpResponse.events(
                flow {
                    open.value++
                    try {
                        emit(body)
                        awaitCancellation()
                    } finally {
                        open.value--
                    }
                },
            )
        }
        LanHttpServer(handler, streamWriteTimeoutMillis = 300).use { server ->
            openStream(server.start(listOf(loopback), 0)).use {
                withTimeout(5_000) { open.first { it == 1 } }
                // The client reads nothing, so the write blocks until its time is up.
                withTimeout(5_000) { open.first { it == 0 } }
            }
        }
        LanHttpServer(handler = { HttpResponse.events(open.trackedForever()) }).use { server ->
            openStream(server.start(listOf(loopback), 0)).use { client ->
                client.readUntil("data: hello\n\n")
                assertEquals(1, open.value)
            }
            withTimeout(5_000) { open.first { it == 0 } }
        }
        Unit
    }

    private fun MutableStateFlow<Int>.trackedForever() = flow {
        value++
        try {
            emit("hello")
            awaitCancellation()
        } finally {
            value--
        }
    }

    @Test
    fun stream_limitLeavesRoomForOrdinaryRequests() {
        LanHttpServer(
            handler = { if (it.path == "/api/events") HttpResponse.events(flow { emit("on"); awaitCancellation() }) else HttpResponse(200) },
            maxStreams = 1,
        ).use { server ->
            val port = server.start(listOf(loopback), 0)
            openStream(port).use { first ->
                first.readUntil("data: on\n\n")
                openStream(port).use { it.readUntil("HTTP/1.1 503") }
                assertTrue(exchange(port, "GET / HTTP/1.1\r\n\r\n").startsWith("HTTP/1.1 200"))
            }
        }
    }

    @Test
    fun close_cutsOffOpenStreamsWithoutWaiting() {
        val server = LanHttpServer(handler = { HttpResponse.events(flow { emit("on"); awaitCancellation() }) })
        val port = server.start(listOf(loopback), 0)
        val clients = List(8) { openStream(port).apply { readUntil("data: on\n\n") } }

        assertTrue(millisToClose(server) < 1_000)

        assertTrue(clients.all { it.isCutOff() })
        clients.forEach { it.close() }
        assertThrows(IOException::class.java) { Socket(loopback, port).close() }
        ServerSocket(port, 1, loopback).close()
    }

    @Test
    fun close_doesNotHangOnAStreamThatIsBlockedInAWrite() {
        val body = "x".repeat(16 * 1024 * 1024)
        val server = LanHttpServer(handler = { HttpResponse.events(flowOf(body)) })
        val port = server.start(listOf(loopback), 0)
        openStream(port).use { client ->
            client.readUntil("data: x")
            Thread.sleep(200)

            assertTrue(millisToClose(server) < 1_000)
        }
        ServerSocket(port, 1, loopback).close()
    }
}
