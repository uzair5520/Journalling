package com.example.data

import androidx.room.withTransaction
import com.example.data.local.JournalDatabase
import com.example.data.local.JournalEntryDao
import com.example.data.local.JournalPhotoDao
import com.example.data.local.toDomain
import com.example.data.local.toEntity
import com.example.model.EntriesDateFilter
import com.example.model.EntriesFilterUtils
import com.example.model.JournalEntry
import com.example.model.JournalPhoto
import com.example.model.Mood
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class JournalRepository(
  private val database: JournalDatabase,
  private val entryDao: JournalEntryDao,
  private val photoDao: JournalPhotoDao,
) {
  val entries: Flow<List<JournalEntry>> =
    entryDao.getActiveEntries().map { entities ->
      entities.map { it.toDomain() }
    }

  fun observeFilteredEntries(
    query: String,
    selectedMoods: Set<Mood>,
    dateFilter: EntriesDateFilter,
  ): Flow<List<JournalEntry>> {
    val escapedQuery = EntriesFilterUtils.escapeLikeQuery(query)
    val hasQuery = if (escapedQuery.isEmpty()) 0 else 1
    val filterMoods = if (selectedMoods.isEmpty()) 0 else 1
    val moodNames = if (selectedMoods.isEmpty()) listOf("") else selectedMoods.map { it.name }
    val (startMillis, endMillis) = EntriesFilterUtils.resolveDateBounds(dateFilter)

    return entryDao.searchAndFilterEntries(
      hasQuery = hasQuery,
      escapedQuery = escapedQuery,
      filterMoods = filterMoods,
      moodNames = moodNames,
      startMillis = startMillis,
      endMillis = endMillis,
    ).map { entities ->
      entities.map { it.toDomain() }
    }
  }

  val activePhotosByEntry: Flow<Map<String, List<JournalPhoto>>> =
    photoDao.getAllActivePhotos().map { entities ->
      entities.map { it.toDomain() }.groupBy { it.entryId }
    }

  fun observeEntry(id: String): Flow<JournalEntry?> =
    entryDao.observeEntryById(id).map { it?.toDomain() }

  fun observePhotosForEntry(entryId: String): Flow<List<JournalPhoto>> =
    photoDao.observePhotosForEntry(entryId).map { entities ->
      entities.map { it.toDomain() }
    }

  suspend fun getAllEntriesForSync(): List<JournalEntry> =
    entryDao.getAllEntriesIncludingDeleted().map { it.toDomain() }

  suspend fun upsertSyncedEntries(entries: List<JournalEntry>) {
    if (entries.isNotEmpty()) {
      entryDao.upsertEntries(entries.map { it.toEntity() })
    }
  }

  suspend fun getAllPhotosForSync(): List<JournalPhoto> =
    photoDao.getAllPhotosIncludingDeleted().map { it.toDomain() }

  suspend fun upsertSyncedPhotos(photos: List<JournalPhoto>) {
    if (photos.isNotEmpty()) {
      photoDao.upsertPhotos(photos.map { it.toEntity() })
    }
  }

  suspend fun saveEntryWithPhotos(entry: JournalEntry, photos: List<JournalPhoto>) {
    database.withTransaction {
      entryDao.upsertEntry(entry.toEntity())
      if (photos.isNotEmpty()) {
        photoDao.upsertPhotos(photos.map { it.toEntity() })
      }
    }
  }

  suspend fun saveEntry(entry: JournalEntry) {
    entryDao.upsertEntry(entry.toEntity())
  }

  suspend fun addPhoto(photo: JournalPhoto) {
    photoDao.upsertPhoto(photo.toEntity())
  }

  suspend fun softDeletePhoto(photoId: String, updatedAt: Long = System.currentTimeMillis()) {
    photoDao.setDeleted(id = photoId, isDeleted = true, updatedAt = updatedAt)
  }

  suspend fun softDeleteEntry(id: String, updatedAt: Long = System.currentTimeMillis()) {
    entryDao.setDeleted(id = id, isDeleted = true, updatedAt = updatedAt)
  }

  suspend fun restoreEntry(id: String, updatedAt: Long = System.currentTimeMillis()) {
    entryDao.setDeleted(id = id, isDeleted = false, updatedAt = updatedAt)
  }

  suspend fun getActiveEntriesInRange(
    startMillis: Long?,
    endMillis: Long?,
  ): List<JournalEntry> =
    entryDao.getActiveEntriesInRange(startMillis = startMillis, endMillis = endMillis)
      .map { it.toDomain() }

  suspend fun getActivePhotosByEntryOnce(): Map<String, List<JournalPhoto>> =
    photoDao.getAllActivePhotosOnce()
      .map { it.toDomain() }
      .groupBy { it.entryId }
}
