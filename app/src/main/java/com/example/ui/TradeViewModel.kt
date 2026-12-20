package com.example.ui

import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ChartAutofillRepository
import com.example.data.ChartAutofillResult
import com.example.data.LiquidityAutofillResult
import com.example.data.TradeRepository
import com.example.data.local.PhotoStorageManager
import com.example.data.remote.AutofillCvdShownDto
import com.example.model.AnnotationCodec
import com.example.model.AnnotationPresets
import com.example.model.AssetClass
import com.example.model.AutofillTimestampCollision
import com.example.model.BookEventData
import com.example.model.ForgivingNumberParser
import com.example.model.CvdPointData
import com.example.model.CvdSeriesCalculator
import com.example.model.FootprintAutofillMapper
import com.example.model.FootprintCandleCodec
import com.example.model.FootprintCandleData
import com.example.model.KARACHI_ZONE_ID
import com.example.model.LiquidityAutofillMapper
import com.example.model.LiquidityLevelData
import com.example.model.LiquiditySnapshotDraft
import com.example.model.LiquiditySnapshotHelpers
import com.example.model.LiquiditySummary
import com.example.model.LiquiditySummaryCalculator
import com.example.model.MAX_BOOK_EVENTS_PER_TRADE
import com.example.model.MAX_FOOTPRINT_CANDLES_PER_TRADE
import com.example.model.MAX_LIQUIDITY_LEVELS_PER_TRADE
import com.example.model.MAX_TRADE_PHOTOS_PER_CATEGORY
import com.example.model.MAX_TRADE_PHOTOS_PER_TRADE
import com.example.model.ObservationFieldDef
import com.example.model.ObservationSection
import com.example.model.ObservationSource
import com.example.model.ObservationValueType
import com.example.model.OrderFlowFieldCatalog
import com.example.model.OrderFlowInputValue
import com.example.model.OrderFlowNumberParser
import com.example.model.PlanFollowed
import com.example.model.SessionRule
import com.example.model.StarterPack
import com.example.model.Trade
import com.example.model.TradeCalculationInput
import com.example.model.TradeCalculator
import com.example.model.TradeComputedMetrics
import com.example.model.TradeDirection
import com.example.model.TradeEmotionCodec
import com.example.model.TradeEmotionSlot
import com.example.model.TradeFlowItem
import com.example.model.TradeFlowItemType
import com.example.model.TradeFlowSource
import com.example.model.TradeGrade
import com.example.model.TradeObservation
import com.example.model.TradeOutcome
import com.example.model.TradePhoto
import com.example.model.TradePhotoCategory
import com.example.model.TradePhotoValidation
import com.example.model.TradePsychologyChecklistSummary
import com.example.model.TradeScorecardSummary
import com.example.model.TradeSessionClassifier
import com.example.model.TradeStatus
import com.example.model.TradingSession
import com.example.model.TradingSessionsConfig
import com.example.model.WouldRetake
import com.squareup.moshi.JsonAdapter
import com.squareup.moshi.Moshi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.math.BigDecimal
import java.util.UUID

sealed interface TradeFeedback {
  data object Saved : TradeFeedback
  data object Updated : TradeFeedback
  data object MissingInstrument : TradeFeedback
  data object Error : TradeFeedback
  data class Deleted(val tradeId: String) : TradeFeedback
  data object SessionsReset : TradeFeedback
  data class StarterPackAdded(val pack: StarterPack) : TradeFeedback
  data class StarterPackAlreadyAdded(val pack: StarterPack) : TradeFeedback
  data object TradePhotoLimitCategory : TradeFeedback
  data object TradePhotoLimitTotal : TradeFeedback
  data object TradePhotoSaveError : TradeFeedback
  data object FootprintCandleLimitReached : TradeFeedback
  data object LiquidityLevelLimitReached : TradeFeedback
  data object BookEventLimitReached : TradeFeedback
}

enum class FootprintAutofillErrorKind {
  FAILED,
  OFFLINE,
  SIGNED_OUT,
  NOT_CONFIGURED,
  IMAGE_PREP_FAILED,
}

data class OrderFlowDraftValue(
  val textValue: String = "",
  val boolValue: Boolean? = null,
  val note: String? = null,
  val source: String = ObservationSource.USER.name,
)

data class TradePhotoDraftDto(
  val id: String,
  val tradeId: String = "",
  val category: String,
  val customLabel: String = "",
  val description: String? = null,
  val takenTimeMillis: Long,
  val filePath: String,
  val updatedAt: Long,
  val annotations: String = AnnotationCodec.EMPTY_JSON,
)

data class TradeFlowItemDraftDto(
  val id: String,
  val tradeId: String = "",
  val itemType: String,
  val sortOrder: Int = 0,
  val dataJson: String = "{}",
  val source: String = TradeFlowSource.USER.name,
  val updatedAt: Long,
)

data class TradeDraftDto(
  val editingTradeId: String? = null,
  val tradeCode: String = "",
  val tradeDateMillis: Long,
  val timezone: String = KARACHI_ZONE_ID,
  val account: String = "",
  val instrument: String = "",
  val broker: String = "",
  val assetClass: String? = null,
  val direction: String = TradeDirection.LONG.name,
  val session: String? = null,
  val inKillZone: Boolean = false,
  val isSessionOverridden: Boolean = false,
  val status: String = TradeStatus.PLANNED.name,
  val strategy: String = "",
  val setup: String = "",
  val entryPriceText: String = "",
  val exitPriceText: String = "",
  val stopLossText: String = "",
  val takeProfitText: String = "",
  val sizeText: String = "",
  val pointValueText: String = "1",
  val entryTimeMillis: Long? = null,
  val exitTimeMillis: Long? = null,
  val feesText: String = "0",
  val slippageText: String = "",
  val accountSizeText: String = "",
  val pnlIsManual: Boolean = false,
  val manualGrossPnlText: String = "",
  val preTradeEmotion: String = "",
  val confidence: Int? = null,
  val patience: Int? = null,
  val planConfirmed: Boolean = false,
  val marketPrepDone: Boolean = false,
  val setupValid: Boolean = false,
  val sizingDiscipline: Boolean = false,
  val slAdherence: Boolean = false,
  val ruleViolation: Boolean = false,
  val fomo: Boolean = false,
  val revengeTrading: Boolean = false,
  val overtrading: Boolean = false,
  val executionNotes: String = "",
  val mistakes: List<String> = emptyList(),
  val mistakeImpactText: String = "",
  val mistakeImpactIsLoss: Boolean = true,
  val dailyRiskLimitStatus: String = "",
  val postTradeEmotion: String = "",
  val didWell: String = "",
  val mistakesRootCause: String = "",
  val lessonsNextAction: String = "",
  val orderFlowValues: Map<String, OrderFlowDraftValue> = emptyMap(),
  val photos: List<TradePhotoDraftDto> = emptyList(),
  val flowItems: List<TradeFlowItemDraftDto> = emptyList(),
  val isCvdEntryOverridden: Boolean = false,
  val isCvdExitOverridden: Boolean = false,
  val isCvdDirectionOverridden: Boolean = false,
  val outcomeManual: Boolean = false,
  val manualOutcome: String? = null,
  val duringTradeEmotion: String = "",
  val focus: Int? = null,
  val stress: Int? = null,
  val energy: Int? = null,
  val emotionalTrigger: String = "",
  val planFollowed: String? = null,
  val wouldRetake: String? = null,
  val tradeGrade: String? = null,
  val overallReview: String = "",
  val wouldChange: String = "",
  val setupQuality: Int? = null,
  val orderFlowConfidence: Int? = null,
  val executionQuality: Int? = null,
  val discipline: Int? = null,
  val scorecardComments: String = "",
  val aiDraftOrderFlowKeys: List<String> = emptyList(),
  val aiAutofillWarnings: List<String> = emptyList(),
  val aiAutofillCvdShown: List<AutofillCvdShownDto> = emptyList(),
  val pendingTimestampConflicts: List<AutofillTimestampCollision> = emptyList(),
  val liquiditySnapshotDraft: String? = null,
  val liquiditySnapshotDrafts: List<LiquiditySnapshotDraft> = emptyList(),
  val liquidityAutofillWarnings: List<String> = emptyList(),
  val liquidityReferenceLastPriceText: String? = null,
)

