package com.example.data

import com.example.data.local.PhotoStorageManager
import com.example.data.local.SessionStore
import com.example.data.local.UserSession
import com.example.data.remote.RemoteJournalEntryDto
import com.example.data.remote.RemoteJournalPhotoDto
import com.example.data.remote.RemoteTradeDto
import com.example.data.remote.SupabaseEntriesApi
import com.example.data.remote.SupabaseOrderFlowApi
import com.example.data.remote.SupabasePhotosApi
import com.example.data.remote.SupabaseTradePhotosApi
import com.example.data.remote.SupabaseTradesApi
import com.example.data.remote.buildOrderFlowMoshi
import com.example.data.remote.buildTradePhotosMoshi
import com.example.data.remote.buildTradesMoshi
import com.example.data.remote.toDomain
import com.example.data.remote.toRemoteDto
import com.example.model.JournalEntry
import com.example.model.JournalPhoto
import com.example.model.Mood
import com.example.model.Trade
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.asRequestBody
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.io.File
import java.io.IOException
import java.util.UUID

sealed interface SyncResult {
  data class Success(val syncedAtMillis: Long) : SyncResult
  data object Offline : SyncResult
  data object NotSignedIn : SyncResult
  data object NotConfigured : SyncResult
  data object Error : SyncResult
}

