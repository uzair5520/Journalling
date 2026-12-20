package com.example.ui

import com.example.data.remote.AutofillCvdShownDto
import com.example.model.AnnotationCodec
import com.example.model.AutofillTimestampCollision
import com.example.model.FootprintCandleCodec
import com.example.model.KARACHI_ZONE_ID
import com.example.model.LiquiditySnapshotCodec
import com.example.model.LiquiditySnapshotDraft
import com.example.model.ObservationSource
import com.example.model.TradeDirection
import com.example.model.TradeFlowSource
import com.example.model.TradeStatus
import com.squareup.moshi.JsonAdapter
import com.squareup.moshi.JsonReader
import com.squareup.moshi.JsonWriter

internal object TradeDraftJsonAdapter : JsonAdapter<TradeDraftDto>() {
  private val options: JsonReader.Options = JsonReader.Options.of(
    "editingTradeId",
    "tradeCode",
    "tradeDateMillis",
    "timezone",
    "account",
    "instrument",
    "broker",
    "assetClass",
    "direction",
    "session",
    "inKillZone",
    "isSessionOverridden",
    "status",
    "strategy",
    "setup",
    "entryPriceText",
    "exitPriceText",
    "stopLossText",
    "takeProfitText",
    "sizeText",
    "pointValueText",
    "entryTimeMillis",
    "exitTimeMillis",
    "feesText",
    "slippageText",
    "accountSizeText",
    "pnlIsManual",
    "manualGrossPnlText",
    "preTradeEmotion",
    "confidence",
    "patience",
    "planConfirmed",
    "marketPrepDone",
    "setupValid",
    "sizingDiscipline",
    "slAdherence",
    "ruleViolation",
    "fomo",
    "revengeTrading",
    "overtrading",
    "executionNotes",
    "mistakes",
    "mistakeImpactText",
    "dailyRiskLimitStatus",
    "postTradeEmotion",
    "didWell",
    "mistakesRootCause",
    "lessonsNextAction",
    "orderFlowValues",
    "photos",
    "flowItems",
    "isCvdEntryOverridden",
    "isCvdExitOverridden",
    "isCvdDirectionOverridden",
    "outcomeManual",
    "manualOutcome",
    "duringTradeEmotion",
    "focus",
    "stress",
    "energy",
    "emotionalTrigger",
    "planFollowed",
    "wouldRetake",
    "tradeGrade",
    "overallReview",
    "wouldChange",
    "setupQuality",
    "orderFlowConfidence",
    "executionQuality",
    "discipline",
    "scorecardComments",
    "aiDraftOrderFlowKeys",
    "aiAutofillWarnings",
    "aiAutofillCvdShown",
    "pendingTimestampConflicts",
    "liquiditySnapshotDraft",
    "liquiditySnapshotDrafts",
    "liquidityAutofillWarnings",
    "liquidityReferenceLastPriceText",
    "mistakeImpactIsLoss",
  )

  private val draftValueOptions: JsonReader.Options = JsonReader.Options.of(
    "textValue",
    "boolValue",
    "note",
    "source",
  )

  private val photoDraftOptions: JsonReader.Options = JsonReader.Options.of(
    "id",
    "tradeId",
    "category",
    "customLabel",
    "description",
    "takenTimeMillis",
    "filePath",
    "updatedAt",
    "annotations",
  )

  private val flowItemDraftOptions: JsonReader.Options = JsonReader.Options.of(
    "id",
    "tradeId",
    "itemType",
    "sortOrder",
    "dataJson",
    "source",
    "updatedAt",
  )

  private val cvdShownDraftOptions: JsonReader.Options = JsonReader.Options.of(
    "image",
    "value",
  )

  private val collisionDraftOptions: JsonReader.Options = JsonReader.Options.of(
    "id",
    "scannedCandleJson",
    "existingItemId",
    "existingTimeMillis",
    "timeLabel",
  )

  private val snapshotDraftOptions: JsonReader.Options = JsonReader.Options.of(
    "id",
    "dataJson",
  )

