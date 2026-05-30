package com.example.data.preference

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.User
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import java.util.UUID

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "vibeup_session")

class SessionManager(private val context: Context) {
    private val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
    private val userAdapter = moshi.adapter(User::class.java)

    companion object {
        private val KEY_USER_JSON = stringPreferencesKey("user_json")
        private val KEY_AUTH_TOKEN = stringPreferencesKey("auth_token")
        private val KEY_REFRESH_TOKEN = stringPreferencesKey("refresh_token")
        private val KEY_INSTALLATION_ID = stringPreferencesKey("installation_id")
        private val KEY_REMEMBER_ME = booleanPreferencesKey("remember_me")
        private val KEY_REMEMBERED_LOGIN = stringPreferencesKey("remembered_login_id")
    }

    data class RememberMeSettings(
        val rememberMe: Boolean = true,
        val loginId: String? = null
    )

    val userFlow: Flow<User?> = context.dataStore.data.map { preferences ->
        val json = preferences[KEY_USER_JSON]
        if (json != null) {
            try {
                userAdapter.fromJson(json)
            } catch (e: Exception) {
                null
            }
        } else {
            null
        }
    }

    val accessTokenFlow: Flow<String?> = context.dataStore.data.map { preferences ->
        preferences[KEY_AUTH_TOKEN]
    }

    val refreshTokenFlow: Flow<String?> = context.dataStore.data.map { preferences ->
        preferences[KEY_REFRESH_TOKEN]
    }

    suspend fun getAccessToken(): String? {
        return context.dataStore.data.map { it[KEY_AUTH_TOKEN] }.firstOrNull()
    }

    suspend fun getRefreshToken(): String? {
        return context.dataStore.data.map { it[KEY_REFRESH_TOKEN] }.firstOrNull()
    }

    suspend fun getInstallationId(): String {
        val existing = context.dataStore.data.map { it[KEY_INSTALLATION_ID] }.firstOrNull()
        if (!existing.isNullOrBlank()) {
            return existing
        }

        val installationId = "android-${UUID.randomUUID()}"
        context.dataStore.edit { preferences ->
            preferences[KEY_INSTALLATION_ID] = installationId
        }
        return installationId
    }

    suspend fun saveSession(user: User, token: String = "vibeup-session-token-abc", refresh: String = "vibeup-refresh-token") {
        context.dataStore.edit { preferences ->
            val json = userAdapter.toJson(user)
            preferences[KEY_USER_JSON] = json
            preferences[KEY_AUTH_TOKEN] = token
            preferences[KEY_REFRESH_TOKEN] = refresh
        }
    }

    suspend fun updateTokens(accessToken: String, refreshToken: String) {
        context.dataStore.edit { preferences ->
            preferences[KEY_AUTH_TOKEN] = accessToken
            preferences[KEY_REFRESH_TOKEN] = refreshToken
        }
    }

    suspend fun clearSession() {
        context.dataStore.edit { preferences ->
            preferences.remove(KEY_USER_JSON)
            preferences.remove(KEY_AUTH_TOKEN)
            preferences.remove(KEY_REFRESH_TOKEN)
        }
    }

    suspend fun hasActiveSession(): Boolean {
        val prefs = context.dataStore.data.firstOrNull() ?: return false
        val token = prefs[KEY_AUTH_TOKEN]
        val userJson = prefs[KEY_USER_JSON]
        return !token.isNullOrBlank() && !userJson.isNullOrBlank()
    }

    suspend fun getRememberMeSettings(): RememberMeSettings {
        val prefs = context.dataStore.data.firstOrNull()
        return RememberMeSettings(
            rememberMe = prefs?.get(KEY_REMEMBER_ME) ?: true,
            loginId = prefs?.get(KEY_REMEMBERED_LOGIN)
        )
    }

    suspend fun saveRememberMeSettings(rememberMe: Boolean, loginId: String?) {
        context.dataStore.edit { preferences ->
            preferences[KEY_REMEMBER_ME] = rememberMe
            if (rememberMe && !loginId.isNullOrBlank()) {
                preferences[KEY_REMEMBERED_LOGIN] = loginId.trim()
            } else {
                preferences.remove(KEY_REMEMBERED_LOGIN)
            }
        }
    }
}
