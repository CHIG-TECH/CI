package com.example.offline

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import com.example.data.model.NetworkStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

interface ConnectivityProvider {
    val networkStatus: StateFlow<NetworkStatus>
    fun refreshNow(): NetworkStatus
    fun unregister() {}
}

class AndroidNetworkMonitor(context: Context) : ConnectivityProvider {
    private val connectivityManager =
        context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    private val _networkStatus = MutableStateFlow(queryCurrentStatus())
    override val networkStatus: StateFlow<NetworkStatus> = _networkStatus.asStateFlow()

    private var callbackRegistered = false

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            _networkStatus.value = queryCurrentStatus()
        }

        override fun onLost(network: Network) {
            _networkStatus.value = queryCurrentStatus()
        }

        override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
            _networkStatus.value = statusFromCapabilities(capabilities)
        }
    }

    init {
        try {
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            connectivityManager?.registerNetworkCallback(request, networkCallback)
            callbackRegistered = true
        } catch (_: Exception) {
            // Gracefully stay on synchronous snapshot if platform restricts callback registration
            callbackRegistered = false
        }
    }

    override fun refreshNow(): NetworkStatus {
        val current = queryCurrentStatus()
        _networkStatus.value = current
        return current
    }

    override fun unregister() {
        if (callbackRegistered) {
            try {
                connectivityManager?.unregisterNetworkCallback(networkCallback)
            } catch (_: Exception) {
                // Already unregistered or unavailable
            }
            callbackRegistered = false
        }
    }

    private fun queryCurrentStatus(): NetworkStatus {
        val cm = connectivityManager ?: return NetworkStatus(isOnline = false, transportLabel = "Offline")
        return try {
            val active = cm.activeNetwork ?: return NetworkStatus(isOnline = false, transportLabel = "Offline")
            val caps = cm.getNetworkCapabilities(active)
                ?: return NetworkStatus(isOnline = false, transportLabel = "Offline")
            statusFromCapabilities(caps)
        } catch (_: Exception) {
            NetworkStatus(isOnline = false, transportLabel = "Offline")
        }
    }

    private fun statusFromCapabilities(caps: NetworkCapabilities): NetworkStatus {
        val hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        val isWifi = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
        val isCellular = caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
        val isEthernet = caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
        val isMetered = !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)

        val label = when {
            !hasInternet -> "Offline"
            isWifi -> "Wi-Fi"
            isCellular -> "Mobile Data"
            isEthernet -> "Ethernet"
            else -> "Connected"
        }
        return NetworkStatus(
            isOnline = hasInternet,
            isWifi = isWifi,
            isMetered = isMetered,
            transportLabel = label,
        )
    }
}
