package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import com.example.model.ForgivingNumberParser
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.remote.AutofillCvdShownDto
import com.example.model.AutofillTimestampCollision
import com.example.model.BuiltInObservationField
import com.example.model.CHART_TIMEZONE_PRESETS
import com.example.model.CvdSeriesCalculator
import com.example.model.DEFAULT_CHART_TIMEZONE
import com.example.model.FOOTPRINT_TIMEFRAME_PRESETS
import com.example.model.FootprintCandleData
import com.example.model.FootprintChartSource
import com.example.model.MAX_FOOTPRINT_CANDLES_PER_TRADE
import com.example.model.OrderFlowFieldCatalog
import com.example.model.OrderFlowInputValue
import com.example.model.OrderFlowNumberParser
import com.example.model.TradeCalculator
import com.example.model.TradeFlowItem
import com.example.model.TradeFlowSource
import com.example.model.TradeSessionClassifier
import com.example.ui.FootprintAutofillErrorKind
import com.example.ui.theme.LocalTradeColors
import java.math.BigDecimal

private val CHART_INFO_KEYS = setOf(
  OrderFlowFieldCatalog.KEY_FOOTPRINT_CHART_SOURCE,
  OrderFlowFieldCatalog.KEY_FOOTPRINT_CHART_SCOPE,
  OrderFlowFieldCatalog.KEY_FOOTPRINT_CHART_TIMEFRAME,
  OrderFlowFieldCatalog.KEY_FOOTPRINT_CHART_TIMEZONE,
)

