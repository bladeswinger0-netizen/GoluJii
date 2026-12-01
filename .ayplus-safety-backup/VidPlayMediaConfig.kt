package com.yadavjii.vidplus.player

import android.net.Uri

import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.exoplayer.ExoPlayer

object VidPlayMediaConfig {

    fun mediaItem(uri: Uri): MediaItem = mediaItem(uri.toString())

    fun mediaItem(url: String): MediaItem {
        val builder = MediaItem.Builder().setUri(url)

        when {
            url.contains("/manifest/dash", ignoreCase = true) ||
            url.contains(".mpd", ignoreCase = true) -> {
                builder.setMimeType(MimeTypes.APPLICATION_MPD)
            }

            url.contains("/manifest/hls", ignoreCase = true) ||
            url.contains(".m3u8", ignoreCase = true) -> {
                builder.setMimeType(MimeTypes.APPLICATION_M3U8)
            }
        }

        return builder.build()
    }

    fun applyQuality(player: ExoPlayer) {
        player.trackSelectionParameters =
            player.trackSelectionParameters
                .buildUpon()
                .setMaxVideoSize(3840, 2160)
                .build()
    }
}
