package com.example

import com.example.data.local.ObservationChoicesCodec
import com.example.model.ObservationKind
import com.example.model.ObservationSection
import com.example.model.ObservationSource
import com.example.model.ObservationValueType
import com.example.model.OrderFlowFieldCatalog
import com.example.model.OrderFlowInputValue
import com.example.model.StarterPack
import com.example.ui.OrderFlowDraftValue
import com.example.ui.TradeDraftDto
import com.example.ui.TradeDraftJsonAdapter
import com.example.ui.TradeFlowItemDraftDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OrderFlowLogicTest {

  @Test
  fun builtInFields_haveUniqueKeysAndProperObservationKinds() {
    val fields = OrderFlowFieldCatalog.builtInFields
    assertEquals(68, fields.size)

    assertEquals("E", ObservationSection.BOOKMAP.letterCode)
    assertEquals(ObservationKind.OBSERVED, ObservationSection.BOOKMAP.defaultKind)
    assertEquals("F", ObservationSection.INTERPRETATION.letterCode)
    assertEquals(ObservationKind.INTERPRETATION, ObservationSection.INTERPRETATION.defaultKind)
    assertEquals(
      listOf(
        ObservationSection.FOOTPRINT,
        ObservationSection.CVD,
        ObservationSection.VOLUME_PROFILE,
        ObservationSection.LIQUIDITY,
        ObservationSection.BOOKMAP,
        ObservationSection.INTERPRETATION,
      ),
      ObservationSection.entries,
    )

    val uniqueKeys = fields.map { it.key }.toSet()
    assertEquals(fields.size, uniqueKeys.size)
    assertTrue(uniqueKeys.all { it.isNotBlank() && !it.startsWith("custom_") })

    fields.forEach { field ->
      if (field.section == ObservationSection.INTERPRETATION) {
        assertEquals(ObservationKind.INTERPRETATION, field.kind)
      } else {
        assertEquals(ObservationKind.OBSERVED, field.kind)
      }
      if (field.valueType == ObservationValueType.CHOICE) {
        assertTrue("Choice field ${field.key} must have options", field.choices.isNotEmpty())
      }
    }
  }

  @Test
  fun starterPacks_haveExpectedCountsUniqueKeysAndNoCollisions() {
    val builtInKeys = OrderFlowFieldCatalog.builtInByKey.keys
    val cgDefs = OrderFlowFieldCatalog.starterPackDefs(StarterPack.COINGLASS, startingSortOrder = 0)
    val bmDefs = OrderFlowFieldCatalog.starterPackDefs(StarterPack.BOOKMAP, startingSortOrder = 20)

    assertEquals(11, cgDefs.size)
    assertEquals(9, bmDefs.size)

    assertTrue(cgDefs.all { it.key.startsWith(StarterPack.COINGLASS.keyPrefix) })
    assertTrue(bmDefs.all { it.key.startsWith(StarterPack.BOOKMAP.keyPrefix) })
    assertTrue((cgDefs + bmDefs).all {
      it.section == ObservationSection.LIQUIDITY && it.kind == ObservationKind.OBSERVED
    })

    val allKeys = cgDefs.map { it.key } + bmDefs.map { it.key }
    assertEquals(allKeys.size, allKeys.toSet().size)
    assertTrue(allKeys.none { it in builtInKeys })
  }

  @Test
  fun customFieldKey_matchesShortPrefixFormat() {
    val k1 = OrderFlowFieldCatalog.newCustomFieldKey()
    val k2 = OrderFlowFieldCatalog.newCustomFieldKey()

    assertNotEquals(k1, k2)
    assertTrue(k1.matches(Regex("^custom_[0-9a-f]{8}$")))
    assertTrue(k2.matches(Regex("^custom_[0-9a-f]{8}$")))
  }

  @Test
  fun orderFlowInputValue_missingIsNeverZeroAndAcceptsShorthandNumbers() {
    assertTrue(OrderFlowInputValue(textValue = "").isEmptyFor(ObservationValueType.NUMBER))
    assertTrue(OrderFlowInputValue(textValue = "  ").isEmptyFor(ObservationValueType.NUMBER))
    assertTrue(OrderFlowInputValue(textValue = "-").isEmptyFor(ObservationValueType.NUMBER))
    assertTrue(OrderFlowInputValue(textValue = ".").isEmptyFor(ObservationValueType.NUMBER))
    assertTrue(OrderFlowInputValue(textValue = "abc").isEmptyFor(ObservationValueType.NUMBER))
    assertFalse(OrderFlowInputValue(textValue = "0").isEmptyFor(ObservationValueType.NUMBER))
    assertFalse(OrderFlowInputValue(textValue = "-12.5").isEmptyFor(ObservationValueType.NUMBER))
    assertFalse(OrderFlowInputValue(textValue = "22K").isEmptyFor(ObservationValueType.NUMBER))
    assertFalse(OrderFlowInputValue(textValue = "\u22126.8K").isEmptyFor(ObservationValueType.NUMBER))

    assertTrue(OrderFlowInputValue(textValue = "   ").isEmptyFor(ObservationValueType.TEXT))
    assertFalse(OrderFlowInputValue(textValue = "ok").isEmptyFor(ObservationValueType.TEXT))

    assertTrue(OrderFlowInputValue(textValue = "").isEmptyFor(ObservationValueType.CHOICE))
    assertFalse(OrderFlowInputValue(textValue = "Bullish").isEmptyFor(ObservationValueType.CHOICE))

    assertTrue(OrderFlowInputValue(boolValue = null).isEmptyFor(ObservationValueType.YES_NO))
    assertFalse(OrderFlowInputValue(boolValue = false).isEmptyFor(ObservationValueType.YES_NO))
    assertFalse(OrderFlowInputValue(boolValue = true).isEmptyFor(ObservationValueType.YES_NO))
  }

  @Test
  fun choicesCodec_andDraftAdapter_roundTripCleanly() {
    val choices = listOf("Low", "Medium", "High")
    val encoded = ObservationChoicesCodec.encode(choices)
    assertEquals(choices, ObservationChoicesCodec.decode(encoded))
    assertEquals(emptyList<String>(), ObservationChoicesCodec.decode(null))
    assertEquals(emptyList<String>(), ObservationChoicesCodec.decode("not json"))

    val draft = TradeDraftDto(
      tradeDateMillis = 1_700_000_000_000L,
      instrument = "NQ",
      isCvdEntryOverridden = true,
      isCvdExitOverridden = false,
      isCvdDirectionOverridden = true,
      orderFlowValues = mapOf(
        OrderFlowFieldCatalog.KEY_FOOTPRINT_CHART_SOURCE to OrderFlowDraftValue(textValue = "CoinGlass"),
        OrderFlowFieldCatalog.KEY_FOOTPRINT_NOTES to OrderFlowDraftValue(textValue = "Absorption at low"),
        OrderFlowFieldCatalog.KEY_CVD_AT_ENTRY to OrderFlowDraftValue(textValue = "12500"),
        "interp_order_flow_bias" to OrderFlowDraftValue(
          textValue = "Bullish",
          note = "manual note",
          source = ObservationSource.USER.name,
        ),
      ),
      flowItems = listOf(
        TradeFlowItemDraftDto(
          id = "flow-1",
          tradeId = "trade-1",
          itemType = "FOOTPRINT_CANDLE",
          sortOrder = 0,
          dataJson = "{\"volume\":22000,\"volume_approx\":true,\"delta\":-6800}",
          source = "USER",
          updatedAt = 1_700_000_000_123L,
        ),
      ),
    )
    val json = TradeDraftJsonAdapter.toJson(draft)
    val restored = TradeDraftJsonAdapter.fromJson(json)
    assertEquals(draft, restored)
  }
}
