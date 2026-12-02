package com.example.data.repository

import com.example.data.ai.AiRepository
import com.example.data.local.AiMemoryDao
import com.example.data.local.AiMemoryEntity
import com.example.data.local.ChatDao
import com.example.data.local.ChatMessageEntity
import com.example.data.local.ChatSessionEntity
import com.example.data.local.DailyChallengeEntity
import com.example.data.local.GameProgressEntity
import com.example.data.local.JournalDao
import com.example.data.local.JournalEntryEntity
import com.example.data.local.MoodDao
import com.example.data.local.MoodEntryEntity
import com.example.data.local.UserDao
import com.example.data.local.WellnessProgressDao
import com.example.data.model.EmotionType
import com.example.data.model.ExpressiveCatalog
import com.example.data.model.LanguageDetector
import com.example.data.model.MiniGameType
import com.example.data.model.MoodType
import com.example.data.model.SupportedLanguage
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
    private val aiMemoryDao: AiMemoryDao,
    private val progressDao: WellnessProgressDao,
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
        val user = userDao.getUserById(userId)
        val firstName = user?.name?.trim()?.substringBefore(" ")?.ifBlank { "friend" } ?: "friend"
        val prefLang = SupportedLanguage.fromCode(user?.preferredLanguage)

        val greeting = when (prefLang) {
            SupportedLanguage.HINDI -> "नमस्ते $firstName — मैं MindMitra हूँ। आज आपको सब कुछ अकेले संभालने की ज़रूरत नहीं है। अभी आपका मन कैसा महसूस कर रहा है?"
            SupportedLanguage.HINGLISH -> "Hi $firstName — main MindMitra hoon. Aaj aapko sab kuch akele nahi uthana hai. Abhi aapka dil aur dimaag kaisa feel kar raha hai?"
            SupportedLanguage.URDU -> "سلام $firstName — میں MindMitra ہوں۔ آج آپ کو سب کچھ اکیلے نہیں سنبھالنا۔ اس وقت آپ کا دل اور ذہن کیسا محسوس کر رہا ہے؟"
            SupportedLanguage.HARYANVI -> "राम-राम $firstName — मैं MindMitra सूं। आज सब कुछ अकेले झेलण की जरूरत कोन्या। बता, आज मन में के हाल सै?"
            SupportedLanguage.PUNJABI -> "ਸਤ ਸ੍ਰੀ ਅਕਾਲ $firstName — ਮੈਂ MindMitra ਹਾਂ। ਅੱਜ ਤੁਹਾਨੂੰ ਸਭ ਕੁਝ ਇਕੱਲਿਆਂ ਸੰਭਾਲਣ ਦੀ ਲੋੜ ਨਹੀਂ। ਹੁਣ ਤੁਹਾਡਾ ਮਨ ਕਿਵੇਂ ਮਹਿਸੂਸ ਕਰ ਰਿਹਾ ਹੈ?"
            SupportedLanguage.BENGALI -> "নমস্কার $firstName — আমি MindMitra। আজ আপনাকে একা সব সামলাতে হবে না। এখন আপনার মন কেমন লাগছে?"
            SupportedLanguage.MARATHI -> "नमस्कार $firstName — मी MindMitra आहे. आज तुम्हाला सगळं एकट्याने सांभाळायची गरज नाही. आत्ता तुमचं मन कसं वाटतंय?"
            SupportedLanguage.TAMIL -> "வணக்கம் $firstName — நான் MindMitra. இன்று எல்லாவற்றையும் தனியாக சுமக்க வேண்டாம். இப்போது உங்கள் மனம் எப்படி உணர்கிறது?"
            SupportedLanguage.TELUGU -> "నమస్కారం $firstName — నేను MindMitra ని. ఈరోజు మీరు అన్నీ ఒంటరిగా మోయాల్సిన అవసరం లేదు. ఇప్పుడు మీ మనసు ఎలా అనిపిస్తోంది?"
            else -> "Hi $firstName — I'm MindMitra. You don't have to carry everything quietly today. How is your heart and mind feeling right now?"
        }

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

        chatDao.insertMessage(
            ChatMessageEntity(
                sessionId = sessionId,
                userId = userId,
                isFromUser = false,
                content = greeting,
                isPlaceholderAi = aiRepository.isPlaceholderMode,
                timestamp = now,
                detectedLanguage = if (prefLang == SupportedLanguage.AUTO) SupportedLanguage.ENGLISH.code else prefLang.code
            )
        )
        return sessionId
    }

    suspend fun deleteChatSession(sessionId: Long, userId: Long) {
        chatDao.deleteSession(sessionId, userId)
    }

    suspend fun sendChatMessage(
        sessionId: Long,
        userId: Long,
        messageText: String,
        languageOverride: SupportedLanguage? = null,
        stickerId: String? = null
    ): ChatMessageEntity? {
        val cleanText = messageText.trim()
        val sticker = ExpressiveCatalog.stickerById(stickerId)
        if (cleanText.isEmpty() && sticker == null) return null

        val effectiveText = if (cleanText.isNotEmpty()) cleanText else "${sticker?.emojiBadge ?: ""} ${sticker?.title ?: ""}".trim()

        val user = userDao.getUserById(userId)
        val userName = user?.name ?: "Friend"
        val memoryConsent = user?.memoryConsent ?: true
        val rememberedTopics = user?.rememberedTopics ?: ""
        val preferredLanguage = languageOverride ?: SupportedLanguage.fromCode(user?.preferredLanguage)

        val langDetection = LanguageDetector.detect(effectiveText)
        val emotionResult = aiRepository.analyzeEmotion(effectiveText, stickerId)
        val now = System.currentTimeMillis()

        // 1. Save user message
        chatDao.insertMessage(
            ChatMessageEntity(
                sessionId = sessionId,
                userId = userId,
                isFromUser = true,
                content = effectiveText,
                detectedEmotion = emotionResult.emotion.name,
                emotionConfidence = emotionResult.confidence,
                emotionExplanation = emotionResult.explanation,
                isCrisisResponse = false,
                isPlaceholderAi = false,
                timestamp = now,
                detectedLanguage = langDetection.primaryLanguage.code,
                stickerId = stickerId
            )
        )

        val history = chatDao.getMessages(sessionId, userId)
        val savedMemories = if (memoryConsent) aiMemoryDao.getMemories(userId) else emptyList()

        // 2. Generate empathetic multilingual reply
        val reply = aiRepository.generateCompanionReply(
            userName = userName,
            userMessage = effectiveText,
            recentHistory = history,
            emotionResult = emotionResult,
            rememberedTopics = rememberedTopics,
            savedMemories = savedMemories,
            memoryConsent = memoryConsent,
            preferredLanguage = preferredLanguage,
            stickerId = stickerId
        )

        // 3. Persist remembered topic, preferred language & structured AI memory when consent is granted
        if (memoryConsent && user != null) {
            var updatedUser = user
            if (reply.extractedPreferenceTopic != null) {
                val existingSet = user.rememberedTopics
                    .split(",")
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                    .toMutableSet()
                existingSet.add(reply.extractedPreferenceTopic)
                updatedUser = updatedUser.copy(rememberedTopics = existingSet.take(8).joinToString(", "))
            }
            if (user.preferredLanguage == SupportedLanguage.AUTO.code && langDetection.primaryLanguage != SupportedLanguage.ENGLISH) {
                updatedUser = updatedUser.copy(preferredLanguage = langDetection.primaryLanguage.code)
            }
            if (updatedUser != user) {
                userDao.updateUser(updatedUser)
            }
            if (reply.extractedMemoryCategory != null && reply.extractedMemoryText != null) {
                val alreadyExists = savedMemories.any {
                    it.category == reply.extractedMemoryCategory &&
                        it.memoryText == reply.extractedMemoryText
                }
                if (!alreadyExists) {
                    aiMemoryDao.insertMemory(
                        AiMemoryEntity(
                            userId = userId,
                            category = reply.extractedMemoryCategory,
                            memoryText = reply.extractedMemoryText,
                            sourceLanguage = reply.detectedLanguage.code,
                            createdAt = System.currentTimeMillis()
                        )
                    )
                }
            }
        }

        // 4. Save AI reply
        val replyTime = System.currentTimeMillis()
        val aiMsg = ChatMessageEntity(
            sessionId = sessionId,
            userId = userId,
            isFromUser = false,
            content = reply.content,
            isCrisisResponse = reply.isCrisisResponse,
            isPlaceholderAi = reply.isPlaceholder,
            timestamp = replyTime,
            detectedLanguage = reply.detectedLanguage.code
        )
        val aiMsgId = chatDao.insertMessage(aiMsg)

        // 5. Update session metadata
        val existingSession = chatDao.getSession(sessionId, userId)
        if (existingSession != null) {
            val smartTitle = if (existingSession.title == "Gentle Check-In" && effectiveText.length > 3) {
                effectiveText.take(34).let { if (effectiveText.length > 34) "$it…" else it }
            } else existingSession.title

            chatDao.updateSession(
                existingSession.copy(
                    title = smartTitle,
                    lastMessagePreview = reply.content.replace(Regex("\\[.*?\\]\\n?"), "").take(70),
                    dominantEmotion = emotionResult.emotion.name,
                    updatedAt = replyTime
                )
            )
        }
        return aiMsg.copy(id = aiMsgId)
    }

    suspend fun correctMessageEmotion(messageId: Long, userId: Long, correctedEmotion: EmotionType) {
        chatDao.updateMessageEmotion(messageId, userId, correctedEmotion.name)
    }

    suspend fun reactToMessage(messageId: Long, userId: Long, reactionEmoji: String?) {
        chatDao.updateMessageReaction(messageId, userId, reactionEmoji)
    }

    // --- AI MEMORIES ---
    fun observeAiMemories(userId: Long): Flow<List<AiMemoryEntity>> =
        aiMemoryDao.observeMemories(userId)

    suspend fun deleteAiMemory(memoryId: Long, userId: Long) {
        aiMemoryDao.deleteMemory(memoryId, userId)
    }

    suspend fun clearAllMemories(userId: Long) {
        aiMemoryDao.clearMemoriesForUser(userId)
        val user = userDao.getUserById(userId)
        if (user != null) {
            userDao.updateUser(user.copy(rememberedTopics = ""))
        }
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
        promptUsed: String? = null,
        language: SupportedLanguage = SupportedLanguage.AUTO
    ): Long {
        val now = System.currentTimeMillis()
        val cleanTitle = title.trim().ifBlank { "Untitled Reflection" }
        val cleanContent = content.trim()
        val detectedLang = if (language == SupportedLanguage.AUTO) {
            LanguageDetector.detect("$cleanTitle $cleanContent").primaryLanguage
        } else language

        return if (entryId != null && entryId > 0L) {
            val existing = journalDao.getJournalEntry(entryId, userId)
            if (existing != null) {
                journalDao.updateJournalEntry(
                    existing.copy(
                        title = cleanTitle,
                        content = cleanContent,
                        mood = mood.name,
                        promptUsed = promptUsed ?: existing.promptUsed,
                        language = detectedLang.code,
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
                        language = detectedLang.code,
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
                    language = detectedLang.code,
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
            mood = MoodType.fromName(entry.mood),
            preferredLanguage = SupportedLanguage.fromCode(entry.language)
        )
        journalDao.updateJournalEntry(entry.copy(aiSummary = summary, updatedAt = System.currentTimeMillis()))
        return Result.success(summary)
    }

    // --- SMART WELLNESS CHALLENGES & PLAY ZONE ---
    fun observeCompletedChallengesToday(userId: Long): Flow<List<DailyChallengeEntity>> =
        progressDao.observeCompletedChallengesForDay(userId, formatDayKey())

    fun observeAllCompletedChallenges(userId: Long): Flow<List<DailyChallengeEntity>> =
        progressDao.observeAllCompletedChallenges(userId)

    suspend fun setDailyChallengeCompleted(userId: Long, challengeId: String, completed: Boolean) {
        val dayKey = formatDayKey()
        if (completed) {
            progressDao.insertChallengeCompleted(
                DailyChallengeEntity(
                    userId = userId,
                    dayKey = dayKey,
                    challengeId = challengeId
                )
            )
        } else {
            progressDao.removeChallengeCompleted(userId, dayKey, challengeId)
        }
    }

    fun observeGameStats(userId: Long): Flow<List<GameProgressEntity>> =
        progressDao.observeGameStats(userId)

    suspend fun recordGameResult(
        userId: Long,
        gameId: String,
        score: Int,
        unlockAchievements: List<String> = emptyList()
    ) {
        val existing = progressDao.getGameStats(userId, gameId)
        val mergedAch = (existing?.achievementsUnlocked?.split(",")?.filter { it.isNotBlank() }.orEmpty() +
            unlockAchievements + "ach_first_play").distinct().joinToString(",")
        progressDao.upsertGameStats(
            GameProgressEntity(
                id = existing?.id ?: 0,
                userId = userId,
                gameId = gameId,
                bestScore = maxOf(existing?.bestScore ?: 0, score),
                playsCount = (existing?.playsCount ?: 0) + 1,
                achievementsUnlocked = mergedAch,
                gardenLevel = existing?.gardenLevel ?: 1,
                gardenWaterCount = existing?.gardenWaterCount ?: 0,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun waterMoodGarden(userId: Long): Int {
        val existing = progressDao.getGameStats(userId, MiniGameType.MOOD_GARDEN.id)
        val newWater = (existing?.gardenWaterCount ?: 0) + 1
        val newLevel = (newWater / 3) + 1
        val unlocked = mutableListOf("ach_first_play")
        if (newLevel >= 3) unlocked.add("ach_garden_bloom")
        val mergedAch = (existing?.achievementsUnlocked?.split(",")?.filter { it.isNotBlank() }.orEmpty() + unlocked)
            .distinct().joinToString(",")
        progressDao.upsertGameStats(
            GameProgressEntity(
                id = existing?.id ?: 0,
                userId = userId,
                gameId = MiniGameType.MOOD_GARDEN.id,
                bestScore = maxOf(existing?.bestScore ?: 0, newWater * 10),
                playsCount = (existing?.playsCount ?: 0) + 1,
                achievementsUnlocked = mergedAch,
                gardenLevel = newLevel,
                gardenWaterCount = newWater,
                updatedAt = System.currentTimeMillis()
            )
        )
        return newLevel
    }
}
