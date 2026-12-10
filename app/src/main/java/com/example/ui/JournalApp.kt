package com.example.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.AppLockConfig
import com.example.model.DailyReminderConfig
import com.example.model.EntriesDateFilter
import com.example.model.EntriesFilterState
import com.example.model.ExportFormat
import com.example.model.ExportRangeOption
import com.example.model.JournalEntry
import com.example.model.JournalPhoto
import com.example.model.LockDelayOption
import com.example.model.Mood
import com.example.model.ReviewPeriod
import com.example.ui.components.CaptionBottomSheet
import com.example.ui.components.ReflectBottomSheet
import com.example.ui.navigation.JournalDestination
import com.example.ui.screens.EntriesScreen
import com.example.ui.screens.EntryDetailScreen
import com.example.ui.screens.NewEntryScreen
import com.example.ui.screens.ReviewScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import java.io.File

@Composable
fun JournalApp(
  themeMode: ThemeMode,
  onThemeModeChange: (ThemeMode) -> Unit,
  aiReflectEnabled: Boolean,
  onAiReflectEnabledChange: (Boolean) -> Unit,
  aiCaptionEnabled: Boolean,
  onAiCaptionEnabledChange: (Boolean) -> Unit,
  aiReviewEnabled: Boolean,
  onAiReviewEnabledChange: (Boolean) -> Unit,
  reviewState: ReviewUiState,
  onSelectReviewPeriod: (ReviewPeriod) -> Unit,
  onPreviousReviewPeriodClick: () -> Unit,
  onNextReviewPeriodClick: () -> Unit,
  onGenerateReviewClick: () -> Unit,
  appLockConfig: AppLockConfig,
  isBiometricSupported: Boolean,
  verifyPinState: VerifyPinDialogUiState,
  lockoutRemainingSeconds: Long,
  onResetVerifyPinState: () -> Unit,
  onVerifyCurrentPin: (String, () -> Unit) -> Unit,
  onEnableAppLockWithPin: (String) -> Unit,
  onChangePin: (String) -> Unit,
  onDisableAppLock: () -> Unit,
  onBiometricEnabledChange: (Boolean) -> Unit,
  onLockDelayChange: (LockDelayOption) -> Unit,
  onHideInRecentsChange: (Boolean) -> Unit,
  dailyReminderConfig: DailyReminderConfig,
  onDailyReminderEnabledChange: (Boolean) -> Unit,
  onDailyReminderTimeChange: (Int, Int) -> Unit,
  exportState: ExportUiState,
  exportDocumentEvents: Flow<ExportDocumentLaunchRequest>,
  onSelectExportRange: (ExportRangeOption) -> Unit,
  onSetExportCustomDateRange: (Long?, Long?) -> Unit,
  onSelectExportFormat: (ExportFormat) -> Unit,
  onSetExportIncludePhotos: (Boolean) -> Unit,
  onRequestExportClick: () -> Unit,
  onExportToUri: (Uri) -> Unit,
  onExportCancelled: () -> Unit,
  onExternalAppFlowStarting: () -> Unit,
  onCancelExternalAppFlow: () -> Unit,
  updateState: AppUpdateUiState,
  updateIntentEvents: Flow<Intent>,
  onCheckForUpdatesClick: () -> Unit,
  onDownloadAndInstallUpdateClick: () -> Unit,
  reflectQuestions: List<String>?,
  onDismissReflectSheet: () -> Unit,
  isSuggestingCaption: Boolean,
  captionSheetState: CaptionSheetState?,
  pendingDetailCaption: PendingDetailCaption?,
  onSuggestPhotoCaption: (String, Mood, JournalPhoto, Boolean) -> Unit,
  onAddCaptionToEntryText: () -> Unit,
  onConsumePendingDetailCaption: () -> Unit,
  onDismissCaptionSheet: () -> Unit,
  authState: AuthUiState,
  onAuthEmailChange: (String) -> Unit,
  onAuthPasswordChange: (String) -> Unit,
  onLogInClick: () -> Unit,
  onSignUpClick: () -> Unit,
  onLogOutClick: () -> Unit,
  onSyncNowClick: () -> Unit,
  entries: List<JournalEntry>,
  entriesFilterState: EntriesFilterState,
  onSearchQueryChange: (String) -> Unit,
  onToggleMoodFilter: (Mood) -> Unit,
  onSelectDateFilter: (EntriesDateFilter) -> Unit,
  onClearEntriesFilters: () -> Unit,
  photosByEntry: Map<String, List<JournalPhoto>>,
  newEntryState: NewEntryUiState,
  isProcessingDetailPhoto: Boolean,
  feedbackFlow: Flow<UiFeedback>,
  observeEntry: (String) -> Flow<JournalEntry?>,
  observePhotosForEntry: (String) -> Flow<List<JournalPhoto>>,
  onTitleChange: (String) -> Unit,
  onBodyChange: (String) -> Unit,
  onMoodSelected: (Mood) -> Unit,
  onAddDraftPhotos: (List<Uri>) -> Unit,
  onCreateCameraCapture: () -> Pair<File, Uri>,
  onDraftCameraCaptured: (File, Uri, Boolean) -> Unit,
  onRemoveDraftPhoto: (JournalPhoto) -> Unit,
  onAddEntryPhotos: (String, Int, List<Uri>) -> Unit,
  onEntryCameraCaptured: (String, Int, File, Uri, Boolean) -> Unit,
  onRemoveEntryPhoto: (JournalPhoto) -> Unit,
  onShowMessage: (Int) -> Unit,
  onSaveEntry: () -> Unit,
  onUpdateEntry: (JournalEntry, String, String, Mood, Boolean, () -> Unit) -> Unit,
  onDeleteEntry: (JournalEntry) -> Unit,
  onRestoreEntry: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  var currentTab by rememberSaveable { mutableStateOf(JournalDestination.Entries) }
  var selectedEntryId by rememberSaveable { mutableStateOf<String?>(null) }
  val isDetailScreen = selectedEntryId != null
  val snackbarHostState = remember { SnackbarHostState() }
  val context = LocalContext.current

  if (!isDetailScreen && currentTab != JournalDestination.Entries) {
    BackHandler { currentTab = JournalDestination.Entries }
  }

  LaunchedEffect(feedbackFlow) {
    feedbackFlow.collect { feedback ->
      snackbarHostState.currentSnackbarData?.dismiss()
      when (feedback) {
        UiFeedback.Saved ->
          snackbarHostState.showSnackbar(context.getString(R.string.new_entry_saved_message))
        UiFeedback.Updated ->
          snackbarHostState.showSnackbar(context.getString(R.string.entry_updated_message))
        UiFeedback.Empty ->
          snackbarHostState.showSnackbar(context.getString(R.string.new_entry_empty_error))
        UiFeedback.Error ->
          snackbarHostState.showSnackbar(context.getString(R.string.new_entry_save_error))
        is UiFeedback.Message ->
          snackbarHostState.showSnackbar(context.getString(feedback.messageRes))
        is UiFeedback.Deleted -> {
          val result = snackbarHostState.showSnackbar(
            message = context.getString(R.string.entry_deleted_message),
            actionLabel = context.getString(R.string.action_undo),
            duration = SnackbarDuration.Short,
          )
          if (result == SnackbarResult.ActionPerformed) {
            onRestoreEntry(feedback.entryId)
          }
        }
      }
    }
  }

  LaunchedEffect(updateIntentEvents) {
    updateIntentEvents.collect { intent ->
      onExternalAppFlowStarting()
      runCatching {
        context.startActivity(intent)
      }.onFailure {
        onCancelExternalAppFlow()
        onShowMessage(R.string.settings_updates_install_error)
      }
    }
  }

  val navigateToTab: (JournalDestination) -> Unit = { destination ->
    selectedEntryId = null
    currentTab = destination
  }

  BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val useNavRail = maxWidth >= 600.dp

    if (useNavRail) {
      Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      ) { innerPadding ->
        Row(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
        ) {
          if (!isDetailScreen) {
            NavigationRail(
              containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
              JournalDestination.entries.forEach { destination ->
                val selected = currentTab == destination
                NavigationRailItem(
                  selected = selected,
                  onClick = { navigateToTab(destination) },
                  icon = {
                    Icon(
                      imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                      contentDescription = stringResource(destination.labelRes),
                    )
                  },
                  label = { Text(text = stringResource(destination.labelRes)) },
                  modifier = Modifier.testTag(destination.testTag),
                )
              }
            }
          }

          JournalScreenContent(
            currentTab = currentTab,
            selectedEntryId = selectedEntryId,
            themeMode = themeMode,
            onThemeModeChange = onThemeModeChange,
            aiReflectEnabled = aiReflectEnabled,
            onAiReflectEnabledChange = onAiReflectEnabledChange,
            aiCaptionEnabled = aiCaptionEnabled,
            onAiCaptionEnabledChange = onAiCaptionEnabledChange,
            aiReviewEnabled = aiReviewEnabled,
            onAiReviewEnabledChange = onAiReviewEnabledChange,
            reviewState = reviewState,
            onSelectReviewPeriod = onSelectReviewPeriod,
            onPreviousReviewPeriodClick = onPreviousReviewPeriodClick,
            onNextReviewPeriodClick = onNextReviewPeriodClick,
            onGenerateReviewClick = onGenerateReviewClick,
            appLockConfig = appLockConfig,
            isBiometricSupported = isBiometricSupported,
            verifyPinState = verifyPinState,
            lockoutRemainingSeconds = lockoutRemainingSeconds,
            onResetVerifyPinState = onResetVerifyPinState,
            onVerifyCurrentPin = onVerifyCurrentPin,
            onEnableAppLockWithPin = onEnableAppLockWithPin,
            onChangePin = onChangePin,
            onDisableAppLock = onDisableAppLock,
            onBiometricEnabledChange = onBiometricEnabledChange,
            onLockDelayChange = onLockDelayChange,
            onHideInRecentsChange = onHideInRecentsChange,
            dailyReminderConfig = dailyReminderConfig,
            onDailyReminderEnabledChange = onDailyReminderEnabledChange,
            onDailyReminderTimeChange = onDailyReminderTimeChange,
            exportState = exportState,
            exportDocumentEvents = exportDocumentEvents,
            onSelectExportRange = onSelectExportRange,
            onSetExportCustomDateRange = onSetExportCustomDateRange,
            onSelectExportFormat = onSelectExportFormat,
            onSetExportIncludePhotos = onSetExportIncludePhotos,
            onRequestExportClick = onRequestExportClick,
            onExportToUri = onExportToUri,
            onExportCancelled = onExportCancelled,
            onExternalAppFlowStarting = onExternalAppFlowStarting,
            onCancelExternalAppFlow = onCancelExternalAppFlow,
            updateState = updateState,
            onCheckForUpdatesClick = onCheckForUpdatesClick,
            onDownloadAndInstallUpdateClick = onDownloadAndInstallUpdateClick,
            isSuggestingCaption = isSuggestingCaption,
            pendingDetailCaption = pendingDetailCaption,
            onSuggestPhotoCaption = onSuggestPhotoCaption,
            onConsumePendingDetailCaption = onConsumePendingDetailCaption,
            authState = authState,
            onAuthEmailChange = onAuthEmailChange,
            onAuthPasswordChange = onAuthPasswordChange,
            onLogInClick = onLogInClick,
            onSignUpClick = onSignUpClick,
            onLogOutClick = onLogOutClick,
            onSyncNowClick = onSyncNowClick,
            entries = entries,
            entriesFilterState = entriesFilterState,
            onSearchQueryChange = onSearchQueryChange,
            onToggleMoodFilter = onToggleMoodFilter,
            onSelectDateFilter = onSelectDateFilter,
            onClearEntriesFilters = onClearEntriesFilters,
            photosByEntry = photosByEntry,
            newEntryState = newEntryState,
            isProcessingDetailPhoto = isProcessingDetailPhoto,
            observeEntry = observeEntry,
            observePhotosForEntry = observePhotosForEntry,
            onTitleChange = onTitleChange,
            onBodyChange = onBodyChange,
            onMoodSelected = onMoodSelected,
            onAddDraftPhotos = onAddDraftPhotos,
            onCreateCameraCapture = onCreateCameraCapture,
            onDraftCameraCaptured = onDraftCameraCaptured,
            onRemoveDraftPhoto = onRemoveDraftPhoto,
            onAddEntryPhotos = onAddEntryPhotos,
            onEntryCameraCaptured = onEntryCameraCaptured,
            onRemoveEntryPhoto = onRemoveEntryPhoto,
            onShowMessage = onShowMessage,
            onSaveClick = onSaveEntry,
            onUpdateEntry = onUpdateEntry,
            onDeleteEntry = onDeleteEntry,
            onEntryClick = { entryId -> selectedEntryId = entryId },
            onCloseDetail = { selectedEntryId = null },
            onNavigateToNewEntry = { navigateToTab(JournalDestination.NewEntry) },
            modifier = Modifier.weight(1f),
          )
        }
      }
    } else {
      Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
          if (!isDetailScreen) {
            NavigationBar(
              containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
              JournalDestination.entries.forEach { destination ->
                val selected = currentTab == destination
                NavigationBarItem(
                  selected = selected,
                  onClick = { navigateToTab(destination) },
                  icon = {
                    Icon(
                      imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                      contentDescription = stringResource(destination.labelRes),
                    )
                  },
                  label = { Text(text = stringResource(destination.labelRes)) },
                  modifier = Modifier.testTag(destination.testTag),
                )
              }
            }
          }
        },
      ) { innerPadding ->
        JournalScreenContent(
          currentTab = currentTab,
          selectedEntryId = selectedEntryId,
          themeMode = themeMode,
          onThemeModeChange = onThemeModeChange,
          aiReflectEnabled = aiReflectEnabled,
          onAiReflectEnabledChange = onAiReflectEnabledChange,
          aiCaptionEnabled = aiCaptionEnabled,
          onAiCaptionEnabledChange = onAiCaptionEnabledChange,
          aiReviewEnabled = aiReviewEnabled,
          onAiReviewEnabledChange = onAiReviewEnabledChange,
          reviewState = reviewState,
          onSelectReviewPeriod = onSelectReviewPeriod,
          onPreviousReviewPeriodClick = onPreviousReviewPeriodClick,
          onNextReviewPeriodClick = onNextReviewPeriodClick,
          onGenerateReviewClick = onGenerateReviewClick,
          appLockConfig = appLockConfig,
          isBiometricSupported = isBiometricSupported,
          verifyPinState = verifyPinState,
          lockoutRemainingSeconds = lockoutRemainingSeconds,
          onResetVerifyPinState = onResetVerifyPinState,
          onVerifyCurrentPin = onVerifyCurrentPin,
          onEnableAppLockWithPin = onEnableAppLockWithPin,
          onChangePin = onChangePin,
          onDisableAppLock = onDisableAppLock,
          onBiometricEnabledChange = onBiometricEnabledChange,
          onLockDelayChange = onLockDelayChange,
          onHideInRecentsChange = onHideInRecentsChange,
          dailyReminderConfig = dailyReminderConfig,
          onDailyReminderEnabledChange = onDailyReminderEnabledChange,
          onDailyReminderTimeChange = onDailyReminderTimeChange,
          exportState = exportState,
          exportDocumentEvents = exportDocumentEvents,
          onSelectExportRange = onSelectExportRange,
          onSetExportCustomDateRange = onSetExportCustomDateRange,
          onSelectExportFormat = onSelectExportFormat,
          onSetExportIncludePhotos = onSetExportIncludePhotos,
          onRequestExportClick = onRequestExportClick,
          onExportToUri = onExportToUri,
          onExportCancelled = onExportCancelled,
          onExternalAppFlowStarting = onExternalAppFlowStarting,
          onCancelExternalAppFlow = onCancelExternalAppFlow,
          updateState = updateState,
          onCheckForUpdatesClick = onCheckForUpdatesClick,
          onDownloadAndInstallUpdateClick = onDownloadAndInstallUpdateClick,
          isSuggestingCaption = isSuggestingCaption,
          pendingDetailCaption = pendingDetailCaption,
          onSuggestPhotoCaption = onSuggestPhotoCaption,
          onConsumePendingDetailCaption = onConsumePendingDetailCaption,
          authState = authState,
          onAuthEmailChange = onAuthEmailChange,
          onAuthPasswordChange = onAuthPasswordChange,
          onLogInClick = onLogInClick,
          onSignUpClick = onSignUpClick,
          onLogOutClick = onLogOutClick,
          onSyncNowClick = onSyncNowClick,
          entries = entries,
          entriesFilterState = entriesFilterState,
          onSearchQueryChange = onSearchQueryChange,
          onToggleMoodFilter = onToggleMoodFilter,
          onSelectDateFilter = onSelectDateFilter,
          onClearEntriesFilters = onClearEntriesFilters,
          photosByEntry = photosByEntry,
          newEntryState = newEntryState,
          isProcessingDetailPhoto = isProcessingDetailPhoto,
          observeEntry = observeEntry,
          observePhotosForEntry = observePhotosForEntry,
          onTitleChange = onTitleChange,
          onBodyChange = onBodyChange,
          onMoodSelected = onMoodSelected,
          onAddDraftPhotos = onAddDraftPhotos,
          onCreateCameraCapture = onCreateCameraCapture,
          onDraftCameraCaptured = onDraftCameraCaptured,
          onRemoveDraftPhoto = onRemoveDraftPhoto,
          onAddEntryPhotos = onAddEntryPhotos,
          onEntryCameraCaptured = onEntryCameraCaptured,
          onRemoveEntryPhoto = onRemoveEntryPhoto,
          onShowMessage = onShowMessage,
          onSaveClick = onSaveEntry,
          onUpdateEntry = onUpdateEntry,
          onDeleteEntry = onDeleteEntry,
          onEntryClick = { entryId -> selectedEntryId = entryId },
          onCloseDetail = { selectedEntryId = null },
          onNavigateToNewEntry = { navigateToTab(JournalDestination.NewEntry) },
          modifier = Modifier.padding(innerPadding),
        )
      }
    }
  }

  if (!reflectQuestions.isNullOrEmpty()) {
    ReflectBottomSheet(
      questions = reflectQuestions,
      onDismiss = onDismissReflectSheet,
    )
  }

  if (captionSheetState != null) {
    CaptionBottomSheet(
      photo = captionSheetState.photo,
      caption = captionSheetState.caption,
      prompt = captionSheetState.prompt,
      onAddToEntryText = onAddCaptionToEntryText,
      onDismiss = onDismissCaptionSheet,
    )
  }
}

