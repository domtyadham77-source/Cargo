package com.example.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Real-time internet connectivity tracker used both to display the offline alert banner
 * and to abort/prevent network mutations so disconnected requests never hang or double-submit.
 */
class NetworkMonitor(context: Context) {
    private val appContext = context.applicationContext
    private val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _isOnlineFlow = MutableStateFlow(isCurrentlyConnected())
    val isOnlineFlow: StateFlow<Boolean> = _isOnlineFlow.asStateFlow()

    private var offlineDebounceJob: Job? = null
    private var callback: ConnectivityManager.NetworkCallback? = null

    init {
        val manager = cm
        if (manager != null) {
            val netCallback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    scheduleRefresh(immediateOnOnline = true)
                }

                override fun onLost(network: Network) {
                    scheduleRefresh(immediateOnOnline = false)
                }

                override fun onCapabilitiesChanged(
                    network: Network,
                    networkCapabilities: NetworkCapabilities
                ) {
                    scheduleRefresh(immediateOnOnline = true)
                }
            }
            callback = netCallback
            runCatching { manager.registerDefaultNetworkCallback(netCallback) }
        }
    }

    private fun scheduleRefresh(immediateOnOnline: Boolean) {
        scope.launch {
            val connectedNow = isCurrentlyConnected()
            if (connectedNow && immediateOnOnline) {
                offlineDebounceJob?.cancel()
                _isOnlineFlow.value = true
            } else if (!connectedNow) {
                offlineDebounceJob?.cancel()
                offlineDebounceJob = launch {
                    delay(450L)
                    _isOnlineFlow.value = isCurrentlyConnected()
                }
            }
        }
    }

    fun isCurrentlyConnected(): Boolean {
        val manager = cm ?: return true
        val network = manager.activeNetwork ?: return false
        val caps = manager.getNetworkCapabilities(network) ?: return false
        val hasTransport = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
        if (!hasTransport) return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    fun unregister() {
        val manager = cm
        val cb = callback
        if (manager != null && cb != null) {
            runCatching { manager.unregisterNetworkCallback(cb) }
        }
        callback = null
        scope.cancel()
    }
}
