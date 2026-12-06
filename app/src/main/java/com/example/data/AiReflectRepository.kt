package com.example.data

import com.example.data.local.SessionStore
import com.example.data.remote.ReflectRequestDto
import com.example.data.remote.SupabaseReflectApi
import com.example.model.JournalEntry
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

class AiReflectRepository(
  private val authRepository: SupabaseAuthRepository,
  private val sessionStore: SessionStore,
) {
  val aiReflectEnabled: Flow<Boolean> = sessionStore.aiReflectEnabledFlow

  private val reflectClient by lazy {
    authRepository.okHttpClient.newBuilder()
      .connectTimeout(15, TimeUnit.SECONDS)
      .readTimeout(20, TimeUnit.SECONDS)
      .callTimeout(25, TimeUnit.SECONDS)
      .build()
  }

  private val reflectApi: SupabaseReflectApi? by lazy {
    if (!authRepository.isConfigured) return@lazy null
    Retrofit.Builder()
      .baseUrl("${authRepository.supabaseUrl}/")
      .client(reflectClient)
      .addConverterFactory(MoshiConverterFactory.create(authRepository.moshi))
      .build()
      .create(SupabaseReflectApi::class.java)
  }

  suspend fun setAiReflectEnabled(enabled: Boolean) {
    sessionStore.setAiReflectEnabled(enabled)
  }

  suspend fun generateQuestions(entry: JournalEntry): List<String> = withContext(Dispatchers.IO) {
    if (!sessionStore.aiReflectEnabledFlow.first()) return@withContext emptyList()
    if (entry.title.isBlank() && entry.body.isBlank()) return@withContext emptyList()

    val api = reflectApi ?: return@withContext emptyList()
    var session = authRepository.getValidSession() ?: return@withContext emptyList()

    val request = ReflectRequestDto(
      entryId = entry.id,
      title = entry.title,
      body = entry.body,
      mood = entry.mood.name,
      dateMillis = entry.dateMillis,
    )

    try {
      var response = api.reflect(
        apiKey = authRepository.anonKey,
        authorization = "Bearer ${session.accessToken}",
        request = request,
      )

      if (response.code() == 401) {
        session = authRepository.getValidSession(forceRefresh = true)
          ?: return@withContext emptyList()
        response = api.reflect(
          apiKey = authRepository.anonKey,
          authorization = "Bearer ${session.accessToken}",
          request = request,
        )
      }

      if (!response.isSuccessful) {
        return@withContext emptyList()
      }

      response.body()
        ?.questions
        .orEmpty()
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .take(3)
    } catch (e: CancellationException) {
      throw e
    } catch (_: Exception) {
      emptyList()
    }
  }
}
