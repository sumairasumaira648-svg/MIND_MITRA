package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "users",
    indices = [Index(value = ["email"], unique = true)]
)
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val email: String,
    val passwordHash: String,
    val passwordSalt: String,
    val isEmailVerified: Boolean = false,
    val verificationCode: String = "",
    val bio: String = "",
    val memoryConsent: Boolean = true,
    val rememberedTopics: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val preferredLanguage: String = "AUTO",
    val avatarId: String = "mitra_lotus",
    val avatarAccentHex: String = "SAGE",
    val avatarStyle: String = "LEAF"
)

@Entity(
    tableName = "chat_sessions",
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["userId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["userId"])]
)
data class ChatSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val title: String,
    val lastMessagePreview: String = "",
    val dominantEmotion: String = "NEUTRAL",
    val updatedAt: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "chat_messages",
    foreignKeys = [
        ForeignKey(
            entity = ChatSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["userId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["sessionId"]), Index(value = ["userId"])]
)
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val userId: Long,
    val isFromUser: Boolean,
    val content: String,
    val detectedEmotion: String? = null,
    val emotionConfidence: Float? = null,
    val emotionExplanation: String? = null,
    val userCorrectedEmotion: String? = null,
    val isCrisisResponse: Boolean = false,
    val isPlaceholderAi: Boolean = false,
    val timestamp: Long = System.currentTimeMillis(),
    val detectedLanguage: String = "ENGLISH",
    val reactionEmoji: String? = null,
    val stickerId: String? = null
)

@Entity(
    tableName = "mood_entries",
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["userId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["userId"]), Index(value = ["userId", "dayKey"])]
)
data class MoodEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val mood: String,
    val note: String = "",
    val dayKey: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "journal_entries",
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["userId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["userId"])]
)
data class JournalEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val title: String,
    val content: String,
    val mood: String,
    val promptUsed: String? = null,
    val aiSummary: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val language: String = "AUTO"
)

@Entity(
    tableName = "ai_memories",
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["userId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["userId"])]
)
data class AiMemoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val category: String,
    val memoryText: String,
    val sourceLanguage: String = "ENGLISH",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "daily_challenges_completed",
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["userId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["userId"]), Index(value = ["userId", "dayKey", "challengeId"], unique = true)]
)
data class DailyChallengeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val dayKey: String,
    val challengeId: String,
    val completedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "game_stats",
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["userId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["userId"]), Index(value = ["userId", "gameId"], unique = true)]
)
data class GameProgressEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val gameId: String,
    val bestScore: Int = 0,
    val playsCount: Int = 0,
    val achievementsUnlocked: String = "",
    val gardenLevel: Int = 1,
    val gardenWaterCount: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
)
