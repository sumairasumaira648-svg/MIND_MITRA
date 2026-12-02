package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AiMemoryEntity
import com.example.data.local.ChatMessageEntity
import com.example.data.local.ChatSessionEntity
import com.example.data.local.DailyChallengeEntity
import com.example.data.local.GameProgressEntity
import com.example.data.local.JournalEntryEntity
import com.example.data.local.MoodEntryEntity
import com.example.data.model.EmotionType
import com.example.data.model.MoodType
import com.example.data.model.SupportedLanguage
import com.example.data.model.WellnessSuggestion
import com.example.data.repository.MoodInsights
import com.example.data.repository.WellnessRepository
import com.example.domain.voice.VoiceCallManager
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class WellnessViewModel(
    private val userId: Long,
    private val repository: WellnessRepository,
    val voiceCallManager: VoiceCallManager
) : ViewModel() {

    val aiPlaceholderNotice: String = repository.aiRepository.modeNotice
    val isAiPlaceholderMode: Boolean = repository.aiRepository.isPlaceholderMode

    val chatSessions: StateFlow<List<ChatSessionEntity>> =
        repository.observeChatSessions(userId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _activeSessionId = MutableStateFlow<Long?>(null)
    val activeSessionId: StateFlow<Long?> = _activeSessionId.asStateFlow()

    val activeMessages: StateFlow<List<ChatMessageEntity>> =
        _activeSessionId.flatMapLatest { sessionId ->
            if (sessionId == null) flowOf(emptyList())
            else repository.observeMessages(sessionId, userId)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isSendingMessage = MutableStateFlow(false)
    val isSendingMessage: StateFlow<Boolean> = _isSendingMessage.asStateFlow()

    private val _selectedChatLanguage = MutableStateFlow<SupportedLanguage?>(null)
    val selectedChatLanguage: StateFlow<SupportedLanguage?> = _selectedChatLanguage.asStateFlow()

    val aiMemories: StateFlow<List<AiMemoryEntity>> =
        repository.observeAiMemories(userId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val moodEntries: StateFlow<List<MoodEntryEntity>> =
        repository.observeMoodEntries(userId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todayMood: StateFlow<MoodEntryEntity?> =
        moodEntries.map { list ->
            val todayKey = repository.formatDayKey()
            list.firstOrNull { it.dayKey == todayKey }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val moodInsights: StateFlow<MoodInsights> =
        moodEntries.map { repository.buildMoodInsights(it) }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5000),
                repository.buildMoodInsights(emptyList())
            )

    val journalEntries: StateFlow<List<JournalEntryEntity>> =
        repository.observeJournalEntries(userId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val completedChallengesToday: StateFlow<List<DailyChallengeEntity>> =
        repository.observeCompletedChallengesToday(userId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allCompletedChallenges: StateFlow<List<DailyChallengeEntity>> =
        repository.observeAllCompletedChallenges(userId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val gameStats: StateFlow<List<GameProgressEntity>> =
        repository.observeGameStats(userId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isSummarizingJournal = MutableStateFlow(false)
    val isSummarizingJournal: StateFlow<Boolean> = _isSummarizingJournal.asStateFlow()

    private val _uiMessage = MutableStateFlow<String?>(null)
    val uiMessage: StateFlow<String?> = _uiMessage.asStateFlow()

    // Voice Call states
    private val _voiceTranscriptHistory = MutableStateFlow<List<Pair<Boolean, String>>>(emptyList())
    val voiceTranscriptHistory: StateFlow<List<Pair<Boolean, String>>> = _voiceTranscriptHistory.asStateFlow()

    private val _isVoiceMicMuted = MutableStateFlow(false)
    val isVoiceMicMuted: StateFlow<Boolean> = _isVoiceMicMuted.asStateFlow()

    private val _isVoiceSpeakerMuted = MutableStateFlow(false)
    val isVoiceSpeakerMuted: StateFlow<Boolean> = _isVoiceSpeakerMuted.asStateFlow()

    private val _voiceLastEmotion = MutableStateFlow(EmotionType.NEUTRAL)
    val voiceLastEmotion: StateFlow<EmotionType> = _voiceLastEmotion.asStateFlow()

    private val _voiceCrisisTriggered = MutableStateFlow(false)
    val voiceCrisisTriggered: StateFlow<Boolean> = _voiceCrisisTriggered.asStateFlow()

    fun consumeUiMessage() {
        _uiMessage.value = null
    }

    fun setChatLanguageOverride(language: SupportedLanguage) {
        _selectedChatLanguage.value = language
        voiceCallManager.setLanguage(language)
    }

    fun selectSession(sessionId: Long) {
        _activeSessionId.value = sessionId
    }

    fun startNewSession(initialPrompt: String? = null) {
        viewModelScope.launch {
            val newId = repository.createNewChatSession(userId)
            _activeSessionId.value = newId
            if (!initialPrompt.isNullOrBlank()) {
                sendMessage(initialPrompt)
            }
        }
    }

    fun deleteSession(sessionId: Long) {
        viewModelScope.launch {
            repository.deleteChatSession(sessionId, userId)
            if (_activeSessionId.value == sessionId) {
                _activeSessionId.value = null
            }
        }
    }

    fun sendMessage(text: String, stickerId: String? = null) {
        val trimmed = text.trim()
        if ((trimmed.isEmpty() && stickerId == null) || _isSendingMessage.value) return
        viewModelScope.launch {
            _isSendingMessage.value = true
            try {
                val targetSessionId = _activeSessionId.value ?: repository.createNewChatSession(userId).also {
                    _activeSessionId.value = it
                }
                repository.sendChatMessage(
                    sessionId = targetSessionId,
                    userId = userId,
                    messageText = trimmed,
                    languageOverride = _selectedChatLanguage.value,
                    stickerId = stickerId
                )
                repository.setDailyChallengeCompleted(userId, "ch_kind_check", true)
            } finally {
                _isSendingMessage.value = false
            }
        }
    }

    fun reactToMessage(messageId: Long, reactionEmoji: String?) {
        viewModelScope.launch {
            repository.reactToMessage(messageId, userId, reactionEmoji)
        }
    }

    fun correctMessageEmotion(messageId: Long, correctedEmotion: EmotionType) {
        viewModelScope.launch {
            repository.correctMessageEmotion(messageId, userId, correctedEmotion)
            _uiMessage.value = "Updated emotion reflection to ${correctedEmotion.displayName}."
        }
    }

    // --- Voice Call Actions ---
    fun toggleVoiceMicMute() {
        val next = !_isVoiceMicMuted.value
        _isVoiceMicMuted.value = next
        if (next) {
            voiceCallManager.stopListening()
        }
    }

    fun toggleVoiceSpeakerMute() {
        val next = !_isVoiceSpeakerMuted.value
        _isVoiceSpeakerMuted.value = next
        if (next) {
            voiceCallManager.stopSpeaking()
        }
    }

    fun startVoiceListening(language: SupportedLanguage) {
        if (_isVoiceMicMuted.value) {
            _uiMessage.value = "Microphone is muted — tap unmute to speak."
            return
        }
        voiceCallManager.startListening(language) { spokenText ->
            submitVoiceTurn(spokenText, language)
        }
    }

    fun submitVoiceTurn(spokenText: String, language: SupportedLanguage) {
        val trimmed = spokenText.trim()
        if (trimmed.isEmpty()) return
        _voiceTranscriptHistory.value = (_voiceTranscriptHistory.value + (true to trimmed)).takeLast(12)

        viewModelScope.launch {
            _isSendingMessage.value = true
            try {
                val targetSessionId = _activeSessionId.value ?: repository.createNewChatSession(userId, "Voice Check-In").also {
                    _activeSessionId.value = it
                }
                val aiMsg = repository.sendChatMessage(
                    sessionId = targetSessionId,
                    userId = userId,
                    messageText = trimmed,
                    languageOverride = language
                )
                repository.setDailyChallengeCompleted(userId, "ch_kind_check", true)
                if (aiMsg != null) {
                    val cleanReply = aiMsg.content.replace(Regex("\\[.*?\\]\\n?"), "").trim()
                    _voiceTranscriptHistory.value = (_voiceTranscriptHistory.value + (false to cleanReply)).takeLast(12)
                    _voiceCrisisTriggered.value = aiMsg.isCrisisResponse
                    val detectedEmo = repository.aiRepository.analyzeEmotion(trimmed).emotion
                    _voiceLastEmotion.value = detectedEmo
                    val replyLang = SupportedLanguage.fromCode(aiMsg.detectedLanguage)
                    voiceCallManager.speak(
                        text = cleanReply,
                        language = if (language == SupportedLanguage.AUTO) replyLang else language,
                        isMuted = _isVoiceSpeakerMuted.value
                    )
                }
            } finally {
                _isSendingMessage.value = false
            }
        }
    }

    fun endVoiceCall() {
        voiceCallManager.stopListening()
        voiceCallManager.stopSpeaking()
        _voiceTranscriptHistory.value = emptyList()
        _voiceCrisisTriggered.value = false
    }

    // --- AI Memory ---
    fun deleteAiMemory(memoryId: Long) {
        viewModelScope.launch {
            repository.deleteAiMemory(memoryId, userId)
            _uiMessage.value = "Memory removed."
        }
    }

    fun clearAllMemories() {
        viewModelScope.launch {
            repository.clearAllMemories(userId)
            _uiMessage.value = "All AI memories cleared."
        }
    }

    // --- Mood & Journal ---
    fun logMood(mood: MoodType, note: String) {
        viewModelScope.launch {
            repository.logMood(userId, mood, note)
            repository.setDailyChallengeCompleted(userId, "ch_mood_checkin", true)
            _uiMessage.value = "Recorded feeling ${mood.displayName} for today."
        }
    }

    fun deleteMood(entryId: Long) {
        viewModelScope.launch {
            repository.deleteMoodEntry(entryId, userId)
        }
    }

    fun saveJournalEntry(
        entryId: Long? = null,
        title: String,
        content: String,
        mood: MoodType,
        promptUsed: String? = null,
        language: SupportedLanguage = SupportedLanguage.AUTO,
        onSaved: (Long) -> Unit = {}
    ) {
        if (content.isBlank()) {
            _uiMessage.value = "Please write a few words before saving."
            return
        }
        viewModelScope.launch {
            val savedId = repository.saveJournalEntry(
                userId = userId,
                entryId = entryId,
                title = title,
                content = content,
                mood = mood,
                promptUsed = promptUsed,
                language = language
            )
            _uiMessage.value = "Journal entry saved privately."
            onSaved(savedId)
        }
    }

    fun deleteJournalEntry(entryId: Long) {
        viewModelScope.launch {
            repository.deleteJournalEntry(entryId, userId)
            _uiMessage.value = "Journal entry deleted."
        }
    }

    fun summarizeJournalEntry(entryId: Long) {
        viewModelScope.launch {
            _isSummarizingJournal.value = true
            repository.summarizeJournalEntryOnDemand(entryId, userId)
                .onFailure { err ->
                    _uiMessage.value = err.message ?: "Unable to summarize entry."
                }
            _isSummarizingJournal.value = false
        }
    }

    // --- Smart Wellness Challenges & Play Zone ---
    fun toggleDailyChallenge(challengeId: String, completed: Boolean) {
        viewModelScope.launch {
            repository.setDailyChallengeCompleted(userId, challengeId, completed)
        }
    }

    fun recordPlayZoneWin(
        gameId: String,
        score: Int,
        achievementIds: List<String> = emptyList(),
        relatedChallengeId: String? = null
    ) {
        viewModelScope.launch {
            repository.recordGameResult(userId, gameId, score, achievementIds)
            if (relatedChallengeId != null) {
                repository.setDailyChallengeCompleted(userId, relatedChallengeId, true)
            }
        }
    }

    fun waterMoodGarden() {
        viewModelScope.launch {
            val level = repository.waterMoodGarden(userId)
            _uiMessage.value = "Garden watered! Sanctuary Garden Level $level."
        }
    }

    fun dailySuggestionsFor(todayMood: MoodEntryEntity?): List<WellnessSuggestion> {
        val mood = todayMood?.let { MoodType.fromName(it.mood) }
        return when (mood) {
            MoodType.STRESSED, MoodType.OVERWHELMED, MoodType.ANXIOUS -> listOf(
                WellnessSuggestion(
                    id = "s_breath",
                    title = "4-7-8 Nervous System Reset",
                    description = "Slow your exhale for two minutes to ease physical tension.",
                    category = "Breathing",
                    actionLabel = "Breathe",
                    route = "breathing"
                ),
                WellnessSuggestion(
                    id = "s_voice",
                    title = "Talk It Out by Voice",
                    description = "Have a gentle phone-style voice check-in with MindMitra.",
                    category = "Voice Companion",
                    actionLabel = "Voice Call",
                    route = "voice_call"
                ),
                WellnessSuggestion(
                    id = "s_play",
                    title = "Breath Bubble Float",
                    description = "Play a calming mini-game to unwind tense focus.",
                    category = "Play Zone",
                    actionLabel = "Play",
                    route = "play_zone"
                )
            )
            MoodType.SAD, MoodType.ANGRY -> listOf(
                WellnessSuggestion(
                    id = "s_express",
                    title = "Unfiltered Expression",
                    description = "Write what you wish you could say in your private journal.",
                    category = "Journal",
                    actionLabel = "Open Journal",
                    route = "journal"
                ),
                WellnessSuggestion(
                    id = "s_garden",
                    title = "Nurture Your Mood Garden",
                    description = "Water your peaceful sanctuary plants in Play Zone.",
                    category = "Play Zone",
                    actionLabel = "Garden",
                    route = "play_zone"
                ),
                WellnessSuggestion(
                    id = "s_talk",
                    title = "Supportive Check-In",
                    description = "Share what's weighing on you in any language.",
                    category = "Companion",
                    actionLabel = "Chat",
                    route = "chat"
                )
            )
            else -> listOf(
                WellnessSuggestion(
                    id = "s_gratitude",
                    title = "Anchor a Small Joy",
                    description = "Capture one quiet thing that felt steady or good today.",
                    category = "Journal",
                    actionLabel = "Reflect",
                    route = "journal"
                ),
                WellnessSuggestion(
                    id = "s_play_match",
                    title = "Calm Memory & Word Play",
                    description = "Spend 2 mindful minutes in the Wellness Play Zone.",
                    category = "Play Zone",
                    actionLabel = "Open Games",
                    route = "play_zone"
                ),
                WellnessSuggestion(
                    id = "s_box",
                    title = "Box Breathing Pause",
                    description = "Four steady counts in, hold, out, and rest.",
                    category = "Breathing",
                    actionLabel = "Start",
                    route = "breathing"
                )
            )
        }
    }

    class Factory(
        private val userId: Long,
        private val repository: WellnessRepository,
        private val voiceCallManager: VoiceCallManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return WellnessViewModel(userId, repository, voiceCallManager) as T
        }
    }
}
