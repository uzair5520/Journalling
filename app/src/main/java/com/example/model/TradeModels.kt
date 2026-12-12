package com.example.model

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.example.R
import java.math.BigDecimal
import java.util.UUID

const val KARACHI_ZONE_ID = "Asia/Karachi"

val STANDARD_TRADE_MISTAKES: List<String> = listOf(
  "Early entry",
  "Late entry",
  "Premature exit",
  "Delayed exit",
  "Poor risk mgmt",
  "Invalid setup",
  "Against plan",
  "Ignored order flow",
)

enum class AssetClass(
  @StringRes val labelRes: Int,
) {
  FOREX(R.string.trade_asset_forex),
  FUTURES(R.string.trade_asset_futures),
  CRYPTO(R.string.trade_asset_crypto),
  EQUITIES(R.string.trade_asset_equities),
  ;

  companion object {
    fun fromWire(value: String?): AssetClass? =
      entries.firstOrNull { it.name.equals(value?.trim(), ignoreCase = true) }
  }
}

enum class TradeDirection(
  @StringRes val labelRes: Int,
) {
  LONG(R.string.trade_direction_long),
  SHORT(R.string.trade_direction_short),
  ;

  companion object {
    fun fromWire(value: String?): TradeDirection =
      entries.firstOrNull { it.name.equals(value?.trim(), ignoreCase = true) } ?: LONG
  }
}

enum class TradingSession(
  @StringRes val labelRes: Int,
) {
  ASIA(R.string.trade_session_asia),
  LONDON(R.string.trade_session_london),
  NEW_YORK(R.string.trade_session_new_york),
  ;

  companion object {
    fun fromWire(value: String?): TradingSession? =
      entries.firstOrNull { it.name.equals(value?.trim(), ignoreCase = true) }
  }
}

enum class TradeStatus(
  @StringRes val labelRes: Int,
) {
  PLANNED(R.string.trade_status_planned),
  OPEN(R.string.trade_status_open),
  PARTIAL(R.string.trade_status_partial),
  CLOSED(R.string.trade_status_closed),
  CANCELLED(R.string.trade_status_cancelled),
  ;

  companion object {
    fun fromWire(value: String?): TradeStatus =
      entries.firstOrNull { it.name.equals(value?.trim(), ignoreCase = true) } ?: PLANNED
  }
}

enum class TradeOutcome(
  @StringRes val labelRes: Int,
) {
  WIN(R.string.trade_outcome_win),
  LOSS(R.string.trade_outcome_loss),
  BREAKEVEN(R.string.trade_outcome_breakeven),
  ;

  companion object {
    fun fromWire(value: String?): TradeOutcome? =
      entries.firstOrNull { it.name.equals(value?.trim(), ignoreCase = true) }
  }
}

/**
 * Time-of-day window in [KARACHI_ZONE_ID], expressed as minutes since 00:00 (0..1439).
 * Windows with [endMinute] < [startMinute] wrap across midnight.
 */
@Immutable
data class SessionWindow(
  val startMinute: Int,
  val endMinute: Int,
) {
  val crossesMidnight: Boolean
    get() = endMinute < startMinute

  fun contains(minuteOfDay: Int): Boolean {
    val m = ((minuteOfDay % MINUTES_PER_DAY) + MINUTES_PER_DAY) % MINUTES_PER_DAY
    val start = startMinute.coerceIn(0, MINUTES_PER_DAY - 1)
    val end = endMinute.coerceIn(0, MINUTES_PER_DAY - 1)
    if (start == end) return false
    return if (start < end) {
      m in start until end
    } else {
      m >= start || m < end
    }
  }

  fun elapsedMinutesSinceStart(minuteOfDay: Int): Int {
    val m = ((minuteOfDay % MINUTES_PER_DAY) + MINUTES_PER_DAY) % MINUTES_PER_DAY
    val start = startMinute.coerceIn(0, MINUTES_PER_DAY - 1)
    return (m - start + MINUTES_PER_DAY) % MINUTES_PER_DAY
  }

  companion object {
    const val MINUTES_PER_DAY = 24 * 60

    fun of(hourStart: Int, minuteStart: Int, hourEnd: Int, minuteEnd: Int): SessionWindow =
      SessionWindow(
        startMinute = (hourStart.coerceIn(0, 23) * 60) + minuteStart.coerceIn(0, 59),
        endMinute = (hourEnd.coerceIn(0, 23) * 60) + minuteEnd.coerceIn(0, 59),
      )
  }
}

