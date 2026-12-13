package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.model.AssetClass
import com.example.model.KARACHI_ZONE_ID
import com.example.model.PlanFollowed
import com.example.model.Trade
import com.example.model.TradeCalculator
import com.example.model.TradeDirection
import com.example.model.TradeGrade
import com.example.model.TradeOutcome
import com.example.model.TradeStatus
import com.example.model.TradingSession
import com.example.model.WouldRetake
import org.json.JSONArray
import java.math.BigDecimal

@Entity(
  tableName = "trades",
  indices = [
    Index(value = ["trade_date_millis"]),
    Index(value = ["updated_at"]),
    Index(value = ["is_deleted"]),
  ],
)
data class TradeEntity(
  @PrimaryKey
  @ColumnInfo(name = "id")
  val id: String,
  @ColumnInfo(name = "updated_at")
  val updatedAt: Long,
  @ColumnInfo(name = "is_deleted")
  val isDeleted: Boolean = false,
  @ColumnInfo(name = "trade_code")
  val tradeCode: String? = null,
  @ColumnInfo(name = "trade_date_millis")
  val tradeDateMillis: Long,
  @ColumnInfo(name = "timezone")
  val timezone: String = KARACHI_ZONE_ID,
  @ColumnInfo(name = "account")
  val account: String? = null,
  @ColumnInfo(name = "instrument")
  val instrument: String,
  @ColumnInfo(name = "broker")
  val broker: String? = null,
  @ColumnInfo(name = "asset_class")
  val assetClass: String? = null,
  @ColumnInfo(name = "direction")
  val direction: String,
  @ColumnInfo(name = "session")
  val session: String? = null,
  @ColumnInfo(name = "in_kill_zone")
  val inKillZone: Boolean = false,
  @ColumnInfo(name = "status")
  val status: String,
  @ColumnInfo(name = "strategy")
  val strategy: String? = null,
  @ColumnInfo(name = "setup")
  val setup: String? = null,
  @ColumnInfo(name = "entry_price")
  val entryPrice: String? = null,
  @ColumnInfo(name = "exit_price")
  val exitPrice: String? = null,
  @ColumnInfo(name = "stop_loss")
  val stopLoss: String? = null,
  @ColumnInfo(name = "take_profit")
  val takeProfit: String? = null,
  @ColumnInfo(name = "size")
  val size: String? = null,
  @ColumnInfo(name = "point_value")
  val pointValue: String = "1",
  @ColumnInfo(name = "entry_time_millis")
  val entryTimeMillis: Long? = null,
  @ColumnInfo(name = "exit_time_millis")
  val exitTimeMillis: Long? = null,
  @ColumnInfo(name = "fees")
  val fees: String = "0",
  @ColumnInfo(name = "slippage")
  val slippage: String? = null,
  @ColumnInfo(name = "account_size")
  val accountSize: String? = null,
  @ColumnInfo(name = "gross_pnl")
  val grossPnl: String? = null,
  @ColumnInfo(name = "net_pnl")
  val netPnl: String? = null,
  @ColumnInfo(name = "initial_risk")
  val initialRisk: String? = null,
  @ColumnInfo(name = "planned_rr")
  val plannedRr: String? = null,
  @ColumnInfo(name = "realised_r")
  val realisedR: String? = null,
  @ColumnInfo(name = "return_pct")
  val returnPct: String? = null,
  @ColumnInfo(name = "outcome")
  val outcome: String? = null,
  @ColumnInfo(name = "outcome_manual")
  val outcomeManual: Boolean = false,
  @ColumnInfo(name = "pnl_is_manual")
  val pnlIsManual: Boolean = false,
  @ColumnInfo(name = "pre_trade_emotion")
  val preTradeEmotion: String? = null,
  @ColumnInfo(name = "during_trade_emotion")
  val duringTradeEmotion: String = "",
  @ColumnInfo(name = "confidence")
  val confidence: Int? = null,
  @ColumnInfo(name = "patience")
  val patience: Int? = null,
  @ColumnInfo(name = "focus")
  val focus: Int? = null,
  @ColumnInfo(name = "stress")
  val stress: Int? = null,
  @ColumnInfo(name = "energy")
  val energy: Int? = null,
  @ColumnInfo(name = "emotional_trigger")
  val emotionalTrigger: String = "",
  @ColumnInfo(name = "plan_confirmed")
  val planConfirmed: Boolean = false,
  @ColumnInfo(name = "market_prep_done")
  val marketPrepDone: Boolean = false,
  @ColumnInfo(name = "setup_valid")
  val setupValid: Boolean = false,
  @ColumnInfo(name = "sizing_discipline")
  val sizingDiscipline: Boolean = false,
  @ColumnInfo(name = "sl_adherence")
  val slAdherence: Boolean = false,
  @ColumnInfo(name = "rule_violation")
  val ruleViolation: Boolean = false,
  @ColumnInfo(name = "fomo")
  val fomo: Boolean = false,
  @ColumnInfo(name = "revenge_trading")
  val revengeTrading: Boolean = false,
  @ColumnInfo(name = "overtrading")
  val overtrading: Boolean = false,
  @ColumnInfo(name = "execution_notes")
  val executionNotes: String? = null,
  @ColumnInfo(name = "mistakes")
  val mistakes: String = "[]",
  @ColumnInfo(name = "mistake_impact")
  val mistakeImpact: String? = null,
  @ColumnInfo(name = "daily_risk_limit_status")
  val dailyRiskLimitStatus: String? = null,
  @ColumnInfo(name = "post_trade_emotion")
  val postTradeEmotion: String? = null,
  @ColumnInfo(name = "plan_followed")
  val planFollowed: String? = null,
  @ColumnInfo(name = "would_retake")
  val wouldRetake: String? = null,
  @ColumnInfo(name = "trade_grade")
  val tradeGrade: String? = null,
  @ColumnInfo(name = "overall_review")
  val overallReview: String = "",
  @ColumnInfo(name = "did_well")
  val didWell: String? = null,
  @ColumnInfo(name = "would_change")
  val wouldChange: String = "",
  @ColumnInfo(name = "mistakes_root_cause")
  val mistakesRootCause: String? = null,
  @ColumnInfo(name = "lessons_next_action")
  val lessonsNextAction: String? = null,
  @ColumnInfo(name = "setup_quality")
  val setupQuality: Int? = null,
  @ColumnInfo(name = "order_flow_confidence")
  val orderFlowConfidence: Int? = null,
  @ColumnInfo(name = "execution_quality")
  val executionQuality: Int? = null,
  @ColumnInfo(name = "discipline")
  val discipline: Int? = null,
  @ColumnInfo(name = "scorecard_comments")
  val scorecardComments: String = "",
)

