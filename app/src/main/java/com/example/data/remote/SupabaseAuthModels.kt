package com.example.data.remote

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class AuthCredentialsRequest(
  val email: String,
  val password: String,
)

@JsonClass(generateAdapter = true)
data class RefreshTokenRequest(
  val refresh_token: String,
)

@JsonClass(generateAdapter = true)
data class SupabaseUserDto(
  val id: String,
  val email: String? = null,
)

@JsonClass(generateAdapter = true)
data class SupabaseAuthResponse(
  val access_token: String? = null,
  val refresh_token: String? = null,
  val expires_in: Long? = null,
  val user: SupabaseUserDto? = null,
  val id: String? = null,
  val email: String? = null,
)

@JsonClass(generateAdapter = true)
data class SupabaseErrorResponse(
  val msg: String? = null,
  val message: String? = null,
  val error_description: String? = null,
  val error: String? = null,
)

@JsonClass(generateAdapter = true)
data class RemoteJournalEntryDto(
  val id: String,
  val user_id: String,
  val title: String,
  val body: String,
  val date_millis: Long,
  val updated_at: Long,
  val mood: String,
  val is_deleted: Boolean,
)

@JsonClass(generateAdapter = true)
data class RemoteJournalPhotoDto(
  val id: String,
  val user_id: String,
  val entry_id: String,
  val file_path: String,
  val updated_at: Long,
  val is_deleted: Boolean,
)

