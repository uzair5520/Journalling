package com.example.data.remote

import com.squareup.moshi.JsonClass
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST

@JsonClass(generateAdapter = true)
data class ReviewStatsDto(
  val entryCount: Int,
  val activeDays: Int,
  val photoCount: Int,
  val moodCounts: Map<String, Int>,
)

@JsonClass(generateAdapter = true)
data class ReviewEntryDto(
  val date: String,
  val mood: String,
  val title: String,
  val body: String,
)

@JsonClass(generateAdapter = true)
data class ReviewRequestDto(
  val period: String,
  val label: String,
  val stats: ReviewStatsDto,
  val entries: List<ReviewEntryDto>,
)

@JsonClass(generateAdapter = true)
data class ReviewResponseDto(
  val summary: String? = null,
  val themes: List<String>? = null,
  val moodPattern: String? = null,
  val suggestions: List<String>? = null,
  val error: String? = null,
)

interface SupabaseReviewApi {
  @POST("functions/v1/review")
  suspend fun generateReview(
    @Header("apikey") apiKey: String,
    @Header("Authorization") authorization: String,
    @Body request: ReviewRequestDto,
  ): Response<ReviewResponseDto>
}
