package com.example

import com.example.model.ObservationKind
import com.example.model.ObservationSection
import com.example.model.ObservationSource
import com.example.model.OrderFlowFieldCatalog
import com.example.model.SessionFilterOption
import com.example.model.Trade
import com.example.model.TradeDirection
import com.example.model.TradeObservation
import com.example.model.TradeSessionClassifier
import com.example.model.TradeStatsCalculator
import com.example.model.TradeStatsFilterState
import com.example.model.TradeStatsPeriod
import com.example.model.TradeStatus
import com.example.model.TradingSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.Instant

class TradeStatsCalculatorTest {

  private fun pkt(year: Int, month: Int, day: Int, hour: Int, minute: Int = 0): Long =
    TradeSessionClassifier.fromKarachiParts(year, month, day, hour, minute)

  private fun baseTrade(
    id: String,
    netPnl: String?,
    realisedR: String? = null,
    status: TradeStatus = TradeStatus.CLOSED,
    isDeleted: Boolean = false,
    instrument: String = "BTCUSDT",
    direction: TradeDirection = TradeDirection.LONG,
    session: TradingSession? = TradingSession.ASIA,
    inKillZone: Boolean = false,
    strategy: String? = null,
    setup: String? = null,
    tradeDateMillis: Long = pkt(2026, 3, 9, 0, 0),
    entryTimeMillis: Long? = null,
    exitTimeMillis: Long? = null,
    confidence: Int? = null,
    patience: Int? = null,
    focus: Int? = null,
    stress: Int? = null,
    setupQuality: Int? = null,
    orderFlowConfidence: Int? = null,
    executionQuality: Int? = null,
    discipline: Int? = null,
    ruleViolation: Boolean = false,
    fomo: Boolean = false,
    revengeTrading: Boolean = false,
    overtrading: Boolean = false,
    mistakes: List<String> = emptyList(),
    mistakeImpact: String? = null,
  ): Trade = Trade(
    id = id,
    updatedAt = tradeDateMillis,
    isDeleted = isDeleted,
    tradeDateMillis = tradeDateMillis,
    instrument = instrument,
    direction = direction,
    session = session,
    inKillZone = inKillZone,
    status = status,
    strategy = strategy,
    setup = setup,
    entryTimeMillis = entryTimeMillis,
    exitTimeMillis = exitTimeMillis,
    netPnl = netPnl?.let { BigDecimal(it) },
    realisedR = realisedR?.let { BigDecimal(it) },
    confidence = confidence,
    patience = patience,
    focus = focus,
    stress = stress,
    setupQuality = setupQuality,
    orderFlowConfidence = orderFlowConfidence,
    executionQuality = executionQuality,
    discipline = discipline,
    ruleViolation = ruleViolation,
    fomo = fomo,
    revengeTrading = revengeTrading,
    overtrading = overtrading,
    mistakes = mistakes,
    mistakeImpact = mistakeImpact?.let { BigDecimal(it) },
  )

  private fun boolObs(
    tradeId: String,
    section: ObservationSection,
    key: String,
    value: Boolean,
    isDeleted: Boolean = false,
  ): TradeObservation = TradeObservation(
    tradeId = tradeId,
    section = section,
    fieldKey = key,
    kind = section.defaultKind,
    valueBool = value,
    source = ObservationSource.USER,
    isDeleted = isDeleted,
  )

  private fun choiceObs(
    tradeId: String,
    key: String,
    value: String,
  ): TradeObservation = TradeObservation(
    tradeId = tradeId,
    section = ObservationSection.INTERPRETATION,
    fieldKey = key,
    kind = ObservationKind.INTERPRETATION,
    valueText = value,
    source = ObservationSource.USER,
  )

