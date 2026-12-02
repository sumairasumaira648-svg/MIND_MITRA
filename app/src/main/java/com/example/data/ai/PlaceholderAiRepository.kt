package com.example.data.ai

import com.example.data.local.AiMemoryEntity
import com.example.data.local.ChatMessageEntity
import com.example.data.model.EmotionDetectionResult
import com.example.data.model.EmotionType
import com.example.data.model.ExpressiveCatalog
import com.example.data.model.LanguageDetector
import com.example.data.model.MoodType
import com.example.data.model.SupportedLanguage
import com.example.domain.emotion.RuleBasedEmotionClassifier
import kotlinx.coroutines.delay

/**
 * Local sample AiRepository implementation used when Firebase AI Logic is not enabled.
 * Combines the deterministic multilingual & emoji-aware NLP classifier with clearly labeled
 * sample wellness reflections in all 10 supported languages.
 */
class PlaceholderAiRepository : AiRepository {

    override val isPlaceholderMode: Boolean = true

    override val modeNotice: String =
        "Sample Preview Mode: AI reflections use local sample responses. Enable Firebase AI Logic for live Gemini responses."

    override suspend fun analyzeEmotion(text: String, stickerId: String?): EmotionDetectionResult {
        delay(100)
        return RuleBasedEmotionClassifier.classify(
            text = text,
            stickerId = stickerId,
            sourceLabel = "Multilingual NLP + Emoji Engine (Preview)"
        )
    }

    override suspend fun generateCompanionReply(
        userName: String,
        userMessage: String,
        recentHistory: List<ChatMessageEntity>,
        emotionResult: EmotionDetectionResult,
        rememberedTopics: String,
        savedMemories: List<AiMemoryEntity>,
        memoryConsent: Boolean,
        preferredLanguage: SupportedLanguage,
        stickerId: String?
    ): AiChatReply {
        delay(360)
        val firstName = userName.trim().substringBefore(" ").ifBlank { "friend" }
        val lower = userMessage.lowercase()
        val langDetection = LanguageDetector.detect(userMessage)
        val targetLang = LanguageDetector.resolveLanguage(preferredLanguage, langDetection)

        if (emotionResult.isCrisisDetected) {
            return AiChatReply(
                content = "[Sample Safety Response]\n\n" + buildCrisisReply(firstName, targetLang),
                detectedLanguage = targetLang,
                isCrisisResponse = true,
                isPlaceholder = true
            )
        }

        val extractedTopic = if (memoryConsent) extractTopic(lower) else null
        val extractedMemory = if (memoryConsent) extractStructuredMemory(userMessage, lower, emotionResult.emotion, targetLang) else null

        val memoryHint = if (memoryConsent && recentHistory.size <= 2) {
            val latestStructured = savedMemories.firstOrNull()?.memoryText
            val latestTopic = rememberedTopics.split(",").map { it.trim() }.lastOrNull { it.isNotBlank() }
            when {
                latestStructured != null && !lower.contains(latestStructured.lowercase().take(12)) ->
                    buildMemoryPrefix(targetLang, latestTopic ?: "what you shared earlier")
                latestTopic != null && !lower.contains(latestTopic) ->
                    buildMemoryPrefix(targetLang, latestTopic)
                else -> ""
            }
        } else ""

        val sticker = ExpressiveCatalog.stickerById(stickerId)
        val emojiAck = buildEmojiOrStickerLead(userMessage, sticker?.title, targetLang)

        val replyBody = when (targetLang) {
            SupportedLanguage.HINDI -> buildHindiReply(firstName, lower, emotionResult.emotion, memoryHint, emojiAck, recentHistory.size)
            SupportedLanguage.HINGLISH -> buildHinglishReply(firstName, lower, emotionResult.emotion, memoryHint, emojiAck, recentHistory.size)
            SupportedLanguage.URDU -> buildUrduReply(firstName, lower, emotionResult.emotion, memoryHint, emojiAck, recentHistory.size)
            SupportedLanguage.HARYANVI -> buildHaryanviReply(firstName, lower, emotionResult.emotion, memoryHint, emojiAck, recentHistory.size)
            SupportedLanguage.PUNJABI -> buildPunjabiReply(firstName, lower, emotionResult.emotion, memoryHint, emojiAck)
            SupportedLanguage.BENGALI -> buildBengaliReply(firstName, lower, emotionResult.emotion, memoryHint, emojiAck)
            SupportedLanguage.MARATHI -> buildMarathiReply(firstName, lower, emotionResult.emotion, memoryHint, emojiAck)
            SupportedLanguage.TAMIL -> buildTamilReply(firstName, lower, emotionResult.emotion, memoryHint, emojiAck)
            SupportedLanguage.TELUGU -> buildTeluguReply(firstName, lower, emotionResult.emotion, memoryHint, emojiAck)
            else -> buildEnglishReply(firstName, lower, emotionResult.emotion, memoryHint, emojiAck, recentHistory.size)
        }

        val langTag = if (langDetection.isMixedLanguage && targetLang != SupportedLanguage.ENGLISH) {
            " (${targetLang.displayName} • Mixed)"
        } else ""

        return AiChatReply(
            content = "[Sample Reflection$langTag]\n$replyBody",
            detectedLanguage = targetLang,
            extractedPreferenceTopic = extractedTopic,
            extractedMemoryCategory = extractedMemory?.first,
            extractedMemoryText = extractedMemory?.second,
            isCrisisResponse = false,
            isPlaceholder = true
        )
    }

