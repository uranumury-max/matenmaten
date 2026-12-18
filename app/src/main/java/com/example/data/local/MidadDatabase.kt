package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        LocalReaderNoteEntity::class,
        LocalWriterIdeaEntity::class,
        LocalNovelEntity::class,
        LocalChapterEntity::class,
        LocalReadingProgressEntity::class,
        LocalDownloadedWorkEntity::class,
        LocalBookShelfEntity::class,
        LocalCharacterNodeEntity::class,
        LocalNotificationEntity::class,
        LocalLiveReminderEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class MidadDatabase : RoomDatabase() {
    abstract fun midadDao(): MidadDao

    companion object {
        @Volatile
        private var INSTANCE: MidadDatabase? = null

        fun getInstance(context: Context): MidadDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MidadDatabase::class.java,
                    "matn_offline.db"
                ).fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