  override fun fromJson(reader: JsonReader): TradeDraftDto {
    var editingTradeId: String? = null
    var tradeCode = ""
    var tradeDateMillis = System.currentTimeMillis()
    var timezone = KARACHI_ZONE_ID
    var account = ""
    var instrument = ""
    var broker = ""
    var assetClass: String? = null
    var direction = TradeDirection.LONG.name
    var session: String? = null
    var inKillZone = false
    var isSessionOverridden = false
    var status = TradeStatus.PLANNED.name
    var strategy = ""
    var setup = ""
    var entryPriceText = ""
    var exitPriceText = ""
    var stopLossText = ""
    var takeProfitText = ""
    var sizeText = ""
    var pointValueText = "1"
    var entryTimeMillis: Long? = null
    var exitTimeMillis: Long? = null
    var feesText = "0"
    var slippageText = ""
    var accountSizeText = ""
    var pnlIsManual = false
    var manualGrossPnlText = ""
    var preTradeEmotion = ""
    var confidence: Int? = null
    var patience: Int? = null
    var planConfirmed = false
    var marketPrepDone = false
    var setupValid = false
    var sizingDiscipline = false
    var slAdherence = false
    var ruleViolation = false
    var fomo = false
    var revengeTrading = false
    var overtrading = false
    var executionNotes = ""
    var mistakes: List<String> = emptyList()
    var mistakeImpactText = ""
    var mistakeImpactIsLoss = true
    var dailyRiskLimitStatus = ""
    var postTradeEmotion = ""
    var didWell = ""
    var mistakesRootCause = ""
    var lessonsNextAction = ""
    var orderFlowValues: Map<String, OrderFlowDraftValue> = emptyMap()
    var photos: List<TradePhotoDraftDto> = emptyList()
    var flowItems: List<TradeFlowItemDraftDto> = emptyList()
    var isCvdEntryOverridden = false
    var isCvdExitOverridden = false
    var isCvdDirectionOverridden = false
    var outcomeManual = false
    var manualOutcome: String? = null
    var duringTradeEmotion = ""
    var focus: Int? = null
    var stress: Int? = null
    var energy: Int? = null
    var emotionalTrigger = ""
    var planFollowed: String? = null
    var wouldRetake: String? = null
    var tradeGrade: String? = null
    var overallReview = ""
    var wouldChange = ""
    var setupQuality: Int? = null
    var orderFlowConfidence: Int? = null
    var executionQuality: Int? = null
    var discipline: Int? = null
    var scorecardComments = ""
    var aiDraftOrderFlowKeys: List<String> = emptyList()
    var aiAutofillWarnings: List<String> = emptyList()
    var aiAutofillCvdShown: List<AutofillCvdShownDto> = emptyList()
    var pendingTimestampConflicts: List<AutofillTimestampCollision> = emptyList()
    var liquiditySnapshotDraft: String? = null
    var liquiditySnapshotDrafts: List<LiquiditySnapshotDraft> = emptyList()
    var liquidityAutofillWarnings: List<String> = emptyList()
    var liquidityReferenceLastPriceText: String? = null

    reader.beginObject()
    while (reader.hasNext()) {
      when (reader.selectName(options)) {
        0 -> editingTradeId = readNullableString(reader)
        1 -> tradeCode = readNullableString(reader).orEmpty()
        2 -> tradeDateMillis = readNullableLong(reader) ?: tradeDateMillis
        3 -> timezone = readNullableString(reader)?.ifBlank { KARACHI_ZONE_ID } ?: KARACHI_ZONE_ID
        4 -> account = readNullableString(reader).orEmpty()
        5 -> instrument = readNullableString(reader).orEmpty()
        6 -> broker = readNullableString(reader).orEmpty()
        7 -> assetClass = readNullableString(reader)
        8 -> direction = readNullableString(reader) ?: direction
        9 -> session = readNullableString(reader)
        10 -> inKillZone = readNullableBoolean(reader) ?: false
        11 -> isSessionOverridden = readNullableBoolean(reader) ?: false
        12 -> status = readNullableString(reader) ?: status
        13 -> strategy = readNullableString(reader).orEmpty()
        14 -> setup = readNullableString(reader).orEmpty()
        15 -> entryPriceText = readNullableString(reader).orEmpty()
        16 -> exitPriceText = readNullableString(reader).orEmpty()
        17 -> stopLossText = readNullableString(reader).orEmpty()
        18 -> takeProfitText = readNullableString(reader).orEmpty()
        19 -> sizeText = readNullableString(reader).orEmpty()
        20 -> pointValueText = readNullableString(reader) ?: "1"
        21 -> entryTimeMillis = readNullableLong(reader)
        22 -> exitTimeMillis = readNullableLong(reader)
        23 -> feesText = readNullableString(reader) ?: "0"
        24 -> slippageText = readNullableString(reader).orEmpty()
        25 -> accountSizeText = readNullableString(reader).orEmpty()
        26 -> pnlIsManual = readNullableBoolean(reader) ?: false
        27 -> manualGrossPnlText = readNullableString(reader).orEmpty()
        28 -> preTradeEmotion = readNullableString(reader).orEmpty()
        29 -> confidence = readNullableInt(reader)
        30 -> patience = readNullableInt(reader)
        31 -> planConfirmed = readNullableBoolean(reader) ?: false
        32 -> marketPrepDone = readNullableBoolean(reader) ?: false
        33 -> setupValid = readNullableBoolean(reader) ?: false
        34 -> sizingDiscipline = readNullableBoolean(reader) ?: false
        35 -> slAdherence = readNullableBoolean(reader) ?: false
        36 -> ruleViolation = readNullableBoolean(reader) ?: false
        37 -> fomo = readNullableBoolean(reader) ?: false
        38 -> revengeTrading = readNullableBoolean(reader) ?: false
        39 -> overtrading = readNullableBoolean(reader) ?: false
        40 -> executionNotes = readNullableString(reader).orEmpty()
        41 -> {
          if (reader.peek() == JsonReader.Token.BEGIN_ARRAY) {
            val items = mutableListOf<String>()
            reader.beginArray()
            while (reader.hasNext()) {
              readNullableString(reader)?.takeIf { it.isNotBlank() }?.let(items::add)
            }
            reader.endArray()
            mistakes = items
          } else {
            reader.skipValue()
          }
        }
        42 -> mistakeImpactText = readNullableString(reader).orEmpty()
        43 -> dailyRiskLimitStatus = readNullableString(reader).orEmpty()
        44 -> postTradeEmotion = readNullableString(reader).orEmpty()
        45 -> didWell = readNullableString(reader).orEmpty()
        46 -> mistakesRootCause = readNullableString(reader).orEmpty()
        47 -> lessonsNextAction = readNullableString(reader).orEmpty()
        48 -> {
          if (reader.peek() == JsonReader.Token.BEGIN_OBJECT) {
            val map = linkedMapOf<String, OrderFlowDraftValue>()
            reader.beginObject()
            while (reader.hasNext()) {
              val key = reader.nextName()
              if (reader.peek() == JsonReader.Token.BEGIN_OBJECT) {
                map[key] = readDraftValue(reader)
              } else {
                reader.skipValue()
              }
            }
            reader.endObject()
            orderFlowValues = map
          } else {
            reader.skipValue()
          }
        }
        49 -> {
          if (reader.peek() == JsonReader.Token.BEGIN_ARRAY) {
            val list = mutableListOf<TradePhotoDraftDto>()
            reader.beginArray()
            while (reader.hasNext()) {
              if (reader.peek() == JsonReader.Token.BEGIN_OBJECT) {
                readPhotoDraft(reader)?.let(list::add)
              } else {
                reader.skipValue()
              }
            }
            reader.endArray()
            photos = list
          } else {
            reader.skipValue()
          }
        }
        50 -> {
          if (reader.peek() == JsonReader.Token.BEGIN_ARRAY) {
            val list = mutableListOf<TradeFlowItemDraftDto>()
            reader.beginArray()
            while (reader.hasNext()) {
              if (reader.peek() == JsonReader.Token.BEGIN_OBJECT) {
                readFlowItemDraft(reader)?.let(list::add)
              } else {
                reader.skipValue()
              }
            }
            reader.endArray()
            flowItems = list
          } else {
            reader.skipValue()
          }
        }
        51 -> isCvdEntryOverridden = readNullableBoolean(reader) ?: false
        52 -> isCvdExitOverridden = readNullableBoolean(reader) ?: false
        53 -> isCvdDirectionOverridden = readNullableBoolean(reader) ?: false
        54 -> outcomeManual = readNullableBoolean(reader) ?: false
        55 -> manualOutcome = readNullableString(reader)
        56 -> duringTradeEmotion = readNullableString(reader).orEmpty()
        57 -> focus = readNullableInt(reader)
        58 -> stress = readNullableInt(reader)
        59 -> energy = readNullableInt(reader)
        60 -> emotionalTrigger = readNullableString(reader).orEmpty()
        61 -> planFollowed = readNullableString(reader)
        62 -> wouldRetake = readNullableString(reader)
        63 -> tradeGrade = readNullableString(reader)
        64 -> overallReview = readNullableString(reader).orEmpty()
        65 -> wouldChange = readNullableString(reader).orEmpty()
        66 -> setupQuality = readNullableInt(reader)
        67 -> orderFlowConfidence = readNullableInt(reader)
        68 -> executionQuality = readNullableInt(reader)
        69 -> discipline = readNullableInt(reader)
        70 -> scorecardComments = readNullableString(reader).orEmpty()
        71 -> aiDraftOrderFlowKeys = readStringList(reader)
        72 -> aiAutofillWarnings = readStringList(reader)
        73 -> aiAutofillCvdShown = readCvdShownDraftList(reader)
        74 -> pendingTimestampConflicts = readCollisionDraftList(reader)
        75 -> liquiditySnapshotDraft = readNullableString(reader)
        76 -> liquiditySnapshotDrafts = readSnapshotDraftList(reader)
        77 -> liquidityAutofillWarnings = readStringList(reader)
        78 -> liquidityReferenceLastPriceText = readNullableString(reader)
        79 -> mistakeImpactIsLoss = readNullableBoolean(reader) ?: true
        else -> {
          reader.skipName()
          reader.skipValue()
        }
      }
    }
    reader.endObject()

    return TradeDraftDto(
      editingTradeId = editingTradeId,
      tradeCode = tradeCode,
      tradeDateMillis = tradeDateMillis,
      timezone = timezone,
      account = account,
      instrument = instrument,
      broker = broker,
      assetClass = assetClass,
      direction = direction,
      session = session,
      inKillZone = inKillZone,
      isSessionOverridden = isSessionOverridden,
      status = status,
      strategy = strategy,
      setup = setup,
      entryPriceText = entryPriceText,
      exitPriceText = exitPriceText,
      stopLossText = stopLossText,
      takeProfitText = takeProfitText,
      sizeText = sizeText,
      pointValueText = pointValueText,
      entryTimeMillis = entryTimeMillis,
      exitTimeMillis = exitTimeMillis,
      feesText = feesText,
      slippageText = slippageText,
      accountSizeText = accountSizeText,
      pnlIsManual = pnlIsManual,
      manualGrossPnlText = manualGrossPnlText,
      preTradeEmotion = preTradeEmotion,
      confidence = confidence,
      patience = patience,
      planConfirmed = planConfirmed,
      marketPrepDone = marketPrepDone,
      setupValid = setupValid,
      sizingDiscipline = sizingDiscipline,
      slAdherence = slAdherence,
      ruleViolation = ruleViolation,
      fomo = fomo,
      revengeTrading = revengeTrading,
      overtrading = overtrading,
      executionNotes = executionNotes,
      mistakes = mistakes,
      mistakeImpactText = mistakeImpactText,
      mistakeImpactIsLoss = mistakeImpactIsLoss,
      dailyRiskLimitStatus = dailyRiskLimitStatus,
      postTradeEmotion = postTradeEmotion,
      didWell = didWell,
      mistakesRootCause = mistakesRootCause,
      lessonsNextAction = lessonsNextAction,
      orderFlowValues = orderFlowValues,
      photos = photos,
      flowItems = flowItems,
      isCvdEntryOverridden = isCvdEntryOverridden,
      isCvdExitOverridden = isCvdExitOverridden,
      isCvdDirectionOverridden = isCvdDirectionOverridden,
      outcomeManual = outcomeManual,
      manualOutcome = manualOutcome,
      duringTradeEmotion = duringTradeEmotion,
      focus = focus,
      stress = stress,
      energy = energy,
      emotionalTrigger = emotionalTrigger,
      planFollowed = planFollowed,
      wouldRetake = wouldRetake,
      tradeGrade = tradeGrade,
      overallReview = overallReview,
      wouldChange = wouldChange,
      setupQuality = setupQuality,
      orderFlowConfidence = orderFlowConfidence,
      executionQuality = executionQuality,
      discipline = discipline,
      scorecardComments = scorecardComments,
      aiDraftOrderFlowKeys = aiDraftOrderFlowKeys,
      aiAutofillWarnings = aiAutofillWarnings,
      aiAutofillCvdShown = aiAutofillCvdShown,
      pendingTimestampConflicts = pendingTimestampConflicts,
      liquiditySnapshotDraft = liquiditySnapshotDraft,
      liquiditySnapshotDrafts = liquiditySnapshotDrafts,
      liquidityAutofillWarnings = liquidityAutofillWarnings,
      liquidityReferenceLastPriceText = liquidityReferenceLastPriceText,
    )
  }

