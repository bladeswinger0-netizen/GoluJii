package com.yadavjii.vidplus.network

import android.content.Context

object VidPlayNetwork {
    @Volatile
    private var monitor: NetworkMonitor? = null

    fun monitor(context: Context): NetworkMonitor {
        return monitor ?: synchronized(this) {
            monitor ?: NetworkMonitor(context.applicationContext)
                .also { monitor = it }
        }
    }
}
