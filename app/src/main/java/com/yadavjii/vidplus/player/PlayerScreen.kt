package com.yadavjii.vidplus.player

import androidx.core.net.toUri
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

@androidx.media3.common.util.UnstableApi
@Composable
fun PlayerScreen(
    repository: VidPlayRepository,
    modifier: Modifier = Modifier,
    initialUrl: String? = null,
    initialSourceUrl: String? = initialUrl,
    initialTitle: String? = null,
    initialUploader: String? = null,
    initialThumbnailUrl: String? = null,
    initialDurationMs: Long? = null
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
        VidPlayMediaConfig.buildPlayer(context)
    }

    var qualityMenuExpanded by remember { mutableStateOf(false) }
    var selectedQuality by remember { mutableStateOf("Auto (up to 4K)") }

    fun applySelectedQuality(label: String) {
        val maxHeight = when (label) {
            "2160p (4K)" -> 2160
            "1440p" -> 1440
            "1080p" -> 1080
            "720p" -> 720
            "480p" -> 480
            "360p" -> 360
            else -> 2160
        }

        player.trackSelectionParameters =
            player.trackSelectionParameters
                .buildUpon()
                .setMaxVideoSize(3840, maxHeight)
                .build()

        selectedQuality = label
        qualityMenuExpanded = false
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

    fun playMedia(
        value: String,
        stableSourceUrl: String = value,
        titleOverride: String? = null,
        uploaderOverride: String? = null,
        thumbnailOverride: String? = null,
        durationOverrideMs: Long? = null
    ) {
        val trimmed = value.trim()
        val stableSource = stableSourceUrl.trim()
        val uri = trimmed.toUri()
        val sourceUri = stableSource.toUri()
        val scheme = uri.scheme?.lowercase()
        val sourceHost = sourceUri.host?.lowercase().orEmpty()

        if (scheme !in listOf("https", "http", "content", "file")) {
            status = "Enter a valid media URL or local media URI."
            return
        }

        val isYouTubeSource =
            sourceHost == "youtu.be" ||
            sourceHost == "youtube.com" ||
            sourceHost.endsWith(".youtube.com")

        if (isYouTubeSource && trimmed == stableSource) {
            status = "YouTube links must be resolved before playback."
            return
        }

        val videoId = UUID.nameUUIDFromBytes(
            stableSource.toByteArray(Charsets.UTF_8)
        ).toString()

        val title = titleOverride?.takeIf { it.isNotBlank() }
            ?: uri.lastPathSegment?.substringBefore("?")?.takeIf { it.isNotBlank() }
            ?: uri.host
            ?: "Video"

        val sourceType = when {
            isYouTubeSource -> "YOUTUBE"
            sourceUri.scheme.equals("content", true) ||
                sourceUri.scheme.equals("file", true) -> "LOCAL"
            else -> "DIRECT_URL"
        }

        scope.launch {
            try {
                val existing = repository.findVideo(videoId)

                repository.saveVideo(
                    VideoEntity(
                        id = videoId,
                        title = title,
                        sourceUrl = stableSource,
                        sourceType = sourceType,
                        channelName = uploaderOverride ?: existing?.channelName,
                        thumbnailUrl = thumbnailOverride ?: existing?.thumbnailUrl,
                        durationMs = durationOverrideMs ?: existing?.durationMs ?: 0L,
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

                player.setMediaItem(
                    VidPlayMediaConfig.mediaItem(uri),
                    savedPosition.coerceAtLeast(0L)
                )
                player.prepare()
                player.playWhenReady = true
            } catch (exception: Exception) {
                status = "Unable to open media: ${exception.message}"
            }
        }
    }

    LaunchedEffect(
        initialUrl,
        initialSourceUrl,
        initialTitle,
        initialUploader,
        initialThumbnailUrl,
        initialDurationMs
    ) {
        if (!initialUrl.isNullOrBlank()) {
            playMedia(
                value = initialUrl,
                stableSourceUrl = initialSourceUrl ?: initialUrl,
                titleOverride = initialTitle,
                uploaderOverride = initialUploader,
                thumbnailOverride = initialThumbnailUrl,
                durationOverrideMs = initialDurationMs
            )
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

        Box(modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { qualityMenuExpanded = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Playback quality: $selectedQuality")
            }

            DropdownMenu(
                expanded = qualityMenuExpanded,
                onDismissRequest = { qualityMenuExpanded = false }
            ) {
                listOf(
                    "Auto (up to 4K)",
                    "2160p (4K)",
                    "1440p",
                    "1080p",
                    "720p",
                    "480p",
                    "360p"
                ).forEach { quality ->
                    DropdownMenuItem(
                        text = { Text(quality) },
                        onClick = { applySelectedQuality(quality) }
                    )
                }
            }
        }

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
