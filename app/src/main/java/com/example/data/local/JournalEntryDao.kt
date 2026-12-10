package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface JournalEntryDao {
  @Query("SELECT * FROM journal_entries WHERE isDeleted = 0 ORDER BY dateMillis DESC, updatedAt DESC")
  fun getActiveEntries(): Flow<List<JournalEntryEntity>>

  @Query(
    """
    SELECT * FROM journal_entries
    WHERE isDeleted = 0
      AND (:hasQuery = 0 OR LOWER(title) LIKE '%' || LOWER(:escapedQuery) || '%' ESCAPE '\' OR LOWER(body) LIKE '%' || LOWER(:escapedQuery) || '%' ESCAPE '\')
      AND (:filterMoods = 0 OR mood IN (:moodNames))
      AND (:startMillis IS NULL OR dateMillis >= :startMillis)
      AND (:endMillis IS NULL OR dateMillis <= :endMillis)
    ORDER BY dateMillis DESC, updatedAt DESC
    """,
  )
  fun searchAndFilterEntries(
    hasQuery: Int,
    escapedQuery: String,
    filterMoods: Int,
    moodNames: List<String>,
    startMillis: Long?,
    endMillis: Long?,
  ): Flow<List<JournalEntryEntity>>

  @Query("SELECT * FROM journal_entries WHERE id = :id AND isDeleted = 0 LIMIT 1")
  fun observeEntryById(id: String): Flow<JournalEntryEntity?>

  @Query("SELECT * FROM journal_entries")
  suspend fun getAllEntriesIncludingDeleted(): List<JournalEntryEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertEntry(entry: JournalEntryEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertEntries(entries: List<JournalEntryEntity>)

  @Query("UPDATE journal_entries SET isDeleted = :isDeleted, updatedAt = :updatedAt WHERE id = :id")
  suspend fun setDeleted(id: String, isDeleted: Boolean, updatedAt: Long)

  @Query(
    """
    SELECT COUNT(*) FROM journal_entries
    WHERE isDeleted = 0
      AND dateMillis >= :startOfDayMillis
      AND dateMillis <= :endOfDayMillis
    """,
  )
  suspend fun countActiveEntriesInRange(
    startOfDayMillis: Long,
    endOfDayMillis: Long,
  ): Int

  @Query(
    """
    SELECT * FROM journal_entries
    WHERE isDeleted = 0
      AND (:startMillis IS NULL OR dateMillis >= :startMillis)
      AND (:endMillis IS NULL OR dateMillis <= :endMillis)
    ORDER BY dateMillis DESC, updatedAt DESC
    """,
  )
  suspend fun getActiveEntriesInRange(
    startMillis: Long?,
    endMillis: Long?,
  ): List<JournalEntryEntity>
}
