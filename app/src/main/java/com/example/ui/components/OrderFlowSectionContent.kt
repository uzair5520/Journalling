package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.remote.AutofillCvdShownDto
import com.example.model.AutofillTimestampCollision
import com.example.model.BookEventData
import com.example.model.ForgivingNumberParser
import com.example.model.BuiltInObservationField
import com.example.model.CvdPointData
import com.example.model.CvdSeriesCalculator
import com.example.model.FootprintCandleData
import com.example.model.LiquidityLevelData
import com.example.model.LiquidityLevelType
import com.example.model.LiquiditySnapshotData
import com.example.model.LiquiditySnapshotDraft
import com.example.model.LiquiditySnapshotHelpers
import com.example.model.LiquiditySummary
import com.example.model.ObservationFieldDef
import com.example.model.ObservationKind
import com.example.model.ObservationSection
import com.example.model.ObservationValueType
import com.example.model.OrderFlowFieldCatalog
import com.example.model.OrderFlowInputValue
import com.example.model.TradeFlowItem
import com.example.model.TradeFlowSource
import com.example.model.TradePhoto
import com.example.model.TradePhotoCategory
import com.example.model.TradeSessionClassifier
import com.example.ui.FootprintAutofillErrorKind
import java.math.BigDecimal

@Composable
fun OrderFlowSectionContent(
  valuesByKey: Map<String, OrderFlowInputValue>,
  customFieldDefs: List<ObservationFieldDef>,
  flowItems: List<TradeFlowItem>,
  cvdSeries: List<CvdSeriesCalculator.CvdChartPoint>,
  liquiditySummary: LiquiditySummary,
  entryPrice: BigDecimal?,
  stopLoss: BigDecimal?,
  takeProfit: BigDecimal?,
  tradeDateMillis: Long,
  entryTimeMillis: Long?,
  exitTimeMillis: Long? = null,
  tradePhotos: List<TradePhoto> = emptyList(),
  bookmapDomPhotos: List<TradePhoto> = emptyList(),
  isCvdEntryOverridden: Boolean,
  isCvdExitOverridden: Boolean,
  isCvdDirectionOverridden: Boolean,
  isReadingFootprintChart: Boolean = false,
  footprintAutofillError: FootprintAutofillErrorKind? = null,
  aiDraftOrderFlowKeys: Set<String> = emptySet(),
  aiAutofillWarnings: List<String> = emptyList(),
  aiAutofillCvdShown: List<AutofillCvdShownDto> = emptyList(),
  pendingTimestampConflicts: List<AutofillTimestampCollision> = emptyList(),
  isReadingLiquidityChart: Boolean = false,
  liquidityAutofillError: FootprintAutofillErrorKind? = null,
  liquiditySnapshotDrafts: List<LiquiditySnapshotDraft> = emptyList(),
  liquidityAutofillWarnings: List<String> = emptyList(),
  liquidityReferenceLastPrice: BigDecimal? = null,
  tradeInstrument: String = "",
  includedMismatchedLevelIds: Set<String> = emptySet(),
  formResetKey: Any,
  onFieldTextChange: (String, String) -> Unit,
  onFieldBoolChange: (String, Boolean?) -> Unit,
  onOpenAddFieldDialog: (ObservationSection) -> Unit,
  onMoveCustomField: (ObservationSection, String, Boolean) -> Unit,
  onRenameCustomField: (ObservationFieldDef) -> Unit,
  onHideCustomField: (String) -> Unit,
  onSaveFootprintCandle: (String?, FootprintCandleData, String?) -> Unit,
  onDeleteFootprintCandle: (String) -> Unit,
  onCandleLimitReached: () -> Unit,
  onRetryFootprintAutofill: () -> Unit = {},
  onAcceptAllAiDrafts: () -> Unit = {},
  onAcceptSelectedAiDrafts: (Set<String>, Boolean) -> Unit = { _, _ -> },
  onDiscardAiDrafts: () -> Unit = {},
  onResolveTimestampConflictReplace: (String) -> Unit = {},
  onResolveTimestampConflictKeepBoth: (String) -> Unit = {},
  onResolveTimestampConflictSkip: (String) -> Unit = {},
  onResetCvdEntryAuto: () -> Unit,
  onResetCvdExitAuto: () -> Unit,
  onResetCvdDirectionAuto: () -> Unit,
  onSaveCvdPoint: (String?, CvdPointData) -> Unit,
  onDeleteCvdPoint: (String) -> Unit,
  onSaveLiquidityLevel: (String?, LiquidityLevelData) -> Unit,
  onDeleteLiquidityLevel: (String) -> Unit,
  onToggleIncludeMismatchedLevel: (String) -> Unit = {},
  onLiquidityLimitReached: () -> Unit,
  onRetryLiquidityAutofill: () -> Unit = {},
  onAcceptAllLiquidityAiDrafts: () -> Unit = {},
  onAcceptSelectedLiquidityAiDrafts: (Set<String>, Boolean) -> Unit = { _, _ -> },
  onDiscardLiquidityAiDrafts: () -> Unit = {},
  onAcceptLiquiditySnapshot: (String) -> Unit = {},
  onAppendLiquiditySnapshot: (String) -> Unit = {},
  onDismissLiquiditySnapshot: (String) -> Unit = {},
  onDeleteLiquiditySnapshot: (String) -> Unit = {},
  onSaveBookEvent: (String?, BookEventData) -> Unit = { _, _ -> },
  onDeleteBookEvent: (String) -> Unit = {},
  onBookEventLimitReached: () -> Unit = {},
  onSavePhotoAnnotations: (String, String) -> Unit = { _, _ -> },
) {
  val customBySection = remember(customFieldDefs) {
    customFieldDefs.groupBy { it.section }
  }
  val footprintCandles = remember(flowItems) {
    TradeFlowItem.sortFootprintCandles(flowItems)
  }
  val manualCvdPoints = remember(flowItems) {
    TradeFlowItem.sortCvdPoints(flowItems)
  }
  val liquidityLevels = remember(flowItems) {
    TradeFlowItem.sortLiquidityLevels(flowItems)
  }
  val restingWalls = remember(liquidityLevels) {
    liquidityLevels.filter { it.second.levelType == LiquidityLevelType.RESTING_WALL }
  }
  val bookEvents = remember(flowItems) {
    TradeFlowItem.sortBookEvents(flowItems)
  }
  val allLiquiditySnapshots = remember(flowItems) {
    TradeFlowItem.sortLiquiditySnapshots(flowItems)
  }
  val (bookmapSnapshots, liquidationSnapshots) = remember(allLiquiditySnapshots) {
    allLiquiditySnapshots.partition { (_, snapshot) ->
      LiquiditySnapshotHelpers.isBookmapChartType(snapshot.chartType)
    }
  }
  val (bookmapSnapshotDrafts, liquidationSnapshotDrafts) = remember(liquiditySnapshotDrafts) {
    liquiditySnapshotDrafts.partition { draft ->
      LiquiditySnapshotHelpers.isBookmapChartType(draft.snapshot.chartType)
    }
  }
  val chartTimezone = remember(valuesByKey[OrderFlowFieldCatalog.KEY_FOOTPRINT_CHART_TIMEZONE]?.textValue) {
    TradeSessionClassifier.sanitizeZoneId(
      valuesByKey[OrderFlowFieldCatalog.KEY_FOOTPRINT_CHART_TIMEZONE]?.textValue,
    )
  }
  val footprintDraftKeys = remember(aiDraftOrderFlowKeys) {
    aiDraftOrderFlowKeys.filter { OrderFlowFieldCatalog.isFootprintDraftKey(it) }.toSet()
  }
  val liquidityDraftKeys = remember(aiDraftOrderFlowKeys) {
    aiDraftOrderFlowKeys.filter { OrderFlowFieldCatalog.isBookmapDraftKey(it) }.toSet()
  }
  val bookmapEventsCount = remember(bookEvents) {
    bookEvents.count { it.first.source != TradeFlowSource.AI_DRAFT }
  }
  val bookmapWallsCount = remember(restingWalls) {
    restingWalls.count { it.first.source != TradeFlowSource.AI_DRAFT }
  }
  val bookmapSnapshotsCount = bookmapSnapshots.size
  val footprintPhotos = remember(tradePhotos) {
    tradePhotos.filter { !it.isDeleted && it.category == TradePhotoCategory.FOOTPRINT }
  }
  val cvdDeltaPhotos = remember(tradePhotos) {
    tradePhotos.filter {
      !it.isDeleted && (it.category == TradePhotoCategory.CVD || it.category == TradePhotoCategory.DELTA)
    }
  }
  val volumeProfilePhotos = remember(tradePhotos) {
    tradePhotos.filter { !it.isDeleted && it.category == TradePhotoCategory.VOLUME_PROFILE }
  }
  val liquidityHeatmapPhotos = remember(tradePhotos) {
    tradePhotos.filter { !it.isDeleted && it.category == TradePhotoCategory.LIQUIDITY_HEATMAP }
  }

  Column(
    modifier = Modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    ObservationSection.entries.forEach { section ->
      val builtIns = OrderFlowFieldCatalog.builtInBySection[section].orEmpty()
      val customs = customBySection[section].orEmpty()
      val flowItemCount = when (section) {
        ObservationSection.FOOTPRINT -> footprintCandles.count { it.first.source != TradeFlowSource.AI_DRAFT }
        ObservationSection.CVD -> manualCvdPoints.count { it.first.source != TradeFlowSource.AI_DRAFT }
        ObservationSection.LIQUIDITY -> {
          liquidityLevels.count { it.first.source != TradeFlowSource.AI_DRAFT } + liquidationSnapshots.size
        }
        ObservationSection.BOOKMAP -> bookmapEventsCount + bookmapSnapshotsCount
        else -> 0
      }
      val filledCount = remember(valuesByKey, builtIns, customs, flowItemCount, aiDraftOrderFlowKeys) {
        builtIns.count { field ->
          field.key !in aiDraftOrderFlowKeys &&
            !(valuesByKey[field.key] ?: OrderFlowInputValue()).isEmptyFor(field.valueType)
        } + customs.count { def ->
          def.key !in aiDraftOrderFlowKeys &&
            !(valuesByKey[def.key] ?: OrderFlowInputValue()).isEmptyFor(def.valueType)
        } + flowItemCount
      }

      OrderFlowSubSectionCard(
        section = section,
        filledCount = filledCount,
        builtInFields = builtIns,
        customFields = customs,
        valuesByKey = valuesByKey,
        footprintCandles = footprintCandles,
        manualCvdPoints = manualCvdPoints,
        cvdSeries = cvdSeries,
        liquidityLevels = liquidityLevels,
        restingWalls = restingWalls,
        bookEvents = bookEvents,
        liquidationSnapshots = liquidationSnapshots,
        bookmapSnapshots = bookmapSnapshots,
        bookmapEventsCount = bookmapEventsCount,
        bookmapWallsCount = bookmapWallsCount,
        bookmapSnapshotsCount = bookmapSnapshotsCount,
        liquiditySummary = liquiditySummary,
        entryPrice = entryPrice,
        stopLoss = stopLoss,
        takeProfit = takeProfit,
        chartTimezone = chartTimezone,
        tradeDateMillis = tradeDateMillis,
        entryTimeMillis = entryTimeMillis,
        exitTimeMillis = exitTimeMillis,
        footprintPhotos = footprintPhotos,
        cvdDeltaPhotos = cvdDeltaPhotos,
        volumeProfilePhotos = volumeProfilePhotos,
        liquidityHeatmapPhotos = liquidityHeatmapPhotos,
        bookmapDomPhotos = bookmapDomPhotos,
        aiDraftOrderFlowKeys = aiDraftOrderFlowKeys,
        isCvdEntryOverridden = isCvdEntryOverridden,
        isCvdExitOverridden = isCvdExitOverridden,
        isCvdDirectionOverridden = isCvdDirectionOverridden,
        isReadingFootprintChart = isReadingFootprintChart,
        footprintAutofillError = footprintAutofillError,
        footprintDraftKeys = footprintDraftKeys,
        aiAutofillWarnings = aiAutofillWarnings,
        aiAutofillCvdShown = aiAutofillCvdShown,
        pendingTimestampConflicts = pendingTimestampConflicts,
        isReadingLiquidityChart = isReadingLiquidityChart,
        liquidityAutofillError = liquidityAutofillError,
        liquidityDraftKeys = liquidityDraftKeys,
        liquidationSnapshotDrafts = liquidationSnapshotDrafts,
        bookmapSnapshotDrafts = bookmapSnapshotDrafts,
        liquidityAutofillWarnings = liquidityAutofillWarnings,
        liquidityReferenceLastPrice = liquidityReferenceLastPrice,
        tradeInstrument = tradeInstrument,
        includedMismatchedLevelIds = includedMismatchedLevelIds,
        formResetKey = formResetKey,
        onFieldTextChange = onFieldTextChange,
        onFieldBoolChange = onFieldBoolChange,
        onOpenAddFieldDialog = { onOpenAddFieldDialog(section) },
        onMoveCustomField = { id, moveUp -> onMoveCustomField(section, id, moveUp) },
        onRenameCustomField = onRenameCustomField,
        onHideCustomField = onHideCustomField,
        onSaveFootprintCandle = onSaveFootprintCandle,
        onDeleteFootprintCandle = onDeleteFootprintCandle,
        onCandleLimitReached = onCandleLimitReached,
        onRetryFootprintAutofill = onRetryFootprintAutofill,
        onAcceptAllAiDrafts = onAcceptAllAiDrafts,
        onAcceptSelectedAiDrafts = onAcceptSelectedAiDrafts,
        onDiscardAiDrafts = onDiscardAiDrafts,
        onResolveTimestampConflictReplace = onResolveTimestampConflictReplace,
        onResolveTimestampConflictKeepBoth = onResolveTimestampConflictKeepBoth,
        onResolveTimestampConflictSkip = onResolveTimestampConflictSkip,
        onResetCvdEntryAuto = onResetCvdEntryAuto,
        onResetCvdExitAuto = onResetCvdExitAuto,
        onResetCvdDirectionAuto = onResetCvdDirectionAuto,
        onSaveCvdPoint = onSaveCvdPoint,
        onDeleteCvdPoint = onDeleteCvdPoint,
        onSaveLiquidityLevel = onSaveLiquidityLevel,
        onDeleteLiquidityLevel = onDeleteLiquidityLevel,
        onToggleIncludeMismatchedLevel = onToggleIncludeMismatchedLevel,
        onLiquidityLimitReached = onLiquidityLimitReached,
        onRetryLiquidityAutofill = onRetryLiquidityAutofill,
        onAcceptAllLiquidityAiDrafts = onAcceptAllLiquidityAiDrafts,
        onAcceptSelectedLiquidityAiDrafts = onAcceptSelectedLiquidityAiDrafts,
        onDiscardLiquidityAiDrafts = onDiscardLiquidityAiDrafts,
        onAcceptLiquiditySnapshot = onAcceptLiquiditySnapshot,
        onAppendLiquiditySnapshot = onAppendLiquiditySnapshot,
        onDismissLiquiditySnapshot = onDismissLiquiditySnapshot,
        onDeleteLiquiditySnapshot = onDeleteLiquiditySnapshot,
        onSaveBookEvent = onSaveBookEvent,
        onDeleteBookEvent = onDeleteBookEvent,
        onBookEventLimitReached = onBookEventLimitReached,
        onSavePhotoAnnotations = onSavePhotoAnnotations,
      )
    }
  }
}