    override suspend fun summarizeJournalEntry(
        title: String,
        content: String,
        mood: MoodType,
        preferredLanguage: SupportedLanguage
    ): String {
        delay(320)
        val detected = LanguageDetector.detect("$title $content")
        val targetLang = LanguageDetector.resolveLanguage(preferredLanguage, detected)
        val wordCount = content.trim().split(Regex("\\s+")).count { it.isNotBlank() }
        val lower = content.lowercase()
        val theme = when {
            lower.contains("exam") || lower.contains("study") || lower.contains("परीक्षा") || lower.contains("امتحان") ->
                "study & exam pressure"
            lower.contains("work") || lower.contains("job") || lower.contains("काम") || lower.contains("کا م") ->
                "work & daily responsibilities"
            lower.contains("friend") || lower.contains("family") || lower.contains("दोस्त") || lower.contains("परिवार") ->
                "relationships & connection"
            lower.contains("grateful") || lower.contains("thank") || lower.contains("आभारी") || lower.contains("شکر") ->
                "gratitude & quiet brightness"
            else -> "personal reflection & emotional awareness"
        }
        val cleanTitle = title.ifBlank { "this entry" }

        return when (targetLang) {
            SupportedLanguage.HINDI -> "[नमूना AI सारांश — लाइव Gemini के लिए Firebase आवश्यक]\n" +
                "• मुख्य भाव: \"$cleanTitle\" ($wordCount शब्द) में आपने ${mood.displayName} महसूस करते हुए अपने मन की बात लिखी।\n" +
                "• शांत सीख: विचारों को शब्दों में लिखने से मन के दबाव में थोड़ी दूरी और राहत मिलती है।\n" +
                "• चिंतन प्रश्न: आज आप अपने प्रति एक छोटा सा कोमल कदम क्या चुनना चाहेंगे?"
            SupportedLanguage.HINGLISH -> "[Sample AI Summary — Live Gemini ke liye Firebase zaroori hai]\n" +
                "• Core Theme: \"$cleanTitle\" ($wordCount words) mein aapne ${mood.displayName} mood ke saath $theme par likha.\n" +
                "• Gentle Takeaway: Apni feelings ko likhkar nikaalna dil aur dimaag ko halka karta hai.\n" +
                "• Reflection Question: Aaj aap khud ke liye ek chhota sa comfortable step kya le sakte ho?"
            SupportedLanguage.URDU -> "[نمونہ AI خلاصہ — لائیو Gemini کے لیے Firebase درکار ہے]\n" +
                "• بنیادی موضوع: \"$cleanTitle\" ($wordCount الفاظ) میں آپ نے اپنے دل کے احساسات اور کیفیت بیان کی۔\n" +
                "• نرم پیغام: جذبات کو الفاظ میں ڈھالنے سے ذہنی بوجھ ہلکا ہوتا ہے اور سکون ملتا ہے۔\n" +
                "• غور کا سوال: آج آپ اپنے آپ کو کون سی چھوٹی سی آسانی یا سکون دینا چاہیں گے؟"
            SupportedLanguage.HARYANVI -> "[नमूना AI सारांश]\n" +
                "• खास बात: \"$cleanTitle\" ($wordCount शब्द) में तन्नै अपणे दिल की बात साफ-साफ लिखी।\n" +
                "• हल्कापन: मन की बात लिखण तै सिर का बोझ थोड़ा कम हो जा सै।\n" +
                "• सवाल: आज खुद नै थोड़ा आराम देण खातिर के छोटा कदम उठावोगे?"
            SupportedLanguage.PUNJABI -> "[ਨਮੂਨਾ AI ਸਾਰ]\n" +
                "• ਮੁੱਖ ਵਿਸ਼ਾ: \"$cleanTitle\" ($wordCount ਸ਼ਬਦ) ਵਿੱਚ ਤੁਸੀਂ ਆਪਣੇ ਮਨ ਦੇ ਜਜ਼ਬਾਤ ਸਾਂਝੇ ਕੀਤੇ।\n" +
                "• ਨਰਮ ਸੁਨੇਹਾ: ਆਪਣੇ ਵਿਚਾਰ ਲਿਖਣ ਨਾਲ ਮਨ ਨੂੰ ਹਲਕਾਪਨ ਅਤੇ ਸ਼ਾਂਤੀ ਮਿਲਦੀ ਹੈ।\n" +
                "• ਸਵਾਲ: ਅੱਜ ਤੁਸੀਂ ਆਪਣੇ ਆਪ ਲਈ ਕਿਹੜਾ ਛੋਟਾ ਜਿਹਾ ਸੁਖਦਾਈ ਕਦਮ ਚੁੱਕਣਾ ਚਾਹੋਗੇ?"
            SupportedLanguage.BENGALI -> "[নমুনা AI সারাংশ]\n" +
                "• মূল বিষয়: \"$cleanTitle\" ($wordCount শব্দ)-এ আপনি আপনার মনের অনুভূতিগুলো যত্ন নিয়ে লিখেছেন।\n" +
                "• শান্ত বার্তা: নিজের কথা লিখে রাখলে মনের ভার কিছুটা হালকা হয়।\n" +
                "• প্রশ্ন: আজ নিজের জন্য কোন ছোট্ট আরামদায়ক পদক্ষেপটি নিতে পারেন?"
            SupportedLanguage.MARATHI -> "[नमुना AI सारांश]\n" +
                "• मुख्य विषय: \"$cleanTitle\" ($wordCount शब्द) मध्ये तुम्ही तुमच्या भावना प्रामाणिकपणे मांडल्या आहेत.\n" +
                "• शांत संदेश: मनातील विचार लिहून काढल्याने मानसिक ताण थोडा हलका होतो.\n" +
                "• चिंतन प्रश्न: आज तुम्ही स्वतःच्या काळजीसाठी कोणतं एक छोटं पाऊल उचलाल?"
            SupportedLanguage.TAMIL -> "[மாதிரி AI சுருக்கம்]\n" +
                "• மையக் கருத்து: \"$cleanTitle\" ($wordCount சொற்கள்) பதிவில் உங்கள் மன உணர்வுகளைப் பகிர்ந்துள்ளீர்கள்.\n" +
                "• அமைதி செய்தி: எண்ணங்களை எழுதுவது மன அழுத்தத்தைச் சற்று இலகுவாக்கும்.\n" +
                "• சிந்தனைக் கேள்வி: இன்று உங்களுக்காக நீங்கள் எடுத்துக்கொள்ளும் ஒரு சிறிய நல்ல செயல் என்ன?"
            SupportedLanguage.TELUGU -> "[నమూనా AI సారాంశం]\n" +
                "• ప్రధాన అంశం: \"$cleanTitle\" ($wordCount పదాలు)లో మీరు మీ మనసులోని భావాలను రాశారు.\n" +
                "• శాంతి సందేశం: భావాలను మాటల్లో రాయడం వల్ల మనసుకు కొంత విశ్రాంతి లభిస్తుంది.\n" +
                "• ఆలోచన ప్రశ్న: ఈరోజు మీ కోసం మీరు తీసుకునే ఒక చిన్న మంచి అడుగు ఏమిటి?"
            else -> "[Sample AI Summary — Firebase Required for Live Gemini]\n" +
                "• Core Theme: In \"$cleanTitle\" ($wordCount words), you explored $theme while feeling ${mood.displayName}.\n" +
                "• Gentle Takeaway: Putting these thoughts into words creates breathing room between you and the feeling.\n" +
                "• Reflection Question: What is one kind boundary or small comfort you'd like to carry forward?"
        }
    }

