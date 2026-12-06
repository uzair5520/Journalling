package com.example.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Query

interface SupabaseAuthApi {
  @POST("auth/v1/signup")
  suspend fun signUp(
    @Header("apikey") apiKey: String,
    @Body body: AuthCredentialsRequest,
  ): Response<SupabaseAuthResponse>

  @POST("auth/v1/token")
  suspend fun signInWithPassword(
    @Header("apikey") apiKey: String,
    @Query("grant_type") grantType: String = "password",
    @Body body: AuthCredentialsRequest,
  ): Response<SupabaseAuthResponse>

  @POST("auth/v1/token")
  suspend fun refreshToken(
    @Header("apikey") apiKey: String,
    @Query("grant_type") grantType: String = "refresh_token",
    @Body body: RefreshTokenRequest,
  ): Response<SupabaseAuthResponse>

  @POST("auth/v1/logout")
  suspend fun logout(
    @Header("apikey") apiKey: String,
    @Header("Authorization") authorization: String,
  ): Response<Unit>
}
