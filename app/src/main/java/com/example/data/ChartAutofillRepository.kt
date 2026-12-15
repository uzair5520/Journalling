package com.example.data

import com.example.data.local.PhotoStorageManager
import com.example.data.local.SessionStore
import com.example.data.remote.ChartAutofillImageDto
import com.example.data.remote.ChartAutofillRequestDto
import com.example.data.remote.ChartAutofillResponseDto
import com.example.data.remote.LiquidityAutofillRequestDto
import com.example.data.remote.LiquidityAutofillResponseDto
import com.example.data.remote.SupabaseChartAutofillApi
import com.example.data.remote.SupabaseLiquidityAutofillApi
import com.example.data.remote.buildChartAutofillMoshi
import com.example.data.remote.buildLiquidityAutofillMoshi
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

const val MAX_CHART_AUTOFILL_IMAGES = 3
private const val DEFAULT_CHART_AUTOFILL_TIMEFRAME = "5m"
private const val CHART_AUTOFILL_TIMEOUT_SECONDS = 50L

sealed interface ChartAutofillResult {
  data class Success(val response: ChartAutofillResponseDto) : ChartAutofillResult
  data object NotEnabled : ChartAutofillResult
  data object NotConfigured : ChartAutofillResult
  data object NotSignedIn : ChartAutofillResult
  data object Offline : ChartAutofillResult
  data object NoImages : ChartAutofillResult
  data object ImagePrepFailed : ChartAutofillResult
  data class Error(val message: String? = null) : ChartAutofillResult
}

sealed interface LiquidityAutofillResult {
  data class Success(val response: LiquidityAutofillResponseDto) : LiquidityAutofillResult
  data object NotEnabled : LiquidityAutofillResult
  data object NotConfigured : LiquidityAutofillResult
  data object NotSignedIn : LiquidityAutofillResult
  data object Offline : LiquidityAutofillResult
  data object NoImages : LiquidityAutofillResult
  data object ImagePrepFailed : LiquidityAutofillResult
  data class Error(val message: String? = null) : LiquidityAutofillResult
}