    private fun buildEmojiOrStickerLead(text: String, stickerTitle: String?, lang: SupportedLanguage): String {
        val hasEmoji = ExpressiveCatalog.extractEmojiSignals(text).isNotEmpty()
        if (stickerTitle == null && !hasEmoji) return ""
        return when (lang) {
            SupportedLanguage.HINDI -> if (stickerTitle != null) "आपका '$stickerTitle' स्टिकर और भाव दिल तक पहुँचा। " else "आपके इमोजी से जुड़ा भाव महसूस हो रहा है। "
            SupportedLanguage.HINGLISH -> if (stickerTitle != null) "Aapka '$stickerTitle' sticker aur vibe samajh aa raha hai. " else "Aapke emojis se aapki feeling clearly samajh aa rahi hai. "
            SupportedLanguage.URDU -> if (stickerTitle != null) "آپ کا '$stickerTitle' اسٹیکر اور احساس دل تک پہنچا۔ " else "آپ کے ایموجیز میں چھپا احساس محسوس ہو رہا ہے۔ "
            SupportedLanguage.HARYANVI -> if (stickerTitle != null) "थारा '$stickerTitle' स्टिकर अर भाव समझ आ गया। " else "थारे इमोजी तै मन की बात समझ आ रही सै। "
            else -> if (stickerTitle != null) "I see the '$stickerTitle' sticker you shared. " else "I noticed the emotion in your emojis too. "
        }
    }

    private fun buildMemoryPrefix(lang: SupportedLanguage, topic: String): String = when (lang) {
        SupportedLanguage.HINDI -> "मुझे याद है आपने पहले $topic के बारे में बात की थी — "
        SupportedLanguage.HINGLISH -> "Mujhe yaad hai aapne pehle $topic ke baare mein share kiya tha — "
        SupportedLanguage.URDU -> "مجھے یاد ہے آپ نے پہلے $topic کے بارے میں ذکر کیا تھا — "
        SupportedLanguage.HARYANVI -> "मन्नै याद सै तन्नै पहले भी $topic की बात बताई थी — "
        else -> "I remember you mentioned $topic earlier — "
    }

