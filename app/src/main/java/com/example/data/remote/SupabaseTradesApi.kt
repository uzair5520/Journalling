package com.example.data.remote

import com.example.model.AssetClass
import com.example.model.KARACHI_ZONE_ID
import com.example.model.PlanFollowed
import com.example.model.Trade
import com.example.model.TradeDirection
import com.example.model.TradeGrade
import com.example.model.TradeOutcome
import com.example.model.TradeStatus
import com.example.model.TradingSession
import com.example.model.WouldRetake
import com.squareup.moshi.JsonAdapter
import com.squareup.moshi.JsonDataException
import com.squareup.moshi.JsonReader
import com.squareup.moshi.JsonWriter
import com.squareup.moshi.Moshi
import okio.Buffer
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Query
import java.math.BigDecimal

private const val TRADES_SELECT_COLUMNS =
  "id,user_id,updated_at,is_deleted,trade_code,trade_date_millis,timezone,account,instrument," +
    "broker,asset_class,direction,session,in_kill_zone,status,strategy,setup,entry_price," +
    "exit_price,stop_loss,take_profit,size,point_value,entry_time_millis,exit_time_millis," +
    "fees,slippage,account_size,gross_pnl,net_pnl,initial_risk,planned_rr,realised_r," +
    "return_pct,outcome,outcome_manual,pnl_is_manual,pre_trade_emotion,during_trade_emotion," +
    "confidence,patience,focus,stress,energy,emotional_trigger,plan_confirmed," +
    "market_prep_done,setup_valid,sizing_discipline,sl_adherence,rule_violation,fomo," +
    "revenge_trading,overtrading,execution_notes,mistakes,mistake_impact," +
    "daily_risk_limit_status,post_trade_emotion,plan_followed,would_retake,trade_grade," +
    "overall_review,did_well,would_change,mistakes_root_cause,lessons_next_action," +
    "setup_quality,order_flow_confidence,execution_quality,discipline,scorecard_comments"

interface SupabaseTradesApi {
  @GET("rest/v1/trades")
  suspend fun fetchTrades(
    @Header("apikey") apiKey: String,
    @Header("Authorization") authorization: String,
    @Query("select") select: String = TRADES_SELECT_COLUMNS,
    @Query("order") order: String = "updated_at.asc",
  ): Response<List<RemoteTradeDto>>

  @POST("rest/v1/trades")
  suspend fun upsertTrades(
    @Header("apikey") apiKey: String,
    @Header("Authorization") authorization: String,
    @Header("Prefer") prefer: String = "resolution=merge-duplicates,return=minimal",
    @Query("on_conflict") onConflict: String = "id",
    @Body trades: List<RemoteTradeDto>,
  ): Response<Unit>
}

fun buildTradesMoshi(base: Moshi): Moshi =
  base.newBuilder()
    .add(RemoteTradeDto::class.java, RemoteTradeDtoJsonAdapter.nullSafe())
    .build()

