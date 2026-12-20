package com.example.data

import androidx.room.withTransaction
import com.example.data.local.JournalDatabase
import com.example.data.local.ObservationFieldDefDao
import com.example.data.local.SessionStore
import com.example.data.local.TradeDao
import com.example.data.local.TradeFlowItemDao
import com.example.data.local.TradeFlowItemEntity
import com.example.data.local.TradeObservationDao
import com.example.data.local.TradeObservationEntity
import com.example.data.local.TradePhotoDao
import com.example.data.local.TradePhotoEntity
import com.example.data.local.toDomain
import com.example.data.local.toEntity
import com.example.model.ObservationFieldDef
import com.example.model.ObservationKind
import com.example.model.ObservationSection
import com.example.model.ObservationSource
import com.example.model.ObservationValueType
import com.example.model.OrderFlowFieldCatalog
import com.example.model.OrderFlowInputValue
import com.example.model.OrderFlowNumberParser
import com.example.model.StarterPack
import com.example.model.Trade
import com.example.model.TradeCalculator
import com.example.model.TradeFlowItem
import com.example.model.TradeFlowItemType
import com.example.model.TradeObservation
import com.example.model.TradePhoto
import com.example.model.TradingSessionsConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID

class TradeRepository(
  private val database: JournalDatabase,
  private val tradeDao: TradeDao,
  private val tradeObservationDao: TradeObservationDao,
  private val observationFieldDefDao: ObservationFieldDefDao,
  private val tradePhotoDao: TradePhotoDao,
  private val tradeFlowItemDao: TradeFlowItemDao,
  private val sessionStore: SessionStore,
) {
  val activeTrades: Flow<List<Trade>> =
    tradeDao.getActiveTrades().map { entities ->
      entities.map { it.toDomain() }
    }

  val activeClosedTradeObservations: Flow<List<TradeObservation>> =
    tradeObservationDao.observeActiveClosedTradeObservations().map { entities ->
      entities.map { it.toDomain() }
    }

  val activePhotoCountsByTrade: Flow<Map<String, Int>> =
    tradePhotoDao.observeActivePhotoCountsByTrade().map { rows ->
      rows.associate { it.tradeId to it.photoCount }
    }

  val activeFieldDefs: Flow<List<ObservationFieldDef>> =
    observationFieldDefDao.getActiveFieldDefs().map { entities ->
      entities.map { it.toDomain() }.distinctBy { it.key }
    }

  val hiddenFieldDefs: Flow<List<ObservationFieldDef>> =
    observationFieldDefDao.getHiddenFieldDefs().map { entities ->
      entities.map { it.toDomain() }.distinctBy { it.key }
    }

  val allFieldDefsIncludingDeleted: Flow<List<ObservationFieldDef>> =
    observationFieldDefDao.observeAllFieldDefsIncludingDeleted().map { entities ->
      entities.map { it.toDomain() }
    }

  val sessionsConfig: Flow<TradingSessionsConfig> =
    sessionStore.tradingSessionsConfigFlow

  val draftJson: Flow<String?> =
    sessionStore.tradeDraftJsonFlow

  suspend fun getActiveTradeById(id: String): Trade? =
    tradeDao.getActiveTradeById(id)?.toDomain()

  suspend fun getActiveObservationsForTrade(tradeId: String): List<TradeObservation> =
    tradeObservationDao.getActiveObservationsForTrade(tradeId).map { it.toDomain() }

  suspend fun getActivePhotosForTrade(tradeId: String): List<TradePhoto> =
    tradePhotoDao.getActivePhotosForTrade(tradeId).map { it.toDomain() }

  suspend fun getActiveFlowItemsForTrade(tradeId: String): List<TradeFlowItem> =
    tradeFlowItemDao.getActiveItemsForTrade(tradeId).map { it.toDomain() }

  suspend fun saveTradeWithDetails(
    trade: Trade,
    inputsByFieldKey: Map<String, OrderFlowInputValue>,
    activePhotos: List<TradePhoto>,
    activeFlowItems: List<TradeFlowItem> = emptyList(),
    nowMillis: Long = System.currentTimeMillis(),
  ) {
    database.withTransaction {
      tradeDao.upsertTrade(trade.toEntity())

      val existingRows = tradeObservationDao.getAllObservationsForTrade(trade.id)
      val existingByKey = existingRows.associateBy { it.fieldKey }

      val allDefsByKey = observationFieldDefDao.getAllFieldDefsIncludingDeleted()
        .map { it.toDomain() }
        .associateBy { it.key }

      val keysToInspect = linkedSetOf<String>()
      keysToInspect.addAll(inputsByFieldKey.keys)
      keysToInspect.addAll(existingByKey.keys)

      val toUpsert = mutableListOf<TradeObservationEntity>()

      for (fieldKey in keysToInspect) {
        val existing = existingByKey[fieldKey]?.toDomain()
        val builtIn = OrderFlowFieldCatalog.builtInByKey[fieldKey]
        val customDef = allDefsByKey[fieldKey]

        val section = builtIn?.section
          ?: customDef?.section
          ?: existing?.section
          ?: continue
        val valueType = builtIn?.valueType
          ?: customDef?.valueType
          ?: existing?.let { inferValueTypeFromObservation(it) }
          ?: ObservationValueType.TEXT
        val kind = builtIn?.kind
          ?: customDef?.kind
          ?: existing?.kind
          ?: section.defaultKind

        val input = inputsByFieldKey[fieldKey] ?: OrderFlowInputValue()
        val isEmpty = input.isEmptyFor(valueType)

        if (isEmpty) {
          if (existing != null && !existing.isDeleted) {
            toUpsert += existing.copy(
              valueText = null,
              valueNum = null,
              valueBool = null,
              note = null,
              updatedAt = nowMillis,
              isDeleted = true,
            ).toEntity()
          }
          continue
        }

        val nextNum = if (valueType == ObservationValueType.NUMBER) {
          OrderFlowNumberParser.parseDecimal(input.textValue)
        } else {
          null
        }
        val nextText = if (valueType == ObservationValueType.TEXT || valueType == ObservationValueType.CHOICE) {
          input.textValue.trim().ifEmpty { null }
        } else {
          null
        }
        val nextBool = if (valueType == ObservationValueType.YES_NO) {
          input.boolValue
        } else {
          null
        }
        val nextNote = input.note?.trim()?.ifEmpty { null }

        val unchanged = existing != null &&
          !existing.isDeleted &&
          existing.section == section &&
          existing.kind == kind &&
          existing.valueText == nextText &&
          decimalsEqual(existing.valueNum, nextNum) &&
          existing.valueBool == nextBool &&
          existing.note == nextNote &&
          existing.source == input.source

        if (!unchanged) {
          toUpsert += TradeObservation(
            id = existing?.id ?: UUID.randomUUID().toString(),
            tradeId = trade.id,
            section = section,
            fieldKey = fieldKey,
            kind = kind,
            valueText = nextText,
            valueNum = nextNum,
            valueBool = nextBool,
            note = nextNote,
            source = input.source,
            updatedAt = nowMillis,
            isDeleted = false,
          ).toEntity()
        }
      }

      if (toUpsert.isNotEmpty()) {
        tradeObservationDao.upsertObservations(toUpsert)
      }

      val existingPhotoEntities = tradePhotoDao.getAllPhotosForTrade(trade.id)
      val existingPhotosById = existingPhotoEntities.associateBy { it.id }
      val activePhotosById = activePhotos.associateBy { it.id }
      val photosToUpsert = mutableListOf<TradePhotoEntity>()

      for (existingEntity in existingPhotoEntities) {
        if (!existingEntity.isDeleted && existingEntity.id !in activePhotosById) {
          photosToUpsert += existingEntity.copy(
            isDeleted = true,
            updatedAt = nowMillis,
          )
        }
      }

      for (active in activePhotos) {
        val cleanDescription = active.description?.trim()?.ifEmpty { null }
        val cleanCustomLabel = com.example.model.TradePhotoCategory.normalizeCustomLabel(
          active.category,
          active.customLabel,
        )
        val cleanAnnotations = com.example.model.AnnotationCodec.normalizeJson(active.annotations)
        val existingEntity = existingPhotosById[active.id]
        val unchanged = existingEntity != null &&
          !existingEntity.isDeleted &&
          existingEntity.tradeId == trade.id &&
          existingEntity.category == active.category.name &&
          existingEntity.customLabel == cleanCustomLabel &&
          existingEntity.description == cleanDescription &&
          existingEntity.takenTimeMillis == active.takenTimeMillis &&
          existingEntity.filePath == active.filePath &&
          existingEntity.annotations == cleanAnnotations &&
          active.updatedAt <= existingEntity.updatedAt

        if (!unchanged) {
          photosToUpsert += active.copy(
            tradeId = trade.id,
            customLabel = cleanCustomLabel,
            description = cleanDescription,
            annotations = cleanAnnotations,
            updatedAt = maxOf(active.updatedAt, nowMillis),
            isDeleted = false,
          ).toEntity()
        }
      }

      if (photosToUpsert.isNotEmpty()) {
        tradePhotoDao.upsertPhotos(photosToUpsert)
      }

      val managedFlowTypes = setOf(
        TradeFlowItemType.FOOTPRINT_CANDLE.name,
        TradeFlowItemType.CVD_POINT.name,
        TradeFlowItemType.LIQUIDITY_LEVEL.name,
        TradeFlowItemType.LIQUIDITY_SNAPSHOT.name,
        TradeFlowItemType.BOOK_EVENT.name,
      )
      val existingFlowEntities = tradeFlowItemDao.getAllItemsForTrade(trade.id)
      val existingFlowById = existingFlowEntities.associateBy { it.id }
      val activeFlowManaged = activeFlowItems.filter {
        !it.isDeleted && (
          it.itemType == TradeFlowItemType.FOOTPRINT_CANDLE ||
            it.itemType == TradeFlowItemType.CVD_POINT ||
            it.itemType == TradeFlowItemType.LIQUIDITY_LEVEL ||
            it.itemType == TradeFlowItemType.LIQUIDITY_SNAPSHOT ||
            it.itemType == TradeFlowItemType.BOOK_EVENT
          )
      }
      val activeFlowById = activeFlowManaged.associateBy { it.id }
      val flowToUpsert = mutableListOf<TradeFlowItemEntity>()

      for (existingEntity in existingFlowEntities) {
        if (existingEntity.itemType in managedFlowTypes &&
          !existingEntity.isDeleted &&
          existingEntity.id !in activeFlowById
        ) {
          flowToUpsert += existingEntity.copy(
            isDeleted = true,
            updatedAt = nowMillis,
          )
        }
      }

      for (active in activeFlowManaged) {
        val cleanData = active.dataJson.ifBlank { "{}" }
        val existingEntity = existingFlowById[active.id]
        val unchanged = existingEntity != null &&
          !existingEntity.isDeleted &&
          existingEntity.tradeId == trade.id &&
          existingEntity.itemType == active.itemType.name &&
          existingEntity.sortOrder == active.sortOrder &&
          existingEntity.data == cleanData &&
          existingEntity.source == active.source.name &&
          active.updatedAt <= existingEntity.updatedAt

        if (!unchanged) {
          flowToUpsert += active.copy(
            tradeId = trade.id,
            dataJson = cleanData,
            updatedAt = maxOf(active.updatedAt, nowMillis),
            isDeleted = false,
          ).toEntity()
        }
      }

      if (flowToUpsert.isNotEmpty()) {
        tradeFlowItemDao.upsertItems(flowToUpsert)
      }
    }
  }

  suspend fun addCustomField(
    section: ObservationSection,
    label: String,
    valueType: ObservationValueType,
    choices: List<String>,
    nowMillis: Long = System.currentTimeMillis(),
  ): ObservationFieldDef {
    val cleanLabel = label.trim()
    val cleanChoices = if (valueType == ObservationValueType.CHOICE) {
      choices.map { it.trim() }.filter { it.isNotEmpty() }.distinctBy { it.lowercase() }
    } else {
      emptyList()
    }
    return database.withTransaction {
      val nextSortOrder = observationFieldDefDao.getMaxSortOrderForSection(section.name) + 1
      val def = ObservationFieldDef(
        id = UUID.randomUUID().toString(),
        section = section,
        key = OrderFlowFieldCatalog.newCustomFieldKey(),
        label = cleanLabel,
        valueType = valueType,
        kind = section.defaultKind,
        choices = cleanChoices,
        sortOrder = nextSortOrder,
        updatedAt = nowMillis,
        isDeleted = false,
      )
      observationFieldDefDao.upsertFieldDef(def.toEntity())
      def
    }
  }

  suspend fun addStarterPack(
    pack: StarterPack,
    nowMillis: Long = System.currentTimeMillis(),
  ): Boolean = database.withTransaction {
    val allExisting = observationFieldDefDao.getAllFieldDefsIncludingDeleted()
    if (allExisting.any { it.key.startsWith(pack.keyPrefix) }) {
      return@withTransaction false
    }
    val nextSortOrder = observationFieldDefDao.getMaxSortOrderForSection(pack.section.name) + 1
    val defs = OrderFlowFieldCatalog.starterPackDefs(
      pack = pack,
      startingSortOrder = nextSortOrder,
      nowMillis = nowMillis,
    )
    observationFieldDefDao.upsertFieldDefs(defs.map { it.toEntity() })
    true
  }

  suspend fun renameFieldDef(
    id: String,
    newLabel: String,
    nowMillis: Long = System.currentTimeMillis(),
  ) {
    val trimmed = newLabel.trim()
    if (trimmed.isEmpty()) return
    database.withTransaction {
      val existing = observationFieldDefDao.getFieldDefById(id) ?: return@withTransaction
      if (existing.label == trimmed) return@withTransaction
      observationFieldDefDao.upsertFieldDef(
        existing.copy(
          label = trimmed,
          updatedAt = nowMillis,
        ),
      )
    }
  }

  suspend fun moveFieldDef(
    section: ObservationSection,
    id: String,
    moveUp: Boolean,
    nowMillis: Long = System.currentTimeMillis(),
  ) {
    database.withTransaction {
      val sectionDefs = observationFieldDefDao.getAllFieldDefsIncludingDeleted()
        .filter { !it.isDeleted && it.section == section.name }
        .sortedWith(compareBy({ it.sortOrder }, { it.updatedAt }, { it.id }))
        .toMutableList()
      val index = sectionDefs.indexOfFirst { it.id == id }
      if (index == -1) return@withTransaction
      val swapIndex = if (moveUp) index - 1 else index + 1
      if (swapIndex !in sectionDefs.indices) return@withTransaction

      val item = sectionDefs.removeAt(index)
      sectionDefs.add(swapIndex, item)

      val updatedEntities = sectionDefs.mapIndexedNotNull { idx, entity ->
        if (entity.sortOrder != idx) {
          entity.copy(sortOrder = idx, updatedAt = nowMillis)
        } else {
          null
        }
      }
      if (updatedEntities.isNotEmpty()) {
        observationFieldDefDao.upsertFieldDefs(updatedEntities)
      }
    }
  }

  suspend fun hideFieldDef(id: String, nowMillis: Long = System.currentTimeMillis()) {
    database.withTransaction {
      val existing = observationFieldDefDao.getFieldDefById(id) ?: return@withTransaction
      if (!existing.isDeleted) {
        observationFieldDefDao.upsertFieldDef(
          existing.copy(isDeleted = true, updatedAt = nowMillis),
        )
      }
    }
  }

  suspend fun restoreFieldDef(id: String, nowMillis: Long = System.currentTimeMillis()) {
    database.withTransaction {
      val existing = observationFieldDefDao.getFieldDefById(id) ?: return@withTransaction
      if (existing.isDeleted) {
        observationFieldDefDao.upsertFieldDef(
          existing.copy(isDeleted = false, updatedAt = nowMillis),
        )
      }
    }
  }

  suspend fun softDeleteTrade(id: String, updatedAt: Long = System.currentTimeMillis()) {
    tradeDao.setDeleted(id = id, isDeleted = true, updatedAt = updatedAt)
  }

  suspend fun restoreTrade(id: String, updatedAt: Long = System.currentTimeMillis()) {
    tradeDao.setDeleted(id = id, isDeleted = false, updatedAt = updatedAt)
  }

  suspend fun getAllTradesForSync(): List<Trade> =
    tradeDao.getAllTradesIncludingDeleted().map { it.toDomain() }

  suspend fun upsertSyncedTrades(trades: List<Trade>) {
    if (trades.isNotEmpty()) {
      tradeDao.upsertTrades(trades.map { it.toEntity() })
    }
  }

  suspend fun getAllFieldDefsForSync(): List<ObservationFieldDef> =
    observationFieldDefDao.getAllFieldDefsIncludingDeleted().map { it.toDomain() }

  suspend fun applySyncedFieldDefs(
    toUpsert: List<ObservationFieldDef>,
    idsToDelete: List<String>,
  ) {
    if (toUpsert.isEmpty() && idsToDelete.isEmpty()) return
    database.withTransaction {
      if (idsToDelete.isNotEmpty()) {
        observationFieldDefDao.deleteByIds(idsToDelete)
      }
      if (toUpsert.isNotEmpty()) {
        observationFieldDefDao.upsertFieldDefs(toUpsert.map { it.toEntity() })
      }
    }
  }

  suspend fun getAllObservationsForSync(): List<TradeObservation> =
    tradeObservationDao.getAllObservationsIncludingDeleted().map { it.toDomain() }

  suspend fun applySyncedObservations(
    toUpsert: List<TradeObservation>,
    idsToDelete: List<String>,
  ) {
    if (toUpsert.isEmpty() && idsToDelete.isEmpty()) return
    database.withTransaction {
      if (idsToDelete.isNotEmpty()) {
        tradeObservationDao.deleteByIds(idsToDelete)
      }
      if (toUpsert.isNotEmpty()) {
        tradeObservationDao.upsertObservations(toUpsert.map { it.toEntity() })
      }
    }
  }

  suspend fun getAllTradePhotosForSync(): List<TradePhoto> =
    tradePhotoDao.getAllPhotosIncludingDeleted().map { it.toDomain() }

  suspend fun upsertSyncedTradePhotos(photos: List<TradePhoto>) {
    if (photos.isNotEmpty()) {
      tradePhotoDao.upsertPhotos(photos.map { it.toEntity() })
    }
  }

  suspend fun getAllTradeFlowItemsForSync(): List<TradeFlowItem> =
    tradeFlowItemDao.getAllItemsIncludingDeleted().map { it.toDomain() }

  suspend fun upsertSyncedTradeFlowItems(items: List<TradeFlowItem>) {
    if (items.isNotEmpty()) {
      tradeFlowItemDao.upsertItems(items.map { it.toEntity() })
    }
  }

  suspend fun saveSessionsConfig(config: TradingSessionsConfig) {
    sessionStore.saveTradingSessionsConfig(config)
  }

  suspend fun resetSessionsConfig() {
    sessionStore.resetTradingSessionsConfig()
  }

  suspend fun readDraftJsonOnce(): String? =
    sessionStore.tradeDraftJsonFlow.first()

  suspend fun saveDraftJson(json: String) {
    sessionStore.saveTradeDraftJson(json)
  }

  suspend fun clearDraftJson() {
    sessionStore.clearTradeDraftJson()
  }

  private fun decimalsEqual(a: java.math.BigDecimal?, b: java.math.BigDecimal?): Boolean {
    if (a == null && b == null) return true
    if (a == null || b == null) return false
    return a.compareTo(b) == 0
  }

  private fun inferValueTypeFromObservation(obs: TradeObservation): ObservationValueType = when {
    obs.valueNum != null -> ObservationValueType.NUMBER
    obs.valueBool != null -> ObservationValueType.YES_NO
    else -> ObservationValueType.TEXT
  }
}
