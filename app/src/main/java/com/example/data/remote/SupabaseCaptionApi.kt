package com.example.data.remote

import com.squareup.moshi.JsonClass
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST

@JsonClass(generateAdapter = true)
data class CaptionRequestDto(
  val entryId: String,
  val photoId: String,
  val imageBase64: String,
  val mimeType: String = "image/jpeg",
  val mood: String,
)

@JsonClass(generateAdapter = true)
data class CaptionResponseDto(
  val caption: String? = null,
  val prompt: String? = null,
  val error: String? = null,
)

interface SupabaseCaptionApi {
  @POST("functions/v1/caption")
  suspend fun suggestCaption(
    @Header("apikey") apiKey: String,
    @Header("Authorization") authorization: String,
    @Body request: CaptionRequestDto,
  ): Response<CaptionResponseDto>
}
