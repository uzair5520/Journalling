package com.example.ui.components

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import kotlinx.coroutines.delay

class TextFlushRegistry {
  private val flushers = LinkedHashMap<Any, () -> Unit>()

  fun register(key: Any, flusher: () -> Unit) {
    flushers[key] = flusher
  }

  fun unregister(key: Any) {
    flushers.remove(key)
  }

  fun flushAll() {
    flushers.values.toList().forEach { flusher ->
      flusher()
    }
  }
}

val LocalTextFlushRegistry = staticCompositionLocalOf<TextFlushRegistry?> { null }

@Composable
fun DebouncedOutlinedTextField(
  value: String,
  onCommit: (String) -> Unit,
  modifier: Modifier = Modifier,
  resetKey: Any = 0,
  transformInput: (String) -> String = { it },
  debounceMs: Long = 280L,
  label: (@Composable () -> Unit)? = null,
  placeholder: (@Composable () -> Unit)? = null,
  supportingText: (@Composable () -> Unit)? = null,
  isError: Boolean = false,
  singleLine: Boolean = false,
  maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
  minLines: Int = 1,
  keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
  keyboardActions: KeyboardActions = KeyboardActions.Default,
  enabled: Boolean = true,
) {
  val currentCommit by rememberUpdatedState(onCommit)
  val currentTransform by rememberUpdatedState(transformInput)
  val registry = LocalTextFlushRegistry.current

  var localText by remember { mutableStateOf(value) }
  var lastCommitted by remember { mutableStateOf(value) }
  var pendingCommit by remember { mutableStateOf(false) }
  var isFocused by remember { mutableStateOf(false) }
  var seenResetKey by remember { mutableStateOf(resetKey) }

  if (seenResetKey != resetKey) {
    seenResetKey = resetKey
    localText = value
    lastCommitted = value
    pendingCommit = false
  }

  LaunchedEffect(value) {
    if (!isFocused && !pendingCommit && value != localText) {
      localText = value
      lastCommitted = value
    } else if (value == localText) {
      lastCommitted = value
      pendingCommit = false
    }
  }

  LaunchedEffect(localText, pendingCommit) {
    if (pendingCommit) {
      delay(debounceMs)
      if (pendingCommit && localText != lastCommitted) {
        lastCommitted = localText
        pendingCommit = false
        currentCommit(localText)
      } else {
        pendingCommit = false
      }
    }
  }

  val flushNow = remember {
    {
      if (pendingCommit || localText != lastCommitted) {
        lastCommitted = localText
        pendingCommit = false
        currentCommit(localText)
      }
    }
  }

  val fieldKey = remember { Any() }
  DisposableEffect(registry, fieldKey) {
    registry?.register(fieldKey, flushNow)
    onDispose {
      registry?.unregister(fieldKey)
      flushNow()
    }
  }

  OutlinedTextField(
    value = localText,
    onValueChange = { raw ->
      val transformed = currentTransform(raw)
      localText = transformed
      pendingCommit = transformed != lastCommitted
    },
    label = label,
    placeholder = placeholder,
    supportingText = supportingText,
    isError = isError,
    singleLine = singleLine,
    maxLines = maxLines,
    minLines = minLines,
    keyboardOptions = keyboardOptions,
    keyboardActions = keyboardActions,
    enabled = enabled,
    modifier = modifier.onFocusChanged { focusState ->
      val nowFocused = focusState.isFocused
      if (isFocused && !nowFocused) {
        flushNow()
      }
      isFocused = nowFocused
    },
  )
}
