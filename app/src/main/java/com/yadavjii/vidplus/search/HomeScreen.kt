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
import com.yadavjii.vidplus.extractor.YouTubeVideo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.URL

@Composable
fun HomeScreen(
    onPlay: (YouTubeVideo) -> Unit,
    modifier: Modifier = Modifier
) {
    var videos by remember { mutableStateOf<List<YouTubeVideo>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun refresh() {
        scope.launch {
            loading = true
            error = null
            try {
                val page = NewPipeEngine.homeFeed()
                videos = page.videos
                if (videos.isEmpty()) {
                    error = "The YouTube feed returned no supported videos."
                }
            } catch (e: Exception) {
                error = e.cause?.message ?: e.message
                    ?: "Unable to load the YouTube Home feed."
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(Unit) {
        refresh()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    "AY+ VidPlay",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    "Discover videos",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            OutlinedButton(
                onClick = { refresh() },
                enabled = !loading
            ) {
                Text("Refresh")
            }
        }

        if (loading) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
        }

        error?.let {
            Text(
                it,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium
            )
            OutlinedButton(
                onClick = { refresh() },
                enabled = !loading
            ) {
                Text("Try again")
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(videos, key = { it.url }) { video ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPlay(video) }
                ) {
                    Column {
                        HomeThumbnail(
                            url = video.thumbnailUrl,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                        )

                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                video.title,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 2
                            )

                            Text(
                                video.uploader +
                                    if (video.uploaderVerified) "  ✓" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            val details = buildList {
                                if (video.viewCount > 0) {
                                    add(formatHomeViews(video.viewCount))
                                }
                                if (video.durationSeconds > 0) {
                                    add(formatHomeDuration(video.durationSeconds))
                                }
                            }.joinToString("  •  ")

                            if (details.isNotBlank()) {
                                Text(
                                    details,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeThumbnail(
    url: String,
    modifier: Modifier = Modifier
) {
    var bitmap by remember(url) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(url) {
        bitmap = if (url.isBlank()) null else withContext(Dispatchers.IO) {
            try {
                URL(url).openConnection().apply {
                    connectTimeout = 15_000
                    readTimeout = 20_000
                }.getInputStream().use { input ->
                    BitmapFactory.decodeStream(input)
                }
            } catch (_: Exception) {
                null
            }
        }
    }

    if (bitmap != null) {
        Image(
            bitmap = bitmap!!.asImageBitmap(),
            contentDescription = "Video thumbnail",
            modifier = modifier,
            contentScale = ContentScale.Crop
        )
    } else {
        Box(
            modifier = modifier,
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
    }
}

private fun formatHomeViews(value: Long): String = when {
    value >= 1_000_000_000 -> "%.1fB views".format(value / 1_000_000_000.0)
    value >= 1_000_000 -> "%.1fM views".format(value / 1_000_000.0)
    value >= 1_000 -> "%.1fK views".format(value / 1_000.0)
    else -> "$value views"
}

private fun formatHomeDuration(seconds: Long): String {
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    val remaining = seconds % 60
    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, minutes, remaining)
    } else {
        "%d:%02d".format(minutes, remaining)
    }
}
