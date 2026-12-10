package com.example.model

import androidx.annotation.StringRes
import com.example.R

enum class LockDelayOption(
  val delayMillis: Long,
  @StringRes val labelRes: Int,
) {
  IMMEDIATELY(0L, R.string.settings_app_lock_delay_immediate),
  THIRTY_SECONDS(30_000L, R.string.settings_app_lock_delay_30s),
  ONE_MINUTE(60_000L, R.string.settings_app_lock_delay_1m),
  FIVE_MINUTES(300_000L, R.string.settings_app_lock_delay_5m),
  ;

  companion object {
    fun fromMillis(millis: Long?): LockDelayOption {
      return entries.firstOrNull { it.delayMillis == millis } ?: ONE_MINUTE
    }
  }
}

data class AppLockConfig(
  val isLoaded: Boolean = false,
  val isEnabled: Boolean = false,
  val hasPinConfigured: Boolean = false,
  val biometricEnabled: Boolean = false,
  val lockDelay: LockDelayOption = LockDelayOption.ONE_MINUTE,
  val hideInRecents: Boolean = false,
  val failedAttempts: Int = 0,
  val lockoutRound: Int = 0,
  val lockoutUntilMillis: Long = 0L,
)

sealed interface PinVerificationResult {
  data object Success : PinVerificationResult
  data class WrongPin(val remainingTries: Int) : PinVerificationResult
  data class LockedOut(val remainingSeconds: Long) : PinVerificationResult
}
