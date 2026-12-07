package com.example.ui

import android.content.Intent
import android.net.Uri
import android.util.Patterns
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.AiCaptionRepository
import com.example.data.AiReflectRepository
import com.example.data.AppUpdateManager
import com.example.data.AuthResult
import com.example.data.CaptionResult
import com.example.data.JournalRepository
import com.example.data.JournalSyncRepository
import com.example.data.NetworkMonitor
import com.example.data.SupabaseAuthRepository
import com.example.data.SyncResult
import com.example.data.UpdateCheckResult
import com.example.data.UpdateDownloadResult
import com.example.data.local.PhotoStorageManager
import com.example.data.local.UserSession
import com.example.model.JournalEntry
import com.example.model.JournalPhoto
import com.example.model.MAX_PHOTOS_PER_ENTRY
import com.example.model.Mood
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

data class NewEntryUiState(
  val draftEntryId: String = UUID.randomUUID().toString(),
  val title: String = "",
  val body: String = "",
  val dateMillis: Long = System.currentTimeMillis(),
  val selectedMood: Mood = Mood.CALM,
  val photos: List<JournalPhoto> = emptyList(),
  val isProcessingPhoto: Boolean = false,
)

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

sealed interface UiFeedback {
  data object Saved : UiFeedback
  data object Updated : UiFeedback
  data object Empty : UiFeedback
  data object Error : UiFeedback
  data class Message(@StringRes val messageRes: Int) : UiFeedback
  data class PhotoSaveError(val exceptionName: String) : UiFeedback
  data class Deleted(val entryId: String) : UiFeedback
}

class JournalViewModel(
  private val repository: JournalRepository,
  private val photoStorage: PhotoStorageManager,
  private val authRepository: SupabaseAuthRepository,
  private val syncRepository: JournalSyncRepository,
  private val aiReflectRepository: AiReflectRepository,
  private val aiCaptionRepository: AiCaptionRepository,
  private val appUpdateManager: AppUpdateManager,
  private val networkMonitor: NetworkMonitor,
) : ViewModel() {
  private val _themeMode = MutableStateFlow(ThemeMode.SYSTEM)
  val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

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

  val activePhotosByEntry: StateFlow<Map<String, List<JournalPhoto>>> =
    repository.activePhotosByEntry.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = emptyMap(),
    )

  private val _feedback = Channel<UiFeedback>(Channel.BUFFERED)
  val feedback: Flow<UiFeedback> = _feedback.receiveAsFlow()

  init {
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

  fun setThemeMode(mode: ThemeMode) {
    _themeMode.value = mode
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
      var firstErrorClass: String? = null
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
        } catch (e: Exception) {
          if (firstErrorClass == null) {
            firstErrorClass = formatPhotoErrorLabel(e)
          }
        }
      }
      _newEntryState.update { state ->
        state.copy(
          photos = (state.photos + added).take(MAX_PHOTOS_PER_ENTRY),
          isProcessingPhoto = false,
        )
      }
      when {
        firstErrorClass != null -> _feedback.send(UiFeedback.PhotoSaveError(firstErrorClass))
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
      } catch (e: Exception) {
        _newEntryState.update { it.copy(isProcessingPhoto = false) }
        _feedback.send(UiFeedback.PhotoSaveError(formatPhotoErrorLabel(e)))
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
      var firstErrorClass: String? = null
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
        } catch (e: Exception) {
          if (firstErrorClass == null) {
            firstErrorClass = formatPhotoErrorLabel(e)
          }
        }
      }
      _isProcessingDetailPhoto.value = false
      when {
        firstErrorClass != null -> _feedback.send(UiFeedback.PhotoSaveError(firstErrorClass))
        skippedForLimit -> _feedback.send(UiFeedback.Message(R.string.photos_limit_reached))
      }
      if (toProcess.isNotEmpty() && firstErrorClass == null) {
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
      } catch (e: Exception) {
        _feedback.send(UiFeedback.PhotoSaveError(formatPhotoErrorLabel(e)))
      } finally {
        _isProcessingDetailPhoto.value = false
        photoStorage.deleteFileQuietly(tempFile)
      }
    }
  }

  private fun formatPhotoErrorLabel(e: Exception): String {
    val className = e::class.java.simpleName.ifBlank { "Exception" }
    if (e !is IllegalArgumentException) return className
    val msg = e.message?.trim().orEmpty()
    return if (msg.isNotEmpty() && !msg.contains("/") && !msg.contains("://")) {
      "$className: $msg"
    } else {
      className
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

  private fun triggerSilentSyncIfSignedIn() {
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
            appUpdateManager = appUpdateManager,
            networkMonitor = networkMonitor,
          ) as T
        }
      }
  }
}
