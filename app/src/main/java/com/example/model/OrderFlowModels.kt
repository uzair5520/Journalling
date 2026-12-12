package com.example.model

import androidx.annotation.StringRes
import com.example.R
import java.math.BigDecimal
import java.util.UUID

enum class ObservationSection(
  @StringRes val labelRes: Int,
  val letterCode: String,
  val defaultKind: ObservationKind,
) {
  FOOTPRINT(
    labelRes = R.string.order_flow_section_footprint,
    letterCode = "A",
    defaultKind = ObservationKind.OBSERVED,
  ),
  CVD(
    labelRes = R.string.order_flow_section_cvd,
    letterCode = "B",
    defaultKind = ObservationKind.OBSERVED,
  ),
  VOLUME_PROFILE(
    labelRes = R.string.order_flow_section_volume_profile,
    letterCode = "C",
    defaultKind = ObservationKind.OBSERVED,
  ),
  LIQUIDITY(
    labelRes = R.string.order_flow_section_liquidity,
    letterCode = "D",
    defaultKind = ObservationKind.OBSERVED,
  ),
  INTERPRETATION(
    labelRes = R.string.order_flow_section_interpretation,
    letterCode = "E",
    defaultKind = ObservationKind.INTERPRETATION,
  ),
  ;

  companion object {
    fun fromWire(value: String?): ObservationSection? =
      entries.firstOrNull { it.name.equals(value?.trim(), ignoreCase = true) }
  }
}

enum class ObservationKind {
  OBSERVED,
  INTERPRETATION,
  ;

  companion object {
    fun fromWire(value: String?, fallback: ObservationKind = OBSERVED): ObservationKind =
      entries.firstOrNull { it.name.equals(value?.trim(), ignoreCase = true) } ?: fallback
  }
}

enum class ObservationValueType(
  @StringRes val labelRes: Int,
) {
  NUMBER(R.string.order_flow_type_number),
  TEXT(R.string.order_flow_type_text),
  YES_NO(R.string.order_flow_type_yes_no),
  CHOICE(R.string.order_flow_type_choice),
  ;

  companion object {
    fun fromWire(value: String?): ObservationValueType =
      entries.firstOrNull { it.name.equals(value?.trim(), ignoreCase = true) } ?: TEXT
  }
}

enum class ObservationSource {
  USER,
  AI_ACCEPTED,
  ;

  companion object {
    fun fromWire(value: String?): ObservationSource =
      entries.firstOrNull { it.name.equals(value?.trim(), ignoreCase = true) } ?: USER
  }
}

data class TradeObservation(
  val id: String = UUID.randomUUID().toString(),
  val tradeId: String,
  val section: ObservationSection,
  val fieldKey: String,
  val kind: ObservationKind,
  val valueText: String? = null,
  val valueNum: BigDecimal? = null,
  val valueBool: Boolean? = null,
  val note: String? = null,
  val source: ObservationSource = ObservationSource.USER,
  val updatedAt: Long = System.currentTimeMillis(),
  val isDeleted: Boolean = false,
)

data class ObservationFieldDef(
  val id: String = UUID.randomUUID().toString(),
  val section: ObservationSection,
  val key: String,
  val label: String,
  val valueType: ObservationValueType,
  val kind: ObservationKind,
  val choices: List<String> = emptyList(),
  val sortOrder: Int = 0,
  val updatedAt: Long = System.currentTimeMillis(),
  val isDeleted: Boolean = false,
)

data class BuiltInObservationField(
  val key: String,
  val section: ObservationSection,
  val kind: ObservationKind,
  val valueType: ObservationValueType,
  @StringRes val labelRes: Int,
  val choices: List<String> = emptyList(),
  val multiline: Boolean = false,
)

data class OrderFlowInputValue(
  val textValue: String = "",
  val boolValue: Boolean? = null,
  val note: String? = null,
  val source: ObservationSource = ObservationSource.USER,
) {
  fun isEmptyFor(valueType: ObservationValueType): Boolean = when (valueType) {
    ObservationValueType.NUMBER -> TradeCalculator.parseDecimal(textValue) == null
    ObservationValueType.TEXT, ObservationValueType.CHOICE -> textValue.trim().isEmpty()
    ObservationValueType.YES_NO -> boolValue == null
  }
}

