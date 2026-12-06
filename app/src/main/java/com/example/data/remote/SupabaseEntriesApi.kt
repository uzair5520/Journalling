package com.example.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Query

interface SupabaseEntriesApi {
  @GET("rest/v1/journal_entries")
  suspend fun fetchEntries(
    @Header("apikey") apiKey: String,
    @Header("Authorization") authorization: String,
    @Query("select") select: String = "id,user_id,title,body,date_millis,updated_at,mood,is_deleted",
    @Query("order") order: String = "updated_at.asc",
  ): Response<List<RemoteJournalEntryDto>>

  @POST("rest/v1/journal_entries")
  suspend fun upsertEntries(
    @Header("apikey") apiKey: String,
    @Header("Authorization") authorization: String,
    @Header("Prefer") prefer: String = "resolution=merge-duplicates,return=minimal",
    @Query("on_conflict") onConflict: String = "id",
    @Body entries: List<RemoteJournalEntryDto>,
  ): Response<Unit>
}
