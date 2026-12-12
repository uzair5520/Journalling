package com.example.data.remote

import com.example.model.ObservationFieldDef
import com.example.model.ObservationKind
import com.example.model.ObservationSection
import com.example.model.ObservationSource
import com.example.model.ObservationValueType
import com.example.model.TradeFlowItem
import com.example.model.TradeFlowItemType
import com.example.model.TradeFlowSource
import com.example.model.TradeObservation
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

private const val OBSERVATION_FIELD_DEFS_SELECT_COLUMNS =
  "id,section,key,label,value_type,kind,choices,sort_order,updated_at,is_deleted"

private const val TRADE_OBSERVATIONS_SELECT_COLUMNS =
  "id,trade_id,section,field_key,kind,value_text,value_num,value_bool,note,source,updated_at,is_deleted"

private const val TRADE_FLOW_ITEMS_SELECT_COLUMNS =
  "id,trade_id,item_type,sort_order,data,source,updated_at,is_deleted"

interface SupabaseOrderFlowApi {
  @GET("rest/v1/observation_field_defs")
  suspend fun fetchFieldDefs(
    @Header("apikey") apiKey: String,
    @Header("Authorization") authorization: String,
    @Query("select") select: String = OBSERVATION_FIELD_DEFS_SELECT_COLUMNS,
    @Query("order") order: String = "updated_at.asc",
  ): Response<List<RemoteObservationFieldDefDto>>

  @POST("rest/v1/observation_field_defs")
  suspend fun upsertFieldDefs(
    @Header("apikey") apiKey: String,
    @Header("Authorization") authorization: String,
    @Header("Prefer") prefer: String = "resolution=merge-duplicates,return=minimal",
    @Query("on_conflict") onConflict: String = "id",
    @Body defs: List<RemoteObservationFieldDefDto>,
  ): Response<Unit>

  @GET("rest/v1/trade_observations")
  suspend fun fetchObservations(
    @Header("apikey") apiKey: String,
    @Header("Authorization") authorization: String,
    @Query("select") select: String = TRADE_OBSERVATIONS_SELECT_COLUMNS,
    @Query("order") order: String = "updated_at.asc",
  ): Response<List<RemoteTradeObservationDto>>

  @POST("rest/v1/trade_observations")
  suspend fun upsertObservations(
    @Header("apikey") apiKey: String,
    @Header("Authorization") authorization: String,
    @Header("Prefer") prefer: String = "resolution=merge-duplicates,return=minimal",
    @Query("on_conflict") onConflict: String = "id",
    @Body observations: List<RemoteTradeObservationDto>,
  ): Response<Unit>

  @GET("rest/v1/trade_flow_items")
  suspend fun fetchTradeFlowItems(
    @Header("apikey") apiKey: String,
    @Header("Authorization") authorization: String,
    @Query("select") select: String = TRADE_FLOW_ITEMS_SELECT_COLUMNS,
    @Query("order") order: String = "updated_at.asc",
  ): Response<List<RemoteTradeFlowItemDto>>

  @POST("rest/v1/trade_flow_items")
  suspend fun upsertTradeFlowItems(
    @Header("apikey") apiKey: String,
    @Header("Authorization") authorization: String,
    @Header("Prefer") prefer: String = "resolution=merge-duplicates,return=minimal",
    @Query("on_conflict") onConflict: String = "id",
    @Body items: List<RemoteTradeFlowItemDto>,
  ): Response<Unit>
}

fun buildOrderFlowMoshi(base: Moshi): Moshi =
  base.newBuilder()
    .add(RemoteObservationFieldDefDto::class.java, RemoteObservationFieldDefDtoJsonAdapter.nullSafe())
    .add(RemoteTradeObservationDto::class.java, RemoteTradeObservationDtoJsonAdapter.nullSafe())
    .add(RemoteTradeFlowItemDto::class.java, RemoteTradeFlowItemDtoJsonAdapter.nullSafe())
    .build()

data class RemoteObservationFieldDefDto(
  val id: String,
  val section: String,
  val key: String,
  val label: String,
  val value_type: String,
  val kind: String,
  val choices: List<String> = emptyList(),
  val sort_order: Int = 0,
  val updated_at: Long,
  val is_deleted: Boolean = false,
)

