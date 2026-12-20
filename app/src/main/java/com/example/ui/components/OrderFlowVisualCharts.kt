package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.BookEventData
import com.example.model.FootprintBarSummary
import com.example.model.LiquidityLevelData
import com.example.model.OrderFlowNumberParser
import com.example.model.TradeCalculator
import com.example.model.TradeFlowItem
import com.example.model.TradeFlowSource
import com.example.model.VolumeProfileVisualSummary
import com.example.ui.theme.LocalTradeColors
import java.math.BigDecimal
import kotlin.math.max
import kotlin.math.min

/**
 * Mini footprint chart per candle: buy volume bar UP, sell volume bar DOWN
 * from (volume + delta) / 2 and (volume - delta) / 2, delta colored green/red,
 * POC dot mark, and time labels. Geometry cached via drawWithCache.
 */
@Composable
internal fun FootprintMiniChart(
  bars: List<FootprintBarSummary>,
  isFullScreen: Boolean,
  modifier: Modifier = Modifier,
) {
  val tradeColors = LocalTradeColors.current
  val axisColor = MaterialTheme.colorScheme.outlineVariant
  val zeroColor = MaterialTheme.colorScheme.outline
  val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
  val pocColor = MaterialTheme.colorScheme.tertiary
  val buyColor = tradeColors.profit
  val sellColor = tradeColors.loss
  val deltaLabelTextStyle = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum")
  val textMeasurer = rememberTextMeasurer()

  val maxSideVolume = remember(bars) {
    bars.maxOfOrNull { bar ->
      max(bar.buyVolume?.toFloat() ?: 0f, bar.sellVolume?.toFloat() ?: 0f)
    }?.takeIf { it > 0f } ?: 1f
  }

  val slotDp = if (isFullScreen) 64.dp else 48.dp
  val scrollState = rememberScrollState()
  val needsScroll = !isFullScreen && bars.size > 5

  val chartBody: @Composable (Modifier) -> Unit = { bodyMod ->
    Box(
      modifier = bodyMod.drawWithCache {
        val topPad = 18.dp.toPx()
        val bottomPad = 24.dp.toPx()
        val sidePad = 8.dp.toPx()
        val plotW = (size.width - sidePad * 2f).coerceAtLeast(1f)
        val plotH = (size.height - topPad - bottomPad).coerceAtLeast(1f)
        val midY = topPad + (plotH / 2f)
        val halfH = (plotH / 2f) - 2.dp.toPx()
        val count = bars.size.coerceAtLeast(1)
        val colW = plotW / count.toFloat()
        val barW = (colW * 0.56f).coerceIn(6.dp.toPx(), 28.dp.toPx())
        val corner = CornerRadius(2.dp.toPx(), 2.dp.toPx())
        val pocRadius = if (isFullScreen) 4.dp.toPx() else 3.dp.toPx()
        val strokePx = 1.dp.toPx()
        val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 5f), 0f)

        data class CachedBar(
          val centerX: Float,
          val buyTop: Float,
          val buyHeight: Float,
          val sellHeight: Float,
          val hasPoc: Boolean,
          val pocY: Float,
          val deltaLayout: TextLayoutResult?,
          val timeLayout: TextLayoutResult,
        )

        val cached = bars.mapIndexed { i, bar ->
          val cx = sidePad + (colW * i) + (colW / 2f)
          val buyVal = bar.buyVolume?.toFloat()?.coerceAtLeast(0f) ?: 0f
          val sellVal = bar.sellVolume?.toFloat()?.coerceAtLeast(0f) ?: 0f
          val bh = (buyVal / maxSideVolume) * halfH
          val sh = (sellVal / maxSideVolume) * halfH
          val deltaColor = when {
            bar.delta == null -> labelColor
            bar.delta.compareTo(BigDecimal.ZERO) > 0 -> buyColor
            bar.delta.compareTo(BigDecimal.ZERO) < 0 -> sellColor
            else -> labelColor
          }
          val dLayout = bar.delta?.let { d ->
            textMeasurer.measure(
              text = OrderFlowNumberParser.formatSignedCompact(d),
              style = deltaLabelTextStyle.copy(color = deltaColor),
              maxLines = 1,
            )
          }
          val tLayout = textMeasurer.measure(
            text = bar.label,
            style = deltaLabelTextStyle.copy(color = labelColor),
            maxLines = 1,
          )
          // Place POC marker along the buy/sell bar height when pocPrice is present
          val totalSide = (buyVal + sellVal).takeIf { it > 0f }
          val pocRatio = if (bar.pocPrice != null && totalSide != null) {
            (buyVal / totalSide).coerceIn(0.15f, 0.85f)
          } else {
            0.5f
          }
          val pY = (midY + sh) - ((bh + sh) * pocRatio)
          CachedBar(
            centerX = cx,
            buyTop = midY - bh,
            buyHeight = bh,
            sellHeight = sh,
            hasPoc = bar.pocPrice != null,
            pocY = pY.coerceIn(topPad + pocRadius, topPad + plotH - pocRadius),
            deltaLayout = dLayout,
            timeLayout = tLayout,
          )
        }

        onDrawBehind {
          // Baseline
          drawLine(
            color = zeroColor,
            start = Offset(sidePad, midY),
            end = Offset(size.width - sidePad, midY),
            strokeWidth = strokePx,
            pathEffect = dash,
          )
          // Bottom divider
          drawLine(
            color = axisColor,
            start = Offset(sidePad, size.height - bottomPad + 2.dp.toPx()),
            end = Offset(size.width - sidePad, size.height - bottomPad + 2.dp.toPx()),
            strokeWidth = strokePx,
          )
          for (cb in cached) {
            if (cb.buyHeight > 0.5f) {
              drawRoundRect(
                color = buyColor.copy(alpha = 0.85f),
                topLeft = Offset(cb.centerX - barW / 2f, cb.buyTop),
                size = Size(barW, cb.buyHeight),
                cornerRadius = corner,
              )
            }
            if (cb.sellHeight > 0.5f) {
              drawRoundRect(
                color = sellColor.copy(alpha = 0.85f),
                topLeft = Offset(cb.centerX - barW / 2f, midY),
                size = Size(barW, cb.sellHeight),
                cornerRadius = corner,
              )
            }
            if (cb.hasPoc) {
              drawCircle(
                color = pocColor,
                radius = pocRadius,
                center = Offset(cb.centerX, cb.pocY),
              )
            }
            cb.deltaLayout?.let { dl ->
              drawText(
                textLayoutResult = dl,
                topLeft = Offset(
                  x = (cb.centerX - dl.size.width / 2f).coerceIn(0f, (size.width - dl.size.width).coerceAtLeast(0f)),
                  y = 1.dp.toPx(),
                ),
              )
            }
            drawText(
              textLayoutResult = cb.timeLayout,
              topLeft = Offset(
                x = (cb.centerX - cb.timeLayout.size.width / 2f)
                  .coerceIn(0f, (size.width - cb.timeLayout.size.width).coerceAtLeast(0f)),
                y = size.height - bottomPad + 4.dp.toPx(),
              ),
            )
          }
        }
      },
    )
  }

  if (needsScroll) {
    Box(
      modifier = modifier
        .fillMaxSize()
        .horizontalScroll(scrollState)
        .testTag("vds_fp_mini_chart"),
    ) {
      chartBody(
        Modifier
          .fillMaxHeight()
          .width(slotDp * bars.size),
      )
    }
  } else {
    chartBody(
      modifier
        .fillMaxSize()
        .testTag("vds_fp_mini_chart"),
    )
  }
}

