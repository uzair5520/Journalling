package com.example.data.remote

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class AuthCredentialsRequest(
  val email: String,
  val password: String,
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
