package com.example

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.data.AiCaptionRepository
import com.example.data.AiReflectRepository
import com.example.data.AiReviewRepository
import com.example.data.AppLockRepository
import com.example.data.AppUpdateManager
import com.example.data.ChartAutofillRepository
import com.example.data.DailyReminderRepository
import com.example.data.DailyReminderScheduler
import com.example.data.JournalExportManager
import com.example.data.JournalRepository
import com.example.data.JournalSyncRepository
import com.example.data.NetworkMonitor
import com.example.data.SupabaseAuthRepository
import com.example.data.TradeRepository
import com.example.data.local.JournalDatabase
import com.example.data.local.PhotoStorageManager
import com.example.data.local.SessionStore
import com.example.ui.JournalApp
import com.example.ui.JournalViewModel
import com.example.ui.TradeStatsViewModel
import com.example.ui.TradeViewModel
import com.example.ui.screens.AppLockScreen
import com.example.ui.theme.JournalTheme
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {
  private lateinit var journalViewModel: JournalViewModel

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
    val tradeRepository = TradeRepository(
      database = database,
      tradeDao = database.tradeDao(),
      tradeObservationDao = database.tradeObservationDao(),
      observationFieldDefDao = database.observationFieldDefDao(),
      tradePhotoDao = database.tradePhotoDao(),
      tradeFlowItemDao = database.tradeFlowItemDao(),
      sessionStore = sessionStore,
    )
    val authRepository = SupabaseAuthRepository(sessionStore)
    val syncRepository = JournalSyncRepository(
      journalRepository = repository,
      tradeRepository = tradeRepository,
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
    val appLockRepository = AppLockRepository(
      context = applicationContext,
      sessionStore = sessionStore,
    )
    val dailyReminderRepository = DailyReminderRepository(
      context = applicationContext,
      sessionStore = sessionStore,
      scheduler = DailyReminderScheduler(applicationContext),
    )
    val exportManager = JournalExportManager(applicationContext)
    val appUpdateManager = AppUpdateManager(
      context = applicationContext,
      baseOkHttpClient = authRepository.okHttpClient,
    )
    val networkMonitor = NetworkMonitor(applicationContext)
    val chartAutofillRepository = ChartAutofillRepository(
      authRepository = authRepository,
      sessionStore = sessionStore,
      photoStorage = photoStorage,
      networkMonitor = networkMonitor,
    )

    val viewModel = ViewModelProvider(
      this,
      JournalViewModel.factory(
        repository = repository,
        photoStorage = photoStorage,
        authRepository = authRepository,
        syncRepository = syncRepository,
        aiReflectRepository = aiReflectRepository,
        aiCaptionRepository = aiCaptionRepository,
        aiReviewRepository = aiReviewRepository,
        chartAutofillRepository = chartAutofillRepository,
        appLockRepository = appLockRepository,
        dailyReminderRepository = dailyReminderRepository,
        exportManager = exportManager,
        appUpdateManager = appUpdateManager,
        networkMonitor = networkMonitor,
      ),
    )[JournalViewModel::class.java]
    journalViewModel = viewModel
    val tradeViewModel = ViewModelProvider(
      this,
      TradeViewModel.Factory.create(
        repository = tradeRepository,
        photoStorage = photoStorage,
        moshi = authRepository.moshi,
        chartAutofillRepository = chartAutofillRepository,
        onTradesChanged = viewModel::triggerSilentSyncIfSignedIn,
      ),
    )[TradeViewModel::class.java]
    val tradeStatsViewModel = ViewModelProvider(
      this,
      TradeStatsViewModel.Factory.create(repository = tradeRepository),
    )[TradeStatsViewModel::class.java]

    lifecycleScope.launch {
      repeatOnLifecycle(Lifecycle.State.STARTED) {
        viewModel.appLockConfig.collect { config ->
          if (config.hideInRecents) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
          } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
          }
        }
      }
    }

    setContent {
      val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
      val lockGateState by viewModel.appLockGateState.collectAsStateWithLifecycle()
      val appLockConfig by viewModel.appLockConfig.collectAsStateWithLifecycle()
      val authState by viewModel.authUiState.collectAsStateWithLifecycle()

      JournalTheme(themeMode = themeMode) {
        if (!lockGateState.isLoaded) {
          Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
          ) {}
        } else if (lockGateState.isLocked) {
          val lockScreenState by viewModel.appLockScreenUiState.collectAsStateWithLifecycle()
          val forgotPinState by viewModel.forgotPinState.collectAsStateWithLifecycle()
          val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()

          AppLockScreen(
            uiState = lockScreenState,
            forgotPinState = forgotPinState,
            signedInEmail = authState.session?.email,
            isOnline = isOnline,
            isSupabaseConfigured = authState.isSupabaseConfigured,
            onUnlockWithPin = viewModel::unlockWithPin,
            onBiometricUnlocked = viewModel::unlockWithBiometric,
            onOpenForgotPin = viewModel::openForgotPin,
            onDismissForgotPin = viewModel::dismissForgotPin,
            onVerifyAccountPassword = viewModel::verifyAccountPasswordForPinReset,
            onResetForgottenPin = viewModel::resetForgottenPin,
          )
        } else {
          val aiReflectEnabled by viewModel.aiReflectEnabled.collectAsStateWithLifecycle()
          val aiCaptionEnabled by viewModel.aiCaptionEnabled.collectAsStateWithLifecycle()
          val aiReviewEnabled by viewModel.aiReviewEnabled.collectAsStateWithLifecycle()
          val aiChartReadingEnabled by viewModel.aiChartReadingEnabled.collectAsStateWithLifecycle()
          val reviewState by viewModel.reviewUiState.collectAsStateWithLifecycle()
          val dailyReminderConfig by viewModel.dailyReminderConfig.collectAsStateWithLifecycle()
          val exportState by viewModel.exportUiState.collectAsStateWithLifecycle()
          val verifyPinState by viewModel.verifyPinDialogState.collectAsStateWithLifecycle()
          val lockoutRemainingSeconds by viewModel.lockoutRemainingSeconds.collectAsStateWithLifecycle()
          val updateState by viewModel.updateUiState.collectAsStateWithLifecycle()
          val reflectQuestions by viewModel.reflectQuestions.collectAsStateWithLifecycle()
          val isSuggestingCaption by viewModel.isSuggestingCaption.collectAsStateWithLifecycle()
          val captionSheetState by viewModel.captionSheetState.collectAsStateWithLifecycle()
          val pendingDetailCaption by viewModel.pendingDetailCaption.collectAsStateWithLifecycle()
          val entries by viewModel.filteredEntries.collectAsStateWithLifecycle()
          val entriesFilterState by viewModel.entriesFilterState.collectAsStateWithLifecycle()
          val photosByEntry by viewModel.activePhotosByEntry.collectAsStateWithLifecycle()
          val newEntryState by viewModel.newEntryState.collectAsStateWithLifecycle()
          val isProcessingDetailPhoto by viewModel.isProcessingDetailPhoto.collectAsStateWithLifecycle()

          JournalApp(
            themeMode = themeMode,
            onThemeModeChange = viewModel::setThemeMode,
            aiReflectEnabled = aiReflectEnabled,
            onAiReflectEnabledChange = viewModel::setAiReflectEnabled,
            aiCaptionEnabled = aiCaptionEnabled,
            onAiCaptionEnabledChange = viewModel::setAiCaptionEnabled,
            aiReviewEnabled = aiReviewEnabled,
            onAiReviewEnabledChange = viewModel::setAiReviewEnabled,
            aiChartReadingEnabled = aiChartReadingEnabled,
            onAiChartReadingEnabledChange = viewModel::setAiChartReadingEnabled,
            reviewState = reviewState,
            onSelectReviewPeriod = viewModel::selectReviewPeriod,
            onPreviousReviewPeriodClick = viewModel::previousReviewPeriod,
            onNextReviewPeriodClick = viewModel::nextReviewPeriod,
            onGenerateReviewClick = viewModel::generatePeriodReview,
            appLockConfig = appLockConfig,
            isBiometricSupported = viewModel.isBiometricSupported,
            verifyPinState = verifyPinState,
            lockoutRemainingSeconds = lockoutRemainingSeconds,
            onResetVerifyPinState = viewModel::resetVerifyPinDialogState,
            onVerifyCurrentPin = viewModel::verifyCurrentPinForSettings,
            onEnableAppLockWithPin = viewModel::enableAppLockWithPin,
            onChangePin = viewModel::changePin,
            onDisableAppLock = viewModel::disableAppLock,
            onBiometricEnabledChange = viewModel::setBiometricUnlockEnabled,
            onLockDelayChange = viewModel::setLockDelayOption,
            onHideInRecentsChange = viewModel::setHideInRecents,
            dailyReminderConfig = dailyReminderConfig,
            onDailyReminderEnabledChange = viewModel::setDailyReminderEnabled,
            onDailyReminderTimeChange = viewModel::setDailyReminderTime,
            exportState = exportState,
            exportDocumentEvents = viewModel.exportDocumentEvents,
            onSelectExportRange = viewModel::selectExportRange,
            onSetExportCustomDateRange = viewModel::setExportCustomDateRange,
            onSelectExportFormat = viewModel::selectExportFormat,
            onSetExportIncludePhotos = viewModel::setExportIncludePhotos,
            onRequestExportClick = viewModel::requestExport,
            onExportToUri = viewModel::exportEntriesToUri,
            onExportCancelled = viewModel::cancelPendingExport,
            onExternalAppFlowStarting = viewModel::onExternalAppFlowStarting,
            onCancelExternalAppFlow = viewModel::cancelExternalAppFlow,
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
            entriesFilterState = entriesFilterState,
            onSearchQueryChange = viewModel::onSearchQueryChange,
            onToggleMoodFilter = viewModel::toggleMoodFilter,
            onSelectDateFilter = viewModel::selectDateFilter,
            onClearEntriesFilters = viewModel::clearEntriesFilters,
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
            tradeViewModel = tradeViewModel,
            tradeStatsViewModel = tradeStatsViewModel,
          )
        }
      }
    }
  }

  override fun onStart() {
    super.onStart()
    journalViewModel.onAppForegrounded()
  }

  override fun onStop() {
    super.onStop()
    journalViewModel.onAppBackgrounded(isChangingConfigurations)
  }
}