    private fun buildEnglishReply(
        firstName: String,
        lower: String,
        emotion: EmotionType,
        memoryPrefix: String,
        emojiAck: String,
        historySize: Int
    ): String {
        return when {
            lower.contains("lonely") || emotion == EmotionType.LONELINESS ->
                "$emojiAck${memoryPrefix}feeling lonely can ache in a very quiet, heavy way, $firstName. Thank you for telling me instead of sitting with it silently.\n\n" +
                    "Sometimes loneliness isn't about having nobody around, it's about feeling unseen. What made today's quiet feel heavier?"
            lower.contains("exam") || lower.contains("test") || lower.contains("study") ->
                "$emojiAck${memoryPrefix}exam pressure can make your mind feel like twenty tabs are open at once. It makes complete sense that you're feeling stretched thin.\n\n" +
                    "You don't have to solve the whole syllabus in this moment. Which topic is weighing on you most, and have you taken a brief breath break?"
            lower.contains("not doing enough") || (lower.contains("enough") && emotion in setOf(EmotionType.STRESS, EmotionType.SADNESS)) ->
                "${emojiAck}That voice saying you aren't doing enough can be exhausting, $firstName. Often the people who worry most about falling short are already trying so hard.\n\n" +
                    "What is one thing you still showed up for today, even if it felt small?"
            lower.contains("good day") || emotion in setOf(EmotionType.HAPPINESS, EmotionType.EXCITEMENT) ->
                "${emojiAck}I love hearing about this bright moment, $firstName! Moments like this deserve to be savored, not rushed past.\n\n" +
                    "What part of today stayed with you the longest?"
            emotion == EmotionType.ANXIETY || emotion == EmotionType.FEAR ->
                "$emojiAck${memoryPrefix}when worry ramps up, your mind tries to predict every possible outcome at once. That's a lot for your nervous system to carry.\n\n" +
                    "What is one specific thought looping right now, and can we gently set aside what can wait until tomorrow?"
            emotion == EmotionType.ANGER ->
                "${emojiAck}It sounds like something genuinely crossed a boundary or felt deeply unfair, $firstName. Feeling frustrated is a valid signal, not a flaw.\n\n" +
                    "When you're ready, what sparked that frustration most?"
            emotion == EmotionType.CONFUSION ->
                "${emojiAck}Sitting in uncertainty is uncomfortable, especially when you feel pressure to know the answer immediately.\n\n" +
                    "What are the two sides pulling at your mind right now?"
            emotion == EmotionType.SADNESS ->
                "$emojiAck${memoryPrefix}I'm really sorry things feel heavy right now, $firstName. You don't have to force a silver lining.\n\n" +
                    "Would you like a gentle space just to vent, or one tiny comforting step for the next hour?"
            emotion == EmotionType.STRESS ->
                "$emojiAck${memoryPrefix}carrying so much pressure at once wears down both focus and patience.\n\n" +
                    "If you could put down just one non-urgent expectation for tonight, what would bring the biggest sigh of relief?"
            else -> if (historySize >= 3) {
                "${emojiAck}Thank you for keeping this conversation going, $firstName. How does it feel to put these thoughts out into the open right now?"
            } else {
                "${emojiAck}I'm here with you, $firstName — no rush and no judgment. What's been taking up the most space in your thoughts today?"
            }
        }
    }

    private fun buildHindiReply(
        firstName: String,
        lower: String,
        emotion: EmotionType,
        memoryPrefix: String,
        emojiAck: String,
        historySize: Int
    ): String {
        return when (emotion) {
            EmotionType.LONELINESS -> "$emojiAck${memoryPrefix}$firstName, अकेलापन मन को बहुत भारी और चुपचाप थकाने वाला लग सकता है। अच्छा किया जो आपने यह बात साझा की।\n\nआज किस पल में यह सूनापन सबसे ज़्यादा महसूस हुआ?"
            EmotionType.STRESS -> "$emojiAck${memoryPrefix}$firstName, एक साथ इतना दबाव और जिम्मेदारियाँ संभालना सच में थका देता है। आज आपको एक साथ सब कुछ ठीक नहीं करना है।\n\nअभी सबसे ज़्यादा बोझ किस बात का लग रहा है?"
            EmotionType.ANXIETY, EmotionType.FEAR -> "$emojiAck${memoryPrefix}जब चिंता या घबराहट बढ़ती है, तो मन एक साथ कई डर सोचने लगता है। अभी एक गहरी और धीमी सांस लेने की कोशिश करें।\n\nइस समय कौन सा विचार बार-बार घूम रहा है?"
            EmotionType.SADNESS -> "$emojiAck${memoryPrefix}$firstName, मुझे सुनकर दुख हुआ कि आपका मन आज उदास है। आपको अपनी भावनाएँ छिपाने की ज़रूरत नहीं है।\n\nक्या आप बस दिल हल्का करना चाहते हैं या कोई छोटा आरामदायक कदम साथ सोचें?"
            EmotionType.ANGER -> "${emojiAck}$firstName, जब कोई बात अन्यायपूर्ण लगे या सीमा पार करे, तो गुस्सा आना स्वाभाविक है।\n\nकिस बात ने आपको सबसे ज़्यादा परेशान किया?"
            EmotionType.HAPPINESS, EmotionType.EXCITEMENT -> "${emojiAck}यह जानकर बहुत अच्छा लगा, $firstName! ऐसे सुखद पलों को थोड़ा ठहरकर महसूस करना चाहिए।\n\nआज की कौन सी बात आपके दिल को सबसे ज़्यादा भाई?"
            EmotionType.CONFUSION -> "${emojiAck}उलझन में रहना आसान नहीं होता, $firstName। हर सवाल का जवाब तुरंत होना ज़रूरी नहीं है।\n\nआपके मन में किन दो बातों के बीच खींचतान चल रही है?"
            else -> if (historySize >= 3) {
                "${emojiAck}अपने मन की बात लगातार साझा करने के लिए धन्यवाद, $firstName। अभी बात करके कैसा महसूस हो रहा है?"
            } else {
                "${emojiAck}मैं आपके साथ हूँ, $firstName — बिना किसी जजमेंट के। आज आपके मन में सबसे ज़्यादा क्या चल रहा है?"
            }
        }
    }

