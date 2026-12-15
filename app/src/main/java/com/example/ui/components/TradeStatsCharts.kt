package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.DailyPnlBar
import com.example.model.EquityCurvePoint
import com.example.model.KARACHI_ZONE_ID
import com.example.model.TradeCalculator
import com.example.model.TradeSessionClassifier
import com.example.ui.theme.LocalTradeColors
import java.math.BigDecimal

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EquityCurveCard(
  points: List<EquityCurvePoint>,
  maxDrawdown: BigDecimal?,
  modifier: Modifier = Modifier,
) {
  val tradeColors = LocalTradeColors.current
  val finalEquity = points.lastOrNull()?.cumulativeNetPnl
  val isFinalNegative = finalEquity != null && finalEquity.compareTo(BigDecimal.ZERO) < 0
  val lineColor = if (isFinalNegative) tradeColors.loss else tradeColors.profit
  val zeroLineColor = MaterialTheme.colorScheme.outlineVariant
  val surfaceBg = MaterialTheme.colorScheme.surfaceContainerLow

  val yValues = remember(points) {
    buildList(points.size + 1) {
      add(0.0)
      points.forEach { add(it.cumulativeNetPnl.toDouble()) }
    }
  }
  val minVal = remember(yValues) { yValues.minOrNull() ?: 0.0 }
  val maxVal = remember(yValues) { yValues.maxOrNull() ?: 0.0 }

  Card(
    modifier = modifier
      .fillMaxWidth()
      .testTag("stats_equity_curve_card"),
    colors = CardDefaults.cardColors(containerColor = surfaceBg),
    shape = MaterialTheme.shapes.medium,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = stringResource(R.string.stats_chart_equity_title),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = stringResource(R.string.stats_chart_equity_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        if (finalEquity != null) {
          Surface(
            color = if (isFinalNegative) tradeColors.lossContainer else tradeColors.profitContainer,
            shape = MaterialTheme.shapes.small,
          ) {
            Text(
              text = stringResource(
                R.string.stats_chart_final_equity,
                TradeCalculator.formatAmount(finalEquity, signed = true),
              ),
              style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
              ),
              color = lineColor,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
        }
      }

      Spacer(
        modifier = Modifier
          .fillMaxWidth()
          .height(164.dp)
          .testTag("stats_equity_curve_canvas")
          .drawWithCache {
            val padX = 8.dp.toPx()
            val padY = 12.dp.toPx()
            val plotW = (size.width - (padX * 2f)).coerceAtLeast(1f)
            val plotH = (size.height - (padY * 2f)).coerceAtLeast(1f)

            val rawMin = minOf(0.0, minVal)
            val rawMax = maxOf(0.0, maxVal)
            val span = (rawMax - rawMin).let { if (it <= 1e-9) 1.0 else it }

            fun yFor(value: Double): Float {
              val norm = ((value - rawMin) / span).toFloat()
              return padY + plotH * (1f - norm)
            }

            val zeroY = yFor(0.0)
            val coords = if (yValues.size <= 1) {
              listOf(Offset(padX, zeroY), Offset(padX + plotW, zeroY))
            } else {
              val denom = (yValues.size - 1).toFloat()
              yValues.mapIndexed { idx, value ->
                Offset(
                  x = padX + (idx / denom) * plotW,
                  y = yFor(value),
                )
              }
            }

            val linePath = Path().apply {
              coords.forEachIndexed { idx, pt ->
                if (idx == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
              }
            }
            val fillPath = Path().apply {
              addPath(linePath)
              lineTo(coords.last().x, zeroY)
              lineTo(coords.first().x, zeroY)
              close()
            }
            val fillBrush = Brush.verticalGradient(
              colors = listOf(
                lineColor.copy(alpha = 0.24f),
                lineColor.copy(alpha = 0.03f),
              ),
            )
            val stroke = Stroke(
              width = 2.5.dp.toPx(),
              cap = StrokeCap.Round,
              join = StrokeJoin.Round,
            )
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
            val endPt = coords.last()
            val dotRadius = 4.dp.toPx()

            onDrawBehind {
              drawLine(
                color = zeroLineColor,
                start = Offset(padX, zeroY),
                end = Offset(padX + plotW, zeroY),
                strokeWidth = 1.dp.toPx(),
                pathEffect = dashEffect,
              )
              drawPath(path = fillPath, brush = fillBrush)
              drawPath(path = linePath, color = lineColor, style = stroke)
              drawCircle(color = surfaceBg, radius = dotRadius + 2f, center = endPt)
              drawCircle(color = lineColor, radius = dotRadius, center = endPt)
            }
          },
      )

      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Text(
          text = "Peak: ${TradeCalculator.formatAmount(BigDecimal.valueOf(maxVal), signed = true)}",
          style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = "Low: ${TradeCalculator.formatAmount(BigDecimal.valueOf(minVal), signed = true)}",
          style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = stringResource(
            R.string.stats_chart_peak_trough_dd,
            TradeCalculator.formatAmount(maxDrawdown),
          ),
          style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
          color = if (maxDrawdown != null && maxDrawdown.compareTo(BigDecimal.ZERO) > 0) {
            tradeColors.loss
          } else {
            MaterialTheme.colorScheme.onSurfaceVariant
          },
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DailyPnlBarsCard(
  bars: List<DailyPnlBar>,
  modifier: Modifier = Modifier,
) {
  val tradeColors = LocalTradeColors.current
  val profitColor = tradeColors.profit
  val lossColor = tradeColors.loss
  val zeroLineColor = MaterialTheme.colorScheme.outlineVariant

  val bestDay = remember(bars) { bars.maxByOrNull { it.netPnl } }
  val worstDay = remember(bars) { bars.minByOrNull { it.netPnl } }

  Card(
    modifier = modifier
      .fillMaxWidth()
      .testTag("stats_daily_pnl_card"),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    shape = MaterialTheme.shapes.medium,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = stringResource(R.string.stats_chart_daily_title),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = stringResource(R.string.stats_chart_daily_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainerHigh,
          shape = MaterialTheme.shapes.small,
        ) {
          Text(
            text = stringResource(R.string.stats_chart_active_days, bars.size),
            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
      }

      Spacer(
        modifier = Modifier
          .fillMaxWidth()
          .height(156.dp)
          .testTag("stats_daily_pnl_canvas")
          .drawWithCache {
            val padX = 6.dp.toPx()
            val padY = 10.dp.toPx()
            val plotW = (size.width - (padX * 2f)).coerceAtLeast(1f)
            val plotH = (size.height - (padY * 2f)).coerceAtLeast(1f)

            val values = bars.map { it.netPnl.toDouble() }
            val rawMin = minOf(0.0, values.minOrNull() ?: 0.0)
            val rawMax = maxOf(0.0, values.maxOrNull() ?: 0.0)
            val span = (rawMax - rawMin).let { if (it <= 1e-9) 1.0 else it }

            fun yFor(v: Double): Float {
              val norm = ((v - rawMin) / span).toFloat()
              return padY + plotH * (1f - norm)
            }

            val zeroY = yFor(0.0)
            val count = bars.size.coerceAtLeast(1)
            val slotW = plotW / count
            val barW = (slotW * 0.66f).coerceIn(3.dp.toPx(), 28.dp.toPx())
            val corner = CornerRadius(3.dp.toPx(), 3.dp.toPx())
            val minBarH = 2.dp.toPx()

            data class CachedBar(
              val topLeft: Offset,
              val size: Size,
              val color: androidx.compose.ui.graphics.Color,
            )

            val cachedBars = bars.mapIndexed { idx, bar ->
              val v = bar.netPnl.toDouble()
              val yVal = yFor(v)
              val left = padX + (idx * slotW) + ((slotW - barW) / 2f)
              val rawH = kotlin.math.abs(yVal - zeroY)
              val barH = maxOf(rawH, minBarH)
              val top = if (v >= 0.0) (zeroY - barH) else zeroY
              val color = when {
                v > 0.0 -> profitColor
                v < 0.0 -> lossColor
                else -> zeroLineColor
              }
              CachedBar(
                topLeft = Offset(left, top),
                size = Size(barW, barH),
                color = color,
              )
            }

            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)

            onDrawBehind {
              drawLine(
                color = zeroLineColor,
                start = Offset(padX, zeroY),
                end = Offset(padX + plotW, zeroY),
                strokeWidth = 1.dp.toPx(),
                pathEffect = dashEffect,
              )
              for (b in cachedBars) {
                drawRoundRect(
                  color = b.color,
                  topLeft = b.topLeft,
                  size = b.size,
                  cornerRadius = corner,
                )
              }
            }
          },
      )

      if (bestDay != null || worstDay != null) {
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          if (bestDay != null) {
            Text(
              text = stringResource(
                R.string.stats_chart_best_day,
                bestDay.displayDate,
                TradeCalculator.formatAmount(bestDay.netPnl, signed = true),
              ),
              style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
              color = if (bestDay.netPnl.compareTo(BigDecimal.ZERO) > 0) {
                profitColor
              } else {
                MaterialTheme.colorScheme.onSurfaceVariant
              },
            )
          }
          if (worstDay != null) {
            Text(
              text = stringResource(
                R.string.stats_chart_worst_day,
                worstDay.displayDate,
                TradeCalculator.formatAmount(worstDay.netPnl, signed = true),
              ),
              style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
              color = if (worstDay.netPnl.compareTo(BigDecimal.ZERO) < 0) {
                lossColor
              } else {
                MaterialTheme.colorScheme.onSurfaceVariant
              },
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsCustomDateRangeDialog(
  initialFromMillis: Long?,
  initialToMillis: Long?,
  onDismiss: () -> Unit,
  onApply: (Long?, Long?) -> Unit,
) {
  var draftFromMillis by rememberSaveable(initialFromMillis) { mutableStateOf(initialFromMillis) }
  var draftToMillis by rememberSaveable(initialToMillis) { mutableStateOf(initialToMillis) }
  var pickingFrom by rememberSaveable { mutableStateOf(false) }
  var pickingTo by rememberSaveable { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(text = stringResource(R.string.stats_custom_date_title)) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StatsCustomDateRow(
          label = stringResource(R.string.entries_custom_date_from),
          valueText = draftFromMillis?.let {
            TradeSessionClassifier.formatDateInZone(it, KARACHI_ZONE_ID)
          } ?: stringResource(R.string.entries_custom_date_any),
          hasValue = draftFromMillis != null,
          pickTag = "stats_custom_date_pick_from",
          clearTag = "stats_custom_date_clear_from",
          onPickClick = { pickingFrom = true },
          onClearClick = { draftFromMillis = null },
        )

        StatsCustomDateRow(
          label = stringResource(R.string.entries_custom_date_to),
          valueText = draftToMillis?.let {
            TradeSessionClassifier.formatDateInZone(it, KARACHI_ZONE_ID)
          } ?: stringResource(R.string.entries_custom_date_any),
          hasValue = draftToMillis != null,
          pickTag = "stats_custom_date_pick_to",
          clearTag = "stats_custom_date_clear_to",
          onPickClick = { pickingTo = true },
          onClearClick = { draftToMillis = null },
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onApply(draftFromMillis, draftToMillis) },
        modifier = Modifier.testTag("stats_custom_date_apply"),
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

  if (pickingFrom) {
    val pickerState = rememberDatePickerState(
      initialSelectedDateMillis = draftFromMillis?.let {
        TradeSessionClassifier.karachiMillisToUtcPickerMillis(it)
      },
    )
    DatePickerDialog(
      onDismissRequest = { pickingFrom = false },
      confirmButton = {
        TextButton(
          onClick = {
            pickingFrom = false
            pickerState.selectedDateMillis?.let { utcMillis ->
              val start = TradeSessionClassifier.utcPickerMillisToKarachiStartOfDay(utcMillis)
              draftFromMillis = start
              val currentTo = draftToMillis
              if (currentTo != null && start > currentTo) {
                draftToMillis = TradeSessionClassifier.utcPickerDateWithKarachiTime(utcMillis, 23, 59) + 59_999L
              }
            }
          },
        ) {
          Text(text = stringResource(R.string.entries_custom_date_apply))
        }
      },
      dismissButton = {
        TextButton(onClick = { pickingFrom = false }) {
          Text(text = stringResource(R.string.action_cancel))
        }
      },
    ) {
      DatePicker(state = pickerState)
    }
  }

  if (pickingTo) {
    val pickerState = rememberDatePickerState(
      initialSelectedDateMillis = draftToMillis?.let {
        TradeSessionClassifier.karachiMillisToUtcPickerMillis(it)
      },
    )
    DatePickerDialog(
      onDismissRequest = { pickingTo = false },
      confirmButton = {
        TextButton(
          onClick = {
            pickingTo = false
            pickerState.selectedDateMillis?.let { utcMillis ->
              val end = TradeSessionClassifier.utcPickerDateWithKarachiTime(utcMillis, 23, 59) + 59_999L
              draftToMillis = end
              val currentFrom = draftFromMillis
              if (currentFrom != null && end < currentFrom) {
                draftFromMillis = TradeSessionClassifier.utcPickerMillisToKarachiStartOfDay(utcMillis)
              }
            }
          },
        ) {
          Text(text = stringResource(R.string.entries_custom_date_apply))
        }
      },
      dismissButton = {
        TextButton(onClick = { pickingTo = false }) {
          Text(text = stringResource(R.string.action_cancel))
        }
      },
    ) {
      DatePicker(state = pickerState)
    }
  }
}

@Composable
private fun StatsCustomDateRow(
  label: String,
  valueText: String,
  hasValue: Boolean,
  pickTag: String,
  clearTag: String,
  onPickClick: () -> Unit,
  onClearClick: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = valueText,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
    if (hasValue) {
      IconButton(
        onClick = onClearClick,
        modifier = Modifier.testTag(clearTag),
      ) {
        Icon(
          imageVector = Icons.Outlined.Close,
          contentDescription = stringResource(R.string.entries_clear_date_cd),
        )
      }
    }
    OutlinedButton(
      onClick = onPickClick,
      modifier = Modifier.testTag(pickTag),
    ) {
      Text(text = stringResource(R.string.entries_custom_date_pick))
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TradeStatsInfoSheet(
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    modifier = Modifier.testTag("stats_info_sheet"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 24.dp, vertical = 8.dp)
        .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = stringResource(R.string.stats_info_title),
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurface,
      )

      Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = MaterialTheme.shapes.small,
      ) {
        Text(
          text = stringResource(R.string.stats_disclaimer),
          style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
          color = MaterialTheme.colorScheme.onSecondaryContainer,
          modifier = Modifier.padding(12.dp),
        )
      }

      Text(
        text = stringResource(R.string.stats_info_rules_title),
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = stringResource(R.string.stats_info_rules_body),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      Text(
        text = stringResource(R.string.stats_info_metrics_title),
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurface,
      )

      listOf(
        R.string.stats_info_win_rate,
        R.string.stats_info_profit_factor,
        R.string.stats_info_expectancy,
        R.string.stats_info_avg_r,
        R.string.stats_info_drawdown,
        R.string.stats_info_hold_time,
        R.string.stats_info_low_sample,
      ).forEach { defRes ->
        Text(
          text = "• ${stringResource(defRes)}",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}