@Composable
private fun JournalScreenContent(
  currentTab: JournalDestination,
  selectedEntryId: String?,
  themeMode: ThemeMode,
  onThemeModeChange: (ThemeMode) -> Unit,
  aiReflectEnabled: Boolean,
  onAiReflectEnabledChange: (Boolean) -> Unit,
  aiCaptionEnabled: Boolean,
  onAiCaptionEnabledChange: (Boolean) -> Unit,
  aiReviewEnabled: Boolean,
  onAiReviewEnabledChange: (Boolean) -> Unit,
  reviewState: ReviewUiState,
  onSelectReviewPeriod: (ReviewPeriod) -> Unit,
  onPreviousReviewPeriodClick: () -> Unit,
  onNextReviewPeriodClick: () -> Unit,
  onGenerateReviewClick: () -> Unit,
  appLockConfig: AppLockConfig,
  isBiometricSupported: Boolean,
  verifyPinState: VerifyPinDialogUiState,
  lockoutRemainingSeconds: Long,
  onResetVerifyPinState: () -> Unit,
  onVerifyCurrentPin: (String, () -> Unit) -> Unit,
  onEnableAppLockWithPin: (String) -> Unit,
  onChangePin: (String) -> Unit,
  onDisableAppLock: () -> Unit,
  onBiometricEnabledChange: (Boolean) -> Unit,
  onLockDelayChange: (LockDelayOption) -> Unit,
  onHideInRecentsChange: (Boolean) -> Unit,
  dailyReminderConfig: DailyReminderConfig,
  onDailyReminderEnabledChange: (Boolean) -> Unit,
  onDailyReminderTimeChange: (Int, Int) -> Unit,
  exportState: ExportUiState,
  exportDocumentEvents: Flow<ExportDocumentLaunchRequest>,
  onSelectExportRange: (ExportRangeOption) -> Unit,
  onSetExportCustomDateRange: (Long?, Long?) -> Unit,
  onSelectExportFormat: (ExportFormat) -> Unit,
  onSetExportIncludePhotos: (Boolean) -> Unit,
  onRequestExportClick: () -> Unit,
  onExportToUri: (Uri) -> Unit,
  onExportCancelled: () -> Unit,
  onExternalAppFlowStarting: () -> Unit,
  onCancelExternalAppFlow: () -> Unit,
  updateState: AppUpdateUiState,
  onCheckForUpdatesClick: () -> Unit,
  onDownloadAndInstallUpdateClick: () -> Unit,
  isSuggestingCaption: Boolean,
  pendingDetailCaption: PendingDetailCaption?,
  onSuggestPhotoCaption: (String, Mood, JournalPhoto, Boolean) -> Unit,
  onConsumePendingDetailCaption: () -> Unit,
  authState: AuthUiState,
  onAuthEmailChange: (String) -> Unit,
  onAuthPasswordChange: (String) -> Unit,
  onLogInClick: () -> Unit,
  onSignUpClick: () -> Unit,
  onLogOutClick: () -> Unit,
  onSyncNowClick: () -> Unit,
  entries: List<JournalEntry>,
  entriesFilterState: EntriesFilterState,
  onSearchQueryChange: (String) -> Unit,
  onToggleMoodFilter: (Mood) -> Unit,
  onSelectDateFilter: (EntriesDateFilter) -> Unit,
  onClearEntriesFilters: () -> Unit,
  photosByEntry: Map<String, List<JournalPhoto>>,
  newEntryState: NewEntryUiState,
  isProcessingDetailPhoto: Boolean,
  observeEntry: (String) -> Flow<JournalEntry?>,
  observePhotosForEntry: (String) -> Flow<List<JournalPhoto>>,
  onTitleChange: (String) -> Unit,
  onBodyChange: (String) -> Unit,
  onMoodSelected: (Mood) -> Unit,
  onAddDraftPhotos: (List<Uri>) -> Unit,
  onCreateCameraCapture: () -> Pair<File, Uri>,
  onDraftCameraCaptured: (File, Uri, Boolean) -> Unit,
  onRemoveDraftPhoto: (JournalPhoto) -> Unit,
  onAddEntryPhotos: (String, Int, List<Uri>) -> Unit,
  onEntryCameraCaptured: (String, Int, File, Uri, Boolean) -> Unit,
  onRemoveEntryPhoto: (JournalPhoto) -> Unit,
  onShowMessage: (Int) -> Unit,
  onSaveClick: () -> Unit,
  onUpdateEntry: (JournalEntry, String, String, Mood, Boolean, () -> Unit) -> Unit,
  onDeleteEntry: (JournalEntry) -> Unit,
  onEntryClick: (String) -> Unit,
  onCloseDetail: () -> Unit,
  onNavigateToNewEntry: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(modifier = modifier.fillMaxSize()) {
    if (selectedEntryId != null) {
      val entryFlow = remember(selectedEntryId) { observeEntry(selectedEntryId) }
      val photosFlow = remember(selectedEntryId) { observePhotosForEntry(selectedEntryId) }
      val entry by entryFlow.collectAsStateWithLifecycle(initialValue = null)
      val entryPhotos by photosFlow.collectAsStateWithLifecycle(initialValue = emptyList())

      EntryDetailScreen(
        entry = entry,
        photos = entryPhotos,
        isProcessingPhoto = isProcessingDetailPhoto,
        showSuggestCaption = aiCaptionEnabled,
        isSuggestingCaption = isSuggestingCaption,
        pendingCaption = pendingDetailCaption,
        onConsumePendingCaption = onConsumePendingDetailCaption,
        onSuggestCaptionForPhoto = { entryId, mood, photo ->
          onSuggestPhotoCaption(entryId, mood, photo, false)
        },
        onBackClick = onCloseDetail,
        onAddPhotos = onAddEntryPhotos,
        onCreateCameraCapture = onCreateCameraCapture,
        onCameraCaptured = onEntryCameraCaptured,
        onRemovePhoto = onRemoveEntryPhoto,
        onShowMessage = onShowMessage,
        onExternalAppFlowStarting = onExternalAppFlowStarting,
        onCancelExternalAppFlow = onCancelExternalAppFlow,
        onSaveClick = { original, title, body, mood, hasPhotos ->
          onUpdateEntry(original, title, body, mood, hasPhotos, onCloseDetail)
        },
      )
    } else {
      when (currentTab) {
        JournalDestination.Entries -> EntriesScreen(
          entries = entries,
          filterState = entriesFilterState,
          photosByEntry = photosByEntry,
          onSearchQueryChange = onSearchQueryChange,
          onToggleMoodFilter = onToggleMoodFilter,
          onSelectDateFilter = onSelectDateFilter,
          onClearFilters = onClearEntriesFilters,
          onEntryClick = onEntryClick,
          onDeleteEntry = onDeleteEntry,
          onNavigateToNewEntry = onNavigateToNewEntry,
        )
        JournalDestination.NewEntry -> NewEntryScreen(
          uiState = newEntryState,
          showSuggestCaption = aiCaptionEnabled,
          isSuggestingCaption = isSuggestingCaption,
          onSuggestCaptionForPhoto = { entryId, mood, photo ->
            onSuggestPhotoCaption(entryId, mood, photo, true)
          },
          onTitleChange = onTitleChange,
          onBodyChange = onBodyChange,
          onMoodSelected = onMoodSelected,
          onAddPhotos = onAddDraftPhotos,
          onCreateCameraCapture = onCreateCameraCapture,
          onCameraCaptured = onDraftCameraCaptured,
          onRemovePhoto = onRemoveDraftPhoto,
          onShowMessage = onShowMessage,
          onExternalAppFlowStarting = onExternalAppFlowStarting,
          onCancelExternalAppFlow = onCancelExternalAppFlow,
          onSaveClick = onSaveClick,
        )
        JournalDestination.Review -> ReviewScreen(
          uiState = reviewState,
          onSelectPeriod = onSelectReviewPeriod,
          onPreviousPeriodClick = onPreviousReviewPeriodClick,
          onNextPeriodClick = onNextReviewPeriodClick,
          onGenerateReviewClick = onGenerateReviewClick,
        )
        JournalDestination.Settings -> SettingsScreen(
          themeMode = themeMode,
          onThemeModeChange = onThemeModeChange,
          aiReflectEnabled = aiReflectEnabled,
          onAiReflectEnabledChange = onAiReflectEnabledChange,
          aiCaptionEnabled = aiCaptionEnabled,
          onAiCaptionEnabledChange = onAiCaptionEnabledChange,
          aiReviewEnabled = aiReviewEnabled,
          onAiReviewEnabledChange = onAiReviewEnabledChange,
          appLockConfig = appLockConfig,
          isBiometricSupported = isBiometricSupported,
          verifyPinState = verifyPinState,
          lockoutRemainingSeconds = lockoutRemainingSeconds,
          onResetVerifyPinState = onResetVerifyPinState,
          onVerifyCurrentPin = onVerifyCurrentPin,
          onEnableAppLockWithPin = onEnableAppLockWithPin,
          onChangePin = onChangePin,
          onDisableAppLock = onDisableAppLock,
          onBiometricEnabledChange = onBiometricEnabledChange,
          onLockDelayChange = onLockDelayChange,
          onHideInRecentsChange = onHideInRecentsChange,
          dailyReminderConfig = dailyReminderConfig,
          onDailyReminderEnabledChange = onDailyReminderEnabledChange,
          onDailyReminderTimeChange = onDailyReminderTimeChange,
          exportState = exportState,
          exportDocumentEvents = exportDocumentEvents,
          onSelectExportRange = onSelectExportRange,
          onSetExportCustomDateRange = onSetExportCustomDateRange,
          onSelectExportFormat = onSelectExportFormat,
          onSetExportIncludePhotos = onSetExportIncludePhotos,
          onRequestExportClick = onRequestExportClick,
          onExportToUri = onExportToUri,
          onExportCancelled = onExportCancelled,
          onExternalAppFlowStarting = onExternalAppFlowStarting,
          onCancelExternalAppFlow = onCancelExternalAppFlow,
          onShowMessage = onShowMessage,
          updateState = updateState,
          onCheckForUpdatesClick = onCheckForUpdatesClick,
          onDownloadAndInstallUpdateClick = onDownloadAndInstallUpdateClick,
          authState = authState,
          onAuthEmailChange = onAuthEmailChange,
          onAuthPasswordChange = onAuthPasswordChange,
          onLogInClick = onLogInClick,
          onSignUpClick = onSignUpClick,
          onLogOutClick = onLogOutClick,
          onSyncNowClick = onSyncNowClick,
        )
      }
    }
  }
}
