package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.ChatMessageEntity
import com.example.data.local.ChatSessionEntity
import com.example.data.local.JournalEntryEntity
import com.example.data.local.MoodEntryEntity
import com.example.data.model.EmotionType
import com.example.data.model.MoodType
import com.example.data.model.WellnessSuggestion
import com.example.data.repository.MoodInsights
import com.example.data.repository.WellnessRepository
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
    private val repository: WellnessRepository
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

    private val _isSummarizingJournal = MutableStateFlow(false)
    val isSummarizingJournal: StateFlow<Boolean> = _isSummarizingJournal.asStateFlow()

    private val _uiMessage = MutableStateFlow<String?>(null)
    val uiMessage: StateFlow<String?> = _uiMessage.asStateFlow()

    fun consumeUiMessage() {
        _uiMessage.value = null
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

    fun sendMessage(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || _isSendingMessage.value) return
        viewModelScope.launch {
            _isSendingMessage.value = true
            try {
                val targetSessionId = _activeSessionId.value ?: repository.createNewChatSession(userId).also {
                    _activeSessionId.value = it
                }
                repository.sendChatMessage(targetSessionId, userId, trimmed)
            } finally {
                _isSendingMessage.value = false
            }
        }
    }

    fun correctMessageEmotion(messageId: Long, correctedEmotion: EmotionType) {
        viewModelScope.launch {
            repository.correctMessageEmotion(messageId, userId, correctedEmotion)
            _uiMessage.value = "Updated emotion reflection to ${correctedEmotion.displayName}."
        }
    }

    fun logMood(mood: MoodType, note: String) {
        viewModelScope.launch {
            repository.logMood(userId, mood, note)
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
                promptUsed = promptUsed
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
                    id = "s_chat",
                    title = "Untangle What's Heavy",
                    description = "Talk through what feels most urgent with MindMitra.",
                    category = "Companion",
                    actionLabel = "Talk it out",
                    route = "chat"
                ),
                WellnessSuggestion(
                    id = "s_journal",
                    title = "Brain-Dump Prompt",
                    description = "Put nagging thoughts onto paper so your mind can rest.",
                    category = "Journal",
                    actionLabel = "Write",
                    route = "journal"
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
                    id = "s_ground",
                    title = "5-4-3-2-1 Grounding",
                    description = "Gently reconnect with your senses right where you are.",
                    category = "Mindfulness",
                    actionLabel = "Ground",
                    route = "breathing"
                ),
                WellnessSuggestion(
                    id = "s_talk",
                    title = "Supportive Check-In",
                    description = "Share what's weighing on you without judgment.",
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
                    id = "s_box",
                    title = "Box Breathing Pause",
                    description = "Four steady counts in, hold, out, and rest.",
                    category = "Breathing",
                    actionLabel = "Start",
                    route = "breathing"
                ),
                WellnessSuggestion(
                    id = "s_mood",
                    title = "Track Your Rhythm",
                    description = "Review your weekly emotional trends in the Mood Calendar.",
                    category = "Insights",
                    actionLabel = "View Moods",
                    route = "mood"
                )
            )
        }
    }

    class Factory(
        private val userId: Long,
        private val repository: WellnessRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return WellnessViewModel(userId, repository) as T
        }
    }
}
