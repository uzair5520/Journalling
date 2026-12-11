package com.example

import com.example.model.SessionClassification
import com.example.model.SessionRule
import com.example.model.SessionWindow
import com.example.model.TradeCalculationInput
import com.example.model.TradeCalculator
import com.example.model.TradeDirection
import com.example.model.TradeOutcome
import com.example.model.TradeSessionClassifier
import com.example.model.TradingSession
import com.example.model.TradingSessionsConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.ZonedDateTime
import java.time.ZoneId
import java.util.Locale
import java.util.TimeZone

class TradeLogicTest {

  private fun pktMinute(hour: Int, minute: Int): Int = hour * 60 + minute

  private fun assertDecimalEquals(expected: String, actual: BigDecimal?) {
    assertTrue("Expected $expected but was null", actual != null)
    assertEquals(
      "Expected $expected but was ${actual!!.toPlainString()}",
      0,
      BigDecimal(expected).compareTo(actual),
    )
  }

  @Test
  fun defaultSessions_boundariesAndKillZones() {
    val cases = listOf(
      pktMinute(4, 59) to SessionClassification(null, false),
      pktMinute(5, 0) to SessionClassification(TradingSession.ASIA, false),
      pktMinute(5, 59) to SessionClassification(TradingSession.ASIA, false),
      pktMinute(6, 0) to SessionClassification(TradingSession.ASIA, true),
      pktMinute(9, 59) to SessionClassification(TradingSession.ASIA, true),
      pktMinute(10, 0) to SessionClassification(TradingSession.ASIA, false),
      pktMinute(11, 59) to SessionClassification(TradingSession.ASIA, false),
      // London kill zone (12:00-15:00) beats Asia regular session (05:00-14:00)
      pktMinute(12, 0) to SessionClassification(TradingSession.LONDON, true),
      pktMinute(13, 30) to SessionClassification(TradingSession.LONDON, true),
      pktMinute(14, 59) to SessionClassification(TradingSession.LONDON, true),
      pktMinute(15, 0) to SessionClassification(TradingSession.LONDON, false),
      pktMinute(17, 59) to SessionClassification(TradingSession.LONDON, false),
      // New York kill zone (18:00-21:00)
      pktMinute(18, 0) to SessionClassification(TradingSession.NEW_YORK, true),
      pktMinute(20, 59) to SessionClassification(TradingSession.NEW_YORK, true),
      // New York (18:00-03:00) beats London (13:00-22:00) on regular overlap (latest start wins)
      pktMinute(21, 0) to SessionClassification(TradingSession.NEW_YORK, false),
      pktMinute(21, 59) to SessionClassification(TradingSession.NEW_YORK, false),
      // Midnight wrap for New York (18:00-03:00)
      pktMinute(23, 59) to SessionClassification(TradingSession.NEW_YORK, false),
      pktMinute(0, 0) to SessionClassification(TradingSession.NEW_YORK, false),
      pktMinute(2, 59) to SessionClassification(TradingSession.NEW_YORK, false),
      pktMinute(3, 0) to SessionClassification(null, false),
    )

    for ((minute, expected) in cases) {
      assertEquals(
        "Mismatch at ${TradeSessionClassifier.formatMinuteOfDay(minute)} PKT",
        expected,
        TradeSessionClassifier.classifyMinuteOfDay(minute, TradingSessionsConfig.DEFAULT),
      )
    }
  }

  @Test
  fun nullEntryTime_returnsOffSession() {
    assertEquals(
      SessionClassification(null, false),
      TradeSessionClassifier.classifyEpochMillis(null),
    )
  }

  @Test
  fun overlappingKillZones_earliestStartWins_includingMidnightWrap() {
    val daytimeOverlap = TradingSessionsConfig.DEFAULT.copy(
      asia = SessionRule(
        session = TradingSession.ASIA,
        sessionWindow = SessionWindow.of(5, 0, 14, 0),
        killZoneWindow = SessionWindow.of(8, 0, 13, 0),
      ),
      london = SessionRule(
        session = TradingSession.LONDON,
        sessionWindow = SessionWindow.of(10, 0, 22, 0),
        killZoneWindow = SessionWindow.of(11, 0, 15, 0),
      ),
    )
    assertEquals(
      SessionClassification(TradingSession.ASIA, true),
      TradeSessionClassifier.classifyMinuteOfDay(pktMinute(12, 0), daytimeOverlap),
    )

    val midnightOverlap = TradingSessionsConfig.DEFAULT.copy(
      newYork = SessionRule(
        session = TradingSession.NEW_YORK,
        sessionWindow = SessionWindow.of(18, 0, 3, 0),
        killZoneWindow = SessionWindow.of(23, 0, 2, 0),
      ),
      asia = SessionRule(
        session = TradingSession.ASIA,
        sessionWindow = SessionWindow.of(0, 0, 9, 0),
        killZoneWindow = SessionWindow.of(0, 0, 3, 0),
      ),
    )
    assertEquals(
      SessionClassification(TradingSession.NEW_YORK, true),
      TradeSessionClassifier.classifyMinuteOfDay(pktMinute(0, 30), midnightOverlap),
    )
  }