@Immutable
data class SessionRule(
  val session: TradingSession,
  val sessionWindow: SessionWindow,
  val killZoneWindow: SessionWindow,
)

@Immutable
data class TradingSessionsConfig(
  val asia: SessionRule = DEFAULT_ASIA,
  val london: SessionRule = DEFAULT_LONDON,
  val newYork: SessionRule = DEFAULT_NEW_YORK,
) {
  val rules: List<SessionRule>
    get() = listOf(asia, london, newYork)

  fun ruleFor(session: TradingSession): SessionRule = when (session) {
    TradingSession.ASIA -> asia
    TradingSession.LONDON -> london
    TradingSession.NEW_YORK -> newYork
  }

  fun withUpdatedRule(updated: SessionRule): TradingSessionsConfig = when (updated.session) {
    TradingSession.ASIA -> copy(asia = updated)
    TradingSession.LONDON -> copy(london = updated)
    TradingSession.NEW_YORK -> copy(newYork = updated)
  }

  companion object {
    // Asia: 05:00-14:00, kill zone 06:00-10:00 (Asia/Karachi)
    val DEFAULT_ASIA = SessionRule(
      session = TradingSession.ASIA,
      sessionWindow = SessionWindow.of(5, 0, 14, 0),
      killZoneWindow = SessionWindow.of(6, 0, 10, 0),
    )

    // London: 13:00-22:00, kill zone 12:00-15:00 (Asia/Karachi)
    val DEFAULT_LONDON = SessionRule(
      session = TradingSession.LONDON,
      sessionWindow = SessionWindow.of(13, 0, 22, 0),
      killZoneWindow = SessionWindow.of(12, 0, 15, 0),
    )

    // New York: 18:00-03:00 (crosses midnight), kill zone 18:00-21:00 (Asia/Karachi)
    val DEFAULT_NEW_YORK = SessionRule(
      session = TradingSession.NEW_YORK,
      sessionWindow = SessionWindow.of(18, 0, 3, 0),
      killZoneWindow = SessionWindow.of(18, 0, 21, 0),
    )

    val DEFAULT = TradingSessionsConfig()
  }
}

data class SessionClassification(
  val session: TradingSession?,
  val inKillZone: Boolean,
)

@Immutable
data class Trade(
  val id: String = UUID.randomUUID().toString(),
  val updatedAt: Long = System.currentTimeMillis(),
  val isDeleted: Boolean = false,
  val tradeCode: String? = null,
  val tradeDateMillis: Long,
  val timezone: String = KARACHI_ZONE_ID,
  val account: String? = null,
  val instrument: String,
  val broker: String? = null,
  val assetClass: AssetClass? = null,
  val direction: TradeDirection = TradeDirection.LONG,
  val session: TradingSession? = null,
  val inKillZone: Boolean = false,
  val status: TradeStatus = TradeStatus.PLANNED,
  val strategy: String? = null,
  val setup: String? = null,
  val entryPrice: BigDecimal? = null,
  val exitPrice: BigDecimal? = null,
  val stopLoss: BigDecimal? = null,
  val takeProfit: BigDecimal? = null,
  val size: BigDecimal? = null,
  val pointValue: BigDecimal = BigDecimal.ONE,
  val entryTimeMillis: Long? = null,
  val exitTimeMillis: Long? = null,
  val fees: BigDecimal = BigDecimal.ZERO,
  val slippage: BigDecimal? = null,
  val accountSize: BigDecimal? = null,
  val grossPnl: BigDecimal? = null,
  val netPnl: BigDecimal? = null,
  val initialRisk: BigDecimal? = null,
  val plannedRr: BigDecimal? = null,
  val realisedR: BigDecimal? = null,
  val returnPct: BigDecimal? = null,
  val outcome: TradeOutcome? = null,
  val pnlIsManual: Boolean = false,
  val preTradeEmotion: String? = null,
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
  val executionNotes: String? = null,
  val mistakes: List<String> = emptyList(),
  val mistakeImpact: BigDecimal? = null,
  val dailyRiskLimitStatus: String? = null,
  val postTradeEmotion: String? = null,
  val didWell: String? = null,
  val mistakesRootCause: String? = null,
  val lessonsNextAction: String? = null,
)