data class RemoteTradeDto(
  val id: String,
  val user_id: String,
  val updated_at: Long,
  val is_deleted: Boolean = false,
  val trade_code: String? = null,
  val trade_date_millis: Long,
  val timezone: String? = KARACHI_ZONE_ID,
  val account: String? = null,
  val instrument: String,
  val broker: String? = null,
  val asset_class: String? = null,
  val direction: String? = TradeDirection.LONG.name,
  val session: String? = null,
  val in_kill_zone: Boolean? = false,
  val status: String? = TradeStatus.PLANNED.name,
  val strategy: String? = null,
  val setup: String? = null,
  val entry_price: BigDecimal? = null,
  val exit_price: BigDecimal? = null,
  val stop_loss: BigDecimal? = null,
  val take_profit: BigDecimal? = null,
  val size: BigDecimal? = null,
  val point_value: BigDecimal? = BigDecimal.ONE,
  val entry_time_millis: Long? = null,
  val exit_time_millis: Long? = null,
  val fees: BigDecimal? = BigDecimal.ZERO,
  val slippage: BigDecimal? = null,
  val account_size: BigDecimal? = null,
  val gross_pnl: BigDecimal? = null,
  val net_pnl: BigDecimal? = null,
  val initial_risk: BigDecimal? = null,
  val planned_rr: BigDecimal? = null,
  val realised_r: BigDecimal? = null,
  val return_pct: BigDecimal? = null,
  val outcome: String? = null,
  val outcome_manual: Boolean? = false,
  val pnl_is_manual: Boolean? = false,
  val pre_trade_emotion: String? = null,
  val during_trade_emotion: String? = "",
  val confidence: Int? = null,
  val patience: Int? = null,
  val focus: Int? = null,
  val stress: Int? = null,
  val energy: Int? = null,
  val emotional_trigger: String? = "",
  val plan_confirmed: Boolean? = false,
  val market_prep_done: Boolean? = false,
  val setup_valid: Boolean? = false,
  val sizing_discipline: Boolean? = false,
  val sl_adherence: Boolean? = false,
  val rule_violation: Boolean? = false,
  val fomo: Boolean? = false,
  val revenge_trading: Boolean? = false,
  val overtrading: Boolean? = false,
  val execution_notes: String? = null,
  val mistakes: List<String>? = emptyList(),
  val mistake_impact: BigDecimal? = null,
  val daily_risk_limit_status: String? = null,
  val post_trade_emotion: String? = null,
  val plan_followed: String? = null,
  val would_retake: String? = null,
  val trade_grade: String? = null,
  val overall_review: String? = "",
  val did_well: String? = null,
  val would_change: String? = "",
  val mistakes_root_cause: String? = null,
  val lessons_next_action: String? = null,
  val setup_quality: Int? = null,
  val order_flow_confidence: Int? = null,
  val execution_quality: Int? = null,
  val discipline: Int? = null,
  val scorecard_comments: String? = "",
)

/**
 * Explicit adapter for PostgREST /rest/v1/trades:
 * - Always writes all 72 keys (including nulls for nullable columns, explicit defaults for NOT NULL
 *   text/boolean columns) so batch upserts have matching object keys and cleared nullable columns
 *   overwrite remote values.
 * - Parses numeric/string tokens into [BigDecimal] losslessly without Double rounding.
 * - Parses mistakes from either a JSON array or a JSON-encoded array string.
 */
object RemoteTradeDtoJsonAdapter : JsonAdapter<RemoteTradeDto>() {
  private val options: JsonReader.Options = JsonReader.Options.of(
    "id",
    "user_id",
    "updated_at",
    "is_deleted",
    "trade_code",
    "trade_date_millis",
    "timezone",
    "account",
    "instrument",
    "broker",
    "asset_class",
    "direction",
    "session",
    "in_kill_zone",
    "status",
    "strategy",
    "setup",
    "entry_price",
    "exit_price",
    "stop_loss",
    "take_profit",
    "size",
    "point_value",
    "entry_time_millis",
    "exit_time_millis",
    "fees",
    "slippage",
    "account_size",
    "gross_pnl",
    "net_pnl",
    "initial_risk",
    "planned_rr",
    "realised_r",
    "return_pct",
    "outcome",
    "pnl_is_manual",
    "pre_trade_emotion",
    "confidence",
    "patience",
    "plan_confirmed",
    "market_prep_done",
    "setup_valid",
    "sizing_discipline",
    "sl_adherence",
    "rule_violation",
    "fomo",
    "revenge_trading",
    "overtrading",
    "execution_notes",
    "mistakes",
    "mistake_impact",
    "daily_risk_limit_status",
    "post_trade_emotion",
    "did_well",
    "mistakes_root_cause",
    "lessons_next_action",
    "outcome_manual",
    "plan_followed",
    "would_retake",
    "trade_grade",
    "overall_review",
    "setup_quality",
    "order_flow_confidence",
    "execution_quality",
    "discipline",
    "scorecard_comments",
    "during_trade_emotion",
    "focus",
    "stress",
    "energy",
    "emotional_trigger",
    "would_change",
  )

