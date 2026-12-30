package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        WorkoutSessionEntity::class,
        ExerciseLogEntity::class,
        CustomRoutineEntity::class,
        CustomExerciseEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class PulsoDatabase : RoomDatabase() {
    abstract fun workoutDao(): WorkoutDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE workout_sessions ADD COLUMN routineLabel TEXT")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `custom_routines` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `custom_exercises` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `routineId` INTEGER NOT NULL,
                        `orderIndex` INTEGER NOT NULL,
                        `name` TEXT NOT NULL,
                        `workSec` INTEGER NOT NULL,
                        `restSec` INTEGER NOT NULL,
                        `rounds` INTEGER NOT NULL,
                        `isRepBased` INTEGER NOT NULL,
                        `targetReps` INTEGER NOT NULL,
                        FOREIGN KEY(`routineId`) REFERENCES `custom_routines`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_custom_exercises_routineId` ON `custom_exercises` (`routineId`)")
            }
        }

        @Volatile
        private var instance: PulsoDatabase? = null

        fun getInstance(context: Context): PulsoDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    PulsoDatabase::class.java,
                    "pulso_hiit.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
