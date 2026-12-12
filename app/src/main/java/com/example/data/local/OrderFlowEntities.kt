package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.model.ObservationFieldDef
import com.example.model.ObservationKind
import com.example.model.ObservationSection
import com.example.model.ObservationSource
import com.example.model.ObservationValueType
import com.example.model.TradeCalculator
import com.example.model.TradeObservation
import com.squareup.moshi.JsonReader
import com.squareup.moshi.JsonWriter
import okio.Buffer

@Entity(
  tableName = "trade_observations",
  indices = [
    Index(value = ["trade_id", "field_key"], unique = true),
    Index(value = ["trade_id"]),
    Index(value = ["updated_at"]),
    Index(value = ["is_deleted"]),
  ],
)
data class TradeObservationEntity(
  @PrimaryKey
  @ColumnInfo(name = "id")
  val id: String,
  @ColumnInfo(name = "trade_id")
  val tradeId: String,
  @ColumnInfo(name = "section")
  val section: String,
  @ColumnInfo(name = "field_key")
  val fieldKey: String,
  @ColumnInfo(name = "kind")
  val kind: String,
  @ColumnInfo(name = "value_text")
  val valueText: String? = null,
  @ColumnInfo(name = "value_num")
  val valueNum: String? = null,
  @ColumnInfo(name = "value_bool")
  val valueBool: Boolean? = null,
  @ColumnInfo(name = "note")
  val note: String? = null,
  @ColumnInfo(name = "source")
  val source: String = ObservationSource.USER.name,
  @ColumnInfo(name = "updated_at")
  val updatedAt: Long,
  @ColumnInfo(name = "is_deleted")
  val isDeleted: Boolean = false,
)

@Entity(
  tableName = "observation_field_defs",
  indices = [
    Index(value = ["section", "sort_order"]),
    Index(value = ["key"]),
    Index(value = ["updated_at"]),
    Index(value = ["is_deleted"]),
  ],
)
data class ObservationFieldDefEntity(
  @PrimaryKey
  @ColumnInfo(name = "id")
  val id: String,
  @ColumnInfo(name = "section")
  val section: String,
  @ColumnInfo(name = "key")
  val key: String,
  @ColumnInfo(name = "label")
  val label: String,
  @ColumnInfo(name = "value_type")
  val valueType: String,
  @ColumnInfo(name = "kind")
  val kind: String,
  @ColumnInfo(name = "choices")
  val choices: String = "[]",
  @ColumnInfo(name = "sort_order")
  val sortOrder: Int = 0,
  @ColumnInfo(name = "updated_at")
  val updatedAt: Long,
  @ColumnInfo(name = "is_deleted")
  val isDeleted: Boolean = false,
)

object ObservationChoicesCodec {
  fun encode(choices: List<String>): String {
    val clean = choices.map { it.trim() }
      .filter { it.isNotEmpty() }
      .distinctBy { it.lowercase() }
    val buffer = Buffer()
    JsonWriter.of(buffer).use { writer ->
      writer.beginArray()
      clean.forEach { writer.value(it) }
      writer.endArray()
    }
    return buffer.readUtf8()
  }

  fun decode(raw: String?): List<String> {
    if (raw.isNullOrBlank()) return emptyList()
    return runCatching {
      val reader = JsonReader.of(Buffer().writeUtf8(raw))
      reader.use {
        if (it.peek() != JsonReader.Token.BEGIN_ARRAY) return@use emptyList()
        buildList {
          it.beginArray()
          while (it.hasNext()) {
            when (it.peek()) {
              JsonReader.Token.STRING -> {
                val item = it.nextString().trim()
                if (item.isNotEmpty()) add(item)
              }
              else -> it.skipValue()
            }
          }
          it.endArray()
        }
      }
    }.getOrDefault(emptyList())
  }
}

fun TradeObservationEntity.toDomain(): TradeObservation {
  val parsedSection = ObservationSection.fromWire(section) ?: ObservationSection.FOOTPRINT
  return TradeObservation(
    id = id,
    tradeId = tradeId,
    section = parsedSection,
    fieldKey = fieldKey,
    kind = ObservationKind.fromWire(kind, fallback = parsedSection.defaultKind),
    valueText = valueText,
    valueNum = TradeCalculator.parseDecimal(valueNum),
    valueBool = valueBool,
    note = note,
    source = ObservationSource.fromWire(source),
    updatedAt = updatedAt,
    isDeleted = isDeleted,
  )
}

fun TradeObservation.toEntity(): TradeObservationEntity =
  TradeObservationEntity(
    id = id,
    tradeId = tradeId,
    section = section.name,
    fieldKey = fieldKey,
    kind = kind.name,
    valueText = valueText?.trim()?.ifEmpty { null },
    valueNum = TradeCalculator.normalizeForStorage(valueNum),
    valueBool = valueBool,
    note = note?.trim()?.ifEmpty { null },
    source = source.name,
    updatedAt = updatedAt,
    isDeleted = isDeleted,
  )

fun ObservationFieldDefEntity.toDomain(): ObservationFieldDef {
  val parsedSection = ObservationSection.fromWire(section) ?: ObservationSection.FOOTPRINT
  return ObservationFieldDef(
    id = id,
    section = parsedSection,
    key = key,
    label = label,
    valueType = ObservationValueType.fromWire(valueType),
    kind = ObservationKind.fromWire(kind, fallback = parsedSection.defaultKind),
    choices = ObservationChoicesCodec.decode(choices),
    sortOrder = sortOrder,
    updatedAt = updatedAt,
    isDeleted = isDeleted,
  )
}

fun ObservationFieldDef.toEntity(): ObservationFieldDefEntity =
  ObservationFieldDefEntity(
    id = id,
    section = section.name,
    key = key.trim(),
    label = label.trim(),
    valueType = valueType.name,
    kind = kind.name,
    choices = ObservationChoicesCodec.encode(choices),
    sortOrder = sortOrder,
    updatedAt = updatedAt,
    isDeleted = isDeleted,
  )
