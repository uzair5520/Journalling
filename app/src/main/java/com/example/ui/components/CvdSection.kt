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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.CvdDirection
import com.example.model.CvdPointData
import com.example.model.CvdSeriesCalculator
import com.example.model.CvdType
import com.example.model.ObservationValueType
import com.example.model.OrderFlowFieldCatalog
import com.example.model.OrderFlowInputValue
import com.example.model.OrderFlowNumberParser
import com.example.model.TradeCalculator
import com.example.model.TradeFlowItem
import com.example.model.TradeSessionClassifier
import com.example.ui.theme.LocalTradeColors
import java.math.BigDecimal

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CvdSection(
  valuesByKey: Map<String, OrderFlowInputValue>,
  series: List<CvdSeriesCalculator.CvdChartPoint>,
  manualPoints: List<Pair<TradeFlowItem, CvdPointData>>,
  chartTimezone: String,
  tradeDateMillis: Long,
  entryTimeMillis: Long?,
  isEntryOverridden: Boolean,
  isExitOverridden: Boolean,
  isDirectionOverridden: Boolean,
  formResetKey: Any = 0,
  onFieldTextChange: (String, String) -> Unit,
  onFieldBoolChange: (String, Boolean?) -> Unit,
  onResetEntryAuto: () -> Unit,
  onResetExitAuto: () -> Unit,
  onResetDirectionAuto: () -> Unit,
  onSaveCvdPoint: (editingItemId: String?, point: CvdPointData) -> Unit,
  onDeleteCvdPoint: (itemId: String) -> Unit,
) {
  val tradeColors = LocalTradeColors.current

  var showCvdPointDialog by rememberSaveable { mutableStateOf(false) }
  var editingPointItemId by rememberSaveable { mutableStateOf<String?>(null) }

  // 1. Auto CVD line chart + point list
  Text(
    text = stringResource(R.string.of_cvd_series_title),
    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
    color = MaterialTheme.colorScheme.onSurface,
  )

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("of_cvd_chart_card"),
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
      if (series.isEmpty()) {
        Text(
          text = stringResource(R.string.of_cvd_series_empty),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        CvdLineChart(
          points = series,
          modifier = Modifier
            .fillMaxWidth()
            .height(144.dp)
            .testTag("of_cvd_canvas_chart"),
        )

        val hasShownPoints = series.any { it.isChartShown }
        val hasManualPoints = series.any { it.isManualPoint }
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          LegendItem(
            color = if (hasManualPoints && !series.any { !it.isManualPoint }) {
              MaterialTheme.colorScheme.secondary
            } else {
              MaterialTheme.colorScheme.primary
            },
            label = stringResource(
              if (hasManualPoints && !series.any { !it.isManualPoint }) {
                R.string.of_cvd_legend_manual
              } else {
                R.string.of_cvd_legend_computed
              },
            ),
          )
          if (hasShownPoints) {
            LegendItem(
              color = MaterialTheme.colorScheme.tertiary,
              label = stringResource(R.string.of_cvd_legend_shown),
            )
          }
        }

        // Scrollable list of values
        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.testTag("of_cvd_values_list"),
        ) {
          itemsIndexed(
            items = series,
            key = { _, point -> point.id },
          ) { index, point ->
            val timeText = point.timeMillis?.let {
              TradeSessionClassifier.formatTimeInZone(it, chartTimezone)
            } ?: "#${index + 1}"
            val valColor = when {
              point.value.compareTo(BigDecimal.ZERO) > 0 -> tradeColors.profit
              point.value.compareTo(BigDecimal.ZERO) < 0 -> tradeColors.loss
              else -> MaterialTheme.colorScheme.onSurface
            }
            Surface(
              color = if (point.isChartShown) {
                lerp(MaterialTheme.colorScheme.surfaceContainer, MaterialTheme.colorScheme.tertiary, 0.16f)
              } else {
                MaterialTheme.colorScheme.surfaceContainer
              },
              shape = RoundedCornerShape(8.dp),
              border = BorderStroke(
                width = 1.dp,
                color = if (point.isChartShown) {
                  MaterialTheme.colorScheme.tertiary
                } else {
                  MaterialTheme.colorScheme.outlineVariant
                },
              ),
            ) {
              Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Text(
                    text = timeText,
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  if (point.isChartShown) {
                    Text(
                      text = "• ${stringResource(R.string.of_cvd_legend_shown)}",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.tertiary,
                    )
                  }
                }
                Text(
                  text = OrderFlowNumberParser.formatSignedCompact(point.value),
                  style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum",
                  ),
                  color = valColor,
                )
                if (!point.label.isNullOrBlank()) {
                  Text(
                    text = point.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  // Mandatory CoinGlass visible-window note under the chart
  Text(
    text = stringResource(R.string.of_cvd_visible_window_note),
    style = MaterialTheme.typography.bodySmall,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier = Modifier.testTag("of_cvd_visible_window_note"),
  )

  // 2. Entry, Exit, and auto Change (exit - entry)
  val entryRaw = valuesByKey[OrderFlowFieldCatalog.KEY_CVD_AT_ENTRY]?.textValue.orEmpty()
  val exitRaw = valuesByKey[OrderFlowFieldCatalog.KEY_CVD_AT_EXIT]?.textValue.orEmpty()
  val entryParse = remember(entryRaw) { OrderFlowNumberParser.parse(entryRaw) }
  val exitParse = remember(exitRaw) { OrderFlowNumberParser.parse(exitRaw) }
  val entryDec = (entryParse as? OrderFlowNumberParser.ParseResult.Valid)?.value
  val exitDec = (exitParse as? OrderFlowNumberParser.ParseResult.Valid)?.value

  val hasAutoEntry = remember(series, entryTimeMillis) {
    CvdSeriesCalculator.findNearestValue(series, entryTimeMillis) != null
  }

  Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
    FlowNumericTextField(
      value = entryRaw,
      onValueChange = { onFieldTextChange(OrderFlowFieldCatalog.KEY_CVD_AT_ENTRY, it) },
      label = stringResource(R.string.of_cvd_at_entry),
      placeholder = stringResource(R.string.of_fp_number_hint),
      parseResult = entryParse,
      debounced = true,
      resetKey = formResetKey,
      modifier = Modifier
        .fillMaxWidth()
        .testTag("of_field_${OrderFlowFieldCatalog.KEY_CVD_AT_ENTRY}"),
    )
    if (isEntryOverridden && hasAutoEntry) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
      ) {
        TextButton(
          onClick = onResetEntryAuto,
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
          modifier = Modifier.testTag("of_cvd_entry_use_auto"),
        ) {
          Text(text = stringResource(R.string.of_cvd_use_auto))
        }
      }
    } else if (!isEntryOverridden && entryDec != null) {
      Text(
        text = stringResource(R.string.of_cvd_auto_badge),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
      )
    }
  }

  Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
    FlowNumericTextField(
      value = exitRaw,
      onValueChange = { onFieldTextChange(OrderFlowFieldCatalog.KEY_CVD_AT_EXIT, it) },
      label = stringResource(R.string.of_cvd_at_exit),
      placeholder = stringResource(R.string.of_fp_number_hint),
      parseResult = exitParse,
      debounced = true,
      resetKey = formResetKey,
      modifier = Modifier
        .fillMaxWidth()
        .testTag("of_field_${OrderFlowFieldCatalog.KEY_CVD_AT_EXIT}"),
    )
    if (isExitOverridden && series.any { it.timeMillis != null }) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
      ) {
        TextButton(
          onClick = onResetExitAuto,
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
          modifier = Modifier.testTag("of_cvd_exit_use_auto"),
        ) {
          Text(text = stringResource(R.string.of_cvd_use_auto))
        }
      }
    } else if (!isExitOverridden && exitDec != null) {
      Text(
        text = stringResource(R.string.of_cvd_auto_badge),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
      )
    }
  }

  val cvdChange = remember(entryDec, exitDec) {
    if (entryDec != null && exitDec != null) exitDec.subtract(entryDec) else null
  }
  val changeColor = when {
    cvdChange == null -> MaterialTheme.colorScheme.onSurfaceVariant
    cvdChange.compareTo(BigDecimal.ZERO) > 0 -> tradeColors.profit
    cvdChange.compareTo(BigDecimal.ZERO) < 0 -> tradeColors.loss
    else -> MaterialTheme.colorScheme.onSurface
  }
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("of_cvd_change_card"),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    shape = MaterialTheme.shapes.small,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = stringResource(R.string.of_cvd_change),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = OrderFlowNumberParser.formatSignedCompact(cvdChange),
        style = MaterialTheme.typography.titleSmall.copy(
          fontWeight = FontWeight.SemiBold,
          fontFeatureSettings = "tnum",
        ),
        color = changeColor,
      )
    }
  }

  // 3. Direction (Auto + Editable) & CVD Type
  val currentDir = valuesByKey[OrderFlowFieldCatalog.KEY_CVD_DIRECTION]?.textValue.orEmpty()
  val hasAutoDirection = remember(entryDec, exitDec, series) {
    CvdSeriesCalculator.suggestDirection(entryDec, exitDec, series) != null
  }
  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = stringResource(R.string.of_cvd_direction),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      if (isDirectionOverridden && hasAutoDirection) {
        TextButton(
          onClick = onResetDirectionAuto,
          contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
          modifier = Modifier.testTag("of_cvd_direction_use_auto"),
        ) {
          Text(text = stringResource(R.string.of_cvd_use_auto))
        }
      } else if (!isDirectionOverridden && currentDir.isNotEmpty()) {
        Text(
          text = stringResource(R.string.of_cvd_auto_badge),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.primary,
        )
      }
    }
    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
      modifier = Modifier.testTag("of_field_${OrderFlowFieldCatalog.KEY_CVD_DIRECTION}"),
    ) {
      CvdDirection.entries.forEach { dir ->
        val selected = currentDir.equals(dir.wireValue, ignoreCase = true)
        FilterChip(
          selected = selected,
          onClick = {
            onFieldTextChange(
              OrderFlowFieldCatalog.KEY_CVD_DIRECTION,
              if (selected) "" else dir.wireValue,
            )
          },
          label = { Text(text = stringResource(dir.labelRes)) },
        )
      }
    }
  }

  val currentType = valuesByKey[OrderFlowFieldCatalog.KEY_CVD_TYPE]?.textValue.orEmpty()
  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Text(
      text = stringResource(R.string.of_cvd_type),
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurface,
    )
    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
      modifier = Modifier.testTag("of_field_${OrderFlowFieldCatalog.KEY_CVD_TYPE}"),
    ) {
      CvdType.entries.forEach { type ->
        val selected = currentType.equals(type.wireValue, ignoreCase = true)
        FilterChip(
          selected = selected,
          onClick = {
            onFieldTextChange(
              OrderFlowFieldCatalog.KEY_CVD_TYPE,
              if (selected) "" else type.wireValue,
            )
          },
          label = { Text(text = stringResource(type.labelRes)) },
        )
      }
    }
  }

  // 4. Yes/No toggles
  listOf(
    OrderFlowFieldCatalog.KEY_CVD_DELTA_DIVERGENCE to R.string.of_cvd_delta_divergence,
    OrderFlowFieldCatalog.KEY_CVD_PRICE_CVD_DIVERGENCE to R.string.of_cvd_price_cvd_divergence,
    OrderFlowFieldCatalog.KEY_CVD_DELTA_CONFIRMATION to R.string.of_cvd_delta_confirmation,
    OrderFlowFieldCatalog.KEY_CVD_ABSORPTION_SEEN to R.string.of_cvd_absorption_seen,
  ).forEach { (key, labelRes) ->
    OrderFlowFieldControl(
      fieldKey = key,
      label = stringResource(labelRes),
      valueType = ObservationValueType.YES_NO,
      choices = emptyList(),
      multiline = false,
      currentValue = valuesByKey[key] ?: OrderFlowInputValue(),
      onTextChange = { text -> onFieldTextChange(key, text) },
      onBoolChange = { bool -> onFieldBoolChange(key, bool) },
    )
  }

  // 5. Two price swing references for divergence
  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Text(
      text = stringResource(R.string.of_cvd_divergence_prices_label),
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurface,
    )
    val price1Raw = valuesByKey[OrderFlowFieldCatalog.KEY_CVD_DIVERGENCE_PRICE_1]?.textValue.orEmpty()
    val price2Raw = valuesByKey[OrderFlowFieldCatalog.KEY_CVD_DIVERGENCE_PRICE_2]?.textValue.orEmpty()
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      FlowNumericTextField(
        value = price1Raw,
        onValueChange = { onFieldTextChange(OrderFlowFieldCatalog.KEY_CVD_DIVERGENCE_PRICE_1, it) },
        label = stringResource(R.string.of_cvd_divergence_price_1),
        parseResult = OrderFlowNumberParser.parse(price1Raw),
        debounced = true,
        resetKey = formResetKey,
        modifier = Modifier
          .weight(1f)
          .testTag("of_field_${OrderFlowFieldCatalog.KEY_CVD_DIVERGENCE_PRICE_1}"),
      )
      FlowNumericTextField(
        value = price2Raw,
        onValueChange = { onFieldTextChange(OrderFlowFieldCatalog.KEY_CVD_DIVERGENCE_PRICE_2, it) },
        label = stringResource(R.string.of_cvd_divergence_price_2),
        parseResult = OrderFlowNumberParser.parse(price2Raw),
        debounced = true,
        resetKey = formResetKey,
        modifier = Modifier
          .weight(1f)
          .testTag("of_field_${OrderFlowFieldCatalog.KEY_CVD_DIVERGENCE_PRICE_2}"),
      )
    }
  }

  // 6. Manual CVD points for charts without candle data
  HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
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
        text = stringResource(R.string.of_cvd_manual_points_title),
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = stringResource(R.string.of_cvd_manual_points_subtitle),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    OutlinedButton(
      onClick = {
        editingPointItemId = null
        showCvdPointDialog = true
      },
      modifier = Modifier
        .defaultMinSize(minHeight = 48.dp)
        .testTag("of_cvd_add_point_button"),
    ) {
      Icon(
        imageVector = Icons.Outlined.Add,
        contentDescription = null,
        modifier = Modifier.size(18.dp),
      )
      Spacer(modifier = Modifier.width(6.dp))
      Text(text = stringResource(R.string.of_cvd_add_point))
    }
  }

  if (manualPoints.isNotEmpty()) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
      manualPoints.forEach { (item, point) ->
        val timeText = point.timeMillis?.let {
          TradeSessionClassifier.formatTimeInZone(it, chartTimezone)
        } ?: TradeCalculator.MISSING_DISPLAY
        val valColor = when {
          point.value == null -> MaterialTheme.colorScheme.onSurfaceVariant
          point.value.compareTo(BigDecimal.ZERO) > 0 -> tradeColors.profit
          point.value.compareTo(BigDecimal.ZERO) < 0 -> tradeColors.loss
          else -> MaterialTheme.colorScheme.onSurface
        }
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable {
              editingPointItemId = item.id
              showCvdPointDialog = true
            }
            .testTag("of_cvd_manual_point_${item.id}"),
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
            Text(
              text = timeText,
              style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = point.label.orEmpty(),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            Text(
              text = OrderFlowNumberParser.formatSignedCompact(point.value),
              style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
              ),
              color = valColor,
            )
          }
        }
      }
    }
  }

  // 7. Notes
  DebouncedOutlinedTextField(
    value = valuesByKey[OrderFlowFieldCatalog.KEY_CVD_NOTES]?.textValue.orEmpty(),
    onCommit = { onFieldTextChange(OrderFlowFieldCatalog.KEY_CVD_NOTES, it) },
    resetKey = formResetKey,
    label = { Text(text = stringResource(R.string.of_field_notes)) },
    modifier = Modifier
      .fillMaxWidth()
      .heightIn(min = 84.dp)
      .testTag("of_field_${OrderFlowFieldCatalog.KEY_CVD_NOTES}"),
  )

  if (showCvdPointDialog) {
    val editingPair = editingPointItemId?.let { id -> manualPoints.firstOrNull { it.first.id == id } }
    AddEditCvdPointDialog(
      editingItemId = editingPair?.first?.id,
      initialPoint = editingPair?.second ?: CvdPointData(),
      chartTimezone = chartTimezone,
      tradeDateMillis = tradeDateMillis,
      entryTimeMillis = entryTimeMillis,
      onDismiss = {
        showCvdPointDialog = false
        editingPointItemId = null
      },
      onSave = { point ->
        showCvdPointDialog = false
        val id = editingPointItemId
        editingPointItemId = null
        onSaveCvdPoint(id, point)
      },
      onDelete = editingPair?.first?.id?.let { itemId ->
        {
          showCvdPointDialog = false
          editingPointItemId = null
          onDeleteCvdPoint(itemId)
        }
      },
    )
  }
}

