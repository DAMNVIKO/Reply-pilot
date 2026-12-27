package com.example.data.sql

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        RiderGpsWaypointEntity::class,
        AnalyzedDocumentEntity::class,
        SqlOrderSnapshotEntity::class,
        SqlSyncEventEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class ReplyPilotSqlDatabase : RoomDatabase() {
    abstract fun riderGpsWaypointDao(): RiderGpsWaypointDao
    abstract fun analyzedDocumentDao(): AnalyzedDocumentDao
    abstract fun sqlOrderSnapshotDao(): SqlOrderSnapshotDao
    abstract fun sqlSyncEventDao(): SqlSyncEventDao

    companion object {
        @Volatile
        private var INSTANCE: ReplyPilotSqlDatabase? = null

        fun getInstance(context: Context): ReplyPilotSqlDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ReplyPilotSqlDatabase::class.java,
                    "replypilot_analytics.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
