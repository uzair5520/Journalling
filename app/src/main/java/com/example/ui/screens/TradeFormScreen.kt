package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.model.ObservationFieldDef
import com.example.model.ObservationSection
import com.example.model.ObservationValueType
import com.example.model.OrderFlowFieldCatalog
import com.example.model.OrderFlowInputValue
import com.example.model.StarterPack
import com.example.model.TradeCalculator
import com.example.model.TradePhotoCategory
import com.example.model.TradeSessionClassifier
import com.example.model.TradingSession
import com.example.ui.TradeFormState
import com.example.ui.components.AddCustomFieldDialog
import com.example.ui.components.ChartDocumentationSectionContent
import com.example.ui.components.CollapsibleTradeSectionCard
import com.example.ui.components.OrderFlowSectionContent
import com.example.ui.components.RenameCustomFieldDialog
import com.example.ui.components.TradeExecutionSectionContent
import com.example.ui.components.TradeIdentificationSectionContent
import com.example.ui.components.TradePsychologySectionContent
import com.example.ui.components.TradeReviewSectionContent

private enum class ActiveDateTimeTarget {
  NONE,
  ENTRY,
  EXIT,
  PHOTO_TIME,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TradeFormScreen(
  state: TradeFormState,
  customFieldDefs: List<ObservationFieldDef>,
  hiddenFieldDefs: List<ObservationFieldDef>,
  addedStarterPacks: Set<StarterPack>,
  onUpdate: ((TradeFormState) -> TradeFormState) -> Unit,
  onUpdateEntryTime: (Long?) -> Unit,
  onSelectSessionManual: (TradingSession?) -> Unit,
  onSetInKillZoneManual: (Boolean) -> Unit,
  onResetSessionToAuto: () -> Unit,
  onToggleMistake: (String) -> Unit,
  onAddCustomMistake: (String) -> Unit,
  onUpdateOrderFlowText: (String, String) -> Unit,
  onUpdateOrderFlowBool: (String, Boolean?) -> Unit,
  onAddCustomField: (ObservationSection, String, ObservationValueType, List<String>) -> Unit,
  onAddStarterPack: (StarterPack) -> Unit,
  onMoveCustomField: (ObservationSection, String, Boolean) -> Unit,
  onRenameCustomField: (String, String) -> Unit,
  onHideCustomField: (String) -> Unit,
  onRestoreHiddenField: (String) -> Unit,
  onAddTradePhotos: (TradePhotoCategory, List<Uri>) -> Unit,
  onReplaceTradePhoto: (String, Uri) -> Unit,
  onDeleteTradePhoto: (String) -> Unit,
  onUpdateTradePhotoDescription: (String, String) -> Unit,
  onUpdateTradePhotoTakenTime: (String, Long) -> Unit,
  onShowMessage: (Int) -> Unit,
  onExternalAppFlowStarting: () -> Unit,
  onCancelExternalAppFlow: () -> Unit,
  onPersistDraftImmediately: () -> Unit,
  onDiscardDraft: () -> Unit,
  onBackClick: () -> Unit,
  onSaveClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val lifecycleOwner = LocalLifecycleOwner.current
  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_STOP) {
        onPersistDraftImmediately()
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
    }
  }

  val handleBack = {
    onPersistDraftImmediately()
    onBackClick()
  }
  BackHandler(onBack = handleBack)

  var idExpanded by rememberSaveable { mutableStateOf(true) }
  var execExpanded by rememberSaveable { mutableStateOf(true) }
  var psychExpanded by rememberSaveable { mutableStateOf(false) }
  var reviewExpanded by rememberSaveable { mutableStateOf(false) }
  var orderFlowExpanded by rememberSaveable { mutableStateOf(false) }
  var chartDocsExpanded by rememberSaveable { mutableStateOf(false) }

  var addCustomFieldSectionName by rememberSaveable { mutableStateOf<String?>(null) }
  var renamingFieldId by rememberSaveable { mutableStateOf<String?>(null) }

  var showTradeDatePicker by rememberSaveable { mutableStateOf(false) }
  var dateTimeTarget by rememberSaveable { mutableStateOf(ActiveDateTimeTarget.NONE) }
  var editingPhotoId by rememberSaveable { mutableStateOf<String?>(null) }

  LaunchedEffect(state.showInstrumentError) {
    if (state.showInstrumentError) {
      idExpanded = true
    }
  }

  if (!state.isLoaded) {
    Box(
      modifier = modifier.fillMaxSize(),
      contentAlignment = Alignment.Center,
    ) {
      CircularProgressIndicator()
    }
    return
  }

  val metrics = remember(
    state.direction,
    state.entryPriceText,
    state.exitPriceText,
    state.stopLossText,
    state.takeProfitText,
    state.sizeText,
    state.pointValueText,
    state.feesText,
    state.accountSizeText,
    state.entryTimeMillis,
    state.exitTimeMillis,
    state.pnlIsManual,
    state.manualGrossPnlText,
  ) {
    state.computeMetrics()
  }

  val idSummary = buildList {
    if (state.instrument.isNotBlank()) add(state.instrument.trim())
    add(stringResource(state.direction.labelRes))
    add(stringResource(state.status.labelRes))
  }.joinToString(" · ")

  val execSummary = "${stringResource(R.string.trade_metric_net_pnl)}: " +
    TradeCalculator.formatAmount(metrics.netPnl, signed = true) +
    " · " +
    TradeCalculator.formatR(metrics.realisedR, signed = true)

  val checkedCount = listOf(
    state.planConfirmed,
    state.marketPrepDone,
    state.setupValid,
    state.sizingDiscipline,
    state.slAdherence,
    state.ruleViolation,
    state.fomo,
    state.revengeTrading,
    state.overtrading,
  ).count { it }
  val psychSummary = if (checkedCount > 0 || state.confidence != null || state.patience != null) {
    stringResource(
      R.string.trade_section_psych_summary,
      state.confidence?.let { "$it/10" } ?: TradeCalculator.MISSING_DISPLAY,
      state.patience?.let { "$it/10" } ?: TradeCalculator.MISSING_DISPLAY,
      checkedCount,
    )
  } else {
    null
  }

  val reviewSummary = if (state.mistakes.isNotEmpty()) {
    state.mistakes.joinToString(", ")
  } else {
    null
  }

  val orderFlowFilledCount = remember(state.orderFlowValues, customFieldDefs) {
    val builtInCount = OrderFlowFieldCatalog.builtInFields.count { field ->
      !(state.orderFlowValues[field.key] ?: OrderFlowInputValue()).isEmptyFor(field.valueType)
    }
    val customCount = customFieldDefs.count { def ->
      !(state.orderFlowValues[def.key] ?: OrderFlowInputValue()).isEmptyFor(def.valueType)
    }
    builtInCount + customCount
  }
  val orderFlowSummary = if (orderFlowFilledCount > 0) {
    pluralStringResource(R.plurals.order_flow_filled_count, orderFlowFilledCount, orderFlowFilledCount)
  } else {
    null
  }

  val chartDocsSummary = if (state.photos.isNotEmpty()) {
    pluralStringResource(R.plurals.trade_photos_summary_count, state.photos.size, state.photos.size)
  } else {
    null
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .imePadding()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 20.dp, vertical = 16.dp)
      .testTag("trade_form_screen"),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 600.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          IconButton(
            onClick = handleBack,
            modifier = Modifier.testTag("trade_form_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
              contentDescription = stringResource(R.string.action_back),
            )
          }
          Column {
            Text(
              text = stringResource(
                if (state.editingTradeId != null) {
                  R.string.trade_form_edit_title
                } else {
                  R.string.trade_form_new_title
                },
              ),
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onBackground,
            )
            if (state.isDraftSaved) {
              Text(
                text = stringResource(R.string.trade_draft_saved_indicator),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        Button(
          onClick = onSaveClick,
          enabled = !state.isSaving,
          modifier = Modifier.testTag("save_trade_button"),
        ) {
          if (state.isSaving) {
            CircularProgressIndicator(
              modifier = Modifier.size(16.dp),
              strokeWidth = 2.dp,
              color = MaterialTheme.colorScheme.onPrimary,
            )
          } else {
            Icon(
              imageVector = Icons.Outlined.Check,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = stringResource(R.string.new_entry_save))
          }
        }
      }

      if (state.restoredFromDraft) {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          color = MaterialTheme.colorScheme.secondaryContainer,
          shape = MaterialTheme.shapes.small,
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = stringResource(R.string.trade_draft_restored_notice),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.weight(1f),
            )
            TextButton(
              onClick = onDiscardDraft,
              modifier = Modifier.testTag("trade_form_discard_draft_button"),
            ) {
              Text(
                text = stringResource(
                  if (state.editingTradeId != null) {
                    R.string.trade_action_reset_saved
                  } else {
                    R.string.trade_action_clear_draft
                  },
                ),
              )
            }
          }
        }
      }

      CollapsibleTradeSectionCard(
        stepNumber = 1,
        title = stringResource(R.string.trade_section_identification),
        summary = idSummary,
        expanded = idExpanded,
        onToggleExpanded = { idExpanded = !idExpanded },
        headerTestTag = "trade_section_1_header",
      ) {
        TradeIdentificationSectionContent(
          state = state,
          onOpenTradeDatePicker = { showTradeDatePicker = true },
          onUpdate = onUpdate,
          onSelectSessionManual = onSelectSessionManual,
          onSetInKillZoneManual = onSetInKillZoneManual,
          onResetSessionToAuto = onResetSessionToAuto,
        )
      }

      CollapsibleTradeSectionCard(
        stepNumber = 2,
        title = stringResource(R.string.trade_section_execution),
        summary = execSummary,
        expanded = execExpanded,
        onToggleExpanded = { execExpanded = !execExpanded },
        headerTestTag = "trade_section_2_header",
      ) {
        TradeExecutionSectionContent(
          state = state,
          metrics = metrics,
          onUpdate = onUpdate,
          onPickEntryTime = { dateTimeTarget = ActiveDateTimeTarget.ENTRY },
          onClearEntryTime = { onUpdateEntryTime(null) },
          onPickExitTime = { dateTimeTarget = ActiveDateTimeTarget.EXIT },
          onClearExitTime = { onUpdate { it.copy(exitTimeMillis = null) } },
        )
      }

      CollapsibleTradeSectionCard(
        stepNumber = 3,
        title = stringResource(R.string.trade_section_psychology),
        summary = psychSummary,
        expanded = psychExpanded,
        onToggleExpanded = { psychExpanded = !psychExpanded },
        headerTestTag = "trade_section_3_header",
      ) {
        TradePsychologySectionContent(
          state = state,
          onUpdate = onUpdate,
        )
      }

      CollapsibleTradeSectionCard(
        stepNumber = 4,
        title = stringResource(R.string.trade_section_review),
        summary = reviewSummary,
        expanded = reviewExpanded,
        onToggleExpanded = { reviewExpanded = !reviewExpanded },
        headerTestTag = "trade_section_4_header",
      ) {
        TradeReviewSectionContent(
          state = state,
          onToggleMistake = onToggleMistake,
          onAddCustomMistake = onAddCustomMistake,
          onUpdate = onUpdate,
        )
      }

      CollapsibleTradeSectionCard(
        stepNumber = 5,
        title = stringResource(R.string.trade_section_order_flow),
        summary = orderFlowSummary,
        expanded = orderFlowExpanded,
        onToggleExpanded = { orderFlowExpanded = !orderFlowExpanded },
        headerTestTag = "trade_section_5_header",
      ) {
        OrderFlowSectionContent(
          valuesByKey = state.orderFlowValues,
          customFieldDefs = customFieldDefs,
          onFieldTextChange = onUpdateOrderFlowText,
          onFieldBoolChange = onUpdateOrderFlowBool,
          onOpenAddFieldDialog = { section -> addCustomFieldSectionName = section.name },
          onMoveCustomField = onMoveCustomField,
          onRenameCustomField = { def -> renamingFieldId = def.id },
          onHideCustomField = onHideCustomField,
        )
      }

      CollapsibleTradeSectionCard(
        stepNumber = 6,
        title = stringResource(R.string.trade_section_chart_documentation),
        summary = chartDocsSummary,
        expanded = chartDocsExpanded,
        onToggleExpanded = { chartDocsExpanded = !chartDocsExpanded },
        headerTestTag = "trade_section_6_header",
      ) {
        ChartDocumentationSectionContent(
          photos = state.photos,
          isProcessingPhoto = state.isProcessingPhoto,
          onAddPhotos = onAddTradePhotos,
          onReplacePhoto = onReplaceTradePhoto,
          onDeletePhoto = onDeleteTradePhoto,
          onUpdateDescription = onUpdateTradePhotoDescription,
          onPickPhotoTime = { photo ->
            editingPhotoId = photo.id
            dateTimeTarget = ActiveDateTimeTarget.PHOTO_TIME
          },
          onShowMessage = onShowMessage,
          onExternalAppFlowStarting = onExternalAppFlowStarting,
          onCancelExternalAppFlow = onCancelExternalAppFlow,
        )
      }

      Spacer(modifier = Modifier.height(20.dp))
    }
  }

  if (showTradeDatePicker) {
    val pickerState = rememberDatePickerState(
      initialSelectedDateMillis = TradeSessionClassifier.karachiMillisToUtcPickerMillis(
        state.tradeDateMillis,
      ),
    )
    DatePickerDialog(
      onDismissRequest = { showTradeDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            showTradeDatePicker = false
            pickerState.selectedDateMillis?.let { utcMillis ->
              val karachiStart = TradeSessionClassifier.utcPickerMillisToKarachiStartOfDay(utcMillis)
              onUpdate { it.copy(tradeDateMillis = karachiStart) }
            }
          },
        ) {
          Text(text = stringResource(R.string.entries_custom_date_apply))
        }
      },
      dismissButton = {
        TextButton(onClick = { showTradeDatePicker = false }) {
          Text(text = stringResource(R.string.action_cancel))
        }
      },
    ) {
      DatePicker(state = pickerState)
    }
  }

  if (dateTimeTarget != ActiveDateTimeTarget.NONE) {
    when (dateTimeTarget) {
      ActiveDateTimeTarget.ENTRY -> {
        val initialMillis = state.entryTimeMillis ?: defaultTimestampOnTradeDate(state.tradeDateMillis)
        KarachiDateTimePickerDialog(
          title = stringResource(R.string.trade_pick_entry_time_title),
          initialMillis = initialMillis,
          onDismiss = { dateTimeTarget = ActiveDateTimeTarget.NONE },
          onConfirm = { chosenMillis ->
            dateTimeTarget = ActiveDateTimeTarget.NONE
            onUpdateEntryTime(chosenMillis)
          },
        )
      }
      ActiveDateTimeTarget.EXIT -> {
        val initialMillis = state.exitTimeMillis
          ?: state.entryTimeMillis
          ?: defaultTimestampOnTradeDate(state.tradeDateMillis)
        KarachiDateTimePickerDialog(
          title = stringResource(R.string.trade_pick_exit_time_title),
          initialMillis = initialMillis,
          onDismiss = { dateTimeTarget = ActiveDateTimeTarget.NONE },
          onConfirm = { chosenMillis ->
            dateTimeTarget = ActiveDateTimeTarget.NONE
            onUpdate { it.copy(exitTimeMillis = chosenMillis) }
          },
        )
      }
      ActiveDateTimeTarget.PHOTO_TIME -> {
        val targetPhoto = editingPhotoId?.let { id -> state.photos.firstOrNull { it.id == id } }
        if (targetPhoto == null) {
          dateTimeTarget = ActiveDateTimeTarget.NONE
          editingPhotoId = null
        } else {
          KarachiDateTimePickerDialog(
            title = stringResource(R.string.trade_pick_photo_time_title),
            initialMillis = targetPhoto.takenTimeMillis,
            onDismiss = {
              dateTimeTarget = ActiveDateTimeTarget.NONE
              editingPhotoId = null
            },
            onConfirm = { chosenMillis ->
              dateTimeTarget = ActiveDateTimeTarget.NONE
              editingPhotoId = null
              onUpdateTradePhotoTakenTime(targetPhoto.id, chosenMillis)
            },
          )
        }
      }
      ActiveDateTimeTarget.NONE -> Unit
    }
  }

  val addFieldSection = addCustomFieldSectionName?.let { ObservationSection.fromWire(it) }
  if (addFieldSection != null) {
    AddCustomFieldDialog(
      section = addFieldSection,
      hiddenFieldsInSection = hiddenFieldDefs.filter { it.section == addFieldSection },
      hasCoinGlassPack = StarterPack.COINGLASS in addedStarterPacks,
      hasBookmapPack = StarterPack.BOOKMAP in addedStarterPacks,
      onDismiss = { addCustomFieldSectionName = null },
      onCreateField = { label, valueType, choices ->
        onAddCustomField(addFieldSection, label, valueType, choices)
      },
      onAddStarterPack = onAddStarterPack,
      onRestoreHiddenField = onRestoreHiddenField,
    )
  }

  val renamingFieldDef = renamingFieldId?.let { targetId ->
    customFieldDefs.firstOrNull { it.id == targetId }
  }
  if (renamingFieldDef != null) {
    RenameCustomFieldDialog(
      fieldDef = renamingFieldDef,
      onDismiss = { renamingFieldId = null },
      onConfirmRename = { newLabel -> onRenameCustomField(renamingFieldDef.id, newLabel) },
    )
  }
}