  override fun toJson(writer: JsonWriter, value: TradeDraftDto?) {
    if (value == null) {
      writer.nullValue()
      return
    }
    writer.beginObject()
    writer.name("editingTradeId").value(value.editingTradeId)
    writer.name("tradeCode").value(value.tradeCode)
    writer.name("tradeDateMillis").value(value.tradeDateMillis)
    writer.name("timezone").value(value.timezone)
    writer.name("account").value(value.account)
    writer.name("instrument").value(value.instrument)
    writer.name("broker").value(value.broker)
    writer.name("assetClass").value(value.assetClass)
    writer.name("direction").value(value.direction)
    writer.name("session").value(value.session)
    writer.name("inKillZone").value(value.inKillZone)
    writer.name("isSessionOverridden").value(value.isSessionOverridden)
    writer.name("status").value(value.status)
    writer.name("strategy").value(value.strategy)
    writer.name("setup").value(value.setup)
    writer.name("entryPriceText").value(value.entryPriceText)
    writer.name("exitPriceText").value(value.exitPriceText)
    writer.name("stopLossText").value(value.stopLossText)
    writer.name("takeProfitText").value(value.takeProfitText)
    writer.name("sizeText").value(value.sizeText)
    writer.name("pointValueText").value(value.pointValueText)
    writer.name("entryTimeMillis").value(value.entryTimeMillis)
    writer.name("exitTimeMillis").value(value.exitTimeMillis)
    writer.name("feesText").value(value.feesText)
    writer.name("slippageText").value(value.slippageText)
    writer.name("accountSizeText").value(value.accountSizeText)
    writer.name("pnlIsManual").value(value.pnlIsManual)
    writer.name("manualGrossPnlText").value(value.manualGrossPnlText)
    writer.name("preTradeEmotion").value(value.preTradeEmotion)
    writer.name("confidence").value(value.confidence)
    writer.name("patience").value(value.patience)
    writer.name("planConfirmed").value(value.planConfirmed)
    writer.name("marketPrepDone").value(value.marketPrepDone)
    writer.name("setupValid").value(value.setupValid)
    writer.name("sizingDiscipline").value(value.sizingDiscipline)
    writer.name("slAdherence").value(value.slAdherence)
    writer.name("ruleViolation").value(value.ruleViolation)
    writer.name("fomo").value(value.fomo)
    writer.name("revengeTrading").value(value.revengeTrading)
    writer.name("overtrading").value(value.overtrading)
    writer.name("executionNotes").value(value.executionNotes)
    writer.name("mistakes")
    writer.beginArray()
    value.mistakes.forEach { writer.value(it) }
    writer.endArray()
    writer.name("mistakeImpactText").value(value.mistakeImpactText)
    writer.name("dailyRiskLimitStatus").value(value.dailyRiskLimitStatus)
    writer.name("postTradeEmotion").value(value.postTradeEmotion)
    writer.name("didWell").value(value.didWell)
    writer.name("mistakesRootCause").value(value.mistakesRootCause)
    writer.name("lessonsNextAction").value(value.lessonsNextAction)
    writer.name("orderFlowValues")
    writer.beginObject()
    value.orderFlowValues.forEach { (key, draftValue) ->
      writer.name(key)
      writer.beginObject()
      writer.name("textValue").value(draftValue.textValue)
      writer.name("boolValue").value(draftValue.boolValue)
      writer.name("note").value(draftValue.note)
      writer.name("source").value(draftValue.source)
      writer.endObject()
    }
    writer.endObject()
    writer.name("photos")
    writer.beginArray()
    value.photos.forEach { photo ->
      writer.beginObject()
      writer.name("id").value(photo.id)
      writer.name("tradeId").value(photo.tradeId)
      writer.name("category").value(photo.category)
      writer.name("customLabel").value(photo.customLabel)
      writer.name("description").value(photo.description)
      writer.name("takenTimeMillis").value(photo.takenTimeMillis)
      writer.name("filePath").value(photo.filePath)
      writer.name("updatedAt").value(photo.updatedAt)
      writer.name("annotations").value(AnnotationCodec.normalizeJson(photo.annotations))
      writer.endObject()
    }
    writer.endArray()
    writer.name("flowItems")
    writer.beginArray()
    value.flowItems.forEach { item ->
      writer.beginObject()
      writer.name("id").value(item.id)
      writer.name("tradeId").value(item.tradeId)
      writer.name("itemType").value(item.itemType)
      writer.name("sortOrder").value(item.sortOrder)
      writer.name("dataJson").value(item.dataJson)
      writer.name("source").value(item.source)
      writer.name("updatedAt").value(item.updatedAt)
      writer.endObject()
    }
    writer.endArray()
    writer.name("isCvdEntryOverridden").value(value.isCvdEntryOverridden)
    writer.name("isCvdExitOverridden").value(value.isCvdExitOverridden)
    writer.name("isCvdDirectionOverridden").value(value.isCvdDirectionOverridden)
    writer.name("outcomeManual").value(value.outcomeManual)
    writer.name("manualOutcome").value(value.manualOutcome)
    writer.name("duringTradeEmotion").value(value.duringTradeEmotion)
    writer.name("focus").value(value.focus)
    writer.name("stress").value(value.stress)
    writer.name("energy").value(value.energy)
    writer.name("emotionalTrigger").value(value.emotionalTrigger)
    writer.name("planFollowed").value(value.planFollowed)
    writer.name("wouldRetake").value(value.wouldRetake)
    writer.name("tradeGrade").value(value.tradeGrade)
    writer.name("overallReview").value(value.overallReview)
    writer.name("wouldChange").value(value.wouldChange)
    writer.name("setupQuality").value(value.setupQuality)
    writer.name("orderFlowConfidence").value(value.orderFlowConfidence)
    writer.name("executionQuality").value(value.executionQuality)
    writer.name("discipline").value(value.discipline)
    writer.name("scorecardComments").value(value.scorecardComments)
    writer.name("aiDraftOrderFlowKeys")
    writer.beginArray()
    value.aiDraftOrderFlowKeys.forEach { writer.value(it) }
    writer.endArray()
    writer.name("aiAutofillWarnings")
    writer.beginArray()
    value.aiAutofillWarnings.forEach { writer.value(it) }
    writer.endArray()
    writer.name("aiAutofillCvdShown")
    writer.beginArray()
    value.aiAutofillCvdShown.forEach { item ->
      writer.beginObject()
      writer.name("image").value(item.image)
      writer.name("value").value(item.value)
      writer.endObject()
    }
    writer.endArray()
    writer.name("pendingTimestampConflicts")
    writer.beginArray()
    value.pendingTimestampConflicts.forEach { collision ->
      writer.beginObject()
      writer.name("id").value(collision.id)
      writer.name("scannedCandleJson").value(FootprintCandleCodec.encode(collision.scannedCandle))
      writer.name("existingItemId").value(collision.existingItemId)
      writer.name("existingTimeMillis").value(collision.existingTimeMillis)
      writer.name("timeLabel").value(collision.timeLabel)
      writer.endObject()
    }
    writer.endArray()
    writer.name("liquiditySnapshotDraft").value(value.liquiditySnapshotDraft)
    writer.name("liquiditySnapshotDrafts")
    writer.beginArray()
    value.liquiditySnapshotDrafts.forEach { draft ->
      writer.beginObject()
      writer.name("id").value(draft.id)
      writer.name("dataJson").value(LiquiditySnapshotCodec.encode(draft.snapshot))
      writer.endObject()
    }
    writer.endArray()
    writer.name("liquidityAutofillWarnings")
    writer.beginArray()
    value.liquidityAutofillWarnings.forEach { writer.value(it) }
    writer.endArray()
    writer.name("liquidityReferenceLastPriceText").value(value.liquidityReferenceLastPriceText)
    writer.name("mistakeImpactIsLoss").value(value.mistakeImpactIsLoss)
    writer.endObject()
  }

