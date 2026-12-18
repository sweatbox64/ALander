package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        LevelProgressEntity::class,
        PlayerProfileEntity::class,
        EndlessRunEntity::class,
        RealisticProgressEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class ApogeeDatabase : RoomDatabase() {
    abstract fun gameDao(): GameDao

    companion object {
        @Volatile
        private var INSTANCE: ApogeeDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `realistic_progress` (
                        `contractId` INTEGER NOT NULL,
                        `unlocked` INTEGER NOT NULL,
                        `completed` INTEGER NOT NULL,
                        `bestStars` INTEGER NOT NULL,
                        `bonusOneCompleted` INTEGER NOT NULL,
                        `bonusTwoCompleted` INTEGER NOT NULL,
                        `bestDeltaVLeft` INTEGER NOT NULL,
                        `fastestTimeSec` REAL NOT NULL,
                        PRIMARY KEY(`contractId`)
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): ApogeeDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ApogeeDatabase::class.java,
                    "apogee_lander.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
