package com.example.domain.emotion

import com.example.data.model.EmotionDetectionResult
import com.example.data.model.EmotionType
import com.example.data.model.ExpressiveCatalog
import com.example.data.model.LanguageDetector
import kotlin.math.exp

/**
 * Deterministic on-device multilingual & emoji-aware NLP emotion classifier.
 * Serves both as the NLP feature signal in hybrid analysis and as a full offline fallback.
 * Never presents outputs as clinical diagnoses.
 */
object RuleBasedEmotionClassifier {

    private val crisisPhrases = listOf(
        // English
        "kill myself", "end my life", "want to die", "wanna die", "suicide",
        "self harm", "self-harm", "hurt myself", "cut myself", "better off dead",
        "no reason to live", "end it all", "can't go on", "cannot go on",
        "take my own life", "don't want to wake up",
        // Hinglish / Roman Hindi-Urdu / Haryanvi
        "marna chahta", "marna chahti", "mar jana chahta", "mar jana chahti",
        "khud ko khatam", "khudkushi", "jeene ka mann nahi", "jeene ka man nahi",
        "jeena nahi chahta", "jeena nahi chahti", "jaan de du", "apni jaan",
        // Hindi / Haryanvi / Marathi (Devanagari)
        "मरना चाहता", "मरना चाहती", "आत्महत्या", "खुद को नुकसान", "जीना नहीं चाहता",
        "जान देना", "मरायचं आहे", "जगायची इच्छा नाही",
        // Urdu
        "خودکشی", "مرنا چاہتا", "مرنا چاہتی", "جینا نہیں چاہتا", "اپنی جان",
        // Punjabi
        "ਮਰਨਾ ਚਾਹੁੰਦਾ", "ਖੁਦਕੁਸ਼ੀ", "ਜੀਣਾ ਨਹੀਂ ਚਾਹੁੰਦਾ",
        // Bengali
        "মরতে চাই", "আত্মহত্যা", "বেঁচে থাকতে ইচ্ছে",
        // Tamil
        "சாக வேண்டும்", "தற்கொலை", "வாழ பிடிக்கவில்லை",
        // Telugu
        "చనిపోవాలని", "ఆత్మహత్య", "బతకాలని లేదు"
    )

    private val negations = setOf(
        "not", "never", "don't", "dont", "can't", "cant", "isn't", "isnt", "no", "hardly",
        "nahi", "nahin", "nhi", "mat", "na", "नहीं", "ना", "نہیں", "نا", "नाही", "نہ"
    )

    private val intensifiers = setOf(
        "very", "really", "extremely", "so", "super", "deeply", "totally", "completely", "too",
        "bahut", "bohot", "bht", "ghana", "ghani", "zyada", "बहुत", "घणा", "घणी", "بہت", "ખૂબ", "खूप", "খুব", "ਬਹੁਤ", "ரொம்ப", "చాలా"
    )

