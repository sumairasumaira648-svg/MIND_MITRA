package com.example.data.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.SanctuaryMoodColors

enum class EmotionType(
    val displayName: String,
    val color: Color,
    val gentleNote: String
) {
    HAPPINESS("Happiness", SanctuaryMoodColors.Happy, "Warm, uplifted, or appreciative feelings"),
    SADNESS("Sadness", SanctuaryMoodColors.Sad, "Heavy, low, or tender feelings"),
    ANGER("Anger", SanctuaryMoodColors.Angry, "Frustration, irritation, or feeling wronged"),
    ANXIETY("Anxiety", SanctuaryMoodColors.Anxious, "Worry, restlessness, or racing thoughts"),
    STRESS("Stress", SanctuaryMoodColors.Stressed, "Pressure, strain, or too much on your plate"),
    FEAR("Fear", SanctuaryMoodColors.Fear, "Apprehension, vulnerability, or unease"),
    LONELINESS("Loneliness", SanctuaryMoodColors.Loneliness, "Disconnection, longing, or feeling unseen"),
    EXCITEMENT("Excitement", SanctuaryMoodColors.Excitement, "Anticipation, energy, or enthusiasm"),
    CONFUSION("Confusion", SanctuaryMoodColors.Confusion, "Uncertainty or sorting through mixed thoughts"),
    NEUTRAL("Neutral", SanctuaryMoodColors.Neutral, "Steady, grounded, or reflective")
}

enum class MoodType(
    val displayName: String,
    val score: Int,
    val color: Color,
    val shortLabel: String
) {
    VERY_HAPPY("Very Happy", 5, SanctuaryMoodColors.VeryHappy, "Radiant"),
    HAPPY("Happy", 4, SanctuaryMoodColors.Happy, "Good"),
    NEUTRAL("Neutral", 3, SanctuaryMoodColors.Neutral, "Steady"),
    SAD("Sad", 2, SanctuaryMoodColors.Sad, "Low"),
    STRESSED("Stressed", 2, SanctuaryMoodColors.Stressed, "Strained"),
    ANXIOUS("Anxious", 2, SanctuaryMoodColors.Anxious, "Uneasy"),
    ANGRY("Angry", 1, SanctuaryMoodColors.Angry, "Tense"),
    OVERWHELMED("Overwhelmed", 1, SanctuaryMoodColors.Overwhelmed, "Heavy");

    companion object {
        fun fromName(name: String?): MoodType {
            return entries.firstOrNull { it.name == name || it.displayName.equals(name, ignoreCase = true) }
                ?: NEUTRAL
        }
    }
}

data class EmotionDetectionResult(
    val emotion: EmotionType,
    val confidence: Float,
    val explanation: String,
    val isCrisisDetected: Boolean = false,
    val sourceLabel: String = "Hybrid NLP + Preview Companion"
)

data class GuidedPrompt(
    val id: String,
    val question: String,
    val subtitle: String
)

data class WellnessSuggestion(
    val id: String,
    val title: String,
    val description: String,
    val category: String,
    val actionLabel: String,
    val route: String
)

object MindMitraDefaults {
    val guidedPrompts = listOf(
        GuidedPrompt(
            id = "smile",
            question = "What made you smile today?",
            subtitle = "Notice even a small bright moment"
        ),
        GuidedPrompt(
            id = "express",
            question = "What is something you wish you could express?",
            subtitle = "A safe space for unspoken thoughts"
        ),
        GuidedPrompt(
            id = "bothering",
            question = "What is bothering you right now?",
            subtitle = "Name what feels heavy without judging it"
        ),
        GuidedPrompt(
            id = "grateful",
            question = "What are you grateful for?",
            subtitle = "Anchor to something steady in your day"
        ),
        GuidedPrompt(
            id = "younger_self",
            question = "What would you tell your younger self?",
            subtitle = "Offer patience and warmth inward"
        )
    )
}