  override fun fromJson(reader: JsonReader): RemoteTradeDto {
    var id: String? = null
    var userId: String? = null
    var updatedAt: Long? = null
    var isDeleted = false
    var tradeCode: String? = null
    var tradeDateMillis: Long? = null
    var timezone: String? = KARACHI_ZONE_ID
    var account: String? = null
    var instrument: String? = null
    var broker: String? = null
    var assetClass: String? = null
    var direction: String? = TradeDirection.LONG.name
    var session: String? = null
    var inKillZone: Boolean? = false
    var status: String? = TradeStatus.PLANNED.name
    var strategy: String? = null
    var setup: String? = null
    var entryPrice: BigDecimal? = null
    var exitPrice: BigDecimal? = null
    var stopLoss: BigDecimal? = null
    var takeProfit: BigDecimal? = null
    var size: BigDecimal? = null
    var pointValue: BigDecimal? = BigDecimal.ONE
    var entryTimeMillis: Long? = null
    var exitTimeMillis: Long? = null
    var fees: BigDecimal? = BigDecimal.ZERO
    var slippage: BigDecimal? = null
    var accountSize: BigDecimal? = null
    var grossPnl: BigDecimal? = null
    var netPnl: BigDecimal? = null
    var initialRisk: BigDecimal? = null
    var plannedRr: BigDecimal? = null
    var realisedR: BigDecimal? = null
    var returnPct: BigDecimal? = null
    var outcome: String? = null
    var pnlIsManual: Boolean? = false
    var preTradeEmotion: String? = null
    var confidence: Int? = null
    var patience: Int? = null
    var planConfirmed: Boolean? = false
    var marketPrepDone: Boolean? = false
    var setupValid: Boolean? = false
    var sizingDiscipline: Boolean? = false
    var slAdherence: Boolean? = false
    var ruleViolation: Boolean? = false
    var fomo: Boolean? = false
    var revengeTrading: Boolean? = false
    var overtrading: Boolean? = false
    var executionNotes: String? = null
    var mistakes: List<String> = emptyList()
    var mistakeImpact: BigDecimal? = null
    var dailyRiskLimitStatus: String? = null
    var postTradeEmotion: String? = null
    var didWell: String? = null
    var mistakesRootCause: String? = null
    var lessonsNextAction: String? = null
    var outcomeManual: Boolean? = false
    var planFollowed: String? = null
    var wouldRetake: String? = null
    var tradeGrade: String? = null
    var overallReview = ""
    var setupQuality: Int? = null
    var orderFlowConfidence: Int? = null
    var executionQuality: Int? = null
    var discipline: Int? = null
    var scorecardComments = ""
    var duringTradeEmotion = ""
    var focus: Int? = null
    var stress: Int? = null
    var energy: Int? = null
    var emotionalTrigger = ""
    var wouldChange = ""

    reader.beginObject()
    while (reader.hasNext()) {
      when (reader.selectName(options)) {
        0 -> id = reader.nextNullableString()
        1 -> userId = reader.nextNullableString()
        2 -> updatedAt = reader.nextNullableLong()
        3 -> isDeleted = reader.nextNullableBoolean() ?: false
        4 -> tradeCode = reader.nextNullableString()
        5 -> tradeDateMillis = reader.nextNullableLong()
        6 -> timezone = reader.nextNullableString()
        7 -> account = reader.nextNullableString()
        8 -> instrument = reader.nextNullableString()
        9 -> broker = reader.nextNullableString()
        10 -> assetClass = reader.nextNullableString()
        11 -> direction = reader.nextNullableString()
        12 -> session = reader.nextNullableString()
        13 -> inKillZone = reader.nextNullableBoolean()
        14 -> status = reader.nextNullableString()
        15 -> strategy = reader.nextNullableString()
        16 -> setup = reader.nextNullableString()
        17 -> entryPrice = reader.nextNullableBigDecimal()
        18 -> exitPrice = reader.nextNullableBigDecimal()
        19 -> stopLoss = reader.nextNullableBigDecimal()
        20 -> takeProfit = reader.nextNullableBigDecimal()
        21 -> size = reader.nextNullableBigDecimal()
        22 -> pointValue = reader.nextNullableBigDecimal()
        23 -> entryTimeMillis = reader.nextNullableLong()
        24 -> exitTimeMillis = reader.nextNullableLong()
        25 -> fees = reader.nextNullableBigDecimal()
        26 -> slippage = reader.nextNullableBigDecimal()
        27 -> accountSize = reader.nextNullableBigDecimal()
        28 -> grossPnl = reader.nextNullableBigDecimal()
        29 -> netPnl = reader.nextNullableBigDecimal()
        30 -> initialRisk = reader.nextNullableBigDecimal()
        31 -> plannedRr = reader.nextNullableBigDecimal()
        32 -> realisedR = reader.nextNullableBigDecimal()
        33 -> returnPct = reader.nextNullableBigDecimal()
        34 -> outcome = reader.nextNullableString()
        35 -> pnlIsManual = reader.nextNullableBoolean()
        36 -> preTradeEmotion = reader.nextNullableString()
        37 -> confidence = reader.nextNullableInt()
        38 -> patience = reader.nextNullableInt()
        39 -> planConfirmed = reader.nextNullableBoolean()
        40 -> marketPrepDone = reader.nextNullableBoolean()
        41 -> setupValid = reader.nextNullableBoolean()
        42 -> sizingDiscipline = reader.nextNullableBoolean()
        43 -> slAdherence = reader.nextNullableBoolean()
        44 -> ruleViolation = reader.nextNullableBoolean()
        45 -> fomo = reader.nextNullableBoolean()
        46 -> revengeTrading = reader.nextNullableBoolean()
        47 -> overtrading = reader.nextNullableBoolean()
        48 -> executionNotes = reader.nextNullableString()
        49 -> mistakes = reader.nextMistakesList()
        50 -> mistakeImpact = reader.nextNullableBigDecimal()
        51 -> dailyRiskLimitStatus = reader.nextNullableString()
        52 -> postTradeEmotion = reader.nextNullableString()
        53 -> didWell = reader.nextNullableString()
        54 -> mistakesRootCause = reader.nextNullableString()
        55 -> lessonsNextAction = reader.nextNullableString()
        56 -> outcomeManual = reader.nextNullableBoolean()
        57 -> planFollowed = reader.nextNullableString()
        58 -> wouldRetake = reader.nextNullableString()
        59 -> tradeGrade = reader.nextNullableString()
        60 -> overallReview = reader.nextNullableString().orEmpty()
        61 -> setupQuality = reader.nextNullableInt()
        62 -> orderFlowConfidence = reader.nextNullableInt()
        63 -> executionQuality = reader.nextNullableInt()
        64 -> discipline = reader.nextNullableInt()
        65 -> scorecardComments = reader.nextNullableString().orEmpty()
        66 -> duringTradeEmotion = reader.nextNullableString().orEmpty()
        67 -> focus = reader.nextNullableInt()
        68 -> stress = reader.nextNullableInt()
        69 -> energy = reader.nextNullableInt()
        70 -> emotionalTrigger = reader.nextNullableString().orEmpty()
        71 -> wouldChange = reader.nextNullableString().orEmpty()
        else -> {
          reader.skipName()
          reader.skipValue()
        }
      }
    }
    reader.endObject()

    return RemoteTradeDto(
      id = id ?: throw JsonDataException("Missing required field 'id'"),
      user_id = userId ?: "",
      updated_at = updatedAt ?: throw JsonDataException("Missing required field 'updated_at'"),
      is_deleted = isDeleted,
      trade_code = tradeCode,
      trade_date_millis = tradeDateMillis ?: updatedAt,
      timezone = timezone,
      account = account,
      instrument = instrument ?: "",
      broker = broker,
      asset_class = assetClass,
      direction = direction,
      session = session,
      in_kill_zone = inKillZone,
      status = status,
      strategy = strategy,
      setup = setup,
      entry_price = entryPrice,
      exit_price = exitPrice,
      stop_loss = stopLoss,
      take_profit = takeProfit,
      size = size,
      point_value = pointValue,
      entry_time_millis = entryTimeMillis,
      exit_time_millis = exitTimeMillis,
      fees = fees,
      slippage = slippage,
      account_size = accountSize,
      gross_pnl = grossPnl,
      net_pnl = netPnl,
      initial_risk = initialRisk,
      planned_rr = plannedRr,
      realised_r = realisedR,
      return_pct = returnPct,
      outcome = outcome,
      pnl_is_manual = pnlIsManual,
      pre_trade_emotion = preTradeEmotion,
      confidence = confidence,
      patience = patience,
      plan_confirmed = planConfirmed,
      market_prep_done = marketPrepDone,
      setup_valid = setupValid,
      sizing_discipline = sizingDiscipline,
      sl_adherence = slAdherence,
      rule_violation = ruleViolation,
      fomo = fomo,
      revenge_trading = revengeTrading,
      overtrading = overtrading,
      execution_notes = executionNotes,
      mistakes = mistakes,
      mistake_impact = mistakeImpact,
      daily_risk_limit_status = dailyRiskLimitStatus,
      post_trade_emotion = postTradeEmotion,
      did_well = didWell,
      mistakes_root_cause = mistakesRootCause,
      lessons_next_action = lessonsNextAction,
      outcome_manual = outcomeManual,
      plan_followed = planFollowed,
      would_retake = wouldRetake,
      trade_grade = tradeGrade,
      overall_review = overallReview,
      setup_quality = setupQuality,
      order_flow_confidence = orderFlowConfidence,
      execution_quality = executionQuality,
      discipline = discipline,
      scorecard_comments = scorecardComments,
      during_trade_emotion = duringTradeEmotion,
      focus = focus,
      stress = stress,
      energy = energy,
      emotional_trigger = emotionalTrigger,
      would_change = wouldChange,
    )
  }

