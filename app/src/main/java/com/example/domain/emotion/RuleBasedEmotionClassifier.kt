package com.example.domain.emotion

import com.example.data.model.EmotionDetectionResult
import com.example.data.model.EmotionType
import kotlin.math.exp

/**
 * Deterministic on-device rule-based NLP emotion classifier.
 * Serves both as the NLP feature signal in hybrid analysis and as a full offline fallback.
 * Never presents outputs as clinical diagnoses.
 */
object RuleBasedEmotionClassifier {

    private val crisisPhrases = listOf(
        "kill myself", "end my life", "want to die", "wanna die", "suicide",
        "self harm", "self-harm", "hurt myself", "cut myself", "better off dead",
        "no reason to live", "end it all", "can't go on", "cannot go on",
        "take my own life", "don't want to wake up"
    )

    private val negations = setOf("not", "never", "don't", "dont", "can't", "cant", "isn't", "isnt", "no", "hardly")
    private val intensifiers = setOf("very", "really", "extremely", "so", "super", "deeply", "totally", "completely", "too")

    private val lexicons: Map<EmotionType, Map<String, Float>> = mapOf(
        EmotionType.LONELINESS to mapOf(
            "lonely" to 3.0f, "alone" to 2.2f, "isolated" to 2.8f, "left out" to 2.7f,
            "nobody cares" to 3.2f, "no one cares" to 3.2f, "disconnected" to 2.4f,
            "miss someone" to 2.0f, "unseen" to 2.3f, "abandoned" to 2.9f, "empty" to 1.8f,
            "no friends" to 2.8f, "by myself" to 2.0f
        ),
        EmotionType.STRESS to mapOf(
            "stressed" to 3.0f, "stress" to 2.7f, "exams" to 2.4f, "exam" to 2.2f,
            "deadline" to 2.5f, "deadlines" to 2.6f, "overloaded" to 2.6f, "pressure" to 2.5f,
            "exhausted" to 2.2f, "burnout" to 2.8f, "burnt out" to 2.8f, "too much" to 2.0f,
            "overwhelmed" to 2.6f, "not enough" to 2.2f, "doing enough" to 2.4f, "homework" to 1.9f,
            "workload" to 2.4f, "busy" to 1.5f
        ),
        EmotionType.ANXIETY to mapOf(
            "anxious" to 3.0f, "anxiety" to 3.0f, "worried" to 2.5f, "worry" to 2.4f,
            "nervous" to 2.4f, "panic" to 3.0f, "panicking" to 3.1f, "overthinking" to 2.7f,
            "restless" to 2.1f, "racing thoughts" to 2.8f, "uneasy" to 2.2f, "tense" to 2.0f,
            "what if" to 1.9f, "spiraling" to 2.6f
        ),
        EmotionType.SADNESS to mapOf(
            "sad" to 2.8f, "crying" to 2.8f, "cry" to 2.4f, "heartbroken" to 3.1f,
            "down" to 1.8f, "hopeless" to 2.9f, "grief" to 2.8f, "depressed" to 2.8f,
            "miserable" to 2.8f, "hurt" to 2.0f, "disappointed" to 2.2f, "low" to 1.8f,
            "tears" to 2.5f, "heavy" to 1.7f, "failed" to 2.1f
        ),
        EmotionType.ANGER to mapOf(
            "angry" to 3.0f, "mad" to 2.5f, "furious" to 3.1f, "frustrated" to 2.6f,
            "annoyed" to 2.2f, "irritated" to 2.3f, "unfair" to 2.1f, "hate" to 2.4f,
            "resent" to 2.4f, "rage" to 3.0f, "fed up" to 2.6f
        ),
        EmotionType.FEAR to mapOf(
            "scared" to 2.9f, "afraid" to 2.8f, "terrified" to 3.2f, "fear" to 2.7f,
            "frightened" to 2.8f, "dread" to 2.6f, "unsafe" to 2.7f, "phobia" to 2.4f
        ),
        EmotionType.HAPPINESS to mapOf(
            "happy" to 2.8f, "good day" to 3.0f, "great day" to 3.1f, "grateful" to 2.6f,
            "thankful" to 2.5f, "joy" to 2.9f, "peaceful" to 2.4f, "calm" to 2.1f,
            "glad" to 2.2f, "relieved" to 2.3f, "proud" to 2.5f, "smile" to 2.2f,
            "wonderful" to 2.7f, "blessed" to 2.4f, "better" to 1.6f
        ),
        EmotionType.EXCITEMENT to mapOf(
            "excited" to 3.1f, "thrilled" to 3.0f, "can't wait" to 2.8f, "amazing" to 2.4f,
            "awesome" to 2.4f, "pumped" to 2.7f, "energized" to 2.5f, "looking forward" to 2.4f,
            "yay" to 2.3f
        ),
        EmotionType.CONFUSION to mapOf(
            "confused" to 2.9f, "lost" to 2.1f, "unsure" to 2.4f, "don't know" to 2.0f,
            "dont know" to 2.0f, "torn" to 2.2f, "uncertain" to 2.5f, "mixed feelings" to 2.8f,
            "conflicted" to 2.6f, "make sense" to 1.8f
        )
    )

