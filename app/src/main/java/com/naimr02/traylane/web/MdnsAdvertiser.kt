package com.naimr02.traylane.web

import android.content.Context
import android.net.Network
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.os.ext.SdkExtensions
import androidx.annotation.ChecksSdkIntAtLeast
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onStart
import java.net.InetAddress
import java.util.Locale

private const val SERVICE_NAME = "Traylane"
private const val SERVICE_TYPE = "_http._tcp"
private const val HOSTNAME_EXTENSION = 22
private const val NO_LOCK_EXTENSION = 7
private val HOSTNAME = Regex("[A-Za-z0-9_-]{1,63}")

@ChecksSdkIntAtLeast(parameter = 0, extension = Build.VERSION_CODES.TIRAMISU)
private fun hasTiramisuExtension(version: Int): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
        SdkExtensions.getExtensionVersion(Build.VERSION_CODES.TIRAMISU) >= version

/** Advertises the web server on [network] for as long as the result is collected. */
fun advertiseWebServer(context: Context, network: Network?, port: Int): Flow<String?> {
    val nsdManager = context.getSystemService(NsdManager::class.java) ?: return flowOf(null)
    val service = NsdServiceInfo().apply {
        serviceName = SERVICE_NAME
        serviceType = SERVICE_TYPE
        setPort(port)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) setNetwork(network)
    }
    // Older versions only hear requests for the service while an app holds this lock.
    val lock = if (hasTiramisuExtension(NO_LOCK_EXTENSION)) {
        null
    } else {
        context.applicationContext.getSystemService(WifiManager::class.java)
            .createMulticastLock("traylane:web")
            .apply { setReferenceCounted(false) }
    }
    return advertisedHostname(
        register = { nsdManager.registerService(service, NsdManager.PROTOCOL_DNS_SD, it) },
        unregister = nsdManager::unregisterService,
        hostnameOf = { if (hasTiramisuExtension(HOSTNAME_EXTENSION)) it.hostname else null },
    )
        .onStart { lock?.acquire() }
        .onCompletion { lock?.release() }
}

/**
 * Registers when collected and unregisters when collection ends. Emits the name Android chose,
 * without `.local`, or null while there is no usable one. A refusal only means there is no name.
 */
internal fun advertisedHostname(
    register: (NsdManager.RegistrationListener) -> Unit,
    unregister: (NsdManager.RegistrationListener) -> Unit,
    hostnameOf: (NsdServiceInfo) -> String?,
): Flow<String?> = callbackFlow {
    val listener = object : NsdManager.RegistrationListener {
        override fun onServiceRegistered(serviceInfo: NsdServiceInfo) {
            // Browsers send the host in lower case, and mDNS names ignore case.
            trySend(hostnameOf(serviceInfo)?.takeIf(HOSTNAME::matches)?.lowercase(Locale.ROOT))
        }

        override fun onRegistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
            trySend(null)
        }

        override fun onServiceUnregistered(serviceInfo: NsdServiceInfo) {
            trySend(null)
        }

        override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) = Unit
    }
    val registered = try {
        register(listener)
        true
    } catch (_: RuntimeException) {
        trySend(null)
        false
    }
    awaitClose {
        if (registered) {
            try {
                unregister(listener)
            } catch (_: IllegalArgumentException) {
                // Older versions throw when the registration has already failed or ended.
            }
        }
    }
}

/**
 * Runs [advertise] while [bound] is on Wi-Fi. A registration belongs to one network, so losing
 * Wi-Fi ends it and coming back starts a new one.
 */
@OptIn(ExperimentalCoroutinesApi::class)
fun Flow<List<WifiAddress>>.hostnamesWhileOnWifi(
    bound: InetAddress,
    advertise: (WifiAddress) -> Flow<String?>,
): Flow<String?> = map { addresses -> addresses.firstOrNull { it.address == bound } }
    .distinctUntilChanged()
    .flatMapLatest { wifi -> if (wifi == null) flowOf(null) else advertise(wifi) }
