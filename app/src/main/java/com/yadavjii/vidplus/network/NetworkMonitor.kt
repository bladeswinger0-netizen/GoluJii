package com.yadavjii.vidplus.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

enum class ConnectionState {
    OFFLINE,
    WIFI,
    MOBILE,
    ETHERNET,
    OTHER
}

class NetworkMonitor(context: Context) {
    private val manager = context.applicationContext
        .getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    fun observe(): Flow<ConnectionState> = callbackFlow {
        fun currentState(): ConnectionState {
            val network = manager.activeNetwork ?: return ConnectionState.OFFLINE
            val capabilities = manager.getNetworkCapabilities(network)
                ?: return ConnectionState.OFFLINE

            if (!capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) ||
                !capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            ) return ConnectionState.OFFLINE

            return when {
                capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ->
                    ConnectionState.WIFI
                capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ->
                    ConnectionState.MOBILE
                capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ->
                    ConnectionState.ETHERNET
                else -> ConnectionState.OTHER
            }
        }

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                trySend(currentState())
            }

            override fun onLost(network: Network) {
                trySend(currentState())
            }

            override fun onCapabilitiesChanged(
                network: Network,
                capabilities: NetworkCapabilities
            ) {
                trySend(currentState())
            }
        }

        try {
            manager.registerNetworkCallback(NetworkRequest.Builder().build(), callback)
            trySend(currentState())
        } catch (error: Exception) {
            trySend(ConnectionState.OFFLINE)
        }

        awaitClose {
            try {
                manager.unregisterNetworkCallback(callback)
            } catch (_: Exception) {
            }
        }
    }.distinctUntilChanged()
}