@Immutable
data class TradeFormState(
  val isLoaded: Boolean = false,
  val editingTradeId: String? = null,
  val restoredFromDraft: Boolean = false,
  val isDirty: Boolean = false,
  val isDraftSaved: Boolean = false,
  val showInstrumentError: Boolean = false,
  val isSaving: Boolean = false,
  val isProcessingPhoto: Boolean = false,
  val tradeCode: String = "",
  val tradeDateMillis: Long = System.currentTimeMillis(),
  val timezone: String = KARACHI_ZONE_ID,
  val account: String = "",
  val instrument: String = "",
  val broker: String = "",
  val assetClass: AssetClass? = null,
  val direction: TradeDirection = TradeDirection.LONG,
  val session: TradingSession? = null,
  val inKillZone: Boolean = false,
  val isSessionOverridden: Boolean = false,
  val status: TradeStatus = TradeStatus.PLANNED,
  val strategy: String = "",
  val setup: String = "",
  val entryPriceText: String = "",
  val exitPriceText: String = "",
  val stopLossText: String = "",
  val takeProfitText: String = "",
  val sizeText: String = "",
  val pointValueText: String = "1",
  val entryTimeMillis: Long? = null,
  val exitTimeMillis: Long? = null,
  val feesText: String = "0",
  val slippageText: String = "",
  val accountSizeText: String = "",
  val pnlIsManual: Boolean = false,
  val manualGrossPnlText: String = "",
  val preTradeEmotion: String = "",
  val confidence: Int? = null,
  val patience: Int? = null,
  val planConfirmed: Boolean = false,
  val marketPrepDone: Boolean = false,
  val setupValid: Boolean = false,
  val sizingDiscipline: Boolean = false,
  val slAdherence: Boolean = false,
  val ruleViolation: Boolean = false,
  val fomo: Boolean = false,
  val revengeTrading: Boolean = false,
  val overtrading: Boolean = false,
  val executionNotes: String = "",
  val mistakes: List<String> = emptyList(),
  val mistakeImpactText: String = "",
  val mistakeImpactIsLoss: Boolean = true,
  val dailyRiskLimitStatus: String = "",
  val postTradeEmotion: String = "",
  val didWell: String = "",
  val mistakesRootCause: String = "",
  val lessonsNextAction: String = "",
  val orderFlowValues: Map<String, OrderFlowInputValue> = emptyMap(),
  val photos: List<TradePhoto> = emptyList(),
  val flowItems: List<TradeFlowItem> = emptyList(),
  val isCvdEntryOverridden: Boolean = false,
  val isCvdExitOverridden: Boolean = false,
  val isCvdDirectionOverridden: Boolean = false,
  val outcomeManual: Boolean = false,
  val manualOutcome: TradeOutcome? = null,
  val duringTradeEmotion: String = "",
  val focus: Int? = null,
  val stress: Int? = null,
  val energy: Int? = null,
  val emotionalTrigger: String = "",
  val planFollowed: PlanFollowed? = null,
  val wouldRetake: WouldRetake? = null,
  val tradeGrade: TradeGrade? = null,
  val overallReview: String = "",
  val wouldChange: String = "",
  val setupQuality: Int? = null,
  val orderFlowConfidence: Int? = null,
  val executionQuality: Int? = null,
  val discipline: Int? = null,
  val scorecardComments: String = "",
  val isReadingFootprintChart: Boolean = false,
  val footprintAutofillError: FootprintAutofillErrorKind? = null,
  val aiDraftOrderFlowKeys: Set<String> = emptySet(),
  val aiAutofillWarnings: List<String> = emptyList(),
  val aiAutofillCvdShown: List<AutofillCvdShownDto> = emptyList(),
  val pendingTimestampConflicts: List<AutofillTimestampCollision> = emptyList(),
  val isReadingLiquidityChart: Boolean = false,
  val liquidityAutofillError: FootprintAutofillErrorKind? = null,
  val liquiditySnapshotDrafts: List<LiquiditySnapshotDraft> = emptyList(),
  val liquidityAutofillWarnings: List<String> = emptyList(),
  val liquidityReferenceLastPrice: BigDecimal? = null,
  val includedMismatchedLevelIds: Set<String> = emptySet(),
) {
  fun computeMetrics(): TradeComputedMetrics = TradeCalculator.compute(
    TradeCalculationInput(
      direction = direction,
      entryPrice = TradeCalculator.parseDecimal(entryPriceText),
      exitPrice = TradeCalculator.parseDecimal(exitPriceText),
      stopLoss = TradeCalculator.parseDecimal(stopLossText),
      takeProfit = TradeCalculator.parseDecimal(takeProfitText),
      size = TradeCalculator.parseDecimal(sizeText),
      pointValue = TradeCalculator.parseDecimalWithBlankDefault(pointValueText, BigDecimal.ONE),
      fees = TradeCalculator.parseDecimalWithBlankDefault(feesText, BigDecimal.ZERO),
      accountSize = TradeCalculator.parseDecimal(accountSizeText),
      entryTimeMillis = entryTimeMillis,
      exitTimeMillis = exitTimeMillis,
      pnlIsManual = pnlIsManual,
      manualGrossPnl = TradeCalculator.parseDecimal(manualGrossPnlText),
    ),
  )

  fun toHeaderState(): TradeFormHeaderState = TradeFormHeaderState(
    isLoaded = isLoaded,
    editingTradeId = editingTradeId,
    restoredFromDraft = restoredFromDraft,
    isDraftSaved = isDraftSaved,
    isSaving = isSaving,
    showInstrumentError = showInstrumentError,
  )

  fun toIdSectionState(): TradeIdSectionState = TradeIdSectionState(
    tradeDateMillis = tradeDateMillis,
    instrument = instrument,
    showInstrumentError = showInstrumentError,
    direction = direction,
    assetClass = assetClass,
    status = status,
    broker = broker,
    account = account,
    strategy = strategy,
    setup = setup,
    tradeCode = tradeCode,
    session = session,
    inKillZone = inKillZone,
    isSessionOverridden = isSessionOverridden,
  )

  fun toExecSectionState(): TradeExecSectionState = TradeExecSectionState(
    tradeDateMillis = tradeDateMillis,
    direction = direction,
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
  )

  fun toPsychSectionState(): TradePsychSectionState = TradePsychSectionState(
    preTradeEmotion = preTradeEmotion,
    duringTradeEmotion = duringTradeEmotion,
    postTradeEmotion = postTradeEmotion,
    confidence = confidence,
    patience = patience,
    focus = focus,
    stress = stress,
    energy = energy,
    emotionalTrigger = emotionalTrigger,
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
    checklistSummary = TradeCalculator.computeChecklistSummary(
      planConfirmed = planConfirmed,
      marketPrepDone = marketPrepDone,
      setupValid = setupValid,
      sizingDiscipline = sizingDiscipline,
      slAdherence = slAdherence,
      ruleViolation = ruleViolation,
      fomo = fomo,
      revengeTrading = revengeTrading,
      overtrading = overtrading,
    ),
  )

  fun toReviewSectionState(): TradeReviewSectionState = TradeReviewSectionState(
    mistakes = mistakes,
    mistakeImpactText = mistakeImpactText,
    mistakeImpactIsLoss = mistakeImpactIsLoss,
    dailyRiskLimitStatus = dailyRiskLimitStatus,
    mistakesRootCause = mistakesRootCause,
  )

  fun toResultReviewSectionState(): TradeResultReviewSectionState = TradeResultReviewSectionState(
    outcomeManual = outcomeManual,
    manualOutcome = manualOutcome,
    planFollowed = planFollowed,
    wouldRetake = wouldRetake,
    tradeGrade = tradeGrade,
    overallReview = overallReview,
    didWell = didWell,
    wouldChange = wouldChange,
    lessonsNextAction = lessonsNextAction,
    setupQuality = setupQuality,
    orderFlowConfidence = orderFlowConfidence,
    executionQuality = executionQuality,
    discipline = discipline,
    scorecardComments = scorecardComments,
    scorecardSummary = TradeCalculator.computeScorecard(
      setupQuality = setupQuality,
      orderFlowConfidence = orderFlowConfidence,
      executionQuality = executionQuality,
      discipline = discipline,
    ),
  )

  fun toOrderFlowSectionState(): TradeOrderFlowSectionState = TradeOrderFlowSectionState(
    orderFlowValues = orderFlowValues,
    flowItems = flowItems,
    tradeInstrument = instrument,
    tradeDateMillis = tradeDateMillis,
    entryTimeMillis = entryTimeMillis,
    exitTimeMillis = exitTimeMillis,
    tradePhotos = photos.filter { !it.isDeleted },
    bookmapDomPhotos = photos.filter {
      !it.isDeleted &&
        (it.category == TradePhotoCategory.BOOKMAP || it.category == TradePhotoCategory.DOM)
    },
    isCvdEntryOverridden = isCvdEntryOverridden,
    isCvdExitOverridden = isCvdExitOverridden,
    isCvdDirectionOverridden = isCvdDirectionOverridden,
    isReadingFootprintChart = isReadingFootprintChart,
    footprintAutofillError = footprintAutofillError,
    aiDraftOrderFlowKeys = aiDraftOrderFlowKeys,
    aiAutofillWarnings = aiAutofillWarnings,
    aiAutofillCvdShown = aiAutofillCvdShown,
    pendingTimestampConflicts = pendingTimestampConflicts,
    isReadingLiquidityChart = isReadingLiquidityChart,
    liquidityAutofillError = liquidityAutofillError,
    liquiditySnapshotDrafts = liquiditySnapshotDrafts,
    liquidityAutofillWarnings = liquidityAutofillWarnings,
    liquidityReferenceLastPrice = liquidityReferenceLastPrice,
    includedMismatchedLevelIds = includedMismatchedLevelIds,
  )

  fun toChartDocsSectionState(): TradeChartDocsSectionState = TradeChartDocsSectionState(
    photos = photos,
    isProcessingPhoto = isProcessingPhoto,
    vpFieldValues = buildMap {
      for (key in VP_PRESET_FIELD_KEYS) {
        val text = orderFlowValues[key]?.textValue?.trim().orEmpty()
        if (text.isNotEmpty()) {
          put(key, text)
        }
      }
    },
  )

  fun toDraftDto(): TradeDraftDto = TradeDraftDto(
    editingTradeId = editingTradeId,
    tradeCode = tradeCode,
    tradeDateMillis = tradeDateMillis,
    timezone = timezone,
    account = account,
    instrument = instrument,
    broker = broker,
    assetClass = assetClass?.name,
    direction = direction.name,
    session = session?.name,
    inKillZone = inKillZone,
    isSessionOverridden = isSessionOverridden,
    status = status.name,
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
    orderFlowValues = orderFlowValues.mapValues { (_, v) ->
      OrderFlowDraftValue(
        textValue = v.textValue,
        boolValue = v.boolValue,
        note = v.note,
        source = v.source.name,
      )
    },
    photos = photos.filterNot { it.isDeleted }.map { photo ->
      TradePhotoDraftDto(
        id = photo.id,
        tradeId = photo.tradeId,
        category = photo.category.name,
        customLabel = photo.customLabel,
        description = photo.description,
        takenTimeMillis = photo.takenTimeMillis,
        filePath = photo.filePath,
        updatedAt = photo.updatedAt,
        annotations = AnnotationCodec.normalizeJson(photo.annotations),
      )
    },
    flowItems = flowItems.filterNot { it.isDeleted }.map { item ->
      TradeFlowItemDraftDto(
        id = item.id,
        tradeId = item.tradeId,
        itemType = item.itemType.name,
        sortOrder = item.sortOrder,
        dataJson = item.dataJson,
        source = item.source.name,
        updatedAt = item.updatedAt,
      )
    },
    isCvdEntryOverridden = isCvdEntryOverridden,
    isCvdExitOverridden = isCvdExitOverridden,
    isCvdDirectionOverridden = isCvdDirectionOverridden,
    outcomeManual = outcomeManual,
    manualOutcome = manualOutcome?.name,
    duringTradeEmotion = duringTradeEmotion,
    focus = focus,
    stress = stress,
    energy = energy,
    emotionalTrigger = emotionalTrigger,
    planFollowed = planFollowed?.name,
    wouldRetake = wouldRetake?.name,
    tradeGrade = tradeGrade?.name,
    overallReview = overallReview,
    wouldChange = wouldChange,
    setupQuality = setupQuality,
    orderFlowConfidence = orderFlowConfidence,
    executionQuality = executionQuality,
    discipline = discipline,
    scorecardComments = scorecardComments,
    aiDraftOrderFlowKeys = aiDraftOrderFlowKeys.toList(),
    aiAutofillWarnings = aiAutofillWarnings,
    aiAutofillCvdShown = aiAutofillCvdShown,
    pendingTimestampConflicts = pendingTimestampConflicts,
    liquiditySnapshotDrafts = liquiditySnapshotDrafts,
    liquidityAutofillWarnings = liquidityAutofillWarnings,
    liquidityReferenceLastPriceText = liquidityReferenceLastPrice?.let { OrderFlowNumberParser.formatRawEditable(it) }?.ifEmpty { null },
  )

  companion object {
    fun freshNew(nowMillis: Long = System.currentTimeMillis()): TradeFormState {
      val parts = TradeSessionClassifier.toKarachiParts(nowMillis)
      val todayKarachiStart = TradeSessionClassifier.fromKarachiParts(
        year = parts.year,
        month = parts.month,
        dayOfMonth = parts.dayOfMonth,
        hour = 0,
        minute = 0,
      )
      return TradeFormState(
        isLoaded = true,
        editingTradeId = null,
        tradeCode = TradeSessionClassifier.generateTradeCode(nowMillis),
        tradeDateMillis = todayKarachiStart,
        timezone = KARACHI_ZONE_ID,
      )
    }

    fun fromTrade(
      trade: Trade,
      sessionsConfig: TradingSessionsConfig,
      observations: List<TradeObservation> = emptyList(),
      photos: List<TradePhoto> = emptyList(),
      flowItems: List<TradeFlowItem> = emptyList(),
    ): TradeFormState {
      val auto = TradeSessionClassifier.classifyEpochMillis(trade.entryTimeMillis, sessionsConfig)
      val overridden = trade.session != auto.session || trade.inKillZone != auto.inKillZone
      val activeFlowItems = flowItems.filterNot { it.isDeleted }
      val initialOrderFlowMap = observations
        .filterNot { it.isDeleted }
        .associate { obs ->
          val text = if (obs.valueNum != null) {
            TradeCalculator.normalizeForStorage(obs.valueNum).orEmpty()
          } else {
            obs.valueText.orEmpty()
          }
          obs.fieldKey to OrderFlowInputValue(
            textValue = text,
            boolValue = obs.valueBool,
            note = obs.note,
            source = obs.source,
          )
        }
      val series = CvdSeriesCalculator.buildSeries(
        candles = TradeFlowItem.sortFootprintCandles(activeFlowItems),
        manualPoints = TradeFlowItem.sortCvdPoints(activeFlowItems),
      )
      val savedEntry = OrderFlowNumberParser.parseDecimal(
        initialOrderFlowMap[OrderFlowFieldCatalog.KEY_CVD_AT_ENTRY]?.textValue,
      )
      val savedExit = OrderFlowNumberParser.parseDecimal(
        initialOrderFlowMap[OrderFlowFieldCatalog.KEY_CVD_AT_EXIT]?.textValue,
      )
      val savedDirection = initialOrderFlowMap[OrderFlowFieldCatalog.KEY_CVD_DIRECTION]?.textValue?.trim()
      val autoEntry = CvdSeriesCalculator.findNearestValue(series, trade.entryTimeMillis)
      val autoExit = CvdSeriesCalculator.findNearestValue(series, trade.exitTimeMillis)
      val autoDirection = CvdSeriesCalculator.suggestDirection(savedEntry, savedExit, series)?.wireValue
      val entryOverridden = savedEntry != null &&
        (autoEntry == null || savedEntry.compareTo(autoEntry) != 0)
      val exitOverridden = savedExit != null &&
        (autoExit == null || savedExit.compareTo(autoExit) != 0)
      val directionOverridden = !savedDirection.isNullOrEmpty() &&
        !savedDirection.equals(autoDirection, ignoreCase = true)
      return TradeFormState(
        isLoaded = true,
        editingTradeId = trade.id,
        tradeCode = trade.tradeCode.orEmpty(),
        tradeDateMillis = trade.tradeDateMillis,
        timezone = trade.timezone.ifBlank { KARACHI_ZONE_ID },
        account = trade.account.orEmpty(),
        instrument = trade.instrument,
        broker = trade.broker.orEmpty(),
        assetClass = trade.assetClass,
        direction = trade.direction,
        session = trade.session,
        inKillZone = trade.inKillZone,
        isSessionOverridden = overridden,
        status = trade.status,
        strategy = trade.strategy.orEmpty(),
        setup = trade.setup.orEmpty(),
        entryPriceText = TradeCalculator.normalizeForStorage(trade.entryPrice).orEmpty(),
        exitPriceText = TradeCalculator.normalizeForStorage(trade.exitPrice).orEmpty(),
        stopLossText = TradeCalculator.normalizeForStorage(trade.stopLoss).orEmpty(),
        takeProfitText = TradeCalculator.normalizeForStorage(trade.takeProfit).orEmpty(),
        sizeText = TradeCalculator.normalizeForStorage(trade.size).orEmpty(),
        pointValueText = TradeCalculator.normalizeForStorage(trade.pointValue) ?: "1",
        entryTimeMillis = trade.entryTimeMillis,
        exitTimeMillis = trade.exitTimeMillis,
        feesText = TradeCalculator.normalizeForStorage(trade.fees) ?: "0",
        slippageText = TradeCalculator.normalizeForStorage(trade.slippage).orEmpty(),
        accountSizeText = TradeCalculator.normalizeForStorage(trade.accountSize).orEmpty(),
        pnlIsManual = trade.pnlIsManual,
        manualGrossPnlText = if (trade.pnlIsManual) {
          TradeCalculator.normalizeForStorage(trade.grossPnl).orEmpty()
        } else {
          ""
        },
        preTradeEmotion = trade.preTradeEmotion.orEmpty(),
        confidence = trade.confidence?.coerceIn(1, 10),
        patience = trade.patience?.coerceIn(1, 10),
        planConfirmed = trade.planConfirmed,
        marketPrepDone = trade.marketPrepDone,
        setupValid = trade.setupValid,
        sizingDiscipline = trade.sizingDiscipline,
        slAdherence = trade.slAdherence,
        ruleViolation = trade.ruleViolation,
        fomo = trade.fomo,
        revengeTrading = trade.revengeTrading,
        overtrading = trade.overtrading,
        executionNotes = trade.executionNotes.orEmpty(),
        mistakes = trade.mistakes,
        mistakeImpactText = ForgivingNumberParser.splitMistakeImpact(trade.mistakeImpact).second,
        mistakeImpactIsLoss = ForgivingNumberParser.splitMistakeImpact(trade.mistakeImpact).first,
        dailyRiskLimitStatus = trade.dailyRiskLimitStatus.orEmpty(),
        postTradeEmotion = trade.postTradeEmotion.orEmpty(),
        didWell = trade.didWell.orEmpty(),
        mistakesRootCause = trade.mistakesRootCause.orEmpty(),
        lessonsNextAction = trade.lessonsNextAction.orEmpty(),
        orderFlowValues = initialOrderFlowMap,
        photos = photos.filterNot { it.isDeleted },
        flowItems = activeFlowItems,
        isCvdEntryOverridden = entryOverridden,
        isCvdExitOverridden = exitOverridden,
        isCvdDirectionOverridden = directionOverridden,
        outcomeManual = trade.outcomeManual,
        manualOutcome = if (trade.outcomeManual) trade.outcome else null,
        duringTradeEmotion = trade.duringTradeEmotion,
        focus = trade.focus?.coerceIn(1, 10),
        stress = trade.stress?.coerceIn(1, 10),
        energy = trade.energy?.coerceIn(1, 10),
        emotionalTrigger = trade.emotionalTrigger,
        planFollowed = trade.planFollowed,
        wouldRetake = trade.wouldRetake,
        tradeGrade = trade.tradeGrade,
        overallReview = trade.overallReview,
        wouldChange = trade.wouldChange,
        setupQuality = trade.setupQuality?.coerceIn(0, 10),
        orderFlowConfidence = trade.orderFlowConfidence?.coerceIn(0, 10),
        executionQuality = trade.executionQuality?.coerceIn(0, 10),
        discipline = trade.discipline?.coerceIn(0, 10),
        scorecardComments = trade.scorecardComments,
      )
    }

    fun fromDraft(dto: TradeDraftDto): TradeFormState = TradeFormState(
      isLoaded = true,
      editingTradeId = dto.editingTradeId,
      restoredFromDraft = true,
      isDirty = true,
      isDraftSaved = true,
      tradeCode = dto.tradeCode,
      tradeDateMillis = dto.tradeDateMillis,
      timezone = dto.timezone.ifBlank { KARACHI_ZONE_ID },
      account = dto.account,
      instrument = dto.instrument,
      broker = dto.broker,
      assetClass = AssetClass.fromWire(dto.assetClass),
      direction = TradeDirection.fromWire(dto.direction),
      session = TradingSession.fromWire(dto.session),
      inKillZone = dto.inKillZone,
      isSessionOverridden = dto.isSessionOverridden,
      status = TradeStatus.fromWire(dto.status),
      strategy = dto.strategy,
      setup = dto.setup,
      entryPriceText = dto.entryPriceText,
      exitPriceText = dto.exitPriceText,
      stopLossText = dto.stopLossText,
      takeProfitText = dto.takeProfitText,
      sizeText = dto.sizeText,
      pointValueText = dto.pointValueText,
      entryTimeMillis = dto.entryTimeMillis,
      exitTimeMillis = dto.exitTimeMillis,
      feesText = dto.feesText,
      slippageText = dto.slippageText,
      accountSizeText = dto.accountSizeText,
      pnlIsManual = dto.pnlIsManual,
      manualGrossPnlText = dto.manualGrossPnlText,
      preTradeEmotion = dto.preTradeEmotion,
      confidence = dto.confidence?.coerceIn(1, 10),
      patience = dto.patience?.coerceIn(1, 10),
      planConfirmed = dto.planConfirmed,
      marketPrepDone = dto.marketPrepDone,
      setupValid = dto.setupValid,
      sizingDiscipline = dto.sizingDiscipline,
      slAdherence = dto.slAdherence,
      ruleViolation = dto.ruleViolation,
      fomo = dto.fomo,
      revengeTrading = dto.revengeTrading,
      overtrading = dto.overtrading,
      executionNotes = dto.executionNotes,
      mistakes = dto.mistakes,
      mistakeImpactText = run {
        val parsed = ForgivingNumberParser.parseDecimal(dto.mistakeImpactText, allowNegative = true, allowSuffixes = true)
        if (parsed != null && parsed.compareTo(BigDecimal.ZERO) < 0) {
          TradeCalculator.normalizeForStorage(parsed.abs()).orEmpty()
        } else {
          dto.mistakeImpactText
        }
      },
      mistakeImpactIsLoss = run {
        val parsed = ForgivingNumberParser.parseDecimal(dto.mistakeImpactText, allowNegative = true, allowSuffixes = true)
        if (parsed != null && parsed.compareTo(BigDecimal.ZERO) < 0) true else dto.mistakeImpactIsLoss
      },
      dailyRiskLimitStatus = dto.dailyRiskLimitStatus,
      postTradeEmotion = dto.postTradeEmotion,
      didWell = dto.didWell,
      mistakesRootCause = dto.mistakesRootCause,
      lessonsNextAction = dto.lessonsNextAction,
      orderFlowValues = dto.orderFlowValues.mapValues { (_, v) ->
        OrderFlowInputValue(
          textValue = v.textValue,
          boolValue = v.boolValue,
          note = v.note,
          source = ObservationSource.fromWire(v.source),
        )
      },
      photos = dto.photos.mapNotNull { photoDto ->
        val category = TradePhotoCategory.fromWire(photoDto.category) ?: return@mapNotNull null
        if (photoDto.id.isBlank() || photoDto.filePath.isBlank()) return@mapNotNull null
        TradePhoto(
          id = photoDto.id,
          tradeId = photoDto.tradeId,
          category = category,
          customLabel = TradePhotoCategory.normalizeCustomLabel(category, photoDto.customLabel),
          description = photoDto.description,
          takenTimeMillis = photoDto.takenTimeMillis,
          filePath = photoDto.filePath,
          updatedAt = photoDto.updatedAt,
          isDeleted = false,
          annotations = AnnotationCodec.normalizeJson(photoDto.annotations),
        )
      },
      flowItems = dto.flowItems.mapNotNull { itemDto ->
        val itemType = TradeFlowItemType.fromWire(itemDto.itemType) ?: return@mapNotNull null
        if (itemDto.id.isBlank()) return@mapNotNull null
        TradeFlowItem(
          id = itemDto.id,
          tradeId = itemDto.tradeId,
          itemType = itemType,
          sortOrder = itemDto.sortOrder,
          dataJson = itemDto.dataJson.ifBlank { "{}" },
          source = TradeFlowSource.fromWire(itemDto.source),
          updatedAt = itemDto.updatedAt,
          isDeleted = false,
        )
      },
      isCvdEntryOverridden = dto.isCvdEntryOverridden,
      isCvdExitOverridden = dto.isCvdExitOverridden,
      isCvdDirectionOverridden = dto.isCvdDirectionOverridden,
      outcomeManual = dto.outcomeManual,
      manualOutcome = TradeOutcome.fromWire(dto.manualOutcome),
      duringTradeEmotion = dto.duringTradeEmotion,
      focus = dto.focus?.coerceIn(1, 10),
      stress = dto.stress?.coerceIn(1, 10),
      energy = dto.energy?.coerceIn(1, 10),
      emotionalTrigger = dto.emotionalTrigger,
      planFollowed = PlanFollowed.fromWire(dto.planFollowed),
      wouldRetake = WouldRetake.fromWire(dto.wouldRetake),
      tradeGrade = TradeGrade.fromWire(dto.tradeGrade),
      overallReview = dto.overallReview,
      wouldChange = dto.wouldChange,
      setupQuality = dto.setupQuality?.coerceIn(0, 10),
      orderFlowConfidence = dto.orderFlowConfidence?.coerceIn(0, 10),
      executionQuality = dto.executionQuality?.coerceIn(0, 10),
      discipline = dto.discipline?.coerceIn(0, 10),
      scorecardComments = dto.scorecardComments,
      aiDraftOrderFlowKeys = dto.aiDraftOrderFlowKeys.toSet(),
      aiAutofillWarnings = dto.aiAutofillWarnings,
      aiAutofillCvdShown = dto.aiAutofillCvdShown,
      pendingTimestampConflicts = dto.pendingTimestampConflicts,
      liquiditySnapshotDrafts = dto.liquiditySnapshotDrafts,
      liquidityAutofillWarnings = dto.liquidityAutofillWarnings,
      liquidityReferenceLastPrice = OrderFlowNumberParser.parseDecimal(dto.liquidityReferenceLastPriceText),
    )
  }
}

