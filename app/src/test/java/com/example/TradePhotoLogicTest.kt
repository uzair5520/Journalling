package com.example

import com.example.data.local.TradePhotoEntity
import com.example.data.local.toDomain
import com.example.data.local.toEntity
import com.example.data.remote.RemoteTradePhotoDto
import com.example.data.remote.RemoteTradePhotoDtoJsonAdapter
import com.example.data.remote.buildTradePhotosMoshi
import com.example.data.remote.toDomain
import com.example.data.remote.toRemoteDto
import com.example.model.MAX_TRADE_PHOTOS_PER_CATEGORY
import com.example.model.MAX_TRADE_PHOTOS_PER_TRADE
import com.example.model.TradePhoto
import com.example.model.TradePhotoCategory
import com.example.model.TradePhotoValidation
import com.example.ui.TradeDraftDto
import com.example.ui.TradeDraftJsonAdapter
import com.example.ui.TradePhotoDraftDto
import com.squareup.moshi.Moshi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TradePhotoLogicTest {

  @Test
  fun categories_followExactOrderWithLegacyAndCustom() {
    val expectedStandard = listOf(
      TradePhotoCategory.PRE_ENTRY,
      TradePhotoCategory.ENTRY,
      TradePhotoCategory.FOOTPRINT,
      TradePhotoCategory.DELTA,
      TradePhotoCategory.CVD,
      TradePhotoCategory.VOLUME_PROFILE,
      TradePhotoCategory.DOM,
      TradePhotoCategory.LIQUIDITY_HEATMAP,
      TradePhotoCategory.BOOKMAP,
      TradePhotoCategory.OPEN_INTEREST,
      TradePhotoCategory.EXIT,
      TradePhotoCategory.BEFORE_AFTER,
      TradePhotoCategory.REFERENCE,
    )
    assertEquals(expectedStandard, TradePhotoCategory.STANDARD_CATEGORIES)
    assertEquals((1..13).toList(), expectedStandard.map { it.sortOrder })
    assertEquals(TradePhotoCategory.CVD_VP_DOM, TradePhotoCategory.fromWire("cvd_vp_dom"))
    assertEquals(TradePhotoCategory.CUSTOM, TradePhotoCategory.fromWire("custom"))
    assertTrue(TradePhotoCategory.CVD_VP_DOM.isLegacy)
    assertFalse(TradePhotoCategory.CVD_VP_DOM.isSelectableBuiltIn)
    assertFalse(TradePhotoCategory.CUSTOM.isSelectableBuiltIn)
    assertNull(TradePhotoCategory.fromWire("unknown_slot"))
  }

  @Test
  fun remainingSlotsForCategory_enforcesPerCategoryCustomLabelAnd20PerTradeLimits() {
    val threeInPreEntry = (1..3).map { index ->
      TradePhoto(
        id = "pre-$index",
        tradeId = "trade-1",
        category = TradePhotoCategory.PRE_ENTRY,
        takenTimeMillis = 1_700_000_000_000L + index,
        filePath = "/tmp/pre-$index.jpg",
      )
    }
    assertEquals(
      1,
      TradePhotoValidation.remainingSlotsForCategory(threeInPreEntry, TradePhotoCategory.PRE_ENTRY),
    )
    assertEquals(
      MAX_TRADE_PHOTOS_PER_CATEGORY,
      TradePhotoValidation.remainingSlotsForCategory(threeInPreEntry, TradePhotoCategory.DELTA),
    )

    val customPhotos = listOf(
      TradePhoto(
        id = "c1",
        tradeId = "trade-1",
        category = TradePhotoCategory.CUSTOM,
        customLabel = "VWAP",
        filePath = "/tmp/c1.jpg",
      ),
      TradePhoto(
        id = "c2",
        tradeId = "trade-1",
        category = TradePhotoCategory.CUSTOM,
        customLabel = "vwap ",
        filePath = "/tmp/c2.jpg",
      ),
      TradePhoto(
        id = "c3",
        tradeId = "trade-1",
        category = TradePhotoCategory.CUSTOM,
        customLabel = "Tape",
        filePath = "/tmp/c3.jpg",
      ),
    )
    assertEquals(
      2,
      TradePhotoValidation.remainingSlotsForCategory(
        customPhotos,
        TradePhotoCategory.CUSTOM,
        customLabel = "VWAP",
      ),
    )
    assertEquals(
      3,
      TradePhotoValidation.remainingSlotsForCategory(
        customPhotos,
        TradePhotoCategory.CUSTOM,
        customLabel = "Tape",
      ),
    )
    assertEquals(
      MAX_TRADE_PHOTOS_PER_CATEGORY,
      TradePhotoValidation.remainingSlotsForCategory(
        customPhotos,
        TradePhotoCategory.CUSTOM,
        customLabel = "Seasonality",
      ),
    )

    val nineteenPhotos = (1..19).map { index ->
      val cat = TradePhotoCategory.STANDARD_CATEGORIES[(index - 1) / 4]
      TradePhoto(
        id = "p-$index",
        tradeId = "trade-1",
        category = cat,
        filePath = "/tmp/p-$index.jpg",
      )
    }
    assertEquals(
      1,
      TradePhotoValidation.remainingSlotsForCategory(nineteenPhotos, TradePhotoCategory.BOOKMAP),
    )

    val twentyPhotos = nineteenPhotos + TradePhoto(
      id = "p-20",
      tradeId = "trade-1",
      category = TradePhotoCategory.BOOKMAP,
      filePath = "/tmp/p-20.jpg",
    )
    assertEquals(MAX_TRADE_PHOTOS_PER_TRADE, twentyPhotos.size)
    TradePhotoCategory.STANDARD_CATEGORIES.forEach { cat ->
      assertEquals(0, TradePhotoValidation.remainingSlotsForCategory(twentyPhotos, cat))
    }
    assertEquals(
      0,
      TradePhotoValidation.remainingSlotsForCategory(twentyPhotos, TradePhotoCategory.CUSTOM, "VWAP"),
    )
  }

  @Test
  fun buildDisplayGroups_ordersFilledLegacyCustomAndEmptyCategories() {
    val photos = listOf(
      TradePhoto(
        id = "p-exit",
        tradeId = "t1",
        category = TradePhotoCategory.EXIT,
        filePath = "/tmp/exit.jpg",
      ),
      TradePhoto(
        id = "p-custom-1",
        tradeId = "t1",
        category = TradePhotoCategory.CUSTOM,
        customLabel = "Anchored VWAP",
        filePath = "/tmp/c1.jpg",
      ),
      TradePhoto(
        id = "p-legacy",
        tradeId = "t1",
        category = TradePhotoCategory.CVD_VP_DOM,
        filePath = "/tmp/old.jpg",
      ),
      TradePhoto(
        id = "p-footprint",
        tradeId = "t1",
        category = TradePhotoCategory.FOOTPRINT,
        filePath = "/tmp/fp.jpg",
      ),
      TradePhoto(
        id = "p-custom-2",
        tradeId = "t1",
        category = TradePhotoCategory.CUSTOM,
        customLabel = "anchored vwap",
        filePath = "/tmp/c2.jpg",
      ),
    )

    val (filled, empty) = TradePhotoValidation.buildDisplayGroups(photos)
    assertEquals(
      listOf(
        TradePhotoCategory.FOOTPRINT,
        TradePhotoCategory.EXIT,
        TradePhotoCategory.CVD_VP_DOM,
        TradePhotoCategory.CUSTOM,
      ),
      filled.map { it.category },
    )
    assertEquals("Anchored VWAP", filled[3].customLabel)
    assertEquals(2, filled[3].photos.size)
    assertEquals(11, empty.size)
    assertFalse(TradePhotoCategory.FOOTPRINT in empty)
    assertFalse(TradePhotoCategory.EXIT in empty)
    assertFalse(TradePhotoCategory.CVD_VP_DOM in empty)
    assertTrue(TradePhotoCategory.LIQUIDITY_HEATMAP in empty)
  }

  @Test
  fun entityAndDomain_preserveLegacyAndNormalizeCustomLabel() {
    val legacyEntity = TradePhotoEntity(
      id = "legacy-1",
      tradeId = "t1",
      category = TradePhotoCategory.CVD_VP_DOM.name,
      customLabel = "ignored",
      takenTimeMillis = 1_700_000_000_000L,
      filePath = "/tmp/legacy.jpg",
      updatedAt = 1_700_000_000_000L,
    )
    val legacyDomain = legacyEntity.toDomain()
    assertEquals(TradePhotoCategory.CVD_VP_DOM, legacyDomain.category)
    assertEquals("", legacyDomain.customLabel)

    val customDomain = TradePhoto(
      id = "c-1",
      tradeId = "t1",
      category = TradePhotoCategory.CUSTOM,
      customLabel = "  Bookmap Alt  ",
      filePath = "/tmp/c1.jpg",
    )
    val customEntity = customDomain.toEntity()
    assertEquals("Bookmap Alt", customEntity.customLabel)
    assertEquals("Bookmap Alt", customEntity.toDomain().customLabel)
  }

  @Test
  fun tradeDraftJsonAdapter_roundTripsPhotosWithCustomLabel() {
    val draft = TradeDraftDto(
      editingTradeId = "trade-abc",
      tradeDateMillis = 1_700_000_000_000L,
      instrument = "XAUUSD",
      photos = listOf(
        TradePhotoDraftDto(
          id = "photo-1",
          tradeId = "trade-abc",
          category = TradePhotoCategory.BOOKMAP.name,
          customLabel = "",
          description = "Large resting bids at 2642.5",
          takenTimeMillis = 1_700_000_100_000L,
          filePath = "/data/user/0/com.example/files/trade_photos/photo-1.jpg",
          updatedAt = 1_700_000_200_000L,
        ),
        TradePhotoDraftDto(
          id = "photo-2",
          tradeId = "trade-abc",
          category = TradePhotoCategory.CUSTOM.name,
          customLabel = "Anchored VWAP",
          description = null,
          takenTimeMillis = 1_700_000_300_000L,
          filePath = "/data/user/0/com.example/files/trade_photos/photo-2.jpg",
          updatedAt = 1_700_000_300_000L,
        ),
      ),
    )

    val json = TradeDraftJsonAdapter.toJson(draft)
    val decoded = TradeDraftJsonAdapter.fromJson(json)
    assertEquals(draft, decoded)
  }

  @Test
  fun remoteTradePhotoDtoAdapter_roundTripsWithExplicitNonNullCustomLabel() {
    val moshi = buildTradePhotosMoshi(Moshi.Builder().build())
    val adapter = moshi.adapter(RemoteTradePhotoDto::class.java)

    val dtoLegacy = RemoteTradePhotoDto(
      id = "photo-123",
      trade_id = "trade-456",
      category = TradePhotoCategory.CVD_VP_DOM.name,
      custom_label = "",
      description = null,
      taken_time_millis = 1_700_000_000_000L,
      file_path = "user-1/photo-123.jpg",
      updated_at = 1_700_000_500_000L,
      is_deleted = false,
    )

    val legacyJson = RemoteTradePhotoDtoJsonAdapter.toJson(dtoLegacy)
    assertTrue(legacyJson.contains("\"description\":null"))
    assertTrue(legacyJson.contains("\"custom_label\":\"\""))
    assertFalse(legacyJson.contains("\"user_id\""))
    assertEquals(dtoLegacy, adapter.fromJson(legacyJson))

    val customPhoto = TradePhoto(
      id = "photo-custom",
      tradeId = "trade-456",
      category = TradePhotoCategory.CUSTOM,
      customLabel = "  TPO Profile  ",
      takenTimeMillis = 1_700_000_000_000L,
      filePath = "/tmp/custom.jpg",
      updatedAt = 1_700_000_600_000L,
    )
    val remoteDto = customPhoto.toRemoteDto("user-1/photo-custom.jpg")
    assertEquals("TPO Profile", remoteDto.custom_label)
    val customJson = RemoteTradePhotoDtoJsonAdapter.toJson(remoteDto)
    assertTrue(customJson.contains("\"custom_label\":\"TPO Profile\""))
    assertEquals("TPO Profile", adapter.fromJson(customJson)!!.toDomain("/tmp/custom.jpg").customLabel)
  }
}