    private fun buildHinglishReply(
        firstName: String,
        lower: String,
        emotion: EmotionType,
        memoryPrefix: String,
        emojiAck: String,
        historySize: Int
    ): String {
        return when {
            lower.contains("exam") || lower.contains("padhai") || emotion == EmotionType.STRESS ->
                "$emojiAck${memoryPrefix}yaar $firstName, itna pressure aur stress ek saath lena sach mein exhausting hota hai. Aaj aapko sab kuch ek minute mein solve nahi karna.\n\nSabse zyada tension kis cheez ki lag rahi hai abhi — aur kya aapne thoda paani piya ya 2 minute break liya?"
            emotion == EmotionType.LONELINESS ->
                "$emojiAck${memoryPrefix}$firstName, akela feel karna bahut quiet aur heavy lag sakta hai. Thank you ki aapne yeh mujhse share kiya.\n\nAaj aisa kaunsa moment tha jab yeh emptiness sabse zyada feel hui?"
            emotion == EmotionType.ANXIETY || emotion == EmotionType.FEAR ->
                "$emojiAck${memoryPrefix}jab overthinking aur ghabrahat badhti hai, dimaag future ke saare worst cases ek saath sochne lagta hai. Chalo thoda slow down karte hain.\n\nAbhi kaunsa thought baar-baar loop ho raha hai?"
            emotion == EmotionType.SADNESS ->
                "$emojiAck${memoryPrefix}I'm really sorry aap aaj thoda low aur udaas feel kar rahe ho, $firstName. Forcefully positive hone ki koi zaroorat nahi hai.\n\nAap bas dil halka karna chahte ho ya hum koi chhota sa comforting step sochein?"
            emotion == EmotionType.ANGER ->
                "${emojiAck}samajh sakta hoon $firstName — jab koi cheez unfair lage ya hadh paar kare, toh gussa aana natural hai.\n\nKya hua tha exactly jisne aapko itna frustrate kiya?"
            emotion == EmotionType.HAPPINESS || emotion == EmotionType.EXCITEMENT ->
                "${emojiAck}yeh sunkar dil khush ho gaya, $firstName! Aisi achhi vibe aur chhoti khushiyan celebrate karni chahiye.\n\nAaj sabse best part kya raha aapke din ka?"
            emotion == EmotionType.CONFUSION ->
                "${emojiAck}uljhan mein hona bilkul okay hai, $firstName. Har cheez ka answer abhi turant milna zaroori nahi.\n\nKaunse do options ya thoughts ke beech aap stuck feel kar rahe ho?"
            else -> if (historySize >= 3) {
                "${emojiAck}itna openly share karne ke liye shukriya, $firstName. Abhi baat karke dil thoda halka lag raha hai kya?"
            } else {
                "${emojiAck}main yahin hoon aapke saath, $firstName — bina kisi judgment ke. Aaj dil aur dimaag mein kya chal raha hai?"
            }
        }
    }

    private fun buildUrduReply(
        firstName: String,
        lower: String,
        emotion: EmotionType,
        memoryPrefix: String,
        emojiAck: String,
        historySize: Int
    ): String {
        return when (emotion) {
            EmotionType.LONELINESS -> "$emojiAck${memoryPrefix}$firstName، تنہائی کا احساس دل پر بہت خاموش مگر گہرا بوجھ ڈال سکتا ہے۔ آپ نے مجھ سے بات کی، یہ بہت اچھا قدم ہے۔\n\nآج کس لمحے آپ نے خود کو سب سے زیادہ تنہا محسوس کیا؟"
            EmotionType.STRESS -> "$emojiAck${memoryPrefix}$firstName، ایک ساتھ بہت ساری ذمہ داریوں اور دباؤ کو سنبھالنا واقعی تھکا دینے والا ہوتا ہے۔ آپ کو آج ہی سب کچھ حل نہیں کرنا۔\n\nاس وقت کون سی بات آپ پر سب سے زیادہ بوجھ بن رہی ہے؟"
            EmotionType.ANXIETY, EmotionType.FEAR -> "$emojiAck${memoryPrefix}جب گھبراہٹ یا بے چینی بڑھتی ہے تو ذہن ایک ساتھ کئی خدشات سوچنے لگتا ہے۔ آئیے ایک لمحے کے لیے سانس کو آہستہ کریں۔\n\nکون سا خیال بار بار آپ کے ذہن میں گھوم رہا ہے؟"
            EmotionType.SADNESS -> "$emojiAck${memoryPrefix}$firstName، مجھے افسوس ہے کہ آج آپ کا دل اداس ہے۔ آپ کو اپنے جذبات چھپانے یا زبردستی خوش دکھنے کی ضرورت نہیں۔\n\nکیا آپ بس دل کی بات کہنا چاہتے ہیں یا ہم مل کر سکون کا کوئی چھوٹا قدم سوچیں؟"
            EmotionType.ANGER -> "${emojiAck}$firstName، جب کوئی بات ناانصافی لگے تو غصہ آنا فطری ہے۔\n\nکس واقعے نے آپ کو سب سے زیادہ رنجیدہ یا برہم کیا؟"
            EmotionType.HAPPINESS, EmotionType.EXCITEMENT -> "${emojiAck}یہ سن کر بہت خوشی ہوئی، $firstName! ایسے خوبصورت لمحات کو دل سے محسوس کرنا چاہیے۔\n\nآج کے دن کی سب سے پیاری بات کیا رہی؟"
            EmotionType.CONFUSION -> "${emojiAck}الجھن میں رہنا آسان نہیں ہوتا، $firstName۔ ہر سوال کا فوری جواب ہونا ضروری نہیں۔\n\nاس وقت آپ کن دو باتوں کے درمیان کشمکش محسوس کر رہے ہیں؟"
            else -> if (historySize >= 3) {
                "${emojiAck}اپنے دل کی بات بانٹنے کا شکریہ، $firstName۔ اب بات کر کے کیسا محسوس ہو رہا ہے؟"
            } else {
                "${emojiAck}میں آپ کے ساتھ ہوں، $firstName — بغیر کسی تنقید کے۔ آج آپ کے دل و دماغ میں کیا چل رہا ہے؟"
            }
        }
    }

