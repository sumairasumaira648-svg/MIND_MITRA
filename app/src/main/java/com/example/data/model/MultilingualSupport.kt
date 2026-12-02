package com.example.data.model

enum class SupportedLanguage(
    val code: String,
    val displayName: String,
    val nativeName: String,
    val bcp47Tag: String,
    val isRtl: Boolean = false
) {
    AUTO("AUTO", "Auto-detect", "Auto", "en-US", false),
    ENGLISH("ENGLISH", "English", "English", "en-US", false),
    HINDI("HINDI", "Hindi", "हिन्दी", "hi-IN", false),
    HINGLISH("HINGLISH", "Hinglish", "Hinglish", "en-IN", false),
    URDU("URDU", "Urdu", "اردو", "ur-PK", true),
    HARYANVI("HARYANVI", "Haryanvi", "हरियाणवी", "hi-IN", false),
    PUNJABI("PUNJABI", "Punjabi", "ਪੰਜਾਬੀ", "pa-IN", false),
    BENGALI("BENGALI", "Bengali", "বাংলা", "bn-IN", false),
    MARATHI("MARATHI", "Marathi", "मराठी", "mr-IN", false),
    TAMIL("TAMIL", "Tamil", "தமிழ்", "ta-IN", false),
    TELUGU("TELUGU", "Telugu", "తెలుగు", "te-IN", false);

    companion object {
        val selectableLanguages: List<SupportedLanguage>
            get() = entries

        val explicitLanguages: List<SupportedLanguage>
            get() = entries.filter { it != AUTO }

        fun fromCode(code: String?): SupportedLanguage {
            return entries.firstOrNull {
                it.code.equals(code, ignoreCase = true) ||
                    it.displayName.equals(code, ignoreCase = true)
            } ?: AUTO
        }
    }
}

data class LanguageDetectionResult(
    val primaryLanguage: SupportedLanguage,
    val isMixedLanguage: Boolean = false,
    val secondaryLanguage: SupportedLanguage? = null
)

object LanguageDetector {

    private val marathiScriptMarkers = setOf(
        "मी", "मला", "माझं", "माझे", "माझी", "तुम्ही", "आहे", "आहेत", "नाही", "कसे", "कसं",
        "खूप", "वाटते", "वाटतं", "काय", "बरं", "झालं", "होतं", "त्रास", "काळजी", "एकटेपणा", "आनंद"
    )

    private val haryanviScriptMarkers = setOf(
        "म्हारा", "म्हारी", "म्हारे", "तन्नै", "मन्नै", "थारा", "थारी", "घणा", "घणी",
        "सै", "बढ़िया", "रोला", "बहोत", "छोरा", "छोरी", "के हाल", "लागै", "बता दे"
    )

    private val haryanviRomanMarkers = setOf(
        "tane", "tannai", "manne", "mannai", "mhara", "mhari", "mhare", "thara", "thari",
        "ghana", "ghani", "ghano", "ke hoya", "ke haal", "haal sai", "badhiya sai",
        "bhaiya", "tau", "chhora", "chhori", "laage", "rahe sai", "karu sai"
    )

    private val hinglishRomanMarkers = setOf(
        "mujhe", "mujhko", "mera", "meri", "mere", "aaj", "bahut", "bohot", "bht", "yaar",
        "kya", "kaise", "kaisa", "kaisi", "nahi", "nahin", "nhi", "haan", "han", "hoon", "hu",
        "hai", "hain", "kar", "raha", "rahi", "rahe", "lag", "mann", "dil", "udaas", "udas",
        "khush", "pareshan", "thak", "neend", "dost", "ghar", "padhai", "samajh", "chinta",
        "dukh", "darr", "gussa", "akela", "akeli", "shukriya", "theek", "thik", "acha", "accha",
        "achha", "zindagi", "pyaar", "bura", "koi", "kuch", "sab", "bas", "abhi", "kal",
        "exam ka", "tension ho", "feel kar", "baat", "sun", "bata", "dil se", "thoda", "zyada"
    )