  private fun buildTwelveTradeFixture(): Pair<List<Trade>, List<TradeObservation>> {
    val trades = listOf(
      // T1: +300 Win (Mon 09:30 PKT, 90m hold)
      baseTrade(
        id = "t1",
        netPnl = "300",
        realisedR = "3.0",
        instrument = "BTCUSDT",
        direction = TradeDirection.LONG,
        session = TradingSession.ASIA,
        inKillZone = true,
        strategy = "OB Reversal",
        setup = "Sweep",
        entryTimeMillis = pkt(2026, 3, 9, 8, 0),
        exitTimeMillis = pkt(2026, 3, 9, 9, 30),
        confidence = 8,
        patience = 9,
        focus = 8,
        stress = 3,
        setupQuality = 8,
        orderFlowConfidence = 8,
        executionQuality = 8,
        discipline = 8,
      ),
      // T2: -100 Loss (Mon 14:30 PKT, 30m hold)
      baseTrade(
        id = "t2",
        netPnl = "-100",
        realisedR = "-1.0",
        instrument = "BTCUSDT",
        direction = TradeDirection.SHORT,
        session = TradingSession.LONDON,
        inKillZone = true,
        strategy = "OB Reversal",
        setup = "FVG",
        entryTimeMillis = pkt(2026, 3, 9, 14, 0),
        exitTimeMillis = pkt(2026, 3, 9, 14, 30),
        confidence = 5,
        patience = 4,
        focus = 5,
        stress = 8,
        setupQuality = 5,
        orderFlowConfidence = 4,
        executionQuality = 5,
        discipline = 4,
        fomo = true,
        mistakes = listOf("Early entry"),
        mistakeImpact = "-100",
      ),
      // T3: +200 Win (Tue 23:00 PKT, 120m hold)
      baseTrade(
        id = "t3",
        netPnl = "200",
        realisedR = "2.0",
        instrument = "ETHUSDT",
        direction = TradeDirection.LONG,
        session = TradingSession.NEW_YORK,
        inKillZone = false,
        strategy = "Trend",
        setup = "Breakout",
        entryTimeMillis = pkt(2026, 3, 10, 21, 0),
        exitTimeMillis = pkt(2026, 3, 10, 23, 0),
        confidence = 9,
        patience = 8,
        focus = 9,
        stress = 2,
        setupQuality = 9,
        orderFlowConfidence = 9,
        executionQuality = 8,
        discipline = 9,
      ),
      // T4: -150 Loss (Wed 20:00 PKT, missing entry time -> hold time null)
      baseTrade(
        id = "t4",
        netPnl = "-150",
        realisedR = "-1.5",
        instrument = "ETHUSDT",
        direction = TradeDirection.SHORT,
        session = TradingSession.NEW_YORK,
        inKillZone = true,
        strategy = "Trend",
        setup = "FVG",
        entryTimeMillis = null,
        exitTimeMillis = pkt(2026, 3, 11, 20, 0),
        ruleViolation = true,
        revengeTrading = true,
        mistakes = listOf("Early entry", "Against plan"),
        mistakeImpact = "-150",
      ),
      // T5: -50 Loss (Thu 10:00 PKT via entry fallback, missing R)
      baseTrade(
        id = "t5",
        netPnl = "-50",
        realisedR = null,
        instrument = "BTCUSDT",
        direction = TradeDirection.LONG,
        session = TradingSession.ASIA,
        inKillZone = false,
        strategy = "OB Reversal",
        setup = null,
        entryTimeMillis = pkt(2026, 3, 12, 10, 0),
        exitTimeMillis = null,
        overtrading = true,
        mistakes = listOf("Overtrading"),
        mistakeImpact = null,
      ),
      // T6: 0 Breakeven (Fri 00:00 PKT via tradeDate fallback)
      baseTrade(
        id = "t6",
        netPnl = "0",
        realisedR = "0.0",
        instrument = "SOLUSDT",
        direction = TradeDirection.LONG,
        session = TradingSession.LONDON,
        inKillZone = false,
        strategy = null,
        setup = null,
        tradeDateMillis = pkt(2026, 3, 13, 0, 0),
      ),
      // T7: +400 Win (Fri 14:15 PKT)
      baseTrade(
        id = "t7",
        netPnl = "400",
        realisedR = "4.0",
        instrument = "BTCUSDT",
        direction = TradeDirection.LONG,
        session = TradingSession.LONDON,
        inKillZone = true,
        exitTimeMillis = pkt(2026, 3, 13, 14, 15),
      ),
      // T8: +100 Win (Sat 22:00 PKT)
      baseTrade(
        id = "t8",
        netPnl = "100",
        realisedR = "1.0",
        instrument = "SOLUSDT",
        direction = TradeDirection.SHORT,
        session = TradingSession.NEW_YORK,
        inKillZone = false,
        exitTimeMillis = pkt(2026, 3, 14, 22, 0),
      ),
      // T9: -100 Loss (Sun 07:30 PKT)
      baseTrade(
        id = "t9",
        netPnl = "-100",
        realisedR = "-1.0",
        instrument = "BTCUSDT",
        direction = TradeDirection.SHORT,
        session = TradingSession.ASIA,
        inKillZone = true,
        exitTimeMillis = pkt(2026, 3, 15, 7, 30),
      ),
      // T10: -100 Loss (Mon 04:00 PKT, off-session)
      baseTrade(
        id = "t10",
        netPnl = "-100",
        realisedR = "-1.0",
        instrument = "ETHUSDT",
        direction = TradeDirection.LONG,
        session = null,
        inKillZone = false,
        exitTimeMillis = pkt(2026, 3, 16, 4, 0),
      ),
      // T11: -100 Loss (Mon 16:00 PKT)
      baseTrade(
        id = "t11",
        netPnl = "-100",
        realisedR = "-1.0",
        instrument = "ETHUSDT",
        direction = TradeDirection.SHORT,
        session = TradingSession.LONDON,
        inKillZone = false,
        exitTimeMillis = pkt(2026, 3, 16, 16, 0),
      ),
      // T12: +200 Win (Tue 11:00 PKT)
      baseTrade(
        id = "t12",
        netPnl = "200",
        realisedR = "2.0",
        instrument = "BTCUSDT",
        direction = TradeDirection.LONG,
        session = TradingSession.ASIA,
        inKillZone = true,
        exitTimeMillis = pkt(2026, 3, 17, 11, 0),
      ),
      // Excluded: soft-deleted closed trade
      baseTrade(
        id = "deleted_trade",
        netPnl = "9999",
        realisedR = "50",
        isDeleted = true,
        exitTimeMillis = pkt(2026, 3, 17, 12, 0),
      ),
      // Excluded: non-closed trade
      baseTrade(
        id = "open_trade",
        netPnl = "500",
        realisedR = "5",
        status = TradeStatus.OPEN,
        exitTimeMillis = pkt(2026, 3, 17, 12, 5),
      ),
      // Excluded: closed trade with null netPnl
      baseTrade(
        id = "null_pnl_trade",
        netPnl = null,
        realisedR = "2",
        status = TradeStatus.CLOSED,
        exitTimeMillis = pkt(2026, 3, 17, 12, 10),
      ),
    )

    val observations = listOf(
      boolObs("t1", ObservationSection.CVD, OrderFlowFieldCatalog.KEY_CVD_ABSORPTION_SEEN, true),
      boolObs("t1", ObservationSection.CVD, OrderFlowFieldCatalog.KEY_CVD_DELTA_CONFIRMATION, true),
      choiceObs("t1", "interp_order_flow_bias", "Bullish"),
      choiceObs("t1", "interp_signal_status", "Confirmed"),
      boolObs("t1", ObservationSection.INTERPRETATION, "interp_conflicting_signals", false),

      boolObs("t2", ObservationSection.CVD, OrderFlowFieldCatalog.KEY_CVD_ABSORPTION_SEEN, false),
      choiceObs("t2", "interp_order_flow_bias", "Bearish"),
      choiceObs("t2", "interp_signal_status", "Unconfirmed"),
      boolObs("t2", ObservationSection.INTERPRETATION, "interp_conflicting_signals", true),

      boolObs("t3", ObservationSection.FOOTPRINT, "footprint_stacked_imbalance", true),
      boolObs("t3", ObservationSection.LIQUIDITY, "liquidity_sweep", true),

      boolObs("t4", ObservationSection.CVD, OrderFlowFieldCatalog.KEY_CVD_PRICE_CVD_DIVERGENCE, true),

      boolObs("t7", ObservationSection.CVD, OrderFlowFieldCatalog.KEY_CVD_ABSORPTION_SEEN, true),
      boolObs("t7", ObservationSection.CVD, OrderFlowFieldCatalog.KEY_CVD_PRICE_CVD_DIVERGENCE, false),
      boolObs("t7", ObservationSection.FOOTPRINT, "footprint_stacked_imbalance", true),
      boolObs("t7", ObservationSection.LIQUIDITY, "liquidity_sweep", true),

      // Child of soft-deleted trade (must be ignored)
      boolObs("deleted_trade", ObservationSection.CVD, OrderFlowFieldCatalog.KEY_CVD_ABSORPTION_SEEN, true),
      // Soft-deleted observation on active trade (must be ignored)
      boolObs("t12", ObservationSection.CVD, OrderFlowFieldCatalog.KEY_CVD_ABSORPTION_SEEN, false, isDeleted = true),
    )

    return trades to observations
  }