/**
 * Volume profile "value area map":
 * - Vertical price axis
 * - Shaded band between VAL and VAH
 * - POC as a solid line
 * - HVN (green) and LVN (red) marks
 * - Developing POC and Naked POC as dashed lines
 * - Entry, Stop-loss, and Take-profit lines
 * Geometry and TextLayoutResults cached with drawWithCache.
 */
@Composable
internal fun VolumeProfileValueAreaMap(
  summary: VolumeProfileVisualSummary,
  entryPrice: BigDecimal?,
  stopLoss: BigDecimal?,
  takeProfit: BigDecimal?,
  modifier: Modifier = Modifier,
) {
  val tradeColors = LocalTradeColors.current
  val surfaceColor = MaterialTheme.colorScheme.surfaceContainerLow
  val axisColor = MaterialTheme.colorScheme.outlineVariant
  val tickColor = MaterialTheme.colorScheme.onSurfaceVariant
  val pocColor = MaterialTheme.colorScheme.tertiary
  val vaBandColor = lerp(surfaceColor, MaterialTheme.colorScheme.primary, 0.16f)
  val vaEdgeColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.72f)
  val hvnColor = tradeColors.profit
  val lvnColor = tradeColors.loss
  val devPocColor = MaterialTheme.colorScheme.secondary
  val nakedPocColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.85f)
  val entryColor = MaterialTheme.colorScheme.primary
  val slColor = tradeColors.loss
  val tpColor = tradeColors.profit

  val labelPoc = stringResource(R.string.vds_vp_label_poc)
  val labelVah = stringResource(R.string.vds_vp_label_vah)
  val labelVal = stringResource(R.string.vds_vp_label_val)
  val labelDevPoc = stringResource(R.string.vds_vp_label_dev_poc)
  val labelNpoc = stringResource(R.string.vds_vp_label_npoc)
  val labelHvn = stringResource(R.string.vds_vp_label_hvn)
  val labelLvn = stringResource(R.string.vds_vp_label_lvn)
  val labelEntry = stringResource(R.string.vds_vp_label_entry)
  val labelSl = stringResource(R.string.vds_vp_label_sl)
  val labelTp = stringResource(R.string.vds_vp_label_tp)

  val textMeasurer = rememberTextMeasurer()
  val textStyle = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum")

  val (domainMin, domainMax) = remember(summary, entryPrice, stopLoss, takeProfit) {
    val all = buildList {
      summary.poc?.let { add(it.toDouble()) }
      summary.vah?.let { add(it.toDouble()) }
      summary.valPrice?.let { add(it.toDouble()) }
      summary.hvnLevels.forEach { add(it.toDouble()) }
      summary.lvnLevels.forEach { add(it.toDouble()) }
      summary.developingPocLevels.forEach { add(it.toDouble()) }
      summary.nakedPocLevels.forEach { add(it.toDouble()) }
      entryPrice?.let { add(it.toDouble()) }
      stopLoss?.let { add(it.toDouble()) }
      takeProfit?.let { add(it.toDouble()) }
    }
    if (all.isEmpty()) {
      0.0 to 1.0
    } else {
      val minP = all.min()
      val maxP = all.max()
      val rawSpan = (maxP - minP).takeIf { it > 0.0 } ?: max(1.0, minP * 0.02)
      val pad = rawSpan * 0.10
      max(0.0, minP - pad) to (maxP + pad)
    }
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .testTag("vds_vp_value_area_map")
      .drawWithCache {
        val padY = 12.dp.toPx()
        val axisX = 56.dp.toPx()
        val plotRight = (size.width - 8.dp.toPx()).coerceAtLeast(axisX + 12f)
        val plotH = (size.height - padY * 2f).coerceAtLeast(1f)
        val span = (domainMax - domainMin).takeIf { it > 0.0 } ?: 1.0

        fun yFor(price: Double): Float {
          val frac = ((price - domainMin) / span).toFloat().coerceIn(0f, 1f)
          return padY + plotH - (frac * plotH)
        }

        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(9f, 6f), 0f)
        val fineDash = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f)
        val strokeThin = 1.dp.toPx()
        val strokeMed = 1.75.dp.toPx()
        val strokeThick = 2.25.dp.toPx()

        val maxTick = textMeasurer.measure(
          text = TradeCalculator.formatAmount(BigDecimal.valueOf(domainMax)),
          style = textStyle.copy(color = tickColor),
          maxLines = 1,
        )
        val minTick = textMeasurer.measure(
          text = TradeCalculator.formatAmount(BigDecimal.valueOf(domainMin)),
          style = textStyle.copy(color = tickColor),
          maxLines = 1,
        )

        data class CachedLine(
          val y: Float,
          val color: Color,
          val strokeWidth: Float,
          val pathEffect: PathEffect?,
          val labelLayout: TextLayoutResult,
          val alignRight: Boolean,
        )

        val lines = mutableListOf<CachedLine>()
        fun addLine(
          price: BigDecimal?,
          label: String,
          color: Color,
          stroke: Float,
          effect: PathEffect? = null,
          alignRight: Boolean = false,
        ) {
          if (price == null) return
          val text = "$label ${TradeCalculator.formatAmount(price)}"
          val layout = textMeasurer.measure(
            text = text,
            style = textStyle.copy(color = color),
            maxLines = 1,
          )
          lines += CachedLine(yFor(price.toDouble()), color, stroke, effect, layout, alignRight)
        }

        // Value area bounds
        val vaTopY = if (summary.vah != null && summary.valPrice != null) {
          yFor(max(summary.vah.toDouble(), summary.valPrice.toDouble()))
        } else {
          null
        }
        val vaBottomY = if (summary.vah != null && summary.valPrice != null) {
          yFor(min(summary.vah.toDouble(), summary.valPrice.toDouble()))
        } else {
          null
        }

        addLine(summary.vah, labelVah, vaEdgeColor, strokeThin, fineDash, alignRight = false)
        addLine(summary.valPrice, labelVal, vaEdgeColor, strokeThin, fineDash, alignRight = false)
        addLine(summary.poc, labelPoc, pocColor, strokeThick, null, alignRight = false)
        summary.developingPocLevels.forEach { p ->
          addLine(p, labelDevPoc, devPocColor, strokeMed, dashEffect, alignRight = true)
        }
        summary.nakedPocLevels.forEach { p ->
          addLine(p, labelNpoc, nakedPocColor, strokeMed, dashEffect, alignRight = true)
        }
        addLine(entryPrice, labelEntry, entryColor, strokeMed, null, alignRight = true)
        addLine(stopLoss, labelSl, slColor, strokeThin, fineDash, alignRight = true)
        addLine(takeProfit, labelTp, tpColor, strokeThin, fineDash, alignRight = true)

        data class CachedNode(val y: Float, val color: Color, val labelLayout: TextLayoutResult)
        val hvnNodes = summary.hvnLevels.map { p ->
          CachedNode(
            y = yFor(p.toDouble()),
            color = hvnColor,
            labelLayout = textMeasurer.measure(
              text = "$labelHvn ${TradeCalculator.formatAmount(p)}",
              style = textStyle.copy(color = hvnColor),
              maxLines = 1,
            ),
          )
        }
        val lvnNodes = summary.lvnLevels.map { p ->
          CachedNode(
            y = yFor(p.toDouble()),
            color = lvnColor,
            labelLayout = textMeasurer.measure(
              text = "$labelLvn ${TradeCalculator.formatAmount(p)}",
              style = textStyle.copy(color = lvnColor),
              maxLines = 1,
            ),
          )
        }
        val markerHalfH = 3.dp.toPx()
        val markerW = 10.dp.toPx()

        onDrawBehind {
          // Vertical price axis
          drawLine(
            color = axisColor,
            start = Offset(axisX, padY),
            end = Offset(axisX, size.height - padY),
            strokeWidth = strokeThin,
          )
          drawText(
            textLayoutResult = maxTick,
            topLeft = Offset((axisX - maxTick.size.width - 4.dp.toPx()).coerceAtLeast(0f), padY - 2.dp.toPx()),
          )
          drawText(
            textLayoutResult = minTick,
            topLeft = Offset(
              (axisX - minTick.size.width - 4.dp.toPx()).coerceAtLeast(0f),
              (size.height - padY - minTick.size.height + 2.dp.toPx()).coerceAtLeast(0f),
            ),
          )

          // Shaded Value Area band
          if (vaTopY != null && vaBottomY != null) {
            drawRect(
              color = vaBandColor,
              topLeft = Offset(axisX, vaTopY),
              size = Size((plotRight - axisX).coerceAtLeast(1f), (vaBottomY - vaTopY).coerceAtLeast(2f)),
            )
          }

          // HVN (green) & LVN (red) marks on axis edge
          for (node in hvnNodes) {
            drawRect(
              color = node.color,
              topLeft = Offset(axisX, node.y - markerHalfH),
              size = Size(markerW, markerHalfH * 2f),
            )
            drawText(
              textLayoutResult = node.labelLayout,
              topLeft = Offset(
                x = axisX + markerW + 4.dp.toPx(),
                y = (node.y - node.labelLayout.size.height / 2f).coerceIn(0f, (size.height - node.labelLayout.size.height).coerceAtLeast(0f)),
              ),
            )
          }
          for (node in lvnNodes) {
            drawRect(
              color = node.color,
              topLeft = Offset(axisX, node.y - markerHalfH),
              size = Size(markerW, markerHalfH * 2f),
            )
            drawText(
              textLayoutResult = node.labelLayout,
              topLeft = Offset(
                x = axisX + markerW + 4.dp.toPx(),
                y = (node.y - node.labelLayout.size.height / 2f).coerceIn(0f, (size.height - node.labelLayout.size.height).coerceAtLeast(0f)),
              ),
            )
          }

          // Solid & dashed horizontal level lines + labels
          for (line in lines) {
            drawLine(
              color = line.color,
              start = Offset(axisX, line.y),
              end = Offset(plotRight, line.y),
              strokeWidth = line.strokeWidth,
              pathEffect = line.pathEffect,
            )
            val labelX = if (line.alignRight) {
              (plotRight - line.labelLayout.size.width - 2.dp.toPx()).coerceAtLeast(axisX + 4.dp.toPx())
            } else {
              axisX + 4.dp.toPx()
            }
            val labelY = (line.y - line.labelLayout.size.height - 1.dp.toPx())
              .coerceIn(0f, (size.height - line.labelLayout.size.height).coerceAtLeast(0f))
            drawText(
              textLayoutResult = line.labelLayout,
              topLeft = Offset(labelX, labelY),
            )
          }
        }
      },
  )
}

