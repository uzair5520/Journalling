package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.BuiltInObservationField
import com.example.model.DEFAULT_REVIEW_LIQUIDITY_SELECT_LIMIT
import com.example.model.InstrumentNormalizer
import com.example.model.LiquidityAutofillMapper
import com.example.model.LiquidityIntensity
import com.example.model.LiquidityLadderRangeCalculator
import com.example.model.LiquidityLevelData
import com.example.model.LiquidityLevelType
import com.example.model.LiquidityRole
import com.example.model.LiquiditySide
import com.example.model.LiquiditySizeUnit
import com.example.model.LiquiditySnapshotData
import com.example.model.LiquiditySnapshotDraft
import com.example.model.LiquiditySnapshotHelpers
import com.example.model.LiquiditySnapshotSummaryPair
import com.example.model.LiquiditySnapshotTileAccent
import com.example.model.LiquiditySnapshotValueSign
import com.example.model.LiquidityStatus
import com.example.model.LiquiditySummary
import com.example.model.MAX_LIQUIDITY_LEVELS_PER_TRADE
import com.example.model.NearestLiquidityLevel
import com.example.model.ObservationFieldDef
import com.example.model.OrderFlowInputValue
import com.example.model.OrderFlowNumberParser
import com.example.model.TradeCalculator
import com.example.model.TradeFlowItem
import com.example.model.TradeFlowSource
import com.example.model.TradeSessionClassifier
import com.example.ui.FootprintAutofillErrorKind
import com.example.ui.theme.LocalTradeColors
import java.math.BigDecimal
import kotlin.math.abs

private val LEGACY_LIQUIDITY_KEYS = setOf(
  "liquidity_buy_side",
  "liquidity_sell_side",
  "liquidity_absorption_zones",
)

