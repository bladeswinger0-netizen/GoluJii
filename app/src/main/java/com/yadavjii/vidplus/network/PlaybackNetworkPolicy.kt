package com.yadavjii.vidplus.network

enum class PlaybackNetworkMode {
    ADAPTIVE,
    OFFLINE
}

object PlaybackNetworkPolicy {
    /**
     * Keep adaptive streaming enabled on every validated connection.
     * The user's quality selection remains authoritative.
     */
    fun mode(state: ConnectionState): PlaybackNetworkMode {
        return if (state == ConnectionState.OFFLINE) {
            PlaybackNetworkMode.OFFLINE
        } else {
            PlaybackNetworkMode.ADAPTIVE
        }
    }

    /**
     * Maximum supported video height. This is a ceiling, not a forced
     * bitrate or resolution. Auto may select anything up to 2160p.
     */
    const val MAX_VIDEO_HEIGHT = 2160
    const val MAX_VIDEO_WIDTH = 3840
}
