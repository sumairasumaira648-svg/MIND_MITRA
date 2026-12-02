package com.example.di

import android.content.Context
import com.example.data.ai.AiRepository
import com.example.data.ai.PlaceholderAiRepository
import com.example.data.local.MindMitraDatabase
import com.example.data.local.SessionPreferences
import com.example.data.repository.AuthRepository
import com.example.data.repository.WellnessRepository
import com.example.domain.voice.VoiceCallManager

class MindMitraContainer(context: Context) {
    private val appContext = context.applicationContext
    private val database: MindMitraDatabase by lazy { MindMitraDatabase.getInstance(appContext) }
    private val preferences: SessionPreferences by lazy { SessionPreferences(appContext) }
    val aiRepository: AiRepository by lazy { PlaceholderAiRepository() }
    val voiceCallManager: VoiceCallManager by lazy { VoiceCallManager(appContext) }

    val authRepository: AuthRepository by lazy {
        AuthRepository(
            userDao = database.userDao(),
            prefs = preferences,
            aiMemoryDao = database.aiMemoryDao()
        )
    }

    val wellnessRepository: WellnessRepository by lazy {
        WellnessRepository(
            userDao = database.userDao(),
            chatDao = database.chatDao(),
            moodDao = database.moodDao(),
            journalDao = database.journalDao(),
            aiMemoryDao = database.aiMemoryDao(),
            progressDao = database.wellnessProgressDao(),
            aiRepository = aiRepository
        )
    }
}
