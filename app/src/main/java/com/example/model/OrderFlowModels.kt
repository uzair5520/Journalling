package com.example.model

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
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
  BOOKMAP(
    labelRes = R.string.order_flow_section_bookmap,
    letterCode = "E",
    defaultKind = ObservationKind.OBSERVED,
  ),
  INTERPRETATION(
    labelRes = R.string.order_flow_section_interpretation,
    letterCode = "F",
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

@Immutable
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

@Immutable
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

@Immutable
data class BuiltInObservationField(
  val key: String,
  val section: ObservationSection,
  val kind: ObservationKind,
  val valueType: ObservationValueType,
  @StringRes val labelRes: Int,
  val choices: List<String> = emptyList(),
  val multiline: Boolean = false,
)

@Immutable
data class OrderFlowInputValue(
  val textValue: String = "",
  val boolValue: Boolean? = null,
  val note: String? = null,
  val source: ObservationSource = ObservationSource.USER,
) {
  fun isEmptyFor(valueType: ObservationValueType): Boolean = when (valueType) {
    ObservationValueType.NUMBER -> OrderFlowNumberParser.parseDecimal(textValue) == null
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
  const val KEY_FOOTPRINT_CHART_SOURCE = "footprint_chart_source"
  const val KEY_FOOTPRINT_CHART_SCOPE = "footprint_chart_scope"
  const val KEY_FOOTPRINT_CHART_TIMEFRAME = "footprint_chart_timeframe"
  const val KEY_FOOTPRINT_CHART_TIMEZONE = "footprint_chart_timezone"
  const val KEY_FOOTPRINT_NAKED_POC_LEVELS = "footprint_naked_poc_levels"
  const val KEY_FOOTPRINT_NOTES = "footprint_notes"

  const val KEY_CVD_AT_ENTRY = "cvd_at_entry"
  const val KEY_CVD_AT_EXIT = "cvd_at_exit"
  const val KEY_CVD_DIRECTION = "cvd_direction"
  const val KEY_CVD_TYPE = "cvd_type"
  const val KEY_CVD_DELTA_DIVERGENCE = "cvd_delta_divergence"
  const val KEY_CVD_PRICE_CVD_DIVERGENCE = "cvd_price_cvd_divergence"
  const val KEY_CVD_DELTA_CONFIRMATION = "cvd_delta_confirmation"
  const val KEY_CVD_ABSORPTION_SEEN = "cvd_absorption_seen"
  const val KEY_CVD_DIVERGENCE_PRICE_1 = "cvd_divergence_price_1"
  const val KEY_CVD_DIVERGENCE_PRICE_2 = "cvd_divergence_price_2"
  const val KEY_CVD_NOTES = "cvd_notes"
  const val KEY_LIQUIDITY_NOTES = "liquidity_notes"

  const val KEY_BOOKMAP_SOURCE = "bookmap_source"
  const val KEY_BOOKMAP_VENUE = "bookmap_venue"
  const val KEY_BOOKMAP_WINDOW = "bookmap_window"
  const val KEY_BOOKMAP_PRICE_AT_ENTRY = "bookmap_price_at_entry"
  const val KEY_BOOKMAP_BID_DEPTH_1PCT = "bookmap_bid_depth_1pct"
  const val KEY_BOOKMAP_ASK_DEPTH_1PCT = "bookmap_ask_depth_1pct"
  const val KEY_BOOKMAP_BOOK_IMBALANCE_PCT = "bookmap_book_imbalance_pct"
  const val KEY_BOOKMAP_LARGEST_BID_WALL = "bookmap_largest_bid_wall"
  const val KEY_BOOKMAP_LARGEST_ASK_WALL = "bookmap_largest_ask_wall"
  const val KEY_BOOKMAP_WALL_IMBALANCE = "bookmap_wall_imbalance"
  const val KEY_BOOKMAP_CUM_NET_WALLS = "bookmap_cum_net_walls"
  const val KEY_BOOKMAP_LARGE_TRADE_NET_FLOW = "bookmap_large_trade_net_flow"
  const val KEY_BOOKMAP_WALL_PULLED_BEFORE_TOUCH = "bookmap_wall_pulled_before_touch"
  const val KEY_BOOKMAP_ICEBERG_SEEN = "bookmap_iceberg_seen"
  const val KEY_BOOKMAP_ABSORPTION_AT_WALL = "bookmap_absorption_at_wall"
  const val KEY_BOOKMAP_SPOOF_SUSPECTED = "bookmap_spoof_suspected"
  const val KEY_BOOKMAP_LARGE_ORDERS_AGAINST_MOVE = "bookmap_large_orders_against_move"
  const val KEY_BOOKMAP_STOP_RUN_BEFORE_ENTRY = "bookmap_stop_run_before_entry"
  const val KEY_BOOKMAP_THIN_BOOK_ABOVE = "bookmap_thin_book_above"
  const val KEY_BOOKMAP_THIN_BOOK_BELOW = "bookmap_thin_book_below"
  const val KEY_BOOKMAP_HEATMAP_INTENSITY = "bookmap_heatmap_intensity"
  const val KEY_BOOKMAP_NOTES = "bookmap_notes"

  val BOOKMAP_SOURCE_CHOICES: List<String> = listOf(
    "Bookmap app",
    "CoinGlass order book heatmap",
    "Other",
  )

  val BOOKMAP_HEATMAP_INTENSITY_CHOICES: List<String> = listOf(
    "Low",
    "Medium",
    "High",
  )

  fun isFootprintDraftKey(key: String): Boolean =
    key == KEY_FOOTPRINT_CHART_SCOPE ||
      key == KEY_FOOTPRINT_CHART_TIMEFRAME ||
      key == KEY_FOOTPRINT_NAKED_POC_LEVELS

  fun isBookmapDraftKey(key: String): Boolean =
    key.startsWith("pack_bm_")

  val builtInFields: List<BuiltInObservationField> = listOf(
    // A. Footprint chart metadata & trade-level observations (Observed)
    BuiltInObservationField(
      key = KEY_FOOTPRINT_CHART_SOURCE,
      section = ObservationSection.FOOTPRINT,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.CHOICE,
      labelRes = R.string.of_fp_chart_source,
      choices = FootprintChartSource.entries.map { it.wireValue },
    ),
    BuiltInObservationField(
      key = KEY_FOOTPRINT_CHART_SCOPE,
      section = ObservationSection.FOOTPRINT,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.TEXT,
      labelRes = R.string.of_fp_chart_scope,
    ),
    BuiltInObservationField(
      key = KEY_FOOTPRINT_CHART_TIMEFRAME,
      section = ObservationSection.FOOTPRINT,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.TEXT,
      labelRes = R.string.of_fp_chart_timeframe,
    ),
    BuiltInObservationField(
      key = KEY_FOOTPRINT_CHART_TIMEZONE,
      section = ObservationSection.FOOTPRINT,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.TEXT,
      labelRes = R.string.of_fp_chart_timezone,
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
      key = KEY_FOOTPRINT_NAKED_POC_LEVELS,
      section = ObservationSection.FOOTPRINT,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.TEXT,
      labelRes = R.string.of_footprint_naked_poc_levels,
    ),
    BuiltInObservationField(
      key = KEY_FOOTPRINT_NOTES,
      section = ObservationSection.FOOTPRINT,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.TEXT,
      labelRes = R.string.of_field_notes,
      multiline = true,
    ),

    // B. CVD (Observed)
    BuiltInObservationField(
      key = KEY_CVD_AT_ENTRY,
      section = ObservationSection.CVD,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.NUMBER,
      labelRes = R.string.of_cvd_at_entry,
    ),
    BuiltInObservationField(
      key = KEY_CVD_AT_EXIT,
      section = ObservationSection.CVD,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.NUMBER,
      labelRes = R.string.of_cvd_at_exit,
    ),
    BuiltInObservationField(
      key = KEY_CVD_DIRECTION,
      section = ObservationSection.CVD,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.CHOICE,
      labelRes = R.string.of_cvd_direction,
      choices = CvdDirection.entries.map { it.wireValue },
    ),
    BuiltInObservationField(
      key = KEY_CVD_TYPE,
      section = ObservationSection.CVD,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.CHOICE,
      labelRes = R.string.of_cvd_type,
      choices = CvdType.entries.map { it.wireValue },
    ),
    BuiltInObservationField(
      key = KEY_CVD_DELTA_DIVERGENCE,
      section = ObservationSection.CVD,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.YES_NO,
      labelRes = R.string.of_cvd_delta_divergence,
    ),
    BuiltInObservationField(
      key = KEY_CVD_PRICE_CVD_DIVERGENCE,
      section = ObservationSection.CVD,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.YES_NO,
      labelRes = R.string.of_cvd_price_cvd_divergence,
    ),
    BuiltInObservationField(
      key = KEY_CVD_DELTA_CONFIRMATION,
      section = ObservationSection.CVD,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.YES_NO,
      labelRes = R.string.of_cvd_delta_confirmation,
    ),
    BuiltInObservationField(
      key = KEY_CVD_ABSORPTION_SEEN,
      section = ObservationSection.CVD,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.YES_NO,
      labelRes = R.string.of_cvd_absorption_seen,
    ),
    BuiltInObservationField(
      key = KEY_CVD_DIVERGENCE_PRICE_1,
      section = ObservationSection.CVD,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.NUMBER,
      labelRes = R.string.of_cvd_divergence_price_1,
    ),
    BuiltInObservationField(
      key = KEY_CVD_DIVERGENCE_PRICE_2,
      section = ObservationSection.CVD,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.NUMBER,
      labelRes = R.string.of_cvd_divergence_price_2,
    ),
    BuiltInObservationField(
      key = KEY_CVD_NOTES,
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

    // E. Bookmap and orders (Observed)
    BuiltInObservationField(
      key = KEY_BOOKMAP_SOURCE,
      section = ObservationSection.BOOKMAP,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.CHOICE,
      labelRes = R.string.of_bm_source,
      choices = BOOKMAP_SOURCE_CHOICES,
    ),
    BuiltInObservationField(
      key = KEY_BOOKMAP_VENUE,
      section = ObservationSection.BOOKMAP,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.TEXT,
      labelRes = R.string.of_bm_venue,
    ),
    BuiltInObservationField(
      key = KEY_BOOKMAP_WINDOW,
      section = ObservationSection.BOOKMAP,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.TEXT,
      labelRes = R.string.of_bm_window,
    ),
    BuiltInObservationField(
      key = KEY_BOOKMAP_PRICE_AT_ENTRY,
      section = ObservationSection.BOOKMAP,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.NUMBER,
      labelRes = R.string.of_bm_price_at_entry,
    ),
    BuiltInObservationField(
      key = KEY_BOOKMAP_BID_DEPTH_1PCT,
      section = ObservationSection.BOOKMAP,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.NUMBER,
      labelRes = R.string.of_bm_bid_depth_1pct,
    ),
    BuiltInObservationField(
      key = KEY_BOOKMAP_ASK_DEPTH_1PCT,
      section = ObservationSection.BOOKMAP,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.NUMBER,
      labelRes = R.string.of_bm_ask_depth_1pct,
    ),
    BuiltInObservationField(
      key = KEY_BOOKMAP_BOOK_IMBALANCE_PCT,
      section = ObservationSection.BOOKMAP,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.NUMBER,
      labelRes = R.string.of_bm_book_imbalance_pct,
    ),
    BuiltInObservationField(
      key = KEY_BOOKMAP_LARGEST_BID_WALL,
      section = ObservationSection.BOOKMAP,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.NUMBER,
      labelRes = R.string.of_bm_largest_bid_wall,
    ),
    BuiltInObservationField(
      key = KEY_BOOKMAP_LARGEST_ASK_WALL,
      section = ObservationSection.BOOKMAP,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.NUMBER,
      labelRes = R.string.of_bm_largest_ask_wall,
    ),
    BuiltInObservationField(
      key = KEY_BOOKMAP_WALL_IMBALANCE,
      section = ObservationSection.BOOKMAP,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.NUMBER,
      labelRes = R.string.of_bm_wall_imbalance,
    ),
    BuiltInObservationField(
      key = KEY_BOOKMAP_CUM_NET_WALLS,
      section = ObservationSection.BOOKMAP,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.NUMBER,
      labelRes = R.string.of_bm_cum_net_walls,
    ),
    BuiltInObservationField(
      key = KEY_BOOKMAP_LARGE_TRADE_NET_FLOW,
      section = ObservationSection.BOOKMAP,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.NUMBER,
      labelRes = R.string.of_bm_large_trade_net_flow,
    ),
    BuiltInObservationField(
      key = KEY_BOOKMAP_WALL_PULLED_BEFORE_TOUCH,
      section = ObservationSection.BOOKMAP,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.YES_NO,
      labelRes = R.string.of_bm_wall_pulled_before_touch,
    ),
    BuiltInObservationField(
      key = KEY_BOOKMAP_ICEBERG_SEEN,
      section = ObservationSection.BOOKMAP,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.YES_NO,
      labelRes = R.string.of_bm_iceberg_seen,
    ),
    BuiltInObservationField(
      key = KEY_BOOKMAP_ABSORPTION_AT_WALL,
      section = ObservationSection.BOOKMAP,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.YES_NO,
      labelRes = R.string.of_bm_absorption_at_wall,
    ),
    BuiltInObservationField(
      key = KEY_BOOKMAP_SPOOF_SUSPECTED,
      section = ObservationSection.BOOKMAP,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.YES_NO,
      labelRes = R.string.of_bm_spoof_suspected,
    ),
    BuiltInObservationField(
      key = KEY_BOOKMAP_LARGE_ORDERS_AGAINST_MOVE,
      section = ObservationSection.BOOKMAP,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.YES_NO,
      labelRes = R.string.of_bm_large_orders_against_move,
    ),
    BuiltInObservationField(
      key = KEY_BOOKMAP_STOP_RUN_BEFORE_ENTRY,
      section = ObservationSection.BOOKMAP,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.YES_NO,
      labelRes = R.string.of_bm_stop_run_before_entry,
    ),
    BuiltInObservationField(
      key = KEY_BOOKMAP_THIN_BOOK_ABOVE,
      section = ObservationSection.BOOKMAP,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.YES_NO,
      labelRes = R.string.of_bm_thin_book_above,
    ),
    BuiltInObservationField(
      key = KEY_BOOKMAP_THIN_BOOK_BELOW,
      section = ObservationSection.BOOKMAP,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.YES_NO,
      labelRes = R.string.of_bm_thin_book_below,
    ),
    BuiltInObservationField(
      key = KEY_BOOKMAP_HEATMAP_INTENSITY,
      section = ObservationSection.BOOKMAP,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.CHOICE,
      labelRes = R.string.of_bm_heatmap_intensity,
      choices = BOOKMAP_HEATMAP_INTENSITY_CHOICES,
    ),
    BuiltInObservationField(
      key = KEY_BOOKMAP_NOTES,
      section = ObservationSection.BOOKMAP,
      kind = ObservationKind.OBSERVED,
      valueType = ObservationValueType.TEXT,
      labelRes = R.string.of_field_notes,
      multiline = true,
    ),

    // F. My interpretation (Interpretation)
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
}