    private val lexicons: Map<EmotionType, Map<String, Float>> = mapOf(
        EmotionType.LONELINESS to mapOf(
            "lonely" to 3.0f, "alone" to 2.2f, "isolated" to 2.8f, "left out" to 2.7f,
            "nobody cares" to 3.2f, "no one cares" to 3.2f, "disconnected" to 2.4f,
            "miss someone" to 2.0f, "unseen" to 2.3f, "abandoned" to 2.9f, "empty" to 1.8f,
            "no friends" to 2.8f, "by myself" to 2.0f,
            // Multilingual cues
            "akela" to 2.9f, "akeli" to 2.9f, "akelapan" to 3.0f, "koi nahi hai" to 3.0f,
            "अकेला" to 2.9f, "अकेली" to 2.9f, "अकेलापन" to 3.0f, "एकटे" to 2.8f, "एकटेपणा" to 2.9f,
            "تنہا" to 2.9f, "تنہائی" to 3.0f, "اکیلا" to 2.9f, "اکیلی" to 2.9f,
            "ਇਕੱਲਾ" to 2.9f, "ਇਕੱਲਤਾ" to 3.0f, "একা" to 2.9f, "একাকীত্ব" to 3.0f,
            "தனிமை" to 3.0f, "ஒண்டியாக" to 2.7f, "ఒంటరిగా" to 2.9f, "ఒంటరితనం" to 3.0f
        ),
        EmotionType.STRESS to mapOf(
            "stressed" to 3.0f, "stress" to 2.7f, "exams" to 2.4f, "exam" to 2.2f,
            "deadline" to 2.5f, "deadlines" to 2.6f, "overloaded" to 2.6f, "pressure" to 2.5f,
            "exhausted" to 2.2f, "burnout" to 2.8f, "burnt out" to 2.8f, "too much" to 2.0f,
            "overwhelmed" to 2.6f, "not enough" to 2.2f, "doing enough" to 2.4f, "homework" to 1.9f,
            "workload" to 2.4f, "busy" to 1.5f,
            // Multilingual cues
            "tension" to 2.7f, "dabav" to 2.6f, "thak gaya" to 2.4f, "thak gayi" to 2.4f, "bojh" to 2.5f,
            "तनाव" to 3.0f, "दबाव" to 2.6f, "परीक्षा" to 2.3f, "थक गया" to 2.4f, "ताण" to 2.9f,
            "تناؤ" to 2.9f, "دباؤ" to 2.6f, "امتحان" to 2.3f, "تھکاوٹ" to 2.4f,
            "ਤਣਾਅ" to 2.9f, "ਦਬਾਅ" to 2.6f, "চাপ" to 2.7f, "পরীক্ষা" to 2.3f,
            "மன அழுத்தம்" to 3.0f, "அழுத்தம்" to 2.6f, "ఒత్తిడి" to 3.0f, "పరీక్షలు" to 2.3f
        ),
        EmotionType.ANXIETY to mapOf(
            "anxious" to 3.0f, "anxiety" to 3.0f, "worried" to 2.5f, "worry" to 2.4f,
            "nervous" to 2.4f, "panic" to 3.0f, "panicking" to 3.1f, "overthinking" to 2.7f,
            "restless" to 2.1f, "racing thoughts" to 2.8f, "uneasy" to 2.2f, "tense" to 2.0f,
            "what if" to 1.9f, "spiraling" to 2.6f,
            // Multilingual cues
            "chinta" to 2.7f, "ghabrahat" to 2.9f, "bechain" to 2.6f, "bechaini" to 2.7f, "fikar" to 2.5f,
            "चिंता" to 2.8f, "घबराहट" to 3.0f, "बेचैनी" to 2.7f, "काळजी" to 2.7f,
            "فکر" to 2.5f, "گھبراہٹ" to 3.0f, "بے چینی" to 2.8f, "پریشانی" to 2.6f,
            "ਚਿੰਤਾ" to 2.8f, "ਘਬਰਾਹਟ" to 3.0f, "চিন্তা" to 2.7f, "উদ্বেগ" to 2.9f,
            "பதட்டம்" to 2.9f, "கவலை" to 2.7f, "ఆందోళన" to 2.9f, "కంగారు" to 2.7f
        ),
        EmotionType.SADNESS to mapOf(
            "sad" to 2.8f, "crying" to 2.8f, "cry" to 2.4f, "heartbroken" to 3.1f,
            "down" to 1.8f, "hopeless" to 2.9f, "grief" to 2.8f, "depressed" to 2.8f,
            "miserable" to 2.8f, "hurt" to 2.0f, "disappointed" to 2.2f, "low" to 1.8f,
            "tears" to 2.5f, "heavy" to 1.7f, "failed" to 2.1f,
            // Multilingual cues
            "udaas" to 2.9f, "udas" to 2.9f, "dukh" to 2.7f, "dukhi" to 2.8f, "rona" to 2.6f, "ro raha" to 2.8f,
            "उदास" to 2.9f, "दुखी" to 2.9f, "दुख" to 2.7f, "रोना" to 2.6f, "वाईट" to 2.5f,
            "اداس" to 2.9f, "اداسی" to 3.0f, "غم" to 2.8f, "رونا" to 2.6f, "دکھی" to 2.8f,
            "ਉਦਾਸ" to 2.9f, "ਦੁਖੀ" to 2.8f, "মন খারাপ" to 3.0f, "দুঃখ" to 2.8f, "কান্না" to 2.6f,
            "சோகம்" to 2.9f, "வருத்தம்" to 2.7f, "బాధ" to 2.9f, "విచారం" to 2.8f
        ),
        EmotionType.ANGER to mapOf(
            "angry" to 3.0f, "mad" to 2.5f, "furious" to 3.1f, "frustrated" to 2.6f,
            "annoyed" to 2.2f, "irritated" to 2.3f, "unfair" to 2.1f, "hate" to 2.4f,
            "resent" to 2.4f, "rage" to 3.0f, "fed up" to 2.6f,
            // Multilingual cues
            "gussa" to 2.9f, "chidh" to 2.5f, "naraaz" to 2.5f,
            "गुस्सा" to 3.0f, "नाराज" to 2.5f, "क्रोध" to 2.9f, "राग" to 2.8f,
            "غصہ" to 3.0f, "ناراض" to 2.5f,
            "ਗੁੱਸਾ" to 3.0f, "ਰਾগ" to 2.6f, "রাগ" to 2.9f, "বিরক্ত" to 2.6f,
            "கோபம்" to 3.0f, "எரிச்சல்" to 2.5f, "కోపం" to 3.0f, "విసుగు" to 2.5f
        ),
        EmotionType.FEAR to mapOf(
            "scared" to 2.9f, "afraid" to 2.8f, "terrified" to 3.2f, "fear" to 2.7f,
            "frightened" to 2.8f, "dread" to 2.6f, "unsafe" to 2.7f, "phobia" to 2.4f,
            // Multilingual cues
            "darr" to 2.8f, "dar lag" to 2.8f, "खौफ" to 2.9f, "डर" to 2.9f, "भीती" to 2.9f,
            "خوف" to 2.9f, "ڈر" to 2.9f, "ਡਰ" to 2.9f, "ভয়" to 2.9f,
            "பயம்" to 2.9f, "భయం" to 2.9f
        ),
        EmotionType.HAPPINESS to mapOf(
            "happy" to 2.8f, "good day" to 3.0f, "great day" to 3.1f, "grateful" to 2.6f,
            "thankful" to 2.5f, "joy" to 2.9f, "peaceful" to 2.4f, "calm" to 2.1f,
            "glad" to 2.2f, "relieved" to 2.3f, "proud" to 2.5f, "smile" to 2.2f,
            "wonderful" to 2.7f, "blessed" to 2.4f, "better" to 1.6f,
            // Multilingual cues
            "khush" to 2.9f, "khushi" to 2.9f, "badhiya" to 2.6f, "shukriya" to 2.3f, "sukoon" to 2.7f, "mast" to 2.4f,
            "खुश" to 2.9f, "खुशी" to 2.9f, "बढ़िया" to 2.6f, "आनंद" to 2.8f, "शांत" to 2.3f,
            "خوش" to 2.9f, "خوشی" to 2.9f, "سکون" to 2.7f, "شکریہ" to 2.4f,
            "ਖੁਸ਼" to 2.9f, "ਖੁਸ਼ੀ" to 2.9f, "ਵਧੀਆ" to 2.5f,
            "খুশি" to 2.9f, "আনন্দ" to 2.9f, "ভালো" to 2.3f,
            "மகிழ்ச்சி" to 2.9f, "சந்தோஷம்" to 2.9f, "நன்றி" to 2.4f,
            "సంతోషం" to 2.9f, "ఆనందం" to 2.9f, "ధన్యవాదాలు" to 2.4f
        ),
        EmotionType.EXCITEMENT to mapOf(
            "excited" to 3.1f, "thrilled" to 3.0f, "can't wait" to 2.8f, "amazing" to 2.4f,
            "awesome" to 2.4f, "pumped" to 2.7f, "energized" to 2.5f, "looking forward" to 2.4f,
            "yay" to 2.3f,
            // Multilingual cues
            "utsaah" to 2.7f, "उत्साह" to 2.8f, "उत्साहित" to 2.9f, "परجوش" to 2.8f, "پرجوش" to 2.8f,
            "उत्साही" to 2.8f, "ਉਤਸ਼ਾਹ" to 2.8f, "উৎসাহ" to 2.8f, "உற்சாகம்" to 2.9f, "ఉత్సాహం" to 2.9f
        ),
        EmotionType.CONFUSION to mapOf(
            "confused" to 2.9f, "lost" to 2.1f, "unsure" to 2.4f, "don't know" to 2.0f,
            "dont know" to 2.0f, "torn" to 2.2f, "uncertain" to 2.5f, "mixed feelings" to 2.8f,
            "conflicted" to 2.6f, "make sense" to 1.8f,
            // Multilingual cues
            "samajh nahi" to 2.6f, "uljhan" to 2.8f, "confuse" to 2.6f,
            "उलझन" to 2.8f, "समझ नहीं" to 2.6f, "गोंधळ" to 2.8f,
            "الجھن" to 2.8f, "سمجھ نہیں" to 2.6f, "ਉਲਝਣ" to 2.8f,
            "বিভ্রান্ত" to 2.8f, "குழப்பம்" to 2.8f, "గందరగోళం" to 2.8f
        )
    )

