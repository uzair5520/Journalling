package com.example.ui

import androidx.lifecycle.ViewModel
import com.example.model.JournalEntry
import com.example.model.Mood
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class NewEntryUiState(
  val title: String = "",
  val body: String = "",
  val dateMillis: Long = System.currentTimeMillis(),
  val selectedMood: Mood = Mood.CALM,
)

class JournalViewModel : ViewModel() {
  private val _themeMode = MutableStateFlow(ThemeMode.SYSTEM)
  val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

  private val _newEntryState = MutableStateFlow(NewEntryUiState())
  val newEntryState: StateFlow<NewEntryUiState> = _newEntryState.asStateFlow()

  // Temporary in-memory list until Step 3 (local storage) and Step 4 (entries list).
  private val _entries = MutableStateFlow<List<JournalEntry>>(emptyList())
  val entries: StateFlow<List<JournalEntry>> = _entries.asStateFlow()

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

  fun saveEntry(): Boolean {
    val current = _newEntryState.value
    val trimmedTitle = current.title.trim()
    val trimmedBody = current.body.trim()
    if (trimmedTitle.isEmpty() && trimmedBody.isEmpty()) {
      return false
    }

    val entry = JournalEntry(
      title = trimmedTitle,
      body = trimmedBody,
      dateMillis = current.dateMillis,
      mood = current.selectedMood,
    )
    _entries.update { listOf(entry) + it }
    _newEntryState.value = NewEntryUiState(dateMillis = System.currentTimeMillis())
    return true
  }
}