  private fun readDraftValue(reader: JsonReader): OrderFlowDraftValue {
    var textValue = ""
    var boolValue: Boolean? = null
    var note: String? = null
    var source = ObservationSource.USER.name
    reader.beginObject()
    while (reader.hasNext()) {
      when (reader.selectName(draftValueOptions)) {
        0 -> textValue = readNullableString(reader).orEmpty()
        1 -> boolValue = readNullableBoolean(reader)
        2 -> note = readNullableString(reader)
        3 -> source = readNullableString(reader) ?: source
        else -> {
          reader.skipName()
          reader.skipValue()
        }
      }
    }
    reader.endObject()
    return OrderFlowDraftValue(
      textValue = textValue,
      boolValue = boolValue,
      note = note,
      source = source,
    )
  }

  private fun readPhotoDraft(reader: JsonReader): TradePhotoDraftDto? {
    var id: String? = null
    var tradeId = ""
    var category: String? = null
    var customLabel = ""
    var description: String? = null
    var takenTimeMillis: Long? = null
    var filePath: String? = null
    var updatedAt: Long? = null
    var annotations = AnnotationCodec.EMPTY_JSON

    reader.beginObject()
    while (reader.hasNext()) {
      when (reader.selectName(photoDraftOptions)) {
        0 -> id = readNullableString(reader)
        1 -> tradeId = readNullableString(reader).orEmpty()
        2 -> category = readNullableString(reader)
        3 -> customLabel = readNullableString(reader).orEmpty()
        4 -> description = readNullableString(reader)
        5 -> takenTimeMillis = readNullableLong(reader)
        6 -> filePath = readNullableString(reader)
        7 -> updatedAt = readNullableLong(reader)
        8 -> annotations = AnnotationCodec.normalizeJson(readNullableString(reader))
        else -> {
          reader.skipName()
          reader.skipValue()
        }
      }
    }
    reader.endObject()

    val validId = id ?: return null
    val validCategory = category ?: return null
    val validTime = takenTimeMillis ?: return null
    val validPath = filePath ?: return null
    val validUpdatedAt = updatedAt ?: validTime
    return TradePhotoDraftDto(
      id = validId,
      tradeId = tradeId,
      category = validCategory,
      customLabel = customLabel,
      description = description,
      takenTimeMillis = validTime,
      filePath = validPath,
      updatedAt = validUpdatedAt,
      annotations = annotations,
    )
  }

