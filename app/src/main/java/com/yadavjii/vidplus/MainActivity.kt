package com.yadavjii.vidplus

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.yadavjii.vidplus.data.LibraryScreen
import com.yadavjii.vidplus.data.VidPlayContainer
import com.yadavjii.vidplus.data.VidPlayRepository
import com.yadavjii.vidplus.data.VideoEntity
import com.yadavjii.vidplus.extractor.NewPipeEngine
import com.yadavjii.vidplus.extractor.YouTubeCatalogItem
import com.yadavjii.vidplus.extractor.YouTubeVideo
import com.yadavjii.vidplus.player.PlayerScreen
import com.yadavjii.vidplus.search.CatalogScreen
import com.yadavjii.vidplus.search.HomeScreen
import com.yadavjii.vidplus.search.SearchScreen
import com.yadavjii.vidplus.ui.VidPlayTheme
import kotlinx.coroutines.launch

@androidx.media3.common.util.UnstableApi
class MainActivity : ComponentActivity() {

    private fun incomingMedia(): String? {
        return when (intent?.action) {
            Intent.ACTION_VIEW -> intent.dataString
            Intent.ACTION_SEND -> intent.getStringExtra(Intent.EXTRA_TEXT)
            else -> null
        }?.trim()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val sharedMedia = incomingMedia()
        val repository = VidPlayContainer(this).repository

        setContent {
            VidPlayTheme {
                VidPlayApp(sharedMedia, repository)
            }
        }
    }
}

@androidx.media3.common.util.UnstableApi
@Composable
private fun VidPlayApp(
    sharedMedia: String?,
    repository: VidPlayRepository
) {
    var selectedTab by remember(sharedMedia) {
        mutableStateOf(if (sharedMedia.isNullOrBlank()) "Home" else "Player")
    }

    var selectedCatalogUrl by remember {
        mutableStateOf<String?>(null)
    }

    var selectedPlaybackUrl by remember(sharedMedia) {
        mutableStateOf(sharedMedia)
    }

    var selectedSourceUrl by remember(sharedMedia) {
        mutableStateOf(sharedMedia)
    }

    var selectedTitle by remember { mutableStateOf<String?>(null) }
    var selectedUploader by remember { mutableStateOf<String?>(null) }
    var selectedThumbnail by remember { mutableStateOf<String?>(null) }
    var selectedDurationMs by remember { mutableStateOf<Long?>(null) }

    var resolving by remember { mutableStateOf(false) }
    var playbackError by remember { mutableStateOf<String?>(null) }

    val scope = rememberCoroutineScope()
    val tabs = listOf("Home", "Player", "Search", "Library", "Settings")

    fun startYouTubeVideo(video: YouTubeVideo) {
        selectedSourceUrl = video.url
        selectedPlaybackUrl = null
        selectedTitle = video.title
        selectedUploader = video.uploader
        selectedThumbnail = video.thumbnailUrl
        selectedDurationMs = video.durationSeconds * 1000L

        playbackError = null
        resolving = true
        selectedTab = "Player"

        scope.launch {
            try {
                selectedPlaybackUrl = NewPipeEngine.resolveStream(video.url)
            } catch (e: Exception) {
                playbackError = e.cause?.message
                    ?: e.message
                    ?: "Unable to resolve this video."
            } finally {
                resolving = false
            }
        }
    }

    fun startLibraryVideo(video: VideoEntity) {
        selectedSourceUrl = video.sourceUrl
        selectedTitle = video.title
        selectedUploader = video.channelName
        selectedThumbnail = video.thumbnailUrl
        selectedDurationMs = video.durationMs

        playbackError = null
        selectedPlaybackUrl = null
        selectedTab = "Player"

        val isYouTube = video.sourceType == "YOUTUBE"

        if (!isYouTube) {
            selectedPlaybackUrl = video.sourceUrl
            return
        }

        resolving = true
        scope.launch {
            try {
                selectedPlaybackUrl = NewPipeEngine.resolveStream(video.sourceUrl)
            } catch (e: Exception) {
                playbackError = e.cause?.message
                    ?: e.message
                    ?: "Unable to resolve this saved video."
            } finally {
                resolving = false
            }
        }
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                tabs.forEach { tab ->
                    NavigationBarItem(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        icon = {},
                        label = { Text(tab) }
                    )
                }
            }
        }
    ) { padding ->

        when (selectedTab) {
            "Player" -> {
                Column(
                    Modifier
                        .fillMaxSize()
                        .padding(padding)
                ) {
                    playbackError?.let {
                        Text(
                            text = it,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(12.dp)
                        )
                    }

                    if (resolving) {
                        LinearProgressIndicator(
                            Modifier.fillMaxWidth()
                        )
                        Text(
                            "Preparing stream…",
                            modifier = Modifier.padding(12.dp)
                        )
                    } else if (!selectedPlaybackUrl.isNullOrBlank()) {
                        PlayerScreen(
                            initialUrl = selectedPlaybackUrl,
                            initialSourceUrl = selectedSourceUrl,
                            initialTitle = selectedTitle,
                            initialUploader = selectedUploader,
                            initialThumbnailUrl = selectedThumbnail,
                            initialDurationMs = selectedDurationMs,
                            repository = repository,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else if (playbackError == null) {
                        Text(
                            "Choose a video to start playback.",
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }

            "Search" -> {
                val catalogUrl = selectedCatalogUrl

                if (catalogUrl != null) {
                    CatalogScreen(
                        catalogUrl = catalogUrl,
                        onBack = { selectedCatalogUrl = null },
                        onPlay = { video ->
                            startYouTubeVideo(video)
                        }
                    )
                } else {
                    SearchScreen(
                        modifier = Modifier.padding(padding),
                        onOpenCatalog = { item: YouTubeCatalogItem ->
                            selectedCatalogUrl = item.url
                        },
                        onPlay = { video ->
                            startYouTubeVideo(video)
                        }
                    )
                }
            }

            "Library" -> {
                LibraryScreen(
                    repository = repository,
                    onPlayVideo = { video: VideoEntity ->
                        startLibraryVideo(video)
                    },
                    modifier = Modifier.padding(padding)
                )
            }

            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    item {
                        Text(
                            "AY+ VidPlay",
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Text(
                            "Your streaming space.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    item {
                        HorizontalDivider()
                        Text(
                            selectedTab,
                            style = MaterialTheme.typography.titleLarge
                        )
                    }

                    item {
                        when (selectedTab) {
                            "Home" -> {
                                HomeScreen(
                                    onPlay = { video ->
                                        startYouTubeVideo(video)
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            "Settings" -> {
                                Text("Playback, appearance and privacy settings.")
                                Text("No account required.")
                                Text("Shorts feed is excluded by design.")
                            }
                        }
                    }
                }
            }
        }
    }
}
