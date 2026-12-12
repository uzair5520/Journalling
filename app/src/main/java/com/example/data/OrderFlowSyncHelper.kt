package com.example.data

import com.example.data.local.UserSession
import com.example.data.remote.RemoteObservationFieldDefDto
import com.example.data.remote.RemoteTradeFlowItemDto
import com.example.data.remote.RemoteTradeObservationDto
import com.example.data.remote.SupabaseOrderFlowApi
import com.example.data.remote.toDomain
import com.example.data.remote.toRemoteDto
import com.example.model.ObservationFieldDef
import com.example.model.TradeFlowItem
import com.example.model.TradeFlowItemType
import com.example.model.TradeObservation
import java.util.UUID

internal object OrderFlowSyncHelper {
  suspend fun syncFieldDefs(
    api: SupabaseOrderFlowApi,
    authRepository: SupabaseAuthRepository,
    tradeRepository: TradeRepository,
    initialSession: UserSession,
    onSessionUpdated: (UserSession) -> Unit,
  ): SyncResult? {
    var session = initialSession
    var fetchResponse = api.fetchFieldDefs(
      apiKey = authRepository.anonKey,
      authorization = "Bearer ${session.accessToken}",
    )

    if (fetchResponse.code() == 401) {
      session = authRepository.getValidSession(forceRefresh = true)
        ?: return SyncResult.NotSignedIn
      onSessionUpdated(session)
      fetchResponse = api.fetchFieldDefs(
        apiKey = authRepository.anonKey,
        authorization = "Bearer ${session.accessToken}",
      )
    }

    if (!fetchResponse.isSuccessful) {
      return SyncResult.Error
    }

    val remoteDefs = fetchResponse.body().orEmpty()
    val localDefs = tradeRepository.getAllFieldDefsForSync()

    val remoteById = remoteDefs.associateBy { it.id }
    val remoteByKey = remoteDefs.associateBy { it.key }
    val localById = localDefs.associateBy { it.id }
    val localByKey = localDefs.associateBy { it.key }

    val toSaveLocally = mutableListOf<ObservationFieldDef>()
    val idsToDeleteLocally = mutableListOf<String>()
    val toPushRemotely = mutableListOf<RemoteObservationFieldDefDto>()
    val adoptedRemoteIds = mutableSetOf<String>()

    for (remote in remoteDefs) {
      if (!isValidUuid(remote.id)) continue
      if (remote.key.isBlank() && !remote.is_deleted) continue

      val localByIdMatch = localById[remote.id]
      if (localByIdMatch != null) {
        if (remote.updated_at > localByIdMatch.updatedAt) {
          toSaveLocally += remote.toDomain()
        }
      } else {
        val localSameKey = if (remote.key.isNotBlank()) localByKey[remote.key] else null
        if (localSameKey != null) {
          // Different UUIDs for the same key (e.g., pack added offline on two devices):
          // unify on remote.id and keep whichever has the newer updated_at.
          idsToDeleteLocally += localSameKey.id
          if (remote.updated_at >= localSameKey.updatedAt) {
            toSaveLocally += remote.toDomain()
          } else {
            val unifiedLocal = localSameKey.copy(id = remote.id)
            toSaveLocally += unifiedLocal
            toPushRemotely += unifiedLocal.toRemoteDto()
          }
          adoptedRemoteIds += localSameKey.id
        } else {
          toSaveLocally += remote.toDomain()
        }
      }
    }

    for (local in localDefs) {
      if (local.id in adoptedRemoteIds) continue
      val remote = remoteById[local.id] ?: remoteByKey[local.key]
      if (remote == null || local.updatedAt > remote.updated_at) {
        toPushRemotely += local.toRemoteDto()
      }
    }

    tradeRepository.applySyncedFieldDefs(
      toUpsert = toSaveLocally,
      idsToDelete = idsToDeleteLocally,
    )

    if (toPushRemotely.isNotEmpty()) {
      val pushResponse = api.upsertFieldDefs(
        apiKey = authRepository.anonKey,
        authorization = "Bearer ${session.accessToken}",
        defs = toPushRemotely,
      )
      if (!pushResponse.isSuccessful) {
        return SyncResult.Error
      }
    }

    return null
  }