enum class StarterPack(
  val keyPrefix: String,
  val section: ObservationSection,
  @StringRes val titleRes: Int,
  @StringRes val subtitleRes: Int,
) {
  COINGLASS(
    keyPrefix = "pack_cg_",
    section = ObservationSection.LIQUIDITY,
    titleRes = R.string.order_flow_pack_coinglass_title,
    subtitleRes = R.string.order_flow_pack_coinglass_subtitle,
  ),
  BOOKMAP(
    keyPrefix = "pack_bm_",
    section = ObservationSection.LIQUIDITY,
    titleRes = R.string.order_flow_pack_bookmap_title,
    subtitleRes = R.string.order_flow_pack_bookmap_subtitle,
  ),
}

data class StarterPackFieldSpec(
  val key: String,
  val label: String,
  val valueType: ObservationValueType,
  val choices: List<String> = emptyList(),
)

object OrderFlowFieldCatalog {
  const val KEY_FOOTPRINT_BID_VOLUME = "footprint_bid_volume"
  const val KEY_FOOTPRINT_ASK_VOLUME = "footprint_ask_volume"
  const val KEY_FOOTPRINT_VOLUME_DELTA = "footprint_volume_delta"

  val builtInFields: List<BuiltInObservationField> = listOf(
    // A. Footprint (Observed)
    BuiltInObservationField(
      key = KEY_FOOTPRINT_BID_VOLUME,
      section = ObservationSection.FOOTPRINT,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.NUMBER,
      labelRes = R.string.of_footprint_bid_volume,
    ),
    BuiltInObservationField(
      key = KEY_FOOTPRINT_ASK_VOLUME,
      section = ObservationSection.FOOTPRINT,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.NUMBER,
      labelRes = R.string.of_footprint_ask_volume,
    ),
    BuiltInObservationField(
      key = KEY_FOOTPRINT_VOLUME_DELTA,
      section = ObservationSection.FOOTPRINT,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.NUMBER,
      labelRes = R.string.of_footprint_volume_delta,
    ),
    BuiltInObservationField(
      key = "footprint_diagonal_imbalance",
      section = ObservationSection.FOOTPRINT,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.YES_NO,
      labelRes = R.string.of_footprint_diagonal_imbalance,
    ),
    BuiltInObservationField(
      key = "footprint_stacked_imbalance",
      section = ObservationSection.FOOTPRINT,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.YES_NO,
      labelRes = R.string.of_footprint_stacked_imbalance,
    ),
    BuiltInObservationField(
      key = "footprint_absorption",
      section = ObservationSection.FOOTPRINT,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.YES_NO,
      labelRes = R.string.of_footprint_absorption,
    ),
    BuiltInObservationField(
      key = "footprint_exhaustion",
      section = ObservationSection.FOOTPRINT,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.YES_NO,
      labelRes = R.string.of_footprint_exhaustion,
    ),
    BuiltInObservationField(
      key = "footprint_initiative_buying",
      section = ObservationSection.FOOTPRINT,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.YES_NO,
      labelRes = R.string.of_footprint_initiative_buying,
    ),
    BuiltInObservationField(
      key = "footprint_initiative_selling",
      section = ObservationSection.FOOTPRINT,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.YES_NO,
      labelRes = R.string.of_footprint_initiative_selling,
    ),
    BuiltInObservationField(
      key = "footprint_aggressive_buying",
      section = ObservationSection.FOOTPRINT,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.YES_NO,
      labelRes = R.string.of_footprint_aggressive_buying,
    ),
    BuiltInObservationField(
      key = "footprint_aggressive_selling",
      section = ObservationSection.FOOTPRINT,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.YES_NO,
      labelRes = R.string.of_footprint_aggressive_selling,
    ),
    BuiltInObservationField(
      key = "footprint_notes",
      section = ObservationSection.FOOTPRINT,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.TEXT,
      labelRes = R.string.of_field_notes,
      multiline = true,
    ),

    // B. CVD (Observed)
    BuiltInObservationField(
      key = "cvd_at_entry",
      section = ObservationSection.CVD,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.NUMBER,
      labelRes = R.string.of_cvd_at_entry,
    ),
    BuiltInObservationField(
      key = "cvd_at_exit",
      section = ObservationSection.CVD,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.NUMBER,
      labelRes = R.string.of_cvd_at_exit,
    ),
    BuiltInObservationField(
      key = "cvd_direction",
      section = ObservationSection.CVD,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.CHOICE,
      labelRes = R.string.of_cvd_direction,
      choices = listOf("Rising", "Falling", "Flat"),
    ),
    BuiltInObservationField(
      key = "cvd_delta_divergence",
      section = ObservationSection.CVD,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.YES_NO,
      labelRes = R.string.of_cvd_delta_divergence,
    ),
    BuiltInObservationField(
      key = "cvd_price_cvd_divergence",
      section = ObservationSection.CVD,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.YES_NO,
      labelRes = R.string.of_cvd_price_cvd_divergence,
    ),
    BuiltInObservationField(
      key = "cvd_delta_confirmation",
      section = ObservationSection.CVD,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.YES_NO,
      labelRes = R.string.of_cvd_delta_confirmation,
    ),
    BuiltInObservationField(
      key = "cvd_delta_trend",
      section = ObservationSection.CVD,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.TEXT,
      labelRes = R.string.of_cvd_delta_trend,
    ),
    BuiltInObservationField(
      key = "cvd_session_reset_baseline",
      section = ObservationSection.CVD,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.TEXT,
      labelRes = R.string.of_cvd_session_reset_baseline,
    ),
    BuiltInObservationField(
      key = "cvd_notes",
      section = ObservationSection.CVD,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.TEXT,
      labelRes = R.string.of_field_notes,
      multiline = true,
    ),

    // C. Volume profile (Observed)
    BuiltInObservationField(
      key = "vp_poc",
      section = ObservationSection.VOLUME_PROFILE,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.NUMBER,
      labelRes = R.string.of_vp_poc,
    ),
    BuiltInObservationField(
      key = "vp_vah",
      section = ObservationSection.VOLUME_PROFILE,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.NUMBER,
      labelRes = R.string.of_vp_vah,
    ),
    BuiltInObservationField(
      key = "vp_val",
      section = ObservationSection.VOLUME_PROFILE,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.NUMBER,
      labelRes = R.string.of_vp_val,
    ),
    BuiltInObservationField(
      key = "vp_hvn_levels",
      section = ObservationSection.VOLUME_PROFILE,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.TEXT,
      labelRes = R.string.of_vp_hvn_levels,
    ),
    BuiltInObservationField(
      key = "vp_lvn_levels",
      section = ObservationSection.VOLUME_PROFILE,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.TEXT,
      labelRes = R.string.of_vp_lvn_levels,
    ),
    BuiltInObservationField(
      key = "vp_developing_poc_va",
      section = ObservationSection.VOLUME_PROFILE,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.TEXT,
      labelRes = R.string.of_vp_developing_poc_va,
    ),
    BuiltInObservationField(
      key = "vp_naked_poc",
      section = ObservationSection.VOLUME_PROFILE,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.TEXT,
      labelRes = R.string.of_vp_naked_poc,
    ),
    BuiltInObservationField(
      key = "vp_profile_type",
      section = ObservationSection.VOLUME_PROFILE,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.CHOICE,
      labelRes = R.string.of_vp_profile_type,
      choices = listOf("Session", "Composite"),
    ),
    BuiltInObservationField(
      key = "vp_notes",
      section = ObservationSection.VOLUME_PROFILE,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.TEXT,
      labelRes = R.string.of_field_notes,
      multiline = true,
    ),

    // D. Liquidity and depth (Observed)
    BuiltInObservationField(
      key = "liquidity_buy_side",
      section = ObservationSection.LIQUIDITY,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.TEXT,
      labelRes = R.string.of_liquidity_buy_side,
    ),
    BuiltInObservationField(
      key = "liquidity_sell_side",
      section = ObservationSection.LIQUIDITY,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.TEXT,
      labelRes = R.string.of_liquidity_sell_side,
    ),
    BuiltInObservationField(
      key = "liquidity_absorption_zones",
      section = ObservationSection.LIQUIDITY,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.TEXT,
      labelRes = R.string.of_liquidity_absorption_zones,
    ),
    BuiltInObservationField(
      key = "liquidity_sweep",
      section = ObservationSection.LIQUIDITY,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.YES_NO,
      labelRes = R.string.of_liquidity_sweep,
    ),
    BuiltInObservationField(
      key = "liquidity_order_book_imbalance",
      section = ObservationSection.LIQUIDITY,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.YES_NO,
      labelRes = R.string.of_liquidity_order_book_imbalance,
    ),
    BuiltInObservationField(
      key = "liquidity_replenishment",
      section = ObservationSection.LIQUIDITY,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.YES_NO,
      labelRes = R.string.of_liquidity_replenishment,
    ),
    BuiltInObservationField(
      key = "liquidity_withdrawal",
      section = ObservationSection.LIQUIDITY,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.YES_NO,
      labelRes = R.string.of_liquidity_withdrawal,
    ),
    BuiltInObservationField(
      key = "liquidity_dom_observations",
      section = ObservationSection.LIQUIDITY,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.TEXT,
      labelRes = R.string.of_liquidity_dom_observations,
      multiline = true,
    ),
    BuiltInObservationField(
      key = "liquidity_notes",
      section = ObservationSection.LIQUIDITY,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.TEXT,
      labelRes = R.string.of_field_notes,
      multiline = true,
    ),

    // E. My interpretation (Interpretation)
    BuiltInObservationField(
      key = "interp_order_flow_bias",
      section = ObservationSection.INTERPRETATION,
      kind = ObservationKind.INTERPRETATION,
      valueType = ObservationValueType.CHOICE,
      labelRes = R.string.of_interp_order_flow_bias,
      choices = listOf("Bullish", "Bearish", "Neutral"),
    ),
    BuiltInObservationField(
      key = "interp_signal_status",
      section = ObservationSection.INTERPRETATION,
      kind = ObservationKind.INTERPRETATION,
      valueType = ObservationValueType.CHOICE,
      labelRes = R.string.of_interp_signal_status,
      choices = listOf("Confirmed", "Unconfirmed"),
    ),
    BuiltInObservationField(
      key = "interp_conflicting_signals",
      section = ObservationSection.INTERPRETATION,
      kind = ObservationKind.INTERPRETATION,
      valueType = ObservationValueType.YES_NO,
      labelRes = R.string.of_interp_conflicting_signals,
    ),
    BuiltInObservationField(
      key = "interp_entry_confirmation",
      section = ObservationSection.INTERPRETATION,
      kind = ObservationKind.INTERPRETATION,
      valueType = ObservationValueType.TEXT,
      labelRes = R.string.of_interp_entry_confirmation,
      multiline = true,
    ),
    BuiltInObservationField(
      key = "interp_post_trade_observation",
      section = ObservationSection.INTERPRETATION,
      kind = ObservationKind.INTERPRETATION,
      valueType = ObservationValueType.TEXT,
      labelRes = R.string.of_interp_post_trade_observation,
      multiline = true,
    ),
  )