@Composable
internal fun CvdLineChart(
  points: List<CvdSeriesCalculator.CvdChartPoint>,
  modifier: Modifier = Modifier,
) {
  val lineColor = MaterialTheme.colorScheme.primary
  val manualColor = MaterialTheme.colorScheme.secondary
  val shownColor = MaterialTheme.colorScheme.tertiary
  val zeroLineColor = MaterialTheme.colorScheme.outline
  val surfaceColor = MaterialTheme.colorScheme.surfaceContainerLow
  val gridColor = lerp(surfaceColor, MaterialTheme.colorScheme.outlineVariant, 0.55f)

  val floats = remember(points) { points.map { it.value.toFloat() } }

  Box(
    modifier = modifier.drawWithCache {
      if (floats.isEmpty()) {
        onDrawBehind { }
      } else {
        val padX = 12.dp.toPx()
        val padY = 14.dp.toPx()
        val plotWidth = (size.width - (padX * 2f)).coerceAtLeast(1f)
        val plotHeight = (size.height - (padY * 2f)).coerceAtLeast(1f)

        val minVal = minOf(floats.min(), 0f)
        val maxVal = maxOf(floats.max(), 0f)
        val span = (maxVal - minVal).takeIf { it > 0f } ?: 1f

        fun yFor(value: Float): Float {
          val normalized = (value - minVal) / span
          return padY + plotHeight - (normalized * plotHeight)
        }

        fun xFor(index: Int): Float {
          return if (floats.size == 1) {
            padX + (plotWidth / 2f)
          } else {
            padX + (plotWidth * index.toFloat() / (floats.size - 1).toFloat())
          }
        }

        val gridStrokePx = 1.dp.toPx()
        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
        val zeroY = yFor(0f)
        val topStart = Offset(padX, padY)
        val topEnd = Offset(size.width - padX, padY)
        val bottomStart = Offset(padX, size.height - padY)
        val bottomEnd = Offset(size.width - padX, size.height - padY)
        val zeroStart = Offset(padX, zeroY)
        val zeroEnd = Offset(size.width - padX, zeroY)

        val coords = floats.mapIndexed { index, v -> Offset(xFor(index), yFor(v)) }
        val primaryStrokeColor = if (points.all { it.isManualPoint }) manualColor else lineColor
        val lineStroke = Stroke(
          width = 2.5.dp.toPx(),
          cap = StrokeCap.Round,
          join = StrokeJoin.Round,
        )
        val shownRingStroke = Stroke(width = 2.5.dp.toPx())
        val shownOuterRadius = 6.dp.toPx()
        val shownInnerRadius = 2.5.dp.toPx()
        val regularRadius = 3.5.dp.toPx()

        val linePath = if (coords.size >= 2) {
          Path().apply {
            moveTo(coords.first().x, coords.first().y)
            for (i in 1 until coords.size) {
              lineTo(coords[i].x, coords[i].y)
            }
          }
        } else {
          null
        }

        onDrawBehind {
          drawLine(
            color = gridColor,
            start = topStart,
            end = topEnd,
            strokeWidth = gridStrokePx,
          )
          drawLine(
            color = gridColor,
            start = bottomStart,
            end = bottomEnd,
            strokeWidth = gridStrokePx,
          )
          drawLine(
            color = zeroLineColor,
            start = zeroStart,
            end = zeroEnd,
            strokeWidth = gridStrokePx,
            pathEffect = dashEffect,
          )

          if (linePath != null) {
            drawPath(
              path = linePath,
              color = primaryStrokeColor,
              style = lineStroke,
            )
          }

          for (index in coords.indices) {
            val center = coords[index]
            val point = points[index]
            if (point.isChartShown) {
              drawCircle(
                color = surfaceColor,
                radius = shownOuterRadius,
                center = center,
              )
              drawCircle(
                color = shownColor,
                radius = shownOuterRadius,
                center = center,
                style = shownRingStroke,
              )
              drawCircle(
                color = shownColor,
                radius = shownInnerRadius,
                center = center,
              )
            } else {
              drawCircle(
                color = if (point.isManualPoint) manualColor else lineColor,
                radius = regularRadius,
                center = center,
              )
            }
          }
        }
      }
    },
  )
}

