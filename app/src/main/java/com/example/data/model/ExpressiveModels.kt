package com.example.data.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.SanctuaryMoodColors

data class WellnessEmojiItem(
    val emoji: String,
    val label: String,
    val category: String,
    val emotionHint: EmotionType
)

data class WellnessSticker(
    val id: String,
    val title: String,
    val caption: String,
    val emojiBadge: String,
    val emotionHint: EmotionType,
    val accentColor: Color
)

object ExpressiveCatalog {

    val quickReactions: List<String> = listOf("❤️", "🫂", "🌿", "✨", "🙏", "😊")

    val emojiCategories: List<String> = listOf("Warmth", "Calm", "Heavy", "Energy")

    val wellnessEmojis: List<WellnessEmojiItem> = listOf(
        // Warmth
        WellnessEmojiItem("😊", "Gentle smile", "Warmth", EmotionType.HAPPINESS),
        WellnessEmojiItem("🥹", "Touched", "Warmth", EmotionType.HAPPINESS),
        WellnessEmojiItem("🫂", "Warm hug", "Warmth", EmotionType.LONELINESS),
        WellnessEmojiItem("❤️", "Care", "Warmth", EmotionType.HAPPINESS),
        WellnessEmojiItem("🙏", "Grateful", "Warmth", EmotionType.HAPPINESS),
        WellnessEmojiItem("🥰", "Loved", "Warmth", EmotionType.HAPPINESS),
        // Calm
        WellnessEmojiItem("🌿", "Grounded", "Calm", EmotionType.NEUTRAL),
        WellnessEmojiItem("🕊️", "Peaceful", "Calm", EmotionType.HAPPINESS),
        WellnessEmojiItem("🍵", "Slow down", "Calm", EmotionType.NEUTRAL),
        WellnessEmojiItem("🌙", "Quiet night", "Calm", EmotionType.NEUTRAL),
        WellnessEmojiItem("🌬️", "Deep breath", "Calm", EmotionType.ANXIETY),
        WellnessEmojiItem("🤍", "Soft peace", "Calm", EmotionType.NEUTRAL),
        // Heavy
        WellnessEmojiItem("😔", "Low", "Heavy", EmotionType.SADNESS),
        WellnessEmojiItem("😢", "Teary", "Heavy", EmotionType.SADNESS),
        WellnessEmojiItem("💔", "Heartache", "Heavy", EmotionType.SADNESS),
        WellnessEmojiItem("😰", "Anxious", "Heavy", EmotionType.ANXIETY),
        WellnessEmojiItem("😩", "Overwhelmed", "Heavy", EmotionType.STRESS),
        WellnessEmojiItem("😡", "Frustrated", "Heavy", EmotionType.ANGER),
        WellnessEmojiItem("😨", "Scared", "Heavy", EmotionType.FEAR),
        WellnessEmojiItem("😕", "Confused", "Heavy", EmotionType.CONFUSION),
        WellnessEmojiItem("🫥", "Unseen", "Heavy", EmotionType.LONELINESS),
        // Energy
        WellnessEmojiItem("✨", "Hopeful", "Energy", EmotionType.EXCITEMENT),
        WellnessEmojiItem("🎉", "Celebration", "Energy", EmotionType.EXCITEMENT),
        WellnessEmojiItem("🌞", "Bright day", "Energy", EmotionType.HAPPINESS),
        WellnessEmojiItem("💪", "Resilient", "Energy", EmotionType.EXCITEMENT),
        WellnessEmojiItem("🌈", "New start", "Energy", EmotionType.HAPPINESS)
    )

