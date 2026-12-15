package com.example

import com.example.data.remote.LiquidityAutofillResponseDto
import com.example.data.remote.buildLiquidityAutofillMoshi
import com.example.model.DEFAULT_REVIEW_LIQUIDITY_SELECT_LIMIT
import com.example.model.LiquidityAutofillMapper
import com.example.model.LiquidityLevelCodec
import com.example.model.LiquidityLevelData
import com.example.model.LiquidityLevelType
import com.example.model.LiquiditySide
import com.example.model.LiquiditySizeUnit
import com.example.model.LiquiditySummaryCalculator
import com.example.model.MAX_LIQUIDITY_LEVELS_PER_TRADE
import com.example.model.TradeFlowItem
import com.example.model.TradeFlowSource
import com.example.ui.TradeDraftDto
import com.example.ui.TradeDraftJsonAdapter
import com.squareup.moshi.Moshi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class LiquidityAutofillLogicTest {

  private val moshi = Moshi.Builder().build()

  @Test
  fun liquidityAutofillJsonAdapter_parsesFullPayloadAndKeepsMissingNumbersNull() {
    val json = """
      {
        "screenshots": [
          {
            "image": "img1",
            "chart_type": "LIQUIDITY_HEATMAP",
            "chart": {
              "symbol": "BTCUSDT",
              "venue": "CoinGlass Aggregated",
              "timeframe_or_window": "24h",
              "model": "Model 1",
              "last_price": "96,500",
              "last_price_num": 96500
            },
            "summary": [
              {"label": "24h High Liq", "value": "${'$'}18.2M @ 98,100"},
              {"label": "Imbalance", "value": "Ask heavy"}
            ]
          },
          {
            "image": "img2",
            "chart_type": "BOOKMAP",
            "chart": {
              "symbol": "BTCUSDT",
              "last_price": null,
              "last_price_num": null
            },
            "summary": []
          }
        ],
        "levels": [
          {
            "kind": "LIQUIDATION_ABOVE",
            "price": "98,100",
            "price_num": 98100,
            "size": "${'$'}18.2M",
            "size_usd": 18200000,
            "distance": "+1.66%",
            "distance_pct": 1.66,
            "age": "6h",
            "venue": "Binance",
            "image": "img1"
          },
          {
            "kind": "OTHER",
            "price": null,
            "price_num": null,
            "size": "Unpriced zone",
            "size_usd": null,
            "distance": null,
            "distance_pct": null,
            "venue": "Bybit"
          }
        ],
        "warnings": ["Cropped top axis on img2"]
      }
    """.trimIndent()

    val adapter = buildLiquidityAutofillMoshi(moshi).adapter(LiquidityAutofillResponseDto::class.java)
    val dto = adapter.fromJson(json)
    assertNotNull(dto)
    dto!!

    assertEquals(2, dto.screenshots.size)
    assertEquals(0, BigDecimal("96500").compareTo(dto.screenshots[0].chart!!.last_price_num!!))
    assertNull(dto.screenshots[1].chart!!.last_price_num)
    assertEquals(2, dto.screenshots[0].summary.size)

    assertEquals(2, dto.levels.size)
    assertEquals(0, BigDecimal("98100").compareTo(dto.levels[0].price_num!!))
    assertEquals(0, BigDecimal("18200000").compareTo(dto.levels[0].size_usd!!))
    assertEquals(0, BigDecimal("1.66").compareTo(dto.levels[0].distance_pct!!))

    assertNull(dto.levels[1].price_num)
    assertNull(dto.levels[1].size_usd)
    assertNull(dto.levels[1].distance_pct)
    assertEquals(listOf("Cropped top axis on img2"), dto.warnings)
  }

  @Test
  fun liquidityLevelCodec_roundTripsOtherSideAndAiProvenanceFields() {
    val otherLevel = LiquidityLevelData(
      side = null,
      levelType = LiquidityLevelType.OTHER,
      priceFrom = BigDecimal("97400"),
      size = BigDecimal("5400000"),
      sizeUnit = LiquiditySizeUnit.USD,
      wallSide = null,
      liqSide = null,
      origin = "AI_LIQUIDITY",
      notes = "AI read: +0.9%, Bybit",
    )
    val encoded = LiquidityLevelCodec.encode(otherLevel)
    assertFalse(encoded.contains("\"side\""))
    assertFalse(encoded.contains("null"))

    val decoded = LiquidityLevelCodec.decode(encoded)
    assertNull(decoded.side)
    assertEquals(LiquidityLevelType.OTHER, decoded.levelType)
    assertEquals(otherLevel, decoded)

    val wallLevel = LiquidityLevelData(
      side = LiquiditySide.BUY_SIDE,
      levelType = LiquidityLevelType.RESTING_WALL,
      priceFrom = BigDecimal("95000"),
      size = BigDecimal("12000000"),
      sizeUnit = LiquiditySizeUnit.USD,
      wallSide = "BID",
      origin = "AI_LIQUIDITY",
    )
    assertEquals(wallLevel, LiquidityLevelCodec.decode(LiquidityLevelCodec.encode(wallLevel)))
  }

  @Test
  fun mapper_mapsAllSevenKindsAndFormatsAiNotesAndLeavesReviewFieldsUnset() {
    val json = """
      {
        "levels": [
          {"kind": "BID_WALL", "price_num": 95000, "size_usd": 8000000, "distance": "-1.5%", "age": "4h", "venue": "Coinbase"},
          {"kind": "ASK_WALL", "price_num": 98000, "size_usd": 9000000, "distance": "+1.5%"},
          {"kind": "LIQUIDATION_ABOVE", "price_num": 99000, "size_usd": 14000000, "venue": "Binance"},
          {"kind": "MAX_SHORT_LIQUIDATION", "price_num": 99500, "size_usd": 25000000, "age": "12h"},
          {"kind": "LIQUIDATION_BELOW", "price_num": 94000, "size_usd": 11000000},
          {"kind": "MAX_LONG_LIQUIDATION", "price_num": 93200, "size_usd": 22000000, "distance": "-3.4%", "venue": "OKX"},
          {"kind": "OTHER", "price_num": 96800, "size_usd": 3000000, "distance": "+0.3%"}
        ]
      }
    """.trimIndent()
    val dto = buildLiquidityAutofillMoshi(moshi)
      .adapter(LiquidityAutofillResponseDto::class.java)
      .fromJson(json)!!

    val result = LiquidityAutofillMapper.mapResponse(
      response = dto,
      entryPrice = null,
      existingConfirmedLevels = emptyList(),
    )

    assertEquals(7, result.mappedLevels.size)

    val bidWall = result.mappedLevels[0]
    assertEquals(LiquiditySide.BUY_SIDE, bidWall.side)
    assertEquals(LiquidityLevelType.RESTING_WALL, bidWall.levelType)
    assertEquals("BID", bidWall.wallSide)
    assertNull(bidWall.liqSide)
    assertEquals("AI read: -1.5%, 4h, Coinbase", bidWall.notes)

    val askWall = result.mappedLevels[1]
    assertEquals(LiquiditySide.SELL_SIDE, askWall.side)
    assertEquals(LiquidityLevelType.RESTING_WALL, askWall.levelType)
    assertEquals("ASK", askWall.wallSide)
    assertEquals("AI read: +1.5%", askWall.notes)

    val liqAbove = result.mappedLevels[2]
    assertEquals(LiquiditySide.BUY_SIDE, liqAbove.side)
    assertEquals(LiquidityLevelType.LIQUIDATION_CLUSTER, liqAbove.levelType)
    assertEquals("SHORT", liqAbove.liqSide)
    assertEquals("AI read: Binance", liqAbove.notes)

    val maxShort = result.mappedLevels[3]
    assertEquals(LiquiditySide.BUY_SIDE, maxShort.side)
    assertEquals(LiquidityLevelType.LIQUIDATION_CLUSTER, maxShort.levelType)
    assertEquals("SHORT", maxShort.liqSide)
    assertEquals("AI read: 12h", maxShort.notes)

    val liqBelow = result.mappedLevels[4]
    assertEquals(LiquiditySide.SELL_SIDE, liqBelow.side)
    assertEquals(LiquidityLevelType.LIQUIDATION_CLUSTER, liqBelow.levelType)
    assertEquals("LONG", liqBelow.liqSide)
    assertNull(liqBelow.notes)

    val maxLong = result.mappedLevels[5]
    assertEquals(LiquiditySide.SELL_SIDE, maxLong.side)
    assertEquals(LiquidityLevelType.LIQUIDATION_CLUSTER, maxLong.levelType)
    assertEquals("LONG", maxLong.liqSide)
    assertEquals("AI read: -3.4%, OKX", maxLong.notes)

    val other = result.mappedLevels[6]
    assertNull(other.side)
    assertEquals(LiquidityLevelType.OTHER, other.levelType)
    assertNull(other.wallSide)
    assertNull(other.liqSide)
    assertEquals("AI read: +0.3%", other.notes)

    result.mappedLevels.forEach { lvl ->
      assertEquals(LiquiditySizeUnit.USD, lvl.sizeUnit)
      assertEquals("AI_LIQUIDITY", lvl.origin)
      assertNull(lvl.status)
      assertNull(lvl.intensity)
      assertNull(lvl.role)
      assertNull(lvl.timeMillis)
    }
  }

  @Test
  fun mapper_deduplicatesAgainstConfirmedAndWithinBatchAndCapIsForty() {
    assertEquals(40, MAX_LIQUIDITY_LEVELS_PER_TRADE)

    val existing = TradeFlowItem.fromLiquidityLevel(
      level = LiquidityLevelData(
        side = LiquiditySide.BUY_SIDE,
        levelType = LiquidityLevelType.RESTING_WALL,
        priceFrom = BigDecimal("95000.0"),
      ),
      id = "existing-1",
      source = TradeFlowSource.USER,
    ) to LiquidityLevelData(
      side = LiquiditySide.BUY_SIDE,
      levelType = LiquidityLevelType.RESTING_WALL,
      priceFrom = BigDecimal("95000.0"),
    )

    val json = """
      {
        "levels": [
          {"kind": "BID_WALL", "price_num": 95000, "size_usd": 5000000},
          {"kind": "ASK_WALL", "price_num": 98000, "size_usd": 4000000},
          {"kind": "ASK_WALL", "price_num": 98000.00, "size_usd": 6000000}
        ]
      }
    """.trimIndent()
    val dto = buildLiquidityAutofillMoshi(moshi)
      .adapter(LiquidityAutofillResponseDto::class.java)
      .fromJson(json)!!

    val mapped = LiquidityAutofillMapper.mapResponse(
      response = dto,
      entryPrice = BigDecimal("96000"),
      existingConfirmedLevels = listOf(existing),
    )

    assertEquals(2, mapped.skippedDuplicatesCount)
    assertEquals(1, mapped.mappedLevels.size)
    assertEquals(LiquiditySide.SELL_SIDE, mapped.mappedLevels[0].side)
    assertEquals(0, BigDecimal("98000").compareTo(mapped.mappedLevels[0].priceFrom!!))
  }

  @Test
  fun sortDraftsAndSelectNearest_ordersByDistanceAndTicksOnlyNearestTwenty() {
    val draftItems = (1..25).map { idx ->
      val price = BigDecimal.valueOf(1000L + idx * 10L)
      val level = LiquidityLevelData(
        side = if (idx % 2 == 0) LiquiditySide.BUY_SIDE else LiquiditySide.SELL_SIDE,
        levelType = LiquidityLevelType.LIQUIDATION_CLUSTER,
        priceFrom = price,
      )
      TradeFlowItem.fromLiquidityLevel(
        level = level,
        id = "lvl_$idx",
        sortOrder = 25 - idx,
        source = TradeFlowSource.AI_DRAFT,
      ) to level
    }

    val (sorted, defaultChecked) = LiquidityAutofillMapper.sortDraftsAndSelectNearest(
      draftLevels = draftItems,
      referencePrice = BigDecimal("1000"),
      limit = DEFAULT_REVIEW_LIQUIDITY_SELECT_LIMIT,
    )

    assertEquals(25, sorted.size)
    assertEquals(20, defaultChecked.size)
    assertEquals("lvl_1", sorted.first().first.id)
    assertEquals("lvl_25", sorted.last().first.id)
    assertTrue("lvl_1" in defaultChecked)
    assertTrue("lvl_20" in defaultChecked)
    assertFalse("lvl_21" in defaultChecked)
    assertFalse("lvl_25" in defaultChecked)
  }

  @Test
  fun liquiditySummaryCalculator_excludesAiDraftLevelsUntilAccepted() {
    val entry = BigDecimal("100")
    val draftLevel = LiquidityLevelData(
      side = LiquiditySide.BUY_SIDE,
      levelType = LiquidityLevelType.RESTING_WALL,
      priceFrom = BigDecimal("102"),
    )
    val confirmedLevel = LiquidityLevelData(
      side = LiquiditySide.BUY_SIDE,
      levelType = LiquidityLevelType.EQUAL_HIGHS,
      priceFrom = BigDecimal("110"),
    )

    val draftItems = listOf(
      TradeFlowItem.fromLiquidityLevel(draftLevel, id = "draft_close", source = TradeFlowSource.AI_DRAFT),
      TradeFlowItem.fromLiquidityLevel(confirmedLevel, id = "confirmed_far", source = TradeFlowSource.USER),
    )

    val beforeAccept = LiquiditySummaryCalculator.compute(
      entryPrice = entry,
      stopLoss = null,
      levels = TradeFlowItem.sortLiquidityLevels(draftItems),
    )
    assertEquals("confirmed_far", beforeAccept.nearestAbove?.itemId)

    val afterAccept = LiquiditySummaryCalculator.compute(
      entryPrice = entry,
      stopLoss = null,
      levels = TradeFlowItem.sortLiquidityLevels(
        draftItems.map { item ->
          if (item.id == "draft_close") item.copy(source = TradeFlowSource.AI_ACCEPTED) else item
        },
      ),
    )
    assertEquals("draft_close", afterAccept.nearestAbove?.itemId)
  }

  @Test
  fun mapper_prefillsBookmapLargestWallsAndFormatsSnapshotBlock() {
    val json = """
      {
        "screenshots": [
          {
            "image": "img1",
            "chart_type": "BOOKMAP",
            "chart": {
              "symbol": "BTCUSDT",
              "venue": "Binance",
              "timeframe_or_window": "4h",
              "model": "Heatmap",
              "last_price": "96,420",
              "last_price_num": 96420
            },
            "summary": [
              {"label": "Symbol", "value": "BTCUSDT"},
              {"label": "Largest Bid Wall", "value": "${'$'}14.5M @ 95,200"}
            ]
          }
        ],
        "levels": [
          {"kind": "BID_WALL", "price_num": 95800, "size_usd": 4500000},
          {"kind": "BID_WALL", "price_num": 95200, "size_usd": 14500000},
          {"kind": "ASK_WALL", "price_num": 97900, "size_usd": 11200000},
          {"kind": "ASK_WALL", "price_num": 97500, "size_usd": 3100000}
        ]
      }
    """.trimIndent()

    val dto = buildLiquidityAutofillMoshi(moshi)
      .adapter(LiquidityAutofillResponseDto::class.java)
      .fromJson(json)!!

    val withoutBookmapPack = LiquidityAutofillMapper.mapResponse(
      response = dto,
      entryPrice = null,
      existingConfirmedLevels = emptyList(),
      installedCustomKeys = emptySet(),
    )
    assertTrue(withoutBookmapPack.bookmapPrefills.isEmpty())
    assertEquals(0, BigDecimal("96420").compareTo(withoutBookmapPack.referenceLastPrice!!))

    val expectedSnapshot = """
      Symbol: BTCUSDT
      Venue: Binance
      Timeframe / window: 4h
      Model: Heatmap
      Last price: 96,420
      Largest Bid Wall: ${'$'}14.5M @ 95,200
    """.trimIndent()
    assertEquals(expectedSnapshot, withoutBookmapPack.snapshotBlock)

    val bookmapKeys = setOf(
      "pack_bm_resting_bid_wall_price",
      "pack_bm_resting_bid_wall_size",
      "pack_bm_resting_ask_wall_price",
      "pack_bm_resting_ask_wall_size",
    )
    val withBookmapPack = LiquidityAutofillMapper.mapResponse(
      response = dto,
      entryPrice = null,
      existingConfirmedLevels = emptyList(),
      installedCustomKeys = bookmapKeys,
    )
    assertEquals("95200", withBookmapPack.bookmapPrefills["pack_bm_resting_bid_wall_price"])
    assertEquals("14500000", withBookmapPack.bookmapPrefills["pack_bm_resting_bid_wall_size"])
    assertEquals("97900", withBookmapPack.bookmapPrefills["pack_bm_resting_ask_wall_price"])
    assertEquals("11200000", withBookmapPack.bookmapPrefills["pack_bm_resting_ask_wall_size"])
  }

  @Test
  fun tradeDraftAdapter_roundTripsStageT4bLiquidityFields() {
    val draft = TradeDraftDto(
      tradeDateMillis = 1_700_000_000_000L,
      liquiditySnapshotDraft = "Venue: Binance\nLargest Bid Wall: ${'$'}12M",
      liquidityAutofillWarnings = listOf("Partial axis crop"),
      liquidityReferenceLastPriceText = "96420.5",
    )
    val json = TradeDraftJsonAdapter.toJson(draft)
    val restored = TradeDraftJsonAdapter.fromJson(json)
    assertNotNull(restored)
    assertEquals(draft.liquiditySnapshotDraft, restored!!.liquiditySnapshotDraft)
    assertEquals(draft.liquidityAutofillWarnings, restored.liquidityAutofillWarnings)
    assertEquals(draft.liquidityReferenceLastPriceText, restored.liquidityReferenceLastPriceText)
  }
}