@Composable
private fun LegendItem(
  color: Color,
  label: String,
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Box(
      modifier = Modifier
        .size(8.dp)
        .clip(CircleShape)
        .background(color),
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun AddEditCvdPointDialog(
  editingItemId: String?,
  initialPoint: CvdPointData,
  chartTimezone: String,
  tradeDateMillis: Long,
  entryTimeMillis: Long?,
  onDismiss: () -> Unit,
  onSave: (CvdPointData) -> Unit,
  onDelete: (() -> Unit)?,
) {
  var timeMillis by rememberSaveable(editingItemId) { mutableStateOf(initialPoint.timeMillis) }
  var valueText by rememberSaveable(editingItemId) {
    mutableStateOf(OrderFlowNumberParser.formatRawEditable(initialPoint.value))
  }
  var label by rememberSaveable(editingItemId) { mutableStateOf(initialPoint.label.orEmpty()) }
  var showMissingError by rememberSaveable { mutableStateOf(false) }
  var showTimePicker by rememberSaveable { mutableStateOf(false) }

  val parsedValue = remember(valueText) { OrderFlowNumberParser.parse(valueText) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = stringResource(
            if (editingItemId == null) R.string.of_cvd_add_point else R.string.of_cvd_edit_point_title,
          ),
          modifier = Modifier.weight(1f),
        )
        if (onDelete != null) {
          IconButton(
            onClick = onDelete,
            modifier = Modifier.testTag("of_cvd_delete_point_button"),
          ) {
            Icon(
              imageVector = Icons.Outlined.DeleteOutline,
              contentDescription = stringResource(R.string.action_delete),
              tint = MaterialTheme.colorScheme.error,
            )
          }
        }
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable { showTimePicker = true }
            .testTag("of_cvd_point_time_row"),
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
              )
            }
            if (timeMillis != null) {
              IconButton(onClick = { timeMillis = null }) {
                Icon(
                  imageVector = Icons.Outlined.Close,
                  contentDescription = stringResource(R.string.trade_clear_entry_time_cd),
                )
              }
            }
          }
        }

        FlowNumericTextField(
          value = valueText,
          onValueChange = {
            valueText = it
            showMissingError = false
          },
          label = stringResource(R.string.of_cvd_point_value_label),
          placeholder = stringResource(R.string.of_fp_number_hint),
          parseResult = parsedValue,
          forceShowError = showMissingError,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("of_cvd_point_value_input"),
        )
        if (showMissingError && parsedValue is OrderFlowNumberParser.ParseResult.Empty) {
          Text(
            text = stringResource(R.string.of_cvd_point_value_required),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
          )
        }

        OutlinedTextField(
          value = label,
          onValueChange = { label = it },
          label = { Text(text = stringResource(R.string.of_fp_field_label)) },
          placeholder = { Text(text = stringResource(R.string.of_cvd_point_label_hint)) },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("of_cvd_point_label_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val valid = parsedValue as? OrderFlowNumberParser.ParseResult.Valid
          if (valid == null) {
            showMissingError = true
            return@Button
          }
          onSave(
            CvdPointData(
              timeMillis = timeMillis,
              value = valid.value,
              label = label.trim().ifEmpty { null },
            ),
          )
        },
        modifier = Modifier.testTag("of_cvd_save_point_button"),
      ) {
        Text(text = stringResource(R.string.new_entry_save))
      }
    },
    dismissButton = {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (onDelete != null) {
          TextButton(
            onClick = onDelete,
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
          ) {
            Text(text = stringResource(R.string.action_delete))
          }
        }
        TextButton(onClick = onDismiss) {
          Text(text = stringResource(R.string.action_cancel))
        }
      }
    },
  )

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
}