  val builtInByKey: Map<String, BuiltInObservationField> =
    builtInFields.associateBy { it.key }

  val builtInBySection: Map<ObservationSection, List<BuiltInObservationField>> =
    builtInFields.groupBy { it.section }

  val coinGlassPackSpecs: List<StarterPackFieldSpec> = listOf(
    StarterPackFieldSpec("pack_cg_open_interest_at_entry", "Open interest at entry", ObservationValueType.NUMBER),
    StarterPackFieldSpec("pack_cg_oi_change_pct", "OI change %", ObservationValueType.NUMBER),
    StarterPackFieldSpec("pack_cg_funding_rate_pct", "Funding rate %", ObservationValueType.NUMBER),
    StarterPackFieldSpec("pack_cg_long_short_ratio", "Long/short ratio", ObservationValueType.NUMBER),
    StarterPackFieldSpec("pack_cg_taker_buy_sell_ratio", "Taker buy/sell ratio", ObservationValueType.NUMBER),
    StarterPackFieldSpec("pack_cg_liquidation_cluster_above", "Liquidation cluster above", ObservationValueType.NUMBER),
    StarterPackFieldSpec("pack_cg_liquidation_cluster_below", "Liquidation cluster below", ObservationValueType.NUMBER),
    StarterPackFieldSpec("pack_cg_long_liquidations_usd", "Long liquidations $", ObservationValueType.NUMBER),
    StarterPackFieldSpec("pack_cg_short_liquidations_usd", "Short liquidations $", ObservationValueType.NUMBER),
    StarterPackFieldSpec("pack_cg_spot_futures_cvd_divergence", "Spot vs futures CVD divergence", ObservationValueType.YES_NO),
    StarterPackFieldSpec("pack_cg_heatmap_note", "Heatmap note", ObservationValueType.TEXT),
  )

