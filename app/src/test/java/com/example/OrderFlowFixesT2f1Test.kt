package com.example

import com.example.data.remote.LiquidityAutofillResponseDto
import com.example.data.remote.buildLiquidityAutofillMoshi
import com.example.model.InstrumentNormalizer
import com.example.model.LiquidityAutofillMapper
import com.example.model.LiquidityLadderRangeCalculator
import com.example.model.LiquidityLevelCodec
import com.example.model.LiquidityLevelData
import com.example.model.LiquidityLevelType
import com.example.model.LiquiditySide
import com.example.model.LiquiditySizeUnit
import com.example.model.LiquiditySnapshotChartData
import com.example.model.LiquiditySnapshotCodec
import com.example.model.LiquiditySnapshotData
import com.example.model.LiquiditySummaryCalculator
import com.example.model.TradeFlowItem
import com.example.model.TradeFlowSource
import com.squareup.moshi.Moshi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class OrderFlowFixesT2f1Test {

  private val moshi = Moshi.Builder().build()

  @Test
  fun instrumentNormalizer_normalizesCommonFormatsAndDetectsMismatch() {
    assertEquals("BTC", InstrumentNormalizer.normalize("BTCUSDT"))
    assertEquals("BTC", InstrumentNormalizer.normalize("btc-usdt-perp"))
    assertEquals("BTC", InstrumentNormalizer.normalize("BTC/USD"))
    assertEquals("BTC", InstrumentNormalizer.normalize("BTC_USDC"))
    assertEquals("BTC", InstrumentNormalizer.normalize("BTC USD PERP"))
    assertEquals("ETH", InstrumentNormalizer.normalize("ETH-USDT"))
    assertEquals("XAU", InstrumentNormalizer.normalize("XAU/USD"))
    assertEquals("", InstrumentNormalizer.normalize("   "))
    assertEquals("", InstrumentNormalizer.normalize(null))

    assertFalse(InstrumentNormalizer.isMismatch("BTC/USDT", "BTCUSDT"))
    assertFalse(InstrumentNormalizer.isMismatch("BTC-PERP", "btc_usdc"))
    assertFalse(InstrumentNormalizer.isMismatch("", "ETHUSDT"))
    assertFalse(InstrumentNormalizer.isMismatch("BTCUSDT", null))
    assertTrue(InstrumentNormalizer.isMismatch("ETHUSDT", "BTCUSDT"))
    assertTrue(InstrumentNormalizer.isMismatch("XAU/USD", "BTC-USDT-PERP"))
  }

  @Test
  fun ladderRangeCalculator_referencePriority_entryThenSnapshotThenMedian() {
    val levels = listOf(
      makeLevel("l1", "100"),
      makeLevel("l2", "110"),
      makeLevel("l3", "200"),
      makeLevel("l4", "1000"),
    )

    // 1. Entry price wins over snapshot & median
    assertEquals(
      0,
      BigDecimal("105").compareTo(
        LiquidityLadderRangeCalculator.resolveReferencePrice(
          entryPrice = BigDecimal("105"),
          snapshotLastPrice = BigDecimal("112"),
          levels = levels,
        ),
      ),
    )

    // 2. Snapshot last_price_num wins over median when entry is null
    assertEquals(
      0,
      BigDecimal("112").compareTo(
        LiquidityLadderRangeCalculator.resolveReferencePrice(
          entryPrice = null,
          snapshotLastPrice = BigDecimal("112"),
          levels = levels,
        ),
      ),
    )

    // 3. Median of all levels when both entry and snapshot are null: (110 + 200) / 2 = 155
    assertEquals(
      0,
      BigDecimal("155").compareTo(
        LiquidityLadderRangeCalculator.resolveReferencePrice(
          entryPrice = null,
          snapshotLastPrice = null,
          levels = levels,
        ),
      ),
    )

    // Odd count median
    val oddLevels = listOf(makeLevel("a", "90"), makeLevel("b", "100"), makeLevel("c", "500"))
    assertEquals(
      0,
      BigDecimal("100").compareTo(
        LiquidityLadderRangeCalculator.resolveReferencePrice(null, null, oddLevels),
      ),
    )
  }

  @Test
  fun ladderRangeCalculator_filtersPlusMinus10Pct_andBoundsAxisNonNegativeWithin5PctPadding() {
    val levels = listOf(
      makeLevel("far_low", "50"), // outside +/-10% of 100
      makeLevel("in_low", "92"), // inside
      makeLevel("in_high", "108"), // inside
      makeLevel("far_high", "500"), // outside
    )

    val defaultResult = LiquidityLadderRangeCalculator.compute(
      levels = levels,
      entryPrice = BigDecimal("100"),
      stopLoss = BigDecimal("95"),
      takeProfit = BigDecimal("106"),
      snapshotLastPrice = null,
      showAllRange = false,
    )

    assertEquals(2, defaultResult.visibleLevels.size)
    assertEquals(2, defaultResult.hiddenOutsideRangeCount)
    assertEquals(2, defaultResult.outsideRangeTotalCount)
    assertTrue(defaultResult.hasPlottableRange)
    assertTrue(defaultResult.domainMin >= 0.0)

    // Shown prices span from 92 to 108 => rawSpan = 16.0; max allowed axis span = 16 * 1.05 = 16.8
    val rawSpan = 108.0 - 92.0
    val actualSpan = defaultResult.domainMax - defaultResult.domainMin
    assertTrue("Expected axis span <= rawSpan * 1.05, got $actualSpan", actualSpan <= rawSpan * 1.05 + 1e-6)

    // Showing all levels reveals all 4
    val allResult = LiquidityLadderRangeCalculator.compute(
      levels = levels,
      entryPrice = BigDecimal("100"),
      stopLoss = BigDecimal("95"),
      takeProfit = BigDecimal("106"),
      snapshotLastPrice = null,
      showAllRange = true,
    )
    assertEquals(4, allResult.visibleLevels.size)
    assertEquals(0, allResult.hiddenOutsideRangeCount)
    assertEquals(2, allResult.outsideRangeTotalCount)
    assertTrue(allResult.domainMin >= 0.0)
    assertTrue((allResult.domainMax - allResult.domainMin) <= (500.0 - 50.0) * 1.05 + 1e-6)
  }

  @Test
  fun ladderRangeCalculator_axisNeverGoesBelowZeroForSmallPrices() {
    val levels = listOf(
      makeLevel("tiny_low", "0.01"),
      makeLevel("tiny_high", "10.0"),
    )
    val result = LiquidityLadderRangeCalculator.compute(
      levels = levels,
      entryPrice = null,
      stopLoss = null,
      takeProfit = null,
      snapshotLastPrice = null,
      showAllRange = true,
    )
    assertTrue(result.hasPlottableRange)
    assertEquals(0.0, result.domainMin, 1e-9)
    assertTrue((result.domainMax - result.domainMin) <= (10.0 - 0.01) * 1.05 + 1e-6)
  }

  @Test
  fun liquiditySummaryCalculator_excludesMismatchedInstrumentByDefault_andIncludesWhenOverridden() {
    val btcLevel = makeLevel("btc_lvl", "96000", symbol = "BTCUSDT", side = LiquiditySide.BUY_SIDE)
    val ethLevel = makeLevel("eth_lvl", "3200", symbol = "ETHUSDT", side = LiquiditySide.BUY_SIDE)

    val excluded = LiquiditySummaryCalculator.compute(
      entryPrice = BigDecimal("3100"),
      stopLoss = BigDecimal("3000"),
      levels = listOf(btcLevel, ethLevel),
      tradeInstrument = "ETH/USDT",
      includedMismatchedLevelIds = emptySet(),
    )
    assertEquals("eth_lvl", excluded.nearestAbove?.itemId)
    assertEquals(1, excluded.excludedMismatchedCount)

    // Now test where mismatched level is closer than matching level:
    val closeMismatched = makeLevel("btc_close", "3110", symbol = "BTCUSDT", side = LiquiditySide.BUY_SIDE)
    val farMatching = makeLevel("eth_far", "3200", symbol = "ETHUSDT", side = LiquiditySide.BUY_SIDE)

    val defaultSummary = LiquiditySummaryCalculator.compute(
      entryPrice = BigDecimal("3100"),
      stopLoss = BigDecimal("3000"),
      levels = listOf(closeMismatched, farMatching),
      tradeInstrument = "ETHUSDT",
      includedMismatchedLevelIds = emptySet(),
    )
    assertEquals("eth_far", defaultSummary.nearestAbove?.itemId)
    assertEquals(1, defaultSummary.excludedMismatchedCount)

    val includedSummary = LiquiditySummaryCalculator.compute(
      entryPrice = BigDecimal("3100"),
      stopLoss = BigDecimal("3000"),
      levels = listOf(closeMismatched, farMatching),
      tradeInstrument = "ETHUSDT",
      includedMismatchedLevelIds = setOf("btc_close"),
    )
    assertEquals("btc_close", includedSummary.nearestAbove?.itemId)
    assertEquals(0, includedSummary.excludedMismatchedCount)
  }

  @Test
  fun mapper_propagatesSymbolAndLastPriceNum_andReviewSkipsNoSizeAndUnticksMismatch() {
    val json = """
      {
        "screenshots": [
          {
            "image": "img1",
            "chart_type": "LIQUIDATION_HEATMAP",
            "chart": {
              "symbol": "BTCUSDT",
              "venue": "Binance",
              "last_price": "95,200",
              "last_price_num": 95200
            },
            "summary": []
          },
          {
            "image": "img2",
            "chart_type": "ORDERBOOK_HEATMAP",
            "chart": {
              "symbol": "ETHUSDT",
              "venue": "Binance",
              "last_price": "3,150",
              "last_price_num": 3150
            },
            "summary": []
          }
        ],
        "levels": [
          {"kind": "LIQUIDATION_ABOVE", "price_num": 96000, "size_usd": 12000000, "image": "img1"},
          {"kind": "BID_WALL", "price_num": 3100, "size_usd": 4500000, "image": "img2"},
          {"kind": "ASK_WALL", "price_num": 3250, "size_usd": null, "image": "img2"}
        ],
        "warnings": []
      }
    """.trimIndent()

    val adapter = buildLiquidityAutofillMoshi(moshi).adapter(LiquidityAutofillResponseDto::class.java)
    val parsed = adapter.fromJson(json)
    assertNotNull(parsed)

    val mapped = LiquidityAutofillMapper.mapResponse(
      response = parsed!!,
      entryPrice = BigDecimal("3120"),
      existingConfirmedLevels = emptyList(),
    )

    assertEquals(2, mapped.snapshots.size)
    assertEquals(0, BigDecimal("95200").compareTo(mapped.snapshots[0].chart?.resolvedLastPriceNum()))
    assertEquals(0, BigDecimal("3150").compareTo(mapped.snapshots[1].chart?.resolvedLastPriceNum()))

    val btcMapped = mapped.mappedLevels.first { it.priceFrom?.compareTo(BigDecimal("96000")) == 0 }
    val ethWithSize = mapped.mappedLevels.first { it.priceFrom?.compareTo(BigDecimal("3100")) == 0 }
    val ethNoSize = mapped.mappedLevels.first { it.priceFrom?.compareTo(BigDecimal("3250")) == 0 }
    assertEquals("BTCUSDT", btcMapped.symbol)
    assertEquals("ETHUSDT", ethWithSize.symbol)
    assertEquals("ETHUSDT", ethNoSize.symbol)
    assertNull(ethNoSize.size)

    // Review sheet: skips ethNoSize (no size), keeps btcMapped & ethWithSize, unticks btcMapped (mismatch for ETH/USDT)
    val draftItems = mapped.mappedLevels.mapIndexed { idx, lvl ->
      TradeFlowItem.fromLiquidityLevel(
        level = lvl,
        id = "d_$idx",
        source = TradeFlowSource.AI_DRAFT,
      ) to lvl
    }
    val (reviewList, selectedIds) = LiquidityAutofillMapper.sortDraftsAndSelectNearest(
      draftLevels = draftItems,
      referencePrice = BigDecimal("3120"),
      limit = 20,
      tradeInstrument = "ETH/USDT",
      skipWithoutSize = true,
    )

    assertEquals(2, reviewList.size)
    assertTrue(reviewList.all { it.second.size != null })
    val ethDraftId = reviewList.first { it.second.symbol == "ETHUSDT" }.first.id
    val btcDraftId = reviewList.first { it.second.symbol == "BTCUSDT" }.first.id
    assertTrue(ethDraftId in selectedIds)
    assertFalse(btcDraftId in selectedIds)
  }

  @Test
  fun codecs_roundTripSymbolAndLastPriceNum() {
    val level = LiquidityLevelData(
      side = LiquiditySide.BUY_SIDE,
      levelType = LiquidityLevelType.LIQUIDATION_CLUSTER,
      priceFrom = BigDecimal("96500"),
      size = BigDecimal("5000000"),
      sizeUnit = LiquiditySizeUnit.USD,
      symbol = "BTCUSDT",
    )
    val decodedLevel = LiquidityLevelCodec.decode(LiquidityLevelCodec.encode(level))
    assertEquals("BTCUSDT", decodedLevel.symbol)

    val snapshot = LiquiditySnapshotData(
      chartType = "LIQUIDATION_HEATMAP",
      chart = LiquiditySnapshotChartData(
        symbol = "BTCUSDT",
        lastPrice = "95,200",
        lastPriceNum = BigDecimal("95200.5"),
      ),
    )
    val decodedSnapshot = LiquiditySnapshotCodec.decode(LiquiditySnapshotCodec.encode(snapshot))
    assertEquals(0, BigDecimal("95200.5").compareTo(decodedSnapshot.chart?.lastPriceNum))
    assertEquals(0, BigDecimal("95200.5").compareTo(decodedSnapshot.chart?.resolvedLastPriceNum()))
  }

  private fun makeLevel(
    id: String,
    price: String,
    symbol: String? = null,
    side: LiquiditySide = LiquiditySide.BUY_SIDE,
  ): Pair<TradeFlowItem, LiquidityLevelData> {
    val data = LiquidityLevelData(
      side = side,
      levelType = LiquidityLevelType.LIQUIDATION_CLUSTER,
      priceFrom = BigDecimal(price),
      size = BigDecimal("1000000"),
      sizeUnit = LiquiditySizeUnit.USD,
      symbol = symbol,
    )
    return TradeFlowItem.fromLiquidityLevel(
      level = data,
      id = id,
      source = TradeFlowSource.USER,
    ) to data
  }
}
