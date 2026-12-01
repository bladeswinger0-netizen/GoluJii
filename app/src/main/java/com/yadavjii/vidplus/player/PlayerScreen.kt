package com.yadavjii.vidplus.player

import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.yadavjii.vidplus.data.VidPlayRepository
import com.yadavjii.vidplus.data.VideoEntity
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.UUID

@Composable
fun PlayerScreen(
    initialUrl: String? = null,
    repository: VidPlayRepository,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var mediaUrl by remember(initialUrl) {
        mutableStateOf(initialUrl.orEmpty())
    }

    var status by remember {
        mutableStateOf("Ready to play supported media")
    }

    var currentVideoId by remember {
        mutableStateOf<String?>(null)
    }

    var completedVideoId by remember {
        mutableStateOf<String?>(null)
    }

    val player = remember {
        ExoPlayer.Builder(context).build()
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlayerError(
                error: androidx.media3.common.PlaybackException
            ) {
                status = "Playback error: ${error.errorCodeName}"
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                status = when (playbackState) {
                    Player.STATE_BUFFERING -> "Buffering…"
                    Player.STATE_READY -> "Player ready"
                    Player.STATE_ENDED -> {
                        completedVideoId = currentVideoId
                        "Playback finished"
                    }
                    else -> status
                }
            }
        }

        player.addListener(listener)

        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }

    fun playMedia(value: String) {
        val trimmed = value.trim()
        val uri = Uri.parse(trimmed)
        val scheme = uri.scheme?.lowercase()

        if (scheme !in listOf("https", "http", "content", "file")) {
            status = "Enter a valid media URL or local media URI."
            return
        }

        val host = uri.host?.lowercase().orEmpty()
        if (
            host == "youtu.be" ||
            host == "youtube.com" ||
            host.endsWith(".youtube.com")
        ) {
            status = "YouTube links require the official YouTube playback route. This direct-media player cannot play webpage links."
            return
        }

        val videoId = UUID.nameUUIDFromBytes(
            trimmed.toByteArray(Charsets.UTF_8)
        ).toString()

        val title = uri.lastPathSegment
            ?.substringBefore("?")
            ?.takeIf { it.isNotBlank() }
            ?: uri.host
            ?: "Local video"

        val sourceType = when (scheme) {
            "content", "file" -> "LOCAL"
            else -> "DIRECT_URL"
        }

        scope.launch {
            try {
                val existing = repository.findVideo(videoId)

                repository.saveVideo(
                    VideoEntity(
                        id = videoId,
                        title = existing?.title ?: title,
                        sourceUrl = trimmed,
                        sourceType = sourceType,
                        channelName = existing?.channelName,
                        thumbnailUrl = existing?.thumbnailUrl,
                        durationMs = existing?.durationMs ?: 0L,
                        addedAt = existing?.addedAt ?: System.currentTimeMillis(),
                        lastPlayedAt = existing?.lastPlayedAt ?: 0L,
                        lastPositionMs = existing?.lastPositionMs ?: 0L,
                        isFavorite = existing?.isFavorite ?: false,
                        isShortsContent = false
                    )
                )

                currentVideoId = videoId
                completedVideoId = null
                status = "Preparing media…"

                val savedPosition = existing?.lastPositionMs ?: 0L
                val resumePosition =
                    if (savedPosition > 0L) savedPosition else 0L

                player.setMediaItem(
                    MediaItem.fromUri(uri),
                    resumePosition
                )
                player.prepare()
                player.playWhenReady = true
            } catch (exception: Exception) {
                status = "Unable to open media: ${exception.message}"
            }
        }
    }

    LaunchedEffect(initialUrl) {
        if (!initialUrl.isNullOrBlank()) {
            playMedia(initialUrl)
        }
    }

    // Save progress periodically, including while paused.
    LaunchedEffect(player, currentVideoId) {
        val videoId = currentVideoId ?: return@LaunchedEffect

        while (true) {
            delay(5_000)

            val duration = player.duration
            val position = player.currentPosition.coerceAtLeast(0L)

            if (duration > 0L) {
                repository.recordPlayback(
                    videoId = videoId,
                    positionMs = position.coerceAtMost(duration)
                )
            } else {
                repository.recordPlayback(
                    videoId = videoId,
                    positionMs = position
                )
            }
        }
    }

    LaunchedEffect(completedVideoId) {
        val videoId = completedVideoId ?: return@LaunchedEffect

        repository.recordPlayback(
            videoId = videoId,
            positionMs = 0L,
            completed = true
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            "Video Player",
            style = MaterialTheme.typography.headlineMedium
        )

        OutlinedTextField(
            value = mediaUrl,
            onValueChange = { mediaUrl = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Media URL or local URI") },
            placeholder = {
                Text("https://example.com/video.mp4")
            },
            singleLine = true
        )

        Button(
            onClick = { playMedia(mediaUrl) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Play")
        }

        AndroidView(
            factory = { viewContext ->
                PlayerView(viewContext).apply {
                    this.player = player
                    useController = true
                }
            },
            update = { it.player = player },
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
        )

        Text(
            status,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Text(
            "Playback position is saved locally. Compatible direct media streams and accessible local media are supported.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
