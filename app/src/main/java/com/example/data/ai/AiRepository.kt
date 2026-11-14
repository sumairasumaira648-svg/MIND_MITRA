package com.example.data.ai

import com.example.data.local.ChatMessageEntity
import com.example.data.model.EmotionDetectionResult
import com.example.data.model.MoodType

data class AiChatReply(
    val content: String,
    val extractedPreferenceTopic: String? = null,
    val isCrisisResponse: Boolean = false,
    val isPlaceholder: Boolean = true
)

/**
 * Unified interface for all MindMitra AI capabilities (companion chat, hybrid emotion analysis,
 * and on-demand journal summarization). Backed by PlaceholderAiRepository when Firebase is disabled,
 * and ready to connect to Firebase AI Logic (Gemini) if the user enables Firebase.
 */
interface AiRepository {
    val isPlaceholderMode: Boolean
    val modeNotice: String

    suspend fun analyzeEmotion(text: String): EmotionDetectionResult

    suspend fun generateCompanionReply(
        userName: String,
        userMessage: String,
        recentHistory: List<ChatMessageEntity>,
        emotionResult: EmotionDetectionResult,
        rememberedTopics: String,
        memoryConsent: Boolean
    ): AiChatReply

    suspend fun summarizeJournalEntry(
        title: String,
        content: String,
        mood: MoodType
    ): String
}