  suspend fun syncObservations(
    api: SupabaseOrderFlowApi,
    authRepository: SupabaseAuthRepository,
    tradeRepository: TradeRepository,
    initialSession: UserSession,
    onSessionUpdated: (UserSession) -> Unit,
  ): SyncResult? {
    var session = initialSession
    var fetchResponse = api.fetchObservations(
      apiKey = authRepository.anonKey,
      authorization = "Bearer ${session.accessToken}",
    )

    if (fetchResponse.code() == 401) {
      session = authRepository.getValidSession(forceRefresh = true)
        ?: return SyncResult.NotSignedIn
      onSessionUpdated(session)
      fetchResponse = api.fetchObservations(
        apiKey = authRepository.anonKey,
        authorization = "Bearer ${session.accessToken}",
      )
    }

    if (!fetchResponse.isSuccessful) {
      return SyncResult.Error
    }

    val localTradeIds = tradeRepository.getAllTradesForSync().map { it.id }.toSet()
    val remoteObs = fetchResponse.body().orEmpty()
    val localObs = tradeRepository.getAllObservationsForSync()

    val remoteById = remoteObs.associateBy { it.id }
    val remoteByComposite = remoteObs.associateBy { it.trade_id to it.field_key }
    val localById = localObs.associateBy { it.id }
    val localByComposite = localObs.associateBy { it.tradeId to it.fieldKey }

    val toSaveLocally = mutableListOf<TradeObservation>()
    val idsToDeleteLocally = mutableListOf<String>()
    val toPushRemotely = mutableListOf<RemoteTradeObservationDto>()
    val adoptedLocalIds = mutableSetOf<String>()

    for (remote in remoteObs) {
      if (!isValidUuid(remote.id) || !isValidUuid(remote.trade_id)) continue
      if (remote.trade_id !in localTradeIds) continue
      if (remote.field_key.isBlank()) continue

      val localByIdMatch = localById[remote.id]
      if (localByIdMatch != null) {
        if (remote.updated_at > localByIdMatch.updatedAt) {
          toSaveLocally += remote.toDomain()
        }
      } else {
        val localSameComposite = localByComposite[remote.trade_id to remote.field_key]
        if (localSameComposite != null) {
          idsToDeleteLocally += localSameComposite.id
          if (remote.updated_at >= localSameComposite.updatedAt) {
            toSaveLocally += remote.toDomain()
          } else {
            val unifiedLocal = localSameComposite.copy(id = remote.id)
            toSaveLocally += unifiedLocal
            toPushRemotely += unifiedLocal.toRemoteDto()
          }
          adoptedLocalIds += localSameComposite.id
        } else {
          toSaveLocally += remote.toDomain()
        }
      }
    }

    for (local in localObs) {
      if (local.id in adoptedLocalIds) continue
      if (local.tradeId !in localTradeIds) continue
      val remote = remoteById[local.id] ?: remoteByComposite[local.tradeId to local.fieldKey]
      if (remote == null || local.updatedAt > remote.updated_at) {
        toPushRemotely += local.toRemoteDto()
      }
    }

    tradeRepository.applySyncedObservations(
      toUpsert = toSaveLocally,
      idsToDelete = idsToDeleteLocally,
    )

    if (toPushRemotely.isNotEmpty()) {
      val pushResponse = api.upsertObservations(
        apiKey = authRepository.anonKey,
        authorization = "Bearer ${session.accessToken}",
        observations = toPushRemotely,
      )
      if (!pushResponse.isSuccessful) {
        return SyncResult.Error
      }
    }

    return null
  }

  suspend fun syncTradeFlowItems(
    api: SupabaseOrderFlowApi,
    authRepository: SupabaseAuthRepository,
    tradeRepository: TradeRepository,
    initialSession: UserSession,
    onSessionUpdated: (UserSession) -> Unit,
  ): SyncResult? {
    var session = initialSession
    var fetchResponse = api.fetchTradeFlowItems(
      apiKey = authRepository.anonKey,
      authorization = "Bearer ${session.accessToken}",
    )

    if (fetchResponse.code() == 401) {
      session = authRepository.getValidSession(forceRefresh = true)
        ?: return SyncResult.NotSignedIn
      onSessionUpdated(session)
      fetchResponse = api.fetchTradeFlowItems(
        apiKey = authRepository.anonKey,
        authorization = "Bearer ${session.accessToken}",
      )
    }

    if (!fetchResponse.isSuccessful) {
      return SyncResult.Error
    }

    val localTradeIds = tradeRepository.getAllTradesForSync().map { it.id }.toSet()
    val remoteItems = fetchResponse.body().orEmpty()
    val localItems = tradeRepository.getAllTradeFlowItemsForSync()

    val remoteById = remoteItems.associateBy { it.id }
    val localById = localItems.associateBy { it.id }

    val toSaveLocally = mutableListOf<TradeFlowItem>()
    val toPushRemotely = mutableListOf<RemoteTradeFlowItemDto>()

    for (remote in remoteItems) {
      if (!isValidUuid(remote.id) || !isValidUuid(remote.trade_id)) continue
      if (remote.trade_id !in localTradeIds) continue
      if (TradeFlowItemType.fromWire(remote.item_type) == null && !remote.is_deleted) continue
      val local = localById[remote.id]
      if (local == null || remote.updated_at > local.updatedAt) {
        toSaveLocally += remote.toDomain()
      }
    }

    for (local in localItems) {
      if (local.tradeId !in localTradeIds) continue
      val remote = remoteById[local.id]
      if (remote == null || local.updatedAt > remote.updated_at) {
        toPushRemotely += local.toRemoteDto()
      }
    }

    if (toSaveLocally.isNotEmpty()) {
      tradeRepository.upsertSyncedTradeFlowItems(toSaveLocally)
    }

    if (toPushRemotely.isNotEmpty()) {
      val pushResponse = api.upsertTradeFlowItems(
        apiKey = authRepository.anonKey,
        authorization = "Bearer ${session.accessToken}",
        items = toPushRemotely,
      )
      if (!pushResponse.isSuccessful) {
        return SyncResult.Error
      }
    }

    return null
  }

  private fun isValidUuid(value: String): Boolean =
    runCatching { UUID.fromString(value) }.isSuccess
}
