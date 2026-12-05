package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.JournalApp
import com.example.ui.JournalViewModel
import com.example.ui.theme.JournalTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      val viewModel: JournalViewModel = viewModel()
      val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
      val newEntryState by viewModel.newEntryState.collectAsStateWithLifecycle()

      JournalTheme(themeMode = themeMode) {
        JournalApp(
          themeMode = themeMode,
          onThemeModeChange = viewModel::setThemeMode,
          newEntryState = newEntryState,
          onTitleChange = viewModel::onTitleChange,
          onBodyChange = viewModel::onBodyChange,
          onMoodSelected = viewModel::onMoodSelected,
          onSaveEntry = viewModel::saveEntry,
        )
      }
    }
  }
}