  private fun readFlowItemDraft(reader: JsonReader): TradeFlowItemDraftDto? {
    var id: String? = null
    var tradeId = ""
    var itemType: String? = null
    var sortOrder = 0
    var dataJson = "{}"
    var source = TradeFlowSource.USER.name
    var updatedAt: Long? = null

    reader.beginObject()
    while (reader.hasNext()) {
      when (reader.selectName(flowItemDraftOptions)) {
        0 -> id = readNullableString(reader)
        1 -> tradeId = readNullableString(reader).orEmpty()
        2 -> itemType = readNullableString(reader)
        3 -> sortOrder = readNullableInt(reader) ?: 0
        4 -> dataJson = readNullableString(reader).orEmpty().ifBlank { "{}" }
        5 -> source = readNullableString(reader) ?: source
        6 -> updatedAt = readNullableLong(reader)
        else -> {
          reader.skipName()
          reader.skipValue()
        }
      }
    }
    reader.endObject()

    val validId = id ?: return null
    val validType = itemType ?: return null
    val validUpdatedAt = updatedAt ?: System.currentTimeMillis()
    return TradeFlowItemDraftDto(
      id = validId,
      tradeId = tradeId,
      itemType = validType,
      sortOrder = sortOrder,
      dataJson = dataJson,
      source = source,
      updatedAt = validUpdatedAt,
    )
  }

