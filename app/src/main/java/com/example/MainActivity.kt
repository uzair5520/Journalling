package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AiCaptionRepository
import com.example.data.AiReflectRepository
import com.example.data.AiReviewRepository
import com.example.data.AppUpdateManager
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
    val aiCaptionRepository = AiCaptionRepository(
      authRepository = authRepository,
      sessionStore = sessionStore,
      photoStorage = photoStorage,
    )
    val aiReviewRepository = AiReviewRepository(
      authRepository = authRepository,
      sessionStore = sessionStore,
    )
    val appUpdateManager = AppUpdateManager(
      context = applicationContext,
      baseOkHttpClient = authRepository.okHttpClient,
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
          aiCaptionRepository = aiCaptionRepository,
          aiReviewRepository = aiReviewRepository,
          appUpdateManager = appUpdateManager,
          networkMonitor = networkMonitor,
        ),
      )
      val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
      val aiReflectEnabled by viewModel.aiReflectEnabled.collectAsStateWithLifecycle()
      val aiCaptionEnabled by viewModel.aiCaptionEnabled.collectAsStateWithLifecycle()
      val aiReviewEnabled by viewModel.aiReviewEnabled.collectAsStateWithLifecycle()
      val reviewState by viewModel.reviewUiState.collectAsStateWithLifecycle()
      val updateState by viewModel.updateUiState.collectAsStateWithLifecycle()
      val reflectQuestions by viewModel.reflectQuestions.collectAsStateWithLifecycle()
      val isSuggestingCaption by viewModel.isSuggestingCaption.collectAsStateWithLifecycle()
      val captionSheetState by viewModel.captionSheetState.collectAsStateWithLifecycle()
      val pendingDetailCaption by viewModel.pendingDetailCaption.collectAsStateWithLifecycle()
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
          aiCaptionEnabled = aiCaptionEnabled,
          onAiCaptionEnabledChange = viewModel::setAiCaptionEnabled,
          aiReviewEnabled = aiReviewEnabled,
          onAiReviewEnabledChange = viewModel::setAiReviewEnabled,
          reviewState = reviewState,
          onSelectReviewPeriod = viewModel::selectReviewPeriod,
          onPreviousReviewPeriodClick = viewModel::previousReviewPeriod,
          onNextReviewPeriodClick = viewModel::nextReviewPeriod,
          onGenerateReviewClick = viewModel::generatePeriodReview,
          updateState = updateState,
          updateIntentEvents = viewModel.updateIntentEvents,
          onCheckForUpdatesClick = viewModel::checkForUpdates,
          onDownloadAndInstallUpdateClick = viewModel::downloadAndInstallUpdate,
          reflectQuestions = reflectQuestions,
          onDismissReflectSheet = viewModel::dismissReflectSheet,
          isSuggestingCaption = isSuggestingCaption,
          captionSheetState = captionSheetState,
          pendingDetailCaption = pendingDetailCaption,
          onSuggestPhotoCaption = viewModel::suggestPhotoCaption,
          onAddCaptionToEntryText = viewModel::addCaptionToEntryText,
          onConsumePendingDetailCaption = viewModel::consumePendingDetailCaption,
          onDismissCaptionSheet = viewModel::dismissCaptionSheet,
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
