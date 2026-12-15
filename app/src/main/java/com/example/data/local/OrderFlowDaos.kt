package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TradeObservationDao {
  @Query(
    """
    SELECT * FROM trade_observations
    WHERE trade_id = :tradeId AND is_deleted = 0
    """,
  )
  suspend fun getActiveObservationsForTrade(tradeId: String): List<TradeObservationEntity>

  @Query("SELECT * FROM trade_observations WHERE trade_id = :tradeId")
  suspend fun getAllObservationsForTrade(tradeId: String): List<TradeObservationEntity>

  @Query(
    """
    SELECT o.* FROM trade_observations o
    INNER JOIN trades t ON t.id = o.trade_id
    WHERE t.is_deleted = 0
      AND t.status = 'CLOSED'
      AND t.net_pnl IS NOT NULL
      AND o.is_deleted = 0
      AND UPPER(o.source) != 'AI_DRAFT'
    """,
  )
  fun observeActiveClosedTradeObservations(): Flow<List<TradeObservationEntity>>

  @Query("SELECT * FROM trade_observations")
  suspend fun getAllObservationsIncludingDeleted(): List<TradeObservationEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertObservations(observations: List<TradeObservationEntity>)

  @Query("DELETE FROM trade_observations WHERE id IN (:ids)")
  suspend fun deleteByIds(ids: List<String>)
}

@Dao
interface ObservationFieldDefDao {
  @Query(
    """
    SELECT * FROM observation_field_defs
    WHERE is_deleted = 0
    ORDER BY section ASC, sort_order ASC, updated_at ASC
    """,
  )
  fun getActiveFieldDefs(): Flow<List<ObservationFieldDefEntity>>

  @Query(
    """
    SELECT * FROM observation_field_defs
    WHERE is_deleted = 1
    ORDER BY section ASC, sort_order ASC, updated_at ASC
    """,
  )
  fun getHiddenFieldDefs(): Flow<List<ObservationFieldDefEntity>>

  @Query("SELECT * FROM observation_field_defs")
  fun observeAllFieldDefsIncludingDeleted(): Flow<List<ObservationFieldDefEntity>>

  @Query("SELECT * FROM observation_field_defs")
  suspend fun getAllFieldDefsIncludingDeleted(): List<ObservationFieldDefEntity>

  @Query("SELECT * FROM observation_field_defs WHERE id = :id LIMIT 1")
  suspend fun getFieldDefById(id: String): ObservationFieldDefEntity?

  @Query("SELECT COALESCE(MAX(sort_order), 0) FROM observation_field_defs WHERE section = :section")
  suspend fun getMaxSortOrderForSection(section: String): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertFieldDef(def: ObservationFieldDefEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertFieldDefs(defs: List<ObservationFieldDefEntity>)

  @Query("DELETE FROM observation_field_defs WHERE id IN (:ids)")
  suspend fun deleteByIds(ids: List<String>)
}

@Dao
interface TradeFlowItemDao {
  @Query(
    """
    SELECT * FROM trade_flow_items
    WHERE trade_id = :tradeId AND is_deleted = 0
    ORDER BY sort_order ASC, updated_at ASC
    """,
  )
  suspend fun getActiveItemsForTrade(tradeId: String): List<TradeFlowItemEntity>

  @Query("SELECT * FROM trade_flow_items WHERE trade_id = :tradeId")
  suspend fun getAllItemsForTrade(tradeId: String): List<TradeFlowItemEntity>

  @Query("SELECT * FROM trade_flow_items")
  suspend fun getAllItemsIncludingDeleted(): List<TradeFlowItemEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertItems(items: List<TradeFlowItemEntity>)

  @Query("DELETE FROM trade_flow_items WHERE id IN (:ids)")
  suspend fun deleteByIds(ids: List<String>)
}
