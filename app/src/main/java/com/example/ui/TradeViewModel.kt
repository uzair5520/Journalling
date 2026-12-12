package com.example.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.TradeRepository
import com.example.data.local.PhotoStorageManager
import com.example.model.AssetClass
import com.example.model.KARACHI_ZONE_ID
import com.example.model.MAX_TRADE_PHOTOS_PER_CATEGORY
import com.example.model.MAX_TRADE_PHOTOS_PER_TRADE
import com.example.model.ObservationFieldDef
import com.example.model.ObservationSection
import com.example.model.ObservationSource
import com.example.model.ObservationValueType
import com.example.model.OrderFlowInputValue
import com.example.model.SessionRule
import com.example.model.StarterPack
import com.example.model.Trade
import com.example.model.TradeCalculationInput
import com.example.model.TradeCalculator
import com.example.model.TradeComputedMetrics
import com.example.model.TradeDirection
import com.example.model.TradeObservation
import com.example.model.TradePhoto
import com.example.model.TradePhotoCategory
import com.example.model.TradePhotoValidation
import com.example.model.TradeSessionClassifier
import com.example.model.TradeStatus
import com.example.model.TradingSession
import com.example.model.TradingSessionsConfig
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
  val description: String? = null,
  val takenTimeMillis: Long,
  val filePath: String,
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
  val dailyRiskLimitStatus: String = "",
  val postTradeEmotion: String = "",
  val didWell: String = "",
  val mistakesRootCause: String = "",
  val lessonsNextAction: String = "",
  val orderFlowValues: Map<String, OrderFlowDraftValue> = emptyMap(),
  val photos: List<TradePhotoDraftDto> = emptyList(),
)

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
  val dailyRiskLimitStatus: String = "",
  val postTradeEmotion: String = "",
  val didWell: String = "",
  val mistakesRootCause: String = "",
  val lessonsNextAction: String = "",
  val orderFlowValues: Map<String, OrderFlowInputValue> = emptyMap(),
  val photos: List<TradePhoto> = emptyList(),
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
        description = photo.description,
        takenTimeMillis = photo.takenTimeMillis,
        filePath = photo.filePath,
        updatedAt = photo.updatedAt,
      )
    },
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
    ): TradeFormState {
      val auto = TradeSessionClassifier.classifyEpochMillis(trade.entryTimeMillis, sessionsConfig)
      val overridden = trade.session != auto.session || trade.inKillZone != auto.inKillZone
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
        mistakeImpactText = TradeCalculator.normalizeForStorage(trade.mistakeImpact).orEmpty(),
        dailyRiskLimitStatus = trade.dailyRiskLimitStatus.orEmpty(),
        postTradeEmotion = trade.postTradeEmotion.orEmpty(),
        didWell = trade.didWell.orEmpty(),
        mistakesRootCause = trade.mistakesRootCause.orEmpty(),
        lessonsNextAction = trade.lessonsNextAction.orEmpty(),
        orderFlowValues = observations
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
          },
        photos = photos.filterNot { it.isDeleted },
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
      mistakeImpactText = dto.mistakeImpactText,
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
          description = photoDto.description,
          takenTimeMillis = photoDto.takenTimeMillis,
          filePath = photoDto.filePath,
          updatedAt = photoDto.updatedAt,
          isDeleted = false,
        )
      },
    )
  }
}

