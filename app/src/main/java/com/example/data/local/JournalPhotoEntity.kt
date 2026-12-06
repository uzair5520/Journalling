package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.model.JournalPhoto

@Entity(
  tableName = "journal_photos",
  foreignKeys = [
    ForeignKey(
      entity = JournalEntryEntity::class,
      parentColumns = ["id"],
      childColumns = ["entryId"],
      onDelete = ForeignKey.CASCADE,
    ),
  ],
  indices = [Index(value = ["entryId"])],
)
data class JournalPhotoEntity(
  @PrimaryKey val id: String,
  val entryId: String,
  val filePath: String,
  val updatedAt: Long,
  val isDeleted: Boolean = false,
)

fun JournalPhotoEntity.toDomain(): JournalPhoto =
  JournalPhoto(
    id = id,
    entryId = entryId,
    filePath = filePath,
    updatedAt = updatedAt,
    isDeleted = isDeleted,
  )

fun JournalPhoto.toEntity(): JournalPhotoEntity =
  JournalPhotoEntity(
    id = id,
    entryId = entryId,
    filePath = filePath,
    updatedAt = updatedAt,
    isDeleted = isDeleted,
  )