  @Test
  fun twelveTradeFixture_computesHeadlineMetricsDrawdownStreaksAndExclusionsAccurately() {
    val (trades, observations) = buildTwelveTradeFixture()
    val snapshot = TradeStatsCalculator.compute(
      allTrades = trades,
      allObservations = observations,
      filterState = TradeStatsFilterState(),
    )

    assertEquals(12, snapshot.totalEligibleClosedTrades)
    assertEquals(12, snapshot.filteredClosedTrades)

    val h = snapshot.headline
    assertFalse(h.isLowSample)
    assertEquals(12, h.closedTrades)
    assertEquals(5, h.wins)
    assertEquals(6, h.losses)
    assertEquals(1, h.breakevens)
    assertEquals(BigDecimal("41.7"), h.winRatePct)
    assertEquals(0, BigDecimal("600").compareTo(h.netPnl))
    assertEquals(0, BigDecimal("1200").compareTo(h.grossProfit))
    assertEquals(5, h.grossProfitCount)
    assertEquals(0, BigDecimal("-600").compareTo(h.grossLoss))
    assertEquals(6, h.grossLossCount)
    assertEquals(0, BigDecimal("2.00").compareTo(h.profitFactor))
    assertEquals(0, BigDecimal("50.00").compareTo(h.expectancy))
    // 11 trades have R (t5 missing): sum = 6.5, avg = 0.59
    assertEquals(11, h.realisedRCount)
    assertEquals(0, BigDecimal("0.59").compareTo(h.averageRealisedR))
    assertEquals(0, BigDecimal("240.00").compareTo(h.averageWin))
    assertEquals(0, BigDecimal("-100.00").compareTo(h.averageLoss))
    assertEquals(0, BigDecimal("400").compareTo(h.largestWin))
    assertEquals(0, BigDecimal("-150").compareTo(h.largestLoss))
    assertEquals(2, h.maxConsecutiveWins)
    assertEquals(3, h.maxConsecutiveLosses)
    // Peak 700 (after t8) -> trough 400 (after t11) = 300 drawdown
    assertEquals(0, BigDecimal("300").compareTo(h.maxDrawdown))
    // Hold times set on t1 (90m), t2 (30m), t3 (120m) -> avg = 80m = 4,800,000ms
    assertEquals(3, h.holdingTimeCount)
    assertEquals(4_800_000L, h.averageHoldingTimeMillis)
  }