  private fun readStringList(reader: JsonReader): List<String> {
    if (reader.peek() != JsonReader.Token.BEGIN_ARRAY) {
      reader.skipValue()
      return emptyList()
    }
    val items = mutableListOf<String>()
    reader.beginArray()
    while (reader.hasNext()) {
      readNullableString(reader)?.takeIf { it.isNotBlank() }?.let(items::add)
    }
    reader.endArray()
    return items
  }

  private fun readCvdShownDraftList(reader: JsonReader): List<AutofillCvdShownDto> {
    if (reader.peek() != JsonReader.Token.BEGIN_ARRAY) {
      reader.skipValue()
      return emptyList()
    }
    val list = mutableListOf<AutofillCvdShownDto>()
    reader.beginArray()
    while (reader.hasNext()) {
      if (reader.peek() == JsonReader.Token.BEGIN_OBJECT) {
        var image: String? = null
        var value: String? = null
        reader.beginObject()
        while (reader.hasNext()) {
          when (reader.selectName(cvdShownDraftOptions)) {
            0 -> image = readNullableString(reader)
            1 -> value = readNullableString(reader)
            else -> {
              reader.skipName()
              reader.skipValue()
            }
          }
        }
        reader.endObject()
        list += AutofillCvdShownDto(image = image, value = value)
      } else {
        reader.skipValue()
      }
    }
    reader.endArray()
    return list
  }

