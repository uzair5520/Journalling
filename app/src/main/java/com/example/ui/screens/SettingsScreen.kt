package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.AppUpdateUiState
import com.example.ui.AuthUiState
import com.example.ui.theme.ThemeMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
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
  modifier: Modifier = Modifier,
) {
  var passwordVisible by remember { mutableStateOf(false) }

  Column(
    modifier = modifier
      .fillMaxSize()
      .imePadding()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 24.dp, vertical = 20.dp)
      .testTag("settings_screen"),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 600.dp),
      verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
      Text(
        text = stringResource(R.string.settings_title),
        style = MaterialTheme.typography.headlineLarge,
        color = MaterialTheme.colorScheme.onBackground,
      )

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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

            val options = listOf(
              ThemeMode.SYSTEM to R.string.settings_theme_system,
              ThemeMode.LIGHT to R.string.settings_theme_light,
              ThemeMode.DARK to R.string.settings_theme_dark,
            )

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

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                  val lastSyncedText = if (authState.isSyncing) {
                    stringResource(R.string.settings_account_syncing)
                  } else {
                    val formattedTime = authState.lastSyncedAtMillis?.let { millis ->
                      SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(millis))
                    } ?: stringResource(R.string.settings_account_last_synced_never)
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
                      contentDescription = null,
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

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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

      Spacer(modifier = Modifier.height(8.dp))
    }
  }
}