@Composable
private fun OrderFlowSubSectionCard(
  section: ObservationSection,
  filledCount: Int,
  builtInFields: List<BuiltInObservationField>,
  customFields: List<ObservationFieldDef>,
  valuesByKey: Map<String, OrderFlowInputValue>,
  footprintCandles: List<Pair<TradeFlowItem, FootprintCandleData>>,
  manualCvdPoints: List<Pair<TradeFlowItem, CvdPointData>>,
  cvdSeries: List<CvdSeriesCalculator.CvdChartPoint>,
  liquidityLevels: List<Pair<TradeFlowItem, LiquidityLevelData>>,
  restingWalls: List<Pair<TradeFlowItem, LiquidityLevelData>>,
  bookEvents: List<Pair<TradeFlowItem, BookEventData>>,
  liquidationSnapshots: List<Pair<TradeFlowItem, LiquiditySnapshotData>>,
  bookmapSnapshots: List<Pair<TradeFlowItem, LiquiditySnapshotData>>,
  bookmapEventsCount: Int,
  bookmapWallsCount: Int,
  bookmapSnapshotsCount: Int,
  liquiditySummary: LiquiditySummary,
  entryPrice: BigDecimal?,
  stopLoss: BigDecimal?,
  takeProfit: BigDecimal?,
  chartTimezone: String,
  tradeDateMillis: Long,
  entryTimeMillis: Long?,
  exitTimeMillis: Long?,
  footprintPhotos: List<TradePhoto>,
  cvdDeltaPhotos: List<TradePhoto>,
  volumeProfilePhotos: List<TradePhoto>,
  liquidityHeatmapPhotos: List<TradePhoto>,
  bookmapDomPhotos: List<TradePhoto>,
  aiDraftOrderFlowKeys: Set<String>,
  isCvdEntryOverridden: Boolean,
  isCvdExitOverridden: Boolean,
  isCvdDirectionOverridden: Boolean,
  isReadingFootprintChart: Boolean,
  footprintAutofillError: FootprintAutofillErrorKind?,
  footprintDraftKeys: Set<String>,
  aiAutofillWarnings: List<String>,
  aiAutofillCvdShown: List<AutofillCvdShownDto>,
  pendingTimestampConflicts: List<AutofillTimestampCollision>,
  isReadingLiquidityChart: Boolean,
  liquidityAutofillError: FootprintAutofillErrorKind?,
  liquidityDraftKeys: Set<String>,
  liquidationSnapshotDrafts: List<LiquiditySnapshotDraft>,
  bookmapSnapshotDrafts: List<LiquiditySnapshotDraft>,
  liquidityAutofillWarnings: List<String>,
  liquidityReferenceLastPrice: BigDecimal?,
  tradeInstrument: String,
  includedMismatchedLevelIds: Set<String>,
  formResetKey: Any,
  onFieldTextChange: (String, String) -> Unit,
  onFieldBoolChange: (String, Boolean?) -> Unit,
  onOpenAddFieldDialog: () -> Unit,
  onMoveCustomField: (String, Boolean) -> Unit,
  onRenameCustomField: (ObservationFieldDef) -> Unit,
  onHideCustomField: (String) -> Unit,
  onSaveFootprintCandle: (String?, FootprintCandleData, String?) -> Unit,
  onDeleteFootprintCandle: (String) -> Unit,
  onCandleLimitReached: () -> Unit,
  onRetryFootprintAutofill: () -> Unit,
  onAcceptAllAiDrafts: () -> Unit,
  onAcceptSelectedAiDrafts: (Set<String>, Boolean) -> Unit,
  onDiscardAiDrafts: () -> Unit,
  onResolveTimestampConflictReplace: (String) -> Unit,
  onResolveTimestampConflictKeepBoth: (String) -> Unit,
  onResolveTimestampConflictSkip: (String) -> Unit,
  onResetCvdEntryAuto: () -> Unit,
  onResetCvdExitAuto: () -> Unit,
  onResetCvdDirectionAuto: () -> Unit,
  onSaveCvdPoint: (String?, CvdPointData) -> Unit,
  onDeleteCvdPoint: (String) -> Unit,
  onSaveLiquidityLevel: (String?, LiquidityLevelData) -> Unit,
  onDeleteLiquidityLevel: (String) -> Unit,
  onToggleIncludeMismatchedLevel: (String) -> Unit,
  onLiquidityLimitReached: () -> Unit,
  onRetryLiquidityAutofill: () -> Unit,
  onAcceptAllLiquidityAiDrafts: () -> Unit,
  onAcceptSelectedLiquidityAiDrafts: (Set<String>, Boolean) -> Unit,
  onDiscardLiquidityAiDrafts: () -> Unit,
  onAcceptLiquiditySnapshot: (String) -> Unit,
  onAppendLiquiditySnapshot: (String) -> Unit,
  onDismissLiquiditySnapshot: (String) -> Unit,
  onDeleteLiquiditySnapshot: (String) -> Unit,
  onSaveBookEvent: (String?, BookEventData) -> Unit,
  onDeleteBookEvent: (String) -> Unit,
  onBookEventLimitReached: () -> Unit,
  onSavePhotoAnnotations: (String, String) -> Unit,
) {
  val isInterpretation = section.defaultKind == ObservationKind.INTERPRETATION
  var expanded by rememberSaveable(section.name) {
    mutableStateOf(section != ObservationSection.BOOKMAP)
  }
  var editExpanded by rememberSaveable(section.name) {
    mutableStateOf(false)
  }
  val chevronRotation by animateFloatAsState(
    targetValue = if (expanded) 180f else 0f,
    animationSpec = tween(durationMillis = 180),
    label = "of_subsection_chevron_${section.name}",
  )

  val containerColor = if (isInterpretation) {
    lerp(MaterialTheme.colorScheme.surfaceContainer, MaterialTheme.colorScheme.tertiary, 0.10f)
  } else {
    MaterialTheme.colorScheme.surfaceContainer
  }
  val borderStroke = if (isInterpretation) {
    BorderStroke(1.5.dp, MaterialTheme.colorScheme.tertiary)
  } else {
    BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
  }
  val dividerColor = if (isInterpretation) {
    lerp(MaterialTheme.colorScheme.surfaceContainer, MaterialTheme.colorScheme.tertiary, 0.35f)
  } else {
    MaterialTheme.colorScheme.outlineVariant
  }

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("order_flow_section_${section.name.lowercase()}"),
    color = containerColor,
    shape = MaterialTheme.shapes.medium,
    border = borderStroke,
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .defaultMinSize(minHeight = 52.dp)
          .clickable { expanded = !expanded }
          .padding(horizontal = 14.dp, vertical = 10.dp)
          .testTag("order_flow_subsection_header_${section.name.lowercase()}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Text(
            text = "${section.letterCode} · ${stringResource(section.labelRes)}",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
          )
          if (isInterpretation) {
            Text(
              text = stringResource(R.string.order_flow_interpretation_hint),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          } else if (section == ObservationSection.BOOKMAP && !expanded) {
            Text(
              text = stringResource(
                R.string.of_bm_header_counts,
                bookmapEventsCount,
                bookmapWallsCount,
                bookmapSnapshotsCount,
              ),
              style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.testTag("of_bm_collapsed_counts"),
            )
          }
        }

        if (filledCount > 0) {
          Text(
            text = filledCount.toString(),
            style = MaterialTheme.typography.labelMedium.copy(
              fontWeight = FontWeight.SemiBold,
              fontFeatureSettings = "tnum",
            ),
            color = if (isInterpretation) {
              MaterialTheme.colorScheme.tertiary
            } else {
              MaterialTheme.colorScheme.primary
            },
          )
        }

        KindBadge(isInterpretation = isInterpretation)

        Icon(
          imageVector = Icons.Outlined.ExpandMore,
          contentDescription = stringResource(
            if (expanded) R.string.trade_section_collapse_cd else R.string.trade_section_expand_cd,
          ),
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.rotate(chevronRotation),
        )
      }

      if (expanded) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          HorizontalDivider(color = dividerColor)

          val usesVisualSplit = section == ObservationSection.FOOTPRINT ||
            section == ObservationSection.CVD ||
            section == ObservationSection.VOLUME_PROFILE ||
            section == ObservationSection.LIQUIDITY ||
            section == ObservationSection.BOOKMAP

          when (section) {
            ObservationSection.FOOTPRINT -> {
              FootprintVisualDataSplit(
                candles = footprintCandles,
                valuesByKey = valuesByKey,
                chartTimezone = chartTimezone,
                screenshots = footprintPhotos,
                aiDraftOrderFlowKeys = footprintDraftKeys,
                editExpanded = editExpanded,
                onToggleEdit = { editExpanded = !editExpanded },
              )
              if (editExpanded || isReadingFootprintChart || footprintAutofillError != null || pendingTimestampConflicts.isNotEmpty()) {
                FootprintCandlesSection(
                  valuesByKey = valuesByKey,
                  tradeLevelBuiltIns = builtInFields,
                  candles = footprintCandles,
                  tradeDateMillis = tradeDateMillis,
                  entryTimeMillis = entryTimeMillis,
                  isReadingChart = isReadingFootprintChart,
                  autofillError = footprintAutofillError,
                  aiDraftOrderFlowKeys = footprintDraftKeys,
                  aiAutofillWarnings = aiAutofillWarnings,
                  aiAutofillCvdShown = aiAutofillCvdShown,
                  pendingTimestampConflicts = pendingTimestampConflicts,
                  formResetKey = formResetKey,
                  onFieldTextChange = onFieldTextChange,
                  onFieldBoolChange = onFieldBoolChange,
                  onSaveCandle = onSaveFootprintCandle,
                  onDeleteCandle = onDeleteFootprintCandle,
                  onLimitReached = onCandleLimitReached,
                  onRetryAutofill = onRetryFootprintAutofill,
                  onAcceptAllDrafts = onAcceptAllAiDrafts,
                  onAcceptSelectedDrafts = onAcceptSelectedAiDrafts,
                  onDiscardDrafts = onDiscardAiDrafts,
                  onResolveConflictReplace = onResolveTimestampConflictReplace,
                  onResolveConflictKeepBoth = onResolveTimestampConflictKeepBoth,
                  onResolveConflictSkip = onResolveTimestampConflictSkip,
                )
              }
            }
            ObservationSection.CVD -> {
              CvdVisualDataSplit(
                valuesByKey = valuesByKey,
                series = cvdSeries,
                manualPoints = manualCvdPoints,
                screenshots = cvdDeltaPhotos,
                aiDraftOrderFlowKeys = aiDraftOrderFlowKeys,
                editExpanded = editExpanded,
                onToggleEdit = { editExpanded = !editExpanded },
              )
              if (editExpanded) {
                CvdSection(
                  valuesByKey = valuesByKey,
                  series = cvdSeries,
                  manualPoints = manualCvdPoints,
                  chartTimezone = chartTimezone,
                  tradeDateMillis = tradeDateMillis,
                  entryTimeMillis = entryTimeMillis,
                  isEntryOverridden = isCvdEntryOverridden,
                  isExitOverridden = isCvdExitOverridden,
                  isDirectionOverridden = isCvdDirectionOverridden,
                  formResetKey = formResetKey,
                  onFieldTextChange = onFieldTextChange,
                  onFieldBoolChange = onFieldBoolChange,
                  onResetEntryAuto = onResetCvdEntryAuto,
                  onResetExitAuto = onResetCvdExitAuto,
                  onResetDirectionAuto = onResetCvdDirectionAuto,
                  onSaveCvdPoint = onSaveCvdPoint,
                  onDeleteCvdPoint = onDeleteCvdPoint,
                )
              }
            }
            ObservationSection.VOLUME_PROFILE -> {
              VolumeProfileVisualDataSplit(
                valuesByKey = valuesByKey,
                entryPrice = entryPrice,
                stopLoss = stopLoss,
                takeProfit = takeProfit,
                screenshots = volumeProfilePhotos,
                aiDraftOrderFlowKeys = aiDraftOrderFlowKeys,
                editExpanded = editExpanded,
                onToggleEdit = { editExpanded = !editExpanded },
              )
              if (editExpanded) {
                builtInFields.forEach { field ->
                  val currentValue = valuesByKey[field.key] ?: OrderFlowInputValue()
                  val label = stringResource(field.labelRes)
                  OrderFlowFieldControl(
                    fieldKey = field.key,
                    label = label,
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
            ObservationSection.LIQUIDITY -> {
              LiquidityVisualDataSplit(
                levels = liquidityLevels,
                liquiditySummary = liquiditySummary,
                entryPrice = entryPrice,
                stopLoss = stopLoss,
                takeProfit = takeProfit,
                snapshotLastPrice = liquidityReferenceLastPrice,
                tradeInstrument = tradeInstrument,
                includedMismatchedLevelIds = includedMismatchedLevelIds,
                screenshots = liquidityHeatmapPhotos,
                snapshotDraftCount = liquidationSnapshotDrafts.size,
                draftKeyCount = liquidityDraftKeys.size,
                editExpanded = editExpanded,
                onToggleEdit = { editExpanded = !editExpanded },
                onOpenEditor = { editExpanded = true },
              )
              if (editExpanded || isReadingLiquidityChart || liquidityAutofillError != null) {
                LiquiditySection(
                  builtInFields = builtInFields,
                  customFields = customFields,
                  valuesByKey = valuesByKey,
                  levels = liquidityLevels,
                  savedSnapshots = liquidationSnapshots,
                  summary = liquiditySummary,
                  entryPrice = entryPrice,
                  stopLoss = stopLoss,
                  takeProfit = takeProfit,
                  chartTimezone = chartTimezone,
                  tradeDateMillis = tradeDateMillis,
                  entryTimeMillis = entryTimeMillis,
                  isReadingChart = isReadingLiquidityChart,
                  autofillError = liquidityAutofillError,
                  aiDraftOrderFlowKeys = liquidityDraftKeys,
                  liquiditySnapshotDrafts = liquidationSnapshotDrafts,
                  aiAutofillWarnings = liquidityAutofillWarnings,
                  liquidityReferenceLastPrice = liquidityReferenceLastPrice,
                  tradeInstrument = tradeInstrument,
                  includedMismatchedLevelIds = includedMismatchedLevelIds,
                  formResetKey = formResetKey,
                  onFieldTextChange = onFieldTextChange,
                  onFieldBoolChange = onFieldBoolChange,
                  onSaveLevel = onSaveLiquidityLevel,
                  onDeleteLevel = onDeleteLiquidityLevel,
                  onToggleIncludeMismatchedLevel = onToggleIncludeMismatchedLevel,
                  onLimitReached = onLiquidityLimitReached,
                  onMoveCustomField = onMoveCustomField,
                  onRenameCustomField = onRenameCustomField,
                  onHideCustomField = onHideCustomField,
                  onOpenAddCustomField = onOpenAddFieldDialog,
                  onRetryAutofill = onRetryLiquidityAutofill,
                  onAcceptAllDrafts = onAcceptAllLiquidityAiDrafts,
                  onAcceptSelectedDrafts = onAcceptSelectedLiquidityAiDrafts,
                  onDiscardDrafts = onDiscardLiquidityAiDrafts,
                  onAcceptSnapshot = onAcceptLiquiditySnapshot,
                  onAppendSnapshot = onAppendLiquiditySnapshot,
                  onDismissSnapshot = onDismissLiquiditySnapshot,
                  onDeleteSavedSnapshot = onDeleteLiquiditySnapshot,
                )
              }
            }
            ObservationSection.BOOKMAP -> {
              BookmapVisualDataSplit(
                valuesByKey = valuesByKey,
                restingWalls = restingWalls,
                bookEvents = bookEvents,
                entryPrice = entryPrice,
                stopLoss = stopLoss,
                takeProfit = takeProfit,
                screenshots = bookmapDomPhotos,
                snapshotDraftCount = bookmapSnapshotDrafts.size,
                editExpanded = editExpanded,
                onToggleEdit = { editExpanded = !editExpanded },
              )
              if (editExpanded || isReadingLiquidityChart || liquidityAutofillError != null) {
                BookmapSection(
                  builtInFields = builtInFields,
                  valuesByKey = valuesByKey,
                  restingWalls = restingWalls,
                  totalLiquidityLevelsCount = liquidityLevels.size,
                  savedSnapshots = bookmapSnapshots,
                  snapshotDrafts = bookmapSnapshotDrafts,
                  bookEvents = bookEvents,
                  screenshots = bookmapDomPhotos,
                  chartTimezone = chartTimezone,
                  tradeDateMillis = tradeDateMillis,
                  entryTimeMillis = entryTimeMillis,
                  exitTimeMillis = exitTimeMillis,
                  isReadingChart = isReadingLiquidityChart,
                  autofillError = liquidityAutofillError,
                  tradeInstrument = tradeInstrument,
                  includedMismatchedLevelIds = includedMismatchedLevelIds,
                  formResetKey = formResetKey,
                  onFieldTextChange = onFieldTextChange,
                  onFieldBoolChange = onFieldBoolChange,
                  onSaveWall = onSaveLiquidityLevel,
                  onDeleteWall = onDeleteLiquidityLevel,
                  onToggleIncludeMismatchedLevel = onToggleIncludeMismatchedLevel,
                  onLiquidityLimitReached = onLiquidityLimitReached,
                  onSaveBookEvent = onSaveBookEvent,
                  onDeleteBookEvent = onDeleteBookEvent,
                  onBookEventLimitReached = onBookEventLimitReached,
                  onRetryAutofill = onRetryLiquidityAutofill,
                  onAcceptSnapshot = onAcceptLiquiditySnapshot,
                  onAppendSnapshot = onAppendLiquiditySnapshot,
                  onDismissSnapshot = onDismissLiquiditySnapshot,
                  onDeleteSavedSnapshot = onDeleteLiquiditySnapshot,
                  onSavePhotoAnnotations = onSavePhotoAnnotations,
                )
              }
            }
            else -> {
              builtInFields.forEach { field ->
                val currentValue = valuesByKey[field.key] ?: OrderFlowInputValue()
                val label = stringResource(field.labelRes)
                OrderFlowFieldControl(
                  fieldKey = field.key,
                  label = label,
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

          if ((!usesVisualSplit || editExpanded) && section != ObservationSection.LIQUIDITY && customFields.isNotEmpty()) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            customFields.forEachIndexed { index, custom ->
              val currentValue = valuesByKey[custom.key] ?: OrderFlowInputValue()
              val badgeText = when {
                custom.key.startsWith("pack_cg_") -> stringResource(R.string.order_flow_badge_coinglass)
                custom.key.startsWith("pack_bm_") -> stringResource(R.string.order_flow_badge_bookmap)
                else -> stringResource(R.string.order_flow_badge_custom)
              }
              CustomOrderFlowFieldRow(
                fieldDef = custom,
                badgeText = badgeText,
                canMoveUp = index > 0,
                canMoveDown = index < customFields.lastIndex,
                currentValue = currentValue,
                resetKey = formResetKey,
                onTextChange = { text -> onFieldTextChange(custom.key, text) },
                onBoolChange = { bool -> onFieldBoolChange(custom.key, bool) },
                onMoveUp = { onMoveCustomField(custom.id, true) },
                onMoveDown = { onMoveCustomField(custom.id, false) },
                onRename = { onRenameCustomField(custom) },
                onHide = { onHideCustomField(custom.id) },
              )
            }
          }

          if (!usesVisualSplit || editExpanded) {
            OutlinedButton(
              onClick = onOpenAddFieldDialog,
              modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .testTag("add_custom_field_${section.name.lowercase()}"),
            ) {
              Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(text = stringResource(R.string.order_flow_add_custom_field))
            }
          }
        }
      }
    }
  }
}

@Composable
private fun KindBadge(isInterpretation: Boolean) {
  val bg = if (isInterpretation) {
    MaterialTheme.colorScheme.tertiary
  } else {
    MaterialTheme.colorScheme.primaryContainer
  }
  val fg = if (isInterpretation) {
    MaterialTheme.colorScheme.onTertiary
  } else {
    MaterialTheme.colorScheme.onPrimaryContainer
  }
  Surface(
    color = bg,
    shape = RoundedCornerShape(999.dp),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Icon(
        imageVector = if (isInterpretation) Icons.Outlined.Psychology else Icons.Outlined.Visibility,
        contentDescription = null,
        tint = fg,
        modifier = Modifier.size(13.dp),
      )
      Text(
        text = stringResource(
          if (isInterpretation) R.string.order_flow_kind_interpretation else R.string.order_flow_kind_observed,
        ),
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
        color = fg,
      )
    }
  }
}

@Composable
internal fun CustomOrderFlowFieldRow(
  fieldDef: ObservationFieldDef,
  badgeText: String,
  canMoveUp: Boolean,
  canMoveDown: Boolean,
  currentValue: OrderFlowInputValue,
  resetKey: Any = 0,
  onTextChange: (String) -> Unit,
  onBoolChange: (Boolean?) -> Unit,
  onMoveUp: () -> Unit,
  onMoveDown: () -> Unit,
  onRename: () -> Unit,
  onHide: () -> Unit,
) {
  var menuExpanded by remember { mutableStateOf(false) }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("custom_field_row_${fieldDef.key}"),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Surface(
          color = MaterialTheme.colorScheme.secondaryContainer,
          shape = RoundedCornerShape(6.dp),
        ) {
          Text(
            text = badgeText,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
          )
        }
        Text(
          text = fieldDef.label,
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Box {
        IconButton(
          onClick = { menuExpanded = true },
          modifier = Modifier.testTag("custom_field_menu_${fieldDef.key}"),
        ) {
          Icon(
            imageVector = Icons.Outlined.MoreVert,
            contentDescription = stringResource(R.string.order_flow_manage_field_cd, fieldDef.label),
          )
        }
        DropdownMenu(
          expanded = menuExpanded,
          onDismissRequest = { menuExpanded = false },
        ) {
          DropdownMenuItem(
            text = { Text(text = stringResource(R.string.order_flow_action_move_up)) },
            leadingIcon = { Icon(Icons.Outlined.ArrowUpward, contentDescription = null) },
            enabled = canMoveUp,
            onClick = {
              menuExpanded = false
              onMoveUp()
            },
          )
          DropdownMenuItem(
            text = { Text(text = stringResource(R.string.order_flow_action_move_down)) },
            leadingIcon = { Icon(Icons.Outlined.ArrowDownward, contentDescription = null) },
            enabled = canMoveDown,
            onClick = {
              menuExpanded = false
              onMoveDown()
            },
          )
          DropdownMenuItem(
            text = { Text(text = stringResource(R.string.order_flow_action_rename)) },
            leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
            onClick = {
              menuExpanded = false
              onRename()
            },
          )
          DropdownMenuItem(
            text = { Text(text = stringResource(R.string.order_flow_action_hide)) },
            leadingIcon = { Icon(Icons.Outlined.VisibilityOff, contentDescription = null) },
            onClick = {
              menuExpanded = false
              onHide()
            },
          )
        }
      }
    }

    OrderFlowFieldControl(
      fieldKey = fieldDef.key,
      label = fieldDef.label,
      valueType = fieldDef.valueType,
      choices = fieldDef.choices,
      multiline = false,
      currentValue = currentValue,
      resetKey = resetKey,
      onTextChange = onTextChange,
      onBoolChange = onBoolChange,
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun OrderFlowFieldControl(
  fieldKey: String,
  label: String,
  valueType: ObservationValueType,
  choices: List<String>,
  multiline: Boolean,
  currentValue: OrderFlowInputValue,
  resetKey: Any = 0,
  onTextChange: (String) -> Unit,
  onBoolChange: (Boolean?) -> Unit,
) {
  when (valueType) {
    ObservationValueType.NUMBER -> {
      val hintState = rememberRejectedCharsHint()
      DebouncedOutlinedTextField(
        value = currentValue.textValue,
        onCommit = onTextChange,
        onRawValueChange = { raw ->
          if (ForgivingNumberParser.sanitize(raw, allowNegative = true, allowSuffixes = true).hadRejectedChars) {
            hintState.trigger()
          }
        },
        onFocusLost = { text ->
          ForgivingNumberParser.expandSuffixOnBlur(text, allowNegative = true)
        },
        resetKey = resetKey,
        label = { Text(text = label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        supportingText = if (hintState.isVisible) {
          {
            Text(
              text = stringResource(R.string.numeric_input_hint_numbers_only),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        } else {
          null
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("of_field_$fieldKey"),
      )
    }

    ObservationValueType.TEXT -> {
      DebouncedOutlinedTextField(
        value = currentValue.textValue,
        onCommit = onTextChange,
        resetKey = resetKey,
        label = { Text(text = label) },
        singleLine = !multiline,
        modifier = Modifier
          .fillMaxWidth()
          .then(if (multiline) Modifier.heightIn(min = 84.dp) else Modifier)
          .testTag("of_field_$fieldKey"),
      )
    }

    ObservationValueType.YES_NO -> {
      val options = remember {
        listOf<Pair<Boolean?, Int>>(
          null to R.string.order_flow_bool_unset,
          true to R.string.order_flow_bool_yes,
          false to R.string.order_flow_bool_no,
        )
      }
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Text(
          text = label,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        SingleChoiceSegmentedButtonRow(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("of_field_$fieldKey"),
        ) {
          options.forEachIndexed { index, (optionValue, labelRes) ->
            SegmentedButton(
              selected = currentValue.boolValue == optionValue,
              onClick = { onBoolChange(optionValue) },
              shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
              label = {
                Text(
                  text = stringResource(labelRes),
                  maxLines = 1,
                  softWrap = false,
                  overflow = TextOverflow.Ellipsis,
                )
              },
              modifier = Modifier.testTag("of_field_${fieldKey}_${optionValue?.toString() ?: "unset"}"),
            )
          }
        }
      }
    }

    ObservationValueType.CHOICE -> {
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
          text = label,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
          modifier = Modifier.testTag("of_field_$fieldKey"),
        ) {
          choices.forEach { choice ->
            val selected = currentValue.textValue.equals(choice, ignoreCase = true)
            FilterChip(
              selected = selected,
              onClick = { onTextChange(if (selected) "" else choice) },
              label = { Text(text = choice) },
            )
          }
        }
      }
    }
  }
}