  private fun readCollisionDraftList(reader: JsonReader): List<AutofillTimestampCollision> {
    if (reader.peek() != JsonReader.Token.BEGIN_ARRAY) {
      reader.skipValue()
      return emptyList()
    }
    val list = mutableListOf<AutofillTimestampCollision>()
    reader.beginArray()
    while (reader.hasNext()) {
      if (reader.peek() == JsonReader.Token.BEGIN_OBJECT) {
        var id: String? = null
        var candleJson: String? = null
        var existingItemId: String? = null
        var existingTimeMillis: Long? = null
        var timeLabel = ""
        reader.beginObject()
        while (reader.hasNext()) {
          when (reader.selectName(collisionDraftOptions)) {
            0 -> id = readNullableString(reader)
            1 -> candleJson = readNullableString(reader)
            2 -> existingItemId = readNullableString(reader)
            3 -> existingTimeMillis = readNullableLong(reader)
            4 -> timeLabel = readNullableString(reader).orEmpty()
            else -> {
              reader.skipName()
              reader.skipValue()
            }
          }
        }
        reader.endObject()
        val validId = id ?: continue
        val validExistingId = existingItemId ?: continue
        val validTime = existingTimeMillis ?: continue
        val decodedCandle = FootprintCandleCodec.decode(candleJson)
        list += AutofillTimestampCollision(
          id = validId,
          scannedCandle = decodedCandle,
          existingItemId = validExistingId,
          existingTimeMillis = validTime,
          timeLabel = timeLabel,
        )
      } else {
        reader.skipValue()
      }
    }
    reader.endArray()
    return list
  }