private val TABLE_HEADER_HEIGHT = 50.dp
private val TABLE_ROW_HEIGHT = 34.dp
private val TABLE_BAR_ROW_HEIGHT = 48.dp
private val TABLE_LABEL_COL_WIDTH = 98.dp
private val TABLE_CANDLE_COL_WIDTH = 112.dp

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FootprintCandlesSection(
  valuesByKey: Map<String, OrderFlowInputValue>,
  tradeLevelBuiltIns: List<BuiltInObservationField>,
  candles: List<Pair<TradeFlowItem, FootprintCandleData>>,
  tradeDateMillis: Long,
  entryTimeMillis: Long?,
  isReadingChart: Boolean = false,
  autofillError: FootprintAutofillErrorKind? = null,
  aiDraftOrderFlowKeys: Set<String> = emptySet(),
  aiAutofillWarnings: List<String> = emptyList(),
  aiAutofillCvdShown: List<AutofillCvdShownDto> = emptyList(),
  pendingTimestampConflicts: List<AutofillTimestampCollision> = emptyList(),
  formResetKey: Any = 0,
  onFieldTextChange: (String, String) -> Unit,
  onFieldBoolChange: (String, Boolean?) -> Unit,
  onSaveCandle: (editingItemId: String?, candle: FootprintCandleData, replaceExistingItemId: String?) -> Unit,
  onDeleteCandle: (itemId: String) -> Unit,
  onLimitReached: () -> Unit,
  onRetryAutofill: () -> Unit = {},
  onAcceptAllDrafts: () -> Unit = {},
  onAcceptSelectedDrafts: (Set<String>, Boolean) -> Unit = { _, _ -> },
  onDiscardDrafts: () -> Unit = {},
  onResolveConflictReplace: (String) -> Unit = {},
  onResolveConflictKeepBoth: (String) -> Unit = {},
  onResolveConflictSkip: (String) -> Unit = {},
) {
  val tradeColors = LocalTradeColors.current
  val effectiveTimezone = remember(valuesByKey[OrderFlowFieldCatalog.KEY_FOOTPRINT_CHART_TIMEZONE]?.textValue) {
    TradeSessionClassifier.sanitizeZoneId(
      valuesByKey[OrderFlowFieldCatalog.KEY_FOOTPRINT_CHART_TIMEZONE]?.textValue,
    )
  }

  var showTimezoneDialog by rememberSaveable { mutableStateOf(false) }
  var showCandleSheet by rememberSaveable { mutableStateOf(false) }
  var editingCandleItemId by rememberSaveable { mutableStateOf<String?>(null) }
  var showReviewDraftsSheet by rememberSaveable { mutableStateOf(false) }
  var showConflictDialog by rememberSaveable { mutableStateOf(false) }

  val draftCandles = remember(candles) {
    candles.filter { it.first.source == TradeFlowSource.AI_DRAFT }
  }
  val hasAnyAiDrafts = draftCandles.isNotEmpty() || aiDraftOrderFlowKeys.isNotEmpty()

  if (isReadingChart) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .testTag("of_fp_reading_chip"),
      color = MaterialTheme.colorScheme.secondaryContainer,
      shape = RoundedCornerShape(999.dp),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        CircularProgressIndicator(
          modifier = Modifier.size(14.dp),
          strokeWidth = 2.dp,
          color = MaterialTheme.colorScheme.onSecondaryContainer,
        )
        Text(
          text = stringResource(R.string.of_fp_reading_chart),
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
          color = MaterialTheme.colorScheme.onSecondaryContainer,
        )
      }
    }
  } else if (autofillError != null) {
    val errorTextRes = when (autofillError) {
      FootprintAutofillErrorKind.OFFLINE -> R.string.of_fp_reading_offline
      FootprintAutofillErrorKind.SIGNED_OUT -> R.string.of_fp_reading_signed_out
      FootprintAutofillErrorKind.FAILED,
      FootprintAutofillErrorKind.NOT_CONFIGURED,
      FootprintAutofillErrorKind.IMAGE_PREP_FAILED,
      -> R.string.of_fp_reading_failed
    }
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(999.dp))
        .clickable(onClick = onRetryAutofill)
        .testTag("of_fp_retry_chip"),
      color = MaterialTheme.colorScheme.errorContainer,
      shape = RoundedCornerShape(999.dp),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .defaultMinSize(minHeight = 40.dp)
          .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.Outlined.WarningAmber,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = stringResource(errorTextRes),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onErrorContainer,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Icon(
            imageVector = Icons.Outlined.Refresh,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.size(15.dp),
          )
          Text(
            text = stringResource(R.string.of_fp_reading_retry),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onErrorContainer,
          )
        }
      }
    }
  }

  if (pendingTimestampConflicts.isNotEmpty()) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .testTag("of_fp_conflict_banner"),
      color = MaterialTheme.colorScheme.errorContainer,
      shape = MaterialTheme.shapes.small,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Outlined.WarningAmber,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onErrorContainer,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = stringResource(R.string.of_fp_ai_conflict_banner, pendingTimestampConflicts.size),
          style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
          color = MaterialTheme.colorScheme.onErrorContainer,
          modifier = Modifier.weight(1f),
        )
        TextButton(
          onClick = { showConflictDialog = true },
          modifier = Modifier.testTag("of_fp_conflict_resolve_button"),
        ) {
          Text(
            text = stringResource(R.string.of_fp_ai_conflict_resolve),
            color = MaterialTheme.colorScheme.onErrorContainer,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }
    }
  }

  val currentSource = valuesByKey[OrderFlowFieldCatalog.KEY_FOOTPRINT_CHART_SOURCE]?.textValue.orEmpty()
  val currentScope = valuesByKey[OrderFlowFieldCatalog.KEY_FOOTPRINT_CHART_SCOPE]?.textValue.orEmpty()
  val currentTimeframe = valuesByKey[OrderFlowFieldCatalog.KEY_FOOTPRINT_CHART_TIMEFRAME]?.textValue.orEmpty()
  val isScopeDraft = OrderFlowFieldCatalog.KEY_FOOTPRINT_CHART_SCOPE in aiDraftOrderFlowKeys
  val isTimeframeDraft = OrderFlowFieldCatalog.KEY_FOOTPRINT_CHART_TIMEFRAME in aiDraftOrderFlowKeys
  val isPresetTimeframe = currentTimeframe.isNotEmpty() &&
    FOOTPRINT_TIMEFRAME_PRESETS.any { it.equals(currentTimeframe, ignoreCase = true) }
  var showCustomTimeframeField by rememberSaveable(currentTimeframe) {
    mutableStateOf(currentTimeframe.isNotEmpty() && !isPresetTimeframe)
  }

  // 1. Chart info (once per trade)
  Column(
    modifier = Modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Text(
      text = stringResource(R.string.of_fp_chart_source),
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
      modifier = Modifier.testTag("of_fp_source_chips"),
    ) {
      FootprintChartSource.entries.forEach { source ->
        val selected = currentSource.equals(source.wireValue, ignoreCase = true)
        FilterChip(
          selected = selected,
          onClick = {
            onFieldTextChange(
              OrderFlowFieldCatalog.KEY_FOOTPRINT_CHART_SOURCE,
              if (selected) "" else source.wireValue,
            )
          },
          label = { Text(text = stringResource(source.labelRes)) },
          modifier = Modifier.testTag("of_fp_source_${source.name.lowercase()}"),
        )
      }
    }

    AiDraftPrefillWrapper(isDraft = isScopeDraft) {
      DebouncedOutlinedTextField(
        value = currentScope,
        onCommit = { onFieldTextChange(OrderFlowFieldCatalog.KEY_FOOTPRINT_CHART_SCOPE, it) },
        resetKey = formResetKey,
        label = { Text(text = stringResource(R.string.of_fp_chart_scope)) },
        placeholder = { Text(text = stringResource(R.string.of_fp_chart_scope_hint)) },
        singleLine = true,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("of_field_${OrderFlowFieldCatalog.KEY_FOOTPRINT_CHART_SCOPE}"),
      )
    }

    AiDraftPrefillWrapper(isDraft = isTimeframeDraft) {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = stringResource(R.string.of_fp_chart_timeframe),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          FOOTPRINT_TIMEFRAME_PRESETS.forEach { preset ->
            val selected = currentTimeframe.equals(preset, ignoreCase = true)
            FilterChip(
              selected = selected,
              onClick = {
                showCustomTimeframeField = false
                onFieldTextChange(
                  OrderFlowFieldCatalog.KEY_FOOTPRINT_CHART_TIMEFRAME,
                  if (selected) "" else preset,
                )
              },
              label = { Text(text = preset) },
              modifier = Modifier.testTag("of_fp_tf_$preset"),
            )
          }
          FilterChip(
            selected = showCustomTimeframeField,
            onClick = {
              if (showCustomTimeframeField) {
                showCustomTimeframeField = false
                if (!isPresetTimeframe) {
                  onFieldTextChange(OrderFlowFieldCatalog.KEY_FOOTPRINT_CHART_TIMEFRAME, "")
                }
              } else {
                showCustomTimeframeField = true
              }
            },
            label = { Text(text = stringResource(R.string.of_fp_chart_timeframe_custom)) },
            modifier = Modifier.testTag("of_fp_tf_custom"),
          )
        }
        if (showCustomTimeframeField) {
          DebouncedOutlinedTextField(
            value = currentTimeframe,
            onCommit = { onFieldTextChange(OrderFlowFieldCatalog.KEY_FOOTPRINT_CHART_TIMEFRAME, it) },
            resetKey = formResetKey,
            label = { Text(text = stringResource(R.string.of_fp_chart_timeframe_custom_label)) },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("of_fp_tf_custom_input"),
          )
        }
      }
    }

    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .clip(MaterialTheme.shapes.small)
        .clickable { showTimezoneDialog = true }
        .testTag("of_fp_timezone_row"),
      color = MaterialTheme.colorScheme.surfaceContainerLow,
      shape = MaterialTheme.shapes.small,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .defaultMinSize(minHeight = 48.dp)
          .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(
          imageVector = Icons.Outlined.Public,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(18.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = stringResource(R.string.of_fp_chart_timezone),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = effectiveTimezone,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
        Text(
          text = stringResource(R.string.settings_reminder_change_time),
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
        )
      }
    }
  }

  HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

  // 2. Candle header + summary (confirmed only) + Add candle button
  val summary = remember(candles) {
    CvdSeriesCalculator.summarizeConfirmedCandles(candles)
  }
  val deltaColor = when {
    summary.totalDelta == null -> MaterialTheme.colorScheme.onSurface
    summary.totalDelta.compareTo(BigDecimal.ZERO) > 0 -> tradeColors.profit
    summary.totalDelta.compareTo(BigDecimal.ZERO) < 0 -> tradeColors.loss
    else -> MaterialTheme.colorScheme.onSurface
  }

  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = stringResource(R.string.of_fp_candles_title),
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurface,
      )
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier.testTag("of_fp_candles_summary"),
      ) {
        Text(
          text = stringResource(
            R.string.of_fp_candles_summary_count,
            summary.count,
            MAX_FOOTPRINT_CANDLES_PER_TRADE,
          ),
          style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = "·",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = stringResource(
            R.string.of_fp_candles_summary_vol,
            OrderFlowNumberParser.formatCompact(
              summary.totalVolume,
              approx = summary.totalVolumeApprox,
            ),
          ),
          style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = "·",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = stringResource(
            R.string.of_fp_candles_summary_delta,
            OrderFlowNumberParser.formatSignedCompact(summary.totalDelta),
          ),
          style = MaterialTheme.typography.bodySmall.copy(
            fontWeight = FontWeight.SemiBold,
            fontFeatureSettings = "tnum",
          ),
          color = deltaColor,
        )
      }
    }

    OutlinedButton(
      onClick = {
        if (candles.size >= MAX_FOOTPRINT_CANDLES_PER_TRADE) {
          onLimitReached()
        } else {
          editingCandleItemId = null
          showCandleSheet = true
        }
      },
      modifier = Modifier
        .defaultMinSize(minHeight = 48.dp)
        .testTag("of_fp_add_candle_button"),
    ) {
      Icon(
        imageVector = Icons.Outlined.Add,
        contentDescription = null,
        modifier = Modifier.size(18.dp),
      )
      Spacer(modifier = Modifier.width(6.dp))
      Text(text = stringResource(R.string.of_fp_add_candle))
    }
  }

  // AI Drafts banner ("Accept all", "Review", "Discard drafts")
  if (hasAnyAiDrafts) {
    AiDraftsBanner(
      draftCandleCount = draftCandles.size,
      onAcceptAll = onAcceptAllDrafts,
      onReview = { showReviewDraftsSheet = true },
      onDiscard = onDiscardDrafts,
    )
  }

  // 3. CoinGlass-style horizontally scrollable candle table
  if (candles.isEmpty()) {
    Surface(
      modifier = Modifier.fillMaxWidth(),
      color = MaterialTheme.colorScheme.surfaceContainerLow,
      shape = MaterialTheme.shapes.small,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
      Text(
        text = stringResource(R.string.of_fp_candles_empty),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(14.dp),
      )
    }
  } else {
    CoinGlassCandleTable(
      candles = candles,
      timezoneId = effectiveTimezone,
      onCandleClick = { itemId ->
        editingCandleItemId = itemId
        showCandleSheet = true
      },
    )
  }

  // 4. Trade-level Footprint fields below candles
  val scalarFields = tradeLevelBuiltIns.filterNot { it.key in CHART_INFO_KEYS }
  if (scalarFields.isNotEmpty()) {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    scalarFields.forEach { field ->
      val currentValue = valuesByKey[field.key] ?: OrderFlowInputValue()
      AiDraftPrefillWrapper(isDraft = field.key in aiDraftOrderFlowKeys) {
        OrderFlowFieldControl(
          fieldKey = field.key,
          label = stringResource(field.labelRes),
          valueType = field.valueType,
          choices = field.choices,
          multiline = field.multiline,
          currentValue = currentValue,
          resetKey = formResetKey,
          onTextChange = { text -> onFieldTextChange(field.key, text) },
          onBoolChange = { bool -> onFieldBoolChange(field.key, bool) },
        )
      }
    }
  }

  if (showTimezoneDialog) {
    ChartTimezonePickerDialog(
      currentTimezone = effectiveTimezone,
      onDismiss = { showTimezoneDialog = false },
      onConfirm = { chosenZone ->
        showTimezoneDialog = false
        onFieldTextChange(OrderFlowFieldCatalog.KEY_FOOTPRINT_CHART_TIMEZONE, chosenZone)
      },
    )
  }

  if (showReviewDraftsSheet && hasAnyAiDrafts) {
    ReviewFootprintDraftsSheet(
      draftCandles = draftCandles,
      chartTimezone = effectiveTimezone,
      aiDraftOrderFlowKeys = aiDraftOrderFlowKeys,
      valuesByKey = valuesByKey,
      warnings = aiAutofillWarnings,
      cvdShown = aiAutofillCvdShown,
      onDismiss = { showReviewDraftsSheet = false },
      onEditCandle = { itemId ->
        editingCandleItemId = itemId
        showCandleSheet = true
      },
      onAcceptSelected = { selectedIds, acceptPrefills ->
        showReviewDraftsSheet = false
        onAcceptSelectedDrafts(selectedIds, acceptPrefills)
      },
      onDiscardDrafts = {
        showReviewDraftsSheet = false
        onDiscardDrafts()
      },
    )
  }

  val activeConflict = if (showConflictDialog) pendingTimestampConflicts.firstOrNull() else null
  if (activeConflict != null) {
    val existingCandle = candles.firstOrNull { it.first.id == activeConflict.existingItemId }?.second
    val canKeepBoth = candles.size < MAX_FOOTPRINT_CANDLES_PER_TRADE
    TimestampConflictDialog(
      conflict = activeConflict,
      existingCandle = existingCandle,
      canKeepBoth = canKeepBoth,
      remainingCount = pendingTimestampConflicts.size,
      onDismiss = { showConflictDialog = false },
      onReplace = { onResolveConflictReplace(activeConflict.id) },
      onKeepBoth = { onResolveConflictKeepBoth(activeConflict.id) },
      onSkip = { onResolveConflictSkip(activeConflict.id) },
    )
  }

  if (showCandleSheet) {
    val editingPair = editingCandleItemId?.let { id -> candles.firstOrNull { it.first.id == id } }
    AddEditFootprintCandleSheet(
      editingItemId = editingPair?.first?.id,
      isEditingAiDraft = editingPair?.first?.source == TradeFlowSource.AI_DRAFT,
      initialCandle = editingPair?.second ?: FootprintCandleData(),
      existingCandles = candles,
      chartTimezone = effectiveTimezone,
      tradeDateMillis = tradeDateMillis,
      entryTimeMillis = entryTimeMillis,
      onDismiss = {
        showCandleSheet = false
        editingCandleItemId = null
      },
      onSave = { candle, replaceExistingId ->
        showCandleSheet = false
        val currentEditId = editingCandleItemId
        editingCandleItemId = null
        onSaveCandle(currentEditId, candle, replaceExistingId)
      },
      onDelete = editingPair?.first?.id?.let { itemId ->
        {
          showCandleSheet = false
          editingCandleItemId = null
          onDeleteCandle(itemId)
        }
      },
    )
  }
}

