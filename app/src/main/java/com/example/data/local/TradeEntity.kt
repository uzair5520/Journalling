package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.model.AssetClass
import com.example.model.KARACHI_ZONE_ID
import com.example.model.Trade
import com.example.model.TradeCalculator
import com.example.model.TradeDirection
import com.example.model.TradeOutcome
import com.example.model.TradeStatus
import com.example.model.TradingSession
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
  @ColumnInfo(name = "pnl_is_manual")
  val pnlIsManual: Boolean = false,
  @ColumnInfo(name = "pre_trade_emotion")
  val preTradeEmotion: String? = null,
  @ColumnInfo(name = "confidence")
  val confidence: Int? = null,
  @ColumnInfo(name = "patience")
  val patience: Int? = null,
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
  @ColumnInfo(name = "did_well")
  val didWell: String? = null,
  @ColumnInfo(name = "mistakes_root_cause")
  val mistakesRootCause: String? = null,
  @ColumnInfo(name = "lessons_next_action")
  val lessonsNextAction: String? = null,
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
  pnlIsManual = pnlIsManual,
  preTradeEmotion = preTradeEmotion,
  confidence = confidence?.coerceIn(1, 10),
  patience = patience?.coerceIn(1, 10),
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
  didWell = didWell,
  mistakesRootCause = mistakesRootCause,
  lessonsNextAction = lessonsNextAction,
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
  pnlIsManual = pnlIsManual,
  preTradeEmotion = preTradeEmotion?.trim()?.ifEmpty { null },
  confidence = confidence?.coerceIn(1, 10),
  patience = patience?.coerceIn(1, 10),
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
  didWell = didWell?.trim()?.ifEmpty { null },
  mistakesRootCause = mistakesRootCause?.trim()?.ifEmpty { null },
  lessonsNextAction = lessonsNextAction?.trim()?.ifEmpty { null },
)
