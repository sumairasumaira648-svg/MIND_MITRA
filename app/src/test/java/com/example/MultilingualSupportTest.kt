package com.example

import com.example.data.model.LanguageDetector
import com.example.data.model.SupportedLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MultilingualSupportTest {

    @Test
    fun detectsAllTenSupportedLanguages() {
        assertEquals(SupportedLanguage.ENGLISH, LanguageDetector.detect("I am feeling calm today.").primaryLanguage)
        assertEquals(SupportedLanguage.HINDI, LanguageDetector.detect("आज मेरा मन बहुत शांत है।").primaryLanguage)
        assertEquals(SupportedLanguage.HINGLISH, LanguageDetector.detect("Aaj mujhe bahut stress feel ho raha hai").primaryLanguage)
        assertEquals(SupportedLanguage.URDU, LanguageDetector.detect("آج میرا دل بہت اداس ہے").primaryLanguage)
        assertEquals(SupportedLanguage.HARYANVI, LanguageDetector.detect("म्हारा मन आज घणा भारी सै").primaryLanguage)
        assertEquals(SupportedLanguage.PUNJABI, LanguageDetector.detect("ਅੱਜ ਮੇਰਾ ਮਨ ਬਹੁਤ ਖੁਸ਼ ਹੈ").primaryLanguage)
        assertEquals(SupportedLanguage.BENGALI, LanguageDetector.detect("আজ আমার মন খুব ভালো আছে").primaryLanguage)
        assertEquals(SupportedLanguage.MARATHI, LanguageDetector.detect("मला आज खूप आनंद वाटतो आहे").primaryLanguage)
        assertEquals(SupportedLanguage.TAMIL, LanguageDetector.detect("இன்று என் மனம் மிகவும் அமைதியாக உள்ளது").primaryLanguage)
        assertEquals(SupportedLanguage.TELUGU, LanguageDetector.detect("ఈరోజు నా మనసు చాలా సంతోషంగా ఉంది").primaryLanguage)
    }

    @Test
    fun urduUsesRightToLeftDirection() {
        assertTrue(SupportedLanguage.URDU.isRtl)
        assertFalse(SupportedLanguage.HINDI.isRtl)
        assertFalse(SupportedLanguage.ENGLISH.isRtl)
    }

    @Test
    fun detectsMixedLanguageConversations() {
        val mixedHindiEnglish = LanguageDetector.detect("मुझे आज exam pressure की वजह से बहुत stress है")
        assertEquals(SupportedLanguage.HINDI, mixedHindiEnglish.primaryLanguage)
        assertTrue(mixedHindiEnglish.isMixedLanguage)

        val hinglish = LanguageDetector.detect("Aaj exam ka stress bahut zyada lag raha hai")
        assertEquals(SupportedLanguage.HINGLISH, hinglish.primaryLanguage)
        assertTrue(hinglish.isMixedLanguage)
    }
}
