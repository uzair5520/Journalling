package com.example

import com.example.model.BookEventData
import com.example.model.BookEventSide
import com.example.model.BookEventType
import com.example.model.BookmapVisualSummaryCalculator
import com.example.model.CvdPointData
import com.example.model.CvdVisualSummaryCalculator
import com.example.model.EntryLocationVsValueArea
import com.example.model.FootprintCandleData
import com.example.model.FootprintVisualSummaryCalculator
import com.example.model.LiquidityLevelData
import com.example.model.LiquiditySide
import com.example.model.LiquiditySummary
import com.example.model.LiquidityVisualSummaryCalculator
import com.example.model.OrderFlowFieldCatalog
import com.example.model.OrderFlowInputValue
import com.example.model.TradeFlowItem
import com.example.model.TradeFlowItemType
import com.example.model.TradeFlowSource
import com.example.model.VolumeProfileVisualSummaryCalculator
import com.example.model.parsePriceLevelList
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

class OrderFlowVisualSummaryTest {

  private fun flowItem(
    id: String,
    type: TradeFlowItemType,
    source: TradeFlowSource = TradeFlowSource.USER,
    isDeleted: Boolean = false,
  ): TradeFlowItem = TradeFlowItem(
    id = id,
    tradeId = "trade-1",
    itemType = type,
    source = source,
    isDeleted = isDeleted,
  )

  @Test
  fun entryLocation_classifiesAboveInsideBelowAndHandlesSwappedOrMissingBounds() {
    val vah = BigDecimal("65000")
    val valPrice = BigDecimal("64000")

    assertEquals(
      EntryLocationVsValueArea.ABOVE_VAH,
      VolumeProfileVisualSummaryCalculator.computeEntryLocation(BigDecimal("65250"), vah, valPrice),
    )
    assertEquals(
      EntryLocationVsValueArea.BELOW_VAL,
      VolumeProfileVisualSummaryCalculator.computeEntryLocation(BigDecimal("63800"), vah, valPrice),
    )
    assertEquals(
      EntryLocationVsValueArea.INSIDE_VALUE_AREA,
      VolumeProfileVisualSummaryCalculator.computeEntryLocation(BigDecimal("64500"), vah, valPrice),
    )
    // Boundaries count as inside value area
    assertEquals(
      EntryLocationVsValueArea.INSIDE_VALUE_AREA,
      VolumeProfileVisualSummaryCalculator.computeEntryLocation(BigDecimal("65000"), vah, valPrice),
    )
    assertEquals(
      EntryLocationVsValueArea.INSIDE_VALUE_AREA,
      VolumeProfileVisualSummaryCalculator.computeEntryLocation(BigDecimal("64000"), vah, valPrice),
    )
    // Swapped VAH/VAL handled defensively
    assertEquals(
      EntryLocationVsValueArea.ABOVE_VAH,
      VolumeProfileVisualSummaryCalculator.computeEntryLocation(BigDecimal("65100"), valPrice, vah),
    )
    // Missing inputs return null
    assertNull(VolumeProfileVisualSummaryCalculator.computeEntryLocation(null, vah, valPrice))
    assertNull(VolumeProfileVisualSummaryCalculator.computeEntryLocation(BigDecimal("64500"), null, valPrice))
    assertNull(VolumeProfileVisualSummaryCalculator.computeEntryLocation(BigDecimal("64500"), vah, null))
  }

  @Test
  fun distanceFromPocR_computesSignedRAndHandlesMissingOrZeroRisk() {
    // Entry 64500, SL 64300 (risk 200), POC 64200 -> (64500 - 64200) / 200 = 1.5R
    assertEquals(
      0,
      BigDecimal("300").compareTo(
        VolumeProfileVisualSummaryCalculator.computeDistanceFromPocPrice(
          entryPrice = BigDecimal("64500"),
          poc = BigDecimal("64200"),
        ),
      ),
    )
    assertEquals(
      0,
      BigDecimal("1.5").compareTo(
        VolumeProfileVisualSummaryCalculator.computeDistanceFromPocR(
          entryPrice = BigDecimal("64500"),
          stopLoss = BigDecimal("64300"),
          poc = BigDecimal("64200"),
        ),
      ),
    )

    // Short entry 64500, SL 64700 (risk 200), POC 64600 -> (64500 - 64600) / 200 = -0.5R
    assertEquals(
      0,
      BigDecimal("-0.5").compareTo(
        VolumeProfileVisualSummaryCalculator.computeDistanceFromPocR(
          entryPrice = BigDecimal("64500"),
          stopLoss = BigDecimal("64700"),
          poc = BigDecimal("64600"),
        ),
      ),
    )

    // Missing stop loss or zero risk -> null
    assertNull(
      VolumeProfileVisualSummaryCalculator.computeDistanceFromPocR(
        entryPrice = BigDecimal("64500"),
        stopLoss = null,
        poc = BigDecimal("64200"),
      ),
    )
    assertNull(
      VolumeProfileVisualSummaryCalculator.computeDistanceFromPocR(
        entryPrice = BigDecimal("64500"),
        stopLoss = BigDecimal("64500"),
        poc = BigDecimal("64200"),
      ),
    )
    assertNull(
      VolumeProfileVisualSummaryCalculator.computeDistanceFromPocR(
        entryPrice = BigDecimal("64500"),
        stopLoss = BigDecimal("64300"),
        poc = null,
      ),
    )
  }

