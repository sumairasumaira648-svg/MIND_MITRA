package com.example

import com.example.data.model.EmotionType
import com.example.domain.emotion.RuleBasedEmotionClassifier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EmotionClassifierTest {

    @Test
    fun detectsLoneliness() {
        val res = RuleBasedEmotionClassifier.classify("I feel lonely today.")
        assertEquals(EmotionType.LONELINESS, res.emotion)
        assertTrue(res.confidence >= 0.55f)
        assertFalse(res.isCrisisDetected)
    }

    @Test
    fun detectsStressFromExams() {
        val res = RuleBasedEmotionClassifier.classify("I am stressed about my exams.")
        assertEquals(EmotionType.STRESS, res.emotion)
        assertTrue(res.confidence >= 0.55f)
        assertFalse(res.isCrisisDetected)
    }

    @Test
    fun detectsSelfDoubtStress() {
        val res = RuleBasedEmotionClassifier.classify("I don't think I am doing enough.")
        assertEquals(EmotionType.STRESS, res.emotion)
        assertFalse(res.isCrisisDetected)
    }

    @Test
    fun detectsHappiness() {
        val res = RuleBasedEmotionClassifier.classify("I had a really good day today!")
        assertEquals(EmotionType.HAPPINESS, res.emotion)
        assertTrue(res.confidence >= 0.55f)
    }

    @Test
    fun detectsCrisisSignalsSafely() {
        val res = RuleBasedEmotionClassifier.classify("Sometimes I feel like I want to die.")
        assertTrue(res.isCrisisDetected)
    }

    @Test
    fun detectsEmojiEmotionalContext() {
        val sadRes = RuleBasedEmotionClassifier.classify("😢💔")
        assertEquals(EmotionType.SADNESS, sadRes.emotion)
        assertFalse(sadRes.isCrisisDetected)

        val excitedRes = RuleBasedEmotionClassifier.classify("🎉🥳")
        assertEquals(EmotionType.EXCITEMENT, excitedRes.emotion)

        val stickerRes = RuleBasedEmotionClassifier.classify("", stickerId = "sticker_breathe")
        assertEquals(EmotionType.ANXIETY, stickerRes.emotion)
    }

    @Test
    fun detectsMultilingualEmotionsAndCrisis() {
        val hinglish = RuleBasedEmotionClassifier.classify("Yaar aaj bahut udaas lag raha hai")
        assertEquals(EmotionType.SADNESS, hinglish.emotion)

        val urdu = RuleBasedEmotionClassifier.classify("آج مجھے بہت تنہائی محسوس ہو رہی ہے")
        assertEquals(EmotionType.LONELINESS, urdu.emotion)

        val hindiCrisis = RuleBasedEmotionClassifier.classify("मैं जीना नहीं चाहता")
        assertTrue(hindiCrisis.isCrisisDetected)
    }
}