  @Test
  fun overlappingRegularSessions_latestStartWins_includingMidnightWrap() {
    val customConfig = TradingSessionsConfig.DEFAULT.copy(
      asia = SessionRule(
        session = TradingSession.ASIA,
        sessionWindow = SessionWindow.of(5, 0, 16, 0),
        killZoneWindow = SessionWindow.of(6, 0, 7, 0),
      ),
      london = SessionRule(
        session = TradingSession.LONDON,
        sessionWindow = SessionWindow.of(13, 0, 22, 0),
        killZoneWindow = SessionWindow.of(14, 0, 15, 0),
      ),
    )
    assertEquals(
      SessionClassification(TradingSession.LONDON, false),
      TradeSessionClassifier.classifyMinuteOfDay(pktMinute(13, 30), customConfig),
    )

    val midnightConfig = TradingSessionsConfig.DEFAULT.copy(
      newYork = SessionRule(
        session = TradingSession.NEW_YORK,
        sessionWindow = SessionWindow.of(18, 0, 3, 0),
        killZoneWindow = SessionWindow.of(18, 0, 19, 0),
      ),
      asia = SessionRule(
        session = TradingSession.ASIA,
        sessionWindow = SessionWindow.of(0, 0, 9, 0),
        killZoneWindow = SessionWindow.of(4, 0, 5, 0),
      ),
    )
    assertEquals(
      SessionClassification(TradingSession.ASIA, false),
      TradeSessionClassifier.classifyMinuteOfDay(pktMinute(1, 0), midnightConfig),
    )
  }

  @Test
  fun classifyEpochMillis_alwaysUsesAsiaKarachiRegardlessOfDeviceTimezone() {
    val originalTz = TimeZone.getDefault()
    try {
      // 2026-06-15 19:15 Asia/Karachi (UTC+5) == 14:15 UTC == 10:15 America/New_York
      val instantMillis = ZonedDateTime.of(
        2026, 6, 15, 19, 15, 0, 0, ZoneId.of("Asia/Karachi"),
      ).toInstant().toEpochMilli()

      for (zoneId in listOf("UTC", "America/New_York", "Asia/Tokyo", "Pacific/Auckland")) {
        TimeZone.setDefault(TimeZone.getTimeZone(zoneId))
        val result = TradeSessionClassifier.classifyEpochMillis(instantMillis)
        assertEquals("Failed when device TZ=$zoneId", TradingSession.NEW_YORK, result.session)
        assertTrue("Expected kill zone when device TZ=$zoneId", result.inKillZone)
        assertEquals("TRD-20260615-1915", TradeSessionClassifier.generateTradeCode(instantMillis))
      }
    } finally {
      TimeZone.setDefault(originalTz)
    }
  }

  @Test
  fun calculator_longTradeExactBigDecimalMath() {
    val entryTime = 1_700_000_000_000L
    val exitTime = entryTime + (95L * 60_000L) // 1h 35m
    val metrics = TradeCalculator.compute(
      TradeCalculationInput(
        direction = TradeDirection.LONG,
        entryPrice = BigDecimal("2000.10"),
        exitPrice = BigDecimal("2010.35"),
        stopLoss = BigDecimal("1995.10"),
        takeProfit = BigDecimal("2015.10"),
        size = BigDecimal("2"),
        pointValue = BigDecimal("10"),
        fees = BigDecimal("5.00"),
        accountSize = BigDecimal("10000"),
        entryTimeMillis = entryTime,
        exitTimeMillis = exitTime,
        pnlIsManual = false,
        manualGrossPnl = null,
      ),
    )

    assertEquals(95L * 60_000L, metrics.durationMillis)
    assertEquals("1h 35m", TradeCalculator.formatDuration(metrics.durationMillis))
    assertDecimalEquals("100", metrics.initialRisk) // |2000.10 - 1995.10| * 2 * 10
    assertDecimalEquals("3", metrics.plannedRr) // (2015.10 - 2000.10) / 5.00
    assertDecimalEquals("205", metrics.grossPnl) // (2010.35 - 2000.10) * 2 * 10
    assertDecimalEquals("200", metrics.netPnl) // 205 - 5
    assertDecimalEquals("2", metrics.realisedR) // 200 / 100
    assertDecimalEquals("2", metrics.returnPct) // (200 / 10000) * 100
    assertEquals(TradeOutcome.WIN, metrics.outcome)
  }