  override fun toJson(writer: JsonWriter, value: RemoteTradeDto?) {
    if (value == null) {
      writer.nullValue()
      return
    }
    val previousSerializeNulls = writer.serializeNulls
    writer.serializeNulls = true
    try {
      writer.beginObject()
      writer.name("id").value(value.id)
      writer.name("user_id").value(value.user_id)
      writer.name("updated_at").value(value.updated_at)
      writer.name("is_deleted").value(value.is_deleted)
      writer.name("trade_code").value(value.trade_code)
      writer.name("trade_date_millis").value(value.trade_date_millis)
      writer.name("timezone").value(value.timezone)
      writer.name("account").value(value.account)
      writer.name("instrument").value(value.instrument)
      writer.name("broker").value(value.broker)
      writer.name("asset_class").value(value.asset_class)
      writer.name("direction").value(value.direction)
      writer.name("session").value(value.session)
      writer.name("in_kill_zone").value(value.in_kill_zone)
      writer.name("status").value(value.status)
      writer.name("strategy").value(value.strategy)
      writer.name("setup").value(value.setup)
      writer.writeBigDecimal("entry_price", value.entry_price)
      writer.writeBigDecimal("exit_price", value.exit_price)
      writer.writeBigDecimal("stop_loss", value.stop_loss)
      writer.writeBigDecimal("take_profit", value.take_profit)
      writer.writeBigDecimal("size", value.size)
      writer.writeBigDecimal("point_value", value.point_value)
      writer.name("entry_time_millis").value(value.entry_time_millis)
      writer.name("exit_time_millis").value(value.exit_time_millis)
      writer.writeBigDecimal("fees", value.fees)
      writer.writeBigDecimal("slippage", value.slippage)
      writer.writeBigDecimal("account_size", value.account_size)
      writer.writeBigDecimal("gross_pnl", value.gross_pnl)
      writer.writeBigDecimal("net_pnl", value.net_pnl)
      writer.writeBigDecimal("initial_risk", value.initial_risk)
      writer.writeBigDecimal("planned_rr", value.planned_rr)
      writer.writeBigDecimal("realised_r", value.realised_r)
      writer.writeBigDecimal("return_pct", value.return_pct)
      writer.name("outcome").value(value.outcome)
      writer.name("pnl_is_manual").value(value.pnl_is_manual)
      writer.name("pre_trade_emotion").value(value.pre_trade_emotion)
      writer.name("confidence").value(value.confidence)
      writer.name("patience").value(value.patience)
      writer.name("plan_confirmed").value(value.plan_confirmed)
      writer.name("market_prep_done").value(value.market_prep_done)
      writer.name("setup_valid").value(value.setup_valid)
      writer.name("sizing_discipline").value(value.sizing_discipline)
      writer.name("sl_adherence").value(value.sl_adherence)
      writer.name("rule_violation").value(value.rule_violation)
      writer.name("fomo").value(value.fomo)
      writer.name("revenge_trading").value(value.revenge_trading)
      writer.name("overtrading").value(value.overtrading)
      writer.name("execution_notes").value(value.execution_notes)
      writer.name("mistakes")
      writer.beginArray()
      value.mistakes.orEmpty().forEach { item ->
        val trimmed = item.trim()
        if (trimmed.isNotEmpty()) writer.value(trimmed)
      }
      writer.endArray()
      writer.writeBigDecimal("mistake_impact", value.mistake_impact)
      writer.name("daily_risk_limit_status").value(value.daily_risk_limit_status)
      writer.name("post_trade_emotion").value(value.post_trade_emotion)
      writer.name("did_well").value(value.did_well)
      writer.name("mistakes_root_cause").value(value.mistakes_root_cause)
      writer.name("lessons_next_action").value(value.lessons_next_action)
      writer.name("outcome_manual").value(value.outcome_manual ?: false)
      writer.name("plan_followed").value(value.plan_followed)
      writer.name("would_retake").value(value.would_retake)
      writer.name("trade_grade").value(value.trade_grade)
      writer.name("overall_review").value(value.overall_review ?: "")
      writer.name("setup_quality").value(value.setup_quality)
      writer.name("order_flow_confidence").value(value.order_flow_confidence)
      writer.name("execution_quality").value(value.execution_quality)
      writer.name("discipline").value(value.discipline)
      writer.name("scorecard_comments").value(value.scorecard_comments ?: "")
      writer.name("during_trade_emotion").value(value.during_trade_emotion ?: "")
      writer.name("focus").value(value.focus)
      writer.name("stress").value(value.stress)
      writer.name("energy").value(value.energy)
      writer.name("emotional_trigger").value(value.emotional_trigger ?: "")
      writer.name("would_change").value(value.would_change ?: "")
      writer.endObject()
    } finally {
      writer.serializeNulls = previousSerializeNulls
    }
  }

