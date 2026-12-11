package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.TradeRepository
import com.example.model.AssetClass
import com.example.model.KARACHI_ZONE_ID
import com.example.model.SessionRule
import com.example.model.Trade
import com.example.model.TradeCalculationInput
import com.example.model.TradeCalculator
import com.example.model.TradeComputedMetrics
import com.example.model.TradeDirection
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
}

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
)

data class TradeFormState(
  val isLoaded: Boolean = false,
  val editingTradeId: String? = null,
  val restoredFromDraft: Boolean = false,
  val isDirty: Boolean = false,
  val isDraftSaved: Boolean = false,
  val showInstrumentError: Boolean = false,
  val isSaving: Boolean = false,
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
    )
  }
}

class TradeViewModel(
  private val repository: TradeRepository,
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

  val sessionsConfig: StateFlow<TradingSessionsConfig> = repository.sessionsConfig.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = TradingSessionsConfig.DEFAULT,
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
        val existing = withContext(Dispatchers.IO) {
          repository.getActiveTradeById(editingTradeId)
        }
        if (existing != null) {
          TradeFormState.fromTrade(existing, sessionsConfig.value)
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
    val editingId = _formState.value.editingTradeId
    autosaveJob?.cancel()
    viewModelScope.launch {
      withContext(Dispatchers.IO) {
        repository.clearDraftJson()
      }
      val resetState = if (editingId != null) {
        val saved = withContext(Dispatchers.IO) { repository.getActiveTradeById(editingId) }
        if (saved != null) TradeFormState.fromTrade(saved, sessionsConfig.value) else TradeFormState.freshNew()
      } else {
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
          repository.saveTrade(trade)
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
      moshi: Moshi,
      onTradesChanged: () -> Unit,
    ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
      @Suppress("UNCHECKED_CAST")
      override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return TradeViewModel(
          repository = repository,
          moshi = moshi,
          onTradesChanged = onTradesChanged,
        ) as T
      }
    }
  }
}