  @Test
  fun calculator_shortTradeFlipsSignAndHandlesLossAndBreakeven() {
    val shortWin = TradeCalculator.compute(
      TradeCalculationInput(
        direction = TradeDirection.SHORT,
        entryPrice = BigDecimal("100.5"),
        exitPrice = BigDecimal("95.5"),
        stopLoss = BigDecimal("103.0"),
        takeProfit = BigDecimal("93.0"),
        size = BigDecimal("4"),
        pointValue = BigDecimal("1"),
        fees = BigDecimal("2"),
        accountSize = BigDecimal("1000"),
        entryTimeMillis = null,
        exitTimeMillis = null,
        pnlIsManual = false,
        manualGrossPnl = null,
      ),
    )
    assertDecimalEquals("10", shortWin.initialRisk)
    assertDecimalEquals("3", shortWin.plannedRr)
    assertDecimalEquals("20", shortWin.grossPnl)
    assertDecimalEquals("18", shortWin.netPnl)
    assertDecimalEquals("1.8", shortWin.realisedR)
    assertDecimalEquals("1.8", shortWin.returnPct)
    assertEquals(TradeOutcome.WIN, shortWin.outcome)

    val shortBreakevenAfterFees = TradeCalculator.compute(
      TradeCalculationInput(
        direction = TradeDirection.SHORT,
        entryPrice = BigDecimal("100"),
        exitPrice = BigDecimal("99"),
        stopLoss = BigDecimal("101"),
        takeProfit = null,
        size = BigDecimal("2"),
        pointValue = BigDecimal("1"),
        fees = BigDecimal("2"),
        accountSize = null,
        entryTimeMillis = null,
        exitTimeMillis = null,
        pnlIsManual = false,
        manualGrossPnl = null,
      ),
    )
    assertDecimalEquals("2", shortBreakevenAfterFees.grossPnl)
    assertDecimalEquals("0", shortBreakevenAfterFees.netPnl)
    assertEquals(TradeOutcome.BREAKEVEN, shortBreakevenAfterFees.outcome)
    assertNull(shortBreakevenAfterFees.returnPct)
    assertNull(shortBreakevenAfterFees.plannedRr)
  }

  @Test
  fun calculator_manualGrossPnlOverridesPriceFormula() {
    val metrics = TradeCalculator.compute(
      TradeCalculationInput(
        direction = TradeDirection.LONG,
        entryPrice = BigDecimal("100"),
        exitPrice = BigDecimal("150"),
        stopLoss = BigDecimal("90"),
        takeProfit = null,
        size = BigDecimal("1"),
        pointValue = BigDecimal("1"),
        fees = BigDecimal("3.50"),
        accountSize = BigDecimal("500"),
        entryTimeMillis = null,
        exitTimeMillis = null,
        pnlIsManual = true,
        manualGrossPnl = BigDecimal("-16.50"),
      ),
    )
    assertDecimalEquals("-16.50", metrics.grossPnl)
    assertDecimalEquals("-20", metrics.netPnl)
    assertDecimalEquals("-2", metrics.realisedR)
    assertDecimalEquals("-4", metrics.returnPct)
    assertEquals(TradeOutcome.LOSS, metrics.outcome)
  }

  @Test
  fun calculator_missingOrZeroDivisorsReturnNullAndFormatAsDash() {
    val originalLocale = Locale.getDefault()
    try {
      Locale.setDefault(Locale.US)
      val metrics = TradeCalculator.compute(
        TradeCalculationInput(
          direction = TradeDirection.LONG,
          entryPrice = BigDecimal("100"),
          exitPrice = null,
          stopLoss = BigDecimal("100"), // zero distance
          takeProfit = BigDecimal("110"),
          size = BigDecimal("1"),
          pointValue = BigDecimal("1"),
          fees = BigDecimal.ZERO,
          accountSize = BigDecimal.ZERO,
          entryTimeMillis = 2_000L,
          exitTimeMillis = 1_000L, // exit before entry
          pnlIsManual = false,
          manualGrossPnl = null,
        ),
      )

      assertNull(metrics.durationMillis)
      assertDecimalEquals("0", metrics.initialRisk)
      assertNull(metrics.plannedRr)
      assertNull(metrics.grossPnl)
      assertNull(metrics.netPnl)
      assertNull(metrics.realisedR)
      assertNull(metrics.returnPct)
      assertNull(metrics.outcome)

      assertEquals("-", TradeCalculator.formatAmount(metrics.grossPnl, signed = true))
      assertEquals("-", TradeCalculator.formatR(metrics.realisedR, signed = true))
      assertEquals("-", TradeCalculator.formatPercent(metrics.returnPct))
      assertEquals("-", TradeCalculator.formatDuration(metrics.durationMillis))
      assertFalse(TradeCalculator.parseDecimal(".") != null)
    } finally {
      Locale.setDefault(originalLocale)
    }
  }
}