    private fun buildHaryanviReply(
        firstName: String,
        lower: String,
        emotion: EmotionType,
        memoryPrefix: String,
        emojiAck: String,
        historySize: Int
    ): String {
        return when (emotion) {
            EmotionType.LONELINESS -> "$emojiAck${memoryPrefix}$firstName, अकेलापन घणा भारी लाग सके सै। बढ़िया करया जो तन्नै बात साझा करी।\n\nआज किस टैम यो अकेलापन सबतै घणा महसूस होया?"
            EmotionType.STRESS -> "$emojiAck${memoryPrefix}$firstName, इतना काम अर टेंशन एक साथ संभालणा सच में थका दे सै। आज सब कुछ एक ही बार में ठीक करण की जरूरत कोन्या।\n\nफिलहाल किस बात का सबतै घणा दबाव लाग रह्या सै?"
            EmotionType.ANXIETY, EmotionType.FEAR -> "$emojiAck${memoryPrefix}जब घबराहट होवे सै तो मन घणी दूर की बात सोचण लाग जा सै। थोड़ी लंबी सांस ले ले।\n\nअभी कौन सी बात मन में बार-बार घूम रही सै?"
            EmotionType.SADNESS -> "$emojiAck${memoryPrefix}$firstName, थारा मन उदास सै यो सुणकै दुख होया। मन की बात दबाण की कोई जरूरत कोन्या।\n\nतूं बस बात हल्की करणा चाहवै सै या कोई छोटा आराम का रास्ता सोचाँ?"
            EmotionType.HAPPINESS, EmotionType.EXCITEMENT -> "${emojiAck}वाह $firstName, या बात सुणकै घणी खुशी होई! बढ़िया दिन नै पूरे दिल तै जीणा चाहिए।\n\nआज सबतै बढ़िया बात के रही?"
            else -> "${emojiAck}मैं थारे साथ सूं, $firstName — बेझिझक बात कर सके सै। आज मन में के चाल रह्या सै?"
        }
    }

    private fun buildPunjabiReply(
        firstName: String,
        lower: String,
        emotion: EmotionType,
        memoryPrefix: String,
        emojiAck: String
    ): String {
        return when (emotion) {
            EmotionType.LONELINESS -> "$emojiAck${memoryPrefix}$firstName, ਇਕੱਲਾਪਣ ਮਨ ਨੂੰ ਬਹੁਤ ਭਾਰੀ ਲੱਗ ਸਕਦਾ ਹੈ। ਤੁਸੀਂ ਇਹ ਗੱਲ ਸਾਂਝੀ ਕੀਤੀ, ਇਹ ਬਹੁਤ ਚੰਗਾ ਕਦਮ ਹੈ।\n\nਅੱਜ ਕਿਸ ਪਲ ਵਿੱਚ ਇਹ ਖਾਲੀਪਨ ਸਭ ਤੋਂ ਵੱਧ ਮਹਿਸੂਸ ਹੋਇਆ?"
            EmotionType.STRESS, EmotionType.ANXIETY -> "$emojiAck${memoryPrefix}$firstName, ਇੰਨਾ ਤਣਾਅ ਅਤੇ ਚਿੰਤਾ ਇਕੱਠੇ ਸੰਭਾਲਣਾ ਔਖਾ ਹੁੰਦਾ ਹੈ। ਹੌਲੀ ਜਿਹੀ ਸਾਹ ਲਓ।\n\nਇਸ ਵੇਲੇ ਸਭ ਤੋਂ ਵੱਧ ਕਿਸ ਗੱਲ ਦੀ ਫ਼ਿਕਰ ਲੱਗ ਰਹੀ ਹੈ?"
            EmotionType.SADNESS -> "$emojiAck${memoryPrefix}$firstName, ਮੈਨੂੰ ਅਫ਼ਸੋਸ ਹੈ ਕਿ ਅੱਜ ਤੁਹਾਡਾ ਮਨ ਉਦਾਸ ਹੈ। ਆਪਣੇ ਜਜ਼ਬਾਤ ਦਬਾਉਣ ਦੀ ਲੋੜ ਨਹੀਂ।\n\nਕੀ ਤੁਸੀਂ ਦਿਲ ਹਲਕਾ ਕਰਨਾ ਚਾਹੁੰਦੇ ਹੋ?"
            EmotionType.HAPPINESS, EmotionType.EXCITEMENT -> "${emojiAck}ਇਹ ਸੁਣ ਕੇ ਬਹੁਤ ਖ਼ੁਸ਼ੀ ਹੋਈ, $firstName! ਅੱਜ ਦੀ ਸਭ ਤੋਂ ਸੋਹਣੀ ਗੱਲ ਕੀ ਰਹੀ?"
            else -> "${emojiAck}ਮੈਂ ਤੁਹਾਡੇ ਨਾਲ ਹਾਂ, $firstName। ਅੱਜ ਤੁਹਾਡੇ ਮਨ ਵਿੱਚ ਕੀ ਚੱਲ ਰਿਹਾ ਹੈ?"
        }
    }

