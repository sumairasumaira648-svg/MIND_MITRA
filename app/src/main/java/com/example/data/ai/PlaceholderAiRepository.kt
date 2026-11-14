package com.example.data.ai

import com.example.data.local.ChatMessageEntity
import com.example.data.model.EmotionDetectionResult
import com.example.data.model.EmotionType
import com.example.data.model.MoodType
import com.example.domain.emotion.RuleBasedEmotionClassifier
import kotlinx.coroutines.delay

/**
 * Placeholder AiRepository implementation used when Firebase setup is declined.
 * Combines the deterministic on-device NLP classifier with clearly labeled sample wellness
 * responses so every feature of MindMitra works end-to-end without direct API keys or mock REST clients.
 */
class PlaceholderAiRepository : AiRepository {

    override val isPlaceholderMode: Boolean = true

    override val modeNotice: String =
        "Sample Preview Mode: AI features require Firebase AI Logic for live Gemini responses. Current replies are clearly labeled local sample reflections."

    override suspend fun analyzeEmotion(text: String): EmotionDetectionResult {
        delay(120)
        return RuleBasedEmotionClassifier.classify(
            text = text,
            sourceLabel = "Hybrid NLP Engine (Firebase AI Preview)"
        )
    }

    override suspend fun generateCompanionReply(
        userName: String,
        userMessage: String,
        recentHistory: List<ChatMessageEntity>,
        emotionResult: EmotionDetectionResult,
        rememberedTopics: String,
        memoryConsent: Boolean
    ): AiChatReply {
        delay(450)
        val firstName = userName.trim().substringBefore(" ").ifBlank { "friend" }
        val lower = userMessage.lowercase()

        if (emotionResult.isCrisisDetected) {
            return AiChatReply(
                content = "[Sample Safety Response]\n\n" +
                    "I'm really glad you reached out, $firstName. What you're carrying right now sounds deeply painful, and your safety matters more than anything else.\n\n" +
                    "I'm an AI companion and not a substitute for human crisis support, so please don't hold this alone right now:\n" +
                    "• Call or text 988 (Suicide & Crisis Lifeline in the US/Canada)\n" +
                    "• Text HOME to 741741 (Crisis Text Line)\n" +
                    "• Or reach out right now to a trusted friend, family member, or your local emergency services.\n\n" +
                    "Is there someone nearby or a safe person you feel able to text or call in the next few minutes?",
                isCrisisResponse = true,
                isPlaceholder = true
            )
        }

        val extractedTopic = if (memoryConsent) extractTopic(lower) else null
        val memoryPrefix = if (memoryConsent && rememberedTopics.isNotBlank() && recentHistory.size <= 2) {
            val latestTopic = rememberedTopics.split(",").map { it.trim() }.lastOrNull { it.isNotBlank() }
            if (latestTopic != null && !lower.contains(latestTopic)) {
                "I remember you mentioned $latestTopic earlier — "
            } else ""
        } else ""

        val replyBody = when {
            lower.contains("lonely") || emotionResult.emotion == EmotionType.LONELINESS -> {
                "${memoryPrefix}feeling lonely can ache in a very quiet, heavy way, $firstName. Thank you for telling me instead of sitting with it silently.\n\n" +
                    "Sometimes loneliness isn't about having nobody around, it's about feeling unseen. What has today felt like for you — was there a particular moment that made the quiet feel louder?"
            }
            lower.contains("exam") || lower.contains("test") || lower.contains("study") -> {
                "${memoryPrefix}exam pressure can make your mind feel like it has twenty tabs open at once. It makes complete sense that you're feeling stretched thin.\n\n" +
                    "You don't have to solve the whole syllabus in this moment. Which exam or subject is weighing on you most right now, and have you had a small break to breathe today?"
            }
            lower.contains("not doing enough") || lower.contains("enough") && emotionResult.emotion in setOf(EmotionType.STRESS, EmotionType.SADNESS) -> {
                "That voice saying you aren't doing enough can be exhausting, $firstName. Often, the people who worry most about falling short are the ones already pushing themselves past empty.\n\n" +
                    "If a close friend told you they felt this exact way tonight, how would you speak to them? What is one thing you still showed up for today, even if it felt small?"
            }
            lower.contains("good day") || emotionResult.emotion in setOf(EmotionType.HAPPINESS, EmotionType.EXCITEMENT) -> {
                "I love hearing that you had a bright spot today, $firstName! Moments like this deserve to be savored, not rushed past.\n\n" +
                    "What was the part of today that lingered with you most — and how did it feel in your body or energy?"
            }
            emotionResult.emotion == EmotionType.ANXIETY || emotionResult.emotion == EmotionType.FEAR -> {
                "${memoryPrefix}when worry ramps up, your mind tries to predict every possible outcome at once. That's a lot for your nervous system to carry.\n\n" +
                    "Let's slow the frame down together. What is one specific thought looping right now, and is it something within your control tonight or something that can wait until morning?"
            }
            emotionResult.emotion == EmotionType.ANGER -> {
                "It sounds like something genuinely crossed a boundary or felt deeply unfair, $firstName. Feeling frustrated or angry is a valid signal, not a flaw.\n\n" +
                    "When you're ready, what happened right before that frustration spiked? Naming it without filtering can take some of the heat out."
            }
            emotionResult.emotion == EmotionType.CONFUSION -> {
                "Sitting in uncertainty is uncomfortable, especially when you feel pressure to have a clear answer right away.\n\n" +
                    "You're allowed to take time to untangle mixed feelings. What are the two sides pulling at you right now?"
            }
            emotionResult.emotion == EmotionType.SADNESS -> {
                "${memoryPrefix}I'm really sorry things feel heavy right now, $firstName. You don't have to force a silver lining or hurry through how you feel.\n\n" +
                    "Do you want a gentle space just to vent what happened, or would it feel more supportive to look at one tiny comforting step for the rest of your day?"
            }
            emotionResult.emotion == EmotionType.STRESS -> {
                "${memoryPrefix}carrying a lot of pressure at once wears down both your focus and your patience. It's okay to acknowledge that your plate is genuinely full.\n\n" +
                    "If you could set just one non-urgent expectation down for the next few hours, what would give you the biggest sigh of relief?"
            }
            else -> {
                // Conversational continuity check
                val turnCount = recentHistory.count { it.isFromUser }
                if (turnCount >= 2) {
                    "Thank you for sharing more of what's on your mind, $firstName. Listening to how you describe it, there seems to be real care behind how much you're reflecting.\n\n" +
                        "As you notice what's coming up right now, what feels most important for you to feel supported with next?"
                } else {
                    "I'm here with you, $firstName — no rush and no judgment. Whatever kind of day you're having, you're welcome to bring it here just as it is.\n\n" +
                        "What's been taking up the most space in your thoughts today?"
                }
            }
        }

        return AiChatReply(
            content = "[Sample Reflection]\n$replyBody",
            extractedPreferenceTopic = extractedTopic,
            isCrisisResponse = false,
            isPlaceholder = true
        )
    }

