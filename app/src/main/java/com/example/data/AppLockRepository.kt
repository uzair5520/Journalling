package com.example.data

import android.content.Context
import androidx.biometric.BiometricManager
import com.example.data.local.PinHashManager
import com.example.data.local.SessionStore
import com.example.model.AppLockConfig
import com.example.model.LockDelayOption
import com.example.model.PinVerificationResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class AppLockRepository(
  private val context: Context,
  private val sessionStore: SessionStore,
) {
  private val pinMutex = Mutex()

  val config: Flow<AppLockConfig> = sessionStore.appLockConfigFlow

  fun isBiometricSupported(): Boolean {
    val manager = BiometricManager.from(context)
    val result = manager.canAuthenticate(
      BiometricManager.Authenticators.BIOMETRIC_STRONG or
        BiometricManager.Authenticators.BIOMETRIC_WEAK,
    )
    return result == BiometricManager.BIOMETRIC_SUCCESS
  }

  suspend fun setPinAndEnable(pin: String): Boolean = withContext(Dispatchers.Default) {
    if (!PinHashManager.isValidPinFormat(pin)) return@withContext false
    pinMutex.withLock {
      val saltedHash = PinHashManager.hashPin(pin)
      sessionStore.saveAppLockPin(saltedHash)
      true
    }
  }

  suspend fun disableLock(): Unit = withContext(Dispatchers.IO) {
    pinMutex.withLock {
      sessionStore.disableAppLock()
    }
  }

  suspend fun setBiometricEnabled(enabled: Boolean) {
    sessionStore.setBiometricUnlockEnabled(enabled)
  }

  suspend fun setLockDelayOption(option: LockDelayOption) {
    sessionStore.setLockDelayOption(option)
  }

  suspend fun setHideInRecents(enabled: Boolean) {
    sessionStore.setHideInRecents(enabled)
  }

  suspend fun onBiometricUnlockSuccess() {
    pinMutex.withLock {
      sessionStore.resetLockoutState()
    }
  }

  suspend fun verifyPin(pin: String): PinVerificationResult = withContext(Dispatchers.Default) {
    pinMutex.withLock {
      val currentConfig = sessionStore.appLockConfigFlow.first()
      val now = System.currentTimeMillis()
      val activeLockoutRemainingMs = currentConfig.lockoutUntilMillis - now
      if (activeLockoutRemainingMs > 0L) {
        val remainingSec = ((activeLockoutRemainingMs + 999L) / 1000L).coerceAtLeast(1L)
        return@withLock PinVerificationResult.LockedOut(remainingSeconds = remainingSec)
      }

      val material = sessionStore.storedPinMaterialFlow.first()
      if (material == null) {
        return@withLock PinVerificationResult.WrongPin(remainingTries = MAX_ATTEMPTS_PER_ROUND)
      }

      val matched = PinHashManager.verifyPin(
        pin = pin,
        expectedHashBase64 = material.hashBase64,
        saltBase64 = material.saltBase64,
        iterations = material.iterations,
      )

      if (matched) {
        sessionStore.resetLockoutState()
        return@withLock PinVerificationResult.Success
      }

      val newAttempts = currentConfig.failedAttempts + 1
      if (newAttempts >= MAX_ATTEMPTS_PER_ROUND) {
        val waitSec = BASE_LOCKOUT_SECONDS * (1L shl currentConfig.lockoutRound.coerceAtMost(10))
        val lockoutUntil = now + (waitSec * 1000L)
        sessionStore.saveLockoutState(
          failedAttempts = 0,
          lockoutRound = currentConfig.lockoutRound + 1,
          lockoutUntilMillis = lockoutUntil,
        )
        PinVerificationResult.LockedOut(remainingSeconds = waitSec)
      } else {
        sessionStore.saveLockoutState(
          failedAttempts = newAttempts,
          lockoutRound = currentConfig.lockoutRound,
          lockoutUntilMillis = 0L,
        )
        PinVerificationResult.WrongPin(remainingTries = MAX_ATTEMPTS_PER_ROUND - newAttempts)
      }
    }
  }

  companion object {
    const val MAX_ATTEMPTS_PER_ROUND = 5
    const val BASE_LOCKOUT_SECONDS = 30L
  }
}