    fun detectCrisis(text: String): Boolean {
        val lower = text.lowercase()
        return crisisPhrases.any { lower.contains(it) }
    }

    fun classify(
        text: String,
        stickerId: String? = null,
        sourceLabel: String = "Multilingual NLP + Emoji Engine"
    ): EmotionDetectionResult {
        val trimmed = text.trim()
        val sticker = ExpressiveCatalog.stickerById(stickerId)
        if (trimmed.isEmpty() && sticker == null) {
            return EmotionDetectionResult(
                emotion = EmotionType.NEUTRAL,
                confidence = 0.65f,
                explanation = "No text cues detected yet — marked as Neutral.",
                isCrisisDetected = false,
                sourceLabel = sourceLabel
            )
        }

        val langDetection = LanguageDetector.detect(trimmed)
        val lower = trimmed.lowercase()
        val isCrisis = detectCrisis(lower)
        val tokens = lower.replace(Regex("[^\\p{L}\\p{N}'\\s]"), " ")
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }

        val scores = EmotionType.entries.associateWith { 0f }.toMutableMap()
        val matchedCues = mutableMapOf<EmotionType, MutableList<String>>()

        // 1. Sticker emotional context
        if (sticker != null) {
            scores[sticker.emotionHint] = (scores[sticker.emotionHint] ?: 0f) + 2.4f
            matchedCues.getOrPut(sticker.emotionHint) { mutableListOf() }.add("sticker '${sticker.title}'")
        }