data class RemoteTradeObservationDto(
  val id: String,
  val trade_id: String,
  val section: String,
  val field_key: String,
  val kind: String,
  val value_text: String? = null,
  val value_num: BigDecimal? = null,
  val value_bool: Boolean? = null,
  val note: String? = null,
  val source: String = ObservationSource.USER.name,
  val updated_at: Long,
  val is_deleted: Boolean = false,
)

data class RemoteTradeFlowItemDto(
  val id: String,
  val trade_id: String,
  val item_type: String,
  val sort_order: Int = 0,
  val data: String = "{}",
  val source: String = TradeFlowSource.USER.name,
  val updated_at: Long,
  val is_deleted: Boolean = false,
)

object RemoteObservationFieldDefDtoJsonAdapter : JsonAdapter<RemoteObservationFieldDefDto>() {
  private val options = JsonReader.Options.of(
    "id",
    "section",
    "key",
    "label",
    "value_type",
    "kind",
    "choices",
    "sort_order",
    "updated_at",
    "is_deleted",
  )

  override fun fromJson(reader: JsonReader): RemoteObservationFieldDefDto {
    var id: String? = null
    var section: String? = null
    var key: String? = null
    var label: String? = null
    var valueType: String? = null
    var kind: String? = null
    var choices: List<String> = emptyList()
    var sortOrder = 0
    var updatedAt: Long? = null
    var isDeleted = false

    reader.beginObject()
    while (reader.hasNext()) {
      when (reader.selectName(options)) {
        0 -> id = reader.nextNullableString()
        1 -> section = reader.nextNullableString()
        2 -> key = reader.nextNullableString()
        3 -> label = reader.nextNullableString()
        4 -> valueType = reader.nextNullableString()
        5 -> kind = reader.nextNullableString()
        6 -> choices = reader.nextChoicesList()
        7 -> sortOrder = reader.nextNullableInt() ?: 0
        8 -> updatedAt = reader.nextNullableLong()
        9 -> isDeleted = reader.nextNullableBoolean() ?: false
        else -> {
          reader.skipName()
          reader.skipValue()
        }
      }
    }
    reader.endObject()

    return RemoteObservationFieldDefDto(
      id = id ?: throw JsonDataException("Missing required field 'id'"),
      section = section ?: ObservationSection.FOOTPRINT.name,
      key = key ?: "",
      label = label ?: "",
      value_type = valueType ?: ObservationValueType.TEXT.name,
      kind = kind ?: ObservationKind.OBSERVED.name,
      choices = choices,
      sort_order = sortOrder,
      updated_at = updatedAt ?: throw JsonDataException("Missing required field 'updated_at'"),
      is_deleted = isDeleted,
    )
  }

  override fun toJson(writer: JsonWriter, value: RemoteObservationFieldDefDto?) {
    if (value == null) {
      writer.nullValue()
      return
    }
    val previousSerializeNulls = writer.serializeNulls
    writer.serializeNulls = true
    try {
      writer.beginObject()
      writer.name("id").value(value.id)
      writer.name("section").value(value.section)
      writer.name("key").value(value.key)
      writer.name("label").value(value.label)
      writer.name("value_type").value(value.value_type)
      writer.name("kind").value(value.kind)
      writer.name("choices")
      writer.beginArray()
      value.choices.forEach { item ->
        val trimmed = item.trim()
        if (trimmed.isNotEmpty()) writer.value(trimmed)
      }
      writer.endArray()
      writer.name("sort_order").value(value.sort_order)
      writer.name("updated_at").value(value.updated_at)
      writer.name("is_deleted").value(value.is_deleted)
      writer.endObject()
    } finally {
      writer.serializeNulls = previousSerializeNulls
    }
  }
}

object RemoteTradeObservationDtoJsonAdapter : JsonAdapter<RemoteTradeObservationDto>() {
  private val options = JsonReader.Options.of(
    "id",
    "trade_id",
    "section",
    "field_key",
    "kind",
    "value_text",
    "value_num",
    "value_bool",
    "note",
    "source",
    "updated_at",
    "is_deleted",
  )

