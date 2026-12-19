package com.example.game.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [PlayerProfileEntity::class, RunHistoryEntity::class],
    version = 4,
    exportSchema = false
)
abstract class LastForestDatabase : RoomDatabase() {
    abstract fun lastForestDao(): LastForestDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE player_profile ADD COLUMN forestPoints INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE player_profile ADD COLUMN unlockedThemesCsv TEXT NOT NULL DEFAULT 'dark_spooky'")
                db.execSQL("ALTER TABLE player_profile ADD COLUMN unlockedCosmeticsCsv TEXT NOT NULL DEFAULT 'forest_emerald'")
                db.execSQL("ALTER TABLE player_profile ADD COLUMN unlockedEffectsCsv TEXT NOT NULL DEFAULT 'effect_none'")
                db.execSQL("ALTER TABLE player_profile ADD COLUMN selectedEffectId TEXT NOT NULL DEFAULT 'effect_none'")
                // Preserve V1 player progress: seed Forest Points from totalTreesPassed and retain equipped theme/skin
                db.execSQL(
                    """
                    UPDATE player_profile SET
                        forestPoints = totalTreesPassed,
                        unlockedThemesCsv = CASE
                            WHEN selectedThemeId != 'dark_spooky' THEN 'dark_spooky,' || selectedThemeId
                            ELSE 'dark_spooky'
                        END,
                        unlockedCosmeticsCsv = CASE
                            WHEN selectedCosmeticId != 'forest_emerald' THEN 'forest_emerald,' || selectedCosmeticId
                            ELSE 'forest_emerald'
                        END
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE player_profile ADD COLUMN weatherModeId TEXT NOT NULL DEFAULT 'sunny'")
                db.execSQL("ALTER TABLE player_profile ADD COLUMN audioModeId TEXT NOT NULL DEFAULT 'adventure'")
                db.execSQL("ALTER TABLE player_profile ADD COLUMN totalCoins INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE player_profile ADD COLUMN timeOfDayModeId TEXT NOT NULL DEFAULT 'auto'")
            }
        }

        @Volatile
        private var INSTANCE: LastForestDatabase? = null

        fun getInstance(context: Context): LastForestDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LastForestDatabase::class.java,
                    "the_last_forest.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