  @Test
  fun parsePriceLevelList_skipsInvalidTokensAndParsesThousandsAndSuffixes() {
    val parsed = parsePriceLevelList("64,200; 64500 invalid 65.1K / foo, 63950.5")
    assertEquals(4, parsed.size)
    assertEquals(0, BigDecimal("64200").compareTo(parsed[0]))
    assertEquals(0, BigDecimal("64500").compareTo(parsed[1]))
    assertEquals(0, BigDecimal("65100").compareTo(parsed[2]))
    assertEquals(0, BigDecimal("63950.5").compareTo(parsed[3]))
    assertEquals(emptyList<BigDecimal>(), parsePriceLevelList("   no numbers here  "))
  }

  @Test
  fun footprintSummary_splitsBuySellBarsAndExcludesAiDrafts() {
    val c1 = flowItem("c1", TradeFlowItemType.FOOTPRINT_CANDLE) to FootprintCandleData(
      label = "10:00",
      volume = BigDecimal("1000"),
      delta = BigDecimal("200"),
      exhaustion = "Top",
    )
    val c2 = flowItem("c2", TradeFlowItemType.FOOTPRINT_CANDLE) to FootprintCandleData(
      label = "10:05",
      volume = BigDecimal("500"),
      delta = BigDecimal("-100"),
      absorption = "Bid",
    )
    val draft = flowItem("c3", TradeFlowItemType.FOOTPRINT_CANDLE, TradeFlowSource.AI_DRAFT) to FootprintCandleData(
      label = "10:10",
      volume = BigDecimal("9999"),
      delta = BigDecimal("9999"),
      exhaustion = "Draft",
    )

    val summary = FootprintVisualSummaryCalculator.compute(
      candles = listOf(c1, c2, draft),
      nakedPocRaw = "64100",
      draftKeyCount = 1,
    )

    assertEquals(2, summary.candleCount)
    assertEquals(2, summary.draftCount) // 1 draft candle + 1 draft key
    assertEquals(0, BigDecimal("1500").compareTo(summary.totalVolume))
    assertEquals(0, BigDecimal("100").compareTo(summary.totalDelta))
    assertEquals(0, BigDecimal("600").compareTo(summary.bars[0].buyVolume)) // (1000+200)/2
    assertEquals(0, BigDecimal("400").compareTo(summary.bars[0].sellVolume)) // (1000-200)/2
    assertEquals(0, BigDecimal("200").compareTo(summary.bars[1].buyVolume)) // (500-100)/2
    assertEquals(0, BigDecimal("300").compareTo(summary.bars[1].sellVolume)) // (500+100)/2
    assertEquals(1, summary.exhaustionCount)
    assertEquals(1, summary.absorptionCount)
    assertEquals("10:00", summary.strongestDeltaLabel)
    assertEquals("10:05", summary.weakestDeltaLabel)
  }

  @Test
  fun cvdLiquidityAndBookmapSummaries_excludeAiDraftsAndKeepMissingAsNull() {
    val cvdValues = mapOf(
      OrderFlowFieldCatalog.KEY_CVD_AT_ENTRY to OrderFlowInputValue(textValue = "100"),
      OrderFlowFieldCatalog.KEY_CVD_AT_EXIT to OrderFlowInputValue(textValue = "250"),
      OrderFlowFieldCatalog.KEY_CVD_DIRECTION to OrderFlowInputValue(textValue = "Rising"),
    )
    val cvdSummary = CvdVisualSummaryCalculator.compute(
      valuesByKey = cvdValues,
      manualPoints = listOf(
        flowItem("cvd1", TradeFlowItemType.CVD_POINT, TradeFlowSource.AI_DRAFT) to CvdPointData(value = BigDecimal("999")),
      ),
      aiDraftKeys = setOf(OrderFlowFieldCatalog.KEY_CVD_AT_EXIT),
    )
    assertEquals(0, BigDecimal("100").compareTo(cvdSummary.cvdAtEntry))
    assertNull(cvdSummary.cvdAtExit) // draft key excluded
    assertNull(cvdSummary.change)
    assertEquals(2, cvdSummary.draftCount)

    val liqSummary = LiquidityVisualSummaryCalculator.compute(
      summary = LiquiditySummary(),
      levels = listOf(
        flowItem("l1", TradeFlowItemType.LIQUIDITY_LEVEL) to LiquidityLevelData(side = LiquiditySide.BUY_SIDE),
        flowItem("l2", TradeFlowItemType.LIQUIDITY_LEVEL, TradeFlowSource.AI_DRAFT) to LiquidityLevelData(side = LiquiditySide.SELL_SIDE),
      ),
      snapshotDraftCount = 1,
    )
    assertEquals(1, liqSummary.buySideCount)
    assertEquals(0, liqSummary.sellSideCount)
    assertEquals(2, liqSummary.draftCount)

    val bmSummary = BookmapVisualSummaryCalculator.compute(
      restingWalls = listOf(
        flowItem("w1", TradeFlowItemType.LIQUIDITY_LEVEL) to LiquidityLevelData(wallSide = "BID"),
        flowItem("w2", TradeFlowItemType.LIQUIDITY_LEVEL, TradeFlowSource.AI_DRAFT) to LiquidityLevelData(wallSide = "ASK"),
      ),
      bookEvents = listOf(
        flowItem("e1", TradeFlowItemType.BOOK_EVENT) to BookEventData(eventType = BookEventType.WALL_HIT, side = BookEventSide.BUY),
      ),
      snapshotDraftCount = 1,
    )
    assertEquals(1, bmSummary.wallCount)
    assertEquals(1, bmSummary.bidWallCount)
    assertEquals(0, bmSummary.askWallCount)
    assertEquals(1, bmSummary.eventCount)
    assertEquals(2, bmSummary.draftCount)
  }
}