@Immutable
data class TradeFormHeaderState(
  val isLoaded: Boolean = false,
  val editingTradeId: String? = null,
  val restoredFromDraft: Boolean = false,
  val isDraftSaved: Boolean = false,
  val isSaving: Boolean = false,
  val showInstrumentError: Boolean = false,
)

@Immutable
data class TradeIdSectionState(
  val tradeDateMillis: Long = 0L,
  val instrument: String = "",
  val showInstrumentError: Boolean = false,
  val direction: TradeDirection = TradeDirection.LONG,
  val assetClass: AssetClass? = null,
  val status: TradeStatus = TradeStatus.PLANNED,
  val broker: String = "",
  val account: String = "",
  val strategy: String = "",
  val setup: String = "",
  val tradeCode: String = "",
  val session: TradingSession? = null,
  val inKillZone: Boolean = false,
  val isSessionOverridden: Boolean = false,
)

@Immutable
data class TradeExecSectionState(
  val tradeDateMillis: Long = 0L,
  val direction: TradeDirection = TradeDirection.LONG,
  val entryPriceText: String = "",
  val exitPriceText: String = "",
  val stopLossText: String = "",
  val takeProfitText: String = "",
  val sizeText: String = "",
  val pointValueText: String = "1",
  val entryTimeMillis: Long? = null,
  val exitTimeMillis: Long? = null,
  val feesText: String = "0",
  val slippageText: String = "",
  val accountSizeText: String = "",
  val pnlIsManual: Boolean = false,
  val manualGrossPnlText: String = "",
)

@Immutable
data class TradePsychSectionState(
  val preTradeEmotion: String = "",
  val duringTradeEmotion: String = "",
  val postTradeEmotion: String = "",
  val confidence: Int? = null,
  val patience: Int? = null,
  val focus: Int? = null,
  val stress: Int? = null,
  val energy: Int? = null,
  val emotionalTrigger: String = "",
  val planConfirmed: Boolean = false,
  val marketPrepDone: Boolean = false,
  val setupValid: Boolean = false,
  val sizingDiscipline: Boolean = false,
  val slAdherence: Boolean = false,
  val ruleViolation: Boolean = false,
  val fomo: Boolean = false,
  val revengeTrading: Boolean = false,
  val overtrading: Boolean = false,
  val executionNotes: String = "",
  val checklistSummary: TradePsychologyChecklistSummary = TradePsychologyChecklistSummary(),
)

@Immutable
data class TradeReviewSectionState(
  val mistakes: List<String> = emptyList(),
  val mistakeImpactText: String = "",
  val mistakeImpactIsLoss: Boolean = true,
  val dailyRiskLimitStatus: String = "",
  val mistakesRootCause: String = "",
)

@Immutable
data class TradeResultReviewSectionState(
  val outcomeManual: Boolean = false,
  val manualOutcome: TradeOutcome? = null,
  val planFollowed: PlanFollowed? = null,
  val wouldRetake: WouldRetake? = null,
  val tradeGrade: TradeGrade? = null,
  val overallReview: String = "",
  val didWell: String = "",
  val wouldChange: String = "",
  val lessonsNextAction: String = "",
  val setupQuality: Int? = null,
  val orderFlowConfidence: Int? = null,
  val executionQuality: Int? = null,
  val discipline: Int? = null,
  val scorecardComments: String = "",
  val scorecardSummary: TradeScorecardSummary = TradeScorecardSummary(),
)

@Immutable
data class TradeResultStripState(
  val outcome: TradeOutcome? = null,
  val outcomeManual: Boolean = false,
  val netPnl: BigDecimal? = null,
  val realisedR: BigDecimal? = null,
  val tradeGrade: TradeGrade? = null,
  val session: TradingSession? = null,
  val inKillZone: Boolean = false,
)

private data class ResultStripInputs(
  val outcomeManual: Boolean,
  val manualOutcome: TradeOutcome?,
  val tradeGrade: TradeGrade?,
  val session: TradingSession?,
  val inKillZone: Boolean,
)

@Immutable
data class TradeOrderFlowSectionState(
  val orderFlowValues: Map<String, OrderFlowInputValue> = emptyMap(),
  val flowItems: List<TradeFlowItem> = emptyList(),
  val tradeInstrument: String = "",
  val tradeDateMillis: Long = 0L,
  val entryTimeMillis: Long? = null,
  val exitTimeMillis: Long? = null,
  val tradePhotos: List<TradePhoto> = emptyList(),
  val bookmapDomPhotos: List<TradePhoto> = emptyList(),
  val isCvdEntryOverridden: Boolean = false,
  val isCvdExitOverridden: Boolean = false,
  val isCvdDirectionOverridden: Boolean = false,
  val isReadingFootprintChart: Boolean = false,
  val footprintAutofillError: FootprintAutofillErrorKind? = null,
  val aiDraftOrderFlowKeys: Set<String> = emptySet(),
  val aiAutofillWarnings: List<String> = emptyList(),
  val aiAutofillCvdShown: List<AutofillCvdShownDto> = emptyList(),
  val pendingTimestampConflicts: List<AutofillTimestampCollision> = emptyList(),
  val isReadingLiquidityChart: Boolean = false,
  val liquidityAutofillError: FootprintAutofillErrorKind? = null,
  val liquiditySnapshotDrafts: List<LiquiditySnapshotDraft> = emptyList(),
  val liquidityAutofillWarnings: List<String> = emptyList(),
  val liquidityReferenceLastPrice: BigDecimal? = null,
  val includedMismatchedLevelIds: Set<String> = emptySet(),
)

@Immutable
data class TradeChartDocsSectionState(
  val photos: List<TradePhoto> = emptyList(),
  val isProcessingPhoto: Boolean = false,
  val vpFieldValues: Map<String, String> = emptyMap(),
)

private val VP_PRESET_FIELD_KEYS = listOf(
  AnnotationPresets.VP_POC_KEY,
  AnnotationPresets.VP_VAH_KEY,
  AnnotationPresets.VP_VAL_KEY,
  AnnotationPresets.VP_NAKED_POC_KEY,
)

@Immutable
data class TradeLadderReferencePrices(
  val entryPrice: BigDecimal? = null,
  val stopLoss: BigDecimal? = null,
  val takeProfit: BigDecimal? = null,
)

