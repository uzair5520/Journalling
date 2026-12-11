package com.example.ui.screens

import android.content.Context
import android.content.ContextWrapper
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.example.R
import com.example.ui.AppLockScreenUiState
import com.example.ui.ForgotPinUiState
import com.example.ui.components.ForgotPinDialog
import com.example.ui.components.formatLockoutTime

@Composable
fun AppLockScreen(
  uiState: AppLockScreenUiState,
  forgotPinState: ForgotPinUiState,
  signedInEmail: String?,
  isOnline: Boolean,
  isSupabaseConfigured: Boolean,
  onUnlockWithPin: (String) -> Unit,
  onBiometricUnlocked: () -> Unit,
  onOpenForgotPin: () -> Unit,
  onDismissForgotPin: () -> Unit,
  onVerifyAccountPassword: (String) -> Unit,
  onResetForgottenPin: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val activity = remember(context) { context.findFragmentActivity() }
  var pin by rememberSaveable(uiState.lockSessionId) { mutableStateOf("") }
  var showForgotDialog by rememberSaveable { mutableStateOf(false) }

  val isLockedOut = uiState.lockoutRemainingSeconds > 0L

  val promptTitle = stringResource(R.string.lock_screen_biometric_title)
  val promptSubtitle = stringResource(R.string.lock_screen_biometric_subtitle)
  val promptNegative = stringResource(R.string.lock_screen_biometric_negative)

  val launchBiometricPrompt: () -> Unit = {
    if (activity != null && uiState.canUseBiometric) {
      val executor = ContextCompat.getMainExecutor(activity)
      val prompt = BiometricPrompt(
        activity,
        executor,
        object : BiometricPrompt.AuthenticationCallback() {
          override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
            onBiometricUnlocked()
          }
        },
      )
      val promptInfo = BiometricPrompt.PromptInfo.Builder()
        .setTitle(promptTitle)
        .setSubtitle(promptSubtitle)
        .setNegativeButtonText(promptNegative)
        .setAllowedAuthenticators(
          BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.BIOMETRIC_WEAK,
        )
        .build()
      runCatching { prompt.authenticate(promptInfo) }
    }
  }

  LaunchedEffect(uiState.lockSessionId, uiState.canUseBiometric) {
    if (uiState.canUseBiometric && !isLockedOut) {
      launchBiometricPrompt()
    }
  }

  Surface(
    modifier = modifier
      .fillMaxSize()
      .testTag("app_lock_screen"),
    color = MaterialTheme.colorScheme.background,
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .imePadding()
        .padding(horizontal = 24.dp, vertical = 24.dp),
      contentAlignment = Alignment.Center,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 400.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Box(
          modifier = Modifier
            .size(68.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Outlined.Lock,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(32.dp),
          )
        }

        Text(
          text = stringResource(R.string.lock_screen_title),
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.onBackground,
          textAlign = TextAlign.Center,
        )

        Text(
          text = stringResource(R.string.lock_screen_subtitle),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )

        OutlinedTextField(
          value = pin,
          onValueChange = { input ->
            pin = input.filter { it in '0'..'9' }.take(6)
          },
          label = { Text(text = stringResource(R.string.lock_screen_pin_label)) },
          singleLine = true,
          enabled = !isLockedOut && !uiState.isVerifying,
          visualTransformation = PasswordVisualTransformation(),
          keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.NumberPassword,
            imeAction = ImeAction.Done,
          ),
          keyboardActions = KeyboardActions(
            onDone = {
              if (!isLockedOut && !uiState.isVerifying && pin.length in 4..6) {
                val entered = pin
                pin = ""
                onUnlockWithPin(entered)
              }
            },
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("lock_pin_input"),
        )

        if (isLockedOut) {
          Text(
            text = stringResource(
              R.string.pin_error_lockout,
              formatLockoutTime(uiState.lockoutRemainingSeconds),
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("lock_lockout_message"),
          )
        } else if (uiState.remainingTries != null) {
          Text(
            text = pluralStringResource(
              R.plurals.pin_error_wrong_remaining,
              uiState.remainingTries,
              uiState.remainingTries,
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("lock_wrong_pin_message"),
          )
        }

        Button(
          onClick = {
            val entered = pin
            pin = ""
            onUnlockWithPin(entered)
          },
          enabled = !isLockedOut && !uiState.isVerifying && pin.length in 4..6,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("lock_unlock_button"),
        ) {
          if (uiState.isVerifying) {
            CircularProgressIndicator(
              modifier = Modifier.size(18.dp),
              strokeWidth = 2.dp,
              color = MaterialTheme.colorScheme.onPrimary,
            )
          } else {
            Text(text = stringResource(R.string.lock_screen_unlock))
          }
        }

        if (uiState.canUseBiometric) {
          OutlinedButton(
            onClick = launchBiometricPrompt,
            enabled = !uiState.isVerifying,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("lock_biometric_button"),
          ) {
            Icon(
              imageVector = Icons.Outlined.Fingerprint,
              contentDescription = null,
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = stringResource(R.string.lock_screen_use_biometric))
          }
        }

        Spacer(modifier = Modifier.height(4.dp))

        TextButton(
          onClick = {
            onOpenForgotPin()
            showForgotDialog = true
          },
          modifier = Modifier.testTag("lock_forgot_pin_button"),
        ) {
          Text(text = stringResource(R.string.lock_screen_forgot_pin))
        }
      }
    }
  }

  if (showForgotDialog) {
    ForgotPinDialog(
      state = forgotPinState,
      signedInEmail = signedInEmail,
      isOnline = isOnline,
      isSupabaseConfigured = isSupabaseConfigured,
      onVerifyAccountPassword = onVerifyAccountPassword,
      onSaveNewPin = { newPin ->
        showForgotDialog = false
        onResetForgottenPin(newPin)
      },
      onDismiss = {
        showForgotDialog = false
        onDismissForgotPin()
      },
    )
  }
}

private tailrec fun Context.findFragmentActivity(): FragmentActivity? {
  return when (this) {
    is FragmentActivity -> this
    is ContextWrapper -> baseContext.findFragmentActivity()
    else -> null
  }
}
