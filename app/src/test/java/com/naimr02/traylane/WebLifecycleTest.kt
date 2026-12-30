package com.naimr02.traylane

import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import com.naimr02.traylane.web.ClientTracker
import com.naimr02.traylane.web.IDLE_LIMIT_MILLIS
import com.naimr02.traylane.web.SESSION_LIMIT_MILLIS
import com.naimr02.traylane.web.WebServerError
import com.naimr02.traylane.web.WifiAddress
import com.naimr02.traylane.web.advertisedHostname
import com.naimr02.traylane.web.awaitAutoStop
import com.naimr02.traylane.web.hostnamesWhileOnWifi
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.Inet4Address
import java.net.InetAddress

/** Covers the automatic stops and the `.local` registration. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WebLifecycleTest {

    private var now = 5_000L
    private val clients = ClientTracker { now }

    /** Runs the timer on a fake clock and returns the reason with the minutes that passed. */
    private suspend fun autoStop(onMinute: suspend (Long) -> Unit = {}): Pair<WebServerError, Long> {
        val started = now
        val reason = awaitAutoStop(clients, { now }) { millis ->
            now += millis
            onMinute((now - started) / 60_000)
        }
        return reason to (now - started) / 60_000
    }

    private val idleMinutes = IDLE_LIMIT_MILLIS / 60_000
    private val sessionMinutes = SESSION_LIMIT_MILLIS / 60_000

    @Test
    fun limits_areHalfAnHourAndEightHours() {
        assertEquals(30L, idleMinutes)
        assertEquals(480L, sessionMinutes)
    }

    @Test
    fun idle_stopsAServerNobodyOpened() = runBlocking {
        assertEquals(WebServerError.IDLE to idleMinutes, autoStop())
    }

    @Test
    fun idle_countsFromTheLastRequest() = runBlocking {
        val result = autoStop { minute -> if (minute == 20L) clients.markActive() }

        assertEquals(WebServerError.IDLE to 20 + idleMinutes, result)
    }

    @Test
    fun idle_waitsForTheLastOpenTabToClose() = runBlocking {
        val tab = launch(start = CoroutineStart.UNDISPATCHED) {
            clients.track(flow<Unit> { awaitCancellation() }).collect {}
        }
        assertNull(clients.idleSince())

        val result = autoStop { minute -> if (minute == 100L) tab.cancelAndJoin() }

        assertEquals(WebServerError.IDLE to 100 + idleMinutes, result)
    }

    @Test
    fun sessionLimit_appliesEvenWithATabOpen() = runBlocking {
        val tab = launch(start = CoroutineStart.UNDISPATCHED) {
            clients.track(flow<Unit> { awaitCancellation() }).collect {}
        }

        assertEquals(WebServerError.SESSION_LIMIT to sessionMinutes, autoStop())
        tab.cancelAndJoin()
    }

    @Test
    fun limits_applyAtOnceAfterThePhoneSleptThroughThem() = runBlocking {
        val reason = awaitAutoStop(clients, { now }) { now += SESSION_LIMIT_MILLIS }

        assertEquals(WebServerError.SESSION_LIMIT, reason)
    }

    /** Stands in for NsdManager and records what it was asked to do. */
    private class FakeNsd {
        val calls = mutableListOf<String>()
        lateinit var listener: NsdManager.RegistrationListener
        var hostname: String? = "Android_1A2B"
        var refuse = false

        fun names() = advertisedHostname(
            register = {
                if (refuse) throw SecurityException()
                calls += "register"
                listener = it
            },
            unregister = {
                calls += "unregister"
                assertEquals(listener, it)
            },
            hostnameOf = { hostname },
        )
    }

    private val nsd = FakeNsd()
    private val name = MutableStateFlow<String?>("unset")

    private suspend fun awaitName(expected: String?) = withTimeout(5_000) { name.first { it == expected } }

    @Test
    fun mdns_reportsTheChosenNameAndUnregistersOnStop() = runBlocking {
        val job = launch { nsd.names().collect { name.value = it } }
        while (nsd.calls.isEmpty()) yield()

        nsd.listener.onServiceRegistered(NsdServiceInfo())
        awaitName("android_1a2b")
        nsd.listener.onServiceUnregistered(NsdServiceInfo())
        awaitName(null)
        job.cancelAndJoin()

        assertEquals(listOf("register", "unregister"), nsd.calls)
    }

    @Test
    fun mdns_hidesMissingAndMalformedNames() = runBlocking {
        val job = launch { nsd.names().collect { name.value = it } }
        while (nsd.calls.isEmpty()) yield()

        listOf(null, "", "bad name", "a/b", "a.b", "a".repeat(64)).forEach { reported ->
            name.value = "unset"
            nsd.hostname = reported
            nsd.listener.onServiceRegistered(NsdServiceInfo())
            awaitName(null)
        }
        job.cancelAndJoin()
    }

    @Test
    fun mdns_failureLeavesNoNameAndNothingBreaks() = runBlocking {
        val failed = launch { nsd.names().collect { name.value = it } }
        while (nsd.calls.isEmpty()) yield()
        nsd.listener.onRegistrationFailed(NsdServiceInfo(), NsdManager.FAILURE_INTERNAL_ERROR)
        awaitName(null)
        failed.cancelAndJoin()

        val refused = FakeNsd().apply { refuse = true }
        name.value = "unset"
        val job = launch { refused.names().collect { name.value = it } }
        awaitName(null)
        job.cancelAndJoin()
        assertEquals(emptyList<String>(), refused.calls)
    }

    @Test
    fun mdns_unregisteringTwiceIsHarmless() = runBlocking {
        val job: Job = launch {
            advertisedHostname(
                register = { name.value = "registered" },
                unregister = { throw IllegalArgumentException("listener not registered") },
                hostnameOf = { null },
            ).collect {}
        }
        awaitName("registered")
        job.cancelAndJoin()
    }

    @Test
    fun mdns_followsWifiAndRegistersAgainWhenItReturns() = runBlocking {
        val bound = InetAddress.getByName("192.168.1.20") as Inet4Address
        val wifi = MutableStateFlow(listOf(WifiAddress(bound, 24)))
        val job = launch {
            wifi.hostnamesWhileOnWifi(bound) { nsd.names() }.collect { name.value = it }
        }
        while (nsd.calls.size < 1) yield()
        nsd.listener.onServiceRegistered(NsdServiceInfo())
        awaitName("android_1a2b")

        wifi.value = emptyList()
        awaitName(null)
        assertEquals(listOf("register", "unregister"), nsd.calls)

        wifi.value = listOf(WifiAddress(bound, 24))
        while (nsd.calls.size < 3) yield()
        nsd.listener.onServiceRegistered(NsdServiceInfo())
        awaitName("android_1a2b")
        job.cancelAndJoin()

        assertEquals(listOf("register", "unregister", "register", "unregister"), nsd.calls)
    }
}