    override suspend fun summarizeJournalEntry(
        title: String,
        content: String,
        mood: MoodType
    ): String {
        delay(350)
        val wordCount = content.trim().split(Regex("\\s+")).count { it.isNotBlank() }
        val lower = content.lowercase()
        val theme = when {
            lower.contains("exam") || lower.contains("study") || lower.contains("school") -> "academic & study pressures"
            lower.contains("work") || lower.contains("job") || lower.contains("boss") -> "work & responsibilities"
            lower.contains("friend") || lower.contains("family") || lower.contains("lonely") -> "relationships & connection"
            lower.contains("sleep") || lower.contains("tired") || lower.contains("rest") -> "rest & physical energy"
            lower.contains("grateful") || lower.contains("thankful") || lower.contains("smile") -> "gratitude & quiet joys"
            else -> "personal reflection & emotional check-in"
        }
        val cleanTitle = title.ifBlank { "this entry" }
        return "[Sample AI Summary — Firebase Required for Live Gemini]\n" +
            "• Core Theme: In \"$cleanTitle\" ($wordCount words), you explored $theme while feeling ${mood.displayName}.\n" +
            "• Gentle Takeaway: Taking time to put these thoughts into words helps create breathing room between you and the feeling.\n" +
            "• Reflection Question: What is one kind boundary or small comfort you'd like to carry forward from this entry?"
    }

    private fun extractTopic(lower: String): String? {
        val candidates = listOf(
            "exams" to listOf("exam", "exams", "study", "midterm", "finals"),
            "work balance" to listOf("work", "office", "manager", "job", "deadline"),
            "sleep & rest" to listOf("sleep", "insomnia", "tired", "exhausted"),
            "friendships" to listOf("friend", "friends", "lonely", "social"),
            "family" to listOf("family", "mom", "dad", "parents", "sister", "brother")
        )
        return candidates.firstOrNull { (_, keywords) -> keywords.any { lower.contains(it) } }?.first
    }
}