    private val romanUrduMarkers = setOf(
        "shukriya", "meharbani", "pareshan", "udaas", "dil", "sukoon", "khuda", "allah",
        "tabiyat", "behtar", "tanhai", "tanha", "ghabrahat", "khushi", "mohabbat", "yaad"
    )

    fun detect(text: String): LanguageDetectionResult {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) {
            return LanguageDetectionResult(SupportedLanguage.ENGLISH, false)
        }

        var arabicCount = 0
        var devanagariCount = 0
        var gurmukhiCount = 0
        var bengaliCount = 0
        var tamilCount = 0
        var teluguCount = 0
        var latinCount = 0

        for (ch in trimmed) {
            val code = ch.code
            when {
                code in 0x0600..0x06FF || code in 0x0750..0x077F || code in 0xFB50..0xFDFF || code in 0xFE70..0xFEFF ->
                    arabicCount++
                code in 0x0900..0x097F -> devanagariCount++
                code in 0x0A00..0x0A7F -> gurmukhiCount++
                code in 0x0980..0x09FF -> bengaliCount++
                code in 0x0B80..0x0BFF -> tamilCount++
                code in 0x0C00..0x0C7F -> teluguCount++
                ch in 'a'..'z' || ch in 'A'..'Z' -> latinCount++
            }
        }

        val indicMax = maxOf(arabicCount, devanagariCount, gurmukhiCount, bengaliCount, tamilCount, teluguCount)
        val hasLatinWords = Regex("[a-zA-Z]{2,}").containsMatchIn(trimmed)

        if (indicMax > 0) {
            val primary = when (indicMax) {
                arabicCount -> SupportedLanguage.URDU
                gurmukhiCount -> SupportedLanguage.PUNJABI
                bengaliCount -> SupportedLanguage.BENGALI
                tamilCount -> SupportedLanguage.TAMIL
                teluguCount -> SupportedLanguage.TELUGU
                else -> {
                    val tokens = trimmed.split(Regex("\\s+")).toSet()
                    when {
                        tokens.any { it in haryanviScriptMarkers } ||
                            haryanviScriptMarkers.any { trimmed.contains(it) } -> SupportedLanguage.HARYANVI
                        tokens.any { it in marathiScriptMarkers } ||
                            marathiScriptMarkers.any { trimmed.contains(it) } -> SupportedLanguage.MARATHI
                        else -> SupportedLanguage.HINDI
                    }
                }
            }
            val mixed = hasLatinWords && latinCount >= 3
            return LanguageDetectionResult(
                primaryLanguage = primary,
                isMixedLanguage = mixed,
                secondaryLanguage = if (mixed) SupportedLanguage.ENGLISH else null
            )
        }