        // 2. Emoji emotional context
        val emojiSignals = ExpressiveCatalog.extractEmojiSignals(trimmed)
        for ((emoji, emotion, weight) in emojiSignals) {
            scores[emotion] = (scores[emotion] ?: 0f) + weight
            matchedCues.getOrPut(emotion) { mutableListOf() }.add("emoji $emoji")
        }

        // 3. Special high-signal phrases
        if (lower.contains("not doing enough") || lower.contains("aren't doing enough") || lower.contains("not good enough")) {
            scores[EmotionType.STRESS] = (scores[EmotionType.STRESS] ?: 0f) + 2.2f
            scores[EmotionType.SADNESS] = (scores[EmotionType.SADNESS] ?: 0f) + 1.8f
            matchedCues.getOrPut(EmotionType.STRESS) { mutableListOf() }.add("self-pressure ('not enough')")
        }

        // 4. Multilingual lexical matching
        for ((emotion, phraseWeights) in lexicons) {
            for ((phrase, baseWeight) in phraseWeights) {
                if (phrase.contains(" ")) {
                    if (lower.contains(phrase)) {
                        scores[emotion] = (scores[emotion] ?: 0f) + baseWeight
                        matchedCues.getOrPut(emotion) { mutableListOf() }.add("'$phrase'")
                    }
                } else {
                    tokens.forEachIndexed { idx, token ->
                        if (token == phrase || (phrase.any { it.code > 127 } && token.contains(phrase))) {
                            val prev = if (idx > 0) tokens[idx - 1] else ""
                            val prev2 = if (idx > 1) tokens[idx - 2] else ""
                            val hasNegation = prev in negations || prev2 in negations
                            val hasIntensifier = prev in intensifiers
                            if (hasNegation) {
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

        val langNote = if (langDetection.primaryLanguage.code != "ENGLISH") {
            " (${langDetection.primaryLanguage.displayName}${if (langDetection.isMixedLanguage) " mixed" else ""})"
        } else ""

        if (nonNeutralBest == null || nonNeutralBest.value <= 0.4f) {
            topEmotion = if (isCrisis) EmotionType.SADNESS else EmotionType.NEUTRAL
            confidence = if (isCrisis) 0.88f else 0.72f
            explanation = if (isCrisis) {
                "Detected urgent emotional distress signals$langNote. MindMitra prioritizes your safety right now."
            } else {
                "Tone appears steady or reflective$langNote without strong single-emotion keywords. Feel free to adjust if another label fits better."
            }
        } else {
            topEmotion = nonNeutralBest.key
            val totalScore = scores.values.sum().coerceAtLeast(1f)
            val rawRatio = nonNeutralBest.value / totalScore
            val sigmoidBoost = 1f / (1f + exp(-(nonNeutralBest.value - 1.5f)))
            confidence = ((rawRatio * 0.45f) + (sigmoidBoost * 0.55f)).coerceIn(0.56f, 0.96f)

            val cues = matchedCues[topEmotion]?.distinct()?.take(3).orEmpty()
            val cueText = if (cues.isNotEmpty()) {
                "based on cues like ${cues.joinToString(", ")}"
            } else {
                "based on the phrasing of your message"
            }
            val pct = (confidence * 100).toInt()
            explanation = "Detected ${topEmotion.displayName}$langNote ($pct% confidence) $cueText. This is a supportive reflection, not a clinical diagnosis."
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