class ChartAutofillRepository(
  private val authRepository: SupabaseAuthRepository,
  private val sessionStore: SessionStore,
  private val photoStorage: PhotoStorageManager,
  private val networkMonitor: NetworkMonitor,
) {
  val aiChartReadingEnabled: Flow<Boolean> = sessionStore.aiChartReadingEnabledFlow

  private val autofillClient by lazy {
    authRepository.okHttpClient.newBuilder()
      .connectTimeout(15, TimeUnit.SECONDS)
      .writeTimeout(25, TimeUnit.SECONDS)
      .readTimeout(CHART_AUTOFILL_TIMEOUT_SECONDS, TimeUnit.SECONDS)
      .callTimeout(CHART_AUTOFILL_TIMEOUT_SECONDS, TimeUnit.SECONDS)
      .build()
  }

  private val autofillMoshi by lazy {
    buildLiquidityAutofillMoshi(buildChartAutofillMoshi(authRepository.moshi))
  }

  private val autofillRetrofit by lazy {
    if (!authRepository.isConfigured) return@lazy null
    Retrofit.Builder()
      .baseUrl("${authRepository.supabaseUrl}/")
      .client(autofillClient)
      .addConverterFactory(MoshiConverterFactory.create(autofillMoshi))
      .build()
  }

  private val autofillApi: SupabaseChartAutofillApi? by lazy {
    autofillRetrofit?.create(SupabaseChartAutofillApi::class.java)
  }

  private val liquidityAutofillApi: SupabaseLiquidityAutofillApi? by lazy {
    autofillRetrofit?.create(SupabaseLiquidityAutofillApi::class.java)
  }

  suspend fun setAiChartReadingEnabled(enabled: Boolean) {
    sessionStore.setAiChartReadingEnabled(enabled)
  }

  suspend fun autofillFootprint(
    timeframe: String?,
    photoPaths: List<String>,
  ): ChartAutofillResult = withContext(Dispatchers.IO) {
    if (!sessionStore.aiChartReadingEnabledFlow.first()) {
      return@withContext ChartAutofillResult.NotEnabled
    }

    val targetPaths = photoPaths.takeLast(MAX_CHART_AUTOFILL_IMAGES)
    if (targetPaths.isEmpty()) {
      return@withContext ChartAutofillResult.NoImages
    }

    val isOnline = runCatching { networkMonitor.isOnline.first() }.getOrDefault(false)
    if (!isOnline) {
      return@withContext ChartAutofillResult.Offline
    }

    val api = autofillApi ?: return@withContext ChartAutofillResult.NotConfigured
    var session = authRepository.getValidSession() ?: return@withContext ChartAutofillResult.NotSignedIn

    val encodedImages = targetPaths.mapNotNull { path ->
      val base64 = photoStorage.encodeTradePhotoForAutofill(path) ?: return@mapNotNull null
      ChartAutofillImageDto(mimeType = "image/jpeg", data = base64)
    }
    if (encodedImages.isEmpty()) {
      return@withContext ChartAutofillResult.ImagePrepFailed
    }

    val effectiveTimeframe = timeframe?.trim()?.takeIf { it.isNotEmpty() }
      ?: DEFAULT_CHART_AUTOFILL_TIMEFRAME
    val request = ChartAutofillRequestDto(
      kind = "FOOTPRINT",
      timeframe = effectiveTimeframe,
      images = encodedImages,
    )

    try {
      var response = api.autofillChart(
        apiKey = authRepository.anonKey,
        authorization = "Bearer ${session.accessToken}",
        request = request,
      )

      if (response.code() == 401) {
        session = authRepository.getValidSession(forceRefresh = true)
          ?: return@withContext ChartAutofillResult.NotSignedIn
        response = api.autofillChart(
          apiKey = authRepository.anonKey,
          authorization = "Bearer ${session.accessToken}",
          request = request,
        )
      }

      if (response.code() == 401) {
        return@withContext ChartAutofillResult.NotSignedIn
      }

      if (!response.isSuccessful) {
        return@withContext ChartAutofillResult.Error()
      }

      val body = response.body() ?: return@withContext ChartAutofillResult.Error()
      if (!body.error.isNullOrBlank() && body.candles.isEmpty()) {
        return@withContext ChartAutofillResult.Error(body.error)
      }

      ChartAutofillResult.Success(body)
    } catch (e: CancellationException) {
      throw e
    } catch (_: InterruptedIOException) {
      ChartAutofillResult.Error()
    } catch (_: IOException) {
      ChartAutofillResult.Offline
    } catch (_: Exception) {
      ChartAutofillResult.Error()
    }
  }

  suspend fun autofillLiquidity(
    photoPaths: List<String>,
  ): LiquidityAutofillResult = withContext(Dispatchers.IO) {
    if (!sessionStore.aiChartReadingEnabledFlow.first()) {
      return@withContext LiquidityAutofillResult.NotEnabled
    }

    val targetPaths = photoPaths.takeLast(MAX_CHART_AUTOFILL_IMAGES)
    if (targetPaths.isEmpty()) {
      return@withContext LiquidityAutofillResult.NoImages
    }

    val isOnline = runCatching { networkMonitor.isOnline.first() }.getOrDefault(false)
    if (!isOnline) {
      return@withContext LiquidityAutofillResult.Offline
    }

    val api = liquidityAutofillApi ?: return@withContext LiquidityAutofillResult.NotConfigured
    var session = authRepository.getValidSession() ?: return@withContext LiquidityAutofillResult.NotSignedIn

    val encodedImages = targetPaths.mapNotNull { path ->
      val base64 = photoStorage.encodeTradePhotoForAutofill(path) ?: return@mapNotNull null
      ChartAutofillImageDto(mimeType = "image/jpeg", data = base64)
    }
    if (encodedImages.isEmpty()) {
      return@withContext LiquidityAutofillResult.ImagePrepFailed
    }

    val request = LiquidityAutofillRequestDto(
      kind = "LIQUIDITY",
      images = encodedImages,
    )

    try {
      var response = api.autofillLiquidity(
        apiKey = authRepository.anonKey,
        authorization = "Bearer ${session.accessToken}",
        request = request,
      )

      if (response.code() == 401) {
        session = authRepository.getValidSession(forceRefresh = true)
          ?: return@withContext LiquidityAutofillResult.NotSignedIn
        response = api.autofillLiquidity(
          apiKey = authRepository.anonKey,
          authorization = "Bearer ${session.accessToken}",
          request = request,
        )
      }

      if (response.code() == 401) {
        return@withContext LiquidityAutofillResult.NotSignedIn
      }

      if (!response.isSuccessful) {
        return@withContext LiquidityAutofillResult.Error()
      }

      val body = response.body() ?: return@withContext LiquidityAutofillResult.Error()
      if (!body.error.isNullOrBlank() && body.levels.isEmpty() && body.screenshots.isEmpty()) {
        return@withContext LiquidityAutofillResult.Error(body.error)
      }

      LiquidityAutofillResult.Success(body)
    } catch (e: CancellationException) {
      throw e
    } catch (_: InterruptedIOException) {
      LiquidityAutofillResult.Error()
    } catch (_: IOException) {
      LiquidityAutofillResult.Offline
    } catch (_: Exception) {
      LiquidityAutofillResult.Error()
    }
  }
}