class TradeViewModel(
  private val repository: TradeRepository,
  private val photoStorage: PhotoStorageManager,
  moshi: Moshi,
  private val chartAutofillRepository: ChartAutofillRepository? = null,
  private val onTradesChanged: () -> Unit,
) : ViewModel() {
  private val draftAdapter: JsonAdapter<TradeDraftDto> = TradeDraftJsonAdapter.also {
    moshi.hashCode() // keep signature compatible without reflection adapter lookup
  }
  private var autosaveJob: Job? = null
  private var loadJob: Job? = null
  private var autofillJob: Job? = null
  private var liquidityAutofillJob: Job? = null
  private var loadedFormKey: String? = null

  val trades: StateFlow<List<Trade>> = repository.activeTrades.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = emptyList(),
  )

  val photoCountsByTrade: StateFlow<Map<String, Int>> = repository.activePhotoCountsByTrade.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = emptyMap(),
  )

  val sessionsConfig: StateFlow<TradingSessionsConfig> = repository.sessionsConfig.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = TradingSessionsConfig.DEFAULT,
  )

  val customFieldDefs: StateFlow<List<ObservationFieldDef>> = repository.activeFieldDefs.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = emptyList(),
  )

  val hiddenFieldDefs: StateFlow<List<ObservationFieldDef>> = repository.hiddenFieldDefs.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = emptyList(),
  )

  val addedStarterPacks: StateFlow<Set<StarterPack>> = repository.allFieldDefsIncludingDeleted
    .map { defs ->
      StarterPack.entries.filter { pack ->
        defs.any { it.key.startsWith(pack.keyPrefix) }
      }.toSet()
    }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = emptySet(),
    )

  val hasNewTradeDraft: StateFlow<Boolean> = repository.draftJson
    .map { json ->
      val dto = decodeDraft(json)
      dto != null && dto.editingTradeId == null
    }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = false,
    )

  private val _formState = MutableStateFlow(TradeFormState())
  val formState: StateFlow<TradeFormState> = _formState.asStateFlow()

  private val _formGeneration = MutableStateFlow(0)
  val formGeneration: StateFlow<Int> = _formGeneration.asStateFlow()

  val formHeaderState: StateFlow<TradeFormHeaderState> = _formState
    .map { it.toHeaderState() }
    .distinctUntilChanged()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TradeFormHeaderState())

  val idSectionState: StateFlow<TradeIdSectionState> = _formState
    .map { it.toIdSectionState() }
    .distinctUntilChanged()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TradeIdSectionState())

  val execSectionState: StateFlow<TradeExecSectionState> = _formState
    .map { it.toExecSectionState() }
    .distinctUntilChanged()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TradeExecSectionState())

  val psychSectionState: StateFlow<TradePsychSectionState> = _formState
    .map { it.toPsychSectionState() }
    .distinctUntilChanged()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TradePsychSectionState())

  val reviewSectionState: StateFlow<TradeReviewSectionState> = _formState
    .map { it.toReviewSectionState() }
    .distinctUntilChanged()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TradeReviewSectionState())

  val resultReviewSectionState: StateFlow<TradeResultReviewSectionState> = _formState
    .map { it.toResultReviewSectionState() }
    .distinctUntilChanged()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TradeResultReviewSectionState())

  val orderFlowSectionState: StateFlow<TradeOrderFlowSectionState> = _formState
    .map { it.toOrderFlowSectionState() }
    .distinctUntilChanged()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TradeOrderFlowSectionState())

  val chartDocsSectionState: StateFlow<TradeChartDocsSectionState> = _formState
    .map { it.toChartDocsSectionState() }
    .distinctUntilChanged()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TradeChartDocsSectionState())

  val computedMetrics: StateFlow<TradeComputedMetrics> = execSectionState
    .map { exec ->
      TradeCalculator.compute(
        TradeCalculationInput(
          direction = exec.direction,
          entryPrice = TradeCalculator.parseDecimal(exec.entryPriceText),
          exitPrice = TradeCalculator.parseDecimal(exec.exitPriceText),
          stopLoss = TradeCalculator.parseDecimal(exec.stopLossText),
          takeProfit = TradeCalculator.parseDecimal(exec.takeProfitText),
          size = TradeCalculator.parseDecimal(exec.sizeText),
          pointValue = TradeCalculator.parseDecimalWithBlankDefault(exec.pointValueText, BigDecimal.ONE),
          fees = TradeCalculator.parseDecimalWithBlankDefault(exec.feesText, BigDecimal.ZERO),
          accountSize = TradeCalculator.parseDecimal(exec.accountSizeText),
          entryTimeMillis = exec.entryTimeMillis,
          exitTimeMillis = exec.exitTimeMillis,
          pnlIsManual = exec.pnlIsManual,
          manualGrossPnl = TradeCalculator.parseDecimal(exec.manualGrossPnlText),
        ),
      )
    }
    .flowOn(Dispatchers.Default)
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TradeComputedMetrics())

  val resultStripState: StateFlow<TradeResultStripState> = combine(
    _formState.map {
      ResultStripInputs(
        outcomeManual = it.outcomeManual,
        manualOutcome = it.manualOutcome,
        tradeGrade = it.tradeGrade,
        session = it.session,
        inKillZone = it.inKillZone,
      )
    }.distinctUntilChanged(),
    computedMetrics,
  ) { inputs, metrics ->
    TradeResultStripState(
      outcome = TradeCalculator.resolveOutcome(
        outcomeManual = inputs.outcomeManual,
        manualOutcome = inputs.manualOutcome,
        computedOutcome = metrics.outcome,
      ),
      outcomeManual = inputs.outcomeManual,
      netPnl = metrics.netPnl,
      realisedR = metrics.realisedR,
      tradeGrade = inputs.tradeGrade,
      session = inputs.session,
      inKillZone = inputs.inKillZone,
    )
  }
    .flowOn(Dispatchers.Default)
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TradeResultStripState())

  val cvdSeriesState: StateFlow<List<CvdSeriesCalculator.CvdChartPoint>> = _formState
    .map { it.flowItems }
    .distinctUntilChanged()
    .map { items ->
      CvdSeriesCalculator.buildSeries(
        candles = TradeFlowItem.sortFootprintCandles(items),
        manualPoints = TradeFlowItem.sortCvdPoints(items),
      )
    }
    .flowOn(Dispatchers.Default)
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

  val ladderPricesState: StateFlow<TradeLadderReferencePrices> = _formState
    .map { Triple(it.entryPriceText, it.stopLossText, it.takeProfitText) }
    .distinctUntilChanged()
    .map { (entryText, slText, tpText) ->
      TradeLadderReferencePrices(
        entryPrice = TradeCalculator.parseDecimal(entryText),
        stopLoss = TradeCalculator.parseDecimal(slText),
        takeProfit = TradeCalculator.parseDecimal(tpText),
      )
    }
    .flowOn(Dispatchers.Default)
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TradeLadderReferencePrices())

  val liquiditySummaryState: StateFlow<LiquiditySummary> = combine(
    ladderPricesState,
    _formState.map {
      Triple(it.flowItems, it.instrument, it.includedMismatchedLevelIds)
    }.distinctUntilChanged(),
  ) { prices, (items, instrument, includedMismatchedIds) ->
    val levels = TradeFlowItem.sortLiquidityLevels(items)
    LiquiditySummaryCalculator.compute(
      entryPrice = prices.entryPrice,
      stopLoss = prices.stopLoss,
      levels = levels,
      tradeInstrument = instrument,
      includedMismatchedLevelIds = includedMismatchedIds,
    )
  }
    .flowOn(Dispatchers.Default)
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LiquiditySummary())

  val orderFlowFilledCountState: StateFlow<Int> = combine(
    _formState.map { Triple(it.orderFlowValues, it.flowItems, it.aiDraftOrderFlowKeys) }.distinctUntilChanged(),
    customFieldDefs,
  ) { (values, items, draftKeys), defs ->
    val builtInCount = OrderFlowFieldCatalog.builtInFields.count { field ->
      field.key !in draftKeys &&
        !(values[field.key] ?: OrderFlowInputValue()).isEmptyFor(field.valueType)
    }
    val customCount = defs.count { def ->
      def.key !in draftKeys &&
        !(values[def.key] ?: OrderFlowInputValue()).isEmptyFor(def.valueType)
    }
    val flowItemCount = items.count { !it.isDeleted && it.source != TradeFlowSource.AI_DRAFT }
    builtInCount + customCount + flowItemCount
  }
    .flowOn(Dispatchers.Default)
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

  private val _feedback = Channel<TradeFeedback>(Channel.BUFFERED)
  val feedback: Flow<TradeFeedback> = _feedback.receiveAsFlow()

  fun openNewTrade() {
    loadForm(editingTradeId = null, forceReload = true)
  }

  fun openEditTrade(tradeId: String) {
    loadForm(editingTradeId = tradeId, forceReload = true)
  }

  fun ensureFormLoaded(editingTradeId: String?) {
    val targetKey = formKeyFor(editingTradeId)
    if (_formState.value.isLoaded && loadedFormKey == targetKey) return
    loadForm(editingTradeId = editingTradeId, forceReload = false)
  }

  private fun loadForm(editingTradeId: String?, forceReload: Boolean) {
    val targetKey = formKeyFor(editingTradeId)
    if (!forceReload && _formState.value.isLoaded && loadedFormKey == targetKey) return
    autosaveJob?.cancel()
    loadJob?.cancel()
    autofillJob?.cancel()
    liquidityAutofillJob?.cancel()
    loadedFormKey = targetKey

    loadJob = viewModelScope.launch {
      val draft = withContext(Dispatchers.IO) {
        decodeDraft(repository.readDraftJsonOnce())
      }
      val nextState = if (draft != null && draft.editingTradeId == editingTradeId) {
        TradeFormState.fromDraft(draft)
      } else if (editingTradeId != null) {
        val loaded = withContext(Dispatchers.IO) {
          val trade = repository.getActiveTradeById(editingTradeId)
          if (trade != null) {
            val obs = repository.getActiveObservationsForTrade(editingTradeId)
            val photos = repository.getActivePhotosForTrade(editingTradeId)
            val flowItems = repository.getActiveFlowItemsForTrade(editingTradeId)
            LoadedTradeBundle(trade, obs, photos, flowItems)
          } else {
            null
          }
        }
        if (loaded != null) {
          TradeFormState.fromTrade(
            trade = loaded.trade,
            sessionsConfig = sessionsConfig.value,
            observations = loaded.observations,
            photos = loaded.photos,
            flowItems = loaded.flowItems,
          )
        } else {
          TradeFormState.freshNew()
        }
      } else {
        TradeFormState.freshNew()
      }
      _formGeneration.value = _formGeneration.value + 1
      _formState.value = nextState
    }
  }

  fun updateForm(transform: (TradeFormState) -> TradeFormState) {
    val updated = transform(_formState.value).copy(
      isDirty = true,
      isDraftSaved = false,
    )
    _formState.value = updated
    scheduleDraftAutosave(updated)
  }

  fun updateEntryTime(entryTimeMillis: Long?) {
    val config = sessionsConfig.value
    updateForm { state ->
      val updatedBase = if (state.isSessionOverridden) {
        state.copy(entryTimeMillis = entryTimeMillis)
      } else {
        val classification = TradeSessionClassifier.classifyEpochMillis(entryTimeMillis, config)
        state.copy(
          entryTimeMillis = entryTimeMillis,
          session = classification.session,
          inKillZone = classification.inKillZone,
        )
      }
      recomputeCvdAutoFields(updatedBase)
    }
  }

  fun updateExitTime(exitTimeMillis: Long?) {
    updateForm { state ->
      recomputeCvdAutoFields(state.copy(exitTimeMillis = exitTimeMillis))
    }
  }

  fun selectSessionManual(session: TradingSession?) {
    updateForm { state ->
      state.copy(
        session = session,
        isSessionOverridden = true,
      )
    }
  }

  fun setInKillZoneManual(inKillZone: Boolean) {
    updateForm { state ->
      state.copy(
        inKillZone = inKillZone,
        isSessionOverridden = true,
      )
    }
  }

  fun resetSessionToAuto() {
    val config = sessionsConfig.value
    updateForm { state ->
      val classification = TradeSessionClassifier.classifyEpochMillis(state.entryTimeMillis, config)
      state.copy(
        session = classification.session,
        inKillZone = classification.inKillZone,
        isSessionOverridden = false,
      )
    }
  }

  fun toggleMistake(mistake: String) {
    val trimmed = mistake.trim()
    if (trimmed.isEmpty()) return
    updateForm { state ->
      val exists = state.mistakes.any { it.equals(trimmed, ignoreCase = true) }
      val next = if (exists) {
        state.mistakes.filterNot { it.equals(trimmed, ignoreCase = true) }
      } else {
        state.mistakes + trimmed
      }
      state.copy(mistakes = next)
    }
  }

  fun addCustomMistake(raw: String) {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return
    updateForm { state ->
      if (state.mistakes.any { it.equals(trimmed, ignoreCase = true) }) {
        state
      } else {
        state.copy(mistakes = state.mistakes + trimmed)
      }
    }
  }

  fun selectManualOutcome(outcome: TradeOutcome) {
    updateForm { state ->
      state.copy(
        outcomeManual = true,
        manualOutcome = outcome,
      )
    }
  }

  fun resetOutcomeToAuto() {
    updateForm { state ->
      state.copy(
        outcomeManual = false,
        manualOutcome = null,
      )
    }
  }

  fun toggleEmotion(slot: TradeEmotionSlot, emotion: String) {
    updateForm { state ->
      when (slot) {
        TradeEmotionSlot.BEFORE -> state.copy(
          preTradeEmotion = TradeEmotionCodec.toggle(state.preTradeEmotion, emotion),
        )
        TradeEmotionSlot.DURING -> state.copy(
          duringTradeEmotion = TradeEmotionCodec.toggle(state.duringTradeEmotion, emotion),
        )
        TradeEmotionSlot.AFTER -> state.copy(
          postTradeEmotion = TradeEmotionCodec.toggle(state.postTradeEmotion, emotion),
        )
      }
    }
  }

  fun addCustomEmotion(slot: TradeEmotionSlot, rawEmotion: String) {
    if (rawEmotion.isBlank()) return
    updateForm { state ->
      when (slot) {
        TradeEmotionSlot.BEFORE -> state.copy(
          preTradeEmotion = TradeEmotionCodec.addCustom(state.preTradeEmotion, rawEmotion),
        )
        TradeEmotionSlot.DURING -> state.copy(
          duringTradeEmotion = TradeEmotionCodec.addCustom(state.duringTradeEmotion, rawEmotion),
        )
        TradeEmotionSlot.AFTER -> state.copy(
          postTradeEmotion = TradeEmotionCodec.addCustom(state.postTradeEmotion, rawEmotion),
        )
      }
    }
  }

  fun updateOrderFlowText(fieldKey: String, value: String) {
    updateForm { state ->
      val current = state.orderFlowValues[fieldKey] ?: OrderFlowInputValue()
      val nextValue = current.copy(textValue = value, source = ObservationSource.USER)
      val nextMap = state.orderFlowValues.toMutableMap()
      if (nextValue.textValue.isEmpty() && nextValue.boolValue == null && nextValue.note.isNullOrBlank()) {
        nextMap.remove(fieldKey)
      } else {
        nextMap[fieldKey] = nextValue
      }
      val withField = state.copy(
        orderFlowValues = nextMap,
        aiDraftOrderFlowKeys = state.aiDraftOrderFlowKeys - fieldKey,
        isCvdEntryOverridden = state.isCvdEntryOverridden || fieldKey == OrderFlowFieldCatalog.KEY_CVD_AT_ENTRY,
        isCvdExitOverridden = state.isCvdExitOverridden || fieldKey == OrderFlowFieldCatalog.KEY_CVD_AT_EXIT,
        isCvdDirectionOverridden = state.isCvdDirectionOverridden || fieldKey == OrderFlowFieldCatalog.KEY_CVD_DIRECTION,
      )
      if (fieldKey == OrderFlowFieldCatalog.KEY_CVD_AT_ENTRY ||
        fieldKey == OrderFlowFieldCatalog.KEY_CVD_AT_EXIT
      ) {
        recomputeCvdAutoFields(withField)
      } else {
        withField
      }
    }
  }

  fun updateOrderFlowBool(fieldKey: String, value: Boolean?) {
    updateForm { state ->
      val current = state.orderFlowValues[fieldKey] ?: OrderFlowInputValue()
      val nextValue = current.copy(boolValue = value, source = ObservationSource.USER)
      val nextMap = state.orderFlowValues.toMutableMap()
      if (nextValue.boolValue == null && nextValue.textValue.isBlank() && nextValue.note.isNullOrBlank()) {
        nextMap.remove(fieldKey)
      } else {
        nextMap[fieldKey] = nextValue
      }
      state.copy(orderFlowValues = nextMap)
    }
  }

  fun resetCvdEntryToAuto() {
    updateForm { state ->
      recomputeCvdAutoFields(state.copy(isCvdEntryOverridden = false))
    }
  }

  fun resetCvdExitToAuto() {
    updateForm { state ->
      recomputeCvdAutoFields(state.copy(isCvdExitOverridden = false))
    }
  }

  fun resetCvdDirectionToAuto() {
    updateForm { state ->
      recomputeCvdAutoFields(state.copy(isCvdDirectionOverridden = false))
    }
  }

  fun saveFootprintCandle(
    editingItemId: String?,
    candle: FootprintCandleData,
    replaceExistingItemId: String? = null,
  ) {
    val current = _formState.value
    val activeCandles = current.flowItems.filter {
      !it.isDeleted && it.itemType == TradeFlowItemType.FOOTPRINT_CANDLE
    }
    if (editingItemId == null && replaceExistingItemId == null &&
      activeCandles.size >= MAX_FOOTPRINT_CANDLES_PER_TRADE
    ) {
      viewModelScope.launch { _feedback.send(TradeFeedback.FootprintCandleLimitReached) }
      return
    }

    updateForm { state ->
      val now = System.currentTimeMillis()
      val tradeId = state.editingTradeId.orEmpty()
      val nextSortOrder = (state.flowItems
        .filter { it.itemType == TradeFlowItemType.FOOTPRINT_CANDLE }
        .maxOfOrNull { it.sortOrder } ?: -1) + 1
      val targetReplaceId = replaceExistingItemId ?: editingItemId

      val remaining = state.flowItems.filterNot { item ->
        editingItemId != null &&
          replaceExistingItemId != null &&
          replaceExistingItemId != editingItemId &&
          item.id == editingItemId
      }

      val targetExisting = targetReplaceId?.let { targetId ->
        remaining.firstOrNull { it.id == targetId }
      }
      val cleanCandle = candle.clearAiDraftFlags()
      val updatedList = if (targetExisting != null) {
        remaining.map { item ->
          if (item.id == targetExisting.id) {
            item.copy(
              dataJson = FootprintCandleCodec.encode(cleanCandle),
              source = TradeFlowSource.USER,
              updatedAt = maxOf(now, item.updatedAt + 1L),
            )
          } else {
            item
          }
        }
      } else {
        remaining + TradeFlowItem.fromFootprintCandle(
          candle = cleanCandle,
          tradeId = tradeId,
          sortOrder = nextSortOrder,
          source = TradeFlowSource.USER,
          updatedAt = now,
        )
      }
      recomputeCvdAutoFields(state.copy(flowItems = updatedList))
    }
  }

  fun deleteFootprintCandle(itemId: String) {
    updateForm { state ->
      recomputeCvdAutoFields(
        state.copy(flowItems = state.flowItems.filterNot { it.id == itemId }),
      )
    }
  }

  fun saveCvdPoint(editingItemId: String?, point: CvdPointData) {
    updateForm { state ->
      val now = System.currentTimeMillis()
      val tradeId = state.editingTradeId.orEmpty()
      val existing = editingItemId?.let { id -> state.flowItems.firstOrNull { it.id == id } }
      val nextSortOrder = (state.flowItems
        .filter { it.itemType == TradeFlowItemType.CVD_POINT }
        .maxOfOrNull { it.sortOrder } ?: -1) + 1
      val updatedList = if (existing != null) {
        state.flowItems.map { item ->
          if (item.id == existing.id) {
            TradeFlowItem.fromCvdPoint(
              point = point,
              id = existing.id,
              tradeId = tradeId,
              sortOrder = existing.sortOrder,
              source = TradeFlowSource.USER,
              updatedAt = maxOf(now, existing.updatedAt + 1L),
            )
          } else {
            item
          }
        }
      } else {
        state.flowItems + TradeFlowItem.fromCvdPoint(
          point = point,
          tradeId = tradeId,
          sortOrder = nextSortOrder,
          source = TradeFlowSource.USER,
          updatedAt = now,
        )
      }
      recomputeCvdAutoFields(state.copy(flowItems = updatedList))
    }
  }

  fun deleteCvdPoint(itemId: String) {
    updateForm { state ->
      recomputeCvdAutoFields(
        state.copy(flowItems = state.flowItems.filterNot { it.id == itemId }),
      )
    }
  }

  fun saveLiquidityLevel(editingItemId: String?, level: LiquidityLevelData) {
    val current = _formState.value
    val activeLevels = current.flowItems.filter {
      !it.isDeleted && it.itemType == TradeFlowItemType.LIQUIDITY_LEVEL
    }
    if (editingItemId == null && activeLevels.size >= MAX_LIQUIDITY_LEVELS_PER_TRADE) {
      viewModelScope.launch { _feedback.send(TradeFeedback.LiquidityLevelLimitReached) }
      return
    }

    updateForm { state ->
      val now = System.currentTimeMillis()
      val tradeId = state.editingTradeId.orEmpty()
      val existing = editingItemId?.let { id -> state.flowItems.firstOrNull { it.id == id } }
      val nextSortOrder = (state.flowItems
        .filter { it.itemType == TradeFlowItemType.LIQUIDITY_LEVEL }
        .maxOfOrNull { it.sortOrder } ?: -1) + 1
      val updatedList = if (existing != null) {
        state.flowItems.map { item ->
          if (item.id == existing.id) {
            TradeFlowItem.fromLiquidityLevel(
              level = level,
              id = existing.id,
              tradeId = tradeId,
              sortOrder = existing.sortOrder,
              source = TradeFlowSource.USER,
              updatedAt = maxOf(now, existing.updatedAt + 1L),
            )
          } else {
            item
          }
        }
      } else {
        state.flowItems + TradeFlowItem.fromLiquidityLevel(
          level = level,
          tradeId = tradeId,
          sortOrder = nextSortOrder,
          source = TradeFlowSource.USER,
          updatedAt = now,
        )
      }
      state.copy(flowItems = updatedList)
    }
  }

  fun deleteLiquidityLevel(itemId: String) {
    updateForm { state ->
      state.copy(
        flowItems = state.flowItems.filterNot { it.id == itemId },
        includedMismatchedLevelIds = state.includedMismatchedLevelIds - itemId,
      )
    }
  }

  fun toggleIncludeMismatchedLevel(itemId: String) {
    val current = _formState.value
    val next = if (itemId in current.includedMismatchedLevelIds) {
      current.includedMismatchedLevelIds - itemId
    } else {
      current.includedMismatchedLevelIds + itemId
    }
    _formState.value = current.copy(includedMismatchedLevelIds = next)
  }

  fun saveBookEvent(editingItemId: String?, event: BookEventData) {
    val current = _formState.value
    val activeEvents = current.flowItems.filter {
      !it.isDeleted && it.itemType == TradeFlowItemType.BOOK_EVENT
    }
    if (editingItemId == null && activeEvents.size >= MAX_BOOK_EVENTS_PER_TRADE) {
      viewModelScope.launch { _feedback.send(TradeFeedback.BookEventLimitReached) }
      return
    }

    updateForm { state ->
      val now = System.currentTimeMillis()
      val tradeId = state.editingTradeId.orEmpty()
      val existing = editingItemId?.let { id -> state.flowItems.firstOrNull { it.id == id } }
      val nextSortOrder = (state.flowItems
        .filter { it.itemType == TradeFlowItemType.BOOK_EVENT }
        .maxOfOrNull { it.sortOrder } ?: -1) + 1
      val updatedList = if (existing != null) {
        state.flowItems.map { item ->
          if (item.id == existing.id) {
            TradeFlowItem.fromBookEvent(
              event = event,
              id = existing.id,
              tradeId = tradeId,
              sortOrder = existing.sortOrder,
              source = TradeFlowSource.USER,
              updatedAt = maxOf(now, existing.updatedAt + 1L),
            )
          } else {
            item
          }
        }
      } else {
        state.flowItems + TradeFlowItem.fromBookEvent(
          event = event,
          tradeId = tradeId,
          sortOrder = nextSortOrder,
          source = TradeFlowSource.USER,
          updatedAt = now,
        )
      }
      state.copy(flowItems = updatedList)
    }
  }

  fun deleteBookEvent(itemId: String) {
    updateForm { state ->
      state.copy(flowItems = state.flowItems.filterNot { it.id == itemId })
    }
  }

  fun addCustomField(
    section: ObservationSection,
    label: String,
    valueType: ObservationValueType,
    choices: List<String>,
  ) {
    viewModelScope.launch {
      withContext(Dispatchers.IO) {
        repository.addCustomField(
          section = section,
          label = label,
          valueType = valueType,
          choices = choices,
        )
      }
      onTradesChanged()
    }
  }

  fun addStarterPack(pack: StarterPack) {
    viewModelScope.launch {
      val added = withContext(Dispatchers.IO) {
        repository.addStarterPack(pack)
      }
      if (added) {
        _feedback.send(TradeFeedback.StarterPackAdded(pack))
        onTradesChanged()
      } else {
        _feedback.send(TradeFeedback.StarterPackAlreadyAdded(pack))
      }
    }
  }

  fun renameCustomField(id: String, newLabel: String) {
    viewModelScope.launch {
      withContext(Dispatchers.IO) {
        repository.renameFieldDef(id = id, newLabel = newLabel)
      }
      onTradesChanged()
    }
  }

  fun moveCustomField(section: ObservationSection, id: String, moveUp: Boolean) {
    viewModelScope.launch {
      withContext(Dispatchers.IO) {
        repository.moveFieldDef(section = section, id = id, moveUp = moveUp)
      }
      onTradesChanged()
    }
  }

  fun hideCustomField(id: String) {
    viewModelScope.launch {
      withContext(Dispatchers.IO) {
        repository.hideFieldDef(id = id)
      }
      onTradesChanged()
    }
  }

  fun restoreHiddenField(id: String) {
    viewModelScope.launch {
      withContext(Dispatchers.IO) {
        repository.restoreFieldDef(id = id)
      }
      onTradesChanged()
    }
  }

  fun addTradePhotos(
    category: TradePhotoCategory,
    uris: List<Uri>,
    customLabel: String = "",
  ) {
    if (uris.isEmpty()) return
    val currentState = _formState.value
    if (!currentState.isLoaded || currentState.isSaving || currentState.isProcessingPhoto) return
    val cleanCustomLabel = TradePhotoCategory.normalizeCustomLabel(category, customLabel)
    if (category == TradePhotoCategory.CUSTOM && cleanCustomLabel.isEmpty()) return

    val remaining = TradePhotoValidation.remainingSlotsForCategory(
      existingActivePhotos = currentState.photos,
      category = category,
      customLabel = cleanCustomLabel,
    )
    if (currentState.photos.size >= MAX_TRADE_PHOTOS_PER_TRADE) {
      viewModelScope.launch { _feedback.send(TradeFeedback.TradePhotoLimitTotal) }
      return
    }
    if (remaining <= 0) {
      viewModelScope.launch { _feedback.send(TradeFeedback.TradePhotoLimitCategory) }
      return
    }

    val accepted = uris.take(remaining)
    val overflowFeedback = if (uris.size > remaining) {
      val categoryCount = if (category == TradePhotoCategory.CUSTOM) {
        val targetKey = cleanCustomLabel.lowercase()
        currentState.photos.count {
          it.category == TradePhotoCategory.CUSTOM &&
            it.customLabel.trim().lowercase() == targetKey
        }
      } else {
        currentState.photos.count { it.category == category }
      }
      val categoryRemaining = (MAX_TRADE_PHOTOS_PER_CATEGORY - categoryCount).coerceAtLeast(0)
      if (remaining < categoryRemaining) {
        TradeFeedback.TradePhotoLimitTotal
      } else {
        TradeFeedback.TradePhotoLimitCategory
      }
    } else {
      null
    }

    _formState.value = currentState.copy(isProcessingPhoto = true)

    viewModelScope.launch {
      val newPhotos = mutableListOf<TradePhoto>()
      var hadFailure = false
      val tradeId = currentState.editingTradeId.orEmpty()
      val baseTime = System.currentTimeMillis()

      accepted.forEachIndexed { index, uri ->
        val photoId = UUID.randomUUID().toString()
        val savedPath = runCatching {
          photoStorage.saveChartScreenshot(
            sourceUri = uri,
            photoId = photoId,
            isPendingReplacement = false,
          )
        }.getOrNull()
        if (savedPath != null) {
          val stamp = baseTime + index
          newPhotos += TradePhoto(
            id = photoId,
            tradeId = tradeId,
            category = category,
            customLabel = cleanCustomLabel,
            description = null,
            takenTimeMillis = stamp,
            filePath = savedPath,
            updatedAt = stamp,
            isDeleted = false,
          )
        } else {
          hadFailure = true
        }
      }

      if (newPhotos.isNotEmpty()) {
        val latest = _formState.value
        val remainingNow = TradePhotoValidation.remainingSlotsForCategory(
          existingActivePhotos = latest.photos,
          category = category,
          customLabel = cleanCustomLabel,
        )
        val toAdd = newPhotos.take(remainingNow)
        val dropped = newPhotos.drop(remainingNow)
        if (dropped.isNotEmpty()) {
          withContext(Dispatchers.IO) {
            dropped.forEach { photoStorage.deletePathQuietly(it.filePath) }
          }
        }
        val updated = latest.copy(
          isProcessingPhoto = false,
          isDirty = true,
          isDraftSaved = false,
          photos = latest.photos + toAdd,
        )
        _formState.value = updated
        scheduleDraftAutosave(updated)
        if (category == TradePhotoCategory.FOOTPRINT && toAdd.isNotEmpty()) {
          triggerFootprintAutofill()
        } else if (category in LIQUIDITY_TRIGGER_CATEGORIES && toAdd.isNotEmpty()) {
          triggerLiquidityAutofill()
        }
      } else {
        _formState.value = _formState.value.copy(isProcessingPhoto = false)
      }

      if (hadFailure) {
        _feedback.send(TradeFeedback.TradePhotoSaveError)
      } else if (overflowFeedback != null) {
        _feedback.send(overflowFeedback)
      }
    }
  }

  fun replaceTradePhoto(photoId: String, uri: Uri) {
    val currentState = _formState.value
    if (!currentState.isLoaded || currentState.isSaving || currentState.isProcessingPhoto) return
    val existing = currentState.photos.firstOrNull { it.id == photoId } ?: return

    _formState.value = currentState.copy(isProcessingPhoto = true)

    viewModelScope.launch {
      // Write replacement to a pending path so Discard/Reset keeps any saved canonical file intact
      val nextPath = runCatching {
        photoStorage.saveChartScreenshot(
          sourceUri = uri,
          photoId = photoId,
          isPendingReplacement = true,
        )
      }.getOrNull()

      if (nextPath != null) {
        if (!photoStorage.isCanonicalTradePhotoPath(photoId, existing.filePath) &&
          existing.filePath != nextPath
        ) {
          withContext(Dispatchers.IO) {
            photoStorage.deletePathQuietly(existing.filePath)
          }
        }
        val now = System.currentTimeMillis()
        val latest = _formState.value
        val updated = latest.copy(
          isProcessingPhoto = false,
          isDirty = true,
          isDraftSaved = false,
          photos = latest.photos.map { photo ->
            if (photo.id == photoId) {
              photo.copy(
                filePath = nextPath,
                updatedAt = maxOf(now, photo.updatedAt + 1L),
              )
            } else {
              photo
            }
          },
        )
        _formState.value = updated
        scheduleDraftAutosave(updated)
        if (existing.category == TradePhotoCategory.FOOTPRINT) {
          triggerFootprintAutofill()
        } else if (existing.category in LIQUIDITY_TRIGGER_CATEGORIES) {
          triggerLiquidityAutofill()
        }
      } else {
        _formState.value = _formState.value.copy(isProcessingPhoto = false)
        _feedback.send(TradeFeedback.TradePhotoSaveError)
      }
    }
  }

  fun deleteTradePhoto(photoId: String) {
    val target = _formState.value.photos.firstOrNull { it.id == photoId } ?: return
    if (!photoStorage.isCanonicalTradePhotoPath(target.id, target.filePath)) {
      viewModelScope.launch(Dispatchers.IO) {
        photoStorage.deletePathQuietly(target.filePath)
      }
    }
    updateForm { state ->
      state.copy(photos = state.photos.filterNot { it.id == photoId })
    }
  }

  fun updateTradePhotoDescription(photoId: String, description: String) {
    updateForm { state ->
      state.copy(
        photos = state.photos.map { photo ->
          if (photo.id == photoId) {
            photo.copy(description = description)
          } else {
            photo
          }
        },
      )
    }
  }

  fun updateTradePhotoTakenTime(photoId: String, takenTimeMillis: Long) {
    updateForm { state ->
      state.copy(
        photos = state.photos.map { photo ->
          if (photo.id == photoId) {
            photo.copy(takenTimeMillis = takenTimeMillis)
          } else {
            photo
          }
        },
      )
    }
  }

  fun updateTradePhotoAnnotations(photoId: String, annotationsJson: String) {
    val normalized = AnnotationCodec.normalizeJson(annotationsJson)
    val now = System.currentTimeMillis()
    updateForm { state ->
      state.copy(
        photos = state.photos.map { photo ->
          if (photo.id == photoId) {
            photo.copy(
              annotations = normalized,
              updatedAt = maxOf(now, photo.updatedAt + 1L),
            )
          } else {
            photo
          }
        },
      )
    }
  }

  fun persistDraftImmediately() {
    val current = _formState.value
    if (!current.isLoaded || !current.isDirty || current.isSaving) return
    autosaveJob?.cancel()
    viewModelScope.launch(NonCancellable + Dispatchers.IO) {
      val json = encodeDraft(current.toDraftDto()) ?: return@launch
      repository.saveDraftJson(json)
      _formState.value = _formState.value.let { latest ->
        if (latest == current) latest.copy(isDraftSaved = true) else latest
      }
    }
  }

  fun discardActiveDraft() {
    val previousPhotos = _formState.value.photos
    val editingId = _formState.value.editingTradeId
    autosaveJob?.cancel()
    autofillJob?.cancel()
    liquidityAutofillJob?.cancel()
    viewModelScope.launch {
      withContext(Dispatchers.IO) {
        repository.clearDraftJson()
      }
      val resetState = if (editingId != null) {
        val loaded = withContext(Dispatchers.IO) {
          val trade = repository.getActiveTradeById(editingId)
          if (trade != null) {
            val obs = repository.getActiveObservationsForTrade(editingId)
            val photos = repository.getActivePhotosForTrade(editingId)
            val flowItems = repository.getActiveFlowItemsForTrade(editingId)
            LoadedTradeBundle(trade, obs, photos, flowItems)
          } else {
            null
          }
        }
        val savedPaths = loaded?.photos.orEmpty().map { it.filePath }.toSet()
        withContext(Dispatchers.IO) {
          previousPhotos.forEach { discarded ->
            if (discarded.filePath !in savedPaths) {
              photoStorage.deletePathQuietly(discarded.filePath)
            }
          }
        }
        if (loaded != null) {
          TradeFormState.fromTrade(
            trade = loaded.trade,
            sessionsConfig = sessionsConfig.value,
            observations = loaded.observations,
            photos = loaded.photos,
            flowItems = loaded.flowItems,
          )
        } else {
          TradeFormState.freshNew()
        }
      } else {
        withContext(Dispatchers.IO) {
          previousPhotos.forEach { photoStorage.deletePathQuietly(it.filePath) }
        }
        TradeFormState.freshNew()
      }
      _formGeneration.value = _formGeneration.value + 1
      _formState.value = resetState
    }
  }

  fun discardSavedNewDraft() {
    autosaveJob?.cancel()
    autofillJob?.cancel()
    liquidityAutofillJob?.cancel()
    viewModelScope.launch {
      withContext(Dispatchers.IO) {
        val current = decodeDraft(repository.readDraftJsonOnce())
        if (current != null && current.editingTradeId == null) {
          current.photos.forEach { photoStorage.deletePathQuietly(it.filePath) }
          repository.clearDraftJson()
        }
      }
      if (loadedFormKey == NEW_FORM_KEY) {
        loadedFormKey = null
        _formGeneration.value = _formGeneration.value + 1
        _formState.value = TradeFormState()
      }
    }
  }

  fun saveTrade(onSaved: () -> Unit) {
    val state = _formState.value
    if (!state.isLoaded || state.isSaving) return

    val instrument = state.instrument.trim()
    if (instrument.isEmpty()) {
      _formState.value = state.copy(showInstrumentError = true)
      viewModelScope.launch {
        _feedback.send(TradeFeedback.MissingInstrument)
      }
      return
    }

    autosaveJob?.cancel()
    autofillJob?.cancel()
    liquidityAutofillJob?.cancel()
    _formState.value = state.copy(
      isSaving = true,
      isReadingFootprintChart = false,
      isReadingLiquidityChart = false,
      showInstrumentError = false,
    )

    viewModelScope.launch {
      try {
        val isEditing = state.editingTradeId != null
        val pointValue = TradeCalculator.parseDecimalWithBlankDefault(state.pointValueText, BigDecimal.ONE)
          ?: BigDecimal.ONE
        val fees = TradeCalculator.parseDecimalWithBlankDefault(state.feesText, BigDecimal.ZERO)
          ?: BigDecimal.ZERO
        val computed = TradeCalculator.compute(
          TradeCalculationInput(
            direction = state.direction,
            entryPrice = TradeCalculator.parseDecimal(state.entryPriceText),
            exitPrice = TradeCalculator.parseDecimal(state.exitPriceText),
            stopLoss = TradeCalculator.parseDecimal(state.stopLossText),
            takeProfit = TradeCalculator.parseDecimal(state.takeProfitText),
            size = TradeCalculator.parseDecimal(state.sizeText),
            pointValue = pointValue,
            fees = fees,
            accountSize = TradeCalculator.parseDecimal(state.accountSizeText),
            entryTimeMillis = state.entryTimeMillis,
            exitTimeMillis = state.exitTimeMillis,
            pnlIsManual = state.pnlIsManual,
            manualGrossPnl = TradeCalculator.parseDecimal(state.manualGrossPnlText),
          ),
        )

        val now = System.currentTimeMillis()
        val trade = Trade(
          id = state.editingTradeId ?: UUID.randomUUID().toString(),
          updatedAt = now,
          isDeleted = false,
          tradeCode = state.tradeCode.trim().ifEmpty { null },
          tradeDateMillis = state.tradeDateMillis,
          timezone = state.timezone.ifBlank { KARACHI_ZONE_ID },
          account = state.account.trim().ifEmpty { null },
          instrument = instrument,
          broker = state.broker.trim().ifEmpty { null },
          assetClass = state.assetClass,
          direction = state.direction,
          session = state.session,
          inKillZone = state.inKillZone,
          status = state.status,
          strategy = state.strategy.trim().ifEmpty { null },
          setup = state.setup.trim().ifEmpty { null },
          entryPrice = TradeCalculator.parseDecimal(state.entryPriceText),
          exitPrice = TradeCalculator.parseDecimal(state.exitPriceText),
          stopLoss = TradeCalculator.parseDecimal(state.stopLossText),
          takeProfit = TradeCalculator.parseDecimal(state.takeProfitText),
          size = TradeCalculator.parseDecimal(state.sizeText),
          pointValue = pointValue,
          entryTimeMillis = state.entryTimeMillis,
          exitTimeMillis = state.exitTimeMillis,
          fees = fees,
          slippage = TradeCalculator.parseDecimal(state.slippageText),
          accountSize = TradeCalculator.parseDecimal(state.accountSizeText),
          grossPnl = computed.grossPnl,
          netPnl = computed.netPnl,
          initialRisk = computed.initialRisk,
          plannedRr = computed.plannedRr,
          realisedR = computed.realisedR,
          returnPct = computed.returnPct,
          outcome = TradeCalculator.resolveOutcome(
            outcomeManual = state.outcomeManual,
            manualOutcome = state.manualOutcome,
            computedOutcome = computed.outcome,
          ),
          outcomeManual = state.outcomeManual,
          pnlIsManual = state.pnlIsManual,
          preTradeEmotion = state.preTradeEmotion.trim().ifEmpty { null },
          duringTradeEmotion = state.duringTradeEmotion.trim(),
          confidence = state.confidence?.coerceIn(1, 10),
          patience = state.patience?.coerceIn(1, 10),
          focus = state.focus?.coerceIn(1, 10),
          stress = state.stress?.coerceIn(1, 10),
          energy = state.energy?.coerceIn(1, 10),
          emotionalTrigger = state.emotionalTrigger.trim(),
          planConfirmed = state.planConfirmed,
          marketPrepDone = state.marketPrepDone,
          setupValid = state.setupValid,
          sizingDiscipline = state.sizingDiscipline,
          slAdherence = state.slAdherence,
          ruleViolation = state.ruleViolation,
          fomo = state.fomo,
          revengeTrading = state.revengeTrading,
          overtrading = state.overtrading,
          executionNotes = state.executionNotes.trim().ifEmpty { null },
          mistakes = state.mistakes,
          mistakeImpact = ForgivingNumberParser.resolveMistakeImpact(
            rawAmount = state.mistakeImpactText,
            isLoss = state.mistakeImpactIsLoss,
          ),
          dailyRiskLimitStatus = state.dailyRiskLimitStatus.trim().ifEmpty { null },
          postTradeEmotion = state.postTradeEmotion.trim().ifEmpty { null },
          planFollowed = state.planFollowed,
          wouldRetake = state.wouldRetake,
          tradeGrade = state.tradeGrade,
          overallReview = state.overallReview.trim(),
          didWell = state.didWell.trim().ifEmpty { null },
          wouldChange = state.wouldChange.trim(),
          mistakesRootCause = state.mistakesRootCause.trim().ifEmpty { null },
          lessonsNextAction = state.lessonsNextAction.trim().ifEmpty { null },
          setupQuality = state.setupQuality?.coerceIn(0, 10),
          orderFlowConfidence = state.orderFlowConfidence?.coerceIn(0, 10),
          executionQuality = state.executionQuality?.coerceIn(0, 10),
          discipline = state.discipline?.coerceIn(0, 10),
          scorecardComments = state.scorecardComments.trim(),
        )

        withContext(Dispatchers.IO) {
          val promotedPhotos = state.photos.map { photo ->
            val promotedPath = photoStorage.promotePendingTradePhoto(photo.id, photo.filePath)
            if (promotedPath != photo.filePath) {
              photo.copy(
                filePath = promotedPath,
                updatedAt = maxOf(photo.updatedAt, now),
              )
            } else {
              photo
            }
          }
          val confirmedObservations = state.orderFlowValues.filterKeys { key ->
            key !in state.aiDraftOrderFlowKeys
          }
          repository.saveTradeWithDetails(
            trade = trade,
            inputsByFieldKey = confirmedObservations,
            activePhotos = promotedPhotos,
            activeFlowItems = state.flowItems,
            nowMillis = now,
          )
          repository.clearDraftJson()
        }

        loadedFormKey = null
        _formGeneration.value = _formGeneration.value + 1
        _formState.value = TradeFormState()
        _feedback.send(if (isEditing) TradeFeedback.Updated else TradeFeedback.Saved)
        onTradesChanged()
        onSaved()
      } catch (_: Exception) {
        _formState.value = _formState.value.copy(isSaving = false)
        _feedback.send(TradeFeedback.Error)
      }
    }
  }

  fun softDeleteTrade(trade: Trade) {
    viewModelScope.launch {
      withContext(Dispatchers.IO) {
        repository.softDeleteTrade(trade.id)
        val draft = decodeDraft(repository.readDraftJsonOnce())
        if (draft?.editingTradeId == trade.id) {
          draft.photos.forEach { photo ->
            if (!photoStorage.isCanonicalTradePhotoPath(photo.id, photo.filePath)) {
              photoStorage.deletePathQuietly(photo.filePath)
            }
          }
          repository.clearDraftJson()
        }
      }
      _feedback.send(TradeFeedback.Deleted(trade.id))
      onTradesChanged()
    }
  }

  fun restoreTrade(tradeId: String) {
    viewModelScope.launch {
      withContext(Dispatchers.IO) {
        repository.restoreTrade(tradeId)
      }
      onTradesChanged()
    }
  }

  fun updateSessionRule(updatedRule: SessionRule) {
    val nextConfig = sessionsConfig.value.withUpdatedRule(updatedRule)
    reclassifyOpenFormIfAuto(nextConfig)
    viewModelScope.launch(Dispatchers.IO) {
      repository.saveSessionsConfig(nextConfig)
    }
  }

  fun resetSessionRulesToDefault() {
    reclassifyOpenFormIfAuto(TradingSessionsConfig.DEFAULT)
    viewModelScope.launch {
      withContext(Dispatchers.IO) {
        repository.resetSessionsConfig()
      }
      _feedback.send(TradeFeedback.SessionsReset)
    }
  }

  private fun reclassifyOpenFormIfAuto(config: TradingSessionsConfig) {
    val current = _formState.value
    if (!current.isLoaded || current.isSessionOverridden) return
    val classification = TradeSessionClassifier.classifyEpochMillis(current.entryTimeMillis, config)
    if (current.session != classification.session || current.inKillZone != classification.inKillZone) {
      _formState.value = current.copy(
        session = classification.session,
        inKillZone = classification.inKillZone,
      )
    }
  }

  private fun scheduleDraftAutosave(snapshot: TradeFormState) {
    autosaveJob?.cancel()
    autosaveJob = viewModelScope.launch {
      delay(AUTOSAVE_DEBOUNCE_MS)
      val json = withContext(Dispatchers.IO) {
        encodeDraft(snapshot.toDraftDto())?.also { repository.saveDraftJson(it) }
      }
      if (json != null && _formState.value == snapshot) {
        _formState.value = snapshot.copy(isDraftSaved = true)
      }
    }
  }

  private fun encodeDraft(dto: TradeDraftDto): String? =
    runCatching { draftAdapter.toJson(dto) }.getOrNull()

  private fun decodeDraft(json: String?): TradeDraftDto? {
    if (json.isNullOrBlank()) return null
    return runCatching { draftAdapter.fromJson(json) }.getOrNull()
  }

  private fun recomputeCvdAutoFields(state: TradeFormState): TradeFormState {
    val sortedCandles = TradeFlowItem.sortFootprintCandles(state.flowItems)
    val sortedManualPoints = TradeFlowItem.sortCvdPoints(state.flowItems)
    val series = CvdSeriesCalculator.buildSeries(sortedCandles, sortedManualPoints)
    val nextMap = state.orderFlowValues.toMutableMap()

    if (!state.isCvdEntryOverridden) {
      val autoEntry = CvdSeriesCalculator.findNearestValue(series, state.entryTimeMillis)
      if (autoEntry != null) {
        nextMap[OrderFlowFieldCatalog.KEY_CVD_AT_ENTRY] = OrderFlowInputValue(
          textValue = OrderFlowNumberParser.formatRawEditable(autoEntry),
          source = ObservationSource.USER,
        )
      } else {
        nextMap.remove(OrderFlowFieldCatalog.KEY_CVD_AT_ENTRY)
      }
    }

    if (!state.isCvdExitOverridden) {
      val autoExit = CvdSeriesCalculator.findNearestValue(series, state.exitTimeMillis)
      if (autoExit != null) {
        nextMap[OrderFlowFieldCatalog.KEY_CVD_AT_EXIT] = OrderFlowInputValue(
          textValue = OrderFlowNumberParser.formatRawEditable(autoExit),
          source = ObservationSource.USER,
        )
      } else {
        nextMap.remove(OrderFlowFieldCatalog.KEY_CVD_AT_EXIT)
      }
    }

    if (!state.isCvdDirectionOverridden) {
      val entryDec = OrderFlowNumberParser.parseDecimal(nextMap[OrderFlowFieldCatalog.KEY_CVD_AT_ENTRY]?.textValue)
      val exitDec = OrderFlowNumberParser.parseDecimal(nextMap[OrderFlowFieldCatalog.KEY_CVD_AT_EXIT]?.textValue)
      val autoDir = CvdSeriesCalculator.suggestDirection(entryDec, exitDec, series)
      if (autoDir != null) {
        nextMap[OrderFlowFieldCatalog.KEY_CVD_DIRECTION] = OrderFlowInputValue(
          textValue = autoDir.wireValue,
          source = ObservationSource.USER,
        )
      } else {
        nextMap.remove(OrderFlowFieldCatalog.KEY_CVD_DIRECTION)
      }
    }

    return state.copy(orderFlowValues = nextMap)
  }

  fun retryFootprintAutofill() {
    triggerFootprintAutofill()
  }

  fun acceptAllAiDrafts() {
    updateForm { state ->
      val now = System.currentTimeMillis()
      val footprintDraftKeys = state.aiDraftOrderFlowKeys.filter {
        OrderFlowFieldCatalog.isFootprintDraftKey(it)
      }.toSet()
      val updatedFlow = state.flowItems.map { item ->
        if (item.itemType == TradeFlowItemType.FOOTPRINT_CANDLE && item.source == TradeFlowSource.AI_DRAFT) {
          val candle = item.asFootprintCandleOrNull()
          val cleanJson = candle?.clearAiDraftFlags()?.let { FootprintCandleCodec.encode(it) } ?: item.dataJson
          item.copy(
            dataJson = cleanJson,
            source = TradeFlowSource.AI_ACCEPTED,
            updatedAt = maxOf(now, item.updatedAt + 1L),
          )
        } else {
          item
        }
      }
      val updatedObs = state.orderFlowValues.mapValues { (key, value) ->
        if (key in footprintDraftKeys) {
          value.copy(source = ObservationSource.AI_ACCEPTED)
        } else {
          value
        }
      }
      recomputeCvdAutoFields(
        state.copy(
          flowItems = updatedFlow,
          orderFlowValues = updatedObs,
          aiDraftOrderFlowKeys = state.aiDraftOrderFlowKeys - footprintDraftKeys,
          aiAutofillWarnings = emptyList(),
          aiAutofillCvdShown = emptyList(),
        ),
      )
    }
  }

  fun acceptSelectedAiDrafts(selectedCandleIds: Set<String>, acceptPrefills: Boolean) {
    updateForm { state ->
      val now = System.currentTimeMillis()
      val footprintDraftKeys = state.aiDraftOrderFlowKeys.filter {
        OrderFlowFieldCatalog.isFootprintDraftKey(it)
      }.toSet()
      val updatedFlow = state.flowItems.map { item ->
        if (item.itemType == TradeFlowItemType.FOOTPRINT_CANDLE &&
          item.source == TradeFlowSource.AI_DRAFT &&
          item.id in selectedCandleIds
        ) {
          val candle = item.asFootprintCandleOrNull()
          val cleanJson = candle?.clearAiDraftFlags()?.let { FootprintCandleCodec.encode(it) } ?: item.dataJson
          item.copy(
            dataJson = cleanJson,
            source = TradeFlowSource.AI_ACCEPTED,
            updatedAt = maxOf(now, item.updatedAt + 1L),
          )
        } else {
          item
        }
      }
      val nextDraftKeys = if (acceptPrefills) {
        state.aiDraftOrderFlowKeys - footprintDraftKeys
      } else {
        state.aiDraftOrderFlowKeys
      }
      val updatedObs = if (acceptPrefills) {
        state.orderFlowValues.mapValues { (key, value) ->
          if (key in footprintDraftKeys) {
            value.copy(source = ObservationSource.AI_ACCEPTED)
          } else {
            value
          }
        }
      } else {
        state.orderFlowValues
      }
      val anyDraftCandlesLeft = updatedFlow.any {
        !it.isDeleted && it.itemType == TradeFlowItemType.FOOTPRINT_CANDLE && it.source == TradeFlowSource.AI_DRAFT
      }
      val anyFootprintKeysLeft = nextDraftKeys.any { OrderFlowFieldCatalog.isFootprintDraftKey(it) }
      val clearAuxInfo = !anyDraftCandlesLeft && !anyFootprintKeysLeft
      recomputeCvdAutoFields(
        state.copy(
          flowItems = updatedFlow,
          orderFlowValues = updatedObs,
          aiDraftOrderFlowKeys = nextDraftKeys,
          aiAutofillWarnings = if (clearAuxInfo) emptyList() else state.aiAutofillWarnings,
          aiAutofillCvdShown = if (clearAuxInfo) emptyList() else state.aiAutofillCvdShown,
        ),
      )
    }
  }

  fun discardAiDrafts() {
    updateForm { state ->
      val footprintDraftKeys = state.aiDraftOrderFlowKeys.filter {
        OrderFlowFieldCatalog.isFootprintDraftKey(it)
      }.toSet()
      val remainingFlow = state.flowItems.filterNot { item ->
        item.itemType == TradeFlowItemType.FOOTPRINT_CANDLE && item.source == TradeFlowSource.AI_DRAFT
      }
      val remainingObs = state.orderFlowValues.filterKeys { key ->
        key !in footprintDraftKeys
      }
      recomputeCvdAutoFields(
        state.copy(
          flowItems = remainingFlow,
          orderFlowValues = remainingObs,
          aiDraftOrderFlowKeys = state.aiDraftOrderFlowKeys - footprintDraftKeys,
          aiAutofillWarnings = emptyList(),
          aiAutofillCvdShown = emptyList(),
          pendingTimestampConflicts = emptyList(),
        ),
      )
    }
  }

  fun retryLiquidityAutofill() {
    triggerLiquidityAutofill()
  }

  fun acceptAllLiquidityAiDrafts() {
    updateForm { state ->
      val now = System.currentTimeMillis()
      val bookmapDraftKeys = state.aiDraftOrderFlowKeys.filter {
        OrderFlowFieldCatalog.isBookmapDraftKey(it)
      }.toSet()
      val updatedFlow = state.flowItems.map { item ->
        if (item.itemType == TradeFlowItemType.LIQUIDITY_LEVEL && item.source == TradeFlowSource.AI_DRAFT) {
          item.copy(
            source = TradeFlowSource.AI_ACCEPTED,
            updatedAt = maxOf(now, item.updatedAt + 1L),
          )
        } else {
          item
        }
      }
      val updatedObs = state.orderFlowValues.mapValues { (key, value) ->
        if (key in bookmapDraftKeys) {
          value.copy(source = ObservationSource.AI_ACCEPTED)
        } else {
          value
        }
      }
      state.copy(
        flowItems = updatedFlow,
        orderFlowValues = updatedObs,
        aiDraftOrderFlowKeys = state.aiDraftOrderFlowKeys - bookmapDraftKeys,
        liquidityAutofillWarnings = emptyList(),
      )
    }
  }

  fun acceptSelectedLiquidityAiDrafts(selectedLevelIds: Set<String>, acceptBookmapPrefills: Boolean) {
    updateForm { state ->
      val now = System.currentTimeMillis()
      val bookmapDraftKeys = state.aiDraftOrderFlowKeys.filter {
        OrderFlowFieldCatalog.isBookmapDraftKey(it)
      }.toSet()
      val updatedFlow = state.flowItems.map { item ->
        if (item.itemType == TradeFlowItemType.LIQUIDITY_LEVEL &&
          item.source == TradeFlowSource.AI_DRAFT &&
          item.id in selectedLevelIds
        ) {
          item.copy(
            source = TradeFlowSource.AI_ACCEPTED,
            updatedAt = maxOf(now, item.updatedAt + 1L),
          )
        } else {
          item
        }
      }
      val nextDraftKeys = if (acceptBookmapPrefills) {
        state.aiDraftOrderFlowKeys - bookmapDraftKeys
      } else {
        state.aiDraftOrderFlowKeys
      }
      val updatedObs = if (acceptBookmapPrefills) {
        state.orderFlowValues.mapValues { (key, value) ->
          if (key in bookmapDraftKeys) {
            value.copy(source = ObservationSource.AI_ACCEPTED)
          } else {
            value
          }
        }
      } else {
        state.orderFlowValues
      }
      val anyDraftLevelsLeft = updatedFlow.any {
        !it.isDeleted && it.itemType == TradeFlowItemType.LIQUIDITY_LEVEL && it.source == TradeFlowSource.AI_DRAFT
      }
      val anyBookmapKeysLeft = nextDraftKeys.any { OrderFlowFieldCatalog.isBookmapDraftKey(it) }
      val clearWarnings = !anyDraftLevelsLeft && !anyBookmapKeysLeft
      state.copy(
        flowItems = updatedFlow,
        orderFlowValues = updatedObs,
        aiDraftOrderFlowKeys = nextDraftKeys,
        liquidityAutofillWarnings = if (clearWarnings) emptyList() else state.liquidityAutofillWarnings,
      )
    }
  }

  fun discardLiquidityAiDrafts() {
    updateForm { state ->
      val bookmapDraftKeys = state.aiDraftOrderFlowKeys.filter {
        OrderFlowFieldCatalog.isBookmapDraftKey(it)
      }.toSet()
      val remainingFlow = state.flowItems.filterNot { item ->
        item.itemType == TradeFlowItemType.LIQUIDITY_LEVEL && item.source == TradeFlowSource.AI_DRAFT
      }
      val remainingObs = state.orderFlowValues.filterKeys { key ->
        key !in bookmapDraftKeys
      }
      state.copy(
        flowItems = remainingFlow,
        orderFlowValues = remainingObs,
        aiDraftOrderFlowKeys = state.aiDraftOrderFlowKeys - bookmapDraftKeys,
        liquidityAutofillWarnings = emptyList(),
        liquiditySnapshotDrafts = emptyList(),
        liquidityReferenceLastPrice = null,
      )
    }
  }

  fun acceptLiquiditySnapshot(draftId: String) {
    updateForm { state ->
      val draft = state.liquiditySnapshotDrafts.firstOrNull { it.id == draftId }
        ?: return@updateForm state
      val now = System.currentTimeMillis()
      val nextSortOrder = (state.flowItems
        .filter { it.itemType == TradeFlowItemType.LIQUIDITY_SNAPSHOT }
        .maxOfOrNull { it.sortOrder } ?: -1) + 1
      val savedItem = TradeFlowItem.fromLiquiditySnapshot(
        snapshot = draft.snapshot,
        tradeId = state.editingTradeId.orEmpty(),
        sortOrder = nextSortOrder,
        source = TradeFlowSource.AI_ACCEPTED,
        updatedAt = now,
      )
      state.copy(
        flowItems = state.flowItems + savedItem,
        liquiditySnapshotDrafts = state.liquiditySnapshotDrafts.filterNot { it.id == draftId },
      )
    }
  }

  fun appendLiquiditySnapshotToNotes(draftId: String) {
    updateForm { state ->
      val draft = state.liquiditySnapshotDrafts.firstOrNull { it.id == draftId }
        ?: return@updateForm state
      val snapshotLines = draft.snapshot.toNotesLines().trim().ifEmpty { null }
        ?: return@updateForm state
      val key = if (LiquiditySnapshotHelpers.isBookmapChartType(draft.snapshot.chartType)) {
        OrderFlowFieldCatalog.KEY_BOOKMAP_NOTES
      } else {
        OrderFlowFieldCatalog.KEY_LIQUIDITY_NOTES
      }
      val current = state.orderFlowValues[key] ?: OrderFlowInputValue()
      val existingText = current.textValue
      val combined = if (existingText.isBlank()) {
        snapshotLines
      } else {
        "${existingText.trimEnd()}\n\n$snapshotLines"
      }
      val nextMap = state.orderFlowValues.toMutableMap()
      nextMap[key] = current.copy(
        textValue = combined,
        source = ObservationSource.USER,
      )
      state.copy(orderFlowValues = nextMap)
    }
  }

  fun dismissLiquiditySnapshot(draftId: String) {
    updateForm { state ->
      state.copy(
        liquiditySnapshotDrafts = state.liquiditySnapshotDrafts.filterNot { it.id == draftId },
      )
    }
  }

  fun deleteLiquiditySnapshot(itemId: String) {
    updateForm { state ->
      state.copy(flowItems = state.flowItems.filterNot { it.id == itemId })
    }
  }

  fun resolveTimestampConflictReplace(conflictId: String) {
    updateForm { state ->
      val conflict = state.pendingTimestampConflicts.firstOrNull { it.id == conflictId }
        ?: return@updateForm state
      val now = System.currentTimeMillis()
      val cleanJson = FootprintCandleCodec.encode(conflict.scannedCandle.clearAiDraftFlags())
      val updatedFlow = state.flowItems.map { item ->
        if (item.id == conflict.existingItemId) {
          item.copy(
            dataJson = cleanJson,
            source = TradeFlowSource.AI_ACCEPTED,
            updatedAt = maxOf(now, item.updatedAt + 1L),
          )
        } else {
          item
        }
      }
      recomputeCvdAutoFields(
        state.copy(
          flowItems = updatedFlow,
          pendingTimestampConflicts = state.pendingTimestampConflicts.filterNot { it.id == conflictId },
        ),
      )
    }
  }

  fun resolveTimestampConflictKeepBoth(conflictId: String) {
    val current = _formState.value
    val activeCandles = current.flowItems.count {
      !it.isDeleted && it.itemType == TradeFlowItemType.FOOTPRINT_CANDLE
    }
    if (activeCandles >= MAX_FOOTPRINT_CANDLES_PER_TRADE) {
      viewModelScope.launch { _feedback.send(TradeFeedback.FootprintCandleLimitReached) }
      return
    }
    updateForm { state ->
      val conflict = state.pendingTimestampConflicts.firstOrNull { it.id == conflictId }
        ?: return@updateForm state
      val now = System.currentTimeMillis()
      val nextSortOrder = (state.flowItems
        .filter { it.itemType == TradeFlowItemType.FOOTPRINT_CANDLE }
        .maxOfOrNull { it.sortOrder } ?: -1) + 1
      val newItem = TradeFlowItem.fromFootprintCandle(
        candle = conflict.scannedCandle.clearAiDraftFlags(),
        tradeId = state.editingTradeId.orEmpty(),
        sortOrder = nextSortOrder,
        source = TradeFlowSource.AI_ACCEPTED,
        updatedAt = now,
      )
      recomputeCvdAutoFields(
        state.copy(
          flowItems = state.flowItems + newItem,
          pendingTimestampConflicts = state.pendingTimestampConflicts.filterNot { it.id == conflictId },
        ),
      )
    }
  }

  fun resolveTimestampConflictSkip(conflictId: String) {
    updateForm { state ->
      state.copy(
        pendingTimestampConflicts = state.pendingTimestampConflicts.filterNot { it.id == conflictId },
      )
    }
  }

  private fun triggerFootprintAutofill() {
    val repo = chartAutofillRepository ?: return
    val snapshot = _formState.value
    if (!snapshot.isLoaded || snapshot.isSaving) return
    val footprintPaths = snapshot.photos
      .filter { !it.isDeleted && it.category == TradePhotoCategory.FOOTPRINT }
      .sortedBy { it.takenTimeMillis }
      .map { it.filePath }
    if (footprintPaths.isEmpty()) return

    val targetFormKey = formKeyFor(snapshot.editingTradeId)
    val startGeneration = _formGeneration.value
    val requestedTimeframe = snapshot.orderFlowValues[OrderFlowFieldCatalog.KEY_FOOTPRINT_CHART_TIMEFRAME]?.textValue

    autofillJob?.cancel()
    autofillJob = viewModelScope.launch {
      if (!repo.aiChartReadingEnabled.first()) return@launch
      if (loadedFormKey != targetFormKey || _formGeneration.value != startGeneration) return@launch

      _formState.value = _formState.value.copy(
        isReadingFootprintChart = true,
        footprintAutofillError = null,
      )

      val result = repo.autofillFootprint(
        timeframe = requestedTimeframe,
        photoPaths = footprintPaths,
      )

      if (loadedFormKey != targetFormKey || _formGeneration.value != startGeneration) return@launch

      when (result) {
        ChartAutofillResult.NotEnabled, ChartAutofillResult.NoImages -> {
          _formState.value = _formState.value.copy(
            isReadingFootprintChart = false,
            footprintAutofillError = null,
          )
        }
        ChartAutofillResult.Offline -> {
          _formState.value = _formState.value.copy(
            isReadingFootprintChart = false,
            footprintAutofillError = FootprintAutofillErrorKind.OFFLINE,
          )
        }
        ChartAutofillResult.NotSignedIn -> {
          _formState.value = _formState.value.copy(
            isReadingFootprintChart = false,
            footprintAutofillError = FootprintAutofillErrorKind.SIGNED_OUT,
          )
        }
        ChartAutofillResult.NotConfigured -> {
          _formState.value = _formState.value.copy(
            isReadingFootprintChart = false,
            footprintAutofillError = FootprintAutofillErrorKind.NOT_CONFIGURED,
          )
        }
        ChartAutofillResult.ImagePrepFailed -> {
          _formState.value = _formState.value.copy(
            isReadingFootprintChart = false,
            footprintAutofillError = FootprintAutofillErrorKind.IMAGE_PREP_FAILED,
          )
        }
        is ChartAutofillResult.Error -> {
          _formState.value = _formState.value.copy(
            isReadingFootprintChart = false,
            footprintAutofillError = FootprintAutofillErrorKind.FAILED,
          )
        }
        is ChartAutofillResult.Success -> {
          val latest = _formState.value
          val chartZone = TradeSessionClassifier.sanitizeZoneId(
            latest.orderFlowValues[OrderFlowFieldCatalog.KEY_FOOTPRINT_CHART_TIMEZONE]?.textValue,
          )
          val confirmedCandles = TradeFlowItem.sortFootprintCandles(
            latest.flowItems.filter { !it.isDeleted && it.source != TradeFlowSource.AI_DRAFT },
          )
          val mapped = FootprintAutofillMapper.mapResponse(
            response = result.response,
            tradeDateMillis = latest.tradeDateMillis,
            chartTimezone = chartZone,
            existingCandles = confirmedCandles,
          )

          val baseFlow = if (result.response.candles.isNotEmpty()) {
            latest.flowItems.filterNot {
              it.itemType == TradeFlowItemType.FOOTPRINT_CANDLE && it.source == TradeFlowSource.AI_DRAFT
            }
          } else {
            latest.flowItems
          }

          val existingCandlesInBase = baseFlow.count {
            !it.isDeleted && it.itemType == TradeFlowItemType.FOOTPRINT_CANDLE
          }
          val remainingSlots = (MAX_FOOTPRINT_CANDLES_PER_TRADE - existingCandlesInBase).coerceAtLeast(0)
          val now = System.currentTimeMillis()
          var nextSortOrder = (baseFlow
            .filter { it.itemType == TradeFlowItemType.FOOTPRINT_CANDLE }
            .maxOfOrNull { it.sortOrder } ?: -1) + 1
          val newDraftItems = if (result.response.candles.isNotEmpty()) {
            mapped.nonConflictingCandles.take(remainingSlots).mapIndexed { index, candle ->
              TradeFlowItem.fromFootprintCandle(
                candle = candle,
                tradeId = latest.editingTradeId.orEmpty(),
                sortOrder = nextSortOrder++,
                source = TradeFlowSource.AI_DRAFT,
                updatedAt = now + index,
              )
            }
          } else {
            emptyList()
          }

          val nextObs = latest.orderFlowValues.toMutableMap()
          val nextDraftKeys = latest.aiDraftOrderFlowKeys.toMutableSet()

          fun applyPrefillIfEligible(key: String, candidate: String?) {
            val clean = candidate?.trim()?.ifEmpty { null } ?: return
            val existingVal = nextObs[key]
            if (existingVal == null || existingVal.textValue.isBlank() || key in nextDraftKeys) {
              nextObs[key] = OrderFlowInputValue(
                textValue = clean,
                boolValue = existingVal?.boolValue,
                note = existingVal?.note,
                source = ObservationSource.USER,
              )
              nextDraftKeys += key
            }
          }

          applyPrefillIfEligible(OrderFlowFieldCatalog.KEY_FOOTPRINT_CHART_SCOPE, mapped.prefillScope)
          applyPrefillIfEligible(OrderFlowFieldCatalog.KEY_FOOTPRINT_CHART_TIMEFRAME, mapped.prefillTimeframe)
          applyPrefillIfEligible(OrderFlowFieldCatalog.KEY_FOOTPRINT_NAKED_POC_LEVELS, mapped.prefillNakedPocs)

          val updated = latest.copy(
            isReadingFootprintChart = false,
            footprintAutofillError = null,
            isDirty = true,
            isDraftSaved = false,
            flowItems = baseFlow + newDraftItems,
            orderFlowValues = nextObs,
            aiDraftOrderFlowKeys = nextDraftKeys,
            aiAutofillWarnings = mapped.warnings,
            aiAutofillCvdShown = mapped.cvdShown,
            pendingTimestampConflicts = mapped.timestampCollisions,
          )
          _formState.value = updated
          scheduleDraftAutosave(updated)
        }
      }
    }
  }

  private fun triggerLiquidityAutofill() {
    val repo = chartAutofillRepository ?: return
    val snapshot = _formState.value
    if (!snapshot.isLoaded || snapshot.isSaving) return
    val liquidityPaths = snapshot.photos
      .filter { !it.isDeleted && it.category in LIQUIDITY_TRIGGER_CATEGORIES }
      .sortedBy { it.takenTimeMillis }
      .map { it.filePath }
    if (liquidityPaths.isEmpty()) return

    val targetFormKey = formKeyFor(snapshot.editingTradeId)
    val startGeneration = _formGeneration.value

    liquidityAutofillJob?.cancel()
    liquidityAutofillJob = viewModelScope.launch {
      if (!repo.aiChartReadingEnabled.first()) return@launch
      if (loadedFormKey != targetFormKey || _formGeneration.value != startGeneration) return@launch

      _formState.value = _formState.value.copy(
        isReadingLiquidityChart = true,
        liquidityAutofillError = null,
      )

      val result = repo.autofillLiquidity(photoPaths = liquidityPaths)

      if (loadedFormKey != targetFormKey || _formGeneration.value != startGeneration) return@launch

      when (result) {
        LiquidityAutofillResult.NotEnabled, LiquidityAutofillResult.NoImages -> {
          _formState.value = _formState.value.copy(
            isReadingLiquidityChart = false,
            liquidityAutofillError = null,
          )
        }
        LiquidityAutofillResult.Offline -> {
          _formState.value = _formState.value.copy(
            isReadingLiquidityChart = false,
            liquidityAutofillError = FootprintAutofillErrorKind.OFFLINE,
          )
        }
        LiquidityAutofillResult.NotSignedIn -> {
          _formState.value = _formState.value.copy(
            isReadingLiquidityChart = false,
            liquidityAutofillError = FootprintAutofillErrorKind.SIGNED_OUT,
          )
        }
        LiquidityAutofillResult.NotConfigured -> {
          _formState.value = _formState.value.copy(
            isReadingLiquidityChart = false,
            liquidityAutofillError = FootprintAutofillErrorKind.NOT_CONFIGURED,
          )
        }
        LiquidityAutofillResult.ImagePrepFailed -> {
          _formState.value = _formState.value.copy(
            isReadingLiquidityChart = false,
            liquidityAutofillError = FootprintAutofillErrorKind.IMAGE_PREP_FAILED,
          )
        }
        is LiquidityAutofillResult.Error -> {
          _formState.value = _formState.value.copy(
            isReadingLiquidityChart = false,
            liquidityAutofillError = FootprintAutofillErrorKind.FAILED,
          )
        }
        is LiquidityAutofillResult.Success -> {
          val latest = _formState.value
          val confirmedLevels = TradeFlowItem.sortLiquidityLevels(
            latest.flowItems.filter { !it.isDeleted && it.source != TradeFlowSource.AI_DRAFT },
          )
          val installedCustomKeys = customFieldDefs.value.map { it.key }.toSet()
          val entryPrice = TradeCalculator.parseDecimal(latest.entryPriceText)
          val mapped = LiquidityAutofillMapper.mapResponse(
            response = result.response,
            entryPrice = entryPrice,
            existingConfirmedLevels = confirmedLevels,
            installedCustomKeys = installedCustomKeys,
          )

          val baseFlow = if (result.response.levels.isNotEmpty()) {
            latest.flowItems.filterNot {
              it.itemType == TradeFlowItemType.LIQUIDITY_LEVEL && it.source == TradeFlowSource.AI_DRAFT
            }
          } else {
            latest.flowItems
          }

          val existingLevelsInBase = baseFlow.count {
            !it.isDeleted && it.itemType == TradeFlowItemType.LIQUIDITY_LEVEL
          }
          val remainingSlots = (MAX_LIQUIDITY_LEVELS_PER_TRADE - existingLevelsInBase).coerceAtLeast(0)
          val now = System.currentTimeMillis()
          var nextSortOrder = (baseFlow
            .filter { it.itemType == TradeFlowItemType.LIQUIDITY_LEVEL }
            .maxOfOrNull { it.sortOrder } ?: -1) + 1
          val newDraftItems = if (result.response.levels.isNotEmpty()) {
            mapped.mappedLevels.take(remainingSlots).mapIndexed { index, level ->
              TradeFlowItem.fromLiquidityLevel(
                level = level,
                tradeId = latest.editingTradeId.orEmpty(),
                sortOrder = nextSortOrder++,
                source = TradeFlowSource.AI_DRAFT,
                updatedAt = now + index,
              )
            }
          } else {
            emptyList()
          }

          val nextObs = latest.orderFlowValues.toMutableMap()
          val nextDraftKeys = latest.aiDraftOrderFlowKeys.toMutableSet()

          if (result.response.levels.isNotEmpty()) {
            val staleBookmapKeys = nextDraftKeys.filter { OrderFlowFieldCatalog.isBookmapDraftKey(it) }
            staleBookmapKeys.forEach { staleKey ->
              if (staleKey !in mapped.bookmapPrefills) {
                nextObs.remove(staleKey)
                nextDraftKeys.remove(staleKey)
              }
            }
          }

          mapped.bookmapPrefills.forEach { (key, candidateValue) ->
            val existingVal = nextObs[key]
            if (existingVal == null || existingVal.textValue.isBlank() || key in nextDraftKeys) {
              nextObs[key] = OrderFlowInputValue(
                textValue = candidateValue,
                boolValue = existingVal?.boolValue,
                note = existingVal?.note,
                source = ObservationSource.USER,
              )
              nextDraftKeys += key
            }
          }

          val nextSnapshotDrafts = if (mapped.snapshots.isNotEmpty()) {
            mapped.snapshots.map { snapshot -> LiquiditySnapshotDraft(snapshot = snapshot) }
          } else {
            latest.liquiditySnapshotDrafts
          }

          val updated = latest.copy(
            isReadingLiquidityChart = false,
            liquidityAutofillError = null,
            isDirty = true,
            isDraftSaved = false,
            flowItems = baseFlow + newDraftItems,
            orderFlowValues = nextObs,
            aiDraftOrderFlowKeys = nextDraftKeys,
            liquiditySnapshotDrafts = nextSnapshotDrafts,
            liquidityAutofillWarnings = mapped.warnings,
            liquidityReferenceLastPrice = mapped.referenceLastPrice ?: latest.liquidityReferenceLastPrice,
          )
          _formState.value = updated
          scheduleDraftAutosave(updated)
        }
      }
    }
  }

  private fun formKeyFor(editingTradeId: String?): String = editingTradeId ?: NEW_FORM_KEY

  private data class LoadedTradeBundle(
    val trade: Trade,
    val observations: List<TradeObservation>,
    val photos: List<TradePhoto>,
    val flowItems: List<TradeFlowItem>,
  )

  private companion object {
    const val NEW_FORM_KEY = "__new_trade__"
    const val AUTOSAVE_DEBOUNCE_MS = 400L
    val LIQUIDITY_TRIGGER_CATEGORIES = setOf(
      TradePhotoCategory.LIQUIDITY_HEATMAP,
      TradePhotoCategory.BOOKMAP,
      TradePhotoCategory.DOM,
    )
  }

  object Factory {
    fun create(
      repository: TradeRepository,
      photoStorage: PhotoStorageManager,
      moshi: Moshi,
      chartAutofillRepository: ChartAutofillRepository? = null,
      onTradesChanged: () -> Unit,
    ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
      @Suppress("UNCHECKED_CAST")
      override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return TradeViewModel(
          repository = repository,
          photoStorage = photoStorage,
          moshi = moshi,
          chartAutofillRepository = chartAutofillRepository,
          onTradesChanged = onTradesChanged,
        ) as T
      }
    }
  }
}