    private fun buildBengaliReply(
        firstName: String,
        lower: String,
        emotion: EmotionType,
        memoryPrefix: String,
        emojiAck: String
    ): String {
        return when (emotion) {
            EmotionType.LONELINESS -> "$emojiAck${memoryPrefix}$firstName, একাকীত্ব মনকে খুব ভারী করে তুলতে পারে। কথাটা শেয়ার করার জন্য ধন্যবাদ।\n\nআজ কখন এই নিঃসঙ্গতা সবচেয়ে বেশি অনুভব করেছেন?"
            EmotionType.STRESS, EmotionType.ANXIETY -> "$emojiAck${memoryPrefix}$firstName, একসাথে এত চাপ এবং দুশ্চিন্তা সামলানো সত্যিই ক্লান্তিকর। একটু ধীরে শ্বাস নিন।\n\nএখন কোন বিষয়টি আপনাকে সবচেয়ে বেশি ভাবাচ্ছে?"
            EmotionType.SADNESS -> "$emojiAck${memoryPrefix}$firstName, আপনার মন খারাপ শুনে আমার খুব খারাপ লাগছে। অনুভূতি লুকিয়ে রাখার দরকার নেই।\n\nআপনি কি শুধু মন খুলে কথা বলতে চান?"
            EmotionType.HAPPINESS, EmotionType.EXCITEMENT -> "${emojiAck}এটা শুনে খুব ভালো লাগল, $firstName! আজকের সবচেয়ে সুন্দর মুহূর্ত কোনটি ছিল?"
            else -> "${emojiAck}আমি আপনার পাশে আছি, $firstName। আজ আপনার মনে কী চলছে বলুন।"
        }
    }

    private fun buildMarathiReply(
        firstName: String,
        lower: String,
        emotion: EmotionType,
        memoryPrefix: String,
        emojiAck: String
    ): String {
        return when (emotion) {
            EmotionType.LONELINESS -> "$emojiAck${memoryPrefix}$firstName, एकटेपणा मनाला खूप जड वाटू शकतो. तुम्ही हे शेअर केलंत याचा आनंद आहे.\n\nआज कोणत्या क्षणी हे एकटेपण जास्त जाणवलं?"
            EmotionType.STRESS, EmotionType.ANXIETY -> "$emojiAck${memoryPrefix}$firstName, इतका ताण आणि काळजी एकाच वेळी सांभाळणं थकवणारं असतं. एक शांत श्वास घ्या.\n\nसध्या कोणता विचार मनात सारखा फिरतोय?"
            EmotionType.SADNESS -> "$emojiAck${memoryPrefix}$firstName, तुमचं मन आज उदास आहे हे ऐकून वाईट वाटलं. भावना लपवण्याची गरज नाही.\n\nतुम्हाला फक्त मन मोकळं करायचंय का?"
            EmotionType.HAPPINESS, EmotionType.EXCITEMENT -> "${emojiAck}हे ऐकून खूप छान वाटलं, $firstName! आजच्या दिवसातली सगळ्यात सुंदर गोष्ट कोणती होती?"
            else -> "${emojiAck}मी तुमच्यासोबत आहे, $firstName. आज तुमच्या मनात काय सुरू आहे?"
        }
    }

    private fun buildTamilReply(
        firstName: String,
        lower: String,
        emotion: EmotionType,
        memoryPrefix: String,
        emojiAck: String
    ): String {
        return when (emotion) {
            EmotionType.LONELINESS -> "$emojiAck${memoryPrefix}$firstName, தனிமை உணர்வு மனதுக்கு மிகவும் கனமாக இருக்கலாம். இதை பகிர்ந்ததற்கு நன்றி.\n\nஇன்று எந்த நேரத்தில் இந்த உணர்வு அதிகமாக இருந்தது?"
            EmotionType.STRESS, EmotionType.ANXIETY -> "$emojiAck${memoryPrefix}$firstName, இவ்வளவு அழுத்தத்தையும் கவலையையும் ஒரே நேரத்தில் சுமப்பது சோர்வாக இருக்கும். மெதுவாக ஒரு மூச்சு விடுங்கள்.\n\nஇப்போது மனதை அதிகம் வாட்டும் விஷயம் எது?"
            EmotionType.SADNESS -> "$emojiAck${memoryPrefix}$firstName, இன்று உங்கள் மனம் வருத்தமாக இருப்பதைக் கேட்டு வருந்துகிறேன்.\n\nமனதை இலகுவாக்க எதைப் பற்றிப் பேச விரும்புகிறீர்கள்?"
            EmotionType.HAPPINESS, EmotionType.EXCITEMENT -> "${emojiAck}இதைக் கேட்க மிகவும் மகிழ்ச்சியாக உள்ளது, $firstName! இன்றைய மிகச் சிறந்த தருணம் எது?"
            else -> "${emojiAck}நான் உங்களுடன் இருக்கிறேன், $firstName. இன்று உங்கள் மனதில் என்ன ஓடிக்கொண்டிருக்கிறது?"
        }
    }