  override fun fromJson(reader: JsonReader): RemoteTradeObservationDto {
    var id: String? = null
    var tradeId: String? = null
    var section: String? = null
    var fieldKey: String? = null
    var kind: String? = null
    var valueText: String? = null
    var valueNum: BigDecimal? = null
    var valueBool: Boolean? = null
    var note: String? = null
    var source: String? = null
    var updatedAt: Long? = null
    var isDeleted = false

    reader.beginObject()
    while (reader.hasNext()) {
      when (reader.selectName(options)) {
        0 -> id = reader.nextNullableString()
        1 -> tradeId = reader.nextNullableString()
        2 -> section = reader.nextNullableString()
        3 -> fieldKey = reader.nextNullableString()
        4 -> kind = reader.nextNullableString()
        5 -> valueText = reader.nextNullableString()
        6 -> valueNum = reader.nextNullableBigDecimal()
        7 -> valueBool = reader.nextNullableBoolean()
        8 -> note = reader.nextNullableString()
        9 -> source = reader.nextNullableString()
        10 -> updatedAt = reader.nextNullableLong()
        11 -> isDeleted = reader.nextNullableBoolean() ?: false
        else -> {
          reader.skipName()
          reader.skipValue()
        }
      }
    }
    reader.endObject()

    return RemoteTradeObservationDto(
      id = id ?: throw JsonDataException("Missing required field 'id'"),
      trade_id = tradeId ?: throw JsonDataException("Missing required field 'trade_id'"),
      section = section ?: ObservationSection.FOOTPRINT.name,
      field_key = fieldKey ?: "",
      kind = kind ?: ObservationKind.OBSERVED.name,
      value_text = valueText,
      value_num = valueNum,
      value_bool = valueBool,
      note = note,
      source = source ?: ObservationSource.USER.name,
      updated_at = updatedAt ?: throw JsonDataException("Missing required field 'updated_at'"),
      is_deleted = isDeleted,
    )
  }