    fun detectCrisis(text: String): Boolean {
        val lower = text.lowercase()
        return crisisPhrases.any { lower.contains(it) }
    }

    fun classify(text: String, sourceLabel: String = "On-Device NLP Engine"): EmotionDetectionResult {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) {
            return EmotionDetectionResult(
                emotion = EmotionType.NEUTRAL,
                confidence = 0.65f,
                explanation = "No text cues detected yet — marked as Neutral.",
                isCrisisDetected = false,
                sourceLabel = sourceLabel
            )
        }

        val lower = trimmed.lowercase()
        val isCrisis = detectCrisis(lower)
        val tokens = lower.replace(Regex("[^a-z0-9'\\s]"), " ")
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }

        val scores = EmotionType.entries.associateWith { 0f }.toMutableMap()
        val matchedCues = mutableMapOf<EmotionType, MutableList<String>>()

        // Special high-signal phrases for common wellness expressions
        if (lower.contains("not doing enough") || lower.contains("aren't doing enough") || lower.contains("not good enough")) {
            scores[EmotionType.STRESS] = (scores[EmotionType.STRESS] ?: 0f) + 2.2f
            scores[EmotionType.SADNESS] = (scores[EmotionType.SADNESS] ?: 0f) + 1.8f
            matchedCues.getOrPut(EmotionType.STRESS) { mutableListOf() }.add("self-pressure ('not enough')")
        }

        for ((emotion, phraseWeights) in lexicons) {
            for ((phrase, baseWeight) in phraseWeights) {
                if (phrase.contains(" ")) {
                    if (lower.contains(phrase)) {
                        scores[emotion] = (scores[emotion] ?: 0f) + baseWeight
                        matchedCues.getOrPut(emotion) { mutableListOf() }.add("'$phrase'")
                    }
                } else {
                    tokens.forEachIndexed { idx, token ->
                        if (token == phrase) {
                            val prev = if (idx > 0) tokens[idx - 1] else ""
                            val prev2 = if (idx > 1) tokens[idx - 2] else ""
                            val hasNegation = prev in negations || prev2 in negations
                            val hasIntensifier = prev in intensifiers
                            if (hasNegation) {
                                // Invert positive words toward sadness/confusion when negated (e.g. "not happy")
                                if (emotion == EmotionType.HAPPINESS || emotion == EmotionType.EXCITEMENT) {
                                    scores[EmotionType.SADNESS] = (scores[EmotionType.SADNESS] ?: 0f) + 1.8f
                                    matchedCues.getOrPut(EmotionType.SADNESS) { mutableListOf() }.add("'not $phrase'")
                                }
                            } else {
                                val weight = if (hasIntensifier) baseWeight * 1.3f else baseWeight
                                scores[emotion] = (scores[emotion] ?: 0f) + weight
                                matchedCues.getOrPut(emotion) { mutableListOf() }.add("'$phrase'")
                            }
                        }
                    }
                }
            }
        }

        val nonNeutralBest = scores.filterKeys { it != EmotionType.NEUTRAL }
            .maxByOrNull { it.value }

        val topEmotion: EmotionType
        val confidence: Float
        val explanation: String

        if (nonNeutralBest == null || nonNeutralBest.value <= 0.4f) {
            topEmotion = if (isCrisis) EmotionType.SADNESS else EmotionType.NEUTRAL
            confidence = if (isCrisis) 0.88f else 0.72f
            explanation = if (isCrisis) {
                "Detected urgent emotional distress signals. MindMitra prioritizes your safety right now."
            } else {
                "Tone appears steady or reflective without strong single-emotion keywords. Feel free to adjust if another label fits better."
            }
        } else {
            topEmotion = nonNeutralBest.key
            val totalScore = scores.values.sum().coerceAtLeast(1f)
            val rawRatio = nonNeutralBest.value / totalScore
            // Soft-calibrated confidence between 0.58 and 0.96
            val sigmoidBoost = 1f / (1f + exp(-(nonNeutralBest.value - 1.5f)))
            confidence = ((rawRatio * 0.45f) + (sigmoidBoost * 0.55f)).coerceIn(0.56f, 0.96f)

            val cues = matchedCues[topEmotion]?.distinct()?.take(3).orEmpty()
            val cueText = if (cues.isNotEmpty()) {
                "based on cues like ${cues.joinToString(", ")}"
            } else {
                "based on the phrasing of your message"
            }
            val pct = (confidence * 100).toInt()
            explanation = "Detected ${topEmotion.displayName} ($pct% confidence) $cueText. This is a supportive reflection, not a clinical diagnosis."
        }

        return EmotionDetectionResult(
            emotion = topEmotion,
            confidence = confidence,
            explanation = explanation,
            isCrisisDetected = isCrisis,
            sourceLabel = sourceLabel
        )
    }
}
