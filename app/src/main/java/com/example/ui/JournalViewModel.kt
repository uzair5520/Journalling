package com.example.ui

import android.net.Uri
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.JournalRepository
import com.example.data.local.PhotoStorageManager
import com.example.model.JournalEntry
import com.example.model.JournalPhoto
import com.example.model.MAX_PHOTOS_PER_ENTRY
import com.example.model.Mood
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

data class NewEntryUiState(
  val draftEntryId: String = UUID.randomUUID().toString(),
  val title: String = "",
  val body: String = "",
  val dateMillis: Long = System.currentTimeMillis(),
  val selectedMood: Mood = Mood.CALM,
  val photos: List<JournalPhoto> = emptyList(),
  val isProcessingPhoto: Boolean = false,
)

sealed interface UiFeedback {
  data object Saved : UiFeedback
  data object Updated : UiFeedback
  data object Empty : UiFeedback
  data object Error : UiFeedback
  data class Message(@StringRes val messageRes: Int) : UiFeedback
  data class Deleted(val entryId: String) : UiFeedback
}

class JournalViewModel(
  private val repository: JournalRepository,
  private val photoStorage: PhotoStorageManager,
) : ViewModel() {
  private val _themeMode = MutableStateFlow(ThemeMode.SYSTEM)
  val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

  private val _newEntryState = MutableStateFlow(NewEntryUiState())
  val newEntryState: StateFlow<NewEntryUiState> = _newEntryState.asStateFlow()

  private val _isProcessingDetailPhoto = MutableStateFlow(false)
  val isProcessingDetailPhoto: StateFlow<Boolean> = _isProcessingDetailPhoto.asStateFlow()

  val entries: StateFlow<List<JournalEntry>> = repository.entries.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = emptyList(),
  )

  val activePhotosByEntry: StateFlow<Map<String, List<JournalPhoto>>> =
    repository.activePhotosByEntry.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = emptyMap(),
    )

  private val _feedback = Channel<UiFeedback>(Channel.BUFFERED)
  val feedback: Flow<UiFeedback> = _feedback.receiveAsFlow()

  fun setThemeMode(mode: ThemeMode) {
    _themeMode.value = mode
  }

  fun onTitleChange(title: String) {
    _newEntryState.update { it.copy(title = title) }
  }

  fun onBodyChange(body: String) {
    _newEntryState.update { it.copy(body = body) }
  }

  fun onMoodSelected(mood: Mood) {
    _newEntryState.update { it.copy(selectedMood = mood) }
  }

  fun showMessage(@StringRes messageRes: Int) {
    viewModelScope.launch { _feedback.send(UiFeedback.Message(messageRes)) }
  }

  fun createTempCameraCapture(): Pair<File, Uri> = photoStorage.createTempCameraCapture()

  fun addDraftPhotos(uris: List<Uri>) {
    val current = _newEntryState.value
    val remaining = MAX_PHOTOS_PER_ENTRY - current.photos.size
    if (remaining <= 0) {
      showMessage(R.string.photos_limit_reached)
      return
    }
    val toProcess = uris.take(remaining)
    val skippedForLimit = uris.size > remaining

    viewModelScope.launch {
      _newEntryState.update { it.copy(isProcessingPhoto = true) }
      var hadError = false
      val added = mutableListOf<JournalPhoto>()
      for (uri in toProcess) {
        val photoId = UUID.randomUUID().toString()
        try {
          val filePath = photoStorage.saveResizedPhoto(uri, photoId)
          added += JournalPhoto(
            id = photoId,
            entryId = _newEntryState.value.draftEntryId,
            filePath = filePath,
            updatedAt = System.currentTimeMillis(),
            isDeleted = false,
          )
        } catch (_: Exception) {
          hadError = true
        }
      }
      _newEntryState.update { state ->
        state.copy(
          photos = (state.photos + added).take(MAX_PHOTOS_PER_ENTRY),
          isProcessingPhoto = false,
        )
      }
      when {
        hadError -> _feedback.send(UiFeedback.Message(R.string.photos_save_error))
        skippedForLimit -> _feedback.send(UiFeedback.Message(R.string.photos_limit_reached))
      }
    }
  }

  fun handleDraftCameraResult(tempFile: File, uri: Uri, success: Boolean) {
    if (!success) {
      photoStorage.deleteFileQuietly(tempFile)
      return
    }
    val current = _newEntryState.value
    if (current.photos.size >= MAX_PHOTOS_PER_ENTRY) {
      photoStorage.deleteFileQuietly(tempFile)
      showMessage(R.string.photos_limit_reached)
      return
    }
    viewModelScope.launch {
      _newEntryState.update { it.copy(isProcessingPhoto = true) }
      try {
        val photoId = UUID.randomUUID().toString()
        val filePath = photoStorage.saveResizedPhoto(uri, photoId)
        val photo = JournalPhoto(
          id = photoId,
          entryId = _newEntryState.value.draftEntryId,
          filePath = filePath,
          updatedAt = System.currentTimeMillis(),
          isDeleted = false,
        )
        _newEntryState.update { state ->
          state.copy(
            photos = (state.photos + photo).take(MAX_PHOTOS_PER_ENTRY),
            isProcessingPhoto = false,
          )
        }
      } catch (_: Exception) {
        _newEntryState.update { it.copy(isProcessingPhoto = false) }
        _feedback.send(UiFeedback.Message(R.string.photos_save_error))
      } finally {
        photoStorage.deleteFileQuietly(tempFile)
      }
    }
  }

  fun removeDraftPhoto(photo: JournalPhoto) {
    _newEntryState.update { state ->
      state.copy(photos = state.photos.filterNot { it.id == photo.id })
    }
    photoStorage.deletePathQuietly(photo.filePath)
  }

  fun observeEntry(id: String): Flow<JournalEntry?> = repository.observeEntry(id)

  fun observePhotosForEntry(entryId: String): Flow<List<JournalPhoto>> =
    repository.observePhotosForEntry(entryId)

  fun addEntryPhotos(entryId: String, currentCount: Int, uris: List<Uri>) {
    val remaining = MAX_PHOTOS_PER_ENTRY - currentCount
    if (remaining <= 0) {
      showMessage(R.string.photos_limit_reached)
      return
    }
    val toProcess = uris.take(remaining)
    val skippedForLimit = uris.size > remaining

    viewModelScope.launch {
      _isProcessingDetailPhoto.value = true
      var hadError = false
      for (uri in toProcess) {
        val photoId = UUID.randomUUID().toString()
        try {
          val filePath = photoStorage.saveResizedPhoto(uri, photoId)
          repository.addPhoto(
            JournalPhoto(
              id = photoId,
              entryId = entryId,
              filePath = filePath,
              updatedAt = System.currentTimeMillis(),
              isDeleted = false,
            ),
          )
        } catch (_: Exception) {
          hadError = true
        }
      }
      _isProcessingDetailPhoto.value = false
      when {
        hadError -> _feedback.send(UiFeedback.Message(R.string.photos_save_error))
        skippedForLimit -> _feedback.send(UiFeedback.Message(R.string.photos_limit_reached))
      }
    }
  }

  fun handleEntryCameraResult(
    entryId: String,
    currentCount: Int,
    tempFile: File,
    uri: Uri,
    success: Boolean,
  ) {
    if (!success) {
      photoStorage.deleteFileQuietly(tempFile)
      return
    }
    if (currentCount >= MAX_PHOTOS_PER_ENTRY) {
      photoStorage.deleteFileQuietly(tempFile)
      showMessage(R.string.photos_limit_reached)
      return
    }
    viewModelScope.launch {
      _isProcessingDetailPhoto.value = true
      try {
        val photoId = UUID.randomUUID().toString()
        val filePath = photoStorage.saveResizedPhoto(uri, photoId)
        repository.addPhoto(
          JournalPhoto(
            id = photoId,
            entryId = entryId,
            filePath = filePath,
            updatedAt = System.currentTimeMillis(),
            isDeleted = false,
          ),
        )
      } catch (_: Exception) {
        _feedback.send(UiFeedback.Message(R.string.photos_save_error))
      } finally {
        _isProcessingDetailPhoto.value = false
        photoStorage.deleteFileQuietly(tempFile)
      }
    }
  }

  fun softDeletePhoto(photoId: String) {
    viewModelScope.launch {
      try {
        repository.softDeletePhoto(photoId, System.currentTimeMillis())
      } catch (_: Exception) {
        _feedback.send(UiFeedback.Error)
      }
    }
  }

  fun saveEntry() {
    val current = _newEntryState.value
    val trimmedTitle = current.title.trim()
    val trimmedBody = current.body.trim()
    if (trimmedTitle.isEmpty() && trimmedBody.isEmpty() && current.photos.isEmpty()) {
      viewModelScope.launch { _feedback.send(UiFeedback.Empty) }
      return
    }

    val now = System.currentTimeMillis()
    val entry = JournalEntry(
      id = current.draftEntryId,
      title = trimmedTitle,
      body = trimmedBody,
      dateMillis = current.dateMillis,
      updatedAt = now,
      mood = current.selectedMood,
      isDeleted = false,
    )

    viewModelScope.launch {
      try {
        repository.saveEntryWithPhotos(entry, current.photos)
        _newEntryState.value = NewEntryUiState(
          draftEntryId = UUID.randomUUID().toString(),
          dateMillis = System.currentTimeMillis(),
        )
        _feedback.send(UiFeedback.Saved)
      } catch (_: Exception) {
        _feedback.send(UiFeedback.Error)
      }
    }
  }

  fun updateEntry(
    original: JournalEntry,
    title: String,
    body: String,
    mood: Mood,
    hasPhotos: Boolean,
    onSuccess: () -> Unit,
  ) {
    val trimmedTitle = title.trim()
    val trimmedBody = body.trim()
    if (trimmedTitle.isEmpty() && trimmedBody.isEmpty() && !hasPhotos) {
      viewModelScope.launch { _feedback.send(UiFeedback.Empty) }
      return
    }

    val updated = original.copy(
      title = trimmedTitle,
      body = trimmedBody,
      updatedAt = System.currentTimeMillis(),
      mood = mood,
    )

    viewModelScope.launch {
      try {
        repository.saveEntry(updated)
        _feedback.send(UiFeedback.Updated)
        onSuccess()
      } catch (_: Exception) {
        _feedback.send(UiFeedback.Error)
      }
    }
  }

  fun softDeleteEntry(entry: JournalEntry) {
    viewModelScope.launch {
      try {
        repository.softDeleteEntry(entry.id, System.currentTimeMillis())
        _feedback.send(UiFeedback.Deleted(entry.id))
      } catch (_: Exception) {
        _feedback.send(UiFeedback.Error)
      }
    }
  }

  fun restoreEntry(entryId: String) {
    viewModelScope.launch {
      try {
        repository.restoreEntry(entryId, System.currentTimeMillis())
      } catch (_: Exception) {
        _feedback.send(UiFeedback.Error)
      }
    }
  }

  companion object {
    fun factory(
      repository: JournalRepository,
      photoStorage: PhotoStorageManager,
    ): ViewModelProvider.Factory =
      object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
          return JournalViewModel(repository, photoStorage) as T
        }
      }
  }
}
