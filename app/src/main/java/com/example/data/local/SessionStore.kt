package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppLockConfig
import com.example.model.DailyReminderConfig
import com.example.model.LockDelayOption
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

data class StoredPinMaterial(
  val hashBase64: String,
  val saltBase64: String,
  val iterations: Int,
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

  val appLockConfigFlow: Flow<AppLockConfig> = context.sessionDataStore.data.map { prefs ->
    val pinHash = prefs[KEY_PIN_HASH]
    val pinSalt = prefs[KEY_PIN_SALT]
    val pinIterations = prefs[KEY_PIN_ITERATIONS] ?: 0
    val hasPin = !pinHash.isNullOrBlank() &&
      !pinSalt.isNullOrBlank() &&
      pinIterations >= 100_000
    val rawEnabled = prefs[KEY_APP_LOCK_ENABLED] ?: false
    AppLockConfig(
      isLoaded = true,
      isEnabled = rawEnabled && hasPin,
      hasPinConfigured = hasPin,
      biometricEnabled = prefs[KEY_BIOMETRIC_UNLOCK_ENABLED] ?: false,
      lockDelay = LockDelayOption.fromMillis(prefs[KEY_LOCK_DELAY_MS]),
      hideInRecents = prefs[KEY_HIDE_IN_RECENTS] ?: false,
      failedAttempts = prefs[KEY_FAILED_PIN_ATTEMPTS] ?: 0,
      lockoutRound = prefs[KEY_LOCKOUT_ROUND] ?: 0,
      lockoutUntilMillis = prefs[KEY_LOCKOUT_UNTIL_MS] ?: 0L,
    )
  }

  val storedPinMaterialFlow: Flow<StoredPinMaterial?> = context.sessionDataStore.data.map { prefs ->
    val hash = prefs[KEY_PIN_HASH]
    val salt = prefs[KEY_PIN_SALT]
    val iterations = prefs[KEY_PIN_ITERATIONS] ?: 0
    if (!hash.isNullOrBlank() && !salt.isNullOrBlank() && iterations >= 100_000) {
      StoredPinMaterial(
        hashBase64 = hash,
        saltBase64 = salt,
        iterations = iterations,
      )
    } else {
      null
    }
  }

  val dailyReminderConfigFlow: Flow<DailyReminderConfig> = context.sessionDataStore.data.map { prefs ->
    DailyReminderConfig(
      enabled = prefs[KEY_DAILY_REMINDER_ENABLED] ?: false,
      hour = (prefs[KEY_DAILY_REMINDER_HOUR] ?: DailyReminderConfig.DEFAULT_HOUR).coerceIn(0, 23),
      minute = (prefs[KEY_DAILY_REMINDER_MINUTE] ?: DailyReminderConfig.DEFAULT_MINUTE).coerceIn(0, 59),
    )
  }

  val dailyReminderLastNotifiedDayFlow: Flow<String?> = context.sessionDataStore.data.map { prefs ->
    prefs[KEY_DAILY_REMINDER_LAST_NOTIFIED_DAY]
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

  suspend fun saveAppLockPin(saltedHash: SaltedPinHash) {
    context.sessionDataStore.edit { prefs ->
      prefs[KEY_APP_LOCK_ENABLED] = true
      prefs[KEY_PIN_HASH] = saltedHash.hashBase64
      prefs[KEY_PIN_SALT] = saltedHash.saltBase64
      prefs[KEY_PIN_ITERATIONS] = saltedHash.iterations
      prefs[KEY_FAILED_PIN_ATTEMPTS] = 0
      prefs[KEY_LOCKOUT_ROUND] = 0
      prefs[KEY_LOCKOUT_UNTIL_MS] = 0L
    }
  }

  suspend fun disableAppLock() {
    context.sessionDataStore.edit { prefs ->
      prefs[KEY_APP_LOCK_ENABLED] = false
      prefs.remove(KEY_PIN_HASH)
      prefs.remove(KEY_PIN_SALT)
      prefs.remove(KEY_PIN_ITERATIONS)
      prefs[KEY_BIOMETRIC_UNLOCK_ENABLED] = false
      prefs[KEY_FAILED_PIN_ATTEMPTS] = 0
      prefs[KEY_LOCKOUT_ROUND] = 0
      prefs[KEY_LOCKOUT_UNTIL_MS] = 0L
    }
  }

  suspend fun setBiometricUnlockEnabled(enabled: Boolean) {
    context.sessionDataStore.edit { prefs ->
      prefs[KEY_BIOMETRIC_UNLOCK_ENABLED] = enabled
    }
  }

  suspend fun setLockDelayOption(option: LockDelayOption) {
    context.sessionDataStore.edit { prefs ->
      prefs[KEY_LOCK_DELAY_MS] = option.delayMillis
    }
  }

  suspend fun setHideInRecents(enabled: Boolean) {
    context.sessionDataStore.edit { prefs ->
      prefs[KEY_HIDE_IN_RECENTS] = enabled
    }
  }

  suspend fun saveLockoutState(
    failedAttempts: Int,
    lockoutRound: Int,
    lockoutUntilMillis: Long,
  ) {
    context.sessionDataStore.edit { prefs ->
      prefs[KEY_FAILED_PIN_ATTEMPTS] = failedAttempts
      prefs[KEY_LOCKOUT_ROUND] = lockoutRound
      prefs[KEY_LOCKOUT_UNTIL_MS] = lockoutUntilMillis
    }
  }

  suspend fun resetLockoutState() {
    context.sessionDataStore.edit { prefs ->
      prefs[KEY_FAILED_PIN_ATTEMPTS] = 0
      prefs[KEY_LOCKOUT_ROUND] = 0
      prefs[KEY_LOCKOUT_UNTIL_MS] = 0L
    }
  }

  suspend fun saveDailyReminderEnabled(enabled: Boolean, clearNotifiedDay: Boolean = true) {
    context.sessionDataStore.edit { prefs ->
      prefs[KEY_DAILY_REMINDER_ENABLED] = enabled
      if (clearNotifiedDay) {
        prefs.remove(KEY_DAILY_REMINDER_LAST_NOTIFIED_DAY)
      }
    }
  }

  suspend fun saveDailyReminderTime(hour: Int, minute: Int) {
    context.sessionDataStore.edit { prefs ->
      prefs[KEY_DAILY_REMINDER_HOUR] = hour.coerceIn(0, 23)
      prefs[KEY_DAILY_REMINDER_MINUTE] = minute.coerceIn(0, 59)
      prefs.remove(KEY_DAILY_REMINDER_LAST_NOTIFIED_DAY)
    }
  }

  suspend fun saveDailyReminderLastNotifiedDay(dayKey: String) {
    context.sessionDataStore.edit { prefs ->
      prefs[KEY_DAILY_REMINDER_LAST_NOTIFIED_DAY] = dayKey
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
    val KEY_APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
    val KEY_PIN_HASH = stringPreferencesKey("app_lock_pin_hash")
    val KEY_PIN_SALT = stringPreferencesKey("app_lock_pin_salt")
    val KEY_PIN_ITERATIONS = intPreferencesKey("app_lock_pin_iterations")
    val KEY_BIOMETRIC_UNLOCK_ENABLED = booleanPreferencesKey("app_lock_biometric_enabled")
    val KEY_LOCK_DELAY_MS = longPreferencesKey("app_lock_delay_ms")
    val KEY_HIDE_IN_RECENTS = booleanPreferencesKey("app_lock_hide_in_recents")
    val KEY_FAILED_PIN_ATTEMPTS = intPreferencesKey("app_lock_failed_attempts")
    val KEY_LOCKOUT_ROUND = intPreferencesKey("app_lock_lockout_round")
    val KEY_LOCKOUT_UNTIL_MS = longPreferencesKey("app_lock_lockout_until_ms")
    val KEY_DAILY_REMINDER_ENABLED = booleanPreferencesKey("daily_reminder_enabled")
    val KEY_DAILY_REMINDER_HOUR = intPreferencesKey("daily_reminder_hour")
    val KEY_DAILY_REMINDER_MINUTE = intPreferencesKey("daily_reminder_minute")
    val KEY_DAILY_REMINDER_LAST_NOTIFIED_DAY = stringPreferencesKey("daily_reminder_last_notified_day")
  }
}
