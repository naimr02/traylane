package com.naimr02.traylane.web

import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.transformLatest
import java.net.Inet4Address
import java.net.InetAddress
import java.nio.ByteBuffer

data class WifiAddress(val address: Inet4Address, val prefixLength: Int, val network: Network? = null) {
    /** Whether [other] is on the same subnet as this address. */
    fun contains(other: InetAddress): Boolean {
        if (other !is Inet4Address || prefixLength !in 1..32) return false
        val mask = -1 shl (32 - prefixLength)
        return (address.toInt() and mask) == (other.toInt() and mask)
    }

    private fun Inet4Address.toInt(): Int = ByteBuffer.wrap(this.address).int
}

/** The IPv4 address of every connected Wi-Fi network. Cellular and VPN networks never match. */
fun wifiAddresses(connectivityManager: ConnectivityManager): Flow<List<WifiAddress>> = callbackFlow {
    val callback = object : ConnectivityManager.NetworkCallback() {
        private val addresses = LinkedHashMap<Network, WifiAddress>()

        override fun onLinkPropertiesChanged(network: Network, linkProperties: LinkProperties) {
            val found = linkProperties.linkAddresses.firstNotNullOfOrNull { link ->
                val address = link.address
                if (address is Inet4Address && !address.isLoopbackAddress && !address.isLinkLocalAddress) {
                    WifiAddress(address, link.prefixLength, network)
                } else {
                    null
                }
            }
            if (found == null) addresses.remove(network) else addresses[network] = found
            trySend(addresses.values.toList())
        }

        override fun onLost(network: Network) {
            addresses.remove(network)
            trySend(addresses.values.toList())
        }
    }
    val request = NetworkRequest.Builder()
        .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
        .build()
    connectivityManager.registerNetworkCallback(request, callback)
    awaitClose { connectivityManager.unregisterNetworkCallback(callback) }
}

/** Returns once [bound] has been gone from Wi-Fi for [graceMillis] without coming back. */
@OptIn(ExperimentalCoroutinesApi::class)
suspend fun Flow<List<WifiAddress>>.awaitLoss(bound: InetAddress, graceMillis: Long) {
    map { addresses -> addresses.any { it.address == bound } }
        .distinctUntilChanged()
        .transformLatest { present ->
            if (!present) {
                delay(graceMillis)
                emit(Unit)
            }
        }
        .first()
}