  val bookmapPackSpecs: List<StarterPackFieldSpec> = listOf(
    StarterPackFieldSpec("pack_bm_resting_bid_wall_price", "Resting bid wall price", ObservationValueType.NUMBER),
    StarterPackFieldSpec("pack_bm_resting_bid_wall_size", "Resting bid wall size", ObservationValueType.NUMBER),
    StarterPackFieldSpec("pack_bm_resting_ask_wall_price", "Resting ask wall price", ObservationValueType.NUMBER),
    StarterPackFieldSpec("pack_bm_resting_ask_wall_size", "Resting ask wall size", ObservationValueType.NUMBER),
    StarterPackFieldSpec("pack_bm_wall_pulled_or_spoofed", "Wall pulled or spoofed", ObservationValueType.YES_NO),
    StarterPackFieldSpec("pack_bm_iceberg_seen", "Iceberg seen", ObservationValueType.YES_NO),
    StarterPackFieldSpec("pack_bm_large_order_bubble_size", "Large order bubble size", ObservationValueType.NUMBER),
    StarterPackFieldSpec(
      "pack_bm_heatmap_intensity",
      "Heatmap intensity at level",
      ObservationValueType.CHOICE,
      choices = listOf("Low", "Medium", "High"),
    ),
    StarterPackFieldSpec("pack_bm_note", "Note", ObservationValueType.TEXT),
  )

