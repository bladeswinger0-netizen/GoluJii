package com.yadavjii.vidplus.data

import kotlinx.coroutines.flow.Flow
import java.util.UUID

class VidPlayRepository(
    private val database: VidPlayDatabase
) {
    private val videos = database.videoDao()
    private val history = database.historyDao()
    private val playlists = database.playlistDao()
    private val downloads = database.downloadDao()

    fun observeLibrary(): Flow<List<VideoEntity>> =
        videos.observeLibrary()

    fun observeFavorites(): Flow<List<VideoEntity>> =
        videos.observeFavorites()

    fun observeHistory(): Flow<List<WatchHistoryEntity>> =
        history.observeHistory()

    fun observeRecentlyWatched(): Flow<List<VideoEntity>> =
        history.observeRecentlyWatched()

    suspend fun removeVideo(videoId: String) {
        val video = videos.findById(videoId) ?: return
        videos.delete(video)
    }

    fun observePlaylists(): Flow<List<PlaylistEntity>> =
        playlists.observePlaylists()

    fun observeDownloads(): Flow<List<DownloadEntity>> =
        downloads.observeDownloads()

    suspend fun saveVideo(video: VideoEntity) {
        videos.save(video)
    }

    suspend fun findVideo(videoId: String): VideoEntity? {
        return videos.findById(videoId)
    }

    suspend fun recordPlayback(
        videoId: String,
        positionMs: Long,
        completed: Boolean = false
    ) {
        val now = System.currentTimeMillis()

        videos.updatePlayback(
            videoId = videoId,
            positionMs = positionMs,
            playedAt = now
        )

        history.add(
            WatchHistoryEntity(
                historyId = videoId,
                videoId = videoId,
                playedAt = now,
                positionMs = positionMs,
                completed = completed
            )
        )
    }

    suspend fun toggleFavorite(videoId: String) {
        videos.toggleFavorite(videoId)
    }

    suspend fun createPlaylist(
        name: String,
        description: String? = null
    ) {
        val cleanName = name.trim()
        require(cleanName.isNotEmpty()) {
            "Playlist name cannot be empty."
        }

        val now = System.currentTimeMillis()

        playlists.create(
            PlaylistEntity(
                playlistId = UUID.randomUUID().toString(),
                name = cleanName,
                description = description,
                createdAt = now,
                updatedAt = now
            )
        )
    }

    suspend fun addToPlaylist(
        playlistId: String,
        videoId: String,
        position: Int
    ) {
        playlists.addVideo(
            PlaylistVideoEntity(
                playlistId = playlistId,
                videoId = videoId,
                position = position
            )
        )
    }

    fun observePlaylistVideos(
        playlistId: String
    ): Flow<List<VideoEntity>> =
        playlists.observePlaylistVideos(playlistId)

    suspend fun saveDownload(download: DownloadEntity) {
        downloads.save(download)
    }

    suspend fun updateDownloadProgress(
        id: String,
        status: String,
        progress: Int,
        downloadedBytes: Long,
        totalBytes: Long
    ) {
        downloads.updateProgress(
            id = id,
            status = status,
            progress = progress.coerceIn(0, 100),
            downloadedBytes = downloadedBytes,
            totalBytes = totalBytes,
            updatedAt = System.currentTimeMillis()
        )
    }

    suspend fun clearWatchHistory() {
        history.clearHistory()
    }
}
