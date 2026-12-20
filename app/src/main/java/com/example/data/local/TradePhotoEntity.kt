package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.model.AnnotationCodec
import com.example.model.TradePhoto
import com.example.model.TradePhotoCategory

@Entity(
  tableName = "trade_photos",
  indices = [
    Index(value = ["trade_id"]),
    Index(value = ["trade_id", "category"]),
    Index(value = ["updated_at"]),
    Index(value = ["is_deleted"]),
  ],
)
data class TradePhotoEntity(
  @PrimaryKey
  @ColumnInfo(name = "id")
  val id: String,
  @ColumnInfo(name = "trade_id")
  val tradeId: String,
  @ColumnInfo(name = "category")
  val category: String,
  @ColumnInfo(name = "custom_label")
  val customLabel: String = "",
  @ColumnInfo(name = "description")
  val description: String? = null,
  @ColumnInfo(name = "taken_time_millis")
  val takenTimeMillis: Long,
  @ColumnInfo(name = "file_path")
  val filePath: String,
  @ColumnInfo(name = "updated_at")
  val updatedAt: Long,
  @ColumnInfo(name = "is_deleted")
  val isDeleted: Boolean = false,
  @ColumnInfo(name = "annotations", defaultValue = "[]")
  val annotations: String = AnnotationCodec.EMPTY_JSON,
)

fun TradePhotoEntity.toDomain(): TradePhoto {
  val parsedCategory = TradePhotoCategory.fromWire(category) ?: TradePhotoCategory.REFERENCE
  return TradePhoto(
    id = id,
    tradeId = tradeId,
    category = parsedCategory,
    customLabel = TradePhotoCategory.normalizeCustomLabel(parsedCategory, customLabel),
    description = description,
    takenTimeMillis = takenTimeMillis,
    filePath = filePath,
    updatedAt = updatedAt,
    isDeleted = isDeleted,
    annotations = AnnotationCodec.normalizeJson(annotations),
  )
}

fun TradePhoto.toEntity(): TradePhotoEntity = TradePhotoEntity(
  id = id,
  tradeId = tradeId,
  category = category.name,
  customLabel = TradePhotoCategory.normalizeCustomLabel(category, customLabel),
  description = description?.trim()?.ifEmpty { null },
  takenTimeMillis = takenTimeMillis,
  filePath = filePath,
  updatedAt = updatedAt,
  isDeleted = isDeleted,
  annotations = AnnotationCodec.normalizeJson(annotations),
)
