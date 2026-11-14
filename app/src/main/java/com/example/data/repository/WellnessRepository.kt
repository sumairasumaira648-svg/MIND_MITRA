package com.example.data.repository

import com.example.data.ai.AiRepository
import com.example.data.local.ChatDao
import com.example.data.local.ChatMessageEntity
import com.example.data.local.ChatSessionEntity
import com.example.data.local.JournalDao
import com.example.data.local.JournalEntryEntity
import com.example.data.local.MoodDao
import com.example.data.local.MoodEntryEntity
import com.example.data.local.UserDao
import com.example.data.model.EmotionType
import com.example.data.model.MoodType
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class MoodInsights(
    val dominantMood: MoodType?,
    val weeklyAverageScore: Float,
    val observationText: String,
    val suggestedActionText: String,
    val totalCheckInsThisWeek: Int
)

class WellnessRepository(
    private val userDao: UserDao,
    private val chatDao: ChatDao,
    private val moodDao: MoodDao,
    private val journalDao: JournalDao,
    val aiRepository: AiRepository
) {
    private val dayFormatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun formatDayKey(timestamp: Long = System.currentTimeMillis()): String {
        return dayFormatter.format(Date(timestamp))
    }

    // --- CHAT ---
    fun observeChatSessions(userId: Long): Flow<List<ChatSessionEntity>> =
        chatDao.observeSessions(userId)

    fun observeMessages(sessionId: Long, userId: Long): Flow<List<ChatMessageEntity>> =
        chatDao.observeMessages(sessionId, userId)

    suspend fun createNewChatSession(userId: Long, title: String = "Gentle Check-In"): Long {
        val now = System.currentTimeMillis()
        val sessionId = chatDao.insertSession(
            ChatSessionEntity(
                userId = userId,
                title = title,
                lastMessagePreview = "A safe space to share what's on your mind.",
                dominantEmotion = EmotionType.NEUTRAL.name,
                updatedAt = now,
                createdAt = now
            )
        )
        val user = userDao.getUserById(userId)
        val firstName = user?.name?.trim()?.substringBefore(" ")?.ifBlank { "friend" } ?: "friend"
        chatDao.insertMessage(
            ChatMessageEntity(
                sessionId = sessionId,
                userId = userId,
                isFromUser = false,
                content = "Hi $firstName — I'm MindMitra. You don't have to carry everything quietly today. How is your heart and mind feeling right now?",
                isPlaceholderAi = aiRepository.isPlaceholderMode,
                timestamp = now
            )
        )
        return sessionId
    }

    suspend fun deleteChatSession(sessionId: Long, userId: Long) {
        chatDao.deleteSession(sessionId, userId)
    }

    suspend fun sendChatMessage(sessionId: Long, userId: Long, messageText: String) {
        val cleanText = messageText.trim()
        if (cleanText.isEmpty()) return

        val user = userDao.getUserById(userId)
        val userName = user?.name ?: "Friend"
        val memoryConsent = user?.memoryConsent ?: true
        val rememberedTopics = user?.rememberedTopics ?: ""

        val emotionResult = aiRepository.analyzeEmotion(cleanText)
        val now = System.currentTimeMillis()

        // 1. Save user message with detected emotion + confidence + explanation
        chatDao.insertMessage(
            ChatMessageEntity(
                sessionId = sessionId,
                userId = userId,
                isFromUser = true,
                content = cleanText,
                detectedEmotion = emotionResult.emotion.name,
                emotionConfidence = emotionResult.confidence,
                emotionExplanation = emotionResult.explanation,
                isCrisisResponse = false,
                isPlaceholderAi = false,
                timestamp = now
            )
        )

        val history = chatDao.getMessages(sessionId, userId)

        // 2. Generate empathetic reply via AiRepository
        val reply = aiRepository.generateCompanionReply(
            userName = userName,
            userMessage = cleanText,
            recentHistory = history,
            emotionResult = emotionResult,
            rememberedTopics = rememberedTopics,
            memoryConsent = memoryConsent
        )

        // 3. Persist remembered preference/topic if consent is granted
        if (memoryConsent && reply.extractedPreferenceTopic != null && user != null) {
            val existingSet = user.rememberedTopics
                .split(",")
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .toMutableSet()
            existingSet.add(reply.extractedPreferenceTopic)
            userDao.updateUser(user.copy(rememberedTopics = existingSet.take(8).joinToString(", ")))
        }

        // 4. Save AI reply
        val replyTime = System.currentTimeMillis()
        chatDao.insertMessage(
            ChatMessageEntity(
                sessionId = sessionId,
                userId = userId,
                isFromUser = false,
                content = reply.content,
                isCrisisResponse = reply.isCrisisResponse,
                isPlaceholderAi = reply.isPlaceholder,
                timestamp = replyTime
            )
        )

        // 5. Update session metadata
        val existingSession = chatDao.getSession(sessionId, userId)
        if (existingSession != null) {
            val smartTitle = if (existingSession.title == "Gentle Check-In" && cleanText.length > 3) {
                cleanText.take(34).let { if (cleanText.length > 34) "$it…" else it }
            } else existingSession.title

            chatDao.updateSession(
                existingSession.copy(
                    title = smartTitle,
                    lastMessagePreview = reply.content.replace("[Sample Reflection]\n", "").take(70),
                    dominantEmotion = emotionResult.emotion.name,
                    updatedAt = replyTime
                )
            )
        }
    }

    suspend fun correctMessageEmotion(messageId: Long, userId: Long, correctedEmotion: EmotionType) {
        chatDao.updateMessageEmotion(messageId, userId, correctedEmotion.name)
    }

    // --- MOOD TRACKER ---
    fun observeMoodEntries(userId: Long): Flow<List<MoodEntryEntity>> =
        moodDao.observeMoodEntries(userId)

    suspend fun logMood(userId: Long, mood: MoodType, note: String, timestamp: Long = System.currentTimeMillis()) {
        moodDao.insertMoodEntry(
            MoodEntryEntity(
                userId = userId,
                mood = mood.name,
                note = note.trim(),
                dayKey = formatDayKey(timestamp),
                timestamp = timestamp
            )
        )
    }

    suspend fun deleteMoodEntry(entryId: Long, userId: Long) {
        moodDao.deleteMoodEntry(entryId, userId)
    }

    fun buildMoodInsights(entries: List<MoodEntryEntity>): MoodInsights {
        val sevenDaysAgo = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, -6)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
        }.timeInMillis

        val weeklyEntries = entries.filter { it.timestamp >= sevenDaysAgo }
        if (weeklyEntries.isEmpty()) {
            return MoodInsights(
                dominantMood = null,
                weeklyAverageScore = 0f,
                observationText = "Log your first mood check-in this week to start seeing gentle personal patterns.",
                suggestedActionText = "Tap any mood above to record how today feels.",
                totalCheckInsThisWeek = 0
            )
        }

        val moodCounts = weeklyEntries.groupingBy { MoodType.fromName(it.mood) }.eachCount()
        val dominant = moodCounts.maxByOrNull { it.value }?.key
        val avg = weeklyEntries.map { MoodType.fromName(it.mood).score }.average().toFloat()

        val stressedCount = (moodCounts[MoodType.STRESSED] ?: 0) + (moodCounts[MoodType.OVERWHELMED] ?: 0)
        val anxiousCount = moodCounts[MoodType.ANXIOUS] ?: 0
        val sadCount = moodCounts[MoodType.SAD] ?: 0
        val happyCount = (moodCounts[MoodType.HAPPY] ?: 0) + (moodCounts[MoodType.VERY_HAPPY] ?: 0)

        val observation = when {
            stressedCount >= 2 && stressedCount >= happyCount ->
                "You recorded feeling stressed or overwhelmed more frequently this week. Would you like to explore what might be contributing to it?"
            anxiousCount >= 2 ->
                "Anxiety showed up a couple of times in your recent check-ins. A short breathing pause or journaling out what's on your mind might offer some relief."
            sadCount >= 2 ->
                "This week has carried some heavier moments. Taking things slowly and talking it through with someone you trust—or MindMitra—can help."
            happyCount >= 2 ->
                "You've noticed several uplifting moments this week! Taking a moment to journal what contributed to them can help anchor those habits."
            else ->
                "You checked in ${weeklyEntries.size} time${if (weeklyEntries.size == 1) "" else "s"} this week. Noticing your emotions regularly builds gentle self-awareness."
        }

        val suggestion = when (dominant) {
            MoodType.STRESSED, MoodType.OVERWHELMED, MoodType.ANXIOUS -> "Explore in MindMitra Chat"
            MoodType.SAD, MoodType.ANGRY -> "Write in Journal"
            else -> "Try a Mindful Breath"
        }

        return MoodInsights(
            dominantMood = dominant,
            weeklyAverageScore = avg,
            observationText = observation,
            suggestedActionText = suggestion,
            totalCheckInsThisWeek = weeklyEntries.size
        )
    }

    // --- JOURNAL ---
    fun observeJournalEntries(userId: Long): Flow<List<JournalEntryEntity>> =
        journalDao.observeJournalEntries(userId)

    suspend fun saveJournalEntry(
        userId: Long,
        entryId: Long? = null,
        title: String,
        content: String,
        mood: MoodType,
        promptUsed: String? = null
    ): Long {
        val now = System.currentTimeMillis()
        val cleanTitle = title.trim().ifBlank { "Untitled Reflection" }
        val cleanContent = content.trim()
        return if (entryId != null && entryId > 0L) {
            val existing = journalDao.getJournalEntry(entryId, userId)
            if (existing != null) {
                journalDao.updateJournalEntry(
                    existing.copy(
                        title = cleanTitle,
                        content = cleanContent,
                        mood = mood.name,
                        promptUsed = promptUsed ?: existing.promptUsed,
                        updatedAt = now
                    )
                )
                existing.id
            } else {
                journalDao.insertJournalEntry(
                    JournalEntryEntity(
                        userId = userId,
                        title = cleanTitle,
                        content = cleanContent,
                        mood = mood.name,
                        promptUsed = promptUsed,
                        createdAt = now,
                        updatedAt = now
                    )
                )
            }
        } else {
            journalDao.insertJournalEntry(
                JournalEntryEntity(
                    userId = userId,
                    title = cleanTitle,
                    content = cleanContent,
                    mood = mood.name,
                    promptUsed = promptUsed,
                    createdAt = now,
                    updatedAt = now
                )
            )
        }
    }

    suspend fun deleteJournalEntry(entryId: Long, userId: Long) {
        journalDao.deleteJournalEntry(entryId, userId)
    }

    suspend fun summarizeJournalEntryOnDemand(entryId: Long, userId: Long): Result<String> {
        val entry = journalDao.getJournalEntry(entryId, userId)
            ?: return Result.failure(IllegalStateException("Journal entry not found."))
        val summary = aiRepository.summarizeJournalEntry(
            title = entry.title,
            content = entry.content,
            mood = MoodType.fromName(entry.mood)
        )
        journalDao.updateJournalEntry(entry.copy(aiSummary = summary, updatedAt = System.currentTimeMillis()))
        return Result.success(summary)
    }
}
