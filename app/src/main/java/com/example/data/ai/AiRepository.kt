package com.example.data.ai

import com.example.data.local.AiMemoryEntity
import com.example.data.local.ChatMessageEntity
import com.example.data.model.EmotionDetectionResult
import com.example.data.model.MoodType
import com.example.data.model.SupportedLanguage

data class AiChatReply(
    val content: String,
    val detectedLanguage: SupportedLanguage = SupportedLanguage.ENGLISH,
    val extractedPreferenceTopic: String? = null,
    val extractedMemoryCategory: String? = null,
    val extractedMemoryText: String? = null,
    val isCrisisResponse: Boolean = false,
    val isPlaceholder: Boolean = true
)

/**
 * Unified interface for all MindMitra AI capabilities (multilingual companion chat,
 * hybrid NLP + emoji emotion analysis, memory extraction, and on-demand journal summarization).
 */
interface AiRepository {
    val isPlaceholderMode: Boolean
    val modeNotice: String

    suspend fun analyzeEmotion(text: String, stickerId: String? = null): EmotionDetectionResult

    suspend fun generateCompanionReply(
        userName: String,
        userMessage: String,
        recentHistory: List<ChatMessageEntity>,
        emotionResult: EmotionDetectionResult,
        rememberedTopics: String,
        savedMemories: List<AiMemoryEntity> = emptyList(),
        memoryConsent: Boolean,
        preferredLanguage: SupportedLanguage = SupportedLanguage.AUTO,
        stickerId: String? = null
    ): AiChatReply

    suspend fun summarizeJournalEntry(
        title: String,
        content: String,
        mood: MoodType,
        preferredLanguage: SupportedLanguage = SupportedLanguage.AUTO
    ): String
}