  private fun JsonWriter.writeBigDecimal(name: String, value: BigDecimal?) {
    name(name)
    if (value == null) {
      nullValue()
    } else {
      val normalized = value.stripTrailingZeros()
      value(if (normalized.compareTo(BigDecimal.ZERO) == 0) BigDecimal.ZERO else normalized)
    }
  }

  private fun JsonReader.nextNullableString(): String? = when (peek()) {
    JsonReader.Token.NULL -> nextNull()
    JsonReader.Token.STRING, JsonReader.Token.NUMBER, JsonReader.Token.BOOLEAN -> nextString()
    else -> {
      skipValue()
      null
    }
  }

  private fun JsonReader.nextNullableLong(): Long? = when (peek()) {
    JsonReader.Token.NULL -> nextNull()
    JsonReader.Token.NUMBER, JsonReader.Token.STRING ->
      runCatching { nextString().trim().toLong() }.getOrNull()
    else -> {
      skipValue()
      null
    }
  }

  private fun JsonReader.nextNullableInt(): Int? = when (peek()) {
    JsonReader.Token.NULL -> nextNull()
    JsonReader.Token.NUMBER, JsonReader.Token.STRING ->
      runCatching { nextString().trim().toInt() }.getOrNull()
    else -> {
      skipValue()
      null
    }
  }

