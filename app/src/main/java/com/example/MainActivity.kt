package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.JournalRepository
import com.example.data.local.JournalDatabase
import com.example.ui.JournalApp
import com.example.ui.JournalViewModel
import com.example.ui.theme.JournalTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    val database = JournalDatabase.getInstance(applicationContext)
    val repository = JournalRepository(database.journalEntryDao())

    setContent {
      val viewModel: JournalViewModel = viewModel(
        factory = JournalViewModel.factory(repository),
      )
      val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
      val entries by viewModel.entries.collectAsStateWithLifecycle()
      val newEntryState by viewModel.newEntryState.collectAsStateWithLifecycle()

      JournalTheme(themeMode = themeMode) {
        JournalApp(
          themeMode = themeMode,
          onThemeModeChange = viewModel::setThemeMode,
          entries = entries,
          newEntryState = newEntryState,
          feedbackFlow = viewModel.feedback,
          observeEntry = viewModel::observeEntry,
          onTitleChange = viewModel::onTitleChange,
          onBodyChange = viewModel::onBodyChange,
          onMoodSelected = viewModel::onMoodSelected,
          onSaveEntry = viewModel::saveEntry,
          onUpdateEntry = viewModel::updateEntry,
          onDeleteEntry = viewModel::softDeleteEntry,
          onRestoreEntry = viewModel::restoreEntry,
        )
      }
    }
  }
}