  fun starterPackDefs(
    pack: StarterPack,
    startingSortOrder: Int,
    nowMillis: Long = System.currentTimeMillis(),
  ): List<ObservationFieldDef> {
    val specs = when (pack) {
      StarterPack.COINGLASS -> coinGlassPackSpecs
      StarterPack.BOOKMAP -> bookmapPackSpecs
    }
    return specs.mapIndexed { index, spec ->
      ObservationFieldDef(
        id = UUID.randomUUID().toString(),
        section = pack.section,
        key = spec.key,
        label = spec.label,
        valueType = spec.valueType,
        kind = pack.section.defaultKind,
        choices = spec.choices,
        sortOrder = startingSortOrder + index,
        updatedAt = nowMillis,
        isDeleted = false,
      )
    }
  }

  fun newCustomFieldKey(): String =
    "custom_${UUID.randomUUID().toString().replace("-", "").take(8)}"

  fun suggestedFootprintDelta(bidRaw: String?, askRaw: String?): BigDecimal? {
    val bid = TradeCalculator.parseDecimal(bidRaw) ?: return null
    val ask = TradeCalculator.parseDecimal(askRaw) ?: return null
    val diff = ask.subtract(bid).stripTrailingZeros()
    return if (diff.compareTo(BigDecimal.ZERO) == 0) BigDecimal.ZERO else diff
  }
}
