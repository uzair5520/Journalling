package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.JournalRepository
import com.example.model.JournalEntry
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
import java.util.UUID

data class NewEntryUiState(
  val title: String = "",
  val body: String = "",
  val dateMillis: Long = System.currentTimeMillis(),
  val selectedMood: Mood = Mood.CALM,
)

sealed interface UiFeedback {
  data object Saved : UiFeedback
  data object Updated : UiFeedback
  data object Empty : UiFeedback
  data object Error : UiFeedback
  data class Deleted(val entryId: String) : UiFeedback
}

class JournalViewModel(
  private val repository: JournalRepository,
) : ViewModel() {
  private val _themeMode = MutableStateFlow(ThemeMode.SYSTEM)
  val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

  private val _newEntryState = MutableStateFlow(NewEntryUiState())
  val newEntryState: StateFlow<NewEntryUiState> = _newEntryState.asStateFlow()

  val entries: StateFlow<List<JournalEntry>> = repository.entries.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = emptyList(),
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

  fun observeEntry(id: String): Flow<JournalEntry?> = repository.observeEntry(id)

  fun saveEntry() {
    val current = _newEntryState.value
    val trimmedTitle = current.title.trim()
    val trimmedBody = current.body.trim()
    if (trimmedTitle.isEmpty() && trimmedBody.isEmpty()) {
      viewModelScope.launch { _feedback.send(UiFeedback.Empty) }
      return
    }

    val now = System.currentTimeMillis()
    val entry = JournalEntry(
      id = UUID.randomUUID().toString(),
      title = trimmedTitle,
      body = trimmedBody,
      dateMillis = current.dateMillis,
      updatedAt = now,
      mood = current.selectedMood,
      isDeleted = false,
    )

    viewModelScope.launch {
      try {
        repository.saveEntry(entry)
        _newEntryState.value = NewEntryUiState(dateMillis = System.currentTimeMillis())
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
    onSuccess: () -> Unit,
  ) {
    val trimmedTitle = title.trim()
    val trimmedBody = body.trim()
    if (trimmedTitle.isEmpty() && trimmedBody.isEmpty()) {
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
    fun factory(repository: JournalRepository): ViewModelProvider.Factory =
      object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
          return JournalViewModel(repository) as T
        }
      }
  }
}
