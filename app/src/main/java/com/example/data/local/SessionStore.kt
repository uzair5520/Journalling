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

  val lastSyncedAtFlow: Flow<Long?> = context.sessionDataStore.data.map { prefs ->
    prefs[KEY_LAST_SYNCED_AT]
  }

  val aiReflectEnabledFlow: Flow<Boolean> = context.sessionDataStore.data.map { prefs ->
    prefs[KEY_AI_REFLECT_ENABLED] ?: false
  }

  val aiCaptionEnabledFlow: Flow<Boolean> = context.sessionDataStore.data.map { prefs ->
    prefs[KEY_AI_CAPTION_ENABLED] ?: false
  }

  val aiReviewEnabledFlow: Flow<Boolean> = context.sessionDataStore.data.map { prefs ->
    prefs[KEY_AI_REVIEW_ENABLED] ?: false
  }

  val aiReviewCacheJsonFlow: Flow<String?> = context.sessionDataStore.data.map { prefs ->
    prefs[KEY_AI_REVIEW_CACHE_JSON]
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

  suspend fun saveLastSyncedAt(timestampMillis: Long) {
    context.sessionDataStore.edit { prefs ->
      prefs[KEY_LAST_SYNCED_AT] = timestampMillis
    }
  }

  suspend fun setAiReflectEnabled(enabled: Boolean) {
    context.sessionDataStore.edit { prefs ->
      prefs[KEY_AI_REFLECT_ENABLED] = enabled
    }
  }

  suspend fun setAiCaptionEnabled(enabled: Boolean) {
    context.sessionDataStore.edit { prefs ->
      prefs[KEY_AI_CAPTION_ENABLED] = enabled
    }
  }

  suspend fun setAiReviewEnabled(enabled: Boolean) {
    context.sessionDataStore.edit { prefs ->
      prefs[KEY_AI_REVIEW_ENABLED] = enabled
    }
  }

  suspend fun saveAiReviewCacheJson(json: String) {
    context.sessionDataStore.edit { prefs ->
      prefs[KEY_AI_REVIEW_CACHE_JSON] = json
    }
  }

  suspend fun clearSession() {
    context.sessionDataStore.edit { prefs ->
      prefs.remove(KEY_USER_ID)
      prefs.remove(KEY_USER_EMAIL)
      prefs.remove(KEY_ACCESS_TOKEN)
      prefs.remove(KEY_REFRESH_TOKEN)
      prefs.remove(KEY_EXPIRES_AT)
      prefs.remove(KEY_LAST_SYNCED_AT)
    }
  }

  private companion object {
    val KEY_USER_ID = stringPreferencesKey("user_id")
    val KEY_USER_EMAIL = stringPreferencesKey("user_email")
    val KEY_ACCESS_TOKEN = stringPreferencesKey("access_token")
    val KEY_REFRESH_TOKEN = stringPreferencesKey("refresh_token")
    val KEY_EXPIRES_AT = longPreferencesKey("expires_at")
    val KEY_LAST_SYNCED_AT = longPreferencesKey("last_synced_at")
    val KEY_AI_REFLECT_ENABLED = booleanPreferencesKey("ai_reflect_enabled")
    val KEY_AI_CAPTION_ENABLED = booleanPreferencesKey("ai_caption_enabled")
    val KEY_AI_REVIEW_ENABLED = booleanPreferencesKey("ai_review_enabled")
    val KEY_AI_REVIEW_CACHE_JSON = stringPreferencesKey("ai_review_cache_json")
  }
}