  private fun JsonReader.nextNullableBoolean(): Boolean? = when (peek()) {
    JsonReader.Token.NULL -> nextNull()
    JsonReader.Token.BOOLEAN -> nextBoolean()
    JsonReader.Token.STRING -> nextString().trim().toBooleanStrictOrNull()
    else -> {
      skipValue()
      null
    }
  }

  private fun JsonReader.nextNullableBigDecimal(): BigDecimal? = when (peek()) {
    JsonReader.Token.NULL -> nextNull()
    JsonReader.Token.NUMBER, JsonReader.Token.STRING -> {
      val raw = nextString().trim()
      if (raw.isEmpty()) null else runCatching { BigDecimal(raw) }.getOrNull()
    }
    else -> {
      skipValue()
      null
    }
  }

  private fun JsonReader.nextMistakesList(): List<String> = when (peek()) {
    JsonReader.Token.NULL -> {
      nextNull<Unit>()
      emptyList()
    }
    JsonReader.Token.BEGIN_ARRAY -> readStringArray(this)
    JsonReader.Token.STRING -> {
      val raw = nextString().trim()
      if (raw.startsWith("[")) {
        runCatching {
          JsonReader.of(Buffer().writeUtf8(raw)).use { nested ->
            if (nested.peek() == JsonReader.Token.BEGIN_ARRAY) readStringArray(nested) else emptyList()
          }
        }.getOrDefault(emptyList())
      } else {
        emptyList()
      }
    }
    else -> {
      skipValue()
      emptyList()
    }
  }

