package com.yadavjii.vidplus.player

import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory

@androidx.media3.common.util.UnstableApi
object VidPlayMediaConfig {

    private const val USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/131.0.0.0 Mobile Safari/537.36"

    fun buildPlayer(context: Context): ExoPlayer {
        val httpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent(USER_AGENT)
            .setConnectTimeoutMs(20000)
            .setReadTimeoutMs(30000)
            .setAllowCrossProtocolRedirects(true)
            .setDefaultRequestProperties(
                mapOf(
                    "Accept" to "*/*",
                    "Accept-Language" to "en-US,en;q=0.9"
                )
            )

        val dataSourceFactory = DefaultDataSource.Factory(
            context.applicationContext,
            httpFactory
        )

        val mediaSourceFactory =
            DefaultMediaSourceFactory(dataSourceFactory)

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(20_000, 50_000, 1_500, 3_000)
            .setBackBuffer(15_000, true)
            .build()

        return ExoPlayer.Builder(context)
            .setMediaSourceFactory(mediaSourceFactory)
            .setLoadControl(loadControl)
            .build()
            .also(::applyQuality)
    }

    fun mediaItem(uri: Uri): MediaItem = mediaItem(uri.toString())

    fun mediaItem(url: String): MediaItem {
        val builder = MediaItem.Builder().setUri(url)

        when {
            url.contains("/manifest/dash", ignoreCase = true) ||
                url.contains(".mpd", ignoreCase = true) ->
                builder.setMimeType(MimeTypes.APPLICATION_MPD)

            url.contains("/manifest/hls", ignoreCase = true) ||
                url.contains(".m3u8", ignoreCase = true) ->
                builder.setMimeType(MimeTypes.APPLICATION_M3U8)
        }

        return builder.build()
    }

    fun applyQuality(player: ExoPlayer) {
        player.trackSelectionParameters =
            player.trackSelectionParameters.buildUpon()
                .setMaxVideoSize(3840, 2160)
                .build()
    }
}
