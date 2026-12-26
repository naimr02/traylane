package com.naimr02.traylane.web

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch
import java.io.BufferedInputStream
import java.io.Closeable
import java.io.IOException
import java.io.InputStream
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketTimeoutException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread

private const val BACKLOG = 16
private const val DRAIN_TIMEOUT_MILLIS = 500
private const val MAX_DRAIN_BYTES = 64 * 1024
private const val ACCEPT_EXIT_TIMEOUT_MILLIS = 1_000L
private const val DISCONNECT_POLL_MILLIS = 1_000L
private const val STREAM_START = "retry: 2000\n\n"
private const val HEARTBEAT = "event: ping\ndata: 1\n\n"

/**
 * One request per connection. A response with events keeps its connection until either side ends
 * it, and those streams have their own limit so they cannot use up every connection. It listens only on the addresses passed to [start], never on the
 * wildcard address.
 */
class LanHttpServer(
    private val handler: suspend (HttpRequest) -> HttpResponse,
    private val isPeerAllowed: (InetAddress) -> Boolean = { true },
    private val maxConnections: Int = 32,
    private val readTimeoutMillis: Int = 10_000,
    private val requestDeadlineMillis: Long = 30_000,
    private val maxStreams: Int = 16,
    private val heartbeatMillis: Long = 15_000,
    private val streamWriteTimeoutMillis: Long = 10_000,
) : Closeable {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val listeners = CopyOnWriteArrayList<ServerSocket>()
    private val connections: MutableSet<Socket> = ConcurrentHashMap.newKeySet()
    private val acceptThreads = ArrayList<Thread>()
    private val openStreams = AtomicInteger()

    @Volatile
    private var closed = false

    /** Binds every address or none, and returns the port of the first listener. */
    @Synchronized
    fun start(addresses: List<InetAddress>, port: Int): Int {
        check(!closed) { "Server is closed" }
        try {
            addresses.forEach { address ->
                val listener = ServerSocket()
                listeners += listener
                listener.reuseAddress = true
                listener.bind(InetSocketAddress(address, port), BACKLOG)
            }
        } catch (e: IOException) {
            close()
            throw e
        }
        listeners.forEach { listener ->
            acceptThreads += thread(name = "web-accept", isDaemon = true) { acceptLoop(listener) }
        }
        return listeners.first().localPort
    }

    /**
     * No new connection is accepted once this returns. Open streams are cut off rather than waited
     * for: closing their sockets also releases any thread blocked on one.
     */
    @Synchronized
    override fun close() {
        closed = true
        listeners.forEach { it.closeQuietly() }
        // On Linux a listener keeps listening until the thread blocked in accept() has left it.
        awaitAcceptThreads()
        connections.forEach { it.closeQuietly() }
        listeners.clear()
        scope.cancel()
    }

    private fun awaitAcceptThreads() {
        try {
            acceptThreads.forEach { it.join(ACCEPT_EXIT_TIMEOUT_MILLIS) }
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
        }
        acceptThreads.clear()
    }

    private fun acceptLoop(listener: ServerSocket) {
        while (!listener.isClosed) {
            val socket = try {
                listener.accept()
            } catch (_: IOException) {
                return
            }
            if (!isPeerAllowed(socket.inetAddress) || connections.size >= maxConnections) {
                socket.closeQuietly()
                continue
            }
            connections += socket
            scope.launch { serve(socket) }
        }
    }

    private suspend fun CoroutineScope.serve(socket: Socket) {
        // The read timeout restarts on every byte, so a second limit covers the whole exchange.
        val deadline = launch {
            delay(requestDeadlineMillis)
            socket.closeQuietly()
        }
        try {
            socket.soTimeout = readTimeoutMillis
            val input = BufferedInputStream(socket.getInputStream())
            val response = try {
                val request = HttpParser.parse(input, socket.inetAddress.hostAddress.orEmpty()) ?: return
                handler(request)
            } catch (e: HttpException) {
                HttpResponse.error(e.status, e.code)
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                throw e
            } catch (_: Exception) {
                HttpResponse.error(500, "server_error")
            }
            val events = response.events
            if (events == null) {
                response.writeTo(socket.getOutputStream())
                drain(socket, input)
            } else {
                deadline.cancel()
                stream(socket, input, response, events)
            }
        } catch (_: IOException) {
            // The peer went away or was too slow; there is nobody left to answer.
        } finally {
            deadline.cancel()
            connections -= socket
            socket.closeQuietly()
        }
    }

    private suspend fun stream(
        socket: Socket,
        input: InputStream,
        response: HttpResponse,
        events: Flow<String>,
    ) {
        val output = socket.getOutputStream()
        try {
            if (openStreams.incrementAndGet() > maxStreams) {
                HttpResponse.error(503, "too_many_streams").writeTo(output)
                return
            }
            response.writeTo(output)
            coroutineScope {
                val sender = launch {
                    frames(events).collect { frame ->
                        // A peer that stops reading would otherwise block this thread for good.
                        val stalled = launch {
                            delay(streamWriteTimeoutMillis)
                            socket.closeQuietly()
                        }
                        output.write(frame.toByteArray())
                        output.flush()
                        stalled.cancel()
                    }
                }
                val watcher = launch {
                    awaitDisconnect(socket, input)
                    sender.cancel()
                }
                sender.join()
                watcher.cancel()
            }
        } finally {
            openStreams.decrementAndGet()
        }
    }

    private fun frames(events: Flow<String>): Flow<String> = channelFlow {
        send(STREAM_START)
        val heartbeat = launch {
            while (true) {
                delay(heartbeatMillis)
                send(HEARTBEAT)
            }
        }
        events.collect { send("data: $it\n\n") }
        heartbeat.cancel()
    }.buffer(Channel.RENDEZVOUS)

    /** Notices a closed tab without holding a thread for each open stream. */
    private suspend fun awaitDisconnect(socket: Socket, input: InputStream) {
        socket.soTimeout = 1
        while (true) {
            delay(DISCONNECT_POLL_MILLIS)
            try {
                // A browser sends nothing more here, so anything but a timeout ends the stream.
                input.read()
                return
            } catch (_: SocketTimeoutException) {
                // Still connected.
            }
        }
    }

    /** Closing with unread input resets the connection and can lose the response. */
    private fun drain(socket: Socket, input: BufferedInputStream) {
        socket.shutdownOutput()
        socket.soTimeout = DRAIN_TIMEOUT_MILLIS
        val buffer = ByteArray(4096)
        var total = 0
        while (total < MAX_DRAIN_BYTES) {
            val count = input.read(buffer)
            if (count == -1) return
            total += count
        }
    }

    private fun Closeable.closeQuietly() {
        try {
            close()
        } catch (_: IOException) {
            // Already closed.
        }
    }
}
