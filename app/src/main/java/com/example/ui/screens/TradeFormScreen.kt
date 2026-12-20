package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.ObservationFieldDef
import com.example.model.ObservationSection
import com.example.model.StarterPack
import com.example.model.TradeCalculator
import com.example.model.TradeSessionClassifier
import com.example.ui.TradeViewModel
import com.example.ui.components.AddCustomFieldDialog
import com.example.ui.components.ChartDocumentationSectionContent
import com.example.ui.components.CollapsibleTradeSectionCard
import com.example.ui.components.LocalTextFlushRegistry
import com.example.ui.components.OrderFlowSectionContent
import com.example.ui.components.RenameCustomFieldDialog
import com.example.ui.components.TextFlushRegistry
import com.example.ui.components.TradeExecutionSectionContent
import com.example.ui.components.TradeIdentificationSectionContent
import com.example.ui.components.TradePsychologySectionContent
import com.example.ui.components.TradeResultReviewSectionContent
import com.example.ui.components.TradeResultStrip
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
  tradeViewModel: TradeViewModel,
  customFieldDefs: List<ObservationFieldDef>,
  hiddenFieldDefs: List<ObservationFieldDef>,
  addedStarterPacks: Set<StarterPack>,
  onShowMessage: (Int) -> Unit,
  onExternalAppFlowStarting: () -> Unit,
  onCancelExternalAppFlow: () -> Unit,
  onBackClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val flushRegistry = remember { TextFlushRegistry() }
  val headerState by tradeViewModel.formHeaderState.collectAsStateWithLifecycle()
  val formGeneration by tradeViewModel.formGeneration.collectAsStateWithLifecycle()

  val lifecycleOwner = LocalLifecycleOwner.current
  DisposableEffect(lifecycleOwner, flushRegistry) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_STOP) {
        flushRegistry.flushAll()
        tradeViewModel.persistDraftImmediately()
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
    }
  }

  val handleBack = {
    flushRegistry.flushAll()
    tradeViewModel.persistDraftImmediately()
    onBackClick()
  }
  BackHandler(onBack = handleBack)

  var idExpanded by rememberSaveable { mutableStateOf(true) }
  var execExpanded by rememberSaveable { mutableStateOf(true) }
  var psychExpanded by rememberSaveable { mutableStateOf(false) }
  var reviewExpanded by rememberSaveable { mutableStateOf(false) }
  var orderFlowExpanded by rememberSaveable { mutableStateOf(false) }
  var chartDocsExpanded by rememberSaveable { mutableStateOf(false) }
  var resultReviewExpanded by rememberSaveable { mutableStateOf(false) }

  var addCustomFieldSectionName by rememberSaveable { mutableStateOf<String?>(null) }
  var renamingFieldId by rememberSaveable { mutableStateOf<String?>(null) }

  var showTradeDatePicker by rememberSaveable { mutableStateOf(false) }
  var tradeDatePickerInitialMillis by rememberSaveable { mutableLongStateOf(0L) }
  var dateTimeTarget by rememberSaveable { mutableStateOf(ActiveDateTimeTarget.NONE) }
  var dateTimePickerInitialMillis by rememberSaveable { mutableLongStateOf(0L) }
  var editingPhotoId by rememberSaveable { mutableStateOf<String?>(null) }

  LaunchedEffect(headerState.showInstrumentError) {
    if (headerState.showInstrumentError) {
      idExpanded = true
    }
  }

  if (!headerState.isLoaded) {
    Box(
      modifier = modifier.fillMaxSize(),
      contentAlignment = Alignment.Center,
    ) {
      CircularProgressIndicator()
    }
    return
  }

  CompositionLocalProvider(LocalTextFlushRegistry provides flushRegistry) {
    LazyColumn(
      modifier = modifier
        .fillMaxSize()
        .imePadding()
        .testTag("trade_form_screen"),
      contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      item(key = "header", contentType = "trade_header") {
        Box(modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp)) {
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
                    if (headerState.editingTradeId != null) {
                      R.string.trade_form_edit_title
                    } else {
                      R.string.trade_form_new_title
                    },
                  ),
                  style = MaterialTheme.typography.titleLarge,
                  color = MaterialTheme.colorScheme.onBackground,
                )
                if (headerState.isDraftSaved) {
                  Text(
                    text = stringResource(R.string.trade_draft_saved_indicator),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }

            Button(
              onClick = {
                flushRegistry.flushAll()
                tradeViewModel.saveTrade(onSaved = onBackClick)
              },
              enabled = !headerState.isSaving,
              modifier = Modifier.testTag("save_trade_button"),
            ) {
              if (headerState.isSaving) {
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
        }
      }

      if (headerState.restoredFromDraft) {
        item(key = "draft_banner", contentType = "trade_draft_banner") {
          Box(modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp)) {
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
                  onClick = { tradeViewModel.discardActiveDraft() },
                  modifier = Modifier.testTag("trade_form_discard_draft_button"),
                ) {
                  Text(
                    text = stringResource(
                      if (headerState.editingTradeId != null) {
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
        }
      }

      item(key = "result_strip", contentType = "trade_result_strip") {
        val stripState by tradeViewModel.resultStripState.collectAsStateWithLifecycle()
        Box(modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp)) {
          TradeResultStrip(state = stripState)
        }
      }

      item(key = "section_1", contentType = "trade_section_1") {
        val idState by tradeViewModel.idSectionState.collectAsStateWithLifecycle()
        val idSummary = buildList {
          if (idState.instrument.isNotBlank()) add(idState.instrument.trim())
          add(stringResource(idState.direction.labelRes))
          add(stringResource(idState.status.labelRes))
        }.joinToString(" · ")

        Box(modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp)) {
          CollapsibleTradeSectionCard(
            stepNumber = 1,
            title = stringResource(R.string.trade_section_identification),
            summary = idSummary,
            expanded = idExpanded,
            onToggleExpanded = { idExpanded = !idExpanded },
            headerTestTag = "trade_section_1_header",
          ) {
            TradeIdentificationSectionContent(
              state = idState,
              formResetKey = formGeneration,
              onOpenTradeDatePicker = {
                flushRegistry.flushAll()
                tradeDatePickerInitialMillis = idState.tradeDateMillis
                showTradeDatePicker = true
              },
              onUpdate = tradeViewModel::updateForm,
              onSelectSessionManual = tradeViewModel::selectSessionManual,
              onSetInKillZoneManual = tradeViewModel::setInKillZoneManual,
              onResetSessionToAuto = tradeViewModel::resetSessionToAuto,
            )
          }
        }
      }

      item(key = "section_2", contentType = "trade_section_2") {
        val execState by tradeViewModel.execSectionState.collectAsStateWithLifecycle()
        val metrics by tradeViewModel.computedMetrics.collectAsStateWithLifecycle()
        val execSummary = "${stringResource(R.string.trade_metric_net_pnl)}: " +
          TradeCalculator.formatAmount(metrics.netPnl, signed = true) +
          " · " +
          TradeCalculator.formatR(metrics.realisedR, signed = true)

        Box(modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp)) {
          CollapsibleTradeSectionCard(
            stepNumber = 2,
            title = stringResource(R.string.trade_section_execution),
            summary = execSummary,
            expanded = execExpanded,
            onToggleExpanded = { execExpanded = !execExpanded },
            headerTestTag = "trade_section_2_header",
          ) {
            TradeExecutionSectionContent(
              state = execState,
              metrics = metrics,
              formResetKey = formGeneration,
              onUpdate = tradeViewModel::updateForm,
              onPickEntryTime = {
                flushRegistry.flushAll()
                dateTimePickerInitialMillis = execState.entryTimeMillis
                  ?: defaultTimestampOnTradeDate(execState.tradeDateMillis)
                dateTimeTarget = ActiveDateTimeTarget.ENTRY
              },
              onClearEntryTime = { tradeViewModel.updateEntryTime(null) },
              onPickExitTime = {
                flushRegistry.flushAll()
                dateTimePickerInitialMillis = execState.exitTimeMillis
                  ?: execState.entryTimeMillis
                  ?: defaultTimestampOnTradeDate(execState.tradeDateMillis)
                dateTimeTarget = ActiveDateTimeTarget.EXIT
              },
              onClearExitTime = { tradeViewModel.updateExitTime(null) },
            )
          }
        }
      }

      item(key = "section_3", contentType = "trade_section_3") {
        val psychState by tradeViewModel.psychSectionState.collectAsStateWithLifecycle()
        val checklistSummary = psychState.checklistSummary
        val hasAnyPsych = checklistSummary.keptCount > 0 ||
          checklistSummary.violationCount > 0 ||
          psychState.confidence != null ||
          psychState.patience != null ||
          psychState.focus != null ||
          psychState.stress != null ||
          psychState.energy != null
        val psychSummary = if (hasAnyPsych) {
          stringResource(
            R.string.trade_checklist_counter,
            checklistSummary.keptCount,
            checklistSummary.totalPositiveCount,
            checklistSummary.violationCount,
          )
        } else {
          null
        }

        Box(modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp)) {
          CollapsibleTradeSectionCard(
            stepNumber = 3,
            title = stringResource(R.string.trade_section_psychology),
            summary = psychSummary,
            expanded = psychExpanded,
            onToggleExpanded = { psychExpanded = !psychExpanded },
            headerTestTag = "trade_section_3_header",
          ) {
            TradePsychologySectionContent(
              state = psychState,
              formResetKey = formGeneration,
              onToggleEmotion = tradeViewModel::toggleEmotion,
              onAddCustomEmotion = tradeViewModel::addCustomEmotion,
              onUpdate = tradeViewModel::updateForm,
            )
          }
        }
      }

      item(key = "section_4", contentType = "trade_section_4") {
        val reviewState by tradeViewModel.reviewSectionState.collectAsStateWithLifecycle()
        val reviewSummary = if (reviewState.mistakes.isNotEmpty()) {
          reviewState.mistakes.joinToString(", ")
        } else {
          null
        }

        Box(modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp)) {
          CollapsibleTradeSectionCard(
            stepNumber = 4,
            title = stringResource(R.string.trade_section_review),
            summary = reviewSummary,
            expanded = reviewExpanded,
            onToggleExpanded = { reviewExpanded = !reviewExpanded },
            headerTestTag = "trade_section_4_header",
          ) {
            TradeReviewSectionContent(
              state = reviewState,
              formResetKey = formGeneration,
              onToggleMistake = tradeViewModel::toggleMistake,
              onAddCustomMistake = tradeViewModel::addCustomMistake,
              onUpdate = tradeViewModel::updateForm,
            )
          }
        }
      }

      item(key = "section_5", contentType = "trade_section_5") {
        val orderFlowFilledCount by tradeViewModel.orderFlowFilledCountState.collectAsStateWithLifecycle()
        val orderFlowSummary = if (orderFlowFilledCount > 0) {
          pluralStringResource(R.plurals.order_flow_filled_count, orderFlowFilledCount, orderFlowFilledCount)
        } else {
          null
        }

        Box(modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp)) {
          CollapsibleTradeSectionCard(
            stepNumber = 5,
            title = stringResource(R.string.trade_section_order_flow),
            summary = orderFlowSummary,
            expanded = orderFlowExpanded,
            onToggleExpanded = { orderFlowExpanded = !orderFlowExpanded },
            headerTestTag = "trade_section_5_header",
          ) {
            val orderFlowState by tradeViewModel.orderFlowSectionState.collectAsStateWithLifecycle()
            val cvdSeries by tradeViewModel.cvdSeriesState.collectAsStateWithLifecycle()
            val ladderPrices by tradeViewModel.ladderPricesState.collectAsStateWithLifecycle()
            val liquiditySummary by tradeViewModel.liquiditySummaryState.collectAsStateWithLifecycle()

            OrderFlowSectionContent(
              valuesByKey = orderFlowState.orderFlowValues,
              customFieldDefs = customFieldDefs,
              flowItems = orderFlowState.flowItems,
              cvdSeries = cvdSeries,
              liquiditySummary = liquiditySummary,
              entryPrice = ladderPrices.entryPrice,
              stopLoss = ladderPrices.stopLoss,
              takeProfit = ladderPrices.takeProfit,
              tradeDateMillis = orderFlowState.tradeDateMillis,
              entryTimeMillis = orderFlowState.entryTimeMillis,
              exitTimeMillis = orderFlowState.exitTimeMillis,
              tradePhotos = orderFlowState.tradePhotos,
              bookmapDomPhotos = orderFlowState.bookmapDomPhotos,
              isCvdEntryOverridden = orderFlowState.isCvdEntryOverridden,
              isCvdExitOverridden = orderFlowState.isCvdExitOverridden,
              isCvdDirectionOverridden = orderFlowState.isCvdDirectionOverridden,
              isReadingFootprintChart = orderFlowState.isReadingFootprintChart,
              footprintAutofillError = orderFlowState.footprintAutofillError,
              aiDraftOrderFlowKeys = orderFlowState.aiDraftOrderFlowKeys,
              aiAutofillWarnings = orderFlowState.aiAutofillWarnings,
              aiAutofillCvdShown = orderFlowState.aiAutofillCvdShown,
              pendingTimestampConflicts = orderFlowState.pendingTimestampConflicts,
              isReadingLiquidityChart = orderFlowState.isReadingLiquidityChart,
              liquidityAutofillError = orderFlowState.liquidityAutofillError,
              liquiditySnapshotDrafts = orderFlowState.liquiditySnapshotDrafts,
              liquidityAutofillWarnings = orderFlowState.liquidityAutofillWarnings,
              liquidityReferenceLastPrice = orderFlowState.liquidityReferenceLastPrice,
              tradeInstrument = orderFlowState.tradeInstrument,
              includedMismatchedLevelIds = orderFlowState.includedMismatchedLevelIds,
              formResetKey = formGeneration,
              onFieldTextChange = tradeViewModel::updateOrderFlowText,
              onFieldBoolChange = tradeViewModel::updateOrderFlowBool,
              onOpenAddFieldDialog = { section -> addCustomFieldSectionName = section.name },
              onMoveCustomField = tradeViewModel::moveCustomField,
              onRenameCustomField = { def -> renamingFieldId = def.id },
              onHideCustomField = tradeViewModel::hideCustomField,
              onSaveFootprintCandle = tradeViewModel::saveFootprintCandle,
              onDeleteFootprintCandle = tradeViewModel::deleteFootprintCandle,
              onCandleLimitReached = { onShowMessage(R.string.of_fp_candle_limit_reached) },
              onRetryFootprintAutofill = tradeViewModel::retryFootprintAutofill,
              onAcceptAllAiDrafts = tradeViewModel::acceptAllAiDrafts,
              onAcceptSelectedAiDrafts = tradeViewModel::acceptSelectedAiDrafts,
              onDiscardAiDrafts = tradeViewModel::discardAiDrafts,
              onResolveTimestampConflictReplace = tradeViewModel::resolveTimestampConflictReplace,
              onResolveTimestampConflictKeepBoth = tradeViewModel::resolveTimestampConflictKeepBoth,
              onResolveTimestampConflictSkip = tradeViewModel::resolveTimestampConflictSkip,
              onResetCvdEntryAuto = tradeViewModel::resetCvdEntryToAuto,
              onResetCvdExitAuto = tradeViewModel::resetCvdExitToAuto,
              onResetCvdDirectionAuto = tradeViewModel::resetCvdDirectionToAuto,
              onSaveCvdPoint = tradeViewModel::saveCvdPoint,
              onDeleteCvdPoint = tradeViewModel::deleteCvdPoint,
              onSaveLiquidityLevel = tradeViewModel::saveLiquidityLevel,
              onDeleteLiquidityLevel = tradeViewModel::deleteLiquidityLevel,
              onToggleIncludeMismatchedLevel = tradeViewModel::toggleIncludeMismatchedLevel,
              onLiquidityLimitReached = { onShowMessage(R.string.of_liq_limit_reached) },
              onRetryLiquidityAutofill = tradeViewModel::retryLiquidityAutofill,
              onAcceptAllLiquidityAiDrafts = tradeViewModel::acceptAllLiquidityAiDrafts,
              onAcceptSelectedLiquidityAiDrafts = tradeViewModel::acceptSelectedLiquidityAiDrafts,
              onDiscardLiquidityAiDrafts = tradeViewModel::discardLiquidityAiDrafts,
              onAcceptLiquiditySnapshot = tradeViewModel::acceptLiquiditySnapshot,
              onAppendLiquiditySnapshot = { draftId ->
                tradeViewModel.appendLiquiditySnapshotToNotes(draftId)
                onShowMessage(R.string.of_liq_ai_snapshot_appended)
              },
              onDismissLiquiditySnapshot = tradeViewModel::dismissLiquiditySnapshot,
              onDeleteLiquiditySnapshot = tradeViewModel::deleteLiquiditySnapshot,
              onSaveBookEvent = tradeViewModel::saveBookEvent,
              onDeleteBookEvent = tradeViewModel::deleteBookEvent,
              onBookEventLimitReached = { onShowMessage(R.string.of_bm_event_limit_reached) },
              onSavePhotoAnnotations = tradeViewModel::updateTradePhotoAnnotations,
            )
          }
        }
      }

      item(key = "section_6", contentType = "trade_section_6") {
        val chartDocsState by tradeViewModel.chartDocsSectionState.collectAsStateWithLifecycle()
        val chartDocsSummary = if (chartDocsState.photos.isNotEmpty()) {
          pluralStringResource(
            R.plurals.trade_photos_summary_count,
            chartDocsState.photos.size,
            chartDocsState.photos.size,
          )
        } else {
          null
        }

        Box(modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp)) {
          CollapsibleTradeSectionCard(
            stepNumber = 6,
            title = stringResource(R.string.trade_section_chart_documentation),
            summary = chartDocsSummary,
            expanded = chartDocsExpanded,
            onToggleExpanded = { chartDocsExpanded = !chartDocsExpanded },
            headerTestTag = "trade_section_6_header",
          ) {
            ChartDocumentationSectionContent(
              photos = chartDocsState.photos,
              isProcessingPhoto = chartDocsState.isProcessingPhoto,
              formResetKey = formGeneration,
              onAddPhotos = { category, uris, customLabel ->
                tradeViewModel.addTradePhotos(category, uris, customLabel)
              },
              onReplacePhoto = tradeViewModel::replaceTradePhoto,
              onDeletePhoto = tradeViewModel::deleteTradePhoto,
              onUpdateDescription = tradeViewModel::updateTradePhotoDescription,
              onPickPhotoTime = { photo ->
                flushRegistry.flushAll()
                editingPhotoId = photo.id
                dateTimePickerInitialMillis = photo.takenTimeMillis
                dateTimeTarget = ActiveDateTimeTarget.PHOTO_TIME
              },
              onShowMessage = onShowMessage,
              onExternalAppFlowStarting = onExternalAppFlowStarting,
              onCancelExternalAppFlow = onCancelExternalAppFlow,
              vpFieldValues = chartDocsState.vpFieldValues,
              onSaveAnnotations = tradeViewModel::updateTradePhotoAnnotations,
              onUpdateVpField = tradeViewModel::updateOrderFlowText,
            )
          }
        }
      }

      item(key = "section_7", contentType = "trade_section_7") {
        val resultReviewState by tradeViewModel.resultReviewSectionState.collectAsStateWithLifecycle()
        val metrics by tradeViewModel.computedMetrics.collectAsStateWithLifecycle()
        val resolvedOutcome = TradeCalculator.resolveOutcome(
          outcomeManual = resultReviewState.outcomeManual,
          manualOutcome = resultReviewState.manualOutcome,
          computedOutcome = metrics.outcome,
        )
        val outcomeText = resolvedOutcome?.let { stringResource(it.labelRes) }
        val gradeText = resultReviewState.tradeGrade?.let {
          stringResource(R.string.trade_grade_badge, it.name)
        }
        val scoreText = resultReviewState.scorecardSummary.total?.let { total ->
          stringResource(
            R.string.trade_scorecard_total,
            total,
            resultReviewState.scorecardSummary.maxTotal,
          )
        }
        val resultReviewSummary = listOfNotNull(outcomeText, gradeText, scoreText)
          .joinToString(" · ")
          .ifBlank { null }

        Box(modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp)) {
          CollapsibleTradeSectionCard(
            stepNumber = 7,
            title = stringResource(R.string.trade_section_result_review),
            summary = resultReviewSummary,
            expanded = resultReviewExpanded,
            onToggleExpanded = { resultReviewExpanded = !resultReviewExpanded },
            headerTestTag = "trade_section_7_header",
          ) {
            TradeResultReviewSectionContent(
              state = resultReviewState,
              suggestedOutcome = metrics.outcome,
              formResetKey = formGeneration,
              onSelectManualOutcome = tradeViewModel::selectManualOutcome,
              onResetOutcomeToAuto = tradeViewModel::resetOutcomeToAuto,
              onUpdate = tradeViewModel::updateForm,
            )
          }
        }
      }

      item(key = "bottom_spacer", contentType = "trade_spacer") {
        Spacer(modifier = Modifier.height(20.dp))
      }
    }
  }

  if (showTradeDatePicker) {
    val pickerState = rememberDatePickerState(
      initialSelectedDateMillis = TradeSessionClassifier.karachiMillisToUtcPickerMillis(
        tradeDatePickerInitialMillis,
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
              tradeViewModel.updateForm { it.copy(tradeDateMillis = karachiStart) }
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
        KarachiDateTimePickerDialog(
          title = stringResource(R.string.trade_pick_entry_time_title),
          initialMillis = dateTimePickerInitialMillis,
          onDismiss = { dateTimeTarget = ActiveDateTimeTarget.NONE },
          onConfirm = { chosenMillis ->
            dateTimeTarget = ActiveDateTimeTarget.NONE
            tradeViewModel.updateEntryTime(chosenMillis)
          },
        )
      }
      ActiveDateTimeTarget.EXIT -> {
        KarachiDateTimePickerDialog(
          title = stringResource(R.string.trade_pick_exit_time_title),
          initialMillis = dateTimePickerInitialMillis,
          onDismiss = { dateTimeTarget = ActiveDateTimeTarget.NONE },
          onConfirm = { chosenMillis ->
            dateTimeTarget = ActiveDateTimeTarget.NONE
            tradeViewModel.updateExitTime(chosenMillis)
          },
        )
      }
      ActiveDateTimeTarget.PHOTO_TIME -> {
        val targetPhotoId = editingPhotoId
        if (targetPhotoId == null) {
          dateTimeTarget = ActiveDateTimeTarget.NONE
        } else {
          KarachiDateTimePickerDialog(
            title = stringResource(R.string.trade_pick_photo_time_title),
            initialMillis = dateTimePickerInitialMillis,
            onDismiss = {
              dateTimeTarget = ActiveDateTimeTarget.NONE
              editingPhotoId = null
            },
            onConfirm = { chosenMillis ->
              dateTimeTarget = ActiveDateTimeTarget.NONE
              editingPhotoId = null
              tradeViewModel.updateTradePhotoTakenTime(targetPhotoId, chosenMillis)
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
        tradeViewModel.addCustomField(addFieldSection, label, valueType, choices)
      },
      onAddStarterPack = tradeViewModel::addStarterPack,
      onRestoreHiddenField = tradeViewModel::restoreHiddenField,
    )
  }

  val renamingFieldDef = renamingFieldId?.let { targetId ->
    customFieldDefs.firstOrNull { it.id == targetId }
  }
  if (renamingFieldDef != null) {
    RenameCustomFieldDialog(
      fieldDef = renamingFieldDef,
      onDismiss = { renamingFieldId = null },
      onConfirmRename = { newLabel -> tradeViewModel.renameCustomField(renamingFieldDef.id, newLabel) },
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
