package com.yadavjii.vidplus.data

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

private enum class LibraryTab(val label: String) {
    ALL("All"),
    FAVORITES("Favourites"),
    RECENT("Recently watched")
}

@Composable
fun LibraryScreen(
    repository: VidPlayRepository,
    onPlayVideo: (VideoEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf(LibraryTab.ALL) }

    val library by repository.observeLibrary()
        .collectAsState(initial = emptyList())

    val favorites by repository.observeFavorites()
        .collectAsState(initial = emptyList())

    val recent by repository.observeRecentlyWatched()
        .collectAsState(initial = emptyList())

    val scope = rememberCoroutineScope()

    val displayedVideos = when (selectedTab) {
        LibraryTab.ALL -> library
        LibraryTab.FAVORITES -> favorites
        LibraryTab.RECENT -> recent
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Text(
            text = "Your Library",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(top = 20.dp, bottom = 16.dp)
        )

        TabRow(
            selectedTabIndex = selectedTab.ordinal
        ) {
            LibraryTab.entries.forEachIndexed { index, tab ->
                Tab(
                    selected = selectedTab.ordinal == index,
                    onClick = { selectedTab = tab },
                    text = { Text(tab.label) }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (displayedVideos.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = when (selectedTab) {
                            LibraryTab.ALL -> Icons.Default.VideoLibrary
                            LibraryTab.FAVORITES -> Icons.Default.Favorite
                            LibraryTab.RECENT -> Icons.Default.History
                        },
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = when (selectedTab) {
                            LibraryTab.ALL -> "Your library is empty"
                            LibraryTab.FAVORITES -> "No favourites yet"
                            LibraryTab.RECENT -> "Nothing watched yet"
                        },
                        style = MaterialTheme.typography.titleMedium
                    )

                    Text(
                        text = "Videos you save and watch will appear here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(
                    items = displayedVideos,
                    key = { it.id }
                ) { video ->
                    LibraryVideoRow(
                        video = video,
                        onPlay = { onPlayVideo(video) },
                        onFavorite = {
                            scope.launch {
                                repository.toggleFavorite(video.id)
                            }
                        },
                        onRemove = {
                            scope.launch {
                                repository.removeVideo(video.id)
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun LibraryVideoRow(
    video: VideoEntity,
    onPlay: () -> Unit,
    onFavorite: () -> Unit,
    onRemove: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        onClick = onPlay
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.titleMedium
                )

                Text(
                    text = video.channelName ?: video.sourceType,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (video.lastPositionMs > 0L) {
                    Text(
                        text = "Resume at ${formatPosition(video.lastPositionMs)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            IconButton(onClick = onFavorite) {
                Icon(
                    Icons.Default.Favorite,
                    contentDescription = "Toggle favourite",
                    tint = if (video.isFavorite)
                        MaterialTheme.colorScheme.primary
                    else
                        MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconButton(onClick = onRemove) {
                Text("×", style = MaterialTheme.typography.titleLarge)
            }
        }
    }
}

private fun formatPosition(positionMs: Long): String {
    val totalSeconds = positionMs / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%d:%02d".format(minutes, seconds)
}