class JournalSyncRepository(
  private val journalRepository: JournalRepository,
  private val tradeRepository: TradeRepository,
  private val photoStorage: PhotoStorageManager,
  private val authRepository: SupabaseAuthRepository,
  private val sessionStore: SessionStore,
) {
  private val syncMutex = Mutex()

  val lastSyncedAt: Flow<Long?> = sessionStore.lastSyncedAtFlow

  private val retrofit: Retrofit? by lazy {
    if (!authRepository.isConfigured) return@lazy null
    Retrofit.Builder()
      .baseUrl("${authRepository.supabaseUrl}/")
      .client(authRepository.okHttpClient)
      .addConverterFactory(MoshiConverterFactory.create(authRepository.moshi))
      .build()
  }

  private val entriesApi: SupabaseEntriesApi? by lazy {
    retrofit?.create(SupabaseEntriesApi::class.java)
  }

  private val photosApi: SupabasePhotosApi? by lazy {
    retrofit?.create(SupabasePhotosApi::class.java)
  }

  private val tradesApi: SupabaseTradesApi? by lazy {
    if (!authRepository.isConfigured) return@lazy null
    val tradesMoshi = buildTradesMoshi(authRepository.moshi)
    Retrofit.Builder()
      .baseUrl("${authRepository.supabaseUrl}/")
      .client(authRepository.okHttpClient)
      .addConverterFactory(MoshiConverterFactory.create(tradesMoshi).withNullSerialization())
      .build()
      .create(SupabaseTradesApi::class.java)
  }

  private val orderFlowApi: SupabaseOrderFlowApi? by lazy {
    if (!authRepository.isConfigured) return@lazy null
    val orderFlowMoshi = buildOrderFlowMoshi(authRepository.moshi)
    Retrofit.Builder()
      .baseUrl("${authRepository.supabaseUrl}/")
      .client(authRepository.okHttpClient)
      .addConverterFactory(MoshiConverterFactory.create(orderFlowMoshi).withNullSerialization())
      .build()
      .create(SupabaseOrderFlowApi::class.java)
  }

  private val tradePhotosApi: SupabaseTradePhotosApi? by lazy {
    if (!authRepository.isConfigured) return@lazy null
    val tradePhotosMoshi = buildTradePhotosMoshi(authRepository.moshi)
    Retrofit.Builder()
      .baseUrl("${authRepository.supabaseUrl}/")
      .client(authRepository.okHttpClient)
      .addConverterFactory(MoshiConverterFactory.create(tradePhotosMoshi).withNullSerialization())
      .build()
      .create(SupabaseTradePhotosApi::class.java)
  }

  suspend fun syncAll(): SyncResult = syncMutex.withLock {
    withContext(Dispatchers.IO) {
      val eApi = entriesApi ?: return@withContext SyncResult.NotConfigured
      val pApi = photosApi ?: return@withContext SyncResult.NotConfigured
      val tApi = tradesApi ?: return@withContext SyncResult.NotConfigured
      val ofApi = orderFlowApi ?: return@withContext SyncResult.NotConfigured
      val tpApi = tradePhotosApi ?: return@withContext SyncResult.NotConfigured
      var session = authRepository.getValidSession() ?: return@withContext SyncResult.NotSignedIn

      try {
        // 1. Sync entries first so remote journal_photos foreign keys always resolve.
        val entrySyncOutcome = syncEntriesInternal(eApi, session) { refreshed ->
          session = refreshed
        }
        if (entrySyncOutcome != null) {
          return@withContext entrySyncOutcome
        }

        // 2. Sync photos metadata + private Storage files.
        val photoSyncOutcome = syncPhotosInternal(pApi, session)
        if (photoSyncOutcome != null) {
          return@withContext photoSyncOutcome
        }

        // 3. Sync trades after entries and photos.
        val tradeSyncOutcome = syncTradesInternal(tApi, session) { refreshed ->
          session = refreshed
        }
        if (tradeSyncOutcome != null) {
          return@withContext tradeSyncOutcome
        }

        // 4. Sync observation field definitions after trades.
        val fieldDefSyncOutcome = OrderFlowSyncHelper.syncFieldDefs(
          api = ofApi,
          authRepository = authRepository,
          tradeRepository = tradeRepository,
          initialSession = session,
        ) { refreshed ->
          session = refreshed
        }
        if (fieldDefSyncOutcome != null) {
          return@withContext fieldDefSyncOutcome
        }

        // 5. Sync trade observations after trades and field definitions.
        val observationSyncOutcome = OrderFlowSyncHelper.syncObservations(
          api = ofApi,
          authRepository = authRepository,
          tradeRepository = tradeRepository,
          initialSession = session,
        ) { refreshed ->
          session = refreshed
        }
        if (observationSyncOutcome != null) {
          return@withContext observationSyncOutcome
        }

        // 6. Sync trade_flow_items (footprint candles & CVD points) after trades.
        val flowItemsSyncOutcome = OrderFlowSyncHelper.syncTradeFlowItems(
          api = ofApi,
          authRepository = authRepository,
          tradeRepository = tradeRepository,
          initialSession = session,
        ) { refreshed ->
          session = refreshed
        }
        if (flowItemsSyncOutcome != null) {
          return@withContext flowItemsSyncOutcome
        }

        // 7. Sync trade screenshots (storage bucket + /rest/v1/trade_photos) after trades.
        val tradePhotoSyncOutcome = TradePhotosSyncHelper.syncTradePhotos(
          tradePhotosApi = tpApi,
          photosBucketApi = pApi,
          authRepository = authRepository,
          tradeRepository = tradeRepository,
          photoStorage = photoStorage,
          initialSession = session,
        ) { refreshed ->
          session = refreshed
        }
        if (tradePhotoSyncOutcome != null) {
          return@withContext tradePhotoSyncOutcome
        }

        val syncedAt = System.currentTimeMillis()
        sessionStore.saveLastSyncedAt(syncedAt)
        SyncResult.Success(syncedAt)
      } catch (_: IOException) {
        SyncResult.Offline
      } catch (_: Exception) {
        SyncResult.Error
      }
    }
  }

  private suspend fun syncEntriesInternal(
    api: SupabaseEntriesApi,
    initialSession: UserSession,
    onSessionUpdated: (UserSession) -> Unit,
  ): SyncResult? {
    var session = initialSession
    var fetchResponse = api.fetchEntries(
      apiKey = authRepository.anonKey,
      authorization = "Bearer ${session.accessToken}",
    )

    if (fetchResponse.code() == 401) {
      session = authRepository.getValidSession(forceRefresh = true)
        ?: return SyncResult.NotSignedIn
      onSessionUpdated(session)
      fetchResponse = api.fetchEntries(
        apiKey = authRepository.anonKey,
        authorization = "Bearer ${session.accessToken}",
      )
    }

    if (!fetchResponse.isSuccessful) {
      return SyncResult.Error
    }

    val remoteEntries = fetchResponse.body().orEmpty()
    val localEntries = journalRepository.getAllEntriesForSync()

    val remoteById = remoteEntries.associateBy { it.id }
    val localById = localEntries.associateBy { it.id }

    val toSaveLocally = mutableListOf<JournalEntry>()
    val toPushRemotely = mutableListOf<RemoteJournalEntryDto>()

    for (remote in remoteEntries) {
      if (!isValidUuid(remote.id)) continue
      val local = localById[remote.id]
      if (local == null || remote.updated_at > local.updatedAt) {
        toSaveLocally += remote.toDomain()
      }
    }

    for (local in localEntries) {
      val remote = remoteById[local.id]
      if (remote == null || local.updatedAt > remote.updated_at) {
        toPushRemotely += local.toRemoteDto(userId = session.userId)
      }
    }

    if (toSaveLocally.isNotEmpty()) {
      journalRepository.upsertSyncedEntries(toSaveLocally)
    }

    if (toPushRemotely.isNotEmpty()) {
      val pushResponse = api.upsertEntries(
        apiKey = authRepository.anonKey,
        authorization = "Bearer ${session.accessToken}",
        entries = toPushRemotely,
      )
      if (!pushResponse.isSuccessful) {
        return SyncResult.Error
      }
    }

    return null
  }

  private suspend fun syncPhotosInternal(
    api: SupabasePhotosApi,
    session: UserSession,
  ): SyncResult? {
    val fetchResponse = api.fetchPhotos(
      apiKey = authRepository.anonKey,
      authorization = "Bearer ${session.accessToken}",
    )
    if (!fetchResponse.isSuccessful) {
      return SyncResult.Error
    }

    val remotePhotos = fetchResponse.body().orEmpty()
    val localPhotos = journalRepository.getAllPhotosForSync()
    val localEntryIds = journalRepository.getAllEntriesForSync().map { it.id }.toSet()

    val remoteById = remotePhotos.associateBy { it.id }
    val localById = localPhotos.associateBy { it.id }

    val toSaveLocally = mutableListOf<JournalPhoto>()
    val toPushRemotely = mutableListOf<RemoteJournalPhotoDto>()
    var hadPhotoTransferError = false

    for (remote in remotePhotos) {
      if (!isValidUuid(remote.id) || !isValidUuid(remote.entry_id)) continue
      if (remote.entry_id !in localEntryIds) continue

      val local = localById[remote.id]
      val remoteWins = local == null || remote.updated_at > local.updatedAt
      val needsMissingLocalFile = local != null &&
        remote.updated_at == local.updatedAt &&
        !remote.is_deleted &&
        !photoStorage.hasLocalPhoto(local.filePath)

      if (remoteWins || needsMissingLocalFile) {
        if (remote.is_deleted) {
          // Soft-deleted photo: save tombstone locally without downloading file.
          toSaveLocally += JournalPhoto(
            id = remote.id,
            entryId = remote.entry_id,
            filePath = local?.filePath ?: photoStorage.localPhotoPath(remote.id),
            updatedAt = remote.updated_at,
            isDeleted = true,
          )
        } else {
          val existingPath = local?.filePath
          val resolvedPath = if (existingPath != null && photoStorage.hasLocalPhoto(existingPath)) {
            existingPath
          } else {
            downloadPhoto(api, session, remote)
          }

          if (resolvedPath != null) {
            toSaveLocally += JournalPhoto(
              id = remote.id,
              entryId = remote.entry_id,
              filePath = resolvedPath,
              updatedAt = remote.updated_at,
              isDeleted = false,
            )
          } else {
            hadPhotoTransferError = true
          }
        }
      }
    }

    for (local in localPhotos) {
      val remote = remoteById[local.id]
      if (remote == null || local.updatedAt > remote.updated_at) {
        val storagePath = "${session.userId}/${local.id}.jpg"
        if (!local.isDeleted) {
          val uploaded = uploadPhoto(api, session, local, storagePath)
          if (!uploaded) {
            hadPhotoTransferError = true
            continue
          }
        }
        toPushRemotely += JournalPhoto(
          id = local.id,
          entryId = local.entryId,
          filePath = storagePath,
          updatedAt = local.updatedAt,
          isDeleted = local.isDeleted,
        ).toRemoteDto(userId = session.userId)
      }
    }

    if (toSaveLocally.isNotEmpty()) {
      journalRepository.upsertSyncedPhotos(toSaveLocally)
    }

    if (toPushRemotely.isNotEmpty()) {
      val pushResponse = api.upsertPhotos(
        apiKey = authRepository.anonKey,
        authorization = "Bearer ${session.accessToken}",
        photos = toPushRemotely,
      )
      if (!pushResponse.isSuccessful) {
        return SyncResult.Error
      }
    }

    return if (hadPhotoTransferError) SyncResult.Error else null
  }

  private suspend fun syncTradesInternal(
    api: SupabaseTradesApi,
    initialSession: UserSession,
    onSessionUpdated: (UserSession) -> Unit,
  ): SyncResult? {
    var session = initialSession
    var fetchResponse = api.fetchTrades(
      apiKey = authRepository.anonKey,
      authorization = "Bearer ${session.accessToken}",
    )

    if (fetchResponse.code() == 401) {
      session = authRepository.getValidSession(forceRefresh = true)
        ?: return SyncResult.NotSignedIn
      onSessionUpdated(session)
      fetchResponse = api.fetchTrades(
        apiKey = authRepository.anonKey,
        authorization = "Bearer ${session.accessToken}",
      )
    }

    if (!fetchResponse.isSuccessful) {
      return SyncResult.Error
    }

    val remoteTrades = fetchResponse.body().orEmpty()
    val localTrades = tradeRepository.getAllTradesForSync()

    val remoteById = remoteTrades.associateBy { it.id }
    val localById = localTrades.associateBy { it.id }

    val toSaveLocally = mutableListOf<Trade>()
    val toPushRemotely = mutableListOf<RemoteTradeDto>()

    for (remote in remoteTrades) {
      if (!isValidUuid(remote.id)) continue
      if (remote.instrument.isBlank() && !remote.is_deleted) continue
      val local = localById[remote.id]
      if (local == null || remote.updated_at > local.updatedAt) {
        toSaveLocally += remote.toDomain()
      }
    }

    for (local in localTrades) {
      val remote = remoteById[local.id]
      if (remote == null || local.updatedAt > remote.updated_at) {
        toPushRemotely += local.toRemoteDto(userId = session.userId)
      }
    }

    if (toSaveLocally.isNotEmpty()) {
      tradeRepository.upsertSyncedTrades(toSaveLocally)
    }

    if (toPushRemotely.isNotEmpty()) {
      val pushResponse = api.upsertTrades(
        apiKey = authRepository.anonKey,
        authorization = "Bearer ${session.accessToken}",
        trades = toPushRemotely,
      )
      if (!pushResponse.isSuccessful) {
        return SyncResult.Error
      }
    }

    return null
  }

  private suspend fun uploadPhoto(
    api: SupabasePhotosApi,
    session: UserSession,
    photo: JournalPhoto,
    storagePath: String,
  ): Boolean {
    val file = File(photo.filePath)
    if (!file.exists() || file.length() == 0L) {
      return false
    }
    val requestBody = file.asRequestBody("image/jpeg".toMediaType())
    val response: Response<Unit> = api.uploadPhotoObject(
      apiKey = authRepository.anonKey,
      authorization = "Bearer ${session.accessToken}",
      objectPath = storagePath,
      body = requestBody,
    )
    return response.isSuccessful
  }

  private suspend fun downloadPhoto(
    api: SupabasePhotosApi,
    session: UserSession,
    remote: RemoteJournalPhotoDto,
  ): String? {
    val objectPath = remote.file_path.trimStart('/')
    if (objectPath.isBlank() || objectPath.contains("..")) {
      return null
    }
    val response = api.downloadPhotoObject(
      apiKey = authRepository.anonKey,
      authorization = "Bearer ${session.accessToken}",
      objectPath = objectPath,
    )
    if (!response.isSuccessful) {
      return null
    }
    val body = response.body() ?: return null
    return body.byteStream().use { stream ->
      photoStorage.writeStreamToPhoto(remote.id, stream)
    }
  }

  private fun isValidUuid(value: String): Boolean =
    runCatching { UUID.fromString(value) }.isSuccess

  private fun RemoteJournalEntryDto.toDomain(): JournalEntry =
    JournalEntry(
      id = id,
      title = title,
      body = body,
      dateMillis = date_millis,
      updatedAt = updated_at,
      mood = Mood.entries.firstOrNull { it.name == mood } ?: Mood.CALM,
      isDeleted = is_deleted,
    )

  private fun JournalEntry.toRemoteDto(userId: String): RemoteJournalEntryDto =
    RemoteJournalEntryDto(
      id = id,
      user_id = userId,
      title = title,
      body = body,
      date_millis = dateMillis,
      updated_at = updatedAt,
      mood = mood.name,
      is_deleted = isDeleted,
    )

  private fun JournalPhoto.toRemoteDto(userId: String): RemoteJournalPhotoDto =
    RemoteJournalPhotoDto(
      id = id,
      user_id = userId,
      entry_id = entryId,
      file_path = filePath,
      updated_at = updatedAt,
      is_deleted = isDeleted,
    )
}
