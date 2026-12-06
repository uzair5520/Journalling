package com.example.data

import com.example.BuildConfig
import com.example.data.local.SessionStore
import com.example.data.local.UserSession
import com.example.data.remote.AuthCredentialsRequest
import com.example.data.remote.RefreshTokenRequest
import com.example.data.remote.SupabaseAuthApi
import com.example.data.remote.SupabaseAuthResponse
import com.example.data.remote.SupabaseErrorResponse
import com.squareup.moshi.Moshi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.io.IOException
import java.util.concurrent.TimeUnit

sealed interface AuthResult {
  data object SignedIn : AuthResult
  data object ConfirmationEmailSent : AuthResult
  data object SignedOut : AuthResult
  data object NotConfigured : AuthResult
  data object NetworkUnavailable : AuthResult
  data class Failure(val message: String?) : AuthResult
}

class SupabaseAuthRepository(
  private val sessionStore: SessionStore,
) {
  val supabaseUrl: String = BuildConfig.SUPABASE_URL.trim().trimEnd('/')
  val anonKey: String = BuildConfig.SUPABASE_ANON_KEY.trim()

  val isConfigured: Boolean =
    supabaseUrl.startsWith("https://") &&
      supabaseUrl != "YOUR_SUPABASE_URL" &&
      anonKey.isNotBlank() &&
      anonKey != "YOUR_SUPABASE_ANON_KEY"

  val session: Flow<UserSession?> = sessionStore.sessionFlow

  val moshi: Moshi by lazy {
    Moshi.Builder().build()
  }

  val okHttpClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .connectTimeout(15, TimeUnit.SECONDS)
      .readTimeout(20, TimeUnit.SECONDS)
      .build()
  }

  private val errorAdapter by lazy {
    moshi.adapter(SupabaseErrorResponse::class.java)
  }

  private val api: SupabaseAuthApi? by lazy {
    if (!isConfigured) return@lazy null
    Retrofit.Builder()
      .baseUrl("$supabaseUrl/")
      .client(okHttpClient)
      .addConverterFactory(MoshiConverterFactory.create(moshi))
      .build()
      .create(SupabaseAuthApi::class.java)
  }

  suspend fun getValidSession(forceRefresh: Boolean = false): UserSession? =
    withContext(Dispatchers.IO) {
      val current = sessionStore.sessionFlow.first() ?: return@withContext null
      val nowSec = System.currentTimeMillis() / 1000L
      val needsRefresh = forceRefresh || (nowSec + 60L >= current.expiresAtEpochSec)
      if (!needsRefresh) return@withContext current

      val authApi = api ?: return@withContext current
      try {
        val response = authApi.refreshToken(
          apiKey = anonKey,
          body = RefreshTokenRequest(refresh_token = current.refreshToken),
        )
        if (response.isSuccessful) {
          val refreshed = response.body()?.toUserSession(fallbackEmail = current.email)
          if (refreshed != null) {
            sessionStore.saveSession(refreshed)
            return@withContext refreshed
          }
        } else if (response.code() == 400 || response.code() == 401) {
          return@withContext null
        }
        current
      } catch (_: IOException) {
        current
      } catch (_: Exception) {
        current
      }
    }

  suspend fun signUp(email: String, password: String): AuthResult = withContext(Dispatchers.IO) {
    val authApi = api ?: return@withContext AuthResult.NotConfigured
    try {
      val response = authApi.signUp(
        apiKey = anonKey,
        body = AuthCredentialsRequest(email = email, password = password),
      )
      if (response.isSuccessful) {
        val body = response.body()
        val session = body?.toUserSession(fallbackEmail = email)
        if (session != null) {
          sessionStore.saveSession(session)
          AuthResult.SignedIn
        } else {
          AuthResult.ConfirmationEmailSent
        }
      } else {
        AuthResult.Failure(parseErrorMessage(response))
      }
    } catch (_: IOException) {
      AuthResult.NetworkUnavailable
    } catch (_: Exception) {
      AuthResult.Failure(null)
    }
  }

  suspend fun logIn(email: String, password: String): AuthResult = withContext(Dispatchers.IO) {
    val authApi = api ?: return@withContext AuthResult.NotConfigured
    try {
      val response = authApi.signInWithPassword(
        apiKey = anonKey,
        body = AuthCredentialsRequest(email = email, password = password),
      )
      if (response.isSuccessful) {
        val session = response.body()?.toUserSession(fallbackEmail = email)
        if (session != null) {
          sessionStore.saveSession(session)
          AuthResult.SignedIn
        } else {
          AuthResult.Failure(null)
        }
      } else {
        AuthResult.Failure(parseErrorMessage(response))
      }
    } catch (_: IOException) {
      AuthResult.NetworkUnavailable
    } catch (_: Exception) {
      AuthResult.Failure(null)
    }
  }

  suspend fun logOut(): AuthResult = withContext(Dispatchers.IO) {
    val current = sessionStore.sessionFlow.first()
    val authApi = api
    if (authApi != null && current != null) {
      runCatching {
        authApi.logout(
          apiKey = anonKey,
          authorization = "Bearer ${current.accessToken}",
        )
      }
    }
    sessionStore.clearSession()
    AuthResult.SignedOut
  }

  private fun SupabaseAuthResponse.toUserSession(fallbackEmail: String): UserSession? {
    val token = access_token ?: return null
    val refresh = refresh_token ?: return null
    val userId = user?.id ?: id ?: return null
    val resolvedEmail = user?.email ?: email ?: fallbackEmail
    val expiresAt = (System.currentTimeMillis() / 1000L) + (expires_in ?: 3600L)
    return UserSession(
      userId = userId,
      email = resolvedEmail,
      accessToken = token,
      refreshToken = refresh,
      expiresAtEpochSec = expiresAt,
    )
  }

  private fun parseErrorMessage(response: Response<*>): String? {
    val raw = runCatching { response.errorBody()?.string() }.getOrNull() ?: return null
    val parsed = runCatching { errorAdapter.fromJson(raw) }.getOrNull() ?: return null
    return parsed.msg?.takeIf { it.isNotBlank() }
      ?: parsed.error_description?.takeIf { it.isNotBlank() }
      ?: parsed.message?.takeIf { it.isNotBlank() }
      ?: parsed.error?.takeIf { it.isNotBlank() }
  }
}