/**
 * Order book wall & priced event depth map for Section E (Bookmap and orders).
 * Renders resting bid walls (green) and ask walls (red) as horizontal depth bars
 * against a vertical price axis, plus entry/SL/TP reference lines and event markers.
 */
@Composable
internal fun BookmapOrderBookMapChart(
  restingWalls: List<Pair<TradeFlowItem, LiquidityLevelData>>,
  bookEvents: List<Pair<TradeFlowItem, BookEventData>>,
  entryPrice: BigDecimal?,
  stopLoss: BigDecimal?,
  takeProfit: BigDecimal?,
  modifier: Modifier = Modifier,
) {
  val tradeColors = LocalTradeColors.current
  val axisColor = MaterialTheme.colorScheme.outlineVariant
  val tickColor = MaterialTheme.colorScheme.onSurfaceVariant
  val bidColor = tradeColors.profit
  val askColor = tradeColors.loss
  val neutralColor = MaterialTheme.colorScheme.secondary
  val entryColor = MaterialTheme.colorScheme.primary
  val entryLabel = stringResource(R.string.vds_vp_label_entry)
  val slLabel = stringResource(R.string.vds_vp_label_sl)
  val tpLabel = stringResource(R.string.vds_vp_label_tp)

  val textMeasurer = rememberTextMeasurer()
  val textStyle = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum")

  val activeWalls = remember(restingWalls) {
    restingWalls.filter { (item, wall) ->
      !item.isDeleted && item.source != TradeFlowSource.AI_DRAFT && wall.representativePrice() != null
    }
  }
  val activeEvents = remember(bookEvents) {
    bookEvents.filter { (item, ev) ->
      !item.isDeleted && item.source != TradeFlowSource.AI_DRAFT && ev.price != null
    }
  }

  val (domainMin, domainMax, maxWallSize) = remember(activeWalls, activeEvents, entryPrice, stopLoss, takeProfit) {
    val prices = buildList {
      activeWalls.forEach { it.second.representativePrice()?.let { p -> add(p.toDouble()) } }
      activeEvents.forEach { it.second.price?.let { p -> add(p.toDouble()) } }
      entryPrice?.let { add(it.toDouble()) }
      stopLoss?.let { add(it.toDouble()) }
      takeProfit?.let { add(it.toDouble()) }
    }
    val minP = prices.minOrNull() ?: 0.0
    val maxP = prices.maxOrNull() ?: 1.0
    val span = (maxP - minP).takeIf { it > 0.0 } ?: max(1.0, minP * 0.02)
    val pad = span * 0.12
    val maxSz = activeWalls.mapNotNull { it.second.size?.toFloat()?.takeIf { s -> s > 0f } }.maxOrNull() ?: 1f
    Triple(max(0.0, minP - pad), maxP + pad, maxSz)
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .testTag("vds_bm_orderbook_map")
      .drawWithCache {
        val padY = 12.dp.toPx()
        val axisX = 56.dp.toPx()
        val plotRight = (size.width - 10.dp.toPx()).coerceAtLeast(axisX + 20f)
        val plotW = (plotRight - axisX).coerceAtLeast(1f)
        val plotH = (size.height - padY * 2f).coerceAtLeast(1f)
        val span = (domainMax - domainMin).takeIf { it > 0.0 } ?: 1.0

        fun yFor(price: Double): Float {
          val frac = ((price - domainMin) / span).toFloat().coerceIn(0f, 1f)
          return padY + plotH - (frac * plotH)
        }

        val barH = 8.dp.toPx()
        val corner = CornerRadius(3.dp.toPx(), 3.dp.toPx())
        val strokeThin = 1.dp.toPx()
        val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
        val diamondR = 4.5.dp.toPx()

        val maxTick = textMeasurer.measure(
          text = TradeCalculator.formatAmount(BigDecimal.valueOf(domainMax)),
          style = textStyle.copy(color = tickColor),
          maxLines = 1,
        )
        val minTick = textMeasurer.measure(
          text = TradeCalculator.formatAmount(BigDecimal.valueOf(domainMin)),
          style = textStyle.copy(color = tickColor),
          maxLines = 1,
        )

        data class CachedWall(val y: Float, val width: Float, val color: Color, val label: TextLayoutResult)
        val wallBars = activeWalls.mapNotNull { (_, wall) ->
          val price = wall.representativePrice() ?: return@mapNotNull null
          val side = wall.resolvedWallSide()
          val color = when (side) {
            "BID" -> bidColor
            "ASK" -> askColor
            else -> neutralColor
          }
          val sz = wall.size?.toFloat()?.takeIf { it > 0f }
          val barW = if (sz != null) {
            ((sz / maxWallSize) * (plotW * 0.72f)).coerceAtLeast(16.dp.toPx())
          } else {
            plotW * 0.25f
          }
          val text = buildString {
            append(TradeCalculator.formatAmount(price))
            wall.size?.let { s ->
              append(" · ")
              append(OrderFlowNumberParser.formatCompact(s))
            }
          }
          CachedWall(
            y = yFor(price.toDouble()),
            width = barW,
            color = color,
            label = textMeasurer.measure(text = text, style = textStyle.copy(color = color), maxLines = 1),
          )
        }

        val eventPaths = activeEvents.mapNotNull { (_, ev) ->
          val price = ev.price ?: return@mapNotNull null
          val y = yFor(price.toDouble())
          val cx = plotRight - 10.dp.toPx()
          val color = when (ev.side?.name) {
            "BUY" -> bidColor
            "SELL" -> askColor
            else -> neutralColor
          }
          val path = Path().apply {
            moveTo(cx, y - diamondR)
            lineTo(cx + diamondR, y)
            lineTo(cx, y + diamondR)
            lineTo(cx - diamondR, y)
            close()
          }
          path to color
        }

        val refs = buildList {
          entryPrice?.let { add(Triple(yFor(it.toDouble()), entryColor, "$entryLabel ${TradeCalculator.formatAmount(it)}")) }
          stopLoss?.let { add(Triple(yFor(it.toDouble()), askColor, "$slLabel ${TradeCalculator.formatAmount(it)}")) }
          takeProfit?.let { add(Triple(yFor(it.toDouble()), bidColor, "$tpLabel ${TradeCalculator.formatAmount(it)}")) }
        }.map { (y, color, text) ->
          Triple(y, color, textMeasurer.measure(text = text, style = textStyle.copy(color = color), maxLines = 1))
        }

        onDrawBehind {
          drawLine(
            color = axisColor,
            start = Offset(axisX, padY),
            end = Offset(axisX, size.height - padY),
            strokeWidth = strokeThin,
          )
          drawText(
            textLayoutResult = maxTick,
            topLeft = Offset((axisX - maxTick.size.width - 4.dp.toPx()).coerceAtLeast(0f), padY - 2.dp.toPx()),
          )
          drawText(
            textLayoutResult = minTick,
            topLeft = Offset(
              (axisX - minTick.size.width - 4.dp.toPx()).coerceAtLeast(0f),
              (size.height - padY - minTick.size.height + 2.dp.toPx()).coerceAtLeast(0f),
            ),
          )

          for (w in wallBars) {
            drawRoundRect(
              color = w.color.copy(alpha = 0.30f),
              topLeft = Offset(axisX + 1.dp.toPx(), w.y - barH / 2f),
              size = Size(w.width, barH),
              cornerRadius = corner,
            )
            drawRoundRect(
              color = w.color,
              topLeft = Offset(axisX + 1.dp.toPx(), w.y - barH / 2f),
              size = Size(w.width, barH),
              cornerRadius = corner,
              style = Stroke(width = strokeThin),
            )
            drawText(
              textLayoutResult = w.label,
              topLeft = Offset(
                x = axisX + 4.dp.toPx(),
                y = (w.y - barH / 2f - w.label.size.height).coerceIn(0f, (size.height - w.label.size.height).coerceAtLeast(0f)),
              ),
            )
          }

          for ((y, color, layout) in refs) {
            drawLine(
              color = color,
              start = Offset(axisX, y),
              end = Offset(plotRight, y),
              strokeWidth = 1.5.dp.toPx(),
              pathEffect = dash,
            )
            drawText(
              textLayoutResult = layout,
              topLeft = Offset(
                x = (plotRight - layout.size.width - 2.dp.toPx()).coerceAtLeast(axisX + 4.dp.toPx()),
                y = (y - layout.size.height - 1.dp.toPx()).coerceIn(0f, (size.height - layout.size.height).coerceAtLeast(0f)),
              ),
            )
          }

          for ((path, color) in eventPaths) {
            drawPath(path = path, color = color)
          }
        }
      },
  )
}
