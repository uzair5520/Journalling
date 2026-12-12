package com.example.model

import androidx.compose.runtime.Immutable
import java.util.UUID

const val MAX_PHOTOS_PER_ENTRY = 5

@Immutable
data class JournalPhoto(
  val id: String = UUID.randomUUID().toString(),
  val entryId: String,
  val filePath: String,
  val updatedAt: Long,
  val isDeleted: Boolean = false,
)
