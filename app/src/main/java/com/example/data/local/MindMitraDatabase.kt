package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        UserEntity::class,
        ChatSessionEntity::class,
        ChatMessageEntity::class,
        MoodEntryEntity::class,
        JournalEntryEntity::class,
        AiMemoryEntity::class,
        DailyChallengeEntity::class,
        GameProgressEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class MindMitraDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun chatDao(): ChatDao
    abstract fun moodDao(): MoodDao
    abstract fun journalDao(): JournalDao
    abstract fun aiMemoryDao(): AiMemoryDao
    abstract fun wellnessProgressDao(): WellnessProgressDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE users ADD COLUMN preferredLanguage TEXT NOT NULL DEFAULT 'AUTO'")
                db.execSQL("ALTER TABLE users ADD COLUMN avatarId TEXT NOT NULL DEFAULT 'mitra_lotus'")
                db.execSQL("ALTER TABLE users ADD COLUMN avatarAccentHex TEXT NOT NULL DEFAULT 'SAGE'")
                db.execSQL("ALTER TABLE users ADD COLUMN avatarStyle TEXT NOT NULL DEFAULT 'LEAF'")

                db.execSQL("ALTER TABLE chat_messages ADD COLUMN detectedLanguage TEXT NOT NULL DEFAULT 'ENGLISH'")
                db.execSQL("ALTER TABLE chat_messages ADD COLUMN reactionEmoji TEXT")
                db.execSQL("ALTER TABLE chat_messages ADD COLUMN stickerId TEXT")

                db.execSQL("ALTER TABLE journal_entries ADD COLUMN language TEXT NOT NULL DEFAULT 'AUTO'")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS ai_memories (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        userId INTEGER NOT NULL,
                        category TEXT NOT NULL,
                        memoryText TEXT NOT NULL,
                        sourceLanguage TEXT NOT NULL,
                        createdAt INTEGER NOT NULL,
                        FOREIGN KEY(userId) REFERENCES users(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_ai_memories_userId ON ai_memories(userId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS daily_challenges_completed (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        userId INTEGER NOT NULL,
                        dayKey TEXT NOT NULL,
                        challengeId TEXT NOT NULL,
                        completedAt INTEGER NOT NULL,
                        FOREIGN KEY(userId) REFERENCES users(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_daily_challenges_completed_userId ON daily_challenges_completed(userId)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_daily_challenges_completed_userId_dayKey_challengeId ON daily_challenges_completed(userId, dayKey, challengeId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS game_stats (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        userId INTEGER NOT NULL,
                        gameId TEXT NOT NULL,
                        bestScore INTEGER NOT NULL,
                        playsCount INTEGER NOT NULL,
                        achievementsUnlocked TEXT NOT NULL,
                        gardenLevel INTEGER NOT NULL,
                        gardenWaterCount INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        FOREIGN KEY(userId) REFERENCES users(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_game_stats_userId ON game_stats(userId)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_game_stats_userId_gameId ON game_stats(userId, gameId)")
            }
        }

        @Volatile
        private var INSTANCE: MindMitraDatabase? = null

        fun getInstance(context: Context): MindMitraDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MindMitraDatabase::class.java,
                    "mindmitra_wellness.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