@Composable
private fun CoinGlassCandleTable(
  candles: List<Pair<TradeFlowItem, FootprintCandleData>>,
  timezoneId: String,
  onCandleClick: (String) -> Unit,
) {
  val tradeColors = LocalTradeColors.current
  val labelStyle = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium)
  val valueStyle = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum")

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("of_fp_candles_table"),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    shape = MaterialTheme.shapes.small,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Row(modifier = Modifier.fillMaxWidth()) {
      // Fixed left row-label column
      Column(
        modifier = Modifier
          .width(TABLE_LABEL_COL_WIDTH)
          .background(MaterialTheme.colorScheme.surfaceContainer),
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(TABLE_HEADER_HEIGHT)
            .padding(horizontal = 8.dp),
          contentAlignment = Alignment.CenterStart,
        ) {
          Text(
            text = stringResource(R.string.of_fp_table_col_time),
            style = labelStyle.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        TableLabelCell(stringResource(R.string.of_fp_row_volume), labelStyle)
        TableLabelCell(stringResource(R.string.of_fp_row_delta), labelStyle)
        TableLabelCell(stringResource(R.string.of_fp_row_delta_pct), labelStyle)
        TableLabelCell(stringResource(R.string.of_fp_row_max_delta), labelStyle)
        TableLabelCell(stringResource(R.string.of_fp_row_min_delta), labelStyle)
        TableLabelCell(stringResource(R.string.of_fp_row_trades), labelStyle)
        TableLabelCell(stringResource(R.string.of_fp_row_avg_size), labelStyle)
        TableLabelCell(stringResource(R.string.of_fp_row_bs_ratio), labelStyle)
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(TABLE_BAR_ROW_HEIGHT)
            .padding(horizontal = 8.dp),
          contentAlignment = Alignment.CenterStart,
        ) {
          Text(
            text = stringResource(R.string.of_fp_row_buy_sell),
            style = labelStyle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      val surfaceLow = MaterialTheme.colorScheme.surfaceContainerLow
      val headerBg = MaterialTheme.colorScheme.surfaceContainer
      val draftOutlineColor = MaterialTheme.colorScheme.tertiary
      val conflictOutlineColor = MaterialTheme.colorScheme.error
      val conflictCellBg = lerp(surfaceLow, MaterialTheme.colorScheme.error, 0.22f)
      val reviewCellBg = lerp(surfaceLow, MaterialTheme.colorScheme.tertiary, 0.16f)

      LazyRow(
        modifier = Modifier.weight(1f),
      ) {
        items(
          items = candles,
          key = { it.first.id },
        ) { (item, candle) ->
          val isDraft = item.source == TradeFlowSource.AI_DRAFT
          val timeText = candle.timeMillis?.let {
            TradeSessionClassifier.formatTimeInZone(it, timezoneId)
          } ?: TradeCalculator.MISSING_DISPLAY
          val buySellSplit = remember(candle) {
            CvdSeriesCalculator.computeBuySellSplit(candle)
          }
          val colBorderColor = if (candle.aiConflict) conflictOutlineColor else draftOutlineColor

          Row {
            Column(
              modifier = Modifier
                .width(TABLE_CANDLE_COL_WIDTH)
                .then(
                  if (isDraft) {
                    Modifier.drawBehind {
                      val strokePx = 1.5.dp.toPx()
                      drawRect(
                        color = colBorderColor,
                        style = Stroke(
                          width = strokePx,
                          pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
                        ),
                      )
                    }
                  } else {
                    Modifier
                  },
                )
                .clickable { onCandleClick(item.id) }
                .testTag("of_fp_candle_col_${item.id}"),
            ) {
              // Header: candle time in chart timezone (+ AI sparkle / label)
              val timeConflict = isDraft &&
                (candle.matchesExactConflictField("time_hhmm", "time") || candle.timeMillis == null)
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .height(TABLE_HEADER_HEIGHT)
                  .background(if (timeConflict) conflictCellBg else headerBg)
                  .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                  if (isDraft) {
                    Icon(
                      imageVector = Icons.Outlined.AutoAwesome,
                      contentDescription = stringResource(R.string.of_fp_ai_draft_badge),
                      tint = if (candle.aiConflict) conflictOutlineColor else draftOutlineColor,
                      modifier = Modifier
                        .size(12.dp)
                        .testTag("of_fp_candle_sparkle_${item.id}"),
                    )
                  }
                  Text(
                    text = timeText,
                    style = MaterialTheme.typography.labelMedium.copy(
                      fontWeight = FontWeight.SemiBold,
                      fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                  )
                }
                if (!candle.label.isNullOrBlank()) {
                  Text(
                    text = candle.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                } else if (isDraft && (candle.aiConflict || candle.aiNeedsReview)) {
                  Text(
                    text = stringResource(
                      if (candle.aiConflict) {
                        R.string.of_fp_ai_review_conflict_tag
                      } else {
                        R.string.of_fp_ai_review_needs_review
                      },
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (candle.aiConflict) conflictOutlineColor else draftOutlineColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

              fun cellTint(isFieldConflict: Boolean, isNullValue: Boolean): Color = when {
                !isDraft -> Color.Transparent
                isFieldConflict -> conflictCellBg
                candle.aiNeedsReview && isNullValue -> reviewCellBg
                else -> Color.Transparent
              }

              TableValueCell(
                text = OrderFlowNumberParser.formatCompact(candle.volume, approx = candle.volumeIsApprox),
                backgroundColor = cellTint(
                  candle.matchesExactConflictField("volume", "vol"),
                  candle.volume == null,
                ),
                style = valueStyle,
              )

              TableValueCell(
                text = OrderFlowNumberParser.formatSignedCompact(candle.delta),
                textColor = signedCellColor(candle.delta, tradeColors.profit, tradeColors.loss),
                backgroundColor = cellTint(
                  candle.matchesExactConflictField("delta"),
                  candle.delta == null,
                ),
                style = valueStyle.copy(fontWeight = FontWeight.SemiBold),
              )

              val deltaPctConflict = isDraft && candle.matchesExactConflictField("delta_pct", "delta%")
              val deltaPctMissingWarn = isDraft && candle.aiNeedsReview && candle.deltaPct == null
              val heatBg = when {
                deltaPctConflict -> conflictCellBg
                deltaPctMissingWarn -> reviewCellBg
                else -> deltaPctHeatBackground(
                  deltaPct = candle.deltaPct,
                  surfaceColor = surfaceLow,
                  profitColor = tradeColors.profit,
                  lossColor = tradeColors.loss,
                )
              }
              TableValueCell(
                text = OrderFlowNumberParser.formatPercent(candle.deltaPct),
                textColor = signedCellColor(candle.deltaPct, tradeColors.profit, tradeColors.loss),
                backgroundColor = heatBg,
                style = valueStyle.copy(fontWeight = FontWeight.SemiBold),
              )

              TableValueCell(
                text = OrderFlowNumberParser.formatSignedCompact(candle.maxDelta),
                textColor = signedCellColor(candle.maxDelta, tradeColors.profit, tradeColors.loss),
                backgroundColor = cellTint(
                  candle.matchesExactConflictField("max_delta"),
                  candle.maxDelta == null,
                ),
                style = valueStyle,
              )

              TableValueCell(
                text = OrderFlowNumberParser.formatSignedCompact(candle.minDelta),
                textColor = signedCellColor(candle.minDelta, tradeColors.profit, tradeColors.loss),
                backgroundColor = cellTint(
                  candle.matchesExactConflictField("min_delta"),
                  candle.minDelta == null,
                ),
                style = valueStyle,
              )

              TableValueCell(
                text = OrderFlowNumberParser.formatCompact(candle.trades),
                backgroundColor = cellTint(
                  candle.matchesExactConflictField("trades"),
                  candle.trades == null,
                ),
                style = valueStyle,
              )

              TableValueCell(
                text = OrderFlowNumberParser.formatCompact(candle.avgSize),
                backgroundColor = cellTint(
                  candle.matchesExactConflictField("avg_size"),
                  candle.avgSize == null,
                ),
                style = valueStyle,
              )

              TableValueCell(
                text = OrderFlowNumberParser.formatCompact(candle.buySellRatio),
                backgroundColor = cellTint(
                  candle.matchesExactConflictField("buy_sell_ratio", "bs_ratio"),
                  candle.buySellRatio == null,
                ),
                style = valueStyle,
              )

              BuySellSplitCell(
                split = buySellSplit,
                profitColor = tradeColors.profit,
                lossColor = tradeColors.loss,
              )
            }
            VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          }
        }
      }
    }
  }
}

@Composable
private fun TableLabelCell(
  text: String,
  style: androidx.compose.ui.text.TextStyle,
) {
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .height(TABLE_ROW_HEIGHT)
      .padding(horizontal = 8.dp),
    contentAlignment = Alignment.CenterStart,
  ) {
    Text(
      text = text,
      style = style,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
  HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
private fun TableValueCell(
  text: String,
  style: androidx.compose.ui.text.TextStyle,
  textColor: Color = Color.Unspecified,
  backgroundColor: Color = Color.Transparent,
) {
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .height(TABLE_ROW_HEIGHT)
      .background(backgroundColor)
      .padding(horizontal = 6.dp),
    contentAlignment = Alignment.CenterEnd,
  ) {
    Text(
      text = text,
      style = style,
      color = if (textColor == Color.Unspecified) MaterialTheme.colorScheme.onSurface else textColor,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      textAlign = TextAlign.End,
    )
  }
  HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
private fun BuySellSplitCell(
  split: CvdSeriesCalculator.BuySellSplit?,
  profitColor: Color,
  lossColor: Color,
) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .height(TABLE_BAR_ROW_HEIGHT)
      .padding(horizontal = 6.dp, vertical = 6.dp),
    verticalArrangement = Arrangement.Center,
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    if (split == null) {
      Text(
        text = TradeCalculator.MISSING_DISPLAY,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    } else {
      val buyPos = split.buyVolume.max(BigDecimal.ZERO).toFloat()
      val sellPos = split.sellVolume.max(BigDecimal.ZERO).toFloat()
      val total = buyPos + sellPos
      val buyWeight = if (total > 0f) (buyPos / total).coerceIn(0.05f, 0.95f) else 0.5f

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .height(7.dp)
          .clip(RoundedCornerShape(4.dp)),
      ) {
        Box(
          modifier = Modifier
            .weight(buyWeight)
            .fillMaxHeight()
            .background(profitColor),
        )
        Box(
          modifier = Modifier
            .weight((1f - buyWeight).coerceAtLeast(0.05f))
            .fillMaxHeight()
            .background(lossColor),
        )
      }
      Spacer(modifier = Modifier.height(3.dp))
      val buyText = OrderFlowNumberParser.formatCompact(split.buyVolume, approx = split.isApprox)
      val sellText = OrderFlowNumberParser.formatCompact(split.sellVolume, approx = split.isApprox)
      Text(
        text = "$buyText / $sellText",
        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun signedCellColor(
  value: BigDecimal?,
  profitColor: Color,
  lossColor: Color,
): Color = when {
  value == null -> MaterialTheme.colorScheme.onSurfaceVariant
  value.compareTo(BigDecimal.ZERO) > 0 -> profitColor
  value.compareTo(BigDecimal.ZERO) < 0 -> lossColor
  else -> MaterialTheme.colorScheme.onSurface
}

private fun deltaPctHeatBackground(
  deltaPct: BigDecimal?,
  surfaceColor: Color,
  profitColor: Color,
  lossColor: Color,
): Color {
  if (deltaPct == null) return Color.Transparent
  val cmp = deltaPct.compareTo(BigDecimal.ZERO)
  if (cmp == 0) return Color.Transparent
  val intensity = OrderFlowNumberParser.heatIntensityFraction(deltaPct)
  val fraction = 0.08f + (intensity * 0.24f)
  return lerp(surfaceColor, if (cmp > 0) profitColor else lossColor, fraction)
}

private fun FootprintCandleData.matchesExactConflictField(vararg candidates: String): Boolean {
  if (aiConflictFields.isEmpty()) return false
  return aiConflictFields.any { raw ->
    val norm = raw.trim().lowercase().replace('-', '_').replace(' ', '_')
    candidates.any { it == norm }
  }
}

@Composable
private fun AiDraftPrefillWrapper(
  isDraft: Boolean,
  content: @Composable () -> Unit,
) {
  if (!isDraft) {
    content()
    return
  }
  val outlineColor = MaterialTheme.colorScheme.tertiary
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .drawBehind {
        val strokePx = 1.5.dp.toPx()
        val radiusPx = 10.dp.toPx()
        drawRoundRect(
          color = outlineColor,
          style = Stroke(
            width = strokePx,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
          ),
          cornerRadius = CornerRadius(radiusPx, radiusPx),
        )
      }
      .padding(8.dp),
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Icon(
          imageVector = Icons.Outlined.AutoAwesome,
          contentDescription = null,
          tint = outlineColor,
          modifier = Modifier.size(13.dp),
        )
        Text(
          text = stringResource(R.string.of_fp_ai_draft_badge),
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
          color = outlineColor,
        )
      }
      content()
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiDraftsBanner(
  draftCandleCount: Int,
  onAcceptAll: () -> Unit,
  onReview: () -> Unit,
  onDiscard: () -> Unit,
) {
  val tertiary = MaterialTheme.colorScheme.tertiary
  val bg = lerp(MaterialTheme.colorScheme.surfaceContainer, tertiary, 0.12f)
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .drawBehind {
        val strokePx = 1.5.dp.toPx()
        val radiusPx = 10.dp.toPx()
        drawRoundRect(
          color = tertiary,
          style = Stroke(
            width = strokePx,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
          ),
          cornerRadius = CornerRadius(radiusPx, radiusPx),
        )
      }
      .testTag("of_fp_ai_draft_banner"),
    color = bg,
    shape = MaterialTheme.shapes.small,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Outlined.AutoAwesome,
          contentDescription = null,
          tint = tertiary,
          modifier = Modifier.size(18.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = stringResource(R.string.of_fp_ai_draft_banner_title),
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = if (draftCandleCount > 0) {
              stringResource(R.string.of_fp_ai_draft_banner_counts, draftCandleCount)
            } else {
              stringResource(R.string.of_fp_ai_draft_banner_prefills_only)
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Button(
          onClick = onAcceptAll,
          modifier = Modifier
            .defaultMinSize(minHeight = 40.dp)
            .testTag("of_fp_ai_accept_all_button"),
        ) {
          Text(text = stringResource(R.string.of_fp_ai_draft_accept_all))
        }
        OutlinedButton(
          onClick = onReview,
          modifier = Modifier
            .defaultMinSize(minHeight = 40.dp)
            .testTag("of_fp_ai_review_button"),
        ) {
          Text(text = stringResource(R.string.of_fp_ai_draft_review))
        }
        TextButton(
          onClick = onDiscard,
          colors = ButtonDefaults.textButtonColors(
            contentColor = MaterialTheme.colorScheme.error,
          ),
          modifier = Modifier
            .defaultMinSize(minHeight = 40.dp)
            .testTag("of_fp_ai_discard_button"),
        ) {
          Text(text = stringResource(R.string.of_fp_ai_draft_discard))
        }
      }
    }
  }
}

@Composable
private fun TimestampConflictDialog(
  conflict: AutofillTimestampCollision,
  existingCandle: FootprintCandleData?,
  canKeepBoth: Boolean,
  remainingCount: Int,
  onDismiss: () -> Unit,
  onReplace: () -> Unit,
  onKeepBoth: () -> Unit,
  onSkip: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text = if (remainingCount > 1) {
          "${stringResource(R.string.of_fp_ai_conflict_dialog_title)} ($remainingCount)"
        } else {
          stringResource(R.string.of_fp_ai_conflict_dialog_title)
        },
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = stringResource(R.string.of_fp_ai_conflict_dialog_body, conflict.timeLabel),
          style = MaterialTheme.typography.bodySmall,
        )
        if (existingCandle != null) {
          Text(
            text = "Existing: Vol ${OrderFlowNumberParser.formatCompact(existingCandle.volume, existingCandle.volumeIsApprox)}, " +
              "Δ ${OrderFlowNumberParser.formatSignedCompact(existingCandle.delta)}, " +
              "Δ% ${OrderFlowNumberParser.formatPercent(existingCandle.deltaPct)}",
            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Text(
          text = "Scanned: Vol ${OrderFlowNumberParser.formatCompact(conflict.scannedCandle.volume, conflict.scannedCandle.volumeIsApprox)}, " +
            "Δ ${OrderFlowNumberParser.formatSignedCompact(conflict.scannedCandle.delta)}, " +
            "Δ% ${OrderFlowNumberParser.formatPercent(conflict.scannedCandle.deltaPct)}",
          style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
          color = MaterialTheme.colorScheme.primary,
        )
      }
    },
    confirmButton = {
      Button(
        onClick = onReplace,
        modifier = Modifier.testTag("of_fp_conflict_replace_button"),
      ) {
        Text(text = stringResource(R.string.of_fp_ai_conflict_replace))
      }
    },
    dismissButton = {
      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        TextButton(
          onClick = onSkip,
          modifier = Modifier.testTag("of_fp_conflict_skip_button"),
        ) {
          Text(text = stringResource(R.string.of_fp_ai_conflict_skip))
        }
        if (canKeepBoth) {
          TextButton(
            onClick = onKeepBoth,
            modifier = Modifier.testTag("of_fp_conflict_keep_both_button"),
          ) {
            Text(text = stringResource(R.string.of_fp_ai_conflict_keep_both))
          }
        }
      }
    },
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReviewFootprintDraftsSheet(
  draftCandles: List<Pair<TradeFlowItem, FootprintCandleData>>,
  chartTimezone: String,
  aiDraftOrderFlowKeys: Set<String>,
  valuesByKey: Map<String, OrderFlowInputValue>,
  warnings: List<String>,
  cvdShown: List<AutofillCvdShownDto>,
  onDismiss: () -> Unit,
  onEditCandle: (String) -> Unit,
  onAcceptSelected: (selectedCandleIds: Set<String>, acceptPrefills: Boolean) -> Unit,
  onDiscardDrafts: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val draftIds = remember(draftCandles) { draftCandles.map { it.first.id } }
  var selectedIds by remember(draftIds) { mutableStateOf(draftIds.toSet()) }
  var acceptPrefills by remember(aiDraftOrderFlowKeys) {
    mutableStateOf(aiDraftOrderFlowKeys.isNotEmpty())
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .imePadding()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 8.dp)
        .testTag("of_fp_review_drafts_sheet"),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = stringResource(R.string.of_fp_ai_review_title),
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = stringResource(R.string.of_fp_ai_review_subtitle),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      draftCandles.forEach { (item, candle) ->
        val checked = item.id in selectedIds
        val timeText = candle.timeMillis?.let {
          TradeSessionClassifier.formatTimeInZone(it, chartTimezone)
        } ?: TradeCalculator.MISSING_DISPLAY
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable { onEditCandle(item.id) }
            .testTag("of_fp_review_row_${item.id}"),
          color = MaterialTheme.colorScheme.surfaceContainer,
          shape = MaterialTheme.shapes.small,
          border = BorderStroke(
            width = 1.dp,
            color = if (candle.aiConflict) {
              MaterialTheme.colorScheme.error
            } else {
              MaterialTheme.colorScheme.outlineVariant
            },
          ),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(end = 12.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Checkbox(
              checked = checked,
              onCheckedChange = { isChecked ->
                selectedIds = if (isChecked) selectedIds + item.id else selectedIds - item.id
              },
              modifier = Modifier.testTag("of_fp_review_check_${item.id}"),
            )
            Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Text(
                  text = timeText,
                  style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum",
                  ),
                  color = MaterialTheme.colorScheme.onSurface,
                )
                if (candle.aiConflict) {
                  Text(
                    text = stringResource(R.string.of_fp_ai_review_conflict_tag),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                  )
                } else if (candle.aiNeedsReview) {
                  Text(
                    text = stringResource(R.string.of_fp_ai_review_needs_review),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.tertiary,
                  )
                }
              }
              Text(
                text = "Vol ${OrderFlowNumberParser.formatCompact(candle.volume, candle.volumeIsApprox)} · " +
                  "Δ ${OrderFlowNumberParser.formatSignedCompact(candle.delta)} · " +
                  "Δ% ${OrderFlowNumberParser.formatPercent(candle.deltaPct)} · " +
                  "Tr ${OrderFlowNumberParser.formatCompact(candle.trades)}",
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              if (!candle.aiConflictNote.isNullOrBlank()) {
                Text(
                  text = candle.aiConflictNote,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.error,
                )
              }
            }
          }
        }
      }

      if (aiDraftOrderFlowKeys.isNotEmpty()) {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          color = MaterialTheme.colorScheme.surfaceContainer,
          shape = MaterialTheme.shapes.small,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(end = 12.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Checkbox(
              checked = acceptPrefills,
              onCheckedChange = { acceptPrefills = it },
              modifier = Modifier.testTag("of_fp_review_prefills_check"),
            )
            Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
              Text(
                text = stringResource(R.string.of_fp_ai_review_prefills_title),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
              )
              aiDraftOrderFlowKeys.forEach { key ->
                val valText = valuesByKey[key]?.textValue.orEmpty()
                if (valText.isNotBlank()) {
                  val labelRes = when (key) {
                    OrderFlowFieldCatalog.KEY_FOOTPRINT_CHART_SCOPE -> R.string.of_fp_chart_scope
                    OrderFlowFieldCatalog.KEY_FOOTPRINT_CHART_TIMEFRAME -> R.string.of_fp_chart_timeframe
                    OrderFlowFieldCatalog.KEY_FOOTPRINT_NAKED_POC_LEVELS -> R.string.of_footprint_naked_poc_levels
                    else -> R.string.of_fp_ai_draft_badge
                  }
                  Text(
                    text = "${stringResource(labelRes)}: $valText",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
        }
      }

      if (cvdShown.isNotEmpty()) {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          shape = MaterialTheme.shapes.small,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Text(
              text = stringResource(R.string.of_fp_ai_review_cvd_shown_title),
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
            cvdShown.forEach { entry ->
              val prefix = entry.image?.trim()?.takeIf { it.isNotEmpty() }?.let { "$it: " }.orEmpty()
              val value = entry.value?.trim().orEmpty()
              if (value.isNotEmpty() || prefix.isNotEmpty()) {
                Text(
                  text = "$prefix$value",
                  style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }

      if (warnings.isNotEmpty()) {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          shape = MaterialTheme.shapes.small,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Text(
              text = stringResource(R.string.of_fp_ai_review_warnings_title),
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
            warnings.forEach { warn ->
              Text(
                text = "• $warn",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 4.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        TextButton(
          onClick = onDiscardDrafts,
          colors = ButtonDefaults.textButtonColors(
            contentColor = MaterialTheme.colorScheme.error,
          ),
          modifier = Modifier.defaultMinSize(minHeight = 48.dp),
        ) {
          Text(text = stringResource(R.string.of_fp_ai_draft_discard))
        }
        Spacer(modifier = Modifier.weight(1f))
        TextButton(
          onClick = onDismiss,
          modifier = Modifier.defaultMinSize(minHeight = 48.dp),
        ) {
          Text(text = stringResource(R.string.action_cancel))
        }
        Button(
          onClick = { onAcceptSelected(selectedIds, acceptPrefills) },
          enabled = selectedIds.isNotEmpty() || acceptPrefills,
          modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .testTag("of_fp_review_accept_selected_button"),
        ) {
          Text(
            text = if (selectedIds.isNotEmpty()) {
              stringResource(R.string.of_fp_ai_review_accept_selected, selectedIds.size)
            } else {
              stringResource(R.string.of_fp_ai_draft_accept_all)
            },
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AddEditFootprintCandleSheet(
  editingItemId: String?,
  isEditingAiDraft: Boolean = false,
  initialCandle: FootprintCandleData,
  existingCandles: List<Pair<TradeFlowItem, FootprintCandleData>>,
  chartTimezone: String,
  tradeDateMillis: Long,
  entryTimeMillis: Long?,
  onDismiss: () -> Unit,
  onSave: (candle: FootprintCandleData, replaceExistingItemId: String?) -> Unit,
  onDelete: (() -> Unit)?,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  var timeMillis by rememberSaveable(editingItemId) { mutableStateOf(initialCandle.timeMillis) }
  var label by rememberSaveable(editingItemId) { mutableStateOf(initialCandle.label.orEmpty()) }
  var volumeText by rememberSaveable(editingItemId) {
    mutableStateOf(OrderFlowNumberParser.formatRawEditable(initialCandle.volume))
  }
  var volumeEdited by rememberSaveable(editingItemId) { mutableStateOf(false) }
  var deltaText by rememberSaveable(editingItemId) {
    mutableStateOf(OrderFlowNumberParser.formatRawEditable(initialCandle.delta))
  }
  var deltaPctText by rememberSaveable(editingItemId) {
    mutableStateOf(OrderFlowNumberParser.formatRawEditable(initialCandle.deltaPct))
  }
  var maxDeltaText by rememberSaveable(editingItemId) {
    mutableStateOf(OrderFlowNumberParser.formatRawEditable(initialCandle.maxDelta))
  }
  var minDeltaText by rememberSaveable(editingItemId) {
    mutableStateOf(OrderFlowNumberParser.formatRawEditable(initialCandle.minDelta))
  }
  var tradesText by rememberSaveable(editingItemId) {
    mutableStateOf(OrderFlowNumberParser.formatRawEditable(initialCandle.trades))
  }
  var avgSizeText by rememberSaveable(editingItemId) {
    mutableStateOf(OrderFlowNumberParser.formatRawEditable(initialCandle.avgSize))
  }
  var buySellRatioText by rememberSaveable(editingItemId) {
    mutableStateOf(OrderFlowNumberParser.formatRawEditable(initialCandle.buySellRatio))
  }
  var buyVolumeText by rememberSaveable(editingItemId) {
    mutableStateOf(OrderFlowNumberParser.formatRawEditable(initialCandle.buyVolume))
  }
  var sellVolumeText by rememberSaveable(editingItemId) {
    mutableStateOf(OrderFlowNumberParser.formatRawEditable(initialCandle.sellVolume))
  }
  var cvdShownText by rememberSaveable(editingItemId) {
    mutableStateOf(OrderFlowNumberParser.formatRawEditable(initialCandle.cvdShown))
  }
  var oiChangeText by rememberSaveable(editingItemId) {
    mutableStateOf(OrderFlowNumberParser.formatRawEditable(initialCandle.oiChange))
  }
  var pocPriceText by rememberSaveable(editingItemId) {
    mutableStateOf(OrderFlowNumberParser.formatRawEditable(initialCandle.pocPrice))
  }
  var exhaustion by rememberSaveable(editingItemId) { mutableStateOf(initialCandle.exhaustion.orEmpty()) }
  var absorption by rememberSaveable(editingItemId) { mutableStateOf(initialCandle.absorption.orEmpty()) }
  var stackedImbalance by rememberSaveable(editingItemId) {
    mutableStateOf(initialCandle.stackedImbalance.orEmpty())
  }
  var unfinishedAuction by rememberSaveable(editingItemId) {
    mutableStateOf(initialCandle.unfinishedAuction)
  }
  var notes by rememberSaveable(editingItemId) { mutableStateOf(initialCandle.notes.orEmpty()) }

  var showTimePicker by rememberSaveable { mutableStateOf(false) }
  var showParseErrors by rememberSaveable { mutableStateOf(false) }
  var pendingDuplicateMatch by remember {
    mutableStateOf<Pair<TradeFlowItem, FootprintCandleData>?>(null)
  }
  var pendingCandleForSave by remember { mutableStateOf<FootprintCandleData?>(null) }

  val volumeParse = remember(volumeText) { OrderFlowNumberParser.parse(volumeText) }
  val deltaParse = remember(deltaText) { OrderFlowNumberParser.parse(deltaText) }
  val deltaPctParse = remember(deltaPctText) { OrderFlowNumberParser.parse(deltaPctText) }
  val maxDeltaParse = remember(maxDeltaText) { OrderFlowNumberParser.parse(maxDeltaText) }
  val minDeltaParse = remember(minDeltaText) { OrderFlowNumberParser.parse(minDeltaText) }
  val tradesParse = remember(tradesText) { OrderFlowNumberParser.parse(tradesText) }
  val avgSizeParse = remember(avgSizeText) { OrderFlowNumberParser.parse(avgSizeText) }
  val ratioParse = remember(buySellRatioText) { OrderFlowNumberParser.parse(buySellRatioText) }
  val buyVolParse = remember(buyVolumeText) { OrderFlowNumberParser.parse(buyVolumeText) }
  val sellVolParse = remember(sellVolumeText) { OrderFlowNumberParser.parse(sellVolumeText) }
  val cvdShownParse = remember(cvdShownText) { OrderFlowNumberParser.parse(cvdShownText) }
  val oiChangeParse = remember(oiChangeText) { OrderFlowNumberParser.parse(oiChangeText) }
  val pocPriceParse = remember(pocPriceText) { OrderFlowNumberParser.parse(pocPriceText) }

  val suggestedDeltaPct = remember(volumeParse, deltaParse) {
    val v = (volumeParse as? OrderFlowNumberParser.ParseResult.Valid)?.value
    val d = (deltaParse as? OrderFlowNumberParser.ParseResult.Valid)?.value
    OrderFlowNumberParser.suggestDeltaPct(v, d)
  }

  val hasAnyParseError = listOf(
    volumeParse,
    deltaParse,
    deltaPctParse,
    maxDeltaParse,
    minDeltaParse,
    tradesParse,
    avgSizeParse,
    ratioParse,
    buyVolParse,
    sellVolParse,
    cvdShownParse,
    oiChangeParse,
    pocPriceParse,
  ).any { it is OrderFlowNumberParser.ParseResult.Invalid }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .imePadding()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 8.dp)
        .testTag("of_fp_candle_sheet"),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = stringResource(
            if (editingItemId == null) R.string.of_fp_sheet_add_title else R.string.of_fp_sheet_edit_title,
          ),
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
          color = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.weight(1f),
        )
        if (onDelete != null) {
          IconButton(
            onClick = onDelete,
            modifier = Modifier.testTag("of_fp_delete_candle_button"),
          ) {
            Icon(
              imageVector = Icons.Outlined.DeleteOutline,
              contentDescription = stringResource(R.string.action_delete),
              tint = MaterialTheme.colorScheme.error,
            )
          }
        }
      }

      if (isEditingAiDraft) {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          color = MaterialTheme.colorScheme.secondaryContainer,
          shape = MaterialTheme.shapes.small,
        ) {
          Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            Text(
              text = stringResource(R.string.of_fp_ai_edited_becomes_user),
              style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
              color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            if (!initialCandle.aiConflictNote.isNullOrBlank()) {
              Text(
                text = initialCandle.aiConflictNote,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
              )
            }
          }
        }
      }

      // Candle timestamp picker + quick actions
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .clip(MaterialTheme.shapes.small)
          .clickable { showTimePicker = true }
          .testTag("of_fp_candle_time_row"),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .padding(start = 12.dp, end = if (timeMillis != null) 4.dp else 12.dp, top = 8.dp, bottom = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = Icons.Outlined.Schedule,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = stringResource(R.string.of_fp_field_time, chartTimezone),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = timeMillis?.let {
                TradeSessionClassifier.formatDateTimeCompactInZone(it, chartTimezone)
              } ?: stringResource(R.string.trade_time_not_set),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
          if (timeMillis != null) {
            IconButton(onClick = { timeMillis = null }) {
              Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = stringResource(R.string.trade_clear_entry_time_cd),
              )
            }
          } else {
            Text(
              text = stringResource(R.string.trade_time_set_button),
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }

      if (entryTimeMillis != null) {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          TextButton(
            onClick = { timeMillis = entryTimeMillis },
            modifier = Modifier.defaultMinSize(minHeight = 40.dp),
          ) {
            Text(text = stringResource(R.string.of_fp_use_entry_time))
          }
        }
      }

      OutlinedTextField(
        value = label,
        onValueChange = { label = it },
        label = { Text(text = stringResource(R.string.of_fp_field_label)) },
        placeholder = { Text(text = stringResource(R.string.of_fp_field_label_hint)) },
        singleLine = true,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("of_fp_candle_label_input"),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        FlowNumericTextField(
          value = volumeText,
          onValueChange = {
            volumeEdited = true
            volumeText = it
          },
          label = stringResource(R.string.of_fp_field_volume),
          placeholder = stringResource(R.string.of_fp_number_hint),
          parseResult = volumeParse,
          forceShowError = showParseErrors,
          modifier = Modifier
            .weight(1f)
            .testTag("of_fp_candle_volume_input"),
        )
        FlowNumericTextField(
          value = deltaText,
          onValueChange = { deltaText = it },
          label = stringResource(R.string.of_fp_field_delta),
          placeholder = stringResource(R.string.of_fp_number_hint),
          parseResult = deltaParse,
          forceShowError = showParseErrors,
          modifier = Modifier
            .weight(1f)
            .testTag("of_fp_candle_delta_input"),
        )
      }

      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        FlowNumericTextField(
          value = deltaPctText,
          onValueChange = { deltaPctText = it },
          label = stringResource(R.string.of_fp_field_delta_pct),
          placeholder = stringResource(R.string.of_fp_number_hint),
          parseResult = deltaPctParse,
          forceShowError = showParseErrors,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("of_fp_candle_delta_pct_input"),
        )
        if (suggestedDeltaPct != null) {
          val suggestedDisplay = OrderFlowNumberParser.formatPercent(suggestedDeltaPct)
          val suggestedEditable = OrderFlowNumberParser.formatRawEditable(suggestedDeltaPct)
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = stringResource(R.string.of_fp_suggested_delta_pct, suggestedDisplay),
              style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.weight(1f),
            )
            TextButton(
              onClick = { deltaPctText = suggestedEditable },
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
              modifier = Modifier
                .defaultMinSize(minHeight = 40.dp)
                .testTag("of_fp_use_suggested_delta_pct"),
            ) {
              Text(text = stringResource(R.string.order_flow_use_suggested))
            }
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        FlowNumericTextField(
          value = maxDeltaText,
          onValueChange = { maxDeltaText = it },
          label = stringResource(R.string.of_fp_field_max_delta),
          parseResult = maxDeltaParse,
          forceShowError = showParseErrors,
          modifier = Modifier
            .weight(1f)
            .testTag("of_fp_candle_max_delta_input"),
        )
        FlowNumericTextField(
          value = minDeltaText,
          onValueChange = { minDeltaText = it },
          label = stringResource(R.string.of_fp_field_min_delta),
          parseResult = minDeltaParse,
          forceShowError = showParseErrors,
          modifier = Modifier
            .weight(1f)
            .testTag("of_fp_candle_min_delta_input"),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        FlowNumericTextField(
          value = tradesText,
          onValueChange = { tradesText = it },
          label = stringResource(R.string.of_fp_field_trades),
          parseResult = tradesParse,
          forceShowError = showParseErrors,
          modifier = Modifier.weight(1f),
        )
        FlowNumericTextField(
          value = avgSizeText,
          onValueChange = { avgSizeText = it },
          label = stringResource(R.string.of_fp_field_avg_size),
          parseResult = avgSizeParse,
          forceShowError = showParseErrors,
          modifier = Modifier.weight(1f),
        )
      }

      FlowNumericTextField(
        value = buySellRatioText,
        onValueChange = { buySellRatioText = it },
        label = stringResource(R.string.of_fp_field_buy_sell_ratio),
        parseResult = ratioParse,
        forceShowError = showParseErrors,
        modifier = Modifier.fillMaxWidth(),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        FlowNumericTextField(
          value = buyVolumeText,
          onValueChange = { buyVolumeText = it },
          label = stringResource(R.string.of_fp_field_buy_volume),
          parseResult = buyVolParse,
          forceShowError = showParseErrors,
          modifier = Modifier.weight(1f),
        )
        FlowNumericTextField(
          value = sellVolumeText,
          onValueChange = { sellVolumeText = it },
          label = stringResource(R.string.of_fp_field_sell_volume),
          parseResult = sellVolParse,
          forceShowError = showParseErrors,
          modifier = Modifier.weight(1f),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        FlowNumericTextField(
          value = cvdShownText,
          onValueChange = { cvdShownText = it },
          label = stringResource(R.string.of_fp_field_cvd_shown),
          parseResult = cvdShownParse,
          forceShowError = showParseErrors,
          modifier = Modifier
            .weight(1f)
            .testTag("of_fp_candle_cvd_shown_input"),
        )
        FlowNumericTextField(
          value = oiChangeText,
          onValueChange = { oiChangeText = it },
          label = stringResource(R.string.of_fp_field_oi_change),
          parseResult = oiChangeParse,
          forceShowError = showParseErrors,
          modifier = Modifier.weight(1f),
        )
      }

      FlowNumericTextField(
        value = pocPriceText,
        onValueChange = { pocPriceText = it },
        label = stringResource(R.string.of_fp_field_poc_price),
        parseResult = pocPriceParse,
        forceShowError = showParseErrors,
        modifier = Modifier.fillMaxWidth(),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = exhaustion,
          onValueChange = { exhaustion = it },
          label = { Text(text = stringResource(R.string.of_fp_field_exhaustion)) },
          singleLine = true,
          modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
          value = absorption,
          onValueChange = { absorption = it },
          label = { Text(text = stringResource(R.string.of_fp_field_absorption)) },
          singleLine = true,
          modifier = Modifier.weight(1f),
        )
      }

      OutlinedTextField(
        value = stackedImbalance,
        onValueChange = { stackedImbalance = it },
        label = { Text(text = stringResource(R.string.of_fp_field_stacked_imbalance)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )

      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = stringResource(R.string.of_fp_field_unfinished_auction),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        val uaOptions = listOf(
          null to R.string.order_flow_bool_unset,
          true to R.string.order_flow_bool_yes,
          false to R.string.order_flow_bool_no,
        )
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          uaOptions.forEachIndexed { index, (optionValue, labelRes) ->
            SegmentedButton(
              selected = unfinishedAuction == optionValue,
              onClick = { unfinishedAuction = optionValue },
              shape = SegmentedButtonDefaults.itemShape(index = index, count = uaOptions.size),
              label = {
                Text(
                  text = stringResource(labelRes),
                  maxLines = 1,
                  softWrap = false,
                  overflow = TextOverflow.Ellipsis,
                )
              },
            )
          }
        }
      }

      OutlinedTextField(
        value = notes,
        onValueChange = { notes = it },
        label = { Text(text = stringResource(R.string.of_field_notes)) },
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 76.dp),
      )

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 4.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (onDelete != null) {
          OutlinedButton(
            onClick = onDelete,
            colors = ButtonDefaults.outlinedButtonColors(
              contentColor = MaterialTheme.colorScheme.error,
            ),
            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
          ) {
            Text(text = stringResource(R.string.action_delete))
          }
        }
        Spacer(modifier = Modifier.weight(1f))
        TextButton(
          onClick = onDismiss,
          modifier = Modifier.defaultMinSize(minHeight = 48.dp),
        ) {
          Text(text = stringResource(R.string.action_cancel))
        }
        Button(
          onClick = {
            if (hasAnyParseError) {
              showParseErrors = true
              return@Button
            }
            val parsedVol = volumeParse as? OrderFlowNumberParser.ParseResult.Valid
            val isApprox = if (volumeEdited) {
              parsedVol?.wasRoundedUnit ?: false
            } else {
              initialCandle.volumeIsApprox && parsedVol != null
            }
            val candle = FootprintCandleData(
              timeMillis = timeMillis,
              label = label.trim().ifEmpty { null },
              volume = parsedVol?.value,
              volumeIsApprox = isApprox,
              delta = (deltaParse as? OrderFlowNumberParser.ParseResult.Valid)?.value,
              deltaPct = (deltaPctParse as? OrderFlowNumberParser.ParseResult.Valid)?.value,
              maxDelta = (maxDeltaParse as? OrderFlowNumberParser.ParseResult.Valid)?.value,
              minDelta = (minDeltaParse as? OrderFlowNumberParser.ParseResult.Valid)?.value,
              trades = (tradesParse as? OrderFlowNumberParser.ParseResult.Valid)?.value,
              avgSize = (avgSizeParse as? OrderFlowNumberParser.ParseResult.Valid)?.value,
              buySellRatio = (ratioParse as? OrderFlowNumberParser.ParseResult.Valid)?.value,
              buyVolume = (buyVolParse as? OrderFlowNumberParser.ParseResult.Valid)?.value,
              sellVolume = (sellVolParse as? OrderFlowNumberParser.ParseResult.Valid)?.value,
              cvdShown = (cvdShownParse as? OrderFlowNumberParser.ParseResult.Valid)?.value,
              oiChange = (oiChangeParse as? OrderFlowNumberParser.ParseResult.Valid)?.value,
              pocPrice = (pocPriceParse as? OrderFlowNumberParser.ParseResult.Valid)?.value,
              exhaustion = exhaustion.trim().ifEmpty { null },
              absorption = absorption.trim().ifEmpty { null },
              stackedImbalance = stackedImbalance.trim().ifEmpty { null },
              unfinishedAuction = unfinishedAuction,
              notes = notes.trim().ifEmpty { null },
            )
            val duplicate = if (timeMillis != null) {
              existingCandles.firstOrNull { (existingItem, existingCandle) ->
                existingItem.id != editingItemId && existingCandle.timeMillis == timeMillis
              }
            } else {
              null
            }
            if (duplicate != null) {
              pendingCandleForSave = candle
              pendingDuplicateMatch = duplicate
            } else {
              onSave(candle, null)
            }
          },
          modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .testTag("of_fp_save_candle_button"),
        ) {
          Text(text = stringResource(R.string.new_entry_save))
        }
      }
    }
  }

  if (showTimePicker) {
    val defaultInitial = timeMillis
      ?: entryTimeMillis
      ?: defaultMillisForZoneDate(tradeDateMillis, chartTimezone)
    ChartZoneDateTimePickerDialog(
      title = stringResource(R.string.of_fp_field_time, chartTimezone),
      timezoneId = chartTimezone,
      initialMillis = defaultInitial,
      onDismiss = { showTimePicker = false },
      onConfirm = { picked ->
        showTimePicker = false
        timeMillis = picked
      },
    )
  }

  val duplicateMatch = pendingDuplicateMatch
  val candidateCandle = pendingCandleForSave
  if (duplicateMatch != null && candidateCandle != null) {
    val canKeepBoth = editingItemId != null || existingCandles.size < MAX_FOOTPRINT_CANDLES_PER_TRADE
    val formattedTime = duplicateMatch.second.timeMillis?.let {
      TradeSessionClassifier.formatDateTimeCompactInZone(it, chartTimezone)
    } ?: ""
    AlertDialog(
      onDismissRequest = {
        pendingDuplicateMatch = null
        pendingCandleForSave = null
      },
      title = { Text(text = stringResource(R.string.of_fp_duplicate_time_title)) },
      text = { Text(text = stringResource(R.string.of_fp_duplicate_time_body, formattedTime)) },
      confirmButton = {
        Button(
          onClick = {
            pendingDuplicateMatch = null
            pendingCandleForSave = null
            onSave(candidateCandle, duplicateMatch.first.id)
          },
          modifier = Modifier.testTag("of_fp_duplicate_replace_button"),
        ) {
          Text(text = stringResource(R.string.of_fp_duplicate_replace))
        }
      },
      dismissButton = {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          TextButton(
            onClick = {
              pendingDuplicateMatch = null
              pendingCandleForSave = null
            },
          ) {
            Text(text = stringResource(R.string.action_cancel))
          }
          if (canKeepBoth) {
            TextButton(
              onClick = {
                pendingDuplicateMatch = null
                pendingCandleForSave = null
                onSave(candidateCandle, null)
              },
              modifier = Modifier.testTag("of_fp_duplicate_keep_both_button"),
            ) {
              Text(text = stringResource(R.string.of_fp_duplicate_keep_both))
            }
          }
        }
      },
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChartTimezonePickerDialog(
  currentTimezone: String,
  onDismiss: () -> Unit,
  onConfirm: (String) -> Unit,
) {
  var customInput by rememberSaveable(currentTimezone) { mutableStateOf(currentTimezone) }
  var showInvalidError by rememberSaveable { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(text = stringResource(R.string.of_fp_chart_timezone_dialog_title)) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          CHART_TIMEZONE_PRESETS.forEach { preset ->
            FilterChip(
              selected = customInput.trim().equals(preset, ignoreCase = true),
              onClick = {
                customInput = preset
                showInvalidError = false
              },
              label = { Text(text = preset) },
            )
          }
        }

        OutlinedTextField(
          value = customInput,
          onValueChange = {
            customInput = it
            showInvalidError = false
          },
          label = { Text(text = stringResource(R.string.of_fp_chart_timezone_custom_label)) },
          isError = showInvalidError,
          supportingText = if (showInvalidError) {
            { Text(text = stringResource(R.string.of_fp_chart_timezone_invalid)) }
          } else {
            null
          },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val candidate = customInput.trim().ifEmpty { DEFAULT_CHART_TIMEZONE }
          val sanitized = TradeSessionClassifier.sanitizeZoneId(candidate)
          val valid = sanitized.equals(candidate, ignoreCase = true) ||
            candidate.equals("UTC", ignoreCase = true) ||
            candidate.equals("GMT", ignoreCase = true)
          if (!valid && candidate != DEFAULT_CHART_TIMEZONE) {
            showInvalidError = true
          } else {
            onConfirm(sanitized)
          }
        },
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
}

@Composable
internal fun FlowNumericTextField(
  value: String,
  onValueChange: (String) -> Unit,
  label: String?,
  parseResult: OrderFlowNumberParser.ParseResult,
  modifier: Modifier = Modifier,
  placeholder: String? = null,
  forceShowError: Boolean = false,
  debounced: Boolean = false,
  resetKey: Any = 0,
) {
  val isInvalid = parseResult is OrderFlowNumberParser.ParseResult.Invalid
  val showError = isInvalid && (value.isNotBlank() || forceShowError)
  val hintState = rememberRejectedCharsHint()
  val labelSlot: (@Composable () -> Unit)? = label?.let { labelText ->
    { Text(text = labelText, maxLines = 1, overflow = TextOverflow.Ellipsis) }
  }
  val supportingSlot: (@Composable () -> Unit)? = when {
    hintState.isVisible -> {
      {
        Text(
          text = stringResource(R.string.numeric_input_hint_numbers_only),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
    showError -> {
      { Text(text = stringResource(R.string.of_fp_invalid_number_error)) }
    }
    else -> null
  }
  if (debounced) {
    DebouncedOutlinedTextField(
      value = value,
      onCommit = onValueChange,
      onRawValueChange = { raw ->
        if (ForgivingNumberParser.sanitize(raw, allowNegative = true, allowSuffixes = true, allowApproxAndPercent = true).hadRejectedChars) {
          hintState.trigger()
        }
      },
      onFocusLost = { text ->
        ForgivingNumberParser.expandSuffixOnBlur(text, allowNegative = true)
      },
      resetKey = resetKey,
      label = labelSlot,
      placeholder = placeholder?.let { hint -> { Text(text = hint) } },
      isError = showError,
      supportingText = supportingSlot,
      singleLine = true,
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
      modifier = modifier,
    )
  } else {
    var isFocused by remember { mutableStateOf(false) }
    OutlinedTextField(
      value = value,
      onValueChange = { raw ->
        if (ForgivingNumberParser.sanitize(raw, allowNegative = true, allowSuffixes = true, allowApproxAndPercent = true).hadRejectedChars) {
          hintState.trigger()
        }
        onValueChange(raw)
      },
      label = labelSlot,
      placeholder = placeholder?.let { hint -> { Text(text = hint) } },
      isError = showError,
      supportingText = supportingSlot,
      singleLine = true,
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
      modifier = modifier.onFocusChanged { focusState ->
        val nowFocused = focusState.isFocused
        if (isFocused && !nowFocused) {
          val expanded = ForgivingNumberParser.expandSuffixOnBlur(value, allowNegative = true)
          if (expanded != value) {
            onValueChange(expanded)
          }
        }
        isFocused = nowFocused
      },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ChartZoneDateTimePickerDialog(
  title: String,
  timezoneId: String,
  initialMillis: Long,
  onDismiss: () -> Unit,
  onConfirm: (Long) -> Unit,
) {
  val initialParts = remember(initialMillis, timezoneId) {
    TradeSessionClassifier.toZoneParts(initialMillis, timezoneId)
  }
  var utcDateMillis by rememberSaveable(initialMillis, timezoneId) {
    mutableLongStateOf(TradeSessionClassifier.zoneMillisToUtcPickerMillis(initialMillis, timezoneId))
  }
  var hour by rememberSaveable(initialMillis, timezoneId) { mutableIntStateOf(initialParts.hour) }
  var minute by rememberSaveable(initialMillis, timezoneId) { mutableIntStateOf(initialParts.minute) }
  var pickingDate by rememberSaveable { mutableStateOf(false) }
  var pickingTime by rememberSaveable { mutableStateOf(false) }

  val previewMillis = TradeSessionClassifier.utcPickerDateWithZoneTime(
    utcDateMillis = utcDateMillis,
    hour = hour,
    minute = minute,
    zoneId = timezoneId,
  )

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(text = title) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
              text = TradeSessionClassifier.formatDateInZone(previewMillis, timezoneId),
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
              text = TradeSessionClassifier.formatMinuteOfDay((hour * 60) + minute),
              style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
            )
          }
          OutlinedButton(onClick = { pickingTime = true }) {
            Text(text = stringResource(R.string.settings_reminder_change_time))
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(previewMillis) },
        modifier = Modifier.testTag("of_fp_datetime_apply_button"),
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
            text = stringResource(R.string.trade_picker_time_label),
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

internal fun defaultMillisForZoneDate(tradeDateMillis: Long, timezoneId: String): Long {
  val dateParts = TradeSessionClassifier.toKarachiParts(tradeDateMillis)
  val nowParts = TradeSessionClassifier.toZoneParts(System.currentTimeMillis(), timezoneId)
  return TradeSessionClassifier.fromZoneParts(
    year = dateParts.year,
    month = dateParts.month,
    dayOfMonth = dateParts.dayOfMonth,
    hour = nowParts.hour,
    minute = nowParts.minute,
    zoneId = timezoneId,
  )
}
