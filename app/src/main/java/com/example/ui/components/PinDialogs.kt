package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.PinHashManager
import com.example.ui.ForgotPinUiState
import com.example.ui.VerifyPinDialogUiState

@Composable
fun CreatePinDialog(
  isChangingPin: Boolean,
  onDismiss: () -> Unit,
  onSavePin: (String) -> Unit,
) {
  var pin by rememberSaveable { mutableStateOf("") }
  var confirmPin by rememberSaveable { mutableStateOf("") }
  var errorRes by rememberSaveable { mutableStateOf<Int?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text = stringResource(
          if (isChangingPin) R.string.pin_change_title else R.string.pin_create_title,
        ),
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
          text = stringResource(R.string.pin_create_subtitle),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        OutlinedTextField(
          value = pin,
          onValueChange = { input ->
            pin = input.filter { it in '0'..'9' }.take(6)
            errorRes = null
          },
          label = { Text(text = stringResource(R.string.pin_enter_label)) },
          singleLine = true,
          visualTransformation = PasswordVisualTransformation(),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("create_pin_input"),
        )

        OutlinedTextField(
          value = confirmPin,
          onValueChange = { input ->
            confirmPin = input.filter { it in '0'..'9' }.take(6)
            errorRes = null
          },
          label = { Text(text = stringResource(R.string.pin_confirm_label)) },
          singleLine = true,
          visualTransformation = PasswordVisualTransformation(),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("confirm_pin_input"),
        )

        val currentError = errorRes
        if (currentError != null) {
          Text(
            text = stringResource(currentError),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.testTag("create_pin_error"),
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          when {
            !PinHashManager.isValidPinFormat(pin) -> errorRes = R.string.pin_error_length
            pin != confirmPin -> errorRes = R.string.pin_error_mismatch
            else -> onSavePin(pin)
          }
        },
        modifier = Modifier.testTag("save_pin_button"),
      ) {
        Text(text = stringResource(R.string.pin_save))
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.testTag("cancel_create_pin_button"),
      ) {
        Text(text = stringResource(R.string.action_cancel))
      }
    },
  )
}

@Composable
fun VerifyPinDialog(
  subtitleRes: Int,
  state: VerifyPinDialogUiState,
  lockoutRemainingSeconds: Long,
  onVerifyPin: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  var pin by rememberSaveable { mutableStateOf("") }
  val isLockedOut = lockoutRemainingSeconds > 0L

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(text = stringResource(R.string.pin_verify_title)) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
          text = stringResource(subtitleRes),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        OutlinedTextField(
          value = pin,
          onValueChange = { input ->
            pin = input.filter { it in '0'..'9' }.take(6)
          },
          label = { Text(text = stringResource(R.string.lock_screen_pin_label)) },
          singleLine = true,
          enabled = !isLockedOut && !state.isVerifying,
          visualTransformation = PasswordVisualTransformation(),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("verify_current_pin_input"),
        )

        if (isLockedOut) {
          Text(
            text = stringResource(
              R.string.pin_error_lockout,
              formatLockoutTime(lockoutRemainingSeconds),
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.testTag("verify_pin_lockout_error"),
          )
        } else if (state.remainingTries != null) {
          Text(
            text = pluralStringResource(
              R.plurals.pin_error_wrong_remaining,
              state.remainingTries,
              state.remainingTries,
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.testTag("verify_pin_error"),
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onVerifyPin(pin) },
        enabled = !isLockedOut && !state.isVerifying && pin.length in 4..6,
        modifier = Modifier.testTag("verify_current_pin_button"),
      ) {
        if (state.isVerifying) {
          CircularProgressIndicator(
            modifier = Modifier.size(16.dp),
            strokeWidth = 2.dp,
            color = MaterialTheme.colorScheme.onPrimary,
          )
        } else {
          Text(text = stringResource(R.string.pin_continue))
        }
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(text = stringResource(R.string.action_cancel))
      }
    },
  )
}

