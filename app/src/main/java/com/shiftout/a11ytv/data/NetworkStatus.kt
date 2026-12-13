package com.shiftout.a11ytv.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

enum class ConnectionType { NONE, WIFI, ETHERNET, OTHER }

data class NetworkStatus(
    val connection: ConnectionType = ConnectionType.NONE,
    /** True once Android has confirmed the network actually reaches the internet. */
    val hasInternet: Boolean = false,
    val vpnActive: Boolean = false,
)

/**
 * Live status of the default network. While a VPN is up, the default network is the
 * VPN, and Android reports the underlying transport (Wi-Fi or Ethernet) on it as well.
 */
fun Context.networkStatusFlow(): Flow<NetworkStatus> = callbackFlow {
    val cm = getSystemService(ConnectivityManager::class.java)

    val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
            trySend(caps.toStatus())
        }

        override fun onLost(network: Network) {
            trySend(NetworkStatus())
        }
    }

    trySend(cm.getNetworkCapabilities(cm.activeNetwork).toStatus())
    cm.registerDefaultNetworkCallback(callback)
    awaitClose { cm.unregisterNetworkCallback(callback) }
}.distinctUntilChanged()

private fun NetworkCapabilities?.toStatus(): NetworkStatus {
    if (this == null) return NetworkStatus()
    val type = when {
        hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> ConnectionType.ETHERNET
        hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> ConnectionType.WIFI
        else -> ConnectionType.OTHER
    }
    return NetworkStatus(
        connection = type,
        hasInternet = hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED),
        vpnActive = hasTransport(NetworkCapabilities.TRANSPORT_VPN),
    )
}
