package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.DailyReminderNotificationHelper
import com.example.model.AppLockConfig
import com.example.model.DailyReminderConfig
import com.example.model.ExportFormat
import com.example.model.ExportRangeOption
import com.example.model.LockDelayOption
import com.example.model.SessionRule
import com.example.model.TradingSessionsConfig
import com.example.ui.AppUpdateUiState
import com.example.ui.AuthUiState
import com.example.ui.ExportDocumentLaunchRequest
import com.example.ui.ExportUiState
import com.example.ui.VerifyPinDialogUiState
import com.example.ui.components.CreatePinDialog
import com.example.ui.components.ExportCustomDateRangeDialog
import com.example.ui.components.TradingSessionsSettingsCard
import com.example.ui.components.VerifyPinDialog
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class PinSettingsDialogStep {
  NONE,
  CREATE_NEW,
  VERIFY_TO_DISABLE,
  VERIFY_TO_CHANGE,
  CREATE_REPLACEMENT,
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
  themeMode: ThemeMode,
  onThemeModeChange: (ThemeMode) -> Unit,
  aiReflectEnabled: Boolean,
  onAiReflectEnabledChange: (Boolean) -> Unit,
  aiCaptionEnabled: Boolean,
  onAiCaptionEnabledChange: (Boolean) -> Unit,
  aiReviewEnabled: Boolean,
  onAiReviewEnabledChange: (Boolean) -> Unit,
  aiChartReadingEnabled: Boolean,
  onAiChartReadingEnabledChange: (Boolean) -> Unit,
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
  onShowMessage: (Int) -> Unit,
  updateState: AppUpdateUiState,
  onCheckForUpdatesClick: () -> Unit,
  onDownloadAndInstallUpdateClick: () -> Unit,
  authState: AuthUiState,
  onAuthEmailChange: (String) -> Unit,
  onAuthPasswordChange: (String) -> Unit,
  onLogInClick: () -> Unit,
  onSignUpClick: () -> Unit,
  onLogOutClick: () -> Unit,
  onSyncNowClick: () -> Unit,
  tradingSessionsConfig: TradingSessionsConfig,
  onUpdateTradingSessionRule: (SessionRule) -> Unit,
  onResetTradingSessions: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  var passwordVisible by rememberSaveable { mutableStateOf(false) }
  var pinDialogStep by rememberSaveable { mutableStateOf(PinSettingsDialogStep.NONE) }
  var showReminderTimeDialog by rememberSaveable { mutableStateOf(false) }
  var reminderPermissionDenied by rememberSaveable { mutableStateOf(false) }
  var showExportCustomDateDialog by rememberSaveable { mutableStateOf(false) }

  DisposableEffect(lifecycleOwner, context) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME && DailyReminderNotificationHelper.canPostNotifications(context)) {
        reminderPermissionDenied = false
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
    }
  }

  val notificationPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    if (granted && NotificationManagerCompat.from(context).areNotificationsEnabled()) {
      reminderPermissionDenied = false
      onDailyReminderEnabledChange(true)
    } else {
      reminderPermissionDenied = true
      onDailyReminderEnabledChange(false)
    }
  }

  val pdfCreateDocumentLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument(ExportFormat.PDF.mimeType),
  ) { uri ->
    if (uri != null) {
      onExportToUri(uri)
    } else {
      onExportCancelled()
    }
  }

  val txtCreateDocumentLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument(ExportFormat.PLAIN_TEXT.mimeType),
  ) { uri ->
    if (uri != null) {
      onExportToUri(uri)
    } else {
      onExportCancelled()
    }
  }

  LaunchedEffect(exportDocumentEvents) {
    exportDocumentEvents.collect { request ->
      onExternalAppFlowStarting()
      runCatching {
        when (request.format) {
          ExportFormat.PDF -> pdfCreateDocumentLauncher.launch(request.suggestedFileName)
          ExportFormat.PLAIN_TEXT -> txtCreateDocumentLauncher.launch(request.suggestedFileName)
        }
      }.onFailure {
        onCancelExternalAppFlow()
        onExportCancelled()
        onShowMessage(R.string.export_picker_unavailable)
      }
    }
  }

  val cardWidthModifier = Modifier
    .fillMaxWidth()
    .widthIn(max = 600.dp)
  val lastSyncFormatter = remember { SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()) }

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .imePadding()
      .testTag("settings_screen"),
    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 20.dp),
    verticalArrangement = Arrangement.spacedBy(20.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    item(key = "settings_header", contentType = "settings_header") {
      Text(
        text = stringResource(R.string.settings_title),
        style = MaterialTheme.typography.headlineLarge,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = cardWidthModifier,
      )
    }

    item(key = "section_appearance", contentType = "section_appearance") {
      Column(
        modifier = cardWidthModifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = stringResource(R.string.settings_section_appearance),
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
        )

        Card(
          modifier = Modifier.fillMaxWidth(),
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
          ),
          shape = MaterialTheme.shapes.medium,
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Icon(
                imageVector = Icons.Outlined.DarkMode,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
              )
              Column {
                Text(
                  text = stringResource(R.string.settings_theme_label),
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = stringResource(R.string.settings_theme_description),
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }

            val options = remember {
              listOf(
                ThemeMode.SYSTEM to R.string.settings_theme_system,
                ThemeMode.LIGHT to R.string.settings_theme_light,
                ThemeMode.DARK to R.string.settings_theme_dark,
              )
            }

            SingleChoiceSegmentedButtonRow(
              modifier = Modifier
                .fillMaxWidth()
                .testTag("theme_mode_selector"),
            ) {
              options.forEachIndexed { index, (mode, labelRes) ->
                SegmentedButton(
                  selected = themeMode == mode,
                  onClick = { onThemeModeChange(mode) },
                  shape = SegmentedButtonDefaults.itemShape(
                    index = index,
                    count = options.size,
                  ),
                  modifier = Modifier.testTag("theme_option_${mode.name.lowercase()}"),
                  label = { Text(text = stringResource(labelRes)) },
                )
              }
            }
          }
        }
      }
    }

    item(key = "section_account", contentType = "section_account") {
      Column(
        modifier = cardWidthModifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = stringResource(R.string.settings_section_account),
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
        )

        Card(
          modifier = Modifier.fillMaxWidth(),
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
          ),
          shape = MaterialTheme.shapes.medium,
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            val activeSession = authState.session
            if (activeSession != null) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Icon(
                  imageVector = Icons.Outlined.AccountCircle,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(24.dp),
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Text(
                    text = stringResource(
                      R.string.settings_account_signed_in_as,
                      activeSession.email,
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("account_signed_in_email"),
                  )
                  val formattedLastSyncedTime = remember(authState.lastSyncedAtMillis, lastSyncFormatter) {
                    authState.lastSyncedAtMillis?.let { millis ->
                      lastSyncFormatter.format(Date(millis))
                    }
                  }
                  val lastSyncedText = if (authState.isSyncing) {
                    stringResource(R.string.settings_account_syncing)
                  } else {
                    val formattedTime = formattedLastSyncedTime
                      ?: stringResource(R.string.settings_account_last_synced_never)
                    stringResource(R.string.settings_account_last_synced, formattedTime)
                  }
                  Text(
                    text = lastSyncedText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("account_last_synced"),
                  )
                }
              }

              val syncStatusRes = authState.syncStatusMessageRes
              if (syncStatusRes != null) {
                Text(
                  text = stringResource(syncStatusRes),
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.tertiary,
                  modifier = Modifier.testTag("account_sync_status"),
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Button(
                  onClick = onSyncNowClick,
                  enabled = !authState.isSyncing && !authState.isLoading,
                  modifier = Modifier
                    .weight(1f)
                    .testTag("sync_now_button"),
                ) {
                  if (authState.isSyncing) {
                    CircularProgressIndicator(
                      modifier = Modifier.size(16.dp),
                      strokeWidth = 2.dp,
                      color = MaterialTheme.colorScheme.onPrimary,
                    )
                  } else {
                    Icon(
                      imageVector = Icons.Outlined.Sync,
                      contentDescription = null,
                      modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = stringResource(R.string.settings_account_sync_now))
                  }
                }

                OutlinedButton(
                  onClick = onLogOutClick,
                  enabled = !authState.isLoading && !authState.isSyncing,
                  modifier = Modifier
                    .weight(1f)
                    .testTag("logout_button"),
                ) {
                  if (authState.isLoading) {
                    CircularProgressIndicator(
                      modifier = Modifier.size(16.dp),
                      strokeWidth = 2.dp,
                    )
                  } else {
                    Text(text = stringResource(R.string.settings_account_logout))
                  }
                }
              }
            } else {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Icon(
                  imageVector = Icons.Outlined.PersonOutline,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(22.dp),
                )
                Text(
                  text = stringResource(R.string.settings_account_subtitle_signed_out),
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }

              if (!authState.isSupabaseConfigured) {
                Text(
                  text = stringResource(R.string.settings_account_not_configured),
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.tertiary,
                  modifier = Modifier.testTag("supabase_not_configured_notice"),
                )
              }

              OutlinedTextField(
                value = authState.emailInput,
                onValueChange = onAuthEmailChange,
                label = { Text(text = stringResource(R.string.settings_account_email_label)) },
                singleLine = true,
                enabled = !authState.isLoading,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("auth_email_input"),
              )

              OutlinedTextField(
                value = authState.passwordInput,
                onValueChange = onAuthPasswordChange,
                label = { Text(text = stringResource(R.string.settings_account_password_label)) },
                singleLine = true,
                enabled = !authState.isLoading,
                visualTransformation = if (passwordVisible) {
                  VisualTransformation.None
                } else {
                  PasswordVisualTransformation()
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                trailingIcon = {
                  IconButton(onClick = { passwordVisible = !passwordVisible }) {
                    Icon(
                      imageVector = if (passwordVisible) {
                        Icons.Outlined.VisibilityOff
                      } else {
                        Icons.Outlined.Visibility
                      },
                      contentDescription = stringResource(
                        if (passwordVisible) {
                          R.string.action_hide_password
                        } else {
                          R.string.action_show_password
                        },
                      ),
                    )
                  }
                },
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("auth_password_input"),
              )

              val feedbackText = authState.inlineErrorText
                ?: authState.inlineMessageRes?.let { stringResource(it) }
              if (feedbackText != null) {
                Text(
                  text = feedbackText,
                  style = MaterialTheme.typography.bodyMedium,
                  color = if (authState.inlineMessageRes == R.string.settings_account_signup_confirm_email) {
                    MaterialTheme.colorScheme.primary
                  } else {
                    MaterialTheme.colorScheme.error
                  },
                  modifier = Modifier.testTag("auth_inline_feedback"),
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Button(
                  onClick = onLogInClick,
                  enabled = !authState.isLoading && authState.isSupabaseConfigured,
                  modifier = Modifier
                    .weight(1f)
                    .testTag("login_button"),
                ) {
                  if (authState.isLoading) {
                    CircularProgressIndicator(
                      modifier = Modifier.size(18.dp),
                      strokeWidth = 2.dp,
                      color = MaterialTheme.colorScheme.onPrimary,
                    )
                  } else {
                    Text(text = stringResource(R.string.settings_account_login))
                  }
                }

                OutlinedButton(
                  onClick = onSignUpClick,
                  enabled = !authState.isLoading && authState.isSupabaseConfigured,
                  modifier = Modifier
                    .weight(1f)
                    .testTag("signup_button"),
                ) {
                  Text(text = stringResource(R.string.settings_account_signup))
                }
              }
            }
          }
        }
      }
    }

    item(key = "section_ai_reflect", contentType = "section_ai_toggle") {
      Column(
        modifier = cardWidthModifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = stringResource(R.string.settings_section_ai_reflect),
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
        )

        Card(
          modifier = Modifier.fillMaxWidth(),
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
          ),
          shape = MaterialTheme.shapes.medium,
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Icon(
                imageVector = Icons.Outlined.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
              )
              Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
              ) {
                Text(
                  text = stringResource(R.string.settings_ai_reflect_title),
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = stringResource(R.string.settings_ai_reflect_description),
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Switch(
                checked = aiReflectEnabled,
                onCheckedChange = onAiReflectEnabledChange,
                modifier = Modifier.testTag("ai_reflect_toggle"),
              )
            }

            Text(
              text = stringResource(R.string.settings_ai_reflect_privacy_note),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.testTag("ai_reflect_privacy_note"),
            )
          }
        }
      }
    }

    item(key = "section_ai_caption", contentType = "section_ai_toggle") {
      Column(
        modifier = cardWidthModifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = stringResource(R.string.settings_section_ai_caption),
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
        )

        Card(
          modifier = Modifier.fillMaxWidth(),
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
          ),
          shape = MaterialTheme.shapes.medium,
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Icon(
                imageVector = Icons.Outlined.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
              )
              Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
              ) {
                Text(
                  text = stringResource(R.string.settings_ai_caption_title),
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = stringResource(R.string.settings_ai_caption_description),
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Switch(
                checked = aiCaptionEnabled,
                onCheckedChange = onAiCaptionEnabledChange,
                modifier = Modifier.testTag("ai_caption_toggle"),
              )
            }

            Text(
              text = stringResource(R.string.settings_ai_caption_privacy_note),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.testTag("ai_caption_privacy_note"),
            )
          }
        }
      }
    }

    item(key = "section_ai_review", contentType = "section_ai_toggle") {
      Column(
        modifier = cardWidthModifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = stringResource(R.string.settings_section_ai_review),
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
        )

        Card(
          modifier = Modifier.fillMaxWidth(),
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
          ),
          shape = MaterialTheme.shapes.medium,
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Icon(
                imageVector = Icons.Outlined.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
              )
              Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
              ) {
                Text(
                  text = stringResource(R.string.settings_ai_review_title),
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = stringResource(R.string.settings_ai_review_description),
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Switch(
                checked = aiReviewEnabled,
                onCheckedChange = onAiReviewEnabledChange,
                modifier = Modifier.testTag("ai_review_toggle"),
              )
            }

            Text(
              text = stringResource(R.string.settings_ai_review_privacy_note),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.testTag("ai_review_privacy_note"),
            )
          }
        }
      }
    }

    item(key = "section_ai_chart_reading", contentType = "section_ai_toggle") {
      Column(
        modifier = cardWidthModifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = stringResource(R.string.settings_section_ai_chart_reading),
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
        )

        Card(
          modifier = Modifier.fillMaxWidth(),
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
          ),
          shape = MaterialTheme.shapes.medium,
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Icon(
                imageVector = Icons.Outlined.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
              )
              Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
              ) {
                Text(
                  text = stringResource(R.string.settings_ai_chart_reading_title),
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = stringResource(R.string.settings_ai_chart_reading_description),
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Switch(
                checked = aiChartReadingEnabled,
                onCheckedChange = onAiChartReadingEnabledChange,
                modifier = Modifier.testTag("ai_chart_reading_toggle"),
              )
            }

            Text(
              text = stringResource(R.string.settings_ai_chart_reading_privacy_note),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.testTag("ai_chart_reading_privacy_note"),
            )
          }
        }
      }
    }

    item(key = "section_app_lock", contentType = "section_app_lock") {
      Column(
        modifier = cardWidthModifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = stringResource(R.string.settings_section_app_lock),
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
        )

        Card(
          modifier = Modifier.fillMaxWidth(),
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
          ),
          shape = MaterialTheme.shapes.medium,
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Icon(
                imageVector = Icons.Outlined.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
              )
              Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
              ) {
                Text(
                  text = stringResource(R.string.settings_app_lock_title),
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = stringResource(R.string.settings_app_lock_description),
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Switch(
                checked = appLockConfig.isEnabled,
                onCheckedChange = { wantEnabled ->
                  onResetVerifyPinState()
                  pinDialogStep = if (wantEnabled) {
                    PinSettingsDialogStep.CREATE_NEW
                  } else {
                    PinSettingsDialogStep.VERIFY_TO_DISABLE
                  }
                },
                modifier = Modifier.testTag("app_lock_toggle"),
              )
            }

            if (appLockConfig.isEnabled) {
              if (isBiometricSupported) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.Fingerprint,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                  )
                  Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                  ) {
                    Text(
                      text = stringResource(R.string.settings_app_lock_biometric_title),
                      style = MaterialTheme.typography.titleMedium,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                      text = stringResource(R.string.settings_app_lock_biometric_description),
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  Switch(
                    checked = appLockConfig.biometricEnabled,
                    onCheckedChange = onBiometricEnabledChange,
                    modifier = Modifier.testTag("app_lock_biometric_toggle"),
                  )
                }
              }

              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                  text = stringResource(R.string.settings_app_lock_delay_label),
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalArrangement = Arrangement.spacedBy(4.dp),
                  modifier = Modifier.testTag("app_lock_delay_selector"),
                ) {
                  LockDelayOption.entries.forEach { option ->
                    FilterChip(
                      selected = appLockConfig.lockDelay == option,
                      onClick = { onLockDelayChange(option) },
                      label = { Text(text = stringResource(option.labelRes)) },
                      modifier = Modifier.testTag("app_lock_delay_${option.name.lowercase()}"),
                    )
                  }
                }
              }

              OutlinedButton(
                onClick = {
                  onResetVerifyPinState()
                  pinDialogStep = PinSettingsDialogStep.VERIFY_TO_CHANGE
                },
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("app_lock_change_pin_button"),
              ) {
                Text(text = stringResource(R.string.settings_app_lock_change_pin))
              }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Icon(
                imageVector = Icons.Outlined.Shield,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
              )
              Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
              ) {
                Text(
                  text = stringResource(R.string.settings_hide_in_recents_title),
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = stringResource(R.string.settings_hide_in_recents_description),
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Switch(
                checked = appLockConfig.hideInRecents,
                onCheckedChange = onHideInRecentsChange,
                modifier = Modifier.testTag("hide_in_recents_toggle"),
              )
            }
          }
        }
      }
    }

    item(key = "section_reminder", contentType = "section_reminder") {
      Column(
        modifier = cardWidthModifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = stringResource(R.string.settings_section_reminder),
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
        )

        Card(
          modifier = Modifier.fillMaxWidth(),
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
          ),
          shape = MaterialTheme.shapes.medium,
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Icon(
                imageVector = Icons.Outlined.NotificationsActive,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
              )
              Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
              ) {
                Text(
                  text = stringResource(R.string.settings_reminder_title),
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = stringResource(R.string.settings_reminder_description),
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Switch(
                checked = dailyReminderConfig.enabled,
                onCheckedChange = { wantEnabled ->
                  if (!wantEnabled) {
                    reminderPermissionDenied = false
                    onDailyReminderEnabledChange(false)
                  } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val hasPermission = ContextCompat.checkSelfPermission(
                      context,
                      Manifest.permission.POST_NOTIFICATIONS,
                    ) == PackageManager.PERMISSION_GRANTED
                    if (!hasPermission) {
                      notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else if (NotificationManagerCompat.from(context).areNotificationsEnabled()) {
                      reminderPermissionDenied = false
                      onDailyReminderEnabledChange(true)
                    } else {
                      reminderPermissionDenied = true
                      onDailyReminderEnabledChange(false)
                    }
                  } else {
                    if (NotificationManagerCompat.from(context).areNotificationsEnabled()) {
                      reminderPermissionDenied = false
                      onDailyReminderEnabledChange(true)
                    } else {
                      reminderPermissionDenied = true
                      onDailyReminderEnabledChange(false)
                    }
                  }
                },
                modifier = Modifier.testTag("daily_reminder_toggle"),
              )
            }

            if (reminderPermissionDenied && !dailyReminderConfig.enabled) {
              Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                  text = stringResource(R.string.settings_reminder_permission_denied),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.error,
                  modifier = Modifier.testTag("daily_reminder_permission_notice"),
                )
                TextButton(
                  onClick = {
                    runCatching {
                      context.startActivity(
                        DailyReminderNotificationHelper.createNotificationSettingsIntent(context),
                      )
                    }
                  },
                  modifier = Modifier.testTag("daily_reminder_open_settings_button"),
                ) {
                  Text(text = stringResource(R.string.settings_reminder_open_settings))
                }
              }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            val formattedReminderTime = remember(
              dailyReminderConfig.hour,
              dailyReminderConfig.minute,
              context,
            ) {
              val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, dailyReminderConfig.hour)
                set(Calendar.MINUTE, dailyReminderConfig.minute)
              }
              DateFormat.getTimeFormat(context).format(cal.time)
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                  text = stringResource(R.string.settings_reminder_time_label),
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = formattedReminderTime,
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.testTag("daily_reminder_time_value"),
                )
              }
              OutlinedButton(
                onClick = { showReminderTimeDialog = true },
                modifier = Modifier.testTag("daily_reminder_time_button"),
              ) {
                Icon(
                  imageVector = Icons.Outlined.Schedule,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = stringResource(R.string.settings_reminder_change_time))
              }
            }
          }
        }
      }
    }

    item(key = "section_export", contentType = "section_export") {
      Column(
        modifier = cardWidthModifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = stringResource(R.string.settings_section_export),
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
        )

        Card(
          modifier = Modifier.fillMaxWidth(),
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
          ),
          shape = MaterialTheme.shapes.medium,
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Icon(
                imageVector = Icons.Outlined.Description,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
              )
              Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                  text = stringResource(R.string.settings_export_title),
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = stringResource(R.string.settings_export_description),
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(
                text = stringResource(R.string.export_range_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              val customLabel = formatExportCustomDateLabel(
                fromMillis = exportState.customFromMillis,
                toMillis = exportState.customToMillis,
              )
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.testTag("export_range_selector"),
              ) {
                ExportRangeOption.entries.forEach { option ->
                  val selected = exportState.rangeOption == option
                  FilterChip(
                    selected = selected,
                    enabled = !exportState.isExporting,
                    onClick = {
                      if (option == ExportRangeOption.CUSTOM) {
                        showExportCustomDateDialog = true
                      } else {
                        onSelectExportRange(option)
                      }
                    },
                    label = {
                      Text(
                        text = if (option == ExportRangeOption.CUSTOM && customLabel != null) {
                          customLabel
                        } else {
                          stringResource(option.labelRes)
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    },
                    modifier = Modifier.testTag("export_range_${option.name.lowercase()}"),
                  )
                }
              }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(
                text = stringResource(R.string.export_format_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("export_format_selector"),
              ) {
                ExportFormat.entries.forEachIndexed { index, format ->
                  SegmentedButton(
                    selected = exportState.format == format,
                    enabled = !exportState.isExporting,
                    onClick = { onSelectExportFormat(format) },
                    shape = SegmentedButtonDefaults.itemShape(
                      index = index,
                      count = ExportFormat.entries.size,
                    ),
                    modifier = Modifier.testTag("export_format_${format.name.lowercase()}"),
                    label = { Text(text = stringResource(format.labelRes)) },
                  )
                }
              }
            }

            if (exportState.format == ExportFormat.PDF) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Column(
                  modifier = Modifier.weight(1f),
                  verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                  Text(
                    text = stringResource(R.string.export_include_photos_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Text(
                    text = stringResource(R.string.export_include_photos_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Switch(
                  checked = exportState.includePhotos,
                  enabled = !exportState.isExporting,
                  onCheckedChange = onSetExportIncludePhotos,
                  modifier = Modifier.testTag("export_include_photos_toggle"),
                )
              }
            }

            if (exportState.isExporting) {
              Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                  text = stringResource(
                    R.string.export_progress_label,
                    exportState.processedCount,
                    exportState.totalCount,
                  ),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.testTag("export_progress_text"),
                )
                if (exportState.totalCount > 0) {
                  LinearProgressIndicator(
                    progress = {
                      (exportState.processedCount.toFloat() / exportState.totalCount.toFloat())
                        .coerceIn(0f, 1f)
                    },
                    modifier = Modifier
                      .fillMaxWidth()
                      .testTag("export_progress_bar"),
                  )
                } else {
                  LinearProgressIndicator(
                    modifier = Modifier
                      .fillMaxWidth()
                      .testTag("export_progress_bar"),
                  )
                }
              }
            }

            val exportedCount = exportState.exportedCount
            val exportStatusRes = exportState.statusMessageRes
            if (exportedCount != null) {
              Text(
                text = pluralStringResource(
                  R.plurals.export_success_count,
                  exportedCount,
                  exportedCount,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("export_status_text"),
              )
            } else if (exportStatusRes != null) {
              Text(
                text = stringResource(exportStatusRes),
                style = MaterialTheme.typography.bodyMedium,
                color = if (exportState.isError) {
                  MaterialTheme.colorScheme.error
                } else {
                  MaterialTheme.colorScheme.primary
                },
                modifier = Modifier.testTag("export_status_text"),
              )
            }

            Button(
              onClick = onRequestExportClick,
              enabled = !exportState.isExporting,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("export_button"),
            ) {
              if (exportState.isExporting) {
                CircularProgressIndicator(
                  modifier = Modifier.size(18.dp),
                  strokeWidth = 2.dp,
                  color = MaterialTheme.colorScheme.onPrimary,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(R.string.export_exporting_button))
              } else {
                Icon(
                  imageVector = Icons.Outlined.FileUpload,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(R.string.export_button))
              }
            }

            Text(
              text = stringResource(R.string.export_lock_warning_note),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.testTag("export_lock_warning_note"),
            )
          }
        }
      }
    }

    item(key = "section_updates", contentType = "section_updates") {
      Column(
        modifier = cardWidthModifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = stringResource(R.string.settings_section_updates),
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
        )

        Card(
          modifier = Modifier.fillMaxWidth(),
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
          ),
          shape = MaterialTheme.shapes.medium,
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Icon(
                imageVector = Icons.Outlined.SystemUpdate,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
              )
              Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                  text = stringResource(R.string.settings_section_updates),
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = stringResource(
                    R.string.settings_updates_installed_version,
                    updateState.versionName,
                    updateState.versionCode,
                  ),
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.testTag("updates_installed_version"),
                )
              }
            }

            val statusRes = updateState.statusMessageRes
            if (statusRes != null) {
              val statusArg = updateState.statusArg
              val statusText = if (statusArg != null) {
                stringResource(statusRes, statusArg)
              } else {
                stringResource(statusRes)
              }
              Text(
                text = statusText,
                style = MaterialTheme.typography.bodyMedium,
                color = if (updateState.isError) {
                  MaterialTheme.colorScheme.error
                } else {
                  MaterialTheme.colorScheme.primary
                },
                modifier = Modifier.testTag("updates_status_text"),
              )
            }

            if (updateState.isDownloading) {
              Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                  text = stringResource(R.string.settings_updates_downloading),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val progress = updateState.downloadProgress
                if (progress != null) {
                  LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                      .fillMaxWidth()
                      .testTag("updates_download_progress"),
                  )
                } else {
                  LinearProgressIndicator(
                    modifier = Modifier
                      .fillMaxWidth()
                      .testTag("updates_download_progress"),
                  )
                }
              }
            }

            OutlinedButton(
              onClick = onCheckForUpdatesClick,
              enabled = !updateState.isChecking && !updateState.isDownloading,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("check_updates_button"),
            ) {
              if (updateState.isChecking) {
                CircularProgressIndicator(
                  modifier = Modifier.size(16.dp),
                  strokeWidth = 2.dp,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(R.string.settings_updates_checking))
              } else {
                Text(text = stringResource(R.string.settings_updates_check_button))
              }
            }

            if (updateState.availableBuild != null) {
              Button(
                onClick = onDownloadAndInstallUpdateClick,
                enabled = !updateState.isChecking && !updateState.isDownloading,
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("download_install_button"),
              ) {
                Icon(
                  imageVector = Icons.Outlined.Download,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = stringResource(
                    if (updateState.downloadedApkPath != null) {
                      R.string.settings_updates_install_ready
                    } else {
                      R.string.settings_updates_download_install
                    },
                  ),
                )
              }
            }
          }
        }
      }
    }

    item(key = "section_trading_sessions", contentType = "section_trading_sessions") {
      TradingSessionsSettingsCard(
        config = tradingSessionsConfig,
        onUpdateRule = onUpdateTradingSessionRule,
        onResetDefaults = onResetTradingSessions,
        modifier = cardWidthModifier,
      )
    }

    item(key = "section_about", contentType = "section_about") {
      Column(
        modifier = cardWidthModifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = stringResource(R.string.settings_section_about),
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
        )

        Card(
          modifier = Modifier.fillMaxWidth(),
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
          ),
          shape = MaterialTheme.shapes.medium,
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
          ) {
            Icon(
              imageVector = Icons.Outlined.Lock,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(22.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                text = stringResource(R.string.settings_about_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = stringResource(R.string.settings_about_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }

    item(key = "settings_bottom_spacer", contentType = "settings_spacer") {
      Spacer(modifier = Modifier.height(8.dp))
    }
  }

  when (pinDialogStep) {
    PinSettingsDialogStep.NONE -> Unit
    PinSettingsDialogStep.CREATE_NEW -> {
      CreatePinDialog(
        isChangingPin = false,
        onDismiss = { pinDialogStep = PinSettingsDialogStep.NONE },
        onSavePin = { pin ->
          pinDialogStep = PinSettingsDialogStep.NONE
          onEnableAppLockWithPin(pin)
        },
      )
    }
    PinSettingsDialogStep.VERIFY_TO_DISABLE -> {
      VerifyPinDialog(
        subtitleRes = R.string.pin_verify_disable_subtitle,
        state = verifyPinState,
        lockoutRemainingSeconds = lockoutRemainingSeconds,
        onVerifyPin = { pin ->
          onVerifyCurrentPin(pin) {
            pinDialogStep = PinSettingsDialogStep.NONE
            onDisableAppLock()
          }
        },
        onDismiss = {
          onResetVerifyPinState()
          pinDialogStep = PinSettingsDialogStep.NONE
        },
      )
    }
    PinSettingsDialogStep.VERIFY_TO_CHANGE -> {
      VerifyPinDialog(
        subtitleRes = R.string.pin_verify_change_subtitle,
        state = verifyPinState,
        lockoutRemainingSeconds = lockoutRemainingSeconds,
        onVerifyPin = { pin ->
          onVerifyCurrentPin(pin) {
            pinDialogStep = PinSettingsDialogStep.CREATE_REPLACEMENT
          }
        },
        onDismiss = {
          onResetVerifyPinState()
          pinDialogStep = PinSettingsDialogStep.NONE
        },
      )
    }
    PinSettingsDialogStep.CREATE_REPLACEMENT -> {
      CreatePinDialog(
        isChangingPin = true,
        onDismiss = { pinDialogStep = PinSettingsDialogStep.NONE },
        onSavePin = { pin ->
          pinDialogStep = PinSettingsDialogStep.NONE
          onChangePin(pin)
        },
      )
    }
  }

  if (showReminderTimeDialog) {
    val timePickerState = rememberTimePickerState(
      initialHour = dailyReminderConfig.hour,
      initialMinute = dailyReminderConfig.minute,
      is24Hour = DateFormat.is24HourFormat(context),
    )
    var useKeyboardInput by rememberSaveable { mutableStateOf(false) }

    AlertDialog(
      onDismissRequest = { showReminderTimeDialog = false },
      title = {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = stringResource(R.string.settings_reminder_time_dialog_title),
            modifier = Modifier.weight(1f),
          )
          IconButton(
            onClick = { useKeyboardInput = !useKeyboardInput },
            modifier = Modifier.testTag("daily_reminder_input_mode_button"),
          ) {
            Icon(
              imageVector = if (useKeyboardInput) Icons.Outlined.Schedule else Icons.Outlined.Keyboard,
              contentDescription = stringResource(R.string.settings_reminder_switch_input_cd),
            )
          }
        }
      },
      text = {
        if (useKeyboardInput) {
          TimeInput(state = timePickerState)
        } else {
          TimePicker(state = timePickerState)
        }
      },
      confirmButton = {
        Button(
          onClick = {
            showReminderTimeDialog = false
            onDailyReminderTimeChange(timePickerState.hour, timePickerState.minute)
          },
          modifier = Modifier.testTag("daily_reminder_time_save_button"),
        ) {
          Text(text = stringResource(R.string.settings_reminder_time_save))
        }
      },
      dismissButton = {
        TextButton(
          onClick = { showReminderTimeDialog = false },
          modifier = Modifier.testTag("daily_reminder_time_cancel_button"),
        ) {
          Text(text = stringResource(R.string.action_cancel))
        }
      },
    )
  }

  if (showExportCustomDateDialog) {
    ExportCustomDateRangeDialog(
      initialFromMillis = exportState.customFromMillis,
      initialToMillis = exportState.customToMillis,
      onDismiss = { showExportCustomDateDialog = false },
      onApply = { fromMillis, toMillis ->
        showExportCustomDateDialog = false
        onSetExportCustomDateRange(fromMillis, toMillis)
      },
    )
  }
}

@Composable
private fun formatExportCustomDateLabel(
  fromMillis: Long?,
  toMillis: Long?,
): String? {
  if (fromMillis == null && toMillis == null) return null
  val formatter = remember { SimpleDateFormat("MMM d", Locale.getDefault()) }
  val fromText = fromMillis?.let { formatter.format(Date(it)) }
  val toText = toMillis?.let { formatter.format(Date(it)) }
  return when {
    fromText != null && toText != null ->
      stringResource(R.string.entries_custom_date_range_label, fromText, toText)
    fromText != null ->
      stringResource(R.string.entries_custom_date_from_label, fromText)
    toText != null ->
      stringResource(R.string.entries_custom_date_to_label, toText)
    else -> null
  }
}
