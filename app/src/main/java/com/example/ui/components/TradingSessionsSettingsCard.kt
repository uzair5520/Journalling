package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.SessionRule
import com.example.model.SessionWindow
import com.example.model.TradeSessionClassifier
import com.example.model.TradingSession
import com.example.model.TradingSessionsConfig

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TradingSessionsSettingsCard(
  config: TradingSessionsConfig,
  onUpdateRule: (SessionRule) -> Unit,
  onResetDefaults: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var editingSession by rememberSaveable { mutableStateOf<TradingSession?>(null) }
  var editingKillZone by rememberSaveable { mutableStateOf(false) }
  var editingStart by rememberSaveable { mutableStateOf(true) }

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Text(
      text = stringResource(R.string.settings_section_trading_sessions),
      style = MaterialTheme.typography.labelLarge,
      color = MaterialTheme.colorScheme.primary,
    )

    Card(
      modifier = Modifier
        .fillMaxWidth()
        .testTag("trading_sessions_settings_card"),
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
            imageVector = Icons.Outlined.Public,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
          )
          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = stringResource(R.string.settings_trading_sessions_title),
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = stringResource(R.string.settings_trading_sessions_description),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        config.rules.forEachIndexed { index, rule ->
          if (index > 0) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          }
          SessionRuleEditorBlock(
            rule = rule,
            onPickTime = { isKillZone, isStart ->
              editingSession = rule.session
              editingKillZone = isKillZone
              editingStart = isStart
            },
          )
        }

        OutlinedButton(
          onClick = onResetDefaults,
          enabled = config != TradingSessionsConfig.DEFAULT,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("reset_trading_sessions_button"),
        ) {
          Icon(
            imageVector = Icons.Outlined.RestartAlt,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(text = stringResource(R.string.settings_trading_sessions_reset))
        }
      }
    }
  }

  val targetSession = editingSession
  if (targetSession != null) {
    val currentRule = config.ruleFor(targetSession)
    val currentWindow = if (editingKillZone) currentRule.killZoneWindow else currentRule.sessionWindow
    val currentMinute = if (editingStart) currentWindow.startMinute else currentWindow.endMinute
    val timePickerState = rememberTimePickerState(
      initialHour = currentMinute / 60,
      initialMinute = currentMinute % 60,
      is24Hour = true,
    )
    var useKeyboardInput by rememberSaveable { mutableStateOf(false) }

    val sessionName = stringResource(targetSession.labelRes)
    val kindLabel = stringResource(
      if (editingKillZone) R.string.settings_session_kill_zone_label else R.string.settings_session_window_label,
    )
    val edgeLabel = stringResource(
      if (editingStart) R.string.settings_session_start_label else R.string.settings_session_end_label,
    )

    AlertDialog(
      onDismissRequest = { editingSession = null },
      title = {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "$sessionName $kindLabel · $edgeLabel",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f),
          )
          IconButton(onClick = { useKeyboardInput = !useKeyboardInput }) {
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
            val newMinute = (timePickerState.hour * 60) + timePickerState.minute
            val updatedWindow = if (editingStart) {
              SessionWindow(startMinute = newMinute, endMinute = currentWindow.endMinute)
            } else {
              SessionWindow(startMinute = currentWindow.startMinute, endMinute = newMinute)
            }
            val updatedRule = if (editingKillZone) {
              currentRule.copy(killZoneWindow = updatedWindow)
            } else {
              currentRule.copy(sessionWindow = updatedWindow)
            }
            editingSession = null
            onUpdateRule(updatedRule)
          },
        ) {
          Text(text = stringResource(R.string.settings_reminder_time_save))
        }
      },
      dismissButton = {
        TextButton(onClick = { editingSession = null }) {
          Text(text = stringResource(R.string.action_cancel))
        }
      },
    )
  }
}

@Composable
private fun SessionRuleEditorBlock(
  rule: SessionRule,
  onPickTime: (isKillZone: Boolean, isStart: Boolean) -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Text(
      text = stringResource(rule.session.labelRes),
      style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
      color = MaterialTheme.colorScheme.onSurface,
    )

    SessionWindowRow(
      label = stringResource(R.string.settings_session_window_label),
      window = rule.sessionWindow,
      onStartClick = { onPickTime(false, true) },
      onEndClick = { onPickTime(false, false) },
    )

    SessionWindowRow(
      label = stringResource(R.string.settings_session_kill_zone_label),
      window = rule.killZoneWindow,
      onStartClick = { onPickTime(true, true) },
      onEndClick = { onPickTime(true, false) },
    )
  }
}

@Composable
private fun SessionWindowRow(
  label: String,
  window: SessionWindow,
  onStartClick: () -> Unit,
  onEndClick: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = label,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      if (window.crossesMidnight) {
        Text(
          text = stringResource(R.string.settings_session_next_day_note),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.primary,
        )
      }
    }

    OutlinedButton(
      onClick = onStartClick,
      contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
      modifier = Modifier.defaultMinSize(minHeight = 48.dp),
    ) {
      Text(
        text = TradeSessionClassifier.formatMinuteOfDay(window.startMinute),
        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
      )
    }

    Text(
      text = "–",
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    OutlinedButton(
      onClick = onEndClick,
      contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
      modifier = Modifier.defaultMinSize(minHeight = 48.dp),
    ) {
      Text(
        text = TradeSessionClassifier.formatMinuteOfDay(window.endMinute),
        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
      )
    }
  }
}
