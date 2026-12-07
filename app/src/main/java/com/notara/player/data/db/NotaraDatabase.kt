package com.notara.player.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        CachedTrackEntity::class,
        TrackMarkerEntity::class,
        TrackTranscriptEntity::class,
        TrackWaveformEntity::class,
        PlaylistEntity::class,
        PlaylistTrackCrossRef::class,
        TrackCustomCoverEntity::class,
        FavoriteTrackEntity::class,
        PlayHistoryEntity::class,
        TrackAudioProfileEntity::class,
        TrackResumePositionEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class NotaraDatabase : RoomDatabase() {
    abstract fun notaraDao(): NotaraDao

    companion object {
        @Volatile
        private var INSTANCE: NotaraDatabase? = null

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `track_audio_profiles` (
                        `trackHash` TEXT NOT NULL,
                        `volumePercent` INTEGER NOT NULL,
                        `speed` REAL NOT NULL,
                        `pitch` REAL NOT NULL,
                        `abStartMs` INTEGER,
                        `abEndMs` INTEGER,
                        PRIMARY KEY(`trackHash`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `track_resume_positions` (
                        `trackHash` TEXT NOT NULL,
                        `positionMs` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`trackHash`)
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): NotaraDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    NotaraDatabase::class.java,
                    "notara_local.db"
                )
                    .addMigrations(MIGRATION_4_5)
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