  private fun readSnapshotDraftList(reader: JsonReader): List<LiquiditySnapshotDraft> {
    if (reader.peek() != JsonReader.Token.BEGIN_ARRAY) {
      reader.skipValue()
      return emptyList()
    }
    val list = mutableListOf<LiquiditySnapshotDraft>()
    reader.beginArray()
    while (reader.hasNext()) {
      if (reader.peek() == JsonReader.Token.BEGIN_OBJECT) {
        var id: String? = null
        var dataJson: String? = null
        reader.beginObject()
        while (reader.hasNext()) {
          when (reader.selectName(snapshotDraftOptions)) {
            0 -> id = readNullableString(reader)
            1 -> dataJson = readNullableString(reader)
            else -> {
              reader.skipName()
              reader.skipValue()
            }
          }
        }
        reader.endObject()
        val validId = id?.trim()?.ifEmpty { null } ?: continue
        val decoded = LiquiditySnapshotCodec.decode(dataJson)
        if (decoded.hasAnyData()) {
          list += LiquiditySnapshotDraft(id = validId, snapshot = decoded)
        }
      } else {
        reader.skipValue()
      }
    }
    reader.endArray()
    return list
  }

  private fun readNullableString(reader: JsonReader): String? = when (reader.peek()) {
    JsonReader.Token.NULL -> reader.nextNull()
    JsonReader.Token.STRING -> reader.nextString()
    else -> {
      reader.skipValue()
      null
    }
  }

  private fun readNullableLong(reader: JsonReader): Long? = when (reader.peek()) {
    JsonReader.Token.NULL -> reader.nextNull()
    JsonReader.Token.NUMBER -> reader.nextLong()
    else -> {
      reader.skipValue()
      null
    }
  }

  private fun readNullableInt(reader: JsonReader): Int? = when (reader.peek()) {
    JsonReader.Token.NULL -> reader.nextNull()
    JsonReader.Token.NUMBER -> reader.nextInt()
    else -> {
      reader.skipValue()
      null
    }
  }

  private fun readNullableBoolean(reader: JsonReader): Boolean? = when (reader.peek()) {
    JsonReader.Token.NULL -> reader.nextNull()
    JsonReader.Token.BOOLEAN -> reader.nextBoolean()
    else -> {
      reader.skipValue()
      null
    }
  }
}