private fun defaultTimestampOnTradeDate(tradeDateMillis: Long): Long {
  val dateParts = TradeSessionClassifier.toKarachiParts(tradeDateMillis)
  val nowParts = TradeSessionClassifier.toKarachiParts(System.currentTimeMillis())
  return TradeSessionClassifier.fromKarachiParts(
    year = dateParts.year,
    month = dateParts.month,
    dayOfMonth = dateParts.dayOfMonth,
    hour = nowParts.hour,
    minute = nowParts.minute,
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun KarachiDateTimePickerDialog(
  title: String,
  initialMillis: Long,
  onDismiss: () -> Unit,
  onConfirm: (Long) -> Unit,
) {
  val initialParts = remember(initialMillis) {
    TradeSessionClassifier.toKarachiParts(initialMillis)
  }
  var utcDateMillis by rememberSaveable(initialMillis) {
    mutableLongStateOf(TradeSessionClassifier.karachiMillisToUtcPickerMillis(initialMillis))
  }
  var hour by rememberSaveable(initialMillis) { mutableIntStateOf(initialParts.hour) }
  var minute by rememberSaveable(initialMillis) { mutableIntStateOf(initialParts.minute) }
  var pickingDate by rememberSaveable { mutableStateOf(false) }
  var pickingTime by rememberSaveable { mutableStateOf(false) }

  val previewMillis = TradeSessionClassifier.utcPickerDateWithKarachiTime(utcDateMillis, hour, minute)

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(text = title) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
          text = stringResource(R.string.trade_karachi_zone_note),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = stringResource(R.string.trade_picker_date_label),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = TradeSessionClassifier.formatKarachiDate(previewMillis),
              style = MaterialTheme.typography.bodyLarge,
            )
          }
          OutlinedButton(onClick = { pickingDate = true }) {
            Text(text = stringResource(R.string.entries_custom_date_pick))
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = stringResource(R.string.trade_picker_time_label),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = TradeSessionClassifier.formatMinuteOfDay((hour * 60) + minute) + " PKT",
              style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
            )
          }
          OutlinedButton(onClick = { pickingTime = true }) {
            Text(text = stringResource(R.string.settings_reminder_change_time))
          }
        }

        TextButton(
          onClick = {
            val now = System.currentTimeMillis()
            val nowParts = TradeSessionClassifier.toKarachiParts(now)
            utcDateMillis = TradeSessionClassifier.karachiMillisToUtcPickerMillis(now)
            hour = nowParts.hour
            minute = nowParts.minute
          },
        ) {
          Icon(
            imageVector = Icons.Outlined.Schedule,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(text = stringResource(R.string.trade_picker_use_now))
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(previewMillis) },
        modifier = Modifier.testTag("trade_datetime_apply_button"),
      ) {
        Text(text = stringResource(R.string.entries_custom_date_apply))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(text = stringResource(R.string.action_cancel))
      }
    },
  )

  if (pickingDate) {
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = utcDateMillis)
    DatePickerDialog(
      onDismissRequest = { pickingDate = false },
      confirmButton = {
        TextButton(
          onClick = {
            pickingDate = false
            datePickerState.selectedDateMillis?.let { utcDateMillis = it }
          },
        ) {
          Text(text = stringResource(R.string.entries_custom_date_apply))
        }
      },
      dismissButton = {
        TextButton(onClick = { pickingDate = false }) {
          Text(text = stringResource(R.string.action_cancel))
        }
      },
    ) {
      DatePicker(state = datePickerState)
    }
  }

  if (pickingTime) {
    val timePickerState = rememberTimePickerState(
      initialHour = hour,
      initialMinute = minute,
      is24Hour = true,
    )
    var useKeyboardInput by rememberSaveable { mutableStateOf(false) }

    AlertDialog(
      onDismissRequest = { pickingTime = false },
      title = {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = stringResource(R.string.trade_picker_time_dialog_title),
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
            pickingTime = false
            hour = timePickerState.hour
            minute = timePickerState.minute
          },
        ) {
          Text(text = stringResource(R.string.entries_custom_date_apply))
        }
      },
      dismissButton = {
        TextButton(onClick = { pickingTime = false }) {
          Text(text = stringResource(R.string.action_cancel))
        }
      },
    )
  }
}
