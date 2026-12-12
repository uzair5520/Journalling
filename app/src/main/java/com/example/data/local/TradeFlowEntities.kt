package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.model.TradeFlowItem
import com.example.model.TradeFlowItemType
import com.example.model.TradeFlowSource

@Entity(
  tableName = "trade_flow_items",
  indices = [
    Index(value = ["trade_id"]),
    Index(value = ["trade_id", "item_type"]),
    Index(value = ["updated_at"]),
    Index(value = ["is_deleted"]),
  ],
)
data class TradeFlowItemEntity(
  @PrimaryKey
  @ColumnInfo(name = "id")
  val id: String,
  @ColumnInfo(name = "trade_id")
  val tradeId: String,
  @ColumnInfo(name = "item_type")
  val itemType: String,
  @ColumnInfo(name = "sort_order")
  val sortOrder: Int = 0,
  @ColumnInfo(name = "data")
  val data: String = "{}",
  @ColumnInfo(name = "source")
  val source: String = TradeFlowSource.USER.name,
  @ColumnInfo(name = "updated_at")
  val updatedAt: Long,
  @ColumnInfo(name = "is_deleted")
  val isDeleted: Boolean = false,
)

fun TradeFlowItemEntity.toDomain(): TradeFlowItem = TradeFlowItem(
  id = id,
  tradeId = tradeId,
  itemType = TradeFlowItemType.fromWire(itemType) ?: TradeFlowItemType.FOOTPRINT_CANDLE,
  sortOrder = sortOrder,
  dataJson = data.ifBlank { "{}" },
  source = TradeFlowSource.fromWire(source),
  updatedAt = updatedAt,
  isDeleted = isDeleted,
)

fun TradeFlowItem.toEntity(): TradeFlowItemEntity = TradeFlowItemEntity(
  id = id,
  tradeId = tradeId,
  itemType = itemType.name,
  sortOrder = sortOrder,
  data = dataJson.ifBlank { "{}" },
  source = source.name,
  updatedAt = updatedAt,
  isDeleted = isDeleted,
)
