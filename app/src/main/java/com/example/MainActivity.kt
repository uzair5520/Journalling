package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.JournalRepository
import com.example.data.SupabaseAuthRepository
import com.example.data.local.JournalDatabase
import com.example.data.local.PhotoStorageManager
import com.example.data.local.SessionStore
import com.example.ui.JournalApp
import com.example.ui.JournalViewModel
import com.example.ui.theme.JournalTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    val database = JournalDatabase.getInstance(applicationContext)
    val repository = JournalRepository(
      database = database,
      entryDao = database.journalEntryDao(),
      photoDao = database.journalPhotoDao(),
    )
    val photoStorage = PhotoStorageManager(applicationContext)
    val authRepository = SupabaseAuthRepository(SessionStore(applicationContext))

    setContent {
      val viewModel: JournalViewModel = viewModel(
        factory = JournalViewModel.factory(repository, photoStorage, authRepository),
      )
      val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
      val authState by viewModel.authUiState.collectAsStateWithLifecycle()
      val entries by viewModel.entries.collectAsStateWithLifecycle()
      val photosByEntry by viewModel.activePhotosByEntry.collectAsStateWithLifecycle()
      val newEntryState by viewModel.newEntryState.collectAsStateWithLifecycle()
      val isProcessingDetailPhoto by viewModel.isProcessingDetailPhoto.collectAsStateWithLifecycle()

      JournalTheme(themeMode = themeMode) {
        JournalApp(
          themeMode = themeMode,
          onThemeModeChange = viewModel::setThemeMode,
          authState = authState,
          onAuthEmailChange = viewModel::onAuthEmailChange,
          onAuthPasswordChange = viewModel::onAuthPasswordChange,
          onLogInClick = viewModel::logIn,
          onSignUpClick = viewModel::signUp,
          onLogOutClick = viewModel::logOut,
          entries = entries,
          photosByEntry = photosByEntry,
          newEntryState = newEntryState,
          isProcessingDetailPhoto = isProcessingDetailPhoto,
          feedbackFlow = viewModel.feedback,
          observeEntry = viewModel::observeEntry,
          observePhotosForEntry = viewModel::observePhotosForEntry,
          onTitleChange = viewModel::onTitleChange,
          onBodyChange = viewModel::onBodyChange,
          onMoodSelected = viewModel::onMoodSelected,
          onAddDraftPhotos = viewModel::addDraftPhotos,
          onCreateCameraCapture = viewModel::createTempCameraCapture,
          onDraftCameraCaptured = viewModel::handleDraftCameraResult,
          onRemoveDraftPhoto = viewModel::removeDraftPhoto,
          onAddEntryPhotos = viewModel::addEntryPhotos,
          onEntryCameraCaptured = viewModel::handleEntryCameraResult,
          onRemoveEntryPhoto = { photo -> viewModel.softDeletePhoto(photo.id) },
          onShowMessage = viewModel::showMessage,
          onSaveEntry = viewModel::saveEntry,
          onUpdateEntry = viewModel::updateEntry,
          onDeleteEntry = viewModel::softDeleteEntry,
          onRestoreEntry = viewModel::restoreEntry,
        )
      }
    }
  }
}
