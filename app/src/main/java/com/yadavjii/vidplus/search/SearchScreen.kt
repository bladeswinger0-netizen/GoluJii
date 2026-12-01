package com.yadavjii.vidplus.search

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.yadavjii.vidplus.extractor.NewPipeEngine
import com.yadavjii.vidplus.extractor.YouTubeCatalogItem
import com.yadavjii.vidplus.extractor.YouTubeVideo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.URL

@Composable
fun SearchScreen(
    onPlay: (YouTubeVideo) -> Unit,
    onOpenCatalog: (YouTubeCatalogItem) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<YouTubeVideo>>(emptyList()) }
    var catalogs by remember { mutableStateOf<List<YouTubeCatalogItem>>(emptyList()) }
    var hasMore by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun runSearch(loadMore: Boolean) {
        if (query.isBlank() || loading) return

        scope.launch {
            loading = true
            error = null
            try {
                val page = NewPipeEngine.search(query, loadMore)
                results = if (loadMore) {
                    (results + page.videos).distinctBy { it.url }
                } else {
                    page.videos.distinctBy { it.url }
                }
                hasMore = page.hasMore

                if (!loadMore) {
                    catalogs = NewPipeEngine.searchCatalog(query)
                }

                if (results.isEmpty() && catalogs.isEmpty()) {
                    error = "No matching videos, channels or playlists found."
                }
            } catch (e: Exception) {
                error = e.cause?.message ?: e.message ?: "Search failed."
            } finally {
                loading = false
            }
        }
    }

    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Discover", style = MaterialTheme.typography.headlineMedium)

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Search YouTube") },
            singleLine = true
        )

        Button(
            onClick = { runSearch(false) },
            enabled = query.isNotBlank() && !loading,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Search")
        }

        if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())

        error?.let {
            Text(it, color = MaterialTheme.colorScheme.error)
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (catalogs.isNotEmpty()) {
                item {
                    Text(
                        "Channels and playlists",
                        style = MaterialTheme.typography.titleLarge
                    )
                }

                items(catalogs, key = { it.type + ":" + it.url }) { item ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenCatalog(item) }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            VideoThumbnail(
                                item.thumbnailUrl,
                                Modifier.size(76.dp)
                            )
                            Column(Modifier.weight(1f)) {
                                Text(
                                    item.type.lowercase()
                                        .replaceFirstChar { it.uppercase() },
                                    color = MaterialTheme.colorScheme.primary,
                                    style = MaterialTheme.typography.labelMedium
                                )
                                Text(
                                    item.title,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                if (item.uploader.isNotBlank()) {
                                    Text(
                                        item.uploader,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                Text(
                                    "Open",
                                    color = MaterialTheme.colorScheme.primary,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }

            if (results.isNotEmpty()) {
                item {
                    Text(
                        "Videos",
                        style = MaterialTheme.typography.titleLarge
                    )
                }
            }

            items(results, key = { it.url }) { video ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPlay(video) }
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        VideoThumbnail(
                            video.thumbnailUrl,
                            Modifier.width(124.dp).height(76.dp)
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                video.title,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 3
                            )
                            Text(
                                video.uploader +
                                    if (video.uploaderVerified) "  ✓" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (video.viewCount > 0) {
                                Text(
                                    formatViews(video.viewCount) + " views",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            if (video.durationSeconds > 0) {
                                Text(
                                    formatDuration(video.durationSeconds),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            Text(
                                "Tap to play",
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }

            if (hasMore) {
                item {
                    OutlinedButton(
                        onClick = { runSearch(true) },
                        enabled = !loading,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Load more videos")
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoThumbnail(url: String, modifier: Modifier = Modifier) {
    var bitmap by remember(url) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(url) {
        bitmap = if (url.isBlank()) null else withContext(Dispatchers.IO) {
            try {
                URL(url).openConnection().apply {
                    connectTimeout = 15_000
                    readTimeout = 20_000
                }.getInputStream().use { BitmapFactory.decodeStream(it) }
            } catch (_: Exception) {
                null
            }
        }
    }

    if (bitmap != null) {
        Image(
            bitmap = bitmap!!.asImageBitmap(),
            contentDescription = "Thumbnail",
            modifier = modifier,
            contentScale = ContentScale.Crop
        )
    } else {
        Surface(
            modifier = modifier,
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text("▶")
            }
        }
    }
}

private fun formatDuration(seconds: Long): String {
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    val secs = seconds % 60
    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, minutes, secs)
    } else {
        "%d:%02d".format(minutes, secs)
    }
}

private fun formatViews(count: Long): String {
    return when {
        count >= 1_000_000_000 -> "%.1fB".format(count / 1_000_000_000.0)
        count >= 1_000_000 -> "%.1fM".format(count / 1_000_000.0)
        count >= 1_000 -> "%.1fK".format(count / 1_000.0)
        else -> count.toString()
    }
}
