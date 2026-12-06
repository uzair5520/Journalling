package com.example.data.remote

import com.squareup.moshi.JsonClass
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST

@JsonClass(generateAdapter = true)
data class ReflectRequestDto(
  val entryId: String,
  val title: String,
  val body: String,
  val mood: String,
  val dateMillis: Long,
)

@JsonClass(generateAdapter = true)
data class ReflectResponseDto(
  val questions: List<String>? = null,
  val error: String? = null,
)

interface SupabaseReflectApi {
  @POST("functions/v1/reflect")
  suspend fun reflect(
    @Header("apikey") apiKey: String,
    @Header("Authorization") authorization: String,
    @Body request: ReflectRequestDto,
  ): Response<ReflectResponseDto>
}
