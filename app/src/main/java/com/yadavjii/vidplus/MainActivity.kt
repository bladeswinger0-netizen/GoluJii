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
import com.yadavjii.vidplus.player.PlayerScreen
import com.yadavjii.vidplus.ui.VidPlayTheme

class MainActivity : ComponentActivity() {

    private fun incomingMedia(): String? {
        return when (intent?.action) {
            Intent.ACTION_VIEW -> intent.dataString
            Intent.ACTION_SEND ->
                intent.getStringExtra(Intent.EXTRA_TEXT)
            else -> null
        }?.trim()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val sharedMedia = incomingMedia()
        val repository = VidPlayContainer(this).repository

        setContent {
            VidPlayTheme {
                VidPlayApp(
                    sharedMedia = sharedMedia,
                    repository = repository
                )
            }
        }
    }
}

@Composable
private fun VidPlayApp(
    sharedMedia: String?,
    repository: VidPlayRepository
) {
    var selectedTab by remember(sharedMedia) {
        mutableStateOf(
            if (sharedMedia.isNullOrBlank()) "Home" else "Player"
        )
    }

    var selectedVideoUrl by remember(sharedMedia) {
        mutableStateOf(sharedMedia)
    }

    val tabs = listOf(
        "Home", "Player", "Search",
        "Library", "Downloads", "Settings"
    )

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
                PlayerScreen(
                    initialUrl = selectedVideoUrl,
                    repository = repository,
                    modifier = Modifier.padding(padding)
                )
            }

            "Library" -> {
                LibraryScreen(
                    repository = repository,
                    onPlayVideo = { video: VideoEntity ->
                        selectedVideoUrl = video.sourceUrl
                        selectedTab = "Player"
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
                            "Your video space.",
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
                                Text("Welcome to AY+ VidPlay.")
                                Text("Your library and supported video sources will appear here.")
                                Button(onClick = { selectedTab = "Player" }) {
                                    Text("Open Video Player")
                                }
                            }

                            "Search" -> Text(
                                "Discovery integration is under development. No fake search results."
                            )

                            "Downloads" -> Text(
                                "Authorized downloads will be managed here."
                            )

                            "Settings" -> Text(
                                "Playback, appearance and privacy settings."
                            )
                        }
                    }

                    item {
                        Card {
                            Column(
                                Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    "Shorts Zero",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    "Shorts are excluded from AY+ VidPlay by design."
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
