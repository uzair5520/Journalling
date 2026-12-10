package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface JournalPhotoDao {
  @Query("SELECT * FROM journal_photos WHERE isDeleted = 0 ORDER BY updatedAt ASC")
  fun getAllActivePhotos(): Flow<List<JournalPhotoEntity>>

  @Query("SELECT * FROM journal_photos WHERE entryId = :entryId AND isDeleted = 0 ORDER BY updatedAt ASC")
  fun observePhotosForEntry(entryId: String): Flow<List<JournalPhotoEntity>>

  @Query("SELECT * FROM journal_photos")
  suspend fun getAllPhotosIncludingDeleted(): List<JournalPhotoEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertPhoto(photo: JournalPhotoEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertPhotos(photos: List<JournalPhotoEntity>)

  @Query("SELECT * FROM journal_photos WHERE isDeleted = 0 ORDER BY updatedAt ASC")
  suspend fun getAllActivePhotosOnce(): List<JournalPhotoEntity>

  @Query("UPDATE journal_photos SET isDeleted = :isDeleted, updatedAt = :updatedAt WHERE id = :id")
  suspend fun setDeleted(id: String, isDeleted: Boolean, updatedAt: Long)
}
