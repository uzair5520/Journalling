package com.example.data

import com.example.data.local.PhotoStorageManager
import com.example.data.local.SessionStore
import com.example.data.remote.CaptionRequestDto
import com.example.data.remote.SupabaseCaptionApi
import com.example.model.JournalPhoto
import com.example.model.Mood
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.io.IOException
import java.io.InterruptedIOException
import java.util.concurrent.TimeUnit

sealed interface CaptionResult {
  data class Success(
    val photo: JournalPhoto,
    val caption: String,
    val prompt: String,
  ) : CaptionResult

  data object NotEnabled : CaptionResult
  data object NotConfigured : CaptionResult
  data object NotSignedIn : CaptionResult
  data object Offline : CaptionResult
  data object ImagePrepFailed : CaptionResult
  data object Error : CaptionResult
}

class AiCaptionRepository(
  private val authRepository: SupabaseAuthRepository,
  private val sessionStore: SessionStore,
  private val photoStorage: PhotoStorageManager,
) {
  val aiCaptionEnabled: Flow<Boolean> = sessionStore.aiCaptionEnabledFlow

  private val captionClient by lazy {
    authRepository.okHttpClient.newBuilder()
      .connectTimeout(10, TimeUnit.SECONDS)
      .writeTimeout(15, TimeUnit.SECONDS)
      .readTimeout(20, TimeUnit.SECONDS)
      .callTimeout(22, TimeUnit.SECONDS)
      .build()
  }

  private val captionApi: SupabaseCaptionApi? by lazy {
    if (!authRepository.isConfigured) return@lazy null
    Retrofit.Builder()
      .baseUrl("${authRepository.supabaseUrl}/")
      .client(captionClient)
      .addConverterFactory(MoshiConverterFactory.create(authRepository.moshi))
      .build()
      .create(SupabaseCaptionApi::class.java)
  }

  suspend fun setAiCaptionEnabled(enabled: Boolean) {
    sessionStore.setAiCaptionEnabled(enabled)
  }

  suspend fun suggestCaption(
    entryId: String,
    mood: Mood,
    photo: JournalPhoto,
  ): CaptionResult = withContext(Dispatchers.IO) {
    if (!sessionStore.aiCaptionEnabledFlow.first()) {
      return@withContext CaptionResult.NotEnabled
    }

    val api = captionApi ?: return@withContext CaptionResult.NotConfigured
    var session = authRepository.getValidSession() ?: return@withContext CaptionResult.NotSignedIn

    val imageBase64 = photoStorage.encodePhotoForCaption(photo.filePath)
      ?: return@withContext CaptionResult.ImagePrepFailed

    val request = CaptionRequestDto(
      entryId = entryId,
      photoId = photo.id,
      imageBase64 = imageBase64,
      mimeType = "image/jpeg",
      mood = mood.name,
    )

    try {
      var response = api.suggestCaption(
        apiKey = authRepository.anonKey,
        authorization = "Bearer ${session.accessToken}",
        request = request,
      )

      if (response.code() == 401) {
        session = authRepository.getValidSession(forceRefresh = true)
          ?: return@withContext CaptionResult.NotSignedIn
        response = api.suggestCaption(
          apiKey = authRepository.anonKey,
          authorization = "Bearer ${session.accessToken}",
          request = request,
        )
      }

      if (response.code() == 401) {
        return@withContext CaptionResult.NotSignedIn
      }

      if (!response.isSuccessful) {
        return@withContext CaptionResult.Error
      }

      val body = response.body()
      val caption = body?.caption?.trim().orEmpty()
      val prompt = body?.prompt?.trim().orEmpty()
      if (caption.isEmpty()) {
        return@withContext CaptionResult.Error
      }

      CaptionResult.Success(
        photo = photo,
        caption = caption,
        prompt = prompt,
      )
    } catch (e: CancellationException) {
      throw e
    } catch (_: InterruptedIOException) {
      CaptionResult.Error
    } catch (_: IOException) {
      CaptionResult.Offline
    } catch (_: Exception) {
      CaptionResult.Error
    }
  }
}
