package com.example.ui

import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import android.util.Patterns
import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.AiCaptionRepository
import com.example.data.AiReflectRepository
import com.example.data.AiReviewRepository
import com.example.data.AppLockRepository
import com.example.data.AppUpdateManager
import com.example.data.AuthResult
import com.example.data.CaptionResult
import com.example.data.ChartAutofillRepository
import com.example.data.DailyReminderRepository
import com.example.data.ExportWriteResult
import com.example.data.JournalExportManager
import com.example.data.JournalRepository
import com.example.data.JournalSyncRepository
import com.example.data.NetworkMonitor
import com.example.data.ReviewResult
import com.example.data.SupabaseAuthRepository
import com.example.data.SyncResult
import com.example.data.UpdateCheckResult
import com.example.data.UpdateDownloadResult
import com.example.data.local.PhotoStorageManager
import com.example.data.local.UserSession
import com.example.model.AppLockConfig
import com.example.model.DailyReminderConfig
import com.example.model.DateFilterOption
import com.example.model.EntriesDateFilter
import com.example.model.EntriesFilterState
import com.example.model.EntriesFilterUtils
import com.example.model.ExportFormat
import com.example.model.ExportRangeOption
import com.example.model.JournalEntry
import com.example.model.JournalPhoto
import com.example.model.LockDelayOption
import com.example.model.MAX_PHOTOS_PER_ENTRY
import com.example.model.Mood
import com.example.model.PeriodReviewContent
import com.example.model.PinVerificationResult
import com.example.model.ReviewPeriod
import com.example.model.ReviewPeriodCalculator
import com.example.model.ReviewPeriodStats
import com.example.model.ReviewPeriodWindow
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

@Immutable
data class NewEntryUiState(
  val draftEntryId: String = UUID.randomUUID().toString(),
  val title: String = "",
  val body: String = "",
  val dateMillis: Long = System.currentTimeMillis(),
  val selectedMood: Mood = Mood.CALM,
  val photos: List<JournalPhoto> = emptyList(),
  val isProcessingPhoto: Boolean = false,
)

@Immutable
data class AuthUiState(
  val emailInput: String = "",
  val passwordInput: String = "",
  val session: UserSession? = null,
  val isSupabaseConfigured: Boolean = false,
  val isLoading: Boolean = false,
  val isSyncing: Boolean = false,
  val lastSyncedAtMillis: Long? = null,
  val syncStatusMessageRes: Int? = null,
  val inlineMessageRes: Int? = null,
  val inlineErrorText: String? = null,
)

data class CaptionSheetState(
  val entryId: String,
  val isNewEntry: Boolean,
  val photo: JournalPhoto,
  val caption: String,
  val prompt: String,
)

data class PendingDetailCaption(
  val entryId: String,
  val caption: String,
)

@Immutable
data class AppUpdateUiState(
  val versionName: String,
  val versionCode: Long,
  val isChecking: Boolean = false,
  val isDownloading: Boolean = false,
  val downloadProgress: Float? = null,
  val availableBuild: Long? = null,
  val downloadUrl: String? = null,
  val assetSize: Long = 0L,
  val downloadedApkPath: String? = null,
  @StringRes val statusMessageRes: Int? = null,
  val statusArg: Long? = null,
  val isError: Boolean = false,
  val needsInstallPermission: Boolean = false,
)

@Immutable
data class ReviewUiState(
  val window: ReviewPeriodWindow = ReviewPeriodCalculator.buildWindow(ReviewPeriod.WEEK, 0),
  val stats: ReviewPeriodStats = ReviewPeriodStats(
    entryCount = 0,
    activeDays = 0,
    photoCount = 0,
    moodCounts = emptyMap(),
  ),
  val aiReviewEnabled: Boolean = false,
  val isSignedIn: Boolean = false,
  val cachedReview: PeriodReviewContent? = null,
  val isGenerating: Boolean = false,
  @StringRes val errorMessageRes: Int? = null,
  val errorMessageText: String? = null,
)

data class AppLockGateState(
  val isLoaded: Boolean = false,
  val isLocked: Boolean = false,
)

data class AppLockScreenUiState(
  val lockSessionId: Long = 0L,
  val isVerifying: Boolean = false,
  val remainingTries: Int? = null,
  val lockoutRemainingSeconds: Long = 0L,
  val canUseBiometric: Boolean = false,
)

@Immutable
data class VerifyPinDialogUiState(
  val isVerifying: Boolean = false,
  val remainingTries: Int? = null,
)

@Immutable
data class ForgotPinUiState(
  val isVerifyingPassword: Boolean = false,
  val isPasswordVerified: Boolean = false,
  @StringRes val errorMessageRes: Int? = null,
  val errorText: String? = null,
)

@Immutable
data class ExportUiState(
  val rangeOption: ExportRangeOption = ExportRangeOption.ALL,
  val customFromMillis: Long? = null,
  val customToMillis: Long? = null,
  val format: ExportFormat = ExportFormat.PDF,
  val includePhotos: Boolean = false,
  val isExporting: Boolean = false,
  val processedCount: Int = 0,
  val totalCount: Int = 0,
  @StringRes val statusMessageRes: Int? = null,
  val exportedCount: Int? = null,
  val isError: Boolean = false,
)