        val lower = trimmed.lowercase()
        val words = lower.replace(Regex("[^a-z0-9'\\s]"), " ")
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }

        val haryanviScore = haryanviRomanMarkers.count { marker ->
            if (marker.contains(" ")) lower.contains(marker) else marker in words
        }
        if (haryanviScore >= 1) {
            return LanguageDetectionResult(
                primaryLanguage = SupportedLanguage.HARYANVI,
                isMixedLanguage = true,
                secondaryLanguage = SupportedLanguage.ENGLISH
            )
        }

        val hinglishHits = hinglishRomanMarkers.count { marker ->
            if (marker.contains(" ")) lower.contains(marker) else marker in words
        }
        val urduRomanHits = romanUrduMarkers.count { it in words }

        if (hinglishHits >= 1 || urduRomanHits >= 2) {
            val englishCommon = setOf(
                "i", "am", "feel", "feeling", "today", "very", "the", "is", "are", "my",
                "about", "and", "but", "not", "stressed", "happy", "sad", "anxious", "lonely",
                "exam", "exams", "work", "day", "need", "help", "please", "thank", "you", "so"
            )
            val hasEnglishWords = words.any { it in englishCommon }
            return LanguageDetectionResult(
                primaryLanguage = SupportedLanguage.HINGLISH,
                isMixedLanguage = hasEnglishWords,
                secondaryLanguage = if (hasEnglishWords) SupportedLanguage.ENGLISH else null
            )
        }

        return LanguageDetectionResult(
            primaryLanguage = SupportedLanguage.ENGLISH,
            isMixedLanguage = false
        )
    }

    fun resolveLanguage(
        userSelection: SupportedLanguage,
        detected: LanguageDetectionResult
    ): SupportedLanguage {
        return if (userSelection != SupportedLanguage.AUTO) {
            userSelection
        } else {
            if (detected.primaryLanguage == SupportedLanguage.AUTO) SupportedLanguage.ENGLISH
            else detected.primaryLanguage
        }
    }

    fun guidedPromptsFor(language: SupportedLanguage): List<GuidedPrompt> {
        return when (language) {
            SupportedLanguage.HINDI -> listOf(
                GuidedPrompt("smile", "आज आपको किस बात ने मुस्कुराहट दी?", "छोटे से अच्छे पल को भी महसूस करें"),
                GuidedPrompt("express", "ऐसी कौन सी बात है जो आप कहना चाहते हैं?", "अनकहे भावों के लिए एक सुरक्षित जगह"),
                GuidedPrompt("bothering", "अभी मन को क्या बात परेशान कर रही है?", "बिना जज किए अपनी भावना को नाम दें"),
                GuidedPrompt("grateful", "आज आप किस चीज़ के लिए आभारी हैं?", "दिन के एक शांत सहारे से जुड़ें"),
                GuidedPrompt("younger_self", "आप अपने छोटे रूप से क्या कहना चाहेंगे?", "खुद के प्रति थोड़ा स्नेह और धैर्य")
            )
            SupportedLanguage.HINGLISH -> listOf(
                GuidedPrompt("smile", "Aaj kis chhoti baat se aapke chehre par smile aayi?", "Chhote achhe moments ko notice karein"),
                GuidedPrompt("express", "Koi aisi baat jo aap dil se kehna chahte ho?", "Bina judgment ke apni baat likhne ki jagah"),
                GuidedPrompt("bothering", "Abhi sabse zyada kis baat ki tension lag rahi hai?", "Jo bhaari lag raha hai use halka karein"),
                GuidedPrompt("grateful", "Aaj aap kis cheez ke liye thankful feel kar rahe ho?", "Din ke ek positive anchor ko yaad karein"),
                GuidedPrompt("younger_self", "Apne younger self ko aaj kya gentle advice doge?", "Khud ke saath thoda pyaar aur sabr")
            )
            SupportedLanguage.URDU -> listOf(
                GuidedPrompt("smile", "آج کس چھوٹی سی بات نے آپ کو مسکرانے پر مجبور کیا؟", "آج کے ایک روشن لمحے کو محسوس کریں"),
                GuidedPrompt("express", "کون سی بات ہے جو آپ دل کھول کر کہنا چاہتے ہیں؟", "ان کہے جذبات کے لیے ایک محفوظ جگہ"),
                GuidedPrompt("bothering", "اس وقت آپ کے دل کو کون سی بات بوجھل کر رہی ہے؟", "بغیر کسی تنقید کے اپنے احساس کو سمجھیں"),
                GuidedPrompt("grateful", "آج آپ کن نعمتوں یا باتوں کے لیے شکر گزار ہیں؟", "دن کے ایک پرسکون سہارے کو یاد کریں"),
                GuidedPrompt("younger_self", "آپ اپنے بچپن کے خود سے کیا محبت بھری بات کہیں گے؟", "اپنے آپ سے نرمی اور صبر کا سلوک کریں")
            )
            SupportedLanguage.HARYANVI -> listOf(
                GuidedPrompt("smile", "आज किस बात पै थारा मन खुश होया?", "छोटी सी खुशी नै भी महसूस करो"),
                GuidedPrompt("express", "ऐसी के बात सै जो मन में दबी पड़ी सै?", "बेझिझक अपणे मन की लिखो"),
                GuidedPrompt("bothering", "फिलहाल किस बात की घणी चिंता लाग रही सै?", "मन का बोझ थोड़ा हल्का करो"),
                GuidedPrompt("grateful", "आज किस बात का शुक्रिया अदा करना चाहोगे?", "दिन की एक बढ़िया बात याद करो"),
                GuidedPrompt("younger_self", "अपणे छोटे रूप नै आज के समझदारी की बात कहोगे?", "खुद तै थोड़ा प्यार अर धीरज रखो")
            )
            SupportedLanguage.PUNJABI -> listOf(
                GuidedPrompt("smile", "ਅੱਜ ਕਿਹੜੀ ਗੱਲ ਨੇ ਤੁਹਾਨੂੰ ਮੁਸਕਰਾਹਟ ਦਿੱਤੀ?", "ਛੋਟੇ ਜਿਹੇ ਚੰਗੇ ਪਲ ਨੂੰ ਮਹਿਸੂਸ ਕਰੋ"),
                GuidedPrompt("express", "ਕੋਈ ਅਜਿਹੀ ਗੱਲ ਜੋ ਤੁਸੀਂ ਦਿਲੋਂ ਕਹਿਣਾ ਚਾਹੁੰਦੇ ਹੋ?", "ਬਿਨਾਂ ਕਿਸੇ ਝਿਜਕ ਦੇ ਆਪਣੇ ਜਜ਼ਬਾਤ ਲਿਖੋ"),
                GuidedPrompt("bothering", "ਇਸ ਵੇਲੇ ਮਨ ਨੂੰ ਕਿਹੜੀ ਗੱਲ ਪਰੇਸ਼ਾਨ ਕਰ ਰਹੀ ਹੈ?", "ਆਪਣੇ ਭਾਵਾਂ ਨੂੰ ਨਰਮੀ ਨਾਲ ਸਮਝੋ"),
                GuidedPrompt("grateful", "ਅੱਜ ਤੁਸੀਂ ਕਿਸ ਗੱਲ ਲਈ ਸ਼ੁਕਰਗੁਜ਼ਾਰ ਹੋ?", "ਦਿਨ ਦੀ ਇੱਕ ਸ਼ਾਂਤ ਚੰਗਿਆਈ ਨਾਲ ਜੁੜੋ"),
                GuidedPrompt("younger_self", "ਤੁਸੀਂ ਆਪਣੇ ਛੋਟੇ ਰੂਪ ਨੂੰ ਕੀ ਪਿਆਰ ਭਰੀ ਗੱਲ ਕਹੋਗੇ?", "ਆਪਣੇ ਆਪ ਨਾਲ ਸਬਰ ਅਤੇ ਨਰਮੀ ਰੱਖੋ")
            )
            SupportedLanguage.BENGALI -> listOf(
                GuidedPrompt("smile", "আজ কোন ছোট্ট বিষয় আপনাকে হাসিয়েছে?", "দিনের ছোট্ট সুন্দর মুহূর্তটি অনুভব করুন"),
                GuidedPrompt("express", "মনের কোন কথাটি আপনি প্রকাশ করতে চান?", "না বলা অনুভূতির জন্য একটি নিরাপদ স্থান"),
                GuidedPrompt("bothering", "এই মুহূর্তে কোন বিষয়টি আপনার মনকে ভারী করছে?", "বিচার না করে অনুভূতিটিকে নাম দিন"),
                GuidedPrompt("grateful", "আজ আপনি কোন বিষয়ের জন্য কৃতজ্ঞ?", "দিনের একটি শান্ত আশ্রয়ের কথা ভাবুন"),
                GuidedPrompt("younger_self", "আপনার ছোটবেলার নিজেকে আজ কী বলতে চাইবেন?", "নিজের প্রতি একটু মমতা ও ধৈর্য রাখুন")
            )
            SupportedLanguage.MARATHI -> listOf(
                GuidedPrompt("smile", "आज कोणत्या गोष्टीमुळे तुम्हाला हसू आलं?", "छोट्या आनंदाच्या क्षणाची नोंद घ्या"),
                GuidedPrompt("express", "मनातली अशी कोणती गोष्ट तुम्हाला सांगायची आहे?", "मोकळेपणाने व्यक्त होण्यासाठी सुरक्षित जागा"),
                GuidedPrompt("bothering", "सध्या कोणत्या गोष्टीची मनाला काळजी वाटतेय?", "जज न करता भावना समजून घ्या"),
                GuidedPrompt("grateful", "आज तुम्ही कोणत्या गोष्टीबद्दल कृतज्ञ आहात?", "दिवसातील एका शांत आधाराशी जोडून घ्या"),
                GuidedPrompt("younger_self", "तुम्ही तुमच्या लहानपणच्या रूपाला काय सांगाल?", "स्वतःशी थोडा संयम आणि प्रेम बाळगा")
            )
            SupportedLanguage.TAMIL -> listOf(
                GuidedPrompt("smile", "இன்று உங்களைப் புன்னகைக்க வைத்த விஷயம் எது?", "சிறிய மகிழ்ச்சியான தருணத்தையும் கவனியுங்கள்"),
                GuidedPrompt("express", "நீங்கள் மனதில் இருந்து சொல்ல விரும்பும் விஷயம் என்ன?", "தயக்கமின்றி பகிர ஒரு பாதுகாப்பான இடம்"),
                GuidedPrompt("bothering", "இப்போது உங்கள் மனதைக் கவலைப்படுத்துவது எது?", "தீர்ப்பின்றி உங்கள் உணர்வைப் புரிந்துகொள்ளுங்கள்"),
                GuidedPrompt("grateful", "இன்று நீங்கள் எதற்காக நன்றியுடன் இருக்கிறீர்கள்?", "நாளின் அமைதியான நல்ல தருணத்தை நினைவுகூருங்கள்"),
                GuidedPrompt("younger_self", "உங்கள் இளைய வயதுக்கு நீங்கள் என்ன அன்பான வார்த்தை சொல்வீர்கள்?", "உங்களிடமே பொறுமையும் அன்பும் காட்டுங்கள்")
            )
            SupportedLanguage.TELUGU -> listOf(
                GuidedPrompt("smile", "ఈరోజు మిమ్మల్ని నవ్వించిన చిన్న విషయం ఏమిటి?", "చిన్న ఆనంద క్షణాన్ని కూడా గమనించండి"),
                GuidedPrompt("express", "మీరు మనసు విప్పి చెప్పాలనుకుంటున్న విషయం ఏమిటి?", "భావాలను నిస్సంకోచంగా పంచుకునే సురక్షిత స్థలం"),
                GuidedPrompt("bothering", "ఇప్పుడు మీ మనసును బాధిస్తున్న విషయం ఏమిటి?", "తీర్పు లేకుండా మీ భావనను గుర్తించండి"),
                GuidedPrompt("grateful", "ఈరోజు మీరు దేనికి కృతజ్ఞతగా ఉన్నారు?", "రోజులోని ఒక ప్రశాంత విషయాన్ని గుర్తుచేసుకోండి"),
                GuidedPrompt("younger_self", "మీ చిన్నప్పటి రూపానికి మీరు ఏమి ప్రేమగా చెబుతారు?", "మీ పట్ల మీరు ఓర్పుగా, దయగా ఉండండి")
            )
            else -> MindMitraDefaults.guidedPrompts
        }
    }
}