object TradeMistakesCodec {
  fun encode(mistakes: List<String>): String {
    val array = JSONArray()
    mistakes.map { it.trim() }
      .filter { it.isNotEmpty() }
      .distinctBy { it.lowercase() }
      .forEach { array.put(it) }
    return array.toString()
  }

  fun decode(raw: String?): List<String> {
    if (raw.isNullOrBlank()) return emptyList()
    return runCatching {
      val array = JSONArray(raw)
      buildList(array.length()) {
        for (i in 0 until array.length()) {
          val item = array.optString(i, "").trim()
          if (item.isNotEmpty()) add(item)
        }
      }
    }.getOrDefault(emptyList())
  }
}

fun TradeEntity.toDomain(): Trade = Trade(
  id = id,
  updatedAt = updatedAt,
  isDeleted = isDeleted,
  tradeCode = tradeCode,
  tradeDateMillis = tradeDateMillis,
  timezone = timezone.ifBlank { KARACHI_ZONE_ID },
  account = account,
  instrument = instrument,
  broker = broker,
  assetClass = AssetClass.fromWire(assetClass),
  direction = TradeDirection.fromWire(direction),
  session = TradingSession.fromWire(session),
  inKillZone = inKillZone,
  status = TradeStatus.fromWire(status),
  strategy = strategy,
  setup = setup,
  entryPrice = TradeCalculator.parseDecimal(entryPrice),
  exitPrice = TradeCalculator.parseDecimal(exitPrice),
  stopLoss = TradeCalculator.parseDecimal(stopLoss),
  takeProfit = TradeCalculator.parseDecimal(takeProfit),
  size = TradeCalculator.parseDecimal(size),
  pointValue = TradeCalculator.parseDecimal(pointValue) ?: BigDecimal.ONE,
  entryTimeMillis = entryTimeMillis,
  exitTimeMillis = exitTimeMillis,
  fees = TradeCalculator.parseDecimal(fees) ?: BigDecimal.ZERO,
  slippage = TradeCalculator.parseDecimal(slippage),
  accountSize = TradeCalculator.parseDecimal(accountSize),
  grossPnl = TradeCalculator.parseDecimal(grossPnl),
  netPnl = TradeCalculator.parseDecimal(netPnl),
  initialRisk = TradeCalculator.parseDecimal(initialRisk),
  plannedRr = TradeCalculator.parseDecimal(plannedRr),
  realisedR = TradeCalculator.parseDecimal(realisedR),
  returnPct = TradeCalculator.parseDecimal(returnPct),
  outcome = TradeOutcome.fromWire(outcome),
  outcomeManual = outcomeManual,
  pnlIsManual = pnlIsManual,
  preTradeEmotion = preTradeEmotion,
  duringTradeEmotion = duringTradeEmotion,
  confidence = confidence?.coerceIn(1, 10),
  patience = patience?.coerceIn(1, 10),
  focus = focus?.coerceIn(1, 10),
  stress = stress?.coerceIn(1, 10),
  energy = energy?.coerceIn(1, 10),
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
  mistakes = TradeMistakesCodec.decode(mistakes),
  mistakeImpact = TradeCalculator.parseDecimal(mistakeImpact),
  dailyRiskLimitStatus = dailyRiskLimitStatus,
  postTradeEmotion = postTradeEmotion,
  planFollowed = PlanFollowed.fromWire(planFollowed),
  wouldRetake = WouldRetake.fromWire(wouldRetake),
  tradeGrade = TradeGrade.fromWire(tradeGrade),
  overallReview = overallReview,
  didWell = didWell,
  wouldChange = wouldChange,
  mistakesRootCause = mistakesRootCause,
  lessonsNextAction = lessonsNextAction,
  setupQuality = setupQuality?.coerceIn(0, 10),
  orderFlowConfidence = orderFlowConfidence?.coerceIn(0, 10),
  executionQuality = executionQuality?.coerceIn(0, 10),
  discipline = discipline?.coerceIn(0, 10),
  scorecardComments = scorecardComments,
)