@Composable
fun LiquiditySection(
  builtInFields: List<BuiltInObservationField>,
  customFields: List<ObservationFieldDef>,
  valuesByKey: Map<String, OrderFlowInputValue>,
  levels: List<Pair<TradeFlowItem, LiquidityLevelData>>,
  savedSnapshots: List<Pair<TradeFlowItem, LiquiditySnapshotData>> = emptyList(),
  summary: LiquiditySummary,
  entryPrice: BigDecimal?,
  stopLoss: BigDecimal?,
  takeProfit: BigDecimal?,
  chartTimezone: String,
  tradeDateMillis: Long,
  entryTimeMillis: Long?,
  isReadingChart: Boolean = false,
  autofillError: FootprintAutofillErrorKind? = null,
  aiDraftOrderFlowKeys: Set<String> = emptySet(),
  liquiditySnapshotDrafts: List<LiquiditySnapshotDraft> = emptyList(),
  aiAutofillWarnings: List<String> = emptyList(),
  liquidityReferenceLastPrice: BigDecimal? = null,
  tradeInstrument: String = "",
  includedMismatchedLevelIds: Set<String> = emptySet(),
  formResetKey: Any,
  onFieldTextChange: (String, String) -> Unit,
  onFieldBoolChange: (String, Boolean?) -> Unit,
  onSaveLevel: (editingItemId: String?, level: LiquidityLevelData) -> Unit,
  onDeleteLevel: (itemId: String) -> Unit,
  onToggleIncludeMismatchedLevel: (itemId: String) -> Unit = {},
  onLimitReached: () -> Unit,
  onMoveCustomField: (String, Boolean) -> Unit,
  onRenameCustomField: (ObservationFieldDef) -> Unit,
  onHideCustomField: (String) -> Unit,
  onOpenAddCustomField: () -> Unit,
  onRetryAutofill: () -> Unit = {},
  onAcceptAllDrafts: () -> Unit = {},
  onAcceptSelectedDrafts: (Set<String>, Boolean) -> Unit = { _, _ -> },
  onDiscardDrafts: () -> Unit = {},
  onAcceptSnapshot: (String) -> Unit = {},
  onAppendSnapshot: (String) -> Unit = {},
  onDismissSnapshot: (String) -> Unit = {},
  onDeleteSavedSnapshot: (String) -> Unit = {},
) {
  val flushRegistry = LocalTextFlushRegistry.current
  val focusManager = LocalFocusManager.current

  val draftLevels = remember(levels) {
    levels.filter { it.first.source == TradeFlowSource.AI_DRAFT }
  }
  val hasAnyAiDrafts = draftLevels.isNotEmpty() || aiDraftOrderFlowKeys.isNotEmpty()

  val snapshotLastPrice = remember(
    savedSnapshots,
    liquiditySnapshotDrafts,
    liquidityReferenceLastPrice,
    tradeInstrument,
  ) {
    val nonMismatchedSaved = savedSnapshots.firstNotNullOfOrNull { (_, snap) ->
      if (!InstrumentNormalizer.isMismatch(tradeInstrument, snap.chart?.symbol)) {
        snap.chart?.resolvedLastPriceNum()
      } else {
        null
      }
    }
    val nonMismatchedDraft = liquiditySnapshotDrafts.firstNotNullOfOrNull { draft ->
      if (!InstrumentNormalizer.isMismatch(tradeInstrument, draft.snapshot.chart?.symbol)) {
        draft.snapshot.chart?.resolvedLastPriceNum()
      } else {
        null
      }
    }
    val anySnapshot = savedSnapshots.firstNotNullOfOrNull { it.second.chart?.resolvedLastPriceNum() }
      ?: liquiditySnapshotDrafts.firstNotNullOfOrNull { it.snapshot.chart?.resolvedLastPriceNum() }
    nonMismatchedSaved ?: nonMismatchedDraft ?: liquidityReferenceLastPrice ?: anySnapshot
  }

  val listReferencePrice = remember(entryPrice, snapshotLastPrice, levels, tradeInstrument, includedMismatchedLevelIds) {
    val eligible = levels.filter { (item, level) ->
      !InstrumentNormalizer.isMismatch(tradeInstrument, level.symbol) || item.id in includedMismatchedLevelIds
    }
    LiquidityLadderRangeCalculator.resolveReferencePrice(
      entryPrice = entryPrice,
      snapshotLastPrice = snapshotLastPrice,
      levels = if (eligible.isNotEmpty()) eligible else levels,
    )
  }

  val activeBuiltIns = remember(builtInFields) {
    builtInFields.filterNot { it.key in LEGACY_LIQUIDITY_KEYS }
  }
  val legacyPopulatedFields = remember(builtInFields, valuesByKey) {
    builtInFields.filter { field ->
      field.key in LEGACY_LIQUIDITY_KEYS &&
        !(valuesByKey[field.key] ?: OrderFlowInputValue()).isEmptyFor(field.valueType)
    }
  }
  val (derivativesFields, userCustomFields) = remember(customFields) {
    customFields.partition { def ->
      def.key.startsWith("pack_cg_") || def.key.startsWith("pack_bm_")
    }
  }
  val visibleDerivativesFields = remember(derivativesFields, valuesByKey, aiDraftOrderFlowKeys) {
    derivativesFields.filter { def ->
      if (def.key.startsWith("pack_bm_")) {
        !(valuesByKey[def.key] ?: OrderFlowInputValue()).isEmptyFor(def.valueType) ||
          def.key in aiDraftOrderFlowKeys
      } else {
        true
      }
    }
  }

  var showLevelDialog by rememberSaveable { mutableStateOf(false) }
  var editingLevelItemId by rememberSaveable { mutableStateOf<String?>(null) }
  var dialogInitialSideName by rememberSaveable { mutableStateOf<String?>(LiquiditySide.BUY_SIDE.name) }
  var dialogInitialTypeName by rememberSaveable { mutableStateOf<String?>(null) }
  var showReviewDraftsSheet by rememberSaveable { mutableStateOf(false) }
  var derivativesExpanded by rememberSaveable { mutableStateOf(false) }

  val openAddLevel: (LiquiditySide?, LiquidityLevelType?) -> Unit = { side, presetType ->
    if (levels.size >= MAX_LIQUIDITY_LEVELS_PER_TRADE) {
      onLimitReached()
    } else {
      editingLevelItemId = null
      dialogInitialSideName = side?.name
      dialogInitialTypeName = presetType?.name
      showLevelDialog = true
    }
  }

  val openEditLevel: (String) -> Unit = { itemId ->
    editingLevelItemId = itemId
    dialogInitialTypeName = null
    showLevelDialog = true
  }

  // 0. AI liquidity reading status / retry chip + AI draft review banner
  if (isReadingChart) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .testTag("of_liq_reading_chip"),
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
        .testTag("of_liq_retry_chip"),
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

  if (hasAnyAiDrafts) {
    LiquidityAiDraftsBanner(
      draftLevelCount = draftLevels.size,
      onAcceptAll = onAcceptAllDrafts,
      onReview = { showReviewDraftsSheet = true },
      onDiscard = onDiscardDrafts,
    )
  }

  // 1. Auto Summary card
  LiquiditySummaryCard(
    summary = summary,
    onEditLevel = openEditLevel,
  )

  // 2. Vertical Price Ladder Canvas
  LiquidityLadderCard(
    levels = levels,
    entryPrice = entryPrice,
    stopLoss = stopLoss,
    takeProfit = takeProfit,
    snapshotLastPrice = snapshotLastPrice,
    tradeInstrument = tradeInstrument,
    includedMismatchedLevelIds = includedMismatchedLevelIds,
    onLevelClick = openEditLevel,
  )

  // 3. Liquidity levels grouped by type with counts and nearest 8 toggle
  LiquidityLevelsByTypeSection(
    levels = levels,
    referencePrice = listReferencePrice,
    chartTimezone = chartTimezone,
    tradeInstrument = tradeInstrument,
    includedMismatchedLevelIds = includedMismatchedLevelIds,
    onAddLevel = openAddLevel,
    onRowClick = openEditLevel,
    onToggleIncludeMismatchedLevel = onToggleIncludeMismatchedLevel,
  )

  // 4. Visual Liquidity snapshot cards (saved snapshots + AI draft snapshots)
  savedSnapshots.forEach { (item, snapshot) ->
    LiquiditySnapshotCard(
      snapshot = snapshot,
      isDraft = false,
      tradeInstrument = tradeInstrument,
      cardTestTag = "of_liq_snapshot_saved_card_${item.id}",
      onDeleteClick = { onDeleteSavedSnapshot(item.id) },
      deleteButtonTestTag = "of_liq_delete_snapshot_${item.id}",
    )
  }

  liquiditySnapshotDrafts.forEach { draft ->
    LiquiditySnapshotCard(
      snapshot = draft.snapshot,
      isDraft = true,
      tradeInstrument = tradeInstrument,
      cardTestTag = "of_liq_snapshot_draft_card_${draft.id}",
      onAcceptClick = {
        focusManager.clearFocus()
        flushRegistry?.flushAll()
        onAcceptSnapshot(draft.id)
      },
      onAppendToNotesClick = {
        focusManager.clearFocus()
        flushRegistry?.flushAll()
        onAppendSnapshot(draft.id)
      },
      onDismissClick = { onDismissSnapshot(draft.id) },
      acceptButtonTestTag = "of_liq_accept_snapshot_${draft.id}",
      appendButtonTestTag = "of_liq_append_snapshot_${draft.id}",
      dismissButtonTestTag = "of_liq_dismiss_snapshot_${draft.id}",
    )
  }

  // 6. Kept Section D built-in controls
  HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
  activeBuiltIns.forEach { field ->
    val currentValue = valuesByKey[field.key] ?: OrderFlowInputValue()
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

  // 7. Legacy text fields (only rendered if non-blank on an existing trade)
  if (legacyPopulatedFields.isNotEmpty()) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .testTag("of_liq_legacy_group"),
      color = MaterialTheme.colorScheme.surfaceContainerLow,
      shape = MaterialTheme.shapes.small,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = stringResource(R.string.of_liq_legacy_fields_title),
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        legacyPopulatedFields.forEach { field ->
          val currentValue = valuesByKey[field.key] ?: OrderFlowInputValue()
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
  }

  // 8. User-defined Section D custom fields
  if (userCustomFields.isNotEmpty()) {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    userCustomFields.forEachIndexed { index, custom ->
      val currentValue = valuesByKey[custom.key] ?: OrderFlowInputValue()
      CustomOrderFlowFieldRow(
        fieldDef = custom,
        badgeText = stringResource(R.string.order_flow_badge_custom),
        canMoveUp = index > 0,
        canMoveDown = index < userCustomFields.lastIndex,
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

  // 9. Collapsed-by-default "Derivatives context" expandable group (CoinGlass & non-empty Bookmap pack fields)
  val derivativesFilledCount = remember(visibleDerivativesFields, valuesByKey, aiDraftOrderFlowKeys) {
    visibleDerivativesFields.count { def ->
      def.key !in aiDraftOrderFlowKeys &&
        !(valuesByKey[def.key] ?: OrderFlowInputValue()).isEmptyFor(def.valueType)
    }
  }
  val hasBookmapDrafts = aiDraftOrderFlowKeys.isNotEmpty()
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("of_liq_derivatives_card"),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    shape = MaterialTheme.shapes.small,
    border = BorderStroke(
      width = 1.dp,
      color = if (hasBookmapDrafts) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outlineVariant,
    ),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .defaultMinSize(minHeight = 52.dp)
          .clickable { derivativesExpanded = !derivativesExpanded }
          .padding(horizontal = 12.dp, vertical = 10.dp)
          .testTag("of_liq_derivatives_header"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Text(
            text = stringResource(R.string.of_liq_derivatives_context_title),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = stringResource(R.string.of_liq_derivatives_context_subtitle, visibleDerivativesFields.size),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        if (hasBookmapDrafts) {
          AiDraftBadgeChip()
        }
        if (derivativesFilledCount > 0) {
          Text(
            text = derivativesFilledCount.toString(),
            style = MaterialTheme.typography.labelMedium.copy(
              fontWeight = FontWeight.SemiBold,
              fontFeatureSettings = "tnum",
            ),
            color = MaterialTheme.colorScheme.primary,
          )
        }
        Icon(
          imageVector = if (derivativesExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
          contentDescription = stringResource(
            if (expandedOrFalse(derivativesExpanded)) R.string.trade_section_collapse_cd else R.string.trade_section_expand_cd,
          ),
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      if (derivativesExpanded) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          if (visibleDerivativesFields.isEmpty()) {
            Text(
              text = stringResource(R.string.of_liq_derivatives_empty),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(
              onClick = onOpenAddCustomField,
              modifier = Modifier.defaultMinSize(minHeight = 48.dp),
            ) {
              Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(text = stringResource(R.string.order_flow_add_custom_field))
            }
          } else {
            visibleDerivativesFields.forEachIndexed { index, custom ->
              val currentValue = valuesByKey[custom.key] ?: OrderFlowInputValue()
              val badgeText = when {
                custom.key.startsWith("pack_cg_") -> stringResource(R.string.order_flow_badge_coinglass)
                custom.key.startsWith("pack_bm_") -> stringResource(R.string.order_flow_badge_bookmap)
                else -> stringResource(R.string.order_flow_badge_custom)
              }
              LiquidityAiDraftPrefillWrapper(isDraft = custom.key in aiDraftOrderFlowKeys) {
                CustomOrderFlowFieldRow(
                  fieldDef = custom,
                  badgeText = badgeText,
                  canMoveUp = index > 0,
                  canMoveDown = index < visibleDerivativesFields.lastIndex,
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
          }
        }
      }
    }
  }

  if (showLevelDialog) {
    val editingPair = editingLevelItemId?.let { id -> levels.firstOrNull { it.first.id == id } }
    val initialLevel = editingPair?.second ?: LiquidityLevelData(
      side = LiquiditySide.fromWireOrNull(dialogInitialSideName),
      levelType = LiquidityLevelType.fromWire(dialogInitialTypeName),
    )
    val isEditingAiDraft = editingPair?.first?.source == TradeFlowSource.AI_DRAFT
    AddEditLiquidityLevelDialog(
      editingItemId = editingPair?.first?.id,
      initialLevel = initialLevel,
      isEditingAiDraft = isEditingAiDraft,
      chartTimezone = chartTimezone,
      tradeDateMillis = tradeDateMillis,
      entryTimeMillis = entryTimeMillis,
      onDismiss = {
        showLevelDialog = false
        editingLevelItemId = null
      },
      onSave = { level ->
        val targetId = editingPair?.first?.id
        showLevelDialog = false
        editingLevelItemId = null
        onSaveLevel(targetId, level)
      },
      onDelete = editingPair?.first?.id?.let { id ->
        {
          showLevelDialog = false
          editingLevelItemId = null
          onDeleteLevel(id)
        }
      },
    )
  }

  if (showReviewDraftsSheet && hasAnyAiDrafts) {
    val confirmedCount = levels.count { it.first.source != TradeFlowSource.AI_DRAFT }
    ReviewLiquidityDraftsSheet(
      draftLevels = draftLevels,
      confirmedLevelsCount = confirmedCount,
      referencePrice = entryPrice ?: snapshotLastPrice,
      tradeInstrument = tradeInstrument,
      aiDraftOrderFlowKeys = aiDraftOrderFlowKeys,
      customFields = derivativesFields,
      valuesByKey = valuesByKey,
      warnings = aiAutofillWarnings,
      onDismiss = { showReviewDraftsSheet = false },
      onEditLevel = { id -> openEditLevel(id) },
      onAcceptSelected = { selectedIds, acceptBookmapPrefills ->
        showReviewDraftsSheet = false
        onAcceptSelectedDrafts(selectedIds, acceptBookmapPrefills)
      },
      onDiscardDrafts = {
        showReviewDraftsSheet = false
        onDiscardDrafts()
      },
    )
  }
}

private fun expandedOrFalse(value: Boolean): Boolean = value

@Composable
private fun AiDraftBadgeChip() {
  val tertiary = MaterialTheme.colorScheme.tertiary
  Surface(
    color = lerp(MaterialTheme.colorScheme.surfaceContainer, tertiary, 0.16f),
    shape = RoundedCornerShape(999.dp),
    border = BorderStroke(1.dp, tertiary),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
      Icon(
        imageVector = Icons.Outlined.AutoAwesome,
        contentDescription = null,
        tint = tertiary,
        modifier = Modifier.size(12.dp),
      )
      Text(
        text = stringResource(R.string.of_fp_ai_draft_badge),
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
        color = tertiary,
      )
    }
  }
}

@Composable
private fun LiquidityAiDraftPrefillWrapper(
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
private fun LiquidityAiDraftsBanner(
  draftLevelCount: Int,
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
      .testTag("of_liq_ai_draft_banner"),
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
            text = if (draftLevelCount > 0) {
              stringResource(R.string.of_liq_ai_draft_banner_counts, draftLevelCount)
            } else {
              stringResource(R.string.of_liq_ai_draft_banner_bookmap_only)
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
            .testTag("of_liq_ai_accept_all_button"),
        ) {
          Text(text = stringResource(R.string.of_fp_ai_draft_accept_all))
        }
        OutlinedButton(
          onClick = onReview,
          modifier = Modifier
            .defaultMinSize(minHeight = 40.dp)
            .testTag("of_liq_ai_review_button"),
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
            .testTag("of_liq_ai_discard_button"),
        ) {
          Text(text = stringResource(R.string.of_fp_ai_draft_discard))
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LiquiditySnapshotCard(
  snapshot: LiquiditySnapshotData,
  isDraft: Boolean,
  cardTestTag: String,
  tradeInstrument: String = "",
  onAcceptClick: () -> Unit = {},
  onAppendToNotesClick: () -> Unit = {},
  onDismissClick: () -> Unit = {},
  onDeleteClick: () -> Unit = {},
  acceptButtonTestTag: String = "of_liq_accept_snapshot_button",
  appendButtonTestTag: String = "of_liq_append_snapshot_button",
  dismissButtonTestTag: String = "of_liq_dismiss_snapshot_button",
  deleteButtonTestTag: String = "of_liq_delete_snapshot_button",
) {
  val tertiary = MaterialTheme.colorScheme.tertiary
  val cardBackground = if (isDraft) {
    lerp(MaterialTheme.colorScheme.surfaceContainer, tertiary, 0.10f)
  } else {
    MaterialTheme.colorScheme.surfaceContainerLow
  }
  val cardModifier = if (isDraft) {
    Modifier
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
  } else {
    Modifier.fillMaxWidth()
  }

  val chartTypeLabel = remember(snapshot.chartType) {
    LiquiditySnapshotHelpers.formatChartTypeLabel(snapshot.chartType)
  }
  val mismatchedSymbol = remember(snapshot.chart?.symbol, tradeInstrument) {
    snapshot.chart?.symbol?.trim()?.takeIf {
      it.isNotEmpty() && InstrumentNormalizer.isMismatch(tradeInstrument, it)
    }
  }
  val tileRows = remember(snapshot.summary) {
    snapshot.summary.chunked(2)
  }

  Surface(
    modifier = cardModifier.testTag(cardTestTag),
    color = cardBackground,
    shape = MaterialTheme.shapes.small,
    border = if (isDraft) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      // Header Row 1: full-width title (+ sparkle & hint for draft)
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          if (isDraft) {
            Icon(
              imageVector = Icons.Outlined.AutoAwesome,
              contentDescription = null,
              tint = tertiary,
              modifier = Modifier.size(18.dp),
            )
          }
          Text(
            text = stringResource(R.string.of_liq_ai_snapshot_title),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
          )
        }
        if (isDraft) {
          Text(
            text = stringResource(R.string.of_liq_ai_snapshot_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      // Header Row 2: chart_type badge (+ optional mismatch chip) and delete icon
      if (chartTypeLabel != null || mismatchedSymbol != null || !isDraft) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FlowRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            if (chartTypeLabel != null) {
              Surface(
                color = if (isDraft) {
                  MaterialTheme.colorScheme.tertiaryContainer
                } else {
                  MaterialTheme.colorScheme.secondaryContainer
                },
                shape = RoundedCornerShape(999.dp),
              ) {
                Text(
                  text = chartTypeLabel,
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                  color = if (isDraft) {
                    MaterialTheme.colorScheme.onTertiaryContainer
                  } else {
                    MaterialTheme.colorScheme.onSecondaryContainer
                  },
                  maxLines = 1,
                  softWrap = false,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
              }
            }
            if (mismatchedSymbol != null) {
              InstrumentMismatchChip(
                symbol = mismatchedSymbol,
                testTag = "${cardTestTag}_diff_instrument",
              )
            }
          }
          if (!isDraft) {
            IconButton(
              onClick = onDeleteClick,
              modifier = Modifier.testTag(deleteButtonTestTag),
            ) {
              Icon(
                imageVector = Icons.Outlined.DeleteOutline,
                contentDescription = stringResource(R.string.of_liq_snapshot_delete_cd),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
              )
            }
          }
        }
      }

      // Header metadata: symbol, venue, timeframe / window, last price
      val chart = snapshot.chart
      if (chart != null && chart.hasAnyData()) {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          chart.symbol?.trim()?.takeIf { it.isNotEmpty() }?.let { symbol ->
            SnapshotMetaPill(
              text = symbol,
              emphasize = true,
            )
          }
          chart.venue?.trim()?.takeIf { it.isNotEmpty() }?.let { venue ->
            SnapshotMetaPill(text = venue)
          }
          chart.timeframeOrWindow?.trim()?.takeIf { it.isNotEmpty() }?.let { window ->
            SnapshotMetaPill(text = window)
          }
          chart.lastPrice?.trim()?.takeIf { it.isNotEmpty() }?.let { lastPrice ->
            SnapshotMetaPill(
              text = stringResource(R.string.of_liq_snapshot_last_price, lastPrice),
              tabular = true,
            )
          }
        }
      }

      // 2-column summary tile grid
      if (tileRows.isNotEmpty()) {
        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          tileRows.forEach { rowPairs ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              rowPairs.forEach { pair ->
                LiquiditySnapshotTile(
                  pair = pair,
                  modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                )
              }
              if (rowPairs.size == 1) {
                Spacer(modifier = Modifier.weight(1f))
              }
            }
          }
        }
      }

      // Draft action buttons
      if (isDraft) {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Button(
            onClick = onAcceptClick,
            modifier = Modifier.testTag(acceptButtonTestTag),
          ) {
            Text(text = stringResource(R.string.of_liq_ai_accept_snapshot))
          }
          OutlinedButton(
            onClick = onAppendToNotesClick,
            modifier = Modifier.testTag(appendButtonTestTag),
          ) {
            Text(text = stringResource(R.string.of_liq_ai_append_snapshot))
          }
          TextButton(
            onClick = onDismissClick,
            modifier = Modifier.testTag(dismissButtonTestTag),
          ) {
            Text(text = stringResource(R.string.of_liq_ai_dismiss_snapshot))
          }
        }
      }
    }
  }
}

@Composable
private fun SnapshotMetaPill(
  text: String,
  emphasize: Boolean = false,
  tabular: Boolean = false,
) {
  Surface(
    color = if (emphasize) {
      MaterialTheme.colorScheme.primaryContainer
    } else {
      MaterialTheme.colorScheme.surfaceContainerHighest
    },
    shape = RoundedCornerShape(6.dp),
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelMedium.copy(
        fontWeight = if (emphasize) FontWeight.Bold else FontWeight.Medium,
        fontFeatureSettings = if (tabular) "tnum" else null,
      ),
      color = if (emphasize) {
        MaterialTheme.colorScheme.onPrimaryContainer
      } else {
        MaterialTheme.colorScheme.onSurface
      },
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
    )
  }
}

@Composable
private fun LiquiditySnapshotTile(
  pair: LiquiditySnapshotSummaryPair,
  modifier: Modifier = Modifier,
) {
  val tradeColors = LocalTradeColors.current
  val accent = remember(pair.label) { LiquiditySnapshotHelpers.detectTileAccent(pair.label) }
  val valueSign = remember(pair.value) { LiquiditySnapshotHelpers.detectValueSign(pair.value) }
  val ratioSplit = remember(pair.value, pair.label) {
    LiquiditySnapshotHelpers.parseRatioSplit(pair.value, pair.label)
  }

  val tileBg = when (accent) {
    LiquiditySnapshotTileAccent.BID_GREEN -> lerp(
      MaterialTheme.colorScheme.surfaceContainerLowest,
      tradeColors.profit,
      0.08f,
    )
    LiquiditySnapshotTileAccent.ASK_RED -> lerp(
      MaterialTheme.colorScheme.surfaceContainerLowest,
      tradeColors.loss,
      0.08f,
    )
    LiquiditySnapshotTileAccent.NONE -> MaterialTheme.colorScheme.surfaceContainerLowest
  }
  val tileBorderColor = when (accent) {
    LiquiditySnapshotTileAccent.BID_GREEN -> lerp(
      MaterialTheme.colorScheme.outlineVariant,
      tradeColors.profit,
      0.55f,
    )
    LiquiditySnapshotTileAccent.ASK_RED -> lerp(
      MaterialTheme.colorScheme.outlineVariant,
      tradeColors.loss,
      0.55f,
    )
    LiquiditySnapshotTileAccent.NONE -> MaterialTheme.colorScheme.outlineVariant
  }
  val labelColor = when (accent) {
    LiquiditySnapshotTileAccent.BID_GREEN -> tradeColors.profit
    LiquiditySnapshotTileAccent.ASK_RED -> tradeColors.loss
    LiquiditySnapshotTileAccent.NONE -> MaterialTheme.colorScheme.onSurfaceVariant
  }
  val valueColor = when (valueSign) {
    LiquiditySnapshotValueSign.POSITIVE -> tradeColors.profit
    LiquiditySnapshotValueSign.NEGATIVE -> tradeColors.loss
    LiquiditySnapshotValueSign.NEUTRAL -> MaterialTheme.colorScheme.onSurface
  }

  Surface(
    modifier = modifier,
    color = tileBg,
    shape = MaterialTheme.shapes.small,
    border = BorderStroke(1.dp, tileBorderColor),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 10.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Text(
        text = pair.label,
        style = MaterialTheme.typography.labelSmall.copy(
          fontWeight = if (accent != LiquiditySnapshotTileAccent.NONE) FontWeight.SemiBold else FontWeight.Medium,
        ),
        color = labelColor,
      )
      Text(
        text = pair.value,
        style = MaterialTheme.typography.titleSmall.copy(
          fontWeight = FontWeight.Bold,
          fontFeatureSettings = "tnum",
        ),
        color = valueColor,
        softWrap = true,
      )
      if (ratioSplit != null) {
        Spacer(modifier = Modifier.height(2.dp))
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(999.dp)),
          horizontalArrangement = Arrangement.spacedBy(1.dp),
        ) {
          Box(
            modifier = Modifier
              .weight(ratioSplit.firstFraction.coerceAtLeast(0.02f))
              .fillMaxHeight()
              .background(tradeColors.profit),
          )
          Box(
            modifier = Modifier
              .weight(ratioSplit.secondFraction.coerceAtLeast(0.02f))
              .fillMaxHeight()
              .background(tradeColors.loss),
          )
        }
      }
    }
  }
}

@Composable
private fun LiquiditySummaryCard(
  summary: LiquiditySummary,
  onEditLevel: (String) -> Unit,
) {
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("of_liq_summary_card"),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    shape = MaterialTheme.shapes.small,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(
        text = stringResource(R.string.of_liq_summary_title),
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurface,
      )
      if (!summary.hasEntryPrice) {
        Text(
          text = stringResource(R.string.of_liq_summary_no_entry),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        NearestLevelRow(
          label = stringResource(R.string.of_liq_summary_above),
          nearest = summary.nearestAbove,
          onClick = { summary.nearestAbove?.let { onEditLevel(it.itemId) } },
          testTag = "of_liq_summary_above_row",
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        NearestLevelRow(
          label = stringResource(R.string.of_liq_summary_below),
          nearest = summary.nearestBelow,
          onClick = { summary.nearestBelow?.let { onEditLevel(it.itemId) } },
          testTag = "of_liq_summary_below_row",
        )
        if (summary.excludedMismatchedCount > 0) {
          Text(
            text = pluralStringResource(
              R.plurals.of_liq_mismatched_excluded_note,
              summary.excludedMismatchedCount,
              summary.excludedMismatchedCount,
            ),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("of_liq_summary_mismatched_excluded"),
          )
        }
      }
    }
  }
}

@Composable
private fun NearestLevelRow(
  label: String,
  nearest: NearestLiquidityLevel?,
  onClick: () -> Unit,
  testTag: String,
) {
  val tradeColors = LocalTradeColors.current
  val rowModifier = if (nearest != null) {
    Modifier
      .fillMaxWidth()
      .defaultMinSize(minHeight = 48.dp)
      .clip(MaterialTheme.shapes.small)
      .clickable(onClick = onClick)
      .padding(horizontal = 4.dp, vertical = 4.dp)
      .testTag(testTag)
  } else {
    Modifier
      .fillMaxWidth()
      .defaultMinSize(minHeight = 40.dp)
      .padding(horizontal = 4.dp, vertical = 4.dp)
      .testTag(testTag)
  }

  Row(
    modifier = rowModifier,
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      if (nearest == null) {
        Text(
          text = TradeCalculator.MISSING_DISPLAY,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        val typeText = nearest.level.levelType?.let { stringResource(it.labelRes) }
        val priceText = formatLiquidityPriceRange(nearest.level)
        val detail = listOfNotNull(typeText, priceText.takeIf { it != TradeCalculator.MISSING_DISPLAY })
          .joinToString(" · ")
          .ifEmpty { priceText }
        Text(
          text = detail,
          style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
          color = when (nearest.level.side) {
            LiquiditySide.BUY_SIDE -> tradeColors.loss
            LiquiditySide.SELL_SIDE -> tradeColors.profit
            null -> MaterialTheme.colorScheme.secondary
          },
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }

    Spacer(modifier = Modifier.width(12.dp))

    if (nearest == null) {
      Text(
        text = TradeCalculator.MISSING_DISPLAY,
        style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    } else {
      val distText = if (nearest.distance.compareTo(BigDecimal.ZERO) == 0) {
        stringResource(R.string.of_liq_summary_at_entry)
      } else {
        TradeCalculator.formatAmount(nearest.distance)
      }
      val rText = TradeCalculator.formatR(nearest.distanceR)
      Column(horizontalAlignment = Alignment.End) {
        Text(
          text = distText,
          style = MaterialTheme.typography.titleSmall.copy(
            fontWeight = FontWeight.SemiBold,
            fontFeatureSettings = "tnum",
          ),
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = rText,
          style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
internal fun InstrumentMismatchChip(
  symbol: String,
  testTag: String? = null,
) {
  Surface(
    color = MaterialTheme.colorScheme.errorContainer,
    shape = RoundedCornerShape(999.dp),
    modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Icon(
        imageVector = Icons.Outlined.WarningAmber,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onErrorContainer,
        modifier = Modifier.size(13.dp),
      )
      Text(
        text = stringResource(R.string.of_liq_diff_instrument, symbol),
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onErrorContainer,
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun InstrumentMismatchActionRow(
  symbol: String,
  isIncluded: Boolean,
  onToggleInclude: () -> Unit,
  testTagPrefix: String,
) {
  FlowRow(
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Box(modifier = Modifier.align(Alignment.CenterVertically)) {
      InstrumentMismatchChip(
        symbol = symbol,
        testTag = "${testTagPrefix}_diff_instrument",
      )
    }
    TextButton(
      onClick = onToggleInclude,
      contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
      modifier = Modifier
        .defaultMinSize(minHeight = 48.dp)
        .testTag("${testTagPrefix}_include_anyway"),
    ) {
      Text(
        text = stringResource(
          if (isIncluded) R.string.of_liq_included_exclude else R.string.of_liq_include_anyway,
        ),
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
      )
    }
  }
}

@Composable
private fun LiquidityLadderCard(
  levels: List<Pair<TradeFlowItem, LiquidityLevelData>>,
  entryPrice: BigDecimal?,
  stopLoss: BigDecimal?,
  takeProfit: BigDecimal?,
  snapshotLastPrice: BigDecimal?,
  tradeInstrument: String,
  includedMismatchedLevelIds: Set<String>,
  onLevelClick: (String) -> Unit,
) {
  var showAllRange by rememberSaveable { mutableStateOf(false) }

  val (eligibleLevels, excludedMismatchedCount) = remember(levels, tradeInstrument, includedMismatchedLevelIds) {
    var excluded = 0
    val kept = mutableListOf<Pair<TradeFlowItem, LiquidityLevelData>>()
    for (entry in levels) {
      val (item, level) = entry
      if (InstrumentNormalizer.isMismatch(tradeInstrument, level.symbol) &&
        item.id !in includedMismatchedLevelIds
      ) {
        if (level.normalizedBounds() != null) excluded += 1
      } else {
        kept += entry
      }
    }
    kept to excluded
  }

  val rangeResult = remember(
    eligibleLevels,
    entryPrice,
    stopLoss,
    takeProfit,
    snapshotLastPrice,
    showAllRange,
  ) {
    LiquidityLadderRangeCalculator.compute(
      levels = eligibleLevels,
      entryPrice = entryPrice,
      stopLoss = stopLoss,
      takeProfit = takeProfit,
      snapshotLastPrice = snapshotLastPrice,
      showAllRange = showAllRange,
    )
  }

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("of_liq_ladder_card"),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    shape = MaterialTheme.shapes.small,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(
        text = stringResource(R.string.of_liq_ladder_title),
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurface,
      )
      if (!rangeResult.hasPlottableRange) {
        if (rangeResult.hiddenOutsideRangeCount == 0) {
          Text(
            text = stringResource(R.string.of_liq_ladder_empty),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      } else {
        LiquidityLadderCanvas(
          pricedLevels = rangeResult.visibleLevels,
          domainMin = rangeResult.domainMin,
          domainMax = rangeResult.domainMax,
          entryPrice = entryPrice,
          stopLoss = stopLoss,
          takeProfit = takeProfit,
          onLevelClick = onLevelClick,
          modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .testTag("of_liq_ladder_canvas"),
        )
      }

      if (!showAllRange && rangeResult.hiddenOutsideRangeCount > 0) {
        TextButton(
          onClick = { showAllRange = true },
          contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
          modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .testTag("of_liq_ladder_show_all_range"),
        ) {
          Text(
            text = pluralStringResource(
              R.plurals.of_liq_ladder_hidden_outside,
              rangeResult.hiddenOutsideRangeCount,
              rangeResult.hiddenOutsideRangeCount,
            ),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
          )
        }
      } else if (showAllRange && rangeResult.outsideRangeTotalCount > 0) {
        TextButton(
          onClick = { showAllRange = false },
          contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
          modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .testTag("of_liq_ladder_reset_range"),
        ) {
          Text(
            text = stringResource(R.string.of_liq_ladder_show_range),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
          )
        }
      }

      if (excludedMismatchedCount > 0) {
        Text(
          text = pluralStringResource(
            R.plurals.of_liq_mismatched_excluded_note,
            excludedMismatchedCount,
            excludedMismatchedCount,
          ),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.testTag("of_liq_ladder_mismatched_excluded"),
        )
      }
    }
  }
}

private data class LadderPlottedLevel(
  val itemId: String,
  val minPrice: Double,
  val maxPrice: Double,
  val isRange: Boolean,
  val side: LiquiditySide?,
  val isDraft: Boolean,
  val labelText: String,
)

private data class LadderTapZone(
  val itemId: String,
  val topY: Float,
  val bottomY: Float,
  val centerY: Float,
)

@Composable
internal fun LiquidityLadderCanvas(
  pricedLevels: List<Pair<TradeFlowItem, LiquidityLevelData>>,
  domainMin: Double,
  domainMax: Double,
  entryPrice: BigDecimal?,
  stopLoss: BigDecimal?,
  takeProfit: BigDecimal?,
  onLevelClick: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val tradeColors = LocalTradeColors.current
  val surfaceColor = MaterialTheme.colorScheme.surfaceContainerLow
  val axisColor = MaterialTheme.colorScheme.outlineVariant
  val tickTextColor = MaterialTheme.colorScheme.onSurfaceVariant
  val entryColor = MaterialTheme.colorScheme.primary
  val otherSideColor = MaterialTheme.colorScheme.secondary
  val entryLabel = stringResource(R.string.of_liq_ladder_entry)
  val slLabel = stringResource(R.string.of_liq_ladder_stop_loss)
  val tpLabel = stringResource(R.string.of_liq_ladder_take_profit)

  val textMeasurer = rememberTextMeasurer()
  val labelTextStyle = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum")

  val plottedLevels = pricedLevels.mapNotNull { (item, level) ->
    val bounds = level.normalizedBounds() ?: return@mapNotNull null
    val typeShort = level.levelType?.let { stringResource(it.labelRes) }
    val priceStr = formatLiquidityPriceRange(level)
    val baseLabel = if (typeShort != null) "$typeShort · $priceStr" else priceStr
    val isDraft = item.source == TradeFlowSource.AI_DRAFT
    LadderPlottedLevel(
      itemId = item.id,
      minPrice = bounds.first.toDouble(),
      maxPrice = bounds.second.toDouble(),
      isRange = level.hasRange(),
      side = level.side,
      isDraft = isDraft,
      labelText = if (isDraft) "✦ $baseLabel" else baseLabel,
    )
  }

  val tapZonesState = remember { mutableStateOf<List<LadderTapZone>>(emptyList()) }
  val currentOnLevelClick by rememberUpdatedState(onLevelClick)

  Box(
    modifier = modifier
      .pointerInput(plottedLevels, domainMin, domainMax, entryPrice, stopLoss, takeProfit) {
        detectTapGestures { offset ->
          val zones = tapZonesState.value
          if (zones.isEmpty()) return@detectTapGestures
          val hitSlopPx = 18.dp.toPx()
          val hit = zones
            .filter { offset.y >= (it.topY - hitSlopPx) && offset.y <= (it.bottomY + hitSlopPx) }
            .minByOrNull { abs(offset.y - it.centerY) }
          if (hit != null) {
            currentOnLevelClick(hit.itemId)
          }
        }
      }
      .drawWithCache {
        val padLeft = 10.dp.toPx()
        val padRight = 10.dp.toPx()
        val padY = 16.dp.toPx()
        val plotLeft = padLeft + 56.dp.toPx()
        val plotRight = (size.width - padRight).coerceAtLeast(plotLeft + 10f)
        val plotWidth = (plotRight - plotLeft).coerceAtLeast(1f)
        val plotHeight = (size.height - (padY * 2f)).coerceAtLeast(1f)

        val safeDomainMin = maxOf(0.0, domainMin)
        val safeDomainMax = if (domainMax > safeDomainMin) domainMax else safeDomainMin + 1.0
        val domainSpan = (safeDomainMax - safeDomainMin).takeIf { it > 0.0 } ?: 1.0

        fun yFor(price: Double): Float {
          val fraction = ((price - safeDomainMin) / domainSpan).toFloat().coerceIn(0f, 1f)
          return padY + plotHeight - (fraction * plotHeight)
        }

        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
        val draftDashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
        val levelStrokePx = 2.dp.toPx()
        val refStrokePx = 1.75.dp.toPx()
        val axisStrokePx = 1.dp.toPx()
        val starRadiusPx = 4.dp.toPx()

        val buyBandColor = lerp(surfaceColor, tradeColors.loss, 0.20f)
        val sellBandColor = lerp(surfaceColor, tradeColors.profit, 0.20f)
        val otherBandColor = lerp(surfaceColor, otherSideColor, 0.20f)

        val maxTickText = TradeCalculator.formatAmount(BigDecimal.valueOf(safeDomainMax))
        val minTickText = TradeCalculator.formatAmount(BigDecimal.valueOf(safeDomainMin))
        val maxTickLayout: TextLayoutResult = textMeasurer.measure(
          text = maxTickText,
          style = labelTextStyle.copy(color = tickTextColor),
          maxLines = 1,
        )
        val minTickLayout: TextLayoutResult = textMeasurer.measure(
          text = minTickText,
          style = labelTextStyle.copy(color = tickTextColor),
          maxLines = 1,
        )

        data class CachedLevelDraw(
          val itemId: String,
          val sideColor: Color,
          val bandColor: Color,
          val topY: Float,
          val bottomY: Float,
          val isRange: Boolean,
          val isDraft: Boolean,
          val layout: TextLayoutResult,
        )

        val cachedLevels = plottedLevels.map { lvl ->
          val sideColor = when (lvl.side) {
            LiquiditySide.BUY_SIDE -> tradeColors.loss
            LiquiditySide.SELL_SIDE -> tradeColors.profit
            null -> otherSideColor
          }
          val bandColor = when (lvl.side) {
            LiquiditySide.BUY_SIDE -> buyBandColor
            LiquiditySide.SELL_SIDE -> sellBandColor
            null -> otherBandColor
          }
          val y1 = yFor(lvl.maxPrice)
          val y2 = yFor(lvl.minPrice)
          val topY = minOf(y1, y2)
          val bottomY = maxOf(y1, y2)
          val measured = textMeasurer.measure(
            text = lvl.labelText,
            style = labelTextStyle.copy(color = sideColor, fontWeight = FontWeight.Medium),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          CachedLevelDraw(
            itemId = lvl.itemId,
            sideColor = sideColor,
            bandColor = bandColor,
            topY = topY,
            bottomY = bottomY,
            isRange = lvl.isRange,
            isDraft = lvl.isDraft,
            layout = measured,
          )
        }

        tapZonesState.value = cachedLevels.map { c ->
          LadderTapZone(
            itemId = c.itemId,
            topY = c.topY,
            bottomY = c.bottomY,
            centerY = (c.topY + c.bottomY) / 2f,
          )
        }

        data class CachedRefLine(
          val y: Float,
          val color: Color,
          val layout: TextLayoutResult,
        )

        val cachedRefLines = buildList {
          entryPrice?.let { p ->
            val text = "$entryLabel ${TradeCalculator.formatAmount(p)}"
            add(
              CachedRefLine(
                y = yFor(p.toDouble()),
                color = entryColor,
                layout = textMeasurer.measure(
                  text = text,
                  style = labelTextStyle.copy(color = entryColor, fontWeight = FontWeight.SemiBold),
                  maxLines = 1,
                ),
              ),
            )
          }
          stopLoss?.let { p ->
            val text = "$slLabel ${TradeCalculator.formatAmount(p)}"
            add(
              CachedRefLine(
                y = yFor(p.toDouble()),
                color = tradeColors.loss,
                layout = textMeasurer.measure(
                  text = text,
                  style = labelTextStyle.copy(color = tradeColors.loss, fontWeight = FontWeight.SemiBold),
                  maxLines = 1,
                ),
              ),
            )
          }
          takeProfit?.let { p ->
            val text = "$tpLabel ${TradeCalculator.formatAmount(p)}"
            add(
              CachedRefLine(
                y = yFor(p.toDouble()),
                color = tradeColors.profit,
                layout = textMeasurer.measure(
                  text = text,
                  style = labelTextStyle.copy(color = tradeColors.profit, fontWeight = FontWeight.SemiBold),
                  maxLines = 1,
                ),
              ),
            )
          }
        }

        val textPadEnd = 4.dp.toPx()
        val sparklePath = Path()

        onDrawBehind {
          drawLine(
            color = axisColor,
            start = Offset(plotLeft, padY),
            end = Offset(plotLeft, size.height - padY),
            strokeWidth = axisStrokePx,
          )

          drawText(
            textLayoutResult = maxTickLayout,
            topLeft = Offset(padLeft, padY - (maxTickLayout.size.height / 2f)),
          )
          drawText(
            textLayoutResult = minTickLayout,
            topLeft = Offset(padLeft, (size.height - padY) - (minTickLayout.size.height / 2f)),
          )

          for (lvl in cachedLevels) {
            val lineEffect = if (lvl.isDraft) draftDashEffect else null
            if (lvl.isRange && (lvl.bottomY - lvl.topY) >= 2f) {
              drawRect(
                color = if (lvl.isDraft) lvl.bandColor.copy(alpha = 0.65f) else lvl.bandColor,
                topLeft = Offset(plotLeft, lvl.topY),
                size = Size(plotWidth, lvl.bottomY - lvl.topY),
              )
              drawLine(
                color = lvl.sideColor,
                start = Offset(plotLeft, lvl.topY),
                end = Offset(plotRight, lvl.topY),
                strokeWidth = axisStrokePx,
                pathEffect = lineEffect,
              )
              drawLine(
                color = lvl.sideColor,
                start = Offset(plotLeft, lvl.bottomY),
                end = Offset(plotRight, lvl.bottomY),
                strokeWidth = axisStrokePx,
                pathEffect = lineEffect,
              )
            } else {
              drawLine(
                color = lvl.sideColor,
                start = Offset(plotLeft, lvl.topY),
                end = Offset(plotRight, lvl.topY),
                strokeWidth = levelStrokePx,
                pathEffect = lineEffect,
              )
            }
            if (lvl.isDraft) {
              val cx = plotRight - starRadiusPx - 2f
              val cy = (lvl.topY + lvl.bottomY) / 2f
              val inner = starRadiusPx * 0.35f
              sparklePath.reset()
              sparklePath.moveTo(cx, cy - starRadiusPx)
              sparklePath.lineTo(cx + inner, cy - inner)
              sparklePath.lineTo(cx + starRadiusPx, cy)
              sparklePath.lineTo(cx + inner, cy + inner)
              sparklePath.lineTo(cx, cy + starRadiusPx)
              sparklePath.lineTo(cx - inner, cy + inner)
              sparklePath.lineTo(cx - starRadiusPx, cy)
              sparklePath.lineTo(cx - inner, cy - inner)
              sparklePath.close()
              drawPath(path = sparklePath, color = lvl.sideColor)
            }
            val labelX = (plotLeft + 6f).coerceAtMost(plotRight - lvl.layout.size.width - textPadEnd)
            val labelY = (((lvl.topY + lvl.bottomY) / 2f) - lvl.layout.size.height - 2f)
              .coerceIn(2f, size.height - lvl.layout.size.height - 2f)
            drawText(
              textLayoutResult = lvl.layout,
              topLeft = Offset(labelX.coerceAtLeast(plotLeft + 4f), labelY),
            )
          }

          for (ref in cachedRefLines) {
            drawLine(
              color = ref.color,
              start = Offset(plotLeft, ref.y),
              end = Offset(plotRight, ref.y),
              strokeWidth = refStrokePx,
              pathEffect = dashEffect,
            )
            val labelX = (plotRight - ref.layout.size.width - textPadEnd).coerceAtLeast(plotLeft + 4f)
            val labelY = (ref.y - ref.layout.size.height - 2f)
              .coerceIn(2f, size.height - ref.layout.size.height - 2f)
            drawText(
              textLayoutResult = ref.layout,
              topLeft = Offset(labelX, labelY),
            )
          }
        }
      },
  )
}

private const val NEAREST_LEVELS_PER_TYPE_LIMIT = 8

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LiquidityLevelsByTypeSection(
  levels: List<Pair<TradeFlowItem, LiquidityLevelData>>,
  referencePrice: BigDecimal?,
  chartTimezone: String,
  tradeInstrument: String,
  includedMismatchedLevelIds: Set<String>,
  onAddLevel: (LiquiditySide?, LiquidityLevelType?) -> Unit,
  onRowClick: (String) -> Unit,
  onToggleIncludeMismatchedLevel: (String) -> Unit,
) {
  val tradeColors = LocalTradeColors.current
  val groupedByType = remember(levels, referencePrice) {
    val byType = levels.groupBy { it.second.levelType ?: LiquidityLevelType.OTHER }
    LiquidityLevelType.entries.mapNotNull { type ->
      val group = byType[type] ?: return@mapNotNull null
      if (group.isEmpty()) return@mapNotNull null
      val sorted = if (referencePrice != null) {
        group.sortedWith(
          compareBy<Pair<TradeFlowItem, LiquidityLevelData>>(
            { LiquidityAutofillMapper.distanceTo(it.second, referencePrice) == null },
            { LiquidityAutofillMapper.distanceTo(it.second, referencePrice) },
            { it.first.sortOrder },
            { it.first.updatedAt },
            { it.first.id },
          ),
        )
      } else {
        group
      }
      type to sorted
    }
  }

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("of_liq_levels_by_type_card"),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    shape = MaterialTheme.shapes.small,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = stringResource(R.string.of_liq_levels_section_title),
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
          color = MaterialTheme.colorScheme.onSurface,
        )
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainerHigh,
          shape = RoundedCornerShape(999.dp),
        ) {
          Text(
            text = stringResource(R.string.of_liq_count_badge, levels.size),
            style = MaterialTheme.typography.labelSmall.copy(
              fontWeight = FontWeight.SemiBold,
              fontFeatureSettings = "tnum",
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
          )
        }
      }

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        OutlinedButton(
          onClick = { onAddLevel(LiquiditySide.BUY_SIDE, null) },
          enabled = levels.size < MAX_LIQUIDITY_LEVELS_PER_TRADE,
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
          border = BorderStroke(1.dp, tradeColors.loss),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = tradeColors.loss),
          modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .testTag("of_liq_add_buy_side"),
        ) {
          Icon(
            imageVector = Icons.Outlined.Add,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(text = stringResource(LiquiditySide.BUY_SIDE.labelRes))
        }
        OutlinedButton(
          onClick = { onAddLevel(LiquiditySide.SELL_SIDE, null) },
          enabled = levels.size < MAX_LIQUIDITY_LEVELS_PER_TRADE,
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
          border = BorderStroke(1.dp, tradeColors.profit),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = tradeColors.profit),
          modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .testTag("of_liq_add_sell_side"),
        ) {
          Icon(
            imageVector = Icons.Outlined.Add,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(text = stringResource(LiquiditySide.SELL_SIDE.labelRes))
        }
      }

      if (groupedByType.isEmpty()) {
        Text(
          text = stringResource(R.string.of_liq_empty_group),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        groupedByType.forEach { (type, groupLevels) ->
          LiquidityTypeGroupBlock(
            type = type,
            groupLevels = groupLevels,
            chartTimezone = chartTimezone,
            tradeInstrument = tradeInstrument,
            includedMismatchedLevelIds = includedMismatchedLevelIds,
            onRowClick = onRowClick,
            onToggleIncludeMismatchedLevel = onToggleIncludeMismatchedLevel,
          )
        }
      }
    }
  }
}

@Composable
private fun LiquidityTypeGroupBlock(
  type: LiquidityLevelType,
  groupLevels: List<Pair<TradeFlowItem, LiquidityLevelData>>,
  chartTimezone: String,
  tradeInstrument: String,
  includedMismatchedLevelIds: Set<String>,
  onRowClick: (String) -> Unit,
  onToggleIncludeMismatchedLevel: (String) -> Unit,
) {
  val tradeColors = LocalTradeColors.current
  var showAll by rememberSaveable(type.name) { mutableStateOf(false) }
  val visibleLevels = if (showAll || groupLevels.size <= NEAREST_LEVELS_PER_TYPE_LIMIT) {
    groupLevels
  } else {
    groupLevels.take(NEAREST_LEVELS_PER_TYPE_LIMIT)
  }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("of_liq_type_group_${type.name.lowercase()}"),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(
        text = stringResource(type.labelRes),
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.weight(1f, fill = false),
      )
      Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = RoundedCornerShape(999.dp),
      ) {
        Text(
          text = groupLevels.size.toString(),
          style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.SemiBold,
            fontFeatureSettings = "tnum",
          ),
          color = MaterialTheme.colorScheme.onSecondaryContainer,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        )
      }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      visibleLevels.forEach { (item, level) ->
        val accentColor = when (level.side) {
          LiquiditySide.BUY_SIDE -> tradeColors.loss
          LiquiditySide.SELL_SIDE -> tradeColors.profit
          null -> MaterialTheme.colorScheme.secondary
        }
        val mismatchedSymbol = level.symbol?.trim()?.takeIf {
          it.isNotEmpty() && InstrumentNormalizer.isMismatch(tradeInstrument, it)
        }
        LiquidityLevelRowCard(
          item = item,
          level = level,
          accentColor = accentColor,
          chartTimezone = chartTimezone,
          mismatchedSymbol = mismatchedSymbol,
          isIncludedAnyway = item.id in includedMismatchedLevelIds,
          onToggleIncludeAnyway = { onToggleIncludeMismatchedLevel(item.id) },
          onClick = { onRowClick(item.id) },
        )
      }
    }

    if (groupLevels.size > NEAREST_LEVELS_PER_TYPE_LIMIT) {
      TextButton(
        onClick = { showAll = !showAll },
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
        modifier = Modifier
          .defaultMinSize(minHeight = 48.dp)
          .testTag("of_liq_type_toggle_${type.name.lowercase()}"),
      ) {
        Text(
          text = if (showAll) {
            stringResource(R.string.of_liq_show_nearest_8)
          } else {
            stringResource(R.string.of_liq_show_all_count, groupLevels.size)
          },
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LiquidityLevelRowCard(
  item: TradeFlowItem,
  level: LiquidityLevelData,
  accentColor: Color,
  chartTimezone: String,
  mismatchedSymbol: String? = null,
  isIncludedAnyway: Boolean = false,
  onToggleIncludeAnyway: () -> Unit = {},
  onClick: () -> Unit,
) {
  val isDraft = item.source == TradeFlowSource.AI_DRAFT
  val tertiary = MaterialTheme.colorScheme.tertiary
  val priceText = formatLiquidityPriceRange(level)
  val sideLabel = level.side?.let { stringResource(it.labelRes) }
    ?: stringResource(R.string.of_liq_other_group)
  val sizeText = level.size?.let { s ->
    val formatted = OrderFlowNumberParser.formatCompact(s)
    val unitLabel = level.sizeUnit?.let { stringResource(it.labelRes) }
    if (unitLabel != null) "$formatted $unitLabel" else formatted
  }

  val containerColor = if (isDraft) {
    lerp(MaterialTheme.colorScheme.surfaceContainer, tertiary, 0.08f)
  } else {
    MaterialTheme.colorScheme.surfaceContainer
  }

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .defaultMinSize(minHeight = 48.dp)
      .clip(MaterialTheme.shapes.small)
      .then(
        if (isDraft) {
          Modifier.drawBehind {
            val strokePx = 1.5.dp.toPx()
            val radiusPx = 8.dp.toPx()
            drawRoundRect(
              color = tertiary,
              style = Stroke(
                width = strokePx,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
              ),
              cornerRadius = CornerRadius(radiusPx, radiusPx),
            )
          }
        } else {
          Modifier
        },
      )
      .clickable(onClick = onClick)
      .testTag("of_liq_level_row_${item.id}"),
    color = containerColor,
    shape = MaterialTheme.shapes.small,
    border = if (isDraft) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 10.dp),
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
          Text(
            text = sideLabel,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = accentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
          )
          if (isDraft) {
            AiDraftBadgeChip()
          }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = priceText,
          style = MaterialTheme.typography.titleSmall.copy(
            fontWeight = FontWeight.SemiBold,
            fontFeatureSettings = "tnum",
          ),
          color = MaterialTheme.colorScheme.onSurface,
        )
      }

      if (mismatchedSymbol != null) {
        InstrumentMismatchActionRow(
          symbol = mismatchedSymbol,
          isIncluded = isIncludedAnyway,
          onToggleInclude = onToggleIncludeAnyway,
          testTagPrefix = "of_liq_level_${item.id}",
        )
      }

      val cleanAge = level.age?.trim()?.takeIf { it.isNotEmpty() }
      val hasBadges = sizeText != null ||
        cleanAge != null ||
        level.status != null ||
        level.pulledBeforeTouch == true ||
        level.intensity != null ||
        level.role != null
      if (hasBadges) {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          if (sizeText != null) {
            LevelTagChip(text = sizeText)
          }
          if (cleanAge != null) {
            LevelTagChip(text = cleanAge)
          }
          level.status?.let {
            LevelTagChip(text = stringResource(it.labelRes))
          }
          if (level.pulledBeforeTouch == true) {
            LevelTagChip(text = stringResource(R.string.of_bm_pulled_before_touch_tag))
          }
          level.intensity?.let {
            LevelTagChip(text = stringResource(it.labelRes))
          }
          level.role?.let {
            LevelTagChip(text = stringResource(it.labelRes))
          }
        }
      }

      val secondaryParts = buildList {
        level.timeMillis?.let {
          add(TradeSessionClassifier.formatDateTimeCompactInZone(it, chartTimezone))
        }
        level.notes?.trim()?.takeIf { it.isNotEmpty() }?.let(::add)
      }
      if (secondaryParts.isNotEmpty()) {
        Text(
          text = secondaryParts.joinToString(" · "),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun LevelTagChip(text: String) {
  Surface(
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    shape = RoundedCornerShape(6.dp),
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
      color = MaterialTheme.colorScheme.onSurface,
      modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReviewLiquidityDraftsSheet(
  draftLevels: List<Pair<TradeFlowItem, LiquidityLevelData>>,
  confirmedLevelsCount: Int,
  referencePrice: BigDecimal?,
  tradeInstrument: String,
  aiDraftOrderFlowKeys: Set<String>,
  customFields: List<ObservationFieldDef>,
  valuesByKey: Map<String, OrderFlowInputValue>,
  warnings: List<String>,
  onDismiss: () -> Unit,
  onEditLevel: (String) -> Unit,
  onAcceptSelected: (selectedLevelIds: Set<String>, acceptBookmapPrefills: Boolean) -> Unit,
  onDiscardDrafts: () -> Unit,
) {
  val tradeColors = LocalTradeColors.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val remainingSlots = (MAX_LIQUIDITY_LEVELS_PER_TRADE - confirmedLevelsCount).coerceAtLeast(0)
  val defaultLimit = minOf(DEFAULT_REVIEW_LIQUIDITY_SELECT_LIMIT, remainingSlots)

  val (sortedDrafts, defaultSelectedIds) = remember(
    draftLevels,
    referencePrice,
    defaultLimit,
    tradeInstrument,
  ) {
    LiquidityAutofillMapper.sortDraftsAndSelectNearest(
      draftLevels = draftLevels,
      referencePrice = referencePrice,
      limit = defaultLimit,
      tradeInstrument = tradeInstrument,
      skipWithoutSize = true,
    )
  }
  val skippedNoSizeCount = (draftLevels.size - sortedDrafts.size).coerceAtLeast(0)
  val draftKeys = remember(sortedDrafts) { sortedDrafts.map { it.first.id } }
  var selectedIds by remember(draftKeys, defaultSelectedIds) { mutableStateOf(defaultSelectedIds) }
  var acceptBookmapPrefills by remember(aiDraftOrderFlowKeys) {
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
        .testTag("of_liq_review_drafts_sheet"),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = stringResource(R.string.of_liq_ai_review_title),
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = stringResource(R.string.of_liq_ai_review_subtitle),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      if (skippedNoSizeCount > 0) {
        Text(
          text = pluralStringResource(
            R.plurals.of_liq_review_skipped_no_size,
            skippedNoSizeCount,
            skippedNoSizeCount,
          ),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.testTag("of_liq_review_skipped_no_size"),
        )
      }

      sortedDrafts.forEach { (item, level) ->
        val checked = item.id in selectedIds
        val sideColor = when (level.side) {
          LiquiditySide.BUY_SIDE -> tradeColors.loss
          LiquiditySide.SELL_SIDE -> tradeColors.profit
          null -> MaterialTheme.colorScheme.secondary
        }
        val sideLabel = level.side?.let { stringResource(it.labelRes) }
          ?: stringResource(R.string.of_liq_side_unspecified)
        val typeLabel = level.levelType?.let { stringResource(it.labelRes) }
        val priceText = formatLiquidityPriceRange(level)
        val sizeText = level.size?.let { s ->
          val formatted = OrderFlowNumberParser.formatCompact(s)
          val unitLabel = level.sizeUnit?.let { stringResource(it.labelRes) }
          if (unitLabel != null) "$formatted $unitLabel" else formatted
        }
        val distanceText = LiquidityAutofillMapper.distanceTo(level, referencePrice)?.let { d ->
          "Δ ${TradeCalculator.formatAmount(d)}"
        }
        val mismatchedSymbol = level.symbol?.trim()?.takeIf {
          it.isNotEmpty() && InstrumentNormalizer.isMismatch(tradeInstrument, it)
        }

        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable { onEditLevel(item.id) }
            .testTag("of_liq_review_row_${item.id}"),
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
              checked = checked,
              onCheckedChange = { isChecked ->
                selectedIds = if (isChecked) selectedIds + item.id else selectedIds - item.id
              },
              modifier = Modifier.testTag("of_liq_review_check_${item.id}"),
            )
            Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(4.dp),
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
                  Text(
                    text = sideLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = sideColor,
                  )
                  if (typeLabel != null) {
                    Text(
                      text = "· $typeLabel",
                      style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                      color = MaterialTheme.colorScheme.onSurface,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
                Text(
                  text = priceText,
                  style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum",
                  ),
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
              if (mismatchedSymbol != null) {
                InstrumentMismatchChip(
                  symbol = mismatchedSymbol,
                  testTag = "of_liq_review_diff_instrument_${item.id}",
                )
              }
              val detailParts = listOfNotNull(
                sizeText,
                distanceText,
                level.notes?.trim()?.takeIf { it.isNotEmpty() },
              )
              if (detailParts.isNotEmpty()) {
                Text(
                  text = detailParts.joinToString(" · "),
                  style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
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
              checked = acceptBookmapPrefills,
              onCheckedChange = { acceptBookmapPrefills = it },
              modifier = Modifier.testTag("of_liq_review_bookmap_check"),
            )
            Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
              Text(
                text = stringResource(R.string.of_liq_ai_review_bookmap_title),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
              )
              aiDraftOrderFlowKeys.forEach { key ->
                val valText = valuesByKey[key]?.textValue.orEmpty()
                if (valText.isNotBlank()) {
                  val label = customFields.firstOrNull { it.key == key }?.label ?: key
                  Text(
                    text = "$label: $valText",
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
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
          onClick = { onAcceptSelected(selectedIds, acceptBookmapPrefills) },
          enabled = selectedIds.isNotEmpty() || (aiDraftOrderFlowKeys.isNotEmpty() && acceptBookmapPrefills),
          modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .testTag("of_liq_review_accept_button"),
        ) {
          val acceptCount = selectedIds.size + if (acceptBookmapPrefills && aiDraftOrderFlowKeys.isNotEmpty()) 1 else 0
          Text(text = stringResource(R.string.of_fp_ai_review_accept_selected, acceptCount))
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun AddEditLiquidityLevelDialog(
  editingItemId: String?,
  initialLevel: LiquidityLevelData,
  isEditingAiDraft: Boolean,
  chartTimezone: String,
  tradeDateMillis: Long,
  entryTimeMillis: Long?,
  wallFocusMode: Boolean = false,
  onDismiss: () -> Unit,
  onSave: (LiquidityLevelData) -> Unit,
  onDelete: (() -> Unit)?,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  var sideName by rememberSaveable(editingItemId, wallFocusMode) {
    val defaultSide = initialLevel.side
      ?: if (wallFocusMode) LiquiditySide.BUY_SIDE else null
    mutableStateOf(defaultSide?.name)
  }
  var levelType by rememberSaveable(editingItemId, wallFocusMode) {
    mutableStateOf(
      if (wallFocusMode) LiquidityLevelType.RESTING_WALL else initialLevel.levelType,
    )
  }
  var priceFromText by rememberSaveable(editingItemId) {
    mutableStateOf(OrderFlowNumberParser.formatRawEditable(initialLevel.priceFrom))
  }
  var priceToText by rememberSaveable(editingItemId) {
    mutableStateOf(OrderFlowNumberParser.formatRawEditable(initialLevel.priceTo))
  }
  var sizeText by rememberSaveable(editingItemId) {
    mutableStateOf(OrderFlowNumberParser.formatRawEditable(initialLevel.size))
  }
  var sizeUnit by rememberSaveable(editingItemId) { mutableStateOf(initialLevel.sizeUnit) }
  var ageText by rememberSaveable(editingItemId) { mutableStateOf(initialLevel.age.orEmpty()) }
  var intensity by rememberSaveable(editingItemId) { mutableStateOf(initialLevel.intensity) }
  var status by rememberSaveable(editingItemId) { mutableStateOf(initialLevel.status) }
  var pulledBeforeTouch by rememberSaveable(editingItemId) {
    mutableStateOf(initialLevel.pulledBeforeTouch)
  }
  var role by rememberSaveable(editingItemId) { mutableStateOf(initialLevel.role) }
  var timeMillis by rememberSaveable(editingItemId) { mutableStateOf(initialLevel.timeMillis) }
  var notes by rememberSaveable(editingItemId) { mutableStateOf(initialLevel.notes.orEmpty()) }

  var showParseErrors by rememberSaveable { mutableStateOf(false) }
  var showMissingRequiredError by rememberSaveable { mutableStateOf(false) }
  var showTimePicker by rememberSaveable { mutableStateOf(false) }

  val side = LiquiditySide.fromWireOrNull(sideName)
  val priceFromParse = remember(priceFromText) { OrderFlowNumberParser.parse(priceFromText) }
  val priceToParse = remember(priceToText) { OrderFlowNumberParser.parse(priceToText) }
  val sizeParse = remember(sizeText) { OrderFlowNumberParser.parse(sizeText) }

  val hasParseError = listOf(priceFromParse, priceToParse, sizeParse)
    .any { it is OrderFlowNumberParser.ParseResult.Invalid }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 8.dp)
        .testTag("of_liq_level_sheet"),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = stringResource(
            when {
              wallFocusMode && editingItemId == null -> R.string.of_bm_add_wall_title
              wallFocusMode -> R.string.of_bm_edit_wall_title
              editingItemId == null -> R.string.of_liq_sheet_add_title
              else -> R.string.of_liq_sheet_edit_title
            },
          ),
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
          color = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.weight(1f),
        )
        if (onDelete != null) {
          IconButton(
            onClick = onDelete,
            modifier = Modifier.testTag("of_liq_delete_level_button"),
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
          color = MaterialTheme.colorScheme.tertiaryContainer,
          shape = MaterialTheme.shapes.small,
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Outlined.AutoAwesome,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onTertiaryContainer,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = stringResource(R.string.of_liq_ai_edited_becomes_user),
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
          }
        }
      }

      // Side selector (Bid/Ask when wallFocusMode, else Buy-side / Sell-side / Other)
      val sideOptions = remember(wallFocusMode) {
        if (wallFocusMode) {
          listOf<Pair<LiquiditySide?, Int>>(
            LiquiditySide.BUY_SIDE to R.string.of_liq_wall_side_bid,
            LiquiditySide.SELL_SIDE to R.string.of_liq_wall_side_ask,
          )
        } else {
          listOf<Pair<LiquiditySide?, Int>>(
            LiquiditySide.BUY_SIDE to LiquiditySide.BUY_SIDE.labelRes,
            LiquiditySide.SELL_SIDE to LiquiditySide.SELL_SIDE.labelRes,
            null to R.string.of_liq_side_unspecified,
          )
        }
      }
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = stringResource(R.string.of_liq_side_label),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        SingleChoiceSegmentedButtonRow(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("of_liq_side_selector"),
        ) {
          sideOptions.forEachIndexed { index, (option, labelRes) ->
            val tagSuffix = option?.name?.lowercase() ?: "other"
            SegmentedButton(
              selected = side == option,
              onClick = { sideName = option?.name },
              shape = SegmentedButtonDefaults.itemShape(
                index = index,
                count = sideOptions.size,
              ),
              label = {
                Text(
                  text = stringResource(labelRes),
                  maxLines = 1,
                  softWrap = false,
                  overflow = TextOverflow.Ellipsis,
                )
              },
              modifier = Modifier.testTag("of_liq_side_$tagSuffix"),
            )
          }
        }
      }

      // Level Type chips (omitted when adding/editing specifically from Resting orders in Section E)
      if (!wallFocusMode) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = stringResource(R.string.of_liq_type_label),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            LiquidityLevelType.entries.forEach { option ->
              val selected = levelType == option
              FilterChip(
                selected = selected,
                onClick = {
                  levelType = if (selected) null else option
                  showMissingRequiredError = false
                },
                label = { Text(text = stringResource(option.labelRes)) },
                modifier = Modifier.testTag("of_liq_type_${option.name.lowercase()}"),
              )
            }
          }
        }
      }

      // Price / Range inputs
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        FlowNumericTextField(
          value = priceFromText,
          onValueChange = {
            priceFromText = it
            showMissingRequiredError = false
          },
          label = stringResource(R.string.of_liq_price_from),
          placeholder = stringResource(R.string.of_liq_price_hint),
          parseResult = priceFromParse,
          forceShowError = showParseErrors,
          modifier = Modifier
            .weight(1f)
            .testTag("of_liq_price_from_input"),
        )
        FlowNumericTextField(
          value = priceToText,
          onValueChange = {
            priceToText = it
            showMissingRequiredError = false
          },
          label = stringResource(R.string.of_liq_price_to),
          placeholder = stringResource(R.string.of_liq_price_hint),
          parseResult = priceToParse,
          forceShowError = showParseErrors,
          modifier = Modifier
            .weight(1f)
            .testTag("of_liq_price_to_input"),
        )
      }

      if (showMissingRequiredError) {
        Text(
          text = stringResource(R.string.of_liq_validation_required),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.error,
        )
      }

      // Size + Unit
      FlowNumericTextField(
        value = sizeText,
        onValueChange = { sizeText = it },
        label = stringResource(R.string.of_liq_size),
        placeholder = stringResource(R.string.of_fp_number_hint),
        parseResult = sizeParse,
        forceShowError = showParseErrors,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("of_liq_size_input"),
      )

      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = stringResource(R.string.of_liq_size_unit),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          LiquiditySizeUnit.entries.forEach { option ->
            val selected = sizeUnit == option
            FilterChip(
              selected = selected,
              onClick = { sizeUnit = if (selected) null else option },
              label = { Text(text = stringResource(option.labelRes)) },
            )
          }
        }
      }

      // Heatmap intensity
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = stringResource(R.string.of_liq_intensity),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          LiquidityIntensity.entries.forEach { option ->
            val selected = intensity == option
            FilterChip(
              selected = selected,
              onClick = { intensity = if (selected) null else option },
              label = { Text(text = stringResource(option.labelRes)) },
            )
          }
        }
      }

      val isRestingWall = wallFocusMode || levelType == LiquidityLevelType.RESTING_WALL
      if (isRestingWall) {
        OutlinedTextField(
          value = ageText,
          onValueChange = { ageText = it },
          label = { Text(text = stringResource(R.string.of_liq_age)) },
          placeholder = { Text(text = stringResource(R.string.of_liq_age_hint)) },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("of_liq_age_input"),
        )
      }

      // Status
      val statusOptions = remember(wallFocusMode, status) {
        if (wallFocusMode) {
          val base = LiquidityStatus.RESTING_WALL_STATUSES
          if (status != null && status !in base) base + status!! else base
        } else {
          LiquidityStatus.entries
        }
      }
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = stringResource(R.string.of_liq_status),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          statusOptions.forEach { option ->
            val selected = status == option
            FilterChip(
              selected = selected,
              onClick = { status = if (selected) null else option },
              label = { Text(text = stringResource(option.labelRes)) },
              modifier = Modifier.testTag("of_liq_status_${option.name.lowercase()}"),
            )
          }
        }
      }

      if (isRestingWall) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = stringResource(R.string.of_liq_pulled_before_touch),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          val pulledOptions = remember {
            listOf<Pair<Boolean?, Int>>(
              null to R.string.order_flow_bool_unset,
              true to R.string.order_flow_bool_yes,
              false to R.string.order_flow_bool_no,
            )
          }
          SingleChoiceSegmentedButtonRow(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("of_liq_pulled_before_touch_selector"),
          ) {
            pulledOptions.forEachIndexed { index, (option, labelRes) ->
              SegmentedButton(
                selected = pulledBeforeTouch == option,
                onClick = { pulledBeforeTouch = option },
                shape = SegmentedButtonDefaults.itemShape(
                  index = index,
                  count = pulledOptions.size,
                ),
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
      }

      // Role
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = stringResource(R.string.of_liq_role),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          LiquidityRole.entries.forEach { option ->
            val selected = role == option
            FilterChip(
              selected = selected,
              onClick = { role = if (selected) null else option },
              label = { Text(text = stringResource(option.labelRes)) },
            )
          }
        }
      }

      // Touched time
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .clip(MaterialTheme.shapes.small)
          .clickable { showTimePicker = true }
          .testTag("of_liq_time_row"),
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
              text = stringResource(R.string.of_liq_touched_time, chartTimezone),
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

      // Notes
      OutlinedTextField(
        value = notes,
        onValueChange = { notes = it },
        label = { Text(text = stringResource(R.string.of_field_notes)) },
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 76.dp)
          .testTag("of_liq_notes_input"),
      )

      // Bottom buttons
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
            if (hasParseError) {
              showParseErrors = true
              return@Button
            }
            val parsedFrom = (priceFromParse as? OrderFlowNumberParser.ParseResult.Valid)?.value
            val parsedTo = (priceToParse as? OrderFlowNumberParser.ParseResult.Valid)?.value
            if (parsedFrom == null && parsedTo == null && levelType == null) {
              showMissingRequiredError = true
              return@Button
            }
            val resolvedWallSide = if (levelType == LiquidityLevelType.RESTING_WALL) {
              when (side) {
                LiquiditySide.BUY_SIDE -> "BID"
                LiquiditySide.SELL_SIDE -> "ASK"
                null -> initialLevel.wallSide
              }
            } else {
              initialLevel.wallSide
            }
            val level = LiquidityLevelData(
              side = side,
              levelType = levelType,
              priceFrom = parsedFrom,
              priceTo = parsedTo,
              size = (sizeParse as? OrderFlowNumberParser.ParseResult.Valid)?.value,
              sizeUnit = sizeUnit,
              age = ageText.trim().ifEmpty { null },
              intensity = intensity,
              status = status,
              pulledBeforeTouch = pulledBeforeTouch,
              timeMillis = timeMillis,
              role = role,
              wallSide = resolvedWallSide,
              liqSide = initialLevel.liqSide,
              origin = initialLevel.origin,
              notes = notes.trim().ifEmpty { null },
              symbol = initialLevel.symbol,
            )
            onSave(level)
          },
          modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .testTag("of_liq_save_level_button"),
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
      title = stringResource(R.string.of_liq_touched_time, chartTimezone),
      timezoneId = chartTimezone,
      initialMillis = defaultInitial,
      onDismiss = { showTimePicker = false },
      onConfirm = { picked ->
        showTimePicker = false
        timeMillis = picked
      },
    )
  }
}

internal fun formatLiquidityPriceRange(level: LiquidityLevelData): String {
  val bounds = level.normalizedBounds() ?: return TradeCalculator.MISSING_DISPLAY
  val low = TradeCalculator.formatAmount(bounds.first)
  return if (level.hasRange()) {
    val high = TradeCalculator.formatAmount(bounds.second)
    "$low – $high"
  } else {
    low
  }
}