@Composable
fun ForgotPinDialog(
  state: ForgotPinUiState,
  signedInEmail: String?,
  isOnline: Boolean,
  isSupabaseConfigured: Boolean,
  onVerifyAccountPassword: (String) -> Unit,
  onSaveNewPin: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  var password by rememberSaveable { mutableStateOf("") }
  var passwordVisible by rememberSaveable { mutableStateOf(false) }
  var newPin by rememberSaveable { mutableStateOf("") }
  var confirmPin by rememberSaveable { mutableStateOf("") }
  var pinFormatErrorRes by rememberSaveable { mutableStateOf<Int?>(null) }

  val canRecoverOnline = signedInEmail != null && isOnline && isSupabaseConfigured

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(text = stringResource(R.string.forgot_pin_title)) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (state.isPasswordVerified) {
          Text(
            text = stringResource(R.string.pin_create_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          OutlinedTextField(
            value = newPin,
            onValueChange = { input ->
              newPin = input.filter { it in '0'..'9' }.take(6)
              pinFormatErrorRes = null
            },
            label = { Text(text = stringResource(R.string.pin_enter_label)) },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("forgot_pin_new_input"),
          )

          OutlinedTextField(
            value = confirmPin,
            onValueChange = { input ->
              confirmPin = input.filter { it in '0'..'9' }.take(6)
              pinFormatErrorRes = null
            },
            label = { Text(text = stringResource(R.string.pin_confirm_label)) },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("forgot_pin_confirm_input"),
          )

          if (pinFormatErrorRes != null) {
            Text(
              text = stringResource(pinFormatErrorRes!!),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.error,
            )
          }
        } else if (!canRecoverOnline) {
          Text(
            text = stringResource(R.string.forgot_pin_offline_or_signed_out),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("forgot_pin_clear_data_notice"),
          )
        } else {
          Text(
            text = stringResource(R.string.forgot_pin_signed_in_hint, signedInEmail),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text(text = stringResource(R.string.forgot_pin_password_label)) },
            singleLine = true,
            enabled = !state.isVerifyingPassword,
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
              .testTag("forgot_pin_password_input"),
          )

          val errorText = state.errorText
            ?: state.errorMessageRes?.let { stringResource(it) }
          if (errorText != null) {
            Text(
              text = errorText,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.error,
              modifier = Modifier.testTag("forgot_pin_error"),
            )
          }
        }
      }
    },
    confirmButton = {
      if (state.isPasswordVerified) {
        Button(
          onClick = {
            when {
              !PinHashManager.isValidPinFormat(newPin) ->
                pinFormatErrorRes = R.string.pin_error_length
              newPin != confirmPin ->
                pinFormatErrorRes = R.string.pin_error_mismatch
              else -> onSaveNewPin(newPin)
            }
          },
          modifier = Modifier.testTag("forgot_pin_save_button"),
        ) {
          Text(text = stringResource(R.string.pin_save))
        }
      } else if (canRecoverOnline) {
        Button(
          onClick = { onVerifyAccountPassword(password) },
          enabled = password.isNotEmpty() && !state.isVerifyingPassword,
          modifier = Modifier.testTag("forgot_pin_verify_button"),
        ) {
          if (state.isVerifyingPassword) {
            CircularProgressIndicator(
              modifier = Modifier.size(16.dp),
              strokeWidth = 2.dp,
              color = MaterialTheme.colorScheme.onPrimary,
            )
          } else {
            Text(text = stringResource(R.string.forgot_pin_verify_button))
          }
        }
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(
          text = stringResource(
            if (!state.isPasswordVerified && !canRecoverOnline) {
              R.string.action_close
            } else {
              R.string.action_cancel
            },
          ),
        )
      }
    },
  )
}

fun formatLockoutTime(remainingSeconds: Long): String {
  val safe = remainingSeconds.coerceAtLeast(1L)
  val minutes = safe / 60L
  val seconds = safe % 60L
  return when {
    minutes > 0L && seconds > 0L -> "${minutes}m ${seconds}s"
    minutes > 0L -> "${minutes}m"
    else -> "${seconds}s"
  }
}
