package com.example.data

import com.example.data.local.SessionStore
import com.example.data.remote.ReviewEntryDto
import com.example.data.remote.ReviewRequestDto
import com.example.data.remote.ReviewResponseDto
import com.example.data.remote.ReviewStatsDto
import com.example.data.remote.SupabaseReviewApi
import com.example.model.JournalEntry
import com.example.model.PeriodReviewContent
import com.example.model.ReviewPeriodStats
import com.example.model.ReviewPeriodWindow
import com.squareup.moshi.JsonAdapter
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Types
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.io.IOException
import java.io.InterruptedIOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class CachedReviewDto(
  val periodKey: String,
  val summary: String,
  val themes: List<String>,
  val moodPattern: String,
  val suggestions: List<String>,
  val generatedAtMillis: Long,
)

sealed interface ReviewResult {
  data class Success(val review: PeriodReviewContent) : ReviewResult
  data object NotEnabled : ReviewResult
  data object NotConfigured : ReviewResult
  data object NotSignedIn : ReviewResult
  data object NoEntries : ReviewResult
  data object Offline : ReviewResult
  data class Error(val message: String? = null) : ReviewResult
}

class AiReviewRepository(
  private val authRepository: SupabaseAuthRepository,
  private val sessionStore: SessionStore,
) {
  val aiReviewEnabled: Flow<Boolean> = sessionStore.aiReviewEnabledFlow

  private val cacheMutex = Mutex()

  private val cacheMapType = Types.newParameterizedType(
    Map::class.java,
    String::class.java,
    CachedReviewDto::class.java,
  )

  private val cacheAdapter: JsonAdapter<Map<String, CachedReviewDto>> by lazy {
    authRepository.moshi.adapter(cacheMapType)
  }

  private val reviewResponseAdapter: JsonAdapter<ReviewResponseDto> by lazy {
    authRepository.moshi.adapter(ReviewResponseDto::class.java)
  }

  val cachedReviews: Flow<Map<String, PeriodReviewContent>> =
    sessionStore.aiReviewCacheJsonFlow.map { json ->
      parseCache(json).mapValues { (_, dto) ->
        PeriodReviewContent(
          periodKey = dto.periodKey,
          summary = dto.summary,
          themes = dto.themes,
          moodPattern = dto.moodPattern,
          suggestions = dto.suggestions,
          generatedAtMillis = dto.generatedAtMillis,
        )
      }
    }.flowOn(Dispatchers.Default)

  private val reviewClient by lazy {
    authRepository.okHttpClient.newBuilder()
      .connectTimeout(10, TimeUnit.SECONDS)
      .writeTimeout(15, TimeUnit.SECONDS)
      .readTimeout(35, TimeUnit.SECONDS)
      .callTimeout(35, TimeUnit.SECONDS)
      .build()
  }

  private val reviewApi: SupabaseReviewApi? by lazy {
    if (!authRepository.isConfigured) return@lazy null
    Retrofit.Builder()
      .baseUrl("${authRepository.supabaseUrl}/")
      .client(reviewClient)
      .addConverterFactory(MoshiConverterFactory.create(authRepository.moshi))
      .build()
      .create(SupabaseReviewApi::class.java)
  }

  suspend fun setAiReviewEnabled(enabled: Boolean) {
    sessionStore.setAiReviewEnabled(enabled)
  }

  suspend fun generateReview(
    window: ReviewPeriodWindow,
    stats: ReviewPeriodStats,
    periodEntries: List<JournalEntry>,
  ): ReviewResult = withContext(Dispatchers.IO) {
    if (!sessionStore.aiReviewEnabledFlow.first()) {
      return@withContext ReviewResult.NotEnabled
    }
    if (periodEntries.isEmpty()) {
      return@withContext ReviewResult.NoEntries
    }

    val api = reviewApi ?: return@withContext ReviewResult.NotConfigured
    var session = authRepository.getValidSession() ?: return@withContext ReviewResult.NotSignedIn

    val dateFormatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val preparedEntries = periodEntries
      .sortedByDescending { it.dateMillis }
      .take(MAX_REVIEW_ENTRIES)
      .map { entry ->
        ReviewEntryDto(
          date = dateFormatter.format(Date(entry.dateMillis)),
          mood = entry.mood.name,
          title = entry.title.trim().take(MAX_TITLE_CHARS),
          body = entry.body.trim().take(MAX_BODY_CHARS),
        )
      }

    val request = ReviewRequestDto(
      period = window.period.apiValue,
      label = window.label,
      stats = ReviewStatsDto(
        entryCount = stats.entryCount,
        activeDays = stats.activeDays,
        photoCount = stats.photoCount,
        moodCounts = stats.moodCounts.entries.associate { (mood, count) -> mood.name to count },
      ),
      entries = preparedEntries,
    )

    try {
      var response = api.generateReview(
        apiKey = authRepository.anonKey,
        authorization = "Bearer ${session.accessToken}",
        request = request,
      )

      if (response.code() == 401) {
        session = authRepository.getValidSession(forceRefresh = true)
          ?: return@withContext ReviewResult.NotSignedIn
        response = api.generateReview(
          apiKey = authRepository.anonKey,
          authorization = "Bearer ${session.accessToken}",
          request = request,
        )
      }

      if (response.code() == 401) {
        return@withContext ReviewResult.NotSignedIn
      }

      if (!response.isSuccessful) {
        val rawError = runCatching { response.errorBody()?.string() }.getOrNull()
        val parsedError = rawError?.let { runCatching { reviewResponseAdapter.fromJson(it) }.getOrNull() }
        val errorMessage = parsedError?.error?.trim()?.takeIf { it.isNotEmpty() }
        return@withContext ReviewResult.Error(errorMessage)
      }

      val body = response.body()
      val summary = body?.summary?.trim().orEmpty()
      val themes = body?.themes.orEmpty().map { it.trim() }.filter { it.isNotEmpty() }
      val moodPattern = body?.moodPattern?.trim().orEmpty()
      val suggestions = body?.suggestions.orEmpty().map { it.trim() }.filter { it.isNotEmpty() }

      if (summary.isEmpty() && themes.isEmpty() && moodPattern.isEmpty() && suggestions.isEmpty()) {
        val errorMessage = body?.error?.trim()?.takeIf { it.isNotEmpty() }
        return@withContext ReviewResult.Error(errorMessage)
      }

      val review = PeriodReviewContent(
        periodKey = window.periodKey,
        summary = summary,
        themes = themes,
        moodPattern = moodPattern,
        suggestions = suggestions,
        generatedAtMillis = System.currentTimeMillis(),
      )
      saveCachedReview(review)
      ReviewResult.Success(review)
    } catch (e: CancellationException) {
      throw e
    } catch (_: InterruptedIOException) {
      ReviewResult.Error(null)
    } catch (_: IOException) {
      ReviewResult.Offline
    } catch (_: Exception) {
      ReviewResult.Error(null)
    }
  }

  private fun parseCache(json: String?): Map<String, CachedReviewDto> {
    if (json.isNullOrBlank()) return emptyMap()
    return runCatching { cacheAdapter.fromJson(json) }.getOrNull().orEmpty()
  }

  private suspend fun saveCachedReview(review: PeriodReviewContent) {
    cacheMutex.withLock {
      val current = parseCache(sessionStore.aiReviewCacheJsonFlow.first()).toMutableMap()
      current[review.periodKey] = CachedReviewDto(
        periodKey = review.periodKey,
        summary = review.summary,
        themes = review.themes,
        moodPattern = review.moodPattern,
        suggestions = review.suggestions,
        generatedAtMillis = review.generatedAtMillis,
      )
      sessionStore.saveAiReviewCacheJson(cacheAdapter.toJson(current))
    }
  }

  private companion object {
    const val MAX_REVIEW_ENTRIES = 40
    const val MAX_TITLE_CHARS = 100
    const val MAX_BODY_CHARS = 600
  }
}
