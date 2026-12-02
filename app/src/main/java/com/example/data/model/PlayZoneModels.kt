package com.example.data.model

enum class MiniGameType(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: String
) {
    MEMORY_MATCH("memory_match", "Calm Memory Match", "Pair serene botanical symbols for gentle focus", "Focus"),
    EMOTION_DETECTIVE("emotion_detective", "Emotion Detective", "Read real-life moments & spot the feeling underneath", "Awareness"),
    GRATITUDE_CHALLENGE("gratitude_challenge", "Gratitude Challenge", "Collect 3 bright moments from your day", "Positivity"),
    WORD_PUZZLE("word_puzzle", "Mindful Word Unwind", "Unscramble soothing words at your own pace", "Mindfulness"),
    BREATHING_GAME("breathing_game", "Breath Bubble Float", "Hold to expand & release to float calm bubbles", "Calm"),
    MOOD_GARDEN("mood_garden", "Mood Garden", "Water & nurture your sanctuary garden with mindful play", "Growth")
}

data class WellnessChallengeDef(
    val id: String,
    val title: String,
    val description: String,
    val category: String,
    val routeHint: String
)

data class AchievementDef(
    val id: String,
    val title: String,
    val description: String,
    val iconEmoji: String
)

object PlayZoneCatalog {

    val dailyChallenges = listOf(
        WellnessChallengeDef(
            id = "ch_mood_checkin",
            title = "Pause & Name Your Mood",
            description = "Log one honest daily mood check-in without judging it.",
            category = "Self-Awareness",
            routeHint = "mood"
        ),
        WellnessChallengeDef(
            id = "ch_slow_breath",
            title = "Two-Minute Exhale Reset",
            description = "Complete a breathing round or Breath Bubble game.",
            category = "Calm",
            routeHint = "breathing"
        ),
        WellnessChallengeDef(
            id = "ch_gratitude_spark",
            title = "Spot One Small Gratitude",
            description = "Save a gratitude note in Play Zone or your Journal.",
            category = "Gratitude",
            routeHint = "play_zone"
        ),
        WellnessChallengeDef(
            id = "ch_kind_check",
            title = "Kind Companion Check-In",
            description = "Share one thought with MindMitra in chat or voice.",
            category = "Connection",
            routeHint = "chat"
        )
    )

    val achievements = listOf(
        AchievementDef("ach_first_play", "First Seed Planted", "Complete your first Play Zone activity", "🌱"),
        AchievementDef("ach_memory_master", "Mindful Memory", "Finish a Calm Memory Match board", "🧩"),
        AchievementDef("ach_emotion_detective", "Heart Reader", "Score 3+ in Emotion Detective", "🔍"),
        AchievementDef("ach_gratitude_3", "Gratitude Collector", "Complete a 3-spark Gratitude Challenge", "✨"),
        AchievementDef("ach_word_unwind", "Gentle Wordsmith", "Solve 3 Mindful Word Puzzles", "🪴"),
        AchievementDef("ach_garden_bloom", "Blooming Sanctuary", "Reach Garden Level 3 in Mood Garden", "🌸")
    )

    data class EmotionDetectiveQuestion(
        val scenario: String,
        val options: List<EmotionType>,
        val answer: EmotionType,
        val gentleInsight: String
    )

    val emotionDetectiveQuestions = listOf(
        EmotionDetectiveQuestion(
            scenario = "Everyone else in the study group seems ahead, and you keep staring at the first page unable to begin.",
            options = listOf(EmotionType.EXCITEMENT, EmotionType.STRESS, EmotionType.ANGER, EmotionType.HAPPINESS),
            answer = EmotionType.STRESS,
            gentleInsight = "Freeze mode often comes from pressure and overwhelm, not laziness."
        ),
        EmotionDetectiveQuestion(
            scenario = "Your phone hasn't buzzed all evening and you find yourself scrolling old photos wishing someone would check in.",
            options = listOf(EmotionType.LONELINESS, EmotionType.ANGER, EmotionType.CONFUSION, EmotionType.EXCITEMENT),
            answer = EmotionType.LONELINESS,
            gentleInsight = "Longing to feel seen or remembered is a natural signal of needing connection."
        ),
        EmotionDetectiveQuestion(
            scenario = "A friend made a joke about something sensitive in front of others, and your jaw tightened right away.",
            options = listOf(EmotionType.NEUTRAL, EmotionType.ANGER, EmotionType.EXCITEMENT, EmotionType.HAPPINESS),
            answer = EmotionType.ANGER,
            gentleInsight = "Frustration or anger often protects a boundary that felt crossed."
        ),
        EmotionDetectiveQuestion(
            scenario = "Tomorrow's interview hasn't happened yet, but your mind already rehearsed five worst-case scenarios.",
            options = listOf(EmotionType.ANXIETY, EmotionType.SADNESS, EmotionType.HAPPINESS, EmotionType.LONELINESS),
            answer = EmotionType.ANXIETY,
            gentleInsight = "Anticipatory worry tries to prepare us, even when it exhausts us in the present."
        ),
        EmotionDetectiveQuestion(
            scenario = "You got good news about a creative project and immediately felt energized to share it.",
            options = listOf(EmotionType.CONFUSION, EmotionType.FEAR, EmotionType.EXCITEMENT, EmotionType.SADNESS),
            answer = EmotionType.EXCITEMENT,
            gentleInsight = "Savoring bright anticipation helps recharge emotional resilience."
        ),
        EmotionDetectiveQuestion(
            scenario = "Two big opportunities clash on the same week and every choice feels like giving something up.",
            options = listOf(EmotionType.CONFUSION, EmotionType.ANGER, EmotionType.HAPPINESS, EmotionType.FEAR),
            answer = EmotionType.CONFUSION,
            gentleInsight = "Feeling torn means both paths matter to you — slow clarity beats rushed certainty."
        )
    )

    val mindfulWords = listOf(
        "CALM" to "Quiet stillness after a busy thought",
        "BREATHE" to "A slow steady inhale and longer exhale",
        "GRATEFUL" to "Appreciating a small steady good",
        "PATIENCE" to "Giving yourself room to grow slowly",
        "GENTLE" to "Treating your own heart with softness",
        "SANCTUARY" to "A safe place to rest and heal",
        "HOPE" to "Light peeking through cloudy moments"
    )
}