  private fun readStringArray(reader: JsonReader): List<String> {
    val result = mutableListOf<String>()
    reader.beginArray()
    while (reader.hasNext()) {
      if (reader.peek() == JsonReader.Token.STRING || reader.peek() == JsonReader.Token.NUMBER) {
        val item = reader.nextString().trim()
        if (item.isNotEmpty()) result += item
      } else {
        reader.skipValue()
      }
    }
    reader.endArray()
    return result
  }
}

fun RemoteTradeDto.toDomain(): Trade = Trade(
  id = id,
  updatedAt = updated_at,
  isDeleted = is_deleted,
  tradeCode = trade_code,
  tradeDateMillis = trade_date_millis,
  timezone = timezone?.ifBlank { null } ?: KARACHI_ZONE_ID,
  account = account,
  instrument = instrument,
  broker = broker,
  assetClass = AssetClass.fromWire(asset_class),
  direction = TradeDirection.fromWire(direction),
  session = TradingSession.fromWire(session),
  inKillZone = in_kill_zone ?: false,
  status = TradeStatus.fromWire(status),
  strategy = strategy,
  setup = setup,
  entryPrice = entry_price,
  exitPrice = exit_price,
  stopLoss = stop_loss,
  takeProfit = take_profit,
  size = size,
  pointValue = point_value ?: BigDecimal.ONE,
  entryTimeMillis = entry_time_millis,
  exitTimeMillis = exit_time_millis,
  fees = fees ?: BigDecimal.ZERO,
  slippage = slippage,
  accountSize = account_size,
  grossPnl = gross_pnl,
  netPnl = net_pnl,
  initialRisk = initial_risk,
  plannedRr = planned_rr,
  realisedR = realised_r,
  returnPct = return_pct,
  outcome = TradeOutcome.fromWire(outcome),
  outcomeManual = outcome_manual ?: false,
  pnlIsManual = pnl_is_manual ?: false,
  preTradeEmotion = pre_trade_emotion,
  duringTradeEmotion = during_trade_emotion.orEmpty(),
  confidence = confidence?.coerceIn(1, 10),
  patience = patience?.coerceIn(1, 10),
  focus = focus?.coerceIn(1, 10),
  stress = stress?.coerceIn(1, 10),
  energy = energy?.coerceIn(1, 10),
  emotionalTrigger = emotional_trigger.orEmpty(),
  planConfirmed = plan_confirmed ?: false,
  marketPrepDone = market_prep_done ?: false,
  setupValid = setup_valid ?: false,
  sizingDiscipline = sizing_discipline ?: false,
  slAdherence = sl_adherence ?: false,
  ruleViolation = rule_violation ?: false,
  fomo = fomo ?: false,
  revengeTrading = revenge_trading ?: false,
  overtrading = overtrading ?: false,
  executionNotes = execution_notes,
  mistakes = mistakes.orEmpty(),
  mistakeImpact = mistake_impact,
  dailyRiskLimitStatus = daily_risk_limit_status,
  postTradeEmotion = post_trade_emotion,
  planFollowed = PlanFollowed.fromWire(plan_followed),
  wouldRetake = WouldRetake.fromWire(would_retake),
  tradeGrade = TradeGrade.fromWire(trade_grade),
  overallReview = overall_review.orEmpty(),
  didWell = did_well,
  wouldChange = would_change.orEmpty(),
  mistakesRootCause = mistakes_root_cause,
  lessonsNextAction = lessons_next_action,
  setupQuality = setup_quality?.coerceIn(0, 10),
  orderFlowConfidence = order_flow_confidence?.coerceIn(0, 10),
  executionQuality = execution_quality?.coerceIn(0, 10),
  discipline = discipline?.coerceIn(0, 10),
  scorecardComments = scorecard_comments.orEmpty(),
)

