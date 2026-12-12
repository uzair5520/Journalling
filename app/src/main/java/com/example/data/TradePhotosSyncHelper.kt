package com.example.data

import com.example.data.local.PhotoStorageManager
import com.example.data.local.UserSession
import com.example.data.remote.RemoteTradePhotoDto
import com.example.data.remote.SupabasePhotosApi
import com.example.data.remote.SupabaseTradePhotosApi
import com.example.data.remote.toDomain
import com.example.data.remote.toRemoteDto
import com.example.model.TradePhoto
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import java.util.UUID

internal object TradePhotosSyncHelper {
  suspend fun syncTradePhotos(
    tradePhotosApi: SupabaseTradePhotosApi,
    photosBucketApi: SupabasePhotosApi,
    authRepository: SupabaseAuthRepository,
    tradeRepository: TradeRepository,
    photoStorage: PhotoStorageManager,
    initialSession: UserSession,
    onSessionUpdated: (UserSession) -> Unit,
  ): SyncResult? {
    var session = initialSession
    var fetchResponse = tradePhotosApi.fetchTradePhotos(
      apiKey = authRepository.anonKey,
      authorization = "Bearer ${session.accessToken}",
    )

    if (fetchResponse.code() == 401) {
      session = authRepository.getValidSession(forceRefresh = true)
        ?: return SyncResult.NotSignedIn
      onSessionUpdated(session)
      fetchResponse = tradePhotosApi.fetchTradePhotos(
        apiKey = authRepository.anonKey,
        authorization = "Bearer ${session.accessToken}",
      )
    }

    if (!fetchResponse.isSuccessful) {
      return SyncResult.Error
    }

    val remotePhotos = fetchResponse.body().orEmpty()
    val localPhotos = tradeRepository.getAllTradePhotosForSync()
    val localTradeIds = tradeRepository.getAllTradesForSync().map { it.id }.toSet()

    val remoteById = remotePhotos.associateBy { it.id }
    val localById = localPhotos.associateBy { it.id }

    val toSaveLocally = mutableListOf<TradePhoto>()
    val toPushRemotely = mutableListOf<RemoteTradePhotoDto>()
    var hadTransferError = false

    for (remote in remotePhotos) {
      if (!isValidUuid(remote.id) || !isValidUuid(remote.trade_id)) continue
      if (remote.trade_id !in localTradeIds) continue

      val local = localById[remote.id]
      val remoteWins = local == null || remote.updated_at > local.updatedAt
      val needsMissingLocalFile = local != null &&
        remote.updated_at == local.updatedAt &&
        !remote.is_deleted &&
        !photoStorage.hasLocalPhoto(local.filePath)

      if (remoteWins || needsMissingLocalFile) {
        if (remote.is_deleted) {
          toSaveLocally += remote.toDomain(
            localFilePath = local?.filePath ?: photoStorage.localTradePhotoPath(remote.id),
          )
        } else {
          // Always download when remoteWins (handles replaced screenshots) or when local file is missing.
          val resolvedPath = downloadTradePhoto(
            photosBucketApi = photosBucketApi,
            authRepository = authRepository,
            photoStorage = photoStorage,
            session = session,
            remote = remote,
          )
          if (resolvedPath != null) {
            toSaveLocally += remote.toDomain(localFilePath = resolvedPath)
          } else {
            hadTransferError = true
          }
        }
      }
    }

    for (local in localPhotos) {
      if (local.tradeId !in localTradeIds) continue
      val remote = remoteById[local.id]
      if (remote == null || local.updatedAt > remote.updated_at) {
        val storagePath = "${session.userId}/${local.id}.jpg"
        if (!local.isDeleted) {
          val uploaded = uploadTradePhoto(
            photosBucketApi = photosBucketApi,
            authRepository = authRepository,
            session = session,
            photo = local,
            storagePath = storagePath,
          )
          if (!uploaded) {
            hadTransferError = true
            continue
          }
        }
        toPushRemotely += local.toRemoteDto(storagePath = storagePath)
      }
    }

    tradeRepository.upsertSyncedTradePhotos(toSaveLocally)

    if (toPushRemotely.isNotEmpty()) {
      val pushResponse = tradePhotosApi.upsertTradePhotos(
        apiKey = authRepository.anonKey,
        authorization = "Bearer ${session.accessToken}",
        photos = toPushRemotely,
      )
      if (!pushResponse.isSuccessful) {
        return SyncResult.Error
      }
    }

    return if (hadTransferError) SyncResult.Error else null
  }

  private suspend fun uploadTradePhoto(
    photosBucketApi: SupabasePhotosApi,
    authRepository: SupabaseAuthRepository,
    session: UserSession,
    photo: TradePhoto,
    storagePath: String,
  ): Boolean {
    val file = File(photo.filePath)
    if (!file.exists() || file.length() == 0L) {
      return false
    }
    val requestBody = file.asRequestBody("image/jpeg".toMediaType())
    val response = photosBucketApi.uploadPhotoObject(
      apiKey = authRepository.anonKey,
      authorization = "Bearer ${session.accessToken}",
      objectPath = storagePath,
      body = requestBody,
    )
    return response.isSuccessful
  }

  private suspend fun downloadTradePhoto(
    photosBucketApi: SupabasePhotosApi,
    authRepository: SupabaseAuthRepository,
    photoStorage: PhotoStorageManager,
    session: UserSession,
    remote: RemoteTradePhotoDto,
  ): String? {
    val objectPath = remote.file_path.trimStart('/')
    if (objectPath.isBlank() || objectPath.contains("..")) {
      return null
    }
    val response = photosBucketApi.downloadPhotoObject(
      apiKey = authRepository.anonKey,
      authorization = "Bearer ${session.accessToken}",
      objectPath = objectPath,
    )
    if (!response.isSuccessful) {
      return null
    }
    val body = response.body() ?: return null
    return body.byteStream().use { stream ->
      photoStorage.writeStreamToTradePhoto(remote.id, stream)
    }
  }

  private fun isValidUuid(value: String): Boolean =
    runCatching { UUID.fromString(value) }.isSuccess
}