data class ExportDocumentLaunchRequest(
  val format: ExportFormat,
  val suggestedFileName: String,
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
  private val authRepository: SupabaseAuthRepository,
  private val syncRepository: JournalSyncRepository,
  private val aiReflectRepository: AiReflectRepository,
  private val aiCaptionRepository: AiCaptionRepository,
  private val aiReviewRepository: AiReviewRepository,
  private val chartAutofillRepository: ChartAutofillRepository,
  private val appLockRepository: AppLockRepository,
  private val dailyReminderRepository: DailyReminderRepository,
  private val exportManager: JournalExportManager,
  private val appUpdateManager: AppUpdateManager,
  private val networkMonitor: NetworkMonitor,
) : ViewModel() {
  private val _themeMode = MutableStateFlow(ThemeMode.SYSTEM)
  val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

  private val _exportUiState = MutableStateFlow(ExportUiState())
  val exportUiState: StateFlow<ExportUiState> = _exportUiState.asStateFlow()

  private val _exportDocumentEvents = Channel<ExportDocumentLaunchRequest>(Channel.BUFFERED)
  val exportDocumentEvents: Flow<ExportDocumentLaunchRequest> = _exportDocumentEvents.receiveAsFlow()

  private data class PendingExportSnapshot(
    val entries: List<JournalEntry>,
    val format: ExportFormat,
    val includePhotos: Boolean,
  )

  private var pendingExportSnapshot: PendingExportSnapshot? = null

  private val initialInstalledVersion = appUpdateManager.getInstalledVersion()
  private val _updateUiState = MutableStateFlow(
    AppUpdateUiState(
      versionName = initialInstalledVersion.versionName,
      versionCode = initialInstalledVersion.versionCode,
    ),
  )
  val updateUiState: StateFlow<AppUpdateUiState> = _updateUiState.asStateFlow()

  private val _updateIntentEvents = Channel<Intent>(Channel.BUFFERED)
  val updateIntentEvents: Flow<Intent> = _updateIntentEvents.receiveAsFlow()

  val aiReflectEnabled: StateFlow<Boolean> = aiReflectRepository.aiReflectEnabled.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = false,
  )

  val aiCaptionEnabled: StateFlow<Boolean> = aiCaptionRepository.aiCaptionEnabled.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = false,
  )

  val aiReviewEnabled: StateFlow<Boolean> = aiReviewRepository.aiReviewEnabled.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = false,
  )

  val aiChartReadingEnabled: StateFlow<Boolean> = chartAutofillRepository.aiChartReadingEnabled.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = false,
  )

  private data class ReviewSelection(
    val period: ReviewPeriod = ReviewPeriod.WEEK,
    val offset: Int = 0,
  )

  private data class ReviewRequestState(
    val isGenerating: Boolean = false,
    @StringRes val errorMessageRes: Int? = null,
    val errorMessageText: String? = null,
  )

  private val _reviewSelection = MutableStateFlow(ReviewSelection())
  private val _reviewRequestState = MutableStateFlow(ReviewRequestState())

  private val _reflectQuestions = MutableStateFlow<List<String>?>(null)
  val reflectQuestions: StateFlow<List<String>?> = _reflectQuestions.asStateFlow()

  private val _isSuggestingCaption = MutableStateFlow(false)
  val isSuggestingCaption: StateFlow<Boolean> = _isSuggestingCaption.asStateFlow()

  private val _captionSheetState = MutableStateFlow<CaptionSheetState?>(null)
  val captionSheetState: StateFlow<CaptionSheetState?> = _captionSheetState.asStateFlow()

  private val _pendingDetailCaption = MutableStateFlow<PendingDetailCaption?>(null)
  val pendingDetailCaption: StateFlow<PendingDetailCaption?> = _pendingDetailCaption.asStateFlow()

  private val _newEntryState = MutableStateFlow(NewEntryUiState())
  val newEntryState: StateFlow<NewEntryUiState> = _newEntryState.asStateFlow()

  private val _isProcessingDetailPhoto = MutableStateFlow(false)
  val isProcessingDetailPhoto: StateFlow<Boolean> = _isProcessingDetailPhoto.asStateFlow()

  private val _authFormState = MutableStateFlow(
    AuthUiState(isSupabaseConfigured = authRepository.isConfigured),
  )

  private data class SyncUiState(
    val isSyncing: Boolean = false,
    val statusMessageRes: Int? = null,
  )

  private val _syncUiState = MutableStateFlow(SyncUiState())

  val authUiState: StateFlow<AuthUiState> = combine(
    _authFormState,
    authRepository.session,
    syncRepository.lastSyncedAt,
    _syncUiState,
  ) { form, session, lastSyncedAt, syncUi ->
    form.copy(
      session = session,
      isSupabaseConfigured = authRepository.isConfigured,
      isSyncing = syncUi.isSyncing,
      lastSyncedAtMillis = lastSyncedAt,
      syncStatusMessageRes = syncUi.statusMessageRes,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = AuthUiState(isSupabaseConfigured = authRepository.isConfigured),
  )

  val entries: StateFlow<List<JournalEntry>> = repository.entries.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = emptyList(),
  )

  private val _entriesFilterState = MutableStateFlow(EntriesFilterState())
  val entriesFilterState: StateFlow<EntriesFilterState> = _entriesFilterState.asStateFlow()

  @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
  val filteredEntries: StateFlow<List<JournalEntry>> = combine(
    _entriesFilterState
      .map { it.searchQuery }
      .distinctUntilChanged()
      .debounce { query -> if (query.isBlank()) 0L else 300L },
    _entriesFilterState
      .map { it.selectedMoods to it.dateFilter }
      .distinctUntilChanged(),
  ) { query, (selectedMoods, dateFilter) ->
    Triple(query, selectedMoods, dateFilter)
  }
    .flatMapLatest { (query, selectedMoods, dateFilter) ->
      repository.observeFilteredEntries(
        query = query,
        selectedMoods = selectedMoods,
        dateFilter = dateFilter,
      )
    }
    .stateIn(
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

  val reviewUiState: StateFlow<ReviewUiState> = combine(
    combine(entries, activePhotosByEntry) { allEntries, photos -> allEntries to photos },
    combine(
      _reviewSelection,
      aiReviewRepository.aiReviewEnabled,
      authRepository.session.map { it != null },
    ) { selection, enabled, signedIn ->
      Triple(selection, enabled, signedIn)
    },
    aiReviewRepository.cachedReviews,
    _reviewRequestState,
  ) { (allEntries, photos), (selection, enabled, signedIn), cachedMap, reqState ->
    val window = ReviewPeriodCalculator.buildWindow(selection.period, selection.offset)
    val periodEntries = ReviewPeriodCalculator.filterEntries(allEntries, window)
    val stats = ReviewPeriodCalculator.computeStats(periodEntries, photos)
    ReviewUiState(
      window = window,
      stats = stats,
      aiReviewEnabled = enabled,
      isSignedIn = signedIn,
      cachedReview = cachedMap[window.periodKey],
      isGenerating = reqState.isGenerating,
      errorMessageRes = reqState.errorMessageRes,
      errorMessageText = reqState.errorMessageText,
    )
  }.flowOn(Dispatchers.Default).stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = ReviewUiState(),
  )

  private val _feedback = Channel<UiFeedback>(Channel.BUFFERED)
  val feedback: Flow<UiFeedback> = _feedback.receiveAsFlow()

  val isBiometricSupported: Boolean = appLockRepository.isBiometricSupported()

  val appLockConfig: StateFlow<AppLockConfig> = appLockRepository.config.stateIn(
    scope = viewModelScope,
    started = SharingStarted.Eagerly,
    initialValue = AppLockConfig(),
  )

  val dailyReminderConfig: StateFlow<DailyReminderConfig> =
    dailyReminderRepository.config.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = DailyReminderConfig(),
    )

  val isOnline: StateFlow<Boolean> = networkMonitor.isOnline.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = false,
  )

  private val _appLockGateState = MutableStateFlow(AppLockGateState())
  val appLockGateState: StateFlow<AppLockGateState> = _appLockGateState.asStateFlow()

  private val _lockSessionId = MutableStateFlow(0L)
  private val _isVerifyingUnlockPin = MutableStateFlow(false)
  private val _unlockRemainingTries = MutableStateFlow<Int?>(null)
  private val _lockoutRemainingSeconds = MutableStateFlow(0L)
  val lockoutRemainingSeconds: StateFlow<Long> = _lockoutRemainingSeconds.asStateFlow()

  private val _verifyPinDialogState = MutableStateFlow(VerifyPinDialogUiState())
  val verifyPinDialogState: StateFlow<VerifyPinDialogUiState> = _verifyPinDialogState.asStateFlow()

  private val _forgotPinState = MutableStateFlow(ForgotPinUiState())
  val forgotPinState: StateFlow<ForgotPinUiState> = _forgotPinState.asStateFlow()

  val appLockScreenUiState: StateFlow<AppLockScreenUiState> = combine(
    _lockSessionId,
    _isVerifyingUnlockPin,
    _unlockRemainingTries,
    _lockoutRemainingSeconds,
    appLockConfig,
  ) { sessionId, isVerifying, remainingTries, lockoutSeconds, config ->
    AppLockScreenUiState(
      lockSessionId = sessionId,
      isVerifying = isVerifying,
      remainingTries = remainingTries,
      lockoutRemainingSeconds = lockoutSeconds,
      canUseBiometric = isBiometricSupported && config.biometricEnabled,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = AppLockScreenUiState(),
  )

  private var backgroundedAtElapsedMs: Long? = null
  private var externalAppFlowActive: Boolean = false

  init {
    viewModelScope.launch {
      appLockRepository.config.collect { config ->
        if (!_appLockGateState.value.isLoaded) {
          if (config.isEnabled) {
            _lockSessionId.value += 1L
          }
          _appLockGateState.value = AppLockGateState(
            isLoaded = true,
            isLocked = config.isEnabled,
          )
        }
      }
    }

    viewModelScope.launch {
      appLockRepository.config
        .map { it.lockoutUntilMillis }
        .distinctUntilChanged()
        .collect { untilMillis ->
          while (true) {
            val remainingMs = untilMillis - System.currentTimeMillis()
            if (remainingMs <= 0L) {
              _lockoutRemainingSeconds.value = 0L
              break
            }
            _lockoutRemainingSeconds.value = ((remainingMs + 999L) / 1000L).coerceAtLeast(1L)
            delay(500L)
          }
        }
    }

    viewModelScope.launch {
      dailyReminderRepository.syncSchedule()
    }

    viewModelScope.launch {
      combine(
        authRepository.session.map { it?.userId },
        networkMonitor.isOnline,
      ) { userId, isOnline ->
        userId != null && isOnline
      }
        .distinctUntilChanged()
        .collect { shouldSync ->
          if (shouldSync) {
            syncNow(showFeedback = false)
          }
        }
    }
  }

  fun onExternalAppFlowStarting() {
    externalAppFlowActive = true
  }

  fun cancelExternalAppFlow() {
    externalAppFlowActive = false
  }

  fun onAppBackgrounded(isChangingConfigurations: Boolean) {
    if (isChangingConfigurations) return
    backgroundedAtElapsedMs = SystemClock.elapsedRealtime()
  }

  fun onAppForegrounded() {
    val bgAt = backgroundedAtElapsedMs
    backgroundedAtElapsedMs = null

    if (externalAppFlowActive) {
      externalAppFlowActive = false
      return
    }
    if (bgAt == null) return

    val config = appLockConfig.value
    if (!config.isEnabled || _appLockGateState.value.isLocked) return

    val elapsedBgMs = SystemClock.elapsedRealtime() - bgAt
    val shouldLock = when (config.lockDelay) {
      LockDelayOption.IMMEDIATELY -> elapsedBgMs >= 0L
      else -> elapsedBgMs > config.lockDelay.delayMillis
    }
    if (shouldLock) {
      _unlockRemainingTries.value = null
      _forgotPinState.value = ForgotPinUiState()
      _verifyPinDialogState.value = VerifyPinDialogUiState()
      _lockSessionId.value += 1L
      _appLockGateState.value = AppLockGateState(isLoaded = true, isLocked = true)
    }
  }

  fun unlockWithPin(pin: String) {
    if (_isVerifyingUnlockPin.value) return
    viewModelScope.launch {
      _isVerifyingUnlockPin.value = true
      try {
        when (val result = appLockRepository.verifyPin(pin)) {
          PinVerificationResult.Success -> {
            _unlockRemainingTries.value = null
            _lockoutRemainingSeconds.value = 0L
            _appLockGateState.value = AppLockGateState(isLoaded = true, isLocked = false)
          }
          is PinVerificationResult.WrongPin -> {
            _unlockRemainingTries.value = result.remainingTries
          }
          is PinVerificationResult.LockedOut -> {
            _unlockRemainingTries.value = null
            _lockoutRemainingSeconds.value = result.remainingSeconds
          }
        }
      } finally {
        _isVerifyingUnlockPin.value = false
      }
    }
  }

  fun unlockWithBiometric() {
    viewModelScope.launch {
      appLockRepository.onBiometricUnlockSuccess()
      _unlockRemainingTries.value = null
      _lockoutRemainingSeconds.value = 0L
      _appLockGateState.value = AppLockGateState(isLoaded = true, isLocked = false)
    }
  }

  fun enableAppLockWithPin(pin: String) {
    viewModelScope.launch {
      if (appLockRepository.setPinAndEnable(pin)) {
        _feedback.send(UiFeedback.Message(R.string.settings_app_lock_enabled_message))
      }
    }
  }

  fun changePin(pin: String) {
    viewModelScope.launch {
      if (appLockRepository.setPinAndEnable(pin)) {
        _feedback.send(UiFeedback.Message(R.string.settings_app_lock_pin_changed_message))
      }
    }
  }

  fun disableAppLock() {
    viewModelScope.launch {
      appLockRepository.disableLock()
      _appLockGateState.value = AppLockGateState(isLoaded = true, isLocked = false)
      _feedback.send(UiFeedback.Message(R.string.settings_app_lock_disabled_message))
    }
  }

  fun resetVerifyPinDialogState() {
    _verifyPinDialogState.value = VerifyPinDialogUiState()
  }

  fun verifyCurrentPinForSettings(pin: String, onVerified: () -> Unit) {
    if (_verifyPinDialogState.value.isVerifying) return
    viewModelScope.launch {
      _verifyPinDialogState.value = VerifyPinDialogUiState(isVerifying = true)
      when (val result = appLockRepository.verifyPin(pin)) {
        PinVerificationResult.Success -> {
          _verifyPinDialogState.value = VerifyPinDialogUiState()
          _lockoutRemainingSeconds.value = 0L
          onVerified()
        }
        is PinVerificationResult.WrongPin -> {
          _verifyPinDialogState.value = VerifyPinDialogUiState(
            isVerifying = false,
            remainingTries = result.remainingTries,
          )
        }
        is PinVerificationResult.LockedOut -> {
          _verifyPinDialogState.value = VerifyPinDialogUiState(isVerifying = false)
          _lockoutRemainingSeconds.value = result.remainingSeconds
        }
      }
    }
  }

  fun setBiometricUnlockEnabled(enabled: Boolean) {
    viewModelScope.launch {
      appLockRepository.setBiometricEnabled(enabled)
    }
  }

  fun setLockDelayOption(option: LockDelayOption) {
    viewModelScope.launch {
      appLockRepository.setLockDelayOption(option)
    }
  }

  fun setHideInRecents(enabled: Boolean) {
    viewModelScope.launch {
      appLockRepository.setHideInRecents(enabled)
    }
  }

  fun setDailyReminderEnabled(enabled: Boolean) {
    viewModelScope.launch {
      dailyReminderRepository.setEnabled(enabled)
    }
  }

  fun setDailyReminderTime(hour: Int, minute: Int) {
    viewModelScope.launch {
      dailyReminderRepository.setReminderTime(hour, minute)
    }
  }

  fun openForgotPin() {
    _forgotPinState.value = ForgotPinUiState()
  }

  fun dismissForgotPin() {
    _forgotPinState.value = ForgotPinUiState()
  }

  fun verifyAccountPasswordForPinReset(password: String) {
    if (_forgotPinState.value.isVerifyingPassword) return
    viewModelScope.launch {
      val email = authRepository.session.first()?.email
      if (email.isNullOrBlank()) {
        _forgotPinState.value = ForgotPinUiState(
          errorMessageRes = R.string.forgot_pin_offline_or_signed_out,
        )
        return@launch
      }

      _forgotPinState.value = ForgotPinUiState(isVerifyingPassword = true)
      when (val result = authRepository.logIn(email = email, password = password)) {
        AuthResult.SignedIn -> {
          _forgotPinState.value = ForgotPinUiState(isPasswordVerified = true)
        }
        AuthResult.NetworkUnavailable, AuthResult.NotConfigured -> {
          _forgotPinState.value = ForgotPinUiState(
            errorMessageRes = R.string.forgot_pin_offline_or_signed_out,
          )
        }
        is AuthResult.Failure -> {
          _forgotPinState.value = ForgotPinUiState(
            errorMessageRes = if (result.message == null) R.string.forgot_pin_wrong_password else null,
            errorText = result.message,
          )
        }
        else -> {
          _forgotPinState.value = ForgotPinUiState(
            errorMessageRes = R.string.forgot_pin_wrong_password,
          )
        }
      }
    }
  }

  fun resetForgottenPin(newPin: String) {
    viewModelScope.launch {
      if (appLockRepository.setPinAndEnable(newPin)) {
        _forgotPinState.value = ForgotPinUiState()
        _unlockRemainingTries.value = null
        _lockoutRemainingSeconds.value = 0L
        _appLockGateState.value = AppLockGateState(isLoaded = true, isLocked = false)
      }
    }
  }

  fun setThemeMode(mode: ThemeMode) {
    _themeMode.value = mode
  }

  fun onSearchQueryChange(query: String) {
    _entriesFilterState.update { it.copy(searchQuery = query) }
  }

  fun toggleMoodFilter(mood: Mood) {
    _entriesFilterState.update { state ->
      val updated = if (mood in state.selectedMoods) {
        state.selectedMoods - mood
      } else {
        state.selectedMoods + mood
      }
      state.copy(selectedMoods = updated)
    }
  }

  fun selectDateFilter(dateFilter: EntriesDateFilter) {
    _entriesFilterState.update { it.copy(dateFilter = dateFilter) }
  }

  fun clearEntriesFilters() {
    _entriesFilterState.value = EntriesFilterState()
  }

  fun setAiReflectEnabled(enabled: Boolean) {
    viewModelScope.launch {
      aiReflectRepository.setAiReflectEnabled(enabled)
    }
  }

  fun setAiCaptionEnabled(enabled: Boolean) {
    viewModelScope.launch {
      aiCaptionRepository.setAiCaptionEnabled(enabled)
    }
  }

  fun setAiReviewEnabled(enabled: Boolean) {
    _reviewRequestState.update { it.copy(errorMessageRes = null, errorMessageText = null) }
    viewModelScope.launch {
      aiReviewRepository.setAiReviewEnabled(enabled)
    }
  }

  fun setAiChartReadingEnabled(enabled: Boolean) {
    viewModelScope.launch {
      chartAutofillRepository.setAiChartReadingEnabled(enabled)
    }
  }

  fun selectReviewPeriod(period: ReviewPeriod) {
    _reviewSelection.value = ReviewSelection(period = period, offset = 0)
    _reviewRequestState.update { it.copy(errorMessageRes = null, errorMessageText = null) }
  }

  fun previousReviewPeriod() {
    _reviewSelection.update { it.copy(offset = it.offset - 1) }
    _reviewRequestState.update { it.copy(errorMessageRes = null, errorMessageText = null) }
  }

  fun nextReviewPeriod() {
    _reviewSelection.update { it.copy(offset = (it.offset + 1).coerceAtMost(0)) }
    _reviewRequestState.update { it.copy(errorMessageRes = null, errorMessageText = null) }
  }

  fun generatePeriodReview() {
    if (_reviewRequestState.value.isGenerating) return

    viewModelScope.launch {
      if (!aiReviewEnabled.value) return@launch
      if (authRepository.session.first() == null) {
        _reviewRequestState.update {
          it.copy(errorMessageRes = R.string.review_not_signed_in_error, errorMessageText = null)
        }
        return@launch
      }

      val selection = _reviewSelection.value
      val window = ReviewPeriodCalculator.buildWindow(selection.period, selection.offset)
      val periodEntries = ReviewPeriodCalculator.filterEntries(entries.value, window)
      if (periodEntries.isEmpty()) return@launch

      val stats = ReviewPeriodCalculator.computeStats(periodEntries, activePhotosByEntry.value)

      val isOnline = runCatching { networkMonitor.isOnline.first() }.getOrDefault(false)
      if (!isOnline) {
        _reviewRequestState.update {
          it.copy(errorMessageRes = R.string.review_offline_error, errorMessageText = null)
        }
        return@launch
      }

      _reviewRequestState.value = ReviewRequestState(isGenerating = true)
      try {
        when (val result = aiReviewRepository.generateReview(window, stats, periodEntries)) {
          is ReviewResult.Success -> {
            _reviewRequestState.value = ReviewRequestState(isGenerating = false)
          }
          ReviewResult.Offline -> {
            _reviewRequestState.value = ReviewRequestState(
              isGenerating = false,
              errorMessageRes = R.string.review_offline_error,
            )
          }
          ReviewResult.NotSignedIn -> {
            _reviewRequestState.value = ReviewRequestState(
              isGenerating = false,
              errorMessageRes = R.string.review_not_signed_in_error,
            )
          }
          ReviewResult.NotConfigured -> {
            _reviewRequestState.value = ReviewRequestState(
              isGenerating = false,
              errorMessageRes = R.string.review_not_configured_error,
            )
          }
          is ReviewResult.Error -> {
            _reviewRequestState.value = ReviewRequestState(
              isGenerating = false,
              errorMessageRes = if (result.message == null) R.string.review_failed_error else null,
              errorMessageText = result.message,
            )
          }
          ReviewResult.NotEnabled, ReviewResult.NoEntries -> {
            _reviewRequestState.value = ReviewRequestState(isGenerating = false)
          }
        }
      } catch (e: kotlinx.coroutines.CancellationException) {
        _reviewRequestState.update { it.copy(isGenerating = false) }
        throw e
      } catch (_: Exception) {
        _reviewRequestState.value = ReviewRequestState(
          isGenerating = false,
          errorMessageRes = R.string.review_failed_error,
        )
      }
    }
  }

  fun dismissReflectSheet() {
    _reflectQuestions.value = null
  }

  fun suggestPhotoCaption(
    entryId: String,
    mood: Mood,
    photo: JournalPhoto,
    isNewEntry: Boolean,
  ) {
    if (_isSuggestingCaption.value) return
    viewModelScope.launch {
      val isOnline = runCatching { networkMonitor.isOnline.first() }.getOrDefault(false)
      if (!isOnline) {
        _feedback.send(UiFeedback.Message(R.string.caption_offline_error))
        return@launch
      }

      _isSuggestingCaption.value = true
      try {
        when (val result = aiCaptionRepository.suggestCaption(entryId, mood, photo)) {
          is CaptionResult.Success -> {
            _captionSheetState.value = CaptionSheetState(
              entryId = entryId,
              isNewEntry = isNewEntry,
              photo = result.photo,
              caption = result.caption,
              prompt = result.prompt,
            )
          }
          CaptionResult.Offline ->
            _feedback.send(UiFeedback.Message(R.string.caption_offline_error))
          CaptionResult.NotSignedIn ->
            _feedback.send(UiFeedback.Message(R.string.caption_not_signed_in_error))
          CaptionResult.NotConfigured ->
            _feedback.send(UiFeedback.Message(R.string.caption_not_configured_error))
          CaptionResult.ImagePrepFailed ->
            _feedback.send(UiFeedback.Message(R.string.caption_photo_too_large_error))
          CaptionResult.Error ->
            _feedback.send(UiFeedback.Message(R.string.caption_failed_error))
          CaptionResult.NotEnabled -> Unit
        }
      } finally {
        _isSuggestingCaption.value = false
      }
    }
  }

  fun addCaptionToEntryText() {
    val sheet = _captionSheetState.value ?: return
    _captionSheetState.value = null
    val trimmedCaption = sheet.caption.trim()
    if (trimmedCaption.isEmpty()) return

    if (sheet.isNewEntry) {
      _newEntryState.update { state ->
        state.copy(body = appendCaptionText(state.body, trimmedCaption))
      }
    } else {
      _pendingDetailCaption.value = PendingDetailCaption(
        entryId = sheet.entryId,
        caption = trimmedCaption,
      )
    }
    viewModelScope.launch {
      _feedback.send(UiFeedback.Message(R.string.caption_added_message))
    }
  }

  fun consumePendingDetailCaption() {
    _pendingDetailCaption.value = null
  }

  fun dismissCaptionSheet() {
    _captionSheetState.value = null
  }

  private fun appendCaptionText(currentBody: String, caption: String): String {
    return if (currentBody.isBlank()) caption else "${currentBody.trimEnd()}\n\n$caption"
  }

  fun onAuthEmailChange(email: String) {
    _authFormState.update {
      it.copy(emailInput = email, inlineMessageRes = null, inlineErrorText = null)
    }
  }

  fun onAuthPasswordChange(password: String) {
    _authFormState.update {
      it.copy(passwordInput = password, inlineMessageRes = null, inlineErrorText = null)
    }
  }

  fun logIn() {
    val email = _authFormState.value.emailInput.trim()
    val password = _authFormState.value.passwordInput
    if (!validateAuthInput(email, password)) return

    viewModelScope.launch {
      _authFormState.update { it.copy(isLoading = true, inlineMessageRes = null, inlineErrorText = null) }
      when (val result = authRepository.logIn(email, password)) {
        AuthResult.SignedIn -> {
          _authFormState.update {
            it.copy(isLoading = false, passwordInput = "", inlineMessageRes = null, inlineErrorText = null)
          }
          _feedback.send(UiFeedback.Message(R.string.settings_account_logged_in))
        }
        AuthResult.NotConfigured -> _authFormState.update {
          it.copy(isLoading = false, inlineMessageRes = R.string.settings_account_not_configured)
        }
        AuthResult.NetworkUnavailable -> _authFormState.update {
          it.copy(isLoading = false, inlineMessageRes = R.string.settings_account_offline_error)
        }
        is AuthResult.Failure -> _authFormState.update {
          it.copy(
            isLoading = false,
            inlineMessageRes = if (result.message == null) R.string.settings_account_auth_error else null,
            inlineErrorText = result.message,
          )
        }
        else -> _authFormState.update { it.copy(isLoading = false) }
      }
    }
  }

  fun signUp() {
    val email = _authFormState.value.emailInput.trim()
    val password = _authFormState.value.passwordInput
    if (!validateAuthInput(email, password)) return

    viewModelScope.launch {
      _authFormState.update { it.copy(isLoading = true, inlineMessageRes = null, inlineErrorText = null) }
      when (val result = authRepository.signUp(email, password)) {
        AuthResult.SignedIn -> {
          _authFormState.update {
            it.copy(isLoading = false, passwordInput = "", inlineMessageRes = null, inlineErrorText = null)
          }
          _feedback.send(UiFeedback.Message(R.string.settings_account_logged_in))
        }
        AuthResult.ConfirmationEmailSent -> _authFormState.update {
          it.copy(
            isLoading = false,
            passwordInput = "",
            inlineMessageRes = R.string.settings_account_signup_confirm_email,
          )
        }
        AuthResult.NotConfigured -> _authFormState.update {
          it.copy(isLoading = false, inlineMessageRes = R.string.settings_account_not_configured)
        }
        AuthResult.NetworkUnavailable -> _authFormState.update {
          it.copy(isLoading = false, inlineMessageRes = R.string.settings_account_offline_error)
        }
        is AuthResult.Failure -> _authFormState.update {
          it.copy(
            isLoading = false,
            inlineMessageRes = if (result.message == null) R.string.settings_account_auth_error else null,
            inlineErrorText = result.message,
          )
        }
        else -> _authFormState.update { it.copy(isLoading = false) }
      }
    }
  }

  fun logOut() {
    viewModelScope.launch {
      _authFormState.update { it.copy(isLoading = true, inlineMessageRes = null, inlineErrorText = null) }
      authRepository.logOut()
      _syncUiState.value = SyncUiState()
      _authFormState.update {
        it.copy(isLoading = false, passwordInput = "", inlineMessageRes = null, inlineErrorText = null)
      }
      _feedback.send(UiFeedback.Message(R.string.settings_account_logged_out))
    }
  }

  fun syncNow(showFeedback: Boolean = true) {
    viewModelScope.launch {
      _syncUiState.update { it.copy(isSyncing = true, statusMessageRes = null) }
      when (syncRepository.syncAll()) {
        is SyncResult.Success -> {
          _syncUiState.value = SyncUiState(isSyncing = false, statusMessageRes = null)
          if (showFeedback) {
            _feedback.send(UiFeedback.Message(R.string.settings_account_sync_success))
          }
        }
        SyncResult.Offline -> {
          _syncUiState.value = SyncUiState(
            isSyncing = false,
            statusMessageRes = R.string.settings_account_sync_offline,
          )
          if (showFeedback) {
            _feedback.send(UiFeedback.Message(R.string.settings_account_sync_offline))
          }
        }
        SyncResult.NotSignedIn, SyncResult.NotConfigured -> {
          _syncUiState.value = SyncUiState(isSyncing = false, statusMessageRes = null)
        }
        SyncResult.Error -> {
          _syncUiState.value = SyncUiState(
            isSyncing = false,
            statusMessageRes = R.string.settings_account_sync_error,
          )
          if (showFeedback) {
            _feedback.send(UiFeedback.Message(R.string.settings_account_sync_error))
          }
        }
      }
    }
  }

  private fun validateAuthInput(email: String, password: String): Boolean {
    if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
      _authFormState.update {
        it.copy(inlineMessageRes = R.string.settings_account_invalid_email, inlineErrorText = null)
      }
      return false
    }
    if (password.length < 6) {
      _authFormState.update {
        it.copy(inlineMessageRes = R.string.settings_account_short_password, inlineErrorText = null)
      }
      return false
    }
    return true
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
      if (toProcess.isNotEmpty() && !hadError) {
        triggerSilentSyncIfSignedIn()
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
        triggerSilentSyncIfSignedIn()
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
        triggerSilentSyncIfSignedIn()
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
        dailyReminderRepository.clearVisibleReminderNotification()
        _newEntryState.value = NewEntryUiState(
          draftEntryId = UUID.randomUUID().toString(),
          dateMillis = System.currentTimeMillis(),
        )
        _feedback.send(UiFeedback.Saved)
        triggerSilentSyncIfSignedIn()
        requestAiReflectionIfEnabled(entry)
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
        triggerSilentSyncIfSignedIn()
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
        triggerSilentSyncIfSignedIn()
      } catch (_: Exception) {
        _feedback.send(UiFeedback.Error)
      }
    }
  }

  fun restoreEntry(entryId: String) {
    viewModelScope.launch {
      try {
        repository.restoreEntry(entryId, System.currentTimeMillis())
        triggerSilentSyncIfSignedIn()
      } catch (_: Exception) {
        _feedback.send(UiFeedback.Error)
      }
    }
  }

  private fun requestAiReflectionIfEnabled(entry: JournalEntry) {
    if (!aiReflectEnabled.value) return
    if (entry.title.isBlank() && entry.body.isBlank()) return

    viewModelScope.launch {
      val isOnline = runCatching { networkMonitor.isOnline.first() }.getOrDefault(false)
      if (!isOnline) return@launch

      val questions = aiReflectRepository.generateQuestions(entry)
      if (questions.isNotEmpty()) {
        _reflectQuestions.value = questions
      }
    }
  }

  fun checkForUpdates() {
    val current = _updateUiState.value
    if (current.isChecking || current.isDownloading) return

    viewModelScope.launch {
      val isOnline = runCatching { networkMonitor.isOnline.first() }.getOrDefault(false)
      if (!isOnline) {
        _updateUiState.update {
          it.copy(
            statusMessageRes = R.string.settings_updates_offline_error,
            statusArg = null,
            isError = true,
          )
        }
        return@launch
      }

      _updateUiState.update {
        it.copy(
          isChecking = true,
          statusMessageRes = null,
          statusArg = null,
          isError = false,
          needsInstallPermission = false,
        )
      }

      when (val result = appUpdateManager.checkForUpdates()) {
        is UpdateCheckResult.UpdateAvailable -> {
          _updateUiState.update {
            it.copy(
              isChecking = false,
              availableBuild = result.buildNumber,
              downloadUrl = result.downloadUrl,
              assetSize = result.assetSize,
              downloadedApkPath = null,
              statusMessageRes = R.string.settings_updates_available,
              statusArg = result.buildNumber,
              isError = false,
              needsInstallPermission = false,
            )
          }
        }
        UpdateCheckResult.UpToDate -> {
          _updateUiState.update {
            it.copy(
              isChecking = false,
              availableBuild = null,
              downloadUrl = null,
              assetSize = 0L,
              downloadedApkPath = null,
              statusMessageRes = R.string.settings_updates_up_to_date,
              statusArg = null,
              isError = false,
              needsInstallPermission = false,
            )
          }
        }
        UpdateCheckResult.Offline -> {
          _updateUiState.update {
            it.copy(
              isChecking = false,
              statusMessageRes = R.string.settings_updates_offline_error,
              statusArg = null,
              isError = true,
            )
          }
        }
        UpdateCheckResult.Error -> {
          _updateUiState.update {
            it.copy(
              isChecking = false,
              statusMessageRes = R.string.settings_updates_check_error,
              statusArg = null,
              isError = true,
            )
          }
        }
      }
    }
  }

  fun downloadAndInstallUpdate() {
    val current = _updateUiState.value
    if (current.isChecking || current.isDownloading) return

    viewModelScope.launch {
      val existingApk = appUpdateManager.isDownloadedApkValid(
        path = current.downloadedApkPath,
        expectedSize = current.assetSize,
      )
      if (existingApk != null) {
        launchInstallOrPermission(existingApk)
        return@launch
      }

      val url = current.downloadUrl ?: return@launch
      val size = current.assetSize
      if (size <= 0L) return@launch

      val isOnline = runCatching { networkMonitor.isOnline.first() }.getOrDefault(false)
      if (!isOnline) {
        _updateUiState.update {
          it.copy(
            statusMessageRes = R.string.settings_updates_offline_error,
            statusArg = null,
            isError = true,
          )
        }
        return@launch
      }

      _updateUiState.update {
        it.copy(
          isDownloading = true,
          downloadProgress = 0f,
          statusMessageRes = null,
          statusArg = null,
          isError = false,
          needsInstallPermission = false,
        )
      }

      when (
        val result = appUpdateManager.downloadUpdate(
          downloadUrl = url,
          expectedSize = size,
          onProgress = { progress ->
            _updateUiState.update { it.copy(downloadProgress = progress) }
          },
        )
      ) {
        is UpdateDownloadResult.ReadyToInstall -> {
          _updateUiState.update {
            it.copy(
              isDownloading = false,
              downloadProgress = null,
              downloadedApkPath = result.apkFile.absolutePath,
            )
          }
          launchInstallOrPermission(result.apkFile)
        }
        UpdateDownloadResult.Offline -> {
          _updateUiState.update {
            it.copy(
              isDownloading = false,
              downloadProgress = null,
              downloadedApkPath = null,
              statusMessageRes = R.string.settings_updates_offline_error,
              statusArg = null,
              isError = true,
            )
          }
        }
        UpdateDownloadResult.Failed -> {
          _updateUiState.update {
            it.copy(
              isDownloading = false,
              downloadProgress = null,
              downloadedApkPath = null,
              statusMessageRes = R.string.settings_updates_download_error,
              statusArg = null,
              isError = true,
            )
          }
        }
      }
    }
  }

  private suspend fun launchInstallOrPermission(apkFile: File) {
    if (!appUpdateManager.canInstallPackages()) {
      _updateUiState.update {
        it.copy(
          needsInstallPermission = true,
          statusMessageRes = R.string.settings_updates_permission_required,
          statusArg = null,
          isError = false,
        )
      }
      _updateIntentEvents.send(appUpdateManager.createUnknownSourcesIntent())
    } else {
      _updateUiState.update {
        it.copy(
          needsInstallPermission = false,
          statusMessageRes = if (it.availableBuild != null) R.string.settings_updates_available else null,
          statusArg = it.availableBuild,
          isError = false,
        )
      }
      _updateIntentEvents.send(appUpdateManager.createInstallApkIntent(apkFile))
    }
  }

  fun selectExportRange(rangeOption: ExportRangeOption) {
    _exportUiState.update {
      it.copy(
        rangeOption = rangeOption,
        statusMessageRes = null,
        exportedCount = null,
        isError = false,
      )
    }
  }

  fun setExportCustomDateRange(fromMillis: Long?, toMillis: Long?) {
    _exportUiState.update {
      it.copy(
        rangeOption = if (fromMillis == null && toMillis == null) ExportRangeOption.ALL else ExportRangeOption.CUSTOM,
        customFromMillis = fromMillis,
        customToMillis = toMillis,
        statusMessageRes = null,
        exportedCount = null,
        isError = false,
      )
    }
  }

  fun selectExportFormat(format: ExportFormat) {
    _exportUiState.update {
      it.copy(
        format = format,
        statusMessageRes = null,
        exportedCount = null,
        isError = false,
      )
    }
  }

  fun setExportIncludePhotos(include: Boolean) {
    _exportUiState.update {
      it.copy(
        includePhotos = include,
        statusMessageRes = null,
        exportedCount = null,
        isError = false,
      )
    }
  }

  fun requestExport() {
    val current = _exportUiState.value
    if (current.isExporting) return

    viewModelScope.launch {
      val (startMillis, endMillis) = resolveExportDateBounds(current)
      val matchingEntries = repository.getActiveEntriesInRange(startMillis, endMillis)
      if (matchingEntries.isEmpty()) {
        pendingExportSnapshot = null
        _exportUiState.update {
          it.copy(
            statusMessageRes = R.string.export_empty_error,
            exportedCount = null,
            isError = true,
          )
        }
        return@launch
      }

      val includePhotos = current.format == ExportFormat.PDF && current.includePhotos
      pendingExportSnapshot = PendingExportSnapshot(
        entries = matchingEntries,
        format = current.format,
        includePhotos = includePhotos,
      )
      _exportUiState.update {
        it.copy(
          statusMessageRes = null,
          exportedCount = null,
          isError = false,
        )
      }
      _exportDocumentEvents.send(
        ExportDocumentLaunchRequest(
          format = current.format,
          suggestedFileName = exportManager.suggestedFileName(current.format),
        ),
      )
    }
  }

  fun cancelPendingExport() {
    pendingExportSnapshot = null
  }

  fun exportEntriesToUri(targetUri: Uri) {
    val current = _exportUiState.value
    if (current.isExporting) return

    viewModelScope.launch {
      val snapshot = pendingExportSnapshot ?: run {
        val (startMillis, endMillis) = resolveExportDateBounds(current)
        val entries = repository.getActiveEntriesInRange(startMillis, endMillis)
        PendingExportSnapshot(
          entries = entries,
          format = current.format,
          includePhotos = current.format == ExportFormat.PDF && current.includePhotos,
        )
      }
      pendingExportSnapshot = null

      if (snapshot.entries.isEmpty()) {
        _exportUiState.update {
          it.copy(
            isExporting = false,
            statusMessageRes = R.string.export_empty_error,
            exportedCount = null,
            isError = true,
          )
        }
        return@launch
      }

      _exportUiState.update {
        it.copy(
          isExporting = true,
          processedCount = 0,
          totalCount = snapshot.entries.size,
          statusMessageRes = null,
          exportedCount = null,
          isError = false,
        )
      }

      val photosByEntry = if (snapshot.includePhotos) {
        repository.getActivePhotosByEntryOnce()
      } else {
        emptyMap()
      }

      when (
        val result = exportManager.exportToUri(
          targetUri = targetUri,
          entries = snapshot.entries,
          photosByEntry = photosByEntry,
          format = snapshot.format,
          includePhotos = snapshot.includePhotos,
          onProgress = { processed, total ->
            _exportUiState.update { state ->
              state.copy(processedCount = processed, totalCount = total)
            }
          },
        )
      ) {
        is ExportWriteResult.Success -> {
          _exportUiState.update {
            it.copy(
              isExporting = false,
              processedCount = result.exportedCount,
              totalCount = result.exportedCount,
              statusMessageRes = null,
              exportedCount = result.exportedCount,
              isError = false,
            )
          }
        }
        ExportWriteResult.Failed -> {
          _exportUiState.update {
            it.copy(
              isExporting = false,
              statusMessageRes = R.string.export_failed_error,
              exportedCount = null,
              isError = true,
            )
          }
        }
      }
    }
  }

  private fun resolveExportDateBounds(state: ExportUiState): Pair<Long?, Long?> {
    return when (state.rangeOption) {
      ExportRangeOption.ALL -> null to null
      ExportRangeOption.THIS_MONTH ->
        EntriesFilterUtils.resolveDateBounds(EntriesDateFilter.Quick(DateFilterOption.THIS_MONTH))
      ExportRangeOption.THIS_YEAR ->
        EntriesFilterUtils.resolveDateBounds(EntriesDateFilter.Quick(DateFilterOption.THIS_YEAR))
      ExportRangeOption.CUSTOM ->
        state.customFromMillis to state.customToMillis
    }
  }

  fun triggerSilentSyncIfSignedIn() {
    if (authUiState.value.session != null) {
      syncNow(showFeedback = false)
    }
  }

  companion object {
    fun factory(
      repository: JournalRepository,
      photoStorage: PhotoStorageManager,
      authRepository: SupabaseAuthRepository,
      syncRepository: JournalSyncRepository,
      aiReflectRepository: AiReflectRepository,
      aiCaptionRepository: AiCaptionRepository,
      aiReviewRepository: AiReviewRepository,
      chartAutofillRepository: ChartAutofillRepository,
      appLockRepository: AppLockRepository,
      dailyReminderRepository: DailyReminderRepository,
      exportManager: JournalExportManager,
      appUpdateManager: AppUpdateManager,
      networkMonitor: NetworkMonitor,
    ): ViewModelProvider.Factory =
      object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
          return JournalViewModel(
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
          ) as T
        }
      }
  }
}
