package com.example.data.remote

import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Streaming

interface SupabasePhotosApi {
  @GET("rest/v1/journal_photos")
  suspend fun fetchPhotos(
    @Header("apikey") apiKey: String,
    @Header("Authorization") authorization: String,
    @Query("select") select: String = "id,user_id,entry_id,file_path,updated_at,is_deleted",
    @Query("order") order: String = "updated_at.asc",
  ): Response<List<RemoteJournalPhotoDto>>

  @POST("rest/v1/journal_photos")
  suspend fun upsertPhotos(
    @Header("apikey") apiKey: String,
    @Header("Authorization") authorization: String,
    @Header("Prefer") prefer: String = "resolution=merge-duplicates,return=minimal",
    @Query("on_conflict") onConflict: String = "id",
    @Body photos: List<RemoteJournalPhotoDto>,
  ): Response<Unit>

  @POST("storage/v1/object/journal-photos/{objectPath}")
  suspend fun uploadPhotoObject(
    @Header("apikey") apiKey: String,
    @Header("Authorization") authorization: String,
    @Header("x-upsert") upsert: String = "true",
    @Path(value = "objectPath", encoded = true) objectPath: String,
    @Body body: RequestBody,
  ): Response<Unit>

  @Streaming
  @GET("storage/v1/object/authenticated/journal-photos/{objectPath}")
  suspend fun downloadPhotoObject(
    @Header("apikey") apiKey: String,
    @Header("Authorization") authorization: String,
    @Path(value = "objectPath", encoded = true) objectPath: String,
  ): Response<ResponseBody>
}
