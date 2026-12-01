package com.yadavjii.vidplus.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.yadavjii.vidplus.extractor.NewPipeEngine
import com.yadavjii.vidplus.extractor.YouTubeBrowsePage
import com.yadavjii.vidplus.extractor.YouTubeVideo
import kotlinx.coroutines.launch

@Composable
fun CatalogScreen(
    catalogUrl: String,
    onPlay: (YouTubeVideo) -> Unit,
    onBack: () -> Unit
) {
    var page by remember(catalogUrl) { mutableStateOf<YouTubeBrowsePage?>(null) }
    var loading by remember(catalogUrl) { mutableStateOf(true) }
    var error by remember(catalogUrl) { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun loadCatalog() {
        loading = true
        error = null
        scope.launch {
            try {
                page = NewPipeEngine.browseCatalog(catalogUrl)
            } catch (e: Exception) {
                error = e.message ?: "Unable to load this page."
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(catalogUrl) {
        loadCatalog()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) {
                Text("Back")
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = page?.title ?: "Loading collection",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f)
            )
        }

        when {
            loading -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }

            error != null -> Column(
                modifier = Modifier.fillMaxWidth().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(error ?: "Unable to load content.")
                Spacer(Modifier.height(12.dp))
                Button(onClick = { loadCatalog() }) {
                    Text("Try again")
                }
            }

            page?.videos.isNullOrEmpty() -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text("No playable videos were returned.")
            }

            else -> {
                Text(
                    text = "${page?.type?.lowercase()?.replaceFirstChar { it.uppercase() }} · ${page?.videos?.size ?: 0} videos",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 10.dp)
                )

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(page?.videos ?: emptyList(), key = { it.url }) { video ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPlay(video) }
                        ) {
                            Column(Modifier.padding(14.dp)) {
                                Text(
                                    video.title,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                if (video.uploader.isNotBlank()) {
                                    Text(
                                        video.uploader,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                TextButton(onClick = { onPlay(video) }) {
                                    Text("Play")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