fun Trade.toRemoteDto(userId: String): RemoteTradeDto = RemoteTradeDto(
  id = id,
  user_id = userId,
  updated_at = updatedAt,
  is_deleted = isDeleted,
  trade_code = tradeCode?.trim()?.ifEmpty { null },
  trade_date_millis = tradeDateMillis,
  timezone = timezone.ifBlank { KARACHI_ZONE_ID },
  account = account?.trim()?.ifEmpty { null },
  instrument = instrument.trim(),
  broker = broker?.trim()?.ifEmpty { null },
  asset_class = assetClass?.name,
  direction = direction.name,
  session = session?.name,
  in_kill_zone = inKillZone,
  status = status.name,
  strategy = strategy?.trim()?.ifEmpty { null },
  setup = setup?.trim()?.ifEmpty { null },
  entry_price = entryPrice,
  exit_price = exitPrice,
  stop_loss = stopLoss,
  take_profit = takeProfit,
  size = size,
  point_value = pointValue,
  entry_time_millis = entryTimeMillis,
  exit_time_millis = exitTimeMillis,
  fees = fees,
  slippage = slippage,
  account_size = accountSize,
  gross_pnl = grossPnl,
  net_pnl = netPnl,
  initial_risk = initialRisk,
  planned_rr = plannedRr,
  realised_r = realisedR,
  return_pct = returnPct,
  outcome = outcome?.name,
  outcome_manual = outcomeManual,
  pnl_is_manual = pnlIsManual,
  pre_trade_emotion = preTradeEmotion?.trim()?.ifEmpty { null },
  during_trade_emotion = duringTradeEmotion.trim(),
  confidence = confidence?.coerceIn(1, 10),
  patience = patience?.coerceIn(1, 10),
  focus = focus?.coerceIn(1, 10),
  stress = stress?.coerceIn(1, 10),
  energy = energy?.coerceIn(1, 10),
  emotional_trigger = emotionalTrigger.trim(),
  plan_confirmed = planConfirmed,
  market_prep_done = marketPrepDone,
  setup_valid = setupValid,
  sizing_discipline = sizingDiscipline,
  sl_adherence = slAdherence,
  rule_violation = ruleViolation,
  fomo = fomo,
  revenge_trading = revengeTrading,
  overtrading = overtrading,
  execution_notes = executionNotes?.trim()?.ifEmpty { null },
  mistakes = mistakes,
  mistake_impact = mistakeImpact,
  daily_risk_limit_status = dailyRiskLimitStatus?.trim()?.ifEmpty { null },
  post_trade_emotion = postTradeEmotion?.trim()?.ifEmpty { null },
  plan_followed = planFollowed?.name,
  would_retake = wouldRetake?.name,
  trade_grade = tradeGrade?.name,
  overall_review = overallReview.trim(),
  did_well = didWell?.trim()?.ifEmpty { null },
  would_change = wouldChange.trim(),
  mistakes_root_cause = mistakesRootCause?.trim()?.ifEmpty { null },
  lessons_next_action = lessonsNextAction?.trim()?.ifEmpty { null },
  setup_quality = setupQuality?.coerceIn(0, 10),
  order_flow_confidence = orderFlowConfidence?.coerceIn(0, 10),
  execution_quality = executionQuality?.coerceIn(0, 10),
  discipline = discipline?.coerceIn(0, 10),
  scorecard_comments = scorecardComments.trim(),
)