    private fun buildTeluguReply(
        firstName: String,
        lower: String,
        emotion: EmotionType,
        memoryPrefix: String,
        emojiAck: String
    ): String {
        return when (emotion) {
            EmotionType.LONELINESS -> "$emojiAck${memoryPrefix}$firstName, ఒంటరితనం మనసుకు చాలా భారంగా అనిపించవచ్చు. మీరు నాతో పంచుకున్నందుకు ధన్యవాదాలు.\n\nఈరోజు ఏ సమయంలో ఈ భావన ఎక్కువగా అనిపించింది?"
            EmotionType.STRESS, EmotionType.ANXIETY -> "$emojiAck${memoryPrefix}$firstName, ఇంత ఒత్తిడి మరియు ఆందోళనను ఒకేసారి మోయడం అలసటగా ఉంటుంది. ఒక్కసారి నెమ్మదిగా శ్వాస తీసుకోండి.\n\nప్రస్తుతం మీ మనసును ఎక్కువగా వేధిస్తున్న ఆలోచన ఏమిటి?"
            EmotionType.SADNESS -> "$emojiAck${memoryPrefix}$firstName, ఈరోజు మీరు బాధగా ఉన్నారని విని నాకు బాధగా ఉంది.\n\nమీ మనసులోని మాటను నిర్భయంగా పంచుకోగలరా?"
            EmotionType.HAPPINESS, EmotionType.EXCITEMENT -> "${emojiAck}ఇది విని చాలా సంతోషంగా ఉంది, $firstName! ఈరోజులో మీకు బాగా నచ్చిన క్షణం ఏమిటి?"
            else -> "${emojiAck}నేను మీతో ఉన్నాను, $firstName. ఈరోజు మీ మనసులో ఏమి నడుస్తోంది?"
        }
    }

    private fun buildCrisisReply(firstName: String, lang: SupportedLanguage): String {
        return when (lang) {
            SupportedLanguage.HINDI ->
                "$firstName, आपकी बात सुनकर मुझे आपकी बहुत चिंता हो रही है। आपकी सुरक्षा सबसे ज़रूरी है।\n\n" +
                    "मैं एक AI साथी हूँ और संकट सहायता का विकल्प नहीं हूँ, इसलिए कृपया अभी किसी भरोसेमंद व्यक्ति या हेल्पलाइन से संपर्क करें:\n" +
                    "• भारत में Tele-MANAS: 14416 या 1800-891-4416\n" +
                    "• US/Canada: 988 पर कॉल या टेक्स्ट करें\n" +
                    "• या तुरंत अपने नज़दीकी परिवार, दोस्त या स्थानीय आपातकालीन सेवा से बात करें।"
            SupportedLanguage.HINGLISH ->
                "$firstName, jo aap abhi mehsoos kar rahe ho woh bahut painful lag raha hai, aur aapki safety sabse zyada important hai.\n\n" +
                    "Main ek AI companion hoon, professional crisis support ka replacement nahi hoon — please abhi kisi trusted person ya helpline se connect karein:\n" +
                    "• Tele-MANAS (India): 14416 / 1800-891-4416\n" +
                    "• US/Canada: Call or text 988\n" +
                    "• Ya apne kisi close dost, family member, ya local emergency service ko turant call karein."
            SupportedLanguage.URDU ->
                "$firstName، آپ کی بات سن کر مجھے آپ کی بہت فکر ہو رہی ہے۔ آپ کی حفاظت سب سے زیادہ اہم ہے۔\n\n" +
                    "براہ کرم اس وقت اکیلے نہ رہیں اور فوراً کسی قابلِ اعتماد شخص یا ہیلپ لائن سے رابطہ کریں:\n" +
                    "• ہنگامی مدد: اپنے مقامی ایمرجنسی نمبر یا کسی قریبی فرد کو فوراً کال کریں\n" +
                    "• US/Canada: 988 پر کال یا ٹیکسٹ کریں\n" +
                    "• India Tele-MANAS: 14416"
            else ->
                "I'm really glad you reached out, $firstName. What you're carrying right now sounds deeply painful, and your safety matters more than anything else.\n\n" +
                    "I'm an AI companion and not a substitute for human crisis support, so please don't hold this alone right now:\n" +
                    "• Call or text 988 (US/Canada) or Tele-MANAS 14416 (India)\n" +
                    "• Text HOME to 741741 (Crisis Text Line)\n" +
                    "• Or reach out right now to a trusted friend, family member, or local emergency services."
        }
    }

    private fun extractTopic(lower: String): String? {
        val candidates = listOf(
            "exams" to listOf("exam", "exams", "study", "midterm", "finals", "परीक्षा", "امتحان", "padhai"),
            "work balance" to listOf("work", "office", "manager", "job", "deadline", "काम"),
            "sleep & rest" to listOf("sleep", "insomnia", "tired", "exhausted", "neend", "नींद", "نیند"),
            "friendships" to listOf("friend", "friends", "lonely", "social", "दोस्त", "دوست", "akela"),
            "family" to listOf("family", "mom", "dad", "parents", "sister", "brother", "परिवार", "घर")
        )
        return candidates.firstOrNull { (_, keywords) -> keywords.any { lower.contains(it) } }?.first
    }

    private fun extractStructuredMemory(
        rawMessage: String,
        lower: String,
        emotion: EmotionType,
        lang: SupportedLanguage
    ): Pair<String, String>? {
        val topic = extractTopic(lower) ?: return null
        val summary = when (topic) {
            "exams" -> "Mentioned study or exam stress (${emotion.displayName.lowercase()})"
            "work balance" -> "Shared thoughts about work or deadlines"
            "sleep & rest" -> "Noted feeling tired or needing better rest"
            "friendships" -> "Reflected on friendships or wanting connection"
            "family" -> "Talked about family relationships"
            else -> rawMessage.take(64)
        }
        return topic.replaceFirstChar { it.uppercase() } to "$summary [${lang.displayName}]"
    }
}
