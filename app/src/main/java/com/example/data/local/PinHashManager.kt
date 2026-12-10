package com.example.data.local

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Arrays
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

data class SaltedPinHash(
  val hashBase64: String,
  val saltBase64: String,
  val iterations: Int,
)

object PinHashManager {
  const val DEFAULT_ITERATIONS = 120_000
  private const val SALT_BYTES = 16
  private const val KEY_LENGTH_BITS = 256
  private const val ALGORITHM = "PBKDF2WithHmacSHA256"

  private val random = SecureRandom()

  fun isValidPinFormat(pin: String): Boolean {
    return pin.length in 4..6 && pin.all { it in '0'..'9' }
  }

  fun hashPin(
    pin: String,
    iterations: Int = DEFAULT_ITERATIONS,
  ): SaltedPinHash {
    val salt = ByteArray(SALT_BYTES)
    random.nextBytes(salt)
    val hash = deriveKey(pin = pin, salt = salt, iterations = iterations)
    return SaltedPinHash(
      hashBase64 = Base64.encodeToString(hash, Base64.NO_WRAP),
      saltBase64 = Base64.encodeToString(salt, Base64.NO_WRAP),
      iterations = iterations,
    )
  }

  fun verifyPin(
    pin: String,
    expectedHashBase64: String,
    saltBase64: String,
    iterations: Int,
  ): Boolean {
    if (!isValidPinFormat(pin)) return false
    if (expectedHashBase64.isBlank() || saltBase64.isBlank() || iterations < 100_000) {
      return false
    }
    val salt = runCatching { Base64.decode(saltBase64, Base64.NO_WRAP) }.getOrNull() ?: return false
    val expected = runCatching { Base64.decode(expectedHashBase64, Base64.NO_WRAP) }.getOrNull()
      ?: return false
    val actual = deriveKey(pin = pin, salt = salt, iterations = iterations)
    return MessageDigest.isEqual(expected, actual)
  }

  private fun deriveKey(
    pin: String,
    salt: ByteArray,
    iterations: Int,
  ): ByteArray {
    val chars = pin.toCharArray()
    val spec = PBEKeySpec(chars, salt, iterations, KEY_LENGTH_BITS)
    return try {
      SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded
    } finally {
      spec.clearPassword()
      Arrays.fill(chars, '\u0000')
    }
  }
}
