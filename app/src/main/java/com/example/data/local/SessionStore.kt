package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.sessionDataStore: DataStore<Preferences> by preferencesDataStore(
  name = "supabase_session",
)

data class UserSession(
  val userId: String,
  val email: String,
  val accessToken: String,
  val refreshToken: String,
  val expiresAtEpochSec: Long,
)

class SessionStore(private val context: Context) {
  val sessionFlow: Flow<UserSession?> = context.sessionDataStore.data.map { prefs ->
    val userId = prefs[KEY_USER_ID]
    val email = prefs[KEY_USER_EMAIL]
    val accessToken = prefs[KEY_ACCESS_TOKEN]
    val refreshToken = prefs[KEY_REFRESH_TOKEN]
    val expiresAt = prefs[KEY_EXPIRES_AT] ?: 0L
    if (
      !userId.isNullOrBlank() &&
      !email.isNullOrBlank() &&
      !accessToken.isNullOrBlank() &&
      !refreshToken.isNullOrBlank()
    ) {
      UserSession(
        userId = userId,
        email = email,
        accessToken = accessToken,
        refreshToken = refreshToken,
        expiresAtEpochSec = expiresAt,
      )
    } else {
      null
    }
  }

  suspend fun saveSession(session: UserSession) {
    context.sessionDataStore.edit { prefs ->
      prefs[KEY_USER_ID] = session.userId
      prefs[KEY_USER_EMAIL] = session.email
      prefs[KEY_ACCESS_TOKEN] = session.accessToken
      prefs[KEY_REFRESH_TOKEN] = session.refreshToken
      prefs[KEY_EXPIRES_AT] = session.expiresAtEpochSec
    }
  }

  suspend fun clearSession() {
    context.sessionDataStore.edit { prefs ->
      prefs.clear()
    }
  }

  private companion object {
    val KEY_USER_ID = stringPreferencesKey("user_id")
    val KEY_USER_EMAIL = stringPreferencesKey("user_email")
    val KEY_ACCESS_TOKEN = stringPreferencesKey("access_token")
    val KEY_REFRESH_TOKEN = stringPreferencesKey("refresh_token")
    val KEY_EXPIRES_AT = longPreferencesKey("expires_at")
  }
}