  @Test
  fun profitFactor_isNullWhenZeroLosses() {
    val trades = listOf(
      baseTrade(id = "w1", netPnl = "150", realisedR = "1.5"),
      baseTrade(id = "be1", netPnl = "0", realisedR = "0"),
    )
    val snapshot = TradeStatsCalculator.compute(trades, emptyList())
    assertNull(snapshot.headline.profitFactor)
    assertEquals("-", TradeStatsCalculator.formatProfitFactor(snapshot.headline.profitFactor))
    assertTrue(snapshot.headline.isLowSample)
  }

  @Test
  fun breakdowns_orderFlow_andPsychology_excludeMissingValuesAndFlagLowSample() {
    val (trades, observations) = buildTwelveTradeFixture()
    val snapshot = TradeStatsCalculator.compute(trades, observations)

    // Daily bars grouped by Karachi day: Mar 9 has t1 (+300) + t2 (-100) = +200
    val mar9 = snapshot.dailyPnlBars.first { it.dateKey == "2026-03-09" }
    assertEquals(2, mar9.tradeCount)
    assertEquals(0, BigDecimal("200").compareTo(mar9.netPnl))

    // Mar 16 has t10 (-100) + t11 (-100) = -200
    val mar16 = snapshot.dailyPnlBars.first { it.dateKey == "2026-03-16" }
    assertEquals(2, mar16.tradeCount)
    assertEquals(0, BigDecimal("-200").compareTo(mar16.netPnl))

    // Kill zone breakdown
    val inKz = snapshot.byKillZone.first { it.key == "in_kill_zone" }
    val outKz = snapshot.byKillZone.first { it.key == "outside_kill_zone" }
    assertEquals(6, inKz.tradeCount)
    assertTrue(inKz.isLowSample)
    assertEquals(6, outKz.tradeCount)
    assertTrue(outKz.isLowSample)

    // Order flow: absorption only documented on t1 (true), t2 (false), t7 (true); t12 obs is deleted & deleted_trade ignored
    val absorption = snapshot.orderFlowWithVsWithout.first { it.key == "of_absorption" }
    assertEquals(3, absorption.documentedCount)
    val withAbsorption = absorption.rows.first { it.key.endsWith("_with") }
    val withoutAbsorption = absorption.rows.first { it.key.endsWith("_without") }
    assertEquals(2, withAbsorption.tradeCount)
    assertEquals(0, BigDecimal("700").compareTo(withAbsorption.netPnl))
    assertEquals(1, withoutAbsorption.tradeCount)
    assertEquals(0, BigDecimal("-100").compareTo(withoutAbsorption.netPnl))

    // Interpretation bias: Bullish (t1), Bearish (t2), Neutral (0 trades -> null netPnl)
    val biasGroup = snapshot.orderFlowInterpretation.first { it.key == "interp_order_flow_bias" }
    assertEquals(2, biasGroup.documentedCount)
    val neutralRow = biasGroup.rows.first { it.key == "bias_neutral" }
    assertEquals(0, neutralRow.tradeCount)
    assertNull(neutralRow.netPnl)
    assertNull(neutralRow.winRatePct)

    // Psychology ratings: confidence set on t1 (8), t3 (9) wins => avg 8.5 (count 2), and t2 (5) loss => avg 5.0 (count 1)
    val confRow = snapshot.psychology.ratingRows.first { it.key == "confidence" }
    assertEquals(2, confRow.winCount)
    assertEquals(0, BigDecimal("8.5").compareTo(confRow.winAverage))
    assertEquals(1, confRow.lossCount)
    assertEquals(0, BigDecimal("5.0").compareTo(confRow.lossAverage))

    // Scorecard (/ 40): t1=32, t3=35 -> avg 33.5; t2=18 -> avg 18.0
    assertEquals(2, snapshot.psychology.scorecardRow.winCount)
    assertEquals(0, BigDecimal("33.5").compareTo(snapshot.psychology.scorecardRow.winAverage))
    assertEquals(1, snapshot.psychology.scorecardRow.lossCount)
    assertEquals(0, BigDecimal("18.0").compareTo(snapshot.psychology.scorecardRow.lossAverage))

    // Mistakes & impact: Early entry on t2 (-100) and t4 (-150) => 2 trades, impact -250
    val earlyEntry = snapshot.psychology.mistakeRows.first { it.name == "Early entry" }
    assertEquals(2, earlyEntry.tradeCount)
    assertEquals(2, earlyEntry.impactTradeCount)
    assertEquals(0, BigDecimal("-250").compareTo(earlyEntry.totalImpact))
    assertEquals(0, BigDecimal("-250").compareTo(snapshot.psychology.totalMistakeImpact))
    assertEquals(2, snapshot.psychology.mistakeImpactCount)
  }

