package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AiReflectRepository
import com.example.data.JournalRepository
import com.example.data.JournalSyncRepository
import com.example.data.NetworkMonitor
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
    val sessionStore = SessionStore(applicationContext)
    val authRepository = SupabaseAuthRepository(sessionStore)
    val syncRepository = JournalSyncRepository(
      journalRepository = repository,
      photoStorage = photoStorage,
      authRepository = authRepository,
      sessionStore = sessionStore,
    )
    val aiReflectRepository = AiReflectRepository(
      authRepository = authRepository,
      sessionStore = sessionStore,
    )
    val networkMonitor = NetworkMonitor(applicationContext)

    setContent {
      val viewModel: JournalViewModel = viewModel(
        factory = JournalViewModel.factory(
          repository = repository,
          photoStorage = photoStorage,
          authRepository = authRepository,
          syncRepository = syncRepository,
          aiReflectRepository = aiReflectRepository,
          networkMonitor = networkMonitor,
        ),
      )
      val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
      val aiReflectEnabled by viewModel.aiReflectEnabled.collectAsStateWithLifecycle()
      val reflectQuestions by viewModel.reflectQuestions.collectAsStateWithLifecycle()
      val authState by viewModel.authUiState.collectAsStateWithLifecycle()
      val entries by viewModel.entries.collectAsStateWithLifecycle()
      val photosByEntry by viewModel.activePhotosByEntry.collectAsStateWithLifecycle()
      val newEntryState by viewModel.newEntryState.collectAsStateWithLifecycle()
      val isProcessingDetailPhoto by viewModel.isProcessingDetailPhoto.collectAsStateWithLifecycle()

      JournalTheme(themeMode = themeMode) {
        JournalApp(
          themeMode = themeMode,
          onThemeModeChange = viewModel::setThemeMode,
          aiReflectEnabled = aiReflectEnabled,
          onAiReflectEnabledChange = viewModel::setAiReflectEnabled,
          reflectQuestions = reflectQuestions,
          onDismissReflectSheet = viewModel::dismissReflectSheet,
          authState = authState,
          onAuthEmailChange = viewModel::onAuthEmailChange,
          onAuthPasswordChange = viewModel::onAuthPasswordChange,
          onLogInClick = viewModel::logIn,
          onSignUpClick = viewModel::signUp,
          onLogOutClick = viewModel::logOut,
          onSyncNowClick = { viewModel.syncNow(showFeedback = true) },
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
