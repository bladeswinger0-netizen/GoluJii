package com.yadavjii.vidplus.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        VideoEntity::class,
        WatchHistoryEntity::class,
        PlaylistEntity::class,
        PlaylistVideoEntity::class,
        DownloadEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class VidPlayDatabase : RoomDatabase() {

    abstract fun videoDao(): VideoDao
    abstract fun historyDao(): WatchHistoryDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun downloadDao(): DownloadDao

    companion object {
        @Volatile
        private var INSTANCE: VidPlayDatabase? = null

        fun getInstance(context: Context): VidPlayDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    VidPlayDatabase::class.java,
                    "ay_vidplay_local.db"
                ).build().also {
                    INSTANCE = it
                }
            }
        }
    }
}
