package com.yadavjii.vidplus.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface VideoDao {

    @Upsert
    suspend fun save(video: VideoEntity)

    @Query("""
        SELECT * FROM videos
        WHERE isShortsContent = 0
        ORDER BY addedAt DESC
    """)
    fun observeLibrary(): Flow<List<VideoEntity>>

    @Query("""
        SELECT * FROM videos
        WHERE isFavorite = 1 AND isShortsContent = 0
        ORDER BY addedAt DESC
    """)
    fun observeFavorites(): Flow<List<VideoEntity>>

    @Query("SELECT * FROM videos WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): VideoEntity?

    @Query("""
        UPDATE videos
        SET lastPositionMs = :positionMs,
            lastPlayedAt = :playedAt
        WHERE id = :videoId
    """)
    suspend fun updatePlayback(
        videoId: String,
        positionMs: Long,
        playedAt: Long
    )

    @Query("""
        UPDATE videos
        SET isFavorite = CASE WHEN isFavorite = 1 THEN 0 ELSE 1 END
        WHERE id = :videoId
    """)
    suspend fun toggleFavorite(videoId: String)

    @Delete
    suspend fun delete(video: VideoEntity)
}

@Dao
interface WatchHistoryDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun add(entry: WatchHistoryEntity)

    @Query("""
        SELECT * FROM watch_history
        ORDER BY playedAt DESC
    """)
    fun observeHistory(): Flow<List<WatchHistoryEntity>>

    @Query("""
        SELECT videos.* FROM videos
        INNER JOIN (
            SELECT videoId, MAX(playedAt) AS latestPlay
            FROM watch_history
            GROUP BY videoId
        ) recent ON videos.id = recent.videoId
        WHERE videos.isShortsContent = 0
        ORDER BY recent.latestPlay DESC
    """)
    fun observeRecentlyWatched(): Flow<List<VideoEntity>>

    @Query("DELETE FROM watch_history")
    suspend fun clearHistory()

    @Query("""
        DELETE FROM watch_history
        WHERE videoId = :videoId
    """)
    suspend fun deleteForVideo(videoId: String)
}

@Dao
interface PlaylistDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun create(playlist: PlaylistEntity)

    @Query("SELECT * FROM playlists ORDER BY updatedAt DESC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addVideo(item: PlaylistVideoEntity)

    @Query("""
        SELECT videos.* FROM videos
        INNER JOIN playlist_videos
        ON videos.id = playlist_videos.videoId
        WHERE playlist_videos.playlistId = :playlistId
        AND videos.isShortsContent = 0
        ORDER BY playlist_videos.position ASC
    """)
    fun observePlaylistVideos(
        playlistId: String
    ): Flow<List<VideoEntity>>

    @Query("""
        DELETE FROM playlist_videos
        WHERE playlistId = :playlistId
        AND videoId = :videoId
    """)
    suspend fun removeVideo(
        playlistId: String,
        videoId: String
    )

    @Query("DELETE FROM playlists WHERE playlistId = :playlistId")
    suspend fun deletePlaylist(playlistId: String)
}

@Dao
interface DownloadDao {

    @Upsert
    suspend fun save(download: DownloadEntity)

    @Query("SELECT * FROM downloads ORDER BY createdAt DESC")
    fun observeDownloads(): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloads WHERE downloadId = :id LIMIT 1")
    suspend fun findById(id: String): DownloadEntity?

    @Query("""
        UPDATE downloads
        SET status = :status,
            progress = :progress,
            downloadedBytes = :downloadedBytes,
            totalBytes = :totalBytes,
            updatedAt = :updatedAt
        WHERE downloadId = :id
    """)
    suspend fun updateProgress(
        id: String,
        status: String,
        progress: Int,
        downloadedBytes: Long,
        totalBytes: Long,
        updatedAt: Long
    )

    @Query("DELETE FROM downloads WHERE downloadId = :id")
    suspend fun delete(id: String)
}