  override fun toJson(writer: JsonWriter, value: RemoteTradeObservationDto?) {
    if (value == null) {
      writer.nullValue()
      return
    }
    val previousSerializeNulls = writer.serializeNulls
    writer.serializeNulls = true
    try {
      writer.beginObject()
      writer.name("id").value(value.id)
      writer.name("trade_id").value(value.trade_id)
      writer.name("section").value(value.section)
      writer.name("field_key").value(value.field_key)
      writer.name("kind").value(value.kind)
      writer.name("value_text").value(value.value_text)
      writer.name("value_num")
      val num = value.value_num
      if (num == null) {
        writer.nullValue()
      } else {
        val normalized = num.stripTrailingZeros()
        writer.value(if (normalized.compareTo(BigDecimal.ZERO) == 0) BigDecimal.ZERO else normalized)
      }
      writer.name("value_bool").value(value.value_bool)
      writer.name("note").value(value.note)
      writer.name("source").value(value.source)
      writer.name("updated_at").value(value.updated_at)
      writer.name("is_deleted").value(value.is_deleted)
      writer.endObject()
    } finally {
      writer.serializeNulls = previousSerializeNulls
    }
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

private fun JsonReader.nextChoicesList(): List<String> = when (peek()) {
  JsonReader.Token.NULL -> {
    nextNull<Unit>()
    emptyList()
  }
  JsonReader.Token.BEGIN_ARRAY -> readChoicesStringArray(this)
  JsonReader.Token.STRING -> {
    val raw = nextString().trim()
    if (raw.startsWith("[")) {
      runCatching {
        JsonReader.of(Buffer().writeUtf8(raw)).use { nested ->
          if (nested.peek() == JsonReader.Token.BEGIN_ARRAY) readChoicesStringArray(nested) else emptyList()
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

private fun readChoicesStringArray(reader: JsonReader): List<String> {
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

fun RemoteObservationFieldDefDto.toDomain(): ObservationFieldDef {
  val parsedSection = ObservationSection.fromWire(section) ?: ObservationSection.FOOTPRINT
  return ObservationFieldDef(
    id = id,
    section = parsedSection,
    key = key,
    label = label,
    valueType = ObservationValueType.fromWire(value_type),
    kind = ObservationKind.fromWire(kind, fallback = parsedSection.defaultKind),
    choices = choices,
    sortOrder = sort_order,
    updatedAt = updated_at,
    isDeleted = is_deleted,
  )
}

fun ObservationFieldDef.toRemoteDto(): RemoteObservationFieldDefDto = RemoteObservationFieldDefDto(
  id = id,
  section = section.name,
  key = key.trim(),
  label = label.trim(),
  value_type = valueType.name,
  kind = kind.name,
  choices = choices,
  sort_order = sortOrder,
  updated_at = updatedAt,
  is_deleted = isDeleted,
)

fun RemoteTradeObservationDto.toDomain(): TradeObservation {
  val parsedSection = ObservationSection.fromWire(section) ?: ObservationSection.FOOTPRINT
  return TradeObservation(
    id = id,
    tradeId = trade_id,
    section = parsedSection,
    fieldKey = field_key,
    kind = ObservationKind.fromWire(kind, fallback = parsedSection.defaultKind),
    valueText = value_text,
    valueNum = value_num,
    valueBool = value_bool,
    note = note,
    source = ObservationSource.fromWire(source),
    updatedAt = updated_at,
    isDeleted = is_deleted,
  )
}

fun TradeObservation.toRemoteDto(): RemoteTradeObservationDto = RemoteTradeObservationDto(
  id = id,
  trade_id = tradeId,
  section = section.name,
  field_key = fieldKey,
  kind = kind.name,
  value_text = valueText?.trim()?.ifEmpty { null },
  value_num = valueNum,
  value_bool = valueBool,
  note = note?.trim()?.ifEmpty { null },
  source = source.name,
  updated_at = updatedAt,
  is_deleted = isDeleted,
)

object RemoteTradeFlowItemDtoJsonAdapter : JsonAdapter<RemoteTradeFlowItemDto>() {
  private val options = JsonReader.Options.of(
    "id",
    "trade_id",
    "item_type",
    "sort_order",
    "data",
    "source",
    "updated_at",
    "is_deleted",
  )

  override fun fromJson(reader: JsonReader): RemoteTradeFlowItemDto {
    var id: String? = null
    var tradeId: String? = null
    var itemType: String? = null
    var sortOrder = 0
    var dataJson = "{}"
    var source: String? = null
    var updatedAt: Long? = null
    var isDeleted = false

    reader.beginObject()
    while (reader.hasNext()) {
      when (reader.selectName(options)) {
        0 -> id = reader.nextNullableString()
        1 -> tradeId = reader.nextNullableString()
        2 -> itemType = reader.nextNullableString()
        3 -> sortOrder = reader.nextNullableInt() ?: 0
        4 -> dataJson = readJsonObjectAsString(reader)
        5 -> source = reader.nextNullableString()
        6 -> updatedAt = reader.nextNullableLong()
        7 -> isDeleted = reader.nextNullableBoolean() ?: false
        else -> {
          reader.skipName()
          reader.skipValue()
        }
      }
    }
    reader.endObject()

    return RemoteTradeFlowItemDto(
      id = id ?: throw JsonDataException("Missing required field 'id'"),
      trade_id = tradeId ?: throw JsonDataException("Missing required field 'trade_id'"),
      item_type = itemType ?: TradeFlowItemType.FOOTPRINT_CANDLE.name,
      sort_order = sortOrder,
      data = dataJson.ifBlank { "{}" },
      source = source?.trim()?.ifEmpty { null } ?: TradeFlowSource.USER.name,
      updated_at = updatedAt ?: throw JsonDataException("Missing required field 'updated_at'"),
      is_deleted = isDeleted,
    )
  }

  override fun toJson(writer: JsonWriter, value: RemoteTradeFlowItemDto?) {
    if (value == null) {
      writer.nullValue()
      return
    }
    val previousSerializeNulls = writer.serializeNulls
    writer.serializeNulls = false
    try {
      writer.beginObject()
      writer.name("id").value(value.id)
      writer.name("trade_id").value(value.trade_id)
      writer.name("item_type").value(value.item_type.ifBlank { TradeFlowItemType.FOOTPRINT_CANDLE.name })
      writer.name("sort_order").value(value.sort_order)
      writer.name("data")
      writeJsonObjectFromString(writer, value.data)
      writer.name("source").value(value.source.ifBlank { TradeFlowSource.USER.name })
      writer.name("updated_at").value(value.updated_at)
      writer.name("is_deleted").value(value.is_deleted)
      writer.endObject()
    } finally {
      writer.serializeNulls = previousSerializeNulls
    }
  }

  private fun readJsonObjectAsString(reader: JsonReader): String = when (reader.peek()) {
    JsonReader.Token.NULL -> {
      reader.nextNull<Unit>()
      "{}"
    }
    JsonReader.Token.STRING -> reader.nextString().trim().ifEmpty { "{}" }
    JsonReader.Token.BEGIN_OBJECT -> {
      val buffer = Buffer()
      JsonWriter.of(buffer).use { out ->
        copyJsonValue(reader, out, skipNullObjectMembers = true)
      }
      buffer.readUtf8().ifBlank { "{}" }
    }
    else -> {
      reader.skipValue()
      "{}"
    }
  }

  private fun writeJsonObjectFromString(writer: JsonWriter, rawJson: String) {
    val trimmed = rawJson.trim().ifEmpty { "{}" }
    val parsed = runCatching {
      JsonReader.of(Buffer().writeUtf8(trimmed)).use { reader ->
        if (reader.peek() != JsonReader.Token.BEGIN_OBJECT) {
          false
        } else {
          copyJsonValue(reader, writer, skipNullObjectMembers = true)
          true
        }
      }
    }.getOrDefault(false)
    if (!parsed) {
      writer.beginObject()
      writer.endObject()
    }
  }

  private fun copyJsonValue(
    reader: JsonReader,
    writer: JsonWriter,
    skipNullObjectMembers: Boolean,
  ) {
    when (reader.peek()) {
      JsonReader.Token.BEGIN_OBJECT -> {
        reader.beginObject()
        writer.beginObject()
        while (reader.hasNext()) {
          val name = reader.nextName()
          if (skipNullObjectMembers && reader.peek() == JsonReader.Token.NULL) {
            reader.nextNull<Unit>()
          } else {
            writer.name(name)
            copyJsonValue(reader, writer, skipNullObjectMembers)
          }
        }
        reader.endObject()
        writer.endObject()
      }
      JsonReader.Token.BEGIN_ARRAY -> {
        reader.beginArray()
        writer.beginArray()
        while (reader.hasNext()) {
          copyJsonValue(reader, writer, skipNullObjectMembers)
        }
        reader.endArray()
        writer.endArray()
      }
      JsonReader.Token.STRING -> writer.value(reader.nextString())
      JsonReader.Token.NUMBER -> {
        val raw = reader.nextString()
        val num = runCatching { BigDecimal(raw) }.getOrNull()
        if (num != null) {
          val clean = num.stripTrailingZeros()
          val normalized = if (clean.compareTo(BigDecimal.ZERO) == 0) BigDecimal.ZERO else clean
          writer.jsonValue(normalized.toPlainString())
        } else {
          writer.value(raw)
        }
      }
      JsonReader.Token.BOOLEAN -> writer.value(reader.nextBoolean())
      JsonReader.Token.NULL -> {
        reader.nextNull<Unit>()
        writer.nullValue()
      }
      else -> reader.skipValue()
    }
  }
}

fun RemoteTradeFlowItemDto.toDomain(): TradeFlowItem = TradeFlowItem(
  id = id,
  tradeId = trade_id,
  itemType = TradeFlowItemType.fromWire(item_type) ?: TradeFlowItemType.FOOTPRINT_CANDLE,
  sortOrder = sort_order,
  dataJson = data.ifBlank { "{}" },
  source = TradeFlowSource.fromWire(source),
  updatedAt = updated_at,
  isDeleted = is_deleted,
)

fun TradeFlowItem.toRemoteDto(): RemoteTradeFlowItemDto = RemoteTradeFlowItemDto(
  id = id,
  trade_id = tradeId,
  item_type = itemType.name,
  sort_order = sortOrder,
  data = dataJson.ifBlank { "{}" },
  source = source.name,
  updated_at = updatedAt,
  is_deleted = isDeleted,
)
