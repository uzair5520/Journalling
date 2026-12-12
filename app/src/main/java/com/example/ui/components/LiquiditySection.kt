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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.BuiltInObservationField
import com.example.model.LiquidityIntensity
import com.example.model.LiquidityLevelData
import com.example.model.LiquidityLevelType
import com.example.model.LiquidityRole
import com.example.model.LiquiditySide
import com.example.model.LiquiditySizeUnit
import com.example.model.LiquidityStatus
import com.example.model.LiquiditySummary
import com.example.model.MAX_LIQUIDITY_LEVELS_PER_TRADE
import com.example.model.NearestLiquidityLevel
import com.example.model.ObservationFieldDef
import com.example.model.ObservationValueType
import com.example.model.OrderFlowInputValue
import com.example.model.OrderFlowNumberParser
import com.example.model.TradeCalculator
import com.example.model.TradeFlowItem
import com.example.model.TradeSessionClassifier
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
  summary: LiquiditySummary,
  entryPrice: BigDecimal?,
  stopLoss: BigDecimal?,
  takeProfit: BigDecimal?,
  chartTimezone: String,
  tradeDateMillis: Long,
  entryTimeMillis: Long?,
  formResetKey: Any,
  onFieldTextChange: (String, String) -> Unit,
  onFieldBoolChange: (String, Boolean?) -> Unit,
  onSaveLevel: (editingItemId: String?, level: LiquidityLevelData) -> Unit,
  onDeleteLevel: (itemId: String) -> Unit,
  onLimitReached: () -> Unit,
  onMoveCustomField: (String, Boolean) -> Unit,
  onRenameCustomField: (ObservationFieldDef) -> Unit,
  onHideCustomField: (String) -> Unit,
  onOpenAddCustomField: () -> Unit,
) {
  val tradeColors = LocalTradeColors.current

  val buySideLevels = remember(levels) {
    levels.filter { it.second.side == LiquiditySide.BUY_SIDE }
  }
  val sellSideLevels = remember(levels) {
    levels.filter { it.second.side == LiquiditySide.SELL_SIDE }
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

  var showLevelDialog by rememberSaveable { mutableStateOf(false) }
  var editingLevelItemId by rememberSaveable { mutableStateOf<String?>(null) }
  var dialogInitialSideName by rememberSaveable { mutableStateOf(LiquiditySide.BUY_SIDE.name) }
  var dialogInitialTypeName by rememberSaveable { mutableStateOf<String?>(null) }
  var derivativesExpanded by rememberSaveable { mutableStateOf(false) }

  val openAddLevel: (LiquiditySide, LiquidityLevelType?) -> Unit = { side, presetType ->
    if (levels.size >= MAX_LIQUIDITY_LEVELS_PER_TRADE) {
      onLimitReached()
    } else {
      editingLevelItemId = null
      dialogInitialSideName = side.name
      dialogInitialTypeName = presetType?.name
      showLevelDialog = true
    }
  }

  val openEditLevel: (String) -> Unit = { itemId ->
    editingLevelItemId = itemId
    dialogInitialTypeName = null
    showLevelDialog = true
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
    onLevelClick = openEditLevel,
  )

  // 3. Buy-side Liquidity Group
  LiquiditySideGroupCard(
    side = LiquiditySide.BUY_SIDE,
    title = stringResource(R.string.of_liq_buy_side_group),
    accentColor = tradeColors.loss,
    headerContainerColor = tradeColors.lossContainer,
    groupLevels = buySideLevels,
    totalCount = levels.size,
    chartTimezone = chartTimezone,
    onAddClick = { openAddLevel(LiquiditySide.BUY_SIDE, null) },
    onPresetClick = { preset -> openAddLevel(LiquiditySide.BUY_SIDE, preset) },
    onRowClick = openEditLevel,
    testTag = "of_liq_buy_side_group",
  )

  // 4. Sell-side Liquidity Group
  LiquiditySideGroupCard(
    side = LiquiditySide.SELL_SIDE,
    title = stringResource(R.string.of_liq_sell_side_group),
    accentColor = tradeColors.profit,
    headerContainerColor = tradeColors.profitContainer,
    groupLevels = sellSideLevels,
    totalCount = levels.size,
    chartTimezone = chartTimezone,
    onAddClick = { openAddLevel(LiquiditySide.SELL_SIDE, null) },
    onPresetClick = { preset -> openAddLevel(LiquiditySide.SELL_SIDE, preset) },
    onRowClick = openEditLevel,
    testTag = "of_liq_sell_side_group",
  )

  // 5. Kept Section D built-in controls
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

  // 6. Legacy text fields (only rendered if non-blank on an existing trade)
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

  // 7. User-defined Section D custom fields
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

  // 8. Collapsed-by-default "Derivatives context" expandable group (CoinGlass & Bookmap fields)
  val derivativesFilledCount = remember(derivativesFields, valuesByKey) {
    derivativesFields.count { def ->
      !(valuesByKey[def.key] ?: OrderFlowInputValue()).isEmptyFor(def.valueType)
    }
  }
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("of_liq_derivatives_card"),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    shape = MaterialTheme.shapes.small,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
            text = stringResource(R.string.of_liq_derivatives_context_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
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
            if (derivativesExpanded) R.string.trade_section_collapse_cd else R.string.trade_section_expand_cd,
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
          if (derivativesFields.isEmpty()) {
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
            derivativesFields.forEachIndexed { index, custom ->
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
                canMoveDown = index < derivativesFields.lastIndex,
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

  if (showLevelDialog) {
    val editingPair = editingLevelItemId?.let { id -> levels.firstOrNull { it.first.id == id } }
    val initialLevel = editingPair?.second ?: LiquidityLevelData(
      side = LiquiditySide.fromWire(dialogInitialSideName),
      levelType = LiquidityLevelType.fromWire(dialogInitialTypeName),
    )
    AddEditLiquidityLevelDialog(
      editingItemId = editingPair?.first?.id,
      initialLevel = initialLevel,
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
          color = if (nearest.level.side == LiquiditySide.BUY_SIDE) {
            tradeColors.loss
          } else {
            tradeColors.profit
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
private fun LiquidityLadderCard(
  levels: List<Pair<TradeFlowItem, LiquidityLevelData>>,
  entryPrice: BigDecimal?,
  stopLoss: BigDecimal?,
  takeProfit: BigDecimal?,
  onLevelClick: (String) -> Unit,
) {
  val pricedLevels = remember(levels) {
    levels.filter { it.second.normalizedBounds() != null }
  }
  val hasAnyPlot = pricedLevels.isNotEmpty() || entryPrice != null || stopLoss != null || takeProfit != null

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
      if (!hasAnyPlot) {
        Text(
          text = stringResource(R.string.of_liq_ladder_empty),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        LiquidityLadderCanvas(
          pricedLevels = pricedLevels,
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
    }
  }
}

private data class LadderPlottedLevel(
  val itemId: String,
  val minPrice: Double,
  val maxPrice: Double,
  val isRange: Boolean,
  val side: LiquiditySide,
  val labelText: String,
)

private data class LadderTapZone(
  val itemId: String,
  val topY: Float,
  val bottomY: Float,
  val centerY: Float,
)

@Composable
private fun LiquidityLadderCanvas(
  pricedLevels: List<Pair<TradeFlowItem, LiquidityLevelData>>,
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
  val entryLabel = stringResource(R.string.of_liq_ladder_entry)
  val slLabel = stringResource(R.string.of_liq_ladder_stop_loss)
  val tpLabel = stringResource(R.string.of_liq_ladder_take_profit)

  val textMeasurer = rememberTextMeasurer()
  val labelTextStyle = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum")

  // Build resolved strings once when levels change
  val plottedLevels = pricedLevels.mapNotNull { (item, level) ->
    val bounds = level.normalizedBounds() ?: return@mapNotNull null
    val typeShort = level.levelType?.let { stringResource(it.labelRes) }
    val priceStr = formatLiquidityPriceRange(level)
    val label = if (typeShort != null) "$typeShort · $priceStr" else priceStr
    LadderPlottedLevel(
      itemId = item.id,
      minPrice = bounds.first.toDouble(),
      maxPrice = bounds.second.toDouble(),
      isRange = level.hasRange(),
      side = level.side,
      labelText = label,
    )
  }

  val tapZonesState = remember { mutableStateOf<List<LadderTapZone>>(emptyList()) }
  val currentOnLevelClick by rememberUpdatedState(onLevelClick)

  Box(
    modifier = modifier
      .pointerInput(plottedLevels, entryPrice, stopLoss, takeProfit) {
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
        val plotLeft = padLeft + 52.dp.toPx()
        val plotRight = (size.width - padRight).coerceAtLeast(plotLeft + 10f)
        val plotWidth = (plotRight - plotLeft).coerceAtLeast(1f)
        val plotHeight = (size.height - (padY * 2f)).coerceAtLeast(1f)

        val allPrices = buildList {
          plottedLevels.forEach {
            add(it.minPrice)
            add(it.maxPrice)
          }
          entryPrice?.toDouble()?.let(::add)
          stopLoss?.toDouble()?.let(::add)
          takeProfit?.toDouble()?.let(::add)
        }
        val rawMin = allPrices.minOrNull() ?: 0.0
        val rawMax = allPrices.maxOrNull() ?: 1.0
        val rawSpan = rawMax - rawMin
        val margin = if (rawSpan > 0.0) rawSpan * 0.10 else abs(rawMax).coerceAtLeast(1.0) * 0.05
        val domainMin = rawMin - margin
        val domainMax = rawMax + margin
        val domainSpan = (domainMax - domainMin).takeIf { it > 0.0 } ?: 1.0

        fun yFor(price: Double): Float {
          val fraction = ((price - domainMin) / domainSpan).toFloat().coerceIn(0f, 1f)
          return padY + plotHeight - (fraction * plotHeight)
        }

        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
        val levelStrokePx = 2.dp.toPx()
        val refStrokePx = 1.75.dp.toPx()
        val axisStrokePx = 1.dp.toPx()

        val buyBandColor = lerp(surfaceColor, tradeColors.loss, 0.20f)
        val sellBandColor = lerp(surfaceColor, tradeColors.profit, 0.20f)

        // Pre-measure axis min/mid/max tick labels
        val maxTickText = TradeCalculator.formatAmount(BigDecimal.valueOf(domainMax))
        val minTickText = TradeCalculator.formatAmount(BigDecimal.valueOf(domainMin))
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
          val layout: TextLayoutResult,
        )

        val cachedLevels = plottedLevels.map { lvl ->
          val sideColor = if (lvl.side == LiquiditySide.BUY_SIDE) tradeColors.loss else tradeColors.profit
          val bandColor = if (lvl.side == LiquiditySide.BUY_SIDE) buyBandColor else sellBandColor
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

        onDrawBehind {
          // Vertical price scale divider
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

          // Liquidity bands and level lines
          for (lvl in cachedLevels) {
            if (lvl.isRange && (lvl.bottomY - lvl.topY) >= 2f) {
              drawRect(
                color = lvl.bandColor,
                topLeft = Offset(plotLeft, lvl.topY),
                size = Size(plotWidth, lvl.bottomY - lvl.topY),
              )
              drawLine(
                color = lvl.sideColor,
                start = Offset(plotLeft, lvl.topY),
                end = Offset(plotRight, lvl.topY),
                strokeWidth = axisStrokePx,
              )
              drawLine(
                color = lvl.sideColor,
                start = Offset(plotLeft, lvl.bottomY),
                end = Offset(plotRight, lvl.bottomY),
                strokeWidth = axisStrokePx,
              )
            } else {
              drawLine(
                color = lvl.sideColor,
                start = Offset(plotLeft, lvl.topY),
                end = Offset(plotRight, lvl.topY),
                strokeWidth = levelStrokePx,
              )
            }
            val labelX = (plotLeft + 6f).coerceAtMost(plotRight - lvl.layout.size.width - textPadEnd)
            val labelY = (((lvl.topY + lvl.bottomY) / 2f) - lvl.layout.size.height - 2f)
              .coerceIn(2f, size.height - lvl.layout.size.height - 2f)
            drawText(
              textLayoutResult = lvl.layout,
              topLeft = Offset(labelX.coerceAtLeast(plotLeft + 4f), labelY),
            )
          }

          // Entry, SL, TP reference lines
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LiquiditySideGroupCard(
  side: LiquiditySide,
  title: String,
  accentColor: Color,
  headerContainerColor: Color,
  groupLevels: List<Pair<TradeFlowItem, LiquidityLevelData>>,
  totalCount: Int,
  chartTimezone: String,
  onAddClick: () -> Unit,
  onPresetClick: (LiquidityLevelType) -> Unit,
  onRowClick: (String) -> Unit,
  testTag: String,
) {
  val presets = remember(side) { LiquidityLevelType.commonPresetsFor(side) }

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag(testTag),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    shape = MaterialTheme.shapes.small,
    border = BorderStroke(1.5.dp, accentColor),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .background(headerContainerColor)
          .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = accentColor,
          )
          Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(999.dp),
          ) {
            Text(
              text = stringResource(R.string.of_liq_count_badge, groupLevels.size),
              style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
              ),
              color = accentColor,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            )
          }
        }

        OutlinedButton(
          onClick = onAddClick,
          enabled = totalCount < MAX_LIQUIDITY_LEVELS_PER_TRADE,
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
          modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .testTag("of_liq_add_${side.name.lowercase()}"),
        ) {
          Icon(
            imageVector = Icons.Outlined.Add,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(text = stringResource(R.string.of_liq_add_level))
        }
      }

      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        // Quick chips for common level types
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          presets.forEach { preset ->
            FilterChip(
              selected = false,
              enabled = totalCount < MAX_LIQUIDITY_LEVELS_PER_TRADE,
              onClick = { onPresetClick(preset) },
              label = {
                Text(
                  text = "+ ${stringResource(preset.labelRes)}",
                  style = MaterialTheme.typography.labelMedium,
                )
              },
              modifier = Modifier.testTag("of_liq_preset_${side.name.lowercase()}_${preset.name.lowercase()}"),
            )
          }
        }

        if (groupLevels.isEmpty()) {
          Text(
            text = stringResource(R.string.of_liq_empty_group),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            groupLevels.forEach { (item, level) ->
              LiquidityLevelRowCard(
                item = item,
                level = level,
                accentColor = accentColor,
                chartTimezone = chartTimezone,
                onClick = { onRowClick(item.id) },
              )
            }
          }
        }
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
  onClick: () -> Unit,
) {
  val priceText = formatLiquidityPriceRange(level)
  val typeLabel = level.levelType?.let { stringResource(it.labelRes) }
  val sizeText = level.size?.let { s ->
    val formatted = OrderFlowNumberParser.formatCompact(s)
    val unitLabel = level.sizeUnit?.let { stringResource(it.labelRes) }
    if (unitLabel != null) "$formatted $unitLabel" else formatted
  }

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .defaultMinSize(minHeight = 48.dp)
      .clip(MaterialTheme.shapes.small)
      .clickable(onClick = onClick)
      .testTag("of_liq_level_row_${item.id}"),
    color = MaterialTheme.colorScheme.surfaceContainer,
    shape = MaterialTheme.shapes.small,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
        Text(
          text = typeLabel ?: priceText,
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
          color = accentColor,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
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

      val hasBadges = sizeText != null || level.status != null || level.intensity != null || level.role != null
      if (hasBadges) {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          if (sizeText != null) {
            LevelTagChip(text = sizeText)
          }
          level.status?.let {
            LevelTagChip(text = stringResource(it.labelRes))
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AddEditLiquidityLevelDialog(
  editingItemId: String?,
  initialLevel: LiquidityLevelData,
  chartTimezone: String,
  tradeDateMillis: Long,
  entryTimeMillis: Long?,
  onDismiss: () -> Unit,
  onSave: (LiquidityLevelData) -> Unit,
  onDelete: (() -> Unit)?,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  var side by rememberSaveable(editingItemId) { mutableStateOf(initialLevel.side) }
  var levelType by rememberSaveable(editingItemId) { mutableStateOf(initialLevel.levelType) }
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
  var intensity by rememberSaveable(editingItemId) { mutableStateOf(initialLevel.intensity) }
  var status by rememberSaveable(editingItemId) { mutableStateOf(initialLevel.status) }
  var role by rememberSaveable(editingItemId) { mutableStateOf(initialLevel.role) }
  var timeMillis by rememberSaveable(editingItemId) { mutableStateOf(initialLevel.timeMillis) }
  var notes by rememberSaveable(editingItemId) { mutableStateOf(initialLevel.notes.orEmpty()) }

  var showParseErrors by rememberSaveable { mutableStateOf(false) }
  var showMissingRequiredError by rememberSaveable { mutableStateOf(false) }
  var showTimePicker by rememberSaveable { mutableStateOf(false) }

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
            if (editingItemId == null) R.string.of_liq_sheet_add_title else R.string.of_liq_sheet_edit_title,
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

      // Side selector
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
          LiquiditySide.entries.forEachIndexed { index, option ->
            SegmentedButton(
              selected = side == option,
              onClick = { side = option },
              shape = SegmentedButtonDefaults.itemShape(
                index = index,
                count = LiquiditySide.entries.size,
              ),
              label = {
                Text(
                  text = stringResource(option.labelRes),
                  maxLines = 1,
                  softWrap = false,
                  overflow = TextOverflow.Ellipsis,
                )
              },
              modifier = Modifier.testTag("of_liq_side_${option.name.lowercase()}"),
            )
          }
        }
      }

      // Level Type chips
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

      // Status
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
          LiquidityStatus.entries.forEach { option ->
            val selected = status == option
            FilterChip(
              selected = selected,
              onClick = { status = if (selected) null else option },
              label = { Text(text = stringResource(option.labelRes)) },
            )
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
            val level = LiquidityLevelData(
              side = side,
              levelType = levelType,
              priceFrom = parsedFrom,
              priceTo = parsedTo,
              size = (sizeParse as? OrderFlowNumberParser.ParseResult.Valid)?.value,
              sizeUnit = sizeUnit,
              intensity = intensity,
              status = status,
              timeMillis = timeMillis,
              role = role,
              notes = notes.trim().ifEmpty { null },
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

private fun formatLiquidityPriceRange(level: LiquidityLevelData): String {
  val bounds = level.normalizedBounds() ?: return TradeCalculator.MISSING_DISPLAY
  val low = TradeCalculator.formatAmount(bounds.first)
  return if (level.hasRange()) {
    val high = TradeCalculator.formatAmount(bounds.second)
    "$low – $high"
  } else {
    low
  }
}