  @Test
  fun karachiMidnightBoundary_andFilters_workCorrectly() {
    // 2026-03-09T20:00:00Z is 2026-03-10 01:00:00 Asia/Karachi (Tuesday, hour 1)
    val lateUtcMillis = Instant.parse("2026-03-09T20:00:00Z").toEpochMilli()
    val trade = baseTrade(
      id = "midnight_pkt",
      netPnl = "120",
      realisedR = "1.2",
      instrument = "BTCUSDT",
      session = null,
      strategy = "Scalp",
      setup = "Reclaim",
      exitTimeMillis = lateUtcMillis,
    )

    val allStats = TradeStatsCalculator.compute(listOf(trade), emptyList())
    assertEquals("2026-03-10", allStats.dailyPnlBars.single().dateKey)
    assertEquals("dow_2", allStats.byDayOfWeek.single().key)
    assertEquals("01:00 PKT", allStats.byHourOfDay.single().rawLabel)
    assertEquals("OFF_SESSION", allStats.bySession.single().key)

    // Filter by Session = OFF_SESSION and Period = THIS_WEEK around 2026-03-11 PKT
    val filtered = TradeStatsCalculator.compute(
      allTrades = listOf(trade),
      allObservations = emptyList(),
      filterState = TradeStatsFilterState(
        period = TradeStatsPeriod.THIS_WEEK,
        session = SessionFilterOption.OFF_SESSION,
        strategy = "scalp",
        setup = "reclaim",
      ),
      nowMillis = pkt(2026, 3, 11, 12, 0),
    )
    assertEquals(1, filtered.filteredClosedTrades)

    // Filter out with THIS_MONTH in April
    val filteredEmpty = TradeStatsCalculator.compute(
      allTrades = listOf(trade),
      allObservations = emptyList(),
      filterState = TradeStatsFilterState(period = TradeStatsPeriod.THIS_MONTH),
      nowMillis = pkt(2026, 4, 2, 12, 0),
    )
    assertEquals(1, filteredEmpty.totalEligibleClosedTrades)
    assertEquals(0, filteredEmpty.filteredClosedTrades)
  }
}