class TradeViewModel(
  private val repository: TradeRepository,
  private val photoStorage: PhotoStorageManager,
  moshi: Moshi,
  private val onTradesChanged: () -> Unit,
) : ViewModel() {
  private val draftAdapter: JsonAdapter<TradeDraftDto> = TradeDraftJsonAdapter.also {
    moshi.hashCode() // keep signature compatible without reflection adapter lookup
  }
  private var autosaveJob: Job? = null
  private var loadJob: Job? = null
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
          val obs = if (trade != null) repository.getActiveObservationsForTrade(editingTradeId) else emptyList()
          val photos = if (trade != null) repository.getActivePhotosForTrade(editingTradeId) else emptyList()
          Triple(trade, obs, photos)
        }
        val existing = loaded.first
        if (existing != null) {
          TradeFormState.fromTrade(existing, sessionsConfig.value, loaded.second, loaded.third)
        } else {
          TradeFormState.freshNew()
        }
      } else {
        TradeFormState.freshNew()
      }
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
      if (state.isSessionOverridden) {
        state.copy(entryTimeMillis = entryTimeMillis)
      } else {
        val classification = TradeSessionClassifier.classifyEpochMillis(entryTimeMillis, config)
        state.copy(
          entryTimeMillis = entryTimeMillis,
          session = classification.session,
          inKillZone = classification.inKillZone,
        )
      }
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
      state.copy(orderFlowValues = nextMap)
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

  fun addTradePhotos(category: TradePhotoCategory, uris: List<Uri>) {
    if (uris.isEmpty()) return
    val currentState = _formState.value
    if (!currentState.isLoaded || currentState.isSaving || currentState.isProcessingPhoto) return

    val remaining = TradePhotoValidation.remainingSlotsForCategory(currentState.photos, category)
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
      val categoryRemaining = (MAX_TRADE_PHOTOS_PER_CATEGORY -
        currentState.photos.count { it.category == category }).coerceAtLeast(0)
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
        val remainingNow = TradePhotoValidation.remainingSlotsForCategory(latest.photos, category)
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
    viewModelScope.launch {
      withContext(Dispatchers.IO) {
        repository.clearDraftJson()
      }
      val resetState = if (editingId != null) {
        val loaded = withContext(Dispatchers.IO) {
          val trade = repository.getActiveTradeById(editingId)
          val obs = if (trade != null) repository.getActiveObservationsForTrade(editingId) else emptyList()
          val photos = if (trade != null) repository.getActivePhotosForTrade(editingId) else emptyList()
          Triple(trade, obs, photos)
        }
        val saved = loaded.first
        val savedPaths = loaded.third.map { it.filePath }.toSet()
        withContext(Dispatchers.IO) {
          previousPhotos.forEach { discarded ->
            if (discarded.filePath !in savedPaths) {
              photoStorage.deletePathQuietly(discarded.filePath)
            }
          }
        }
        if (saved != null) {
          TradeFormState.fromTrade(saved, sessionsConfig.value, loaded.second, loaded.third)
        } else {
          TradeFormState.freshNew()
        }
      } else {
        withContext(Dispatchers.IO) {
          previousPhotos.forEach { photoStorage.deletePathQuietly(it.filePath) }
        }
        TradeFormState.freshNew()
      }
      _formState.value = resetState
    }
  }

  fun discardSavedNewDraft() {
    autosaveJob?.cancel()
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
    _formState.value = state.copy(isSaving = true, showInstrumentError = false)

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
          outcome = computed.outcome,
          pnlIsManual = state.pnlIsManual,
          preTradeEmotion = state.preTradeEmotion.trim().ifEmpty { null },
          confidence = state.confidence?.coerceIn(1, 10),
          patience = state.patience?.coerceIn(1, 10),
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
          mistakeImpact = TradeCalculator.parseDecimal(state.mistakeImpactText),
          dailyRiskLimitStatus = state.dailyRiskLimitStatus.trim().ifEmpty { null },
          postTradeEmotion = state.postTradeEmotion.trim().ifEmpty { null },
          didWell = state.didWell.trim().ifEmpty { null },
          mistakesRootCause = state.mistakesRootCause.trim().ifEmpty { null },
          lessonsNextAction = state.lessonsNextAction.trim().ifEmpty { null },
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
          repository.saveTradeWithDetails(
            trade = trade,
            inputsByFieldKey = state.orderFlowValues,
            activePhotos = promotedPhotos,
            nowMillis = now,
          )
          repository.clearDraftJson()
        }

        loadedFormKey = null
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

  private fun formKeyFor(editingTradeId: String?): String = editingTradeId ?: NEW_FORM_KEY

  private companion object {
    const val NEW_FORM_KEY = "__new_trade__"
    const val AUTOSAVE_DEBOUNCE_MS = 400L
  }

  object Factory {
    fun create(
      repository: TradeRepository,
      photoStorage: PhotoStorageManager,
      moshi: Moshi,
      onTradesChanged: () -> Unit,
    ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
      @Suppress("UNCHECKED_CAST")
      override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return TradeViewModel(
          repository = repository,
          photoStorage = photoStorage,
          moshi = moshi,
          onTradesChanged = onTradesChanged,
        ) as T
      }
    }
  }
}
