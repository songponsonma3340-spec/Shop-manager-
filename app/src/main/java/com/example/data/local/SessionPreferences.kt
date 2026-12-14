package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "menucost_session")

data class AuthSessionState(
    val userId: String = SampleDataSeeder.LOCAL_GUEST_ID,
    val email: String = "",
    val displayName: String = "โหมดใช้งานทันที (Guest)",
    val isGuest: Boolean = true,
    val accessToken: String = "",
    val authProvider: String = "guest",
    val lastSyncedAt: Long = 0L,
    val languageCode: String = "th"
)

class SessionPreferences(private val context: Context) {
    private object Keys {
        val USER_ID = stringPreferencesKey("user_id")
        val EMAIL = stringPreferencesKey("email")
        val DISPLAY_NAME = stringPreferencesKey("display_name")
        val IS_GUEST = booleanPreferencesKey("is_guest")
        val ACCESS_TOKEN = stringPreferencesKey("access_token")
        val AUTH_PROVIDER = stringPreferencesKey("auth_provider")
        val LAST_SYNCED_AT = longPreferencesKey("last_synced_at")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
    }

    val sessionFlow: Flow<AuthSessionState> = context.dataStore.data.map { prefs ->
        AuthSessionState(
            userId = prefs[Keys.USER_ID] ?: SampleDataSeeder.LOCAL_GUEST_ID,
            email = prefs[Keys.EMAIL] ?: "",
            displayName = prefs[Keys.DISPLAY_NAME] ?: "โหมดใช้งานทันที (Guest)",
            isGuest = prefs[Keys.IS_GUEST] ?: true,
            accessToken = prefs[Keys.ACCESS_TOKEN] ?: "",
            authProvider = prefs[Keys.AUTH_PROVIDER] ?: "guest",
            lastSyncedAt = prefs[Keys.LAST_SYNCED_AT] ?: 0L,
            languageCode = prefs[Keys.LANGUAGE_CODE] ?: "th"
        )
    }

    suspend fun getSessionOnce(): AuthSessionState = sessionFlow.first()

    suspend fun saveSession(session: AuthSessionState) {
        context.dataStore.edit { prefs ->
            prefs[Keys.USER_ID] = session.userId
            prefs[Keys.EMAIL] = session.email
            prefs[Keys.DISPLAY_NAME] = session.displayName
            prefs[Keys.IS_GUEST] = session.isGuest
            prefs[Keys.ACCESS_TOKEN] = session.accessToken
            prefs[Keys.AUTH_PROVIDER] = session.authProvider
            prefs[Keys.LAST_SYNCED_AT] = session.lastSyncedAt
            prefs[Keys.LANGUAGE_CODE] = session.languageCode
        }
    }

    suspend fun updateLastSynced(timestamp: Long) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_SYNCED_AT] = timestamp
        }
    }

    suspend fun updateLanguage(languageCode: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LANGUAGE_CODE] = languageCode
        }
    }

    suspend fun clearSession() {
        context.dataStore.edit { prefs ->
            val currentLang = prefs[Keys.LANGUAGE_CODE] ?: "th"
            prefs.clear()
            prefs[Keys.LANGUAGE_CODE] = currentLang
        }
    }
}