fun Trade.toEntity(): TradeEntity = TradeEntity(
  id = id,
  updatedAt = updatedAt,
  isDeleted = isDeleted,
  tradeCode = tradeCode?.trim()?.ifEmpty { null },
  tradeDateMillis = tradeDateMillis,
  timezone = timezone.ifBlank { KARACHI_ZONE_ID },
  account = account?.trim()?.ifEmpty { null },
  instrument = instrument.trim(),
  broker = broker?.trim()?.ifEmpty { null },
  assetClass = assetClass?.name,
  direction = direction.name,
  session = session?.name,
  inKillZone = inKillZone,
  status = status.name,
  strategy = strategy?.trim()?.ifEmpty { null },
  setup = setup?.trim()?.ifEmpty { null },
  entryPrice = TradeCalculator.normalizeForStorage(entryPrice),
  exitPrice = TradeCalculator.normalizeForStorage(exitPrice),
  stopLoss = TradeCalculator.normalizeForStorage(stopLoss),
  takeProfit = TradeCalculator.normalizeForStorage(takeProfit),
  size = TradeCalculator.normalizeForStorage(size),
  pointValue = TradeCalculator.normalizeForStorage(pointValue) ?: "1",
  entryTimeMillis = entryTimeMillis,
  exitTimeMillis = exitTimeMillis,
  fees = TradeCalculator.normalizeForStorage(fees) ?: "0",
  slippage = TradeCalculator.normalizeForStorage(slippage),
  accountSize = TradeCalculator.normalizeForStorage(accountSize),
  grossPnl = TradeCalculator.normalizeForStorage(grossPnl),
  netPnl = TradeCalculator.normalizeForStorage(netPnl),
  initialRisk = TradeCalculator.normalizeForStorage(initialRisk),
  plannedRr = TradeCalculator.normalizeForStorage(plannedRr),
  realisedR = TradeCalculator.normalizeForStorage(realisedR),
  returnPct = TradeCalculator.normalizeForStorage(returnPct),
  outcome = outcome?.name,
  outcomeManual = outcomeManual,
  pnlIsManual = pnlIsManual,
  preTradeEmotion = preTradeEmotion?.trim()?.ifEmpty { null },
  duringTradeEmotion = duringTradeEmotion.trim(),
  confidence = confidence?.coerceIn(1, 10),
  patience = patience?.coerceIn(1, 10),
  focus = focus?.coerceIn(1, 10),
  stress = stress?.coerceIn(1, 10),
  energy = energy?.coerceIn(1, 10),
  emotionalTrigger = emotionalTrigger.trim(),
  planConfirmed = planConfirmed,
  marketPrepDone = marketPrepDone,
  setupValid = setupValid,
  sizingDiscipline = sizingDiscipline,
  slAdherence = slAdherence,
  ruleViolation = ruleViolation,
  fomo = fomo,
  revengeTrading = revengeTrading,
  overtrading = overtrading,
  executionNotes = executionNotes?.trim()?.ifEmpty { null },
  mistakes = TradeMistakesCodec.encode(mistakes),
  mistakeImpact = TradeCalculator.normalizeForStorage(mistakeImpact),
  dailyRiskLimitStatus = dailyRiskLimitStatus?.trim()?.ifEmpty { null },
  postTradeEmotion = postTradeEmotion?.trim()?.ifEmpty { null },
  planFollowed = planFollowed?.name,
  wouldRetake = wouldRetake?.name,
  tradeGrade = tradeGrade?.name,
  overallReview = overallReview.trim(),
  didWell = didWell?.trim()?.ifEmpty { null },
  wouldChange = wouldChange.trim(),
  mistakesRootCause = mistakesRootCause?.trim()?.ifEmpty { null },
  lessonsNextAction = lessonsNextAction?.trim()?.ifEmpty { null },
  setupQuality = setupQuality?.coerceIn(0, 10),
  orderFlowConfidence = orderFlowConfidence?.coerceIn(0, 10),
  executionQuality = executionQuality?.coerceIn(0, 10),
  discipline = discipline?.coerceIn(0, 10),
  scorecardComments = scorecardComments.trim(),
)
