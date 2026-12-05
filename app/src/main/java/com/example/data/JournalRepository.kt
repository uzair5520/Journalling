package com.example.data

import com.example.data.local.JournalEntryDao
import com.example.data.local.toDomain
import com.example.data.local.toEntity
import com.example.model.JournalEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class JournalRepository(
  private val entryDao: JournalEntryDao,
) {
  val entries: Flow<List<JournalEntry>> =
    entryDao.getActiveEntries().map { entities ->
      entities.map { it.toDomain() }
    }

  fun observeEntry(id: String): Flow<JournalEntry?> =
    entryDao.observeEntryById(id).map { it?.toDomain() }

  suspend fun saveEntry(entry: JournalEntry) {
    entryDao.upsertEntry(entry.toEntity())
  }

  suspend fun softDeleteEntry(id: String, updatedAt: Long = System.currentTimeMillis()) {
    entryDao.setDeleted(id = id, isDeleted = true, updatedAt = updatedAt)
  }

  suspend fun restoreEntry(id: String, updatedAt: Long = System.currentTimeMillis()) {
    entryDao.setDeleted(id = id, isDeleted = false, updatedAt = updatedAt)
  }
}
