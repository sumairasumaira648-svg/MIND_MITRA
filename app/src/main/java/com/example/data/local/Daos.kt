package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: UserEntity): Long

    @Query("SELECT * FROM users WHERE LOWER(email) = LOWER(:email) LIMIT 1")
    suspend fun getUserByEmail(email: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
    suspend fun getUserById(userId: Long): UserEntity?

    @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
    fun observeUserById(userId: Long): Flow<UserEntity?>

    @Update
    suspend fun updateUser(user: UserEntity)

    @Query("DELETE FROM users WHERE id = :userId")
    suspend fun deleteUserById(userId: Long)
}

@Dao
interface ChatDao {
    @Query("SELECT * FROM chat_sessions WHERE userId = :userId ORDER BY updatedAt DESC")
    fun observeSessions(userId: Long): Flow<List<ChatSessionEntity>>

    @Query("SELECT * FROM chat_sessions WHERE id = :sessionId AND userId = :userId LIMIT 1")
    suspend fun getSession(sessionId: Long, userId: Long): ChatSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: ChatSessionEntity): Long

    @Update
    suspend fun updateSession(session: ChatSessionEntity)

    @Query("DELETE FROM chat_sessions WHERE id = :sessionId AND userId = :userId")
    suspend fun deleteSession(sessionId: Long, userId: Long)

    @Query("SELECT * FROM chat_messages WHERE sessionId = :sessionId AND userId = :userId ORDER BY timestamp ASC, id ASC")
    fun observeMessages(sessionId: Long, userId: Long): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages WHERE sessionId = :sessionId AND userId = :userId ORDER BY timestamp ASC, id ASC")
    suspend fun getMessages(sessionId: Long, userId: Long): List<ChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessageEntity): Long

    @Query("UPDATE chat_messages SET userCorrectedEmotion = :correctedEmotion WHERE id = :messageId AND userId = :userId")
    suspend fun updateMessageEmotion(messageId: Long, userId: Long, correctedEmotion: String)

    @Query("UPDATE chat_messages SET reactionEmoji = :reactionEmoji WHERE id = :messageId AND userId = :userId")
    suspend fun updateMessageReaction(messageId: Long, userId: Long, reactionEmoji: String?)
}

@Dao
interface MoodDao {
    @Query("SELECT * FROM mood_entries WHERE userId = :userId ORDER BY timestamp DESC")
    fun observeMoodEntries(userId: Long): Flow<List<MoodEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMoodEntry(entry: MoodEntryEntity): Long

    @Query("DELETE FROM mood_entries WHERE id = :entryId AND userId = :userId")
    suspend fun deleteMoodEntry(entryId: Long, userId: Long)
}

@Dao
interface JournalDao {
    @Query("SELECT * FROM journal_entries WHERE userId = :userId ORDER BY updatedAt DESC")
    fun observeJournalEntries(userId: Long): Flow<List<JournalEntryEntity>>

    @Query("SELECT * FROM journal_entries WHERE id = :entryId AND userId = :userId LIMIT 1")
    suspend fun getJournalEntry(entryId: Long, userId: Long): JournalEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertJournalEntry(entry: JournalEntryEntity): Long

    @Update
    suspend fun updateJournalEntry(entry: JournalEntryEntity)

    @Query("DELETE FROM journal_entries WHERE id = :entryId AND userId = :userId")
    suspend fun deleteJournalEntry(entryId: Long, userId: Long)
}

@Dao
interface AiMemoryDao {
    @Query("SELECT * FROM ai_memories WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeMemories(userId: Long): Flow<List<AiMemoryEntity>>

    @Query("SELECT * FROM ai_memories WHERE userId = :userId ORDER BY createdAt DESC")
    suspend fun getMemories(userId: Long): List<AiMemoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMemory(memory: AiMemoryEntity): Long

    @Query("DELETE FROM ai_memories WHERE id = :memoryId AND userId = :userId")
    suspend fun deleteMemory(memoryId: Long, userId: Long)

    @Query("DELETE FROM ai_memories WHERE userId = :userId")
    suspend fun clearMemoriesForUser(userId: Long)
}

@Dao
interface WellnessProgressDao {
    @Query("SELECT * FROM daily_challenges_completed WHERE userId = :userId AND dayKey = :dayKey")
    fun observeCompletedChallengesForDay(userId: Long, dayKey: String): Flow<List<DailyChallengeEntity>>

    @Query("SELECT * FROM daily_challenges_completed WHERE userId = :userId ORDER BY completedAt DESC")
    fun observeAllCompletedChallenges(userId: Long): Flow<List<DailyChallengeEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertChallengeCompleted(entity: DailyChallengeEntity): Long

    @Query("DELETE FROM daily_challenges_completed WHERE userId = :userId AND dayKey = :dayKey AND challengeId = :challengeId")
    suspend fun removeChallengeCompleted(userId: Long, dayKey: String, challengeId: String)

    @Query("SELECT * FROM game_stats WHERE userId = :userId ORDER BY updatedAt DESC")
    fun observeGameStats(userId: Long): Flow<List<GameProgressEntity>>

    @Query("SELECT * FROM game_stats WHERE userId = :userId AND gameId = :gameId LIMIT 1")
    suspend fun getGameStats(userId: Long, gameId: String): GameProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGameStats(stats: GameProgressEntity): Long
}