    val stickers: List<WellnessSticker> = listOf(
        WellnessSticker(
            id = "sticker_hug",
            title = "Warm Hug",
            caption = "Sending comfort",
            emojiBadge = "🫂",
            emotionHint = EmotionType.LONELINESS,
            accentColor = SanctuaryMoodColors.Loneliness
        ),
        WellnessSticker(
            id = "sticker_breathe",
            title = "Slow Breath",
            caption = "Inhale calm, exhale rush",
            emojiBadge = "🌬️",
            emotionHint = EmotionType.ANXIETY,
            accentColor = SanctuaryMoodColors.Anxious
        ),
        WellnessSticker(
            id = "sticker_sunbeam",
            title = "Little Sunbeam",
            caption = "Good vibes today",
            emojiBadge = "🌞",
            emotionHint = EmotionType.HAPPINESS,
            accentColor = SanctuaryMoodColors.Happy
        ),
        WellnessSticker(
            id = "sticker_storm",
            title = "Storm Passes",
            caption = "Holding space for heavy clouds",
            emojiBadge = "🌧️",
            emotionHint = EmotionType.SADNESS,
            accentColor = SanctuaryMoodColors.Sad
        ),
        WellnessSticker(
            id = "sticker_chai",
            title = "Tea & Pause",
            caption = "One small pause",
            emojiBadge = "🍵",
            emotionHint = EmotionType.STRESS,
            accentColor = SanctuaryMoodColors.Stressed
        ),
        WellnessSticker(
            id = "sticker_spark",
            title = "Proud Moment",
            caption = "Small steps matter",
            emojiBadge = "🎉",
            emotionHint = EmotionType.EXCITEMENT,
            accentColor = SanctuaryMoodColors.Excitement
        ),
        WellnessSticker(
            id = "sticker_steady",
            title = "Rooted & Safe",
            caption = "Right here, right now",
            emojiBadge = "🌿",
            emotionHint = EmotionType.NEUTRAL,
            accentColor = SanctuaryMoodColors.Neutral
        ),
        WellnessSticker(
            id = "sticker_untangle",
            title = "Untangling",
            caption = "Sorting mixed thoughts",
            emojiBadge = "🫧",
            emotionHint = EmotionType.CONFUSION,
            accentColor = SanctuaryMoodColors.Confusion
        )
    )

    fun stickerById(id: String?): WellnessSticker? =
        stickers.firstOrNull { it.id == id }

    private val emojiWeights: Map<String, Pair<EmotionType, Float>> = mapOf(
        "😊" to (EmotionType.HAPPINESS to 2.2f),
        "😄" to (EmotionType.HAPPINESS to 2.4f),
        "😁" to (EmotionType.HAPPINESS to 2.3f),
        "🥰" to (EmotionType.HAPPINESS to 2.5f),
        "😍" to (EmotionType.HAPPINESS to 2.2f),
        "🥹" to (EmotionType.HAPPINESS to 1.8f),
        "❤️" to (EmotionType.HAPPINESS to 1.8f),
        "🙏" to (EmotionType.HAPPINESS to 1.7f),
        "🌞" to (EmotionType.HAPPINESS to 2.2f),
        "🌈" to (EmotionType.HAPPINESS to 2.1f),
        "🕊️" to (EmotionType.HAPPINESS to 1.9f),
        "🎉" to (EmotionType.EXCITEMENT to 2.6f),
        "🥳" to (EmotionType.EXCITEMENT to 2.8f),
        "✨" to (EmotionType.EXCITEMENT to 1.9f),
        "💪" to (EmotionType.EXCITEMENT to 1.9f),
        "🔥" to (EmotionType.EXCITEMENT to 1.8f),
        "😔" to (EmotionType.SADNESS to 2.5f),
        "😢" to (EmotionType.SADNESS to 2.9f),
        "😭" to (EmotionType.SADNESS to 3.1f),
        "💔" to (EmotionType.SADNESS to 3.0f),
        "😞" to (EmotionType.SADNESS to 2.6f),
        "🌧️" to (EmotionType.SADNESS to 2.2f),
        "🫂" to (EmotionType.LONELINESS to 2.2f),
        "🫥" to (EmotionType.LONELINESS to 2.6f),
        "🥺" to (EmotionType.LONELINESS to 2.1f),
        "😰" to (EmotionType.ANXIETY to 2.8f),
        "😟" to (EmotionType.ANXIETY to 2.4f),
        "😬" to (EmotionType.ANXIETY to 2.2f),
        "🌬️" to (EmotionType.ANXIETY to 1.7f),
        "😫" to (EmotionType.STRESS to 2.7f),
        "😩" to (EmotionType.STRESS to 2.7f),
        "🤯" to (EmotionType.STRESS to 2.9f),
        "😓" to (EmotionType.STRESS to 2.3f),
        "😡" to (EmotionType.ANGER to 2.9f),
        "🤬" to (EmotionType.ANGER to 3.1f),
        "😤" to (EmotionType.ANGER to 2.5f),
        "😠" to (EmotionType.ANGER to 2.7f),
        "😨" to (EmotionType.FEAR to 2.8f),
        "😱" to (EmotionType.FEAR to 2.9f),
        "😕" to (EmotionType.CONFUSION to 2.4f),
        "🫤" to (EmotionType.CONFUSION to 2.3f),
        "🤔" to (EmotionType.CONFUSION to 2.0f),
        "🫧" to (EmotionType.CONFUSION to 1.8f)
    )

    fun extractEmojiSignals(text: String): List<Triple<String, EmotionType, Float>> {
        val signals = mutableListOf<Triple<String, EmotionType, Float>>()
        for ((emoji, pair) in emojiWeights) {
            if (text.contains(emoji)) {
                signals.add(Triple(emoji, pair.first, pair.second))
            }
        }
        return signals
    }
}
