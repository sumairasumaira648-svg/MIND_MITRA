package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "mindmitra_session_prefs")

class SessionPreferences(private val context: Context) {

    private object Keys {
        val ACTIVE_USER_ID = longPreferencesKey("active_user_id")
        val REMEMBER_SESSION = booleanPreferencesKey("remember_session")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
    }

    val activeUserIdFlow: Flow<Long?> = context.dataStore.data.map { prefs ->
        val id = prefs[Keys.ACTIVE_USER_ID] ?: -1L
        if (id > 0L) id else null
    }

    val darkModeFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.DARK_MODE] ?: false
    }

    suspend fun saveSession(userId: Long, rememberMe: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ACTIVE_USER_ID] = userId
            prefs[Keys.REMEMBER_SESSION] = rememberMe
        }
    }

    suspend fun clearSession() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.ACTIVE_USER_ID)
            prefs[Keys.REMEMBER_SESSION] = false
        }
    }

    suspend fun clearVolatileSessionOnColdStart() {
        val prefs = context.dataStore.data.first()
        val remember = prefs[Keys.REMEMBER_SESSION] ?: false
        if (!remember) {
            context.dataStore.edit { mutable ->
                mutable.remove(Keys.ACTIVE_USER_ID)
            }
        }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DARK_MODE] = enabled
        }
    }
}
