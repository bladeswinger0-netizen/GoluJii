package com.yadavjii.vidplus.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "videos",
    indices = [
        Index("addedAt"),
        Index("lastPlayedAt"),
        Index("isFavorite"),
        Index("isShortsContent")
    ]
)
data class VideoEntity(
    @PrimaryKey
    val id: String,

    val title: String,
    val sourceUrl: String,
    val sourceType: String,

    val description: String? = null,
    val thumbnailUrl: String? = null,
    val channelName: String? = null,

    val durationMs: Long = 0L,
    val addedAt: Long = System.currentTimeMillis(),
    val lastPlayedAt: Long = 0L,
    val lastPositionMs: Long = 0L,

    val isFavorite: Boolean = false,

    // Only explicitly identified Shorts content is excluded.
    // Short-duration ordinary videos remain eligible.
    val isShortsContent: Boolean = false
)

@Entity(
    tableName = "watch_history",
    foreignKeys = [
        ForeignKey(
            entity = VideoEntity::class,
            parentColumns = ["id"],
            childColumns = ["videoId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("videoId"),
        Index("playedAt")
    ]
)
data class WatchHistoryEntity(
    @PrimaryKey
    val historyId: String,

    val videoId: String,
    val playedAt: Long = System.currentTimeMillis(),
    val positionMs: Long = 0L,
    val completed: Boolean = false
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey
    val playlistId: String,

    val name: String,
    val description: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "playlist_videos",
    primaryKeys = ["playlistId", "videoId"],
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["playlistId"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = VideoEntity::class,
            parentColumns = ["id"],
            childColumns = ["videoId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("videoId"),
        Index(value = ["playlistId", "position"])
    ]
)
data class PlaylistVideoEntity(
    val playlistId: String,
    val videoId: String,
    val position: Int,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "downloads",
    indices = [
        Index("status"),
        Index("createdAt")
    ]
)
data class DownloadEntity(
    @PrimaryKey
    val downloadId: String,

    val sourceUrl: String,
    val title: String,
    val status: String = "QUEUED",

    val outputUri: String? = null,
    val mimeType: String? = null,

    val progress: Int = 0,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = -1L,

    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val errorMessage: String? = null
)
