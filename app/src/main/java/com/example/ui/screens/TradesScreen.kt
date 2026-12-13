package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingDown
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CandlestickChart
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.Trade
import com.example.model.TradeCalculator
import com.example.model.TradeDirection
import com.example.model.TradeOutcome
import com.example.model.TradeSessionClassifier
import com.example.ui.components.gradeBadgeColors
import com.example.ui.theme.LocalTradeColors
import java.math.BigDecimal

@Composable
fun TradesScreen(
  trades: List<Trade>,
  photoCountsByTrade: Map<String, Int>,
  hasNewTradeDraft: Boolean,
  onNewTradeClick: () -> Unit,
  onDiscardDraftClick: () -> Unit,
  onTradeClick: (String) -> Unit,
  onDeleteTrade: (Trade) -> Unit,
  modifier: Modifier = Modifier,
) {
  val contentWidth = Modifier
    .fillMaxWidth()
    .widthIn(max = 600.dp)

  val currentOnTradeClick by rememberUpdatedState(onTradeClick)
  val currentOnDeleteTrade by rememberUpdatedState(onDeleteTrade)

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .testTag("trades_screen"),
    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 20.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    item(key = "trades_header", contentType = "trades_header") {
      Row(
        modifier = contentWidth,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = stringResource(R.string.trades_title),
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = if (trades.isEmpty()) {
              stringResource(R.string.trades_subtitle)
            } else {
              pluralStringResource(R.plurals.trades_count, trades.size, trades.size)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Button(
          onClick = onNewTradeClick,
          modifier = Modifier.testTag("new_trade_button"),
        ) {
          Icon(
            imageVector = Icons.Outlined.Add,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(text = stringResource(R.string.trades_new_button))
        }
      }
    }

    if (hasNewTradeDraft) {
      item(key = "trades_draft_banner", contentType = "trades_draft_banner") {
        Surface(
          modifier = contentWidth
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onNewTradeClick)
            .testTag("trades_resume_draft_banner"),
          color = MaterialTheme.colorScheme.secondaryContainer,
          shape = MaterialTheme.shapes.medium,
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Outlined.EditNote,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.size(20.dp),
            )
            Text(
              text = stringResource(R.string.trades_draft_banner_text),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.weight(1f),
            )
            TextButton(
              onClick = onDiscardDraftClick,
              modifier = Modifier.testTag("trades_discard_draft_button"),
            ) {
              Text(text = stringResource(R.string.trade_action_discard))
            }
          }
        }
      }
    }

    if (trades.isEmpty()) {
      item(key = "trades_empty", contentType = "trades_empty") {
        Column(
          modifier = contentWidth
            .padding(vertical = 64.dp, horizontal = 16.dp)
            .testTag("trades_empty_state"),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Box(
            modifier = Modifier
              .size(64.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Outlined.CandlestickChart,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.size(30.dp),
            )
          }

          Text(
            text = stringResource(R.string.trades_empty_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
          )

          Text(
            text = stringResource(R.string.trades_empty_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
          )

          Spacer(modifier = Modifier.height(4.dp))

          Button(
            onClick = onNewTradeClick,
            modifier = Modifier.testTag("trades_empty_new_button"),
          ) {
            Icon(
              imageVector = Icons.Outlined.Add,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = stringResource(R.string.trades_new_button))
          }
        }
      }
    } else {
      items(
        items = trades,
        key = { it.id },
        contentType = { "trade_card" },
      ) { trade ->
        val onItemClick = remember(trade.id) { { currentOnTradeClick(trade.id) } }
        val onItemDelete = remember(trade) { { currentOnDeleteTrade(trade) } }
        SwipeableTradeCard(
          trade = trade,
          photoCount = photoCountsByTrade[trade.id] ?: 0,
          onClick = onItemClick,
          onDelete = onItemDelete,
          modifier = contentWidth,
        )
      }
    }

    item(key = "trades_bottom_spacer", contentType = "trades_bottom_spacer") {
      Spacer(modifier = Modifier.height(12.dp))
    }
  }
}

@Composable
private fun SwipeableTradeCard(
  trade: Trade,
  photoCount: Int,
  onClick: () -> Unit,
  onDelete: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val dismissState = rememberSwipeToDismissBoxState(
    confirmValueChange = { value ->
      if (value == SwipeToDismissBoxValue.EndToStart) {
        onDelete()
        true
      } else {
        false
      }
    },
  )

  LaunchedEffect(trade.updatedAt) {
    if (dismissState.currentValue != SwipeToDismissBoxValue.Settled) {
      dismissState.reset()
    }
  }

  SwipeToDismissBox(
    state = dismissState,
    enableDismissFromStartToEnd = false,
    enableDismissFromEndToStart = true,
    modifier = modifier.testTag("trade_card_${trade.id}"),
    backgroundContent = {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .clip(MaterialTheme.shapes.medium)
          .background(MaterialTheme.colorScheme.errorContainer)
          .padding(horizontal = 24.dp),
        contentAlignment = Alignment.CenterEnd,
      ) {
        Icon(
          imageVector = Icons.Outlined.DeleteOutline,
          contentDescription = stringResource(R.string.action_delete),
          tint = MaterialTheme.colorScheme.onErrorContainer,
        )
      }
    },
    content = {
      TradeCard(
        trade = trade,
        photoCount = photoCount,
        onClick = onClick,
      )
    },
  )
}

@Composable
private fun TradeCard(
  trade: Trade,
  photoCount: Int,
  onClick: () -> Unit,
) {
  val tradeColors = LocalTradeColors.current
  val formattedDate = remember(trade.tradeDateMillis) {
    TradeSessionClassifier.formatKarachiDate(trade.tradeDateMillis)
  }
  val netPnlText = remember(trade.netPnl) {
    TradeCalculator.formatAmount(trade.netPnl, signed = true)
  }
  val realisedRText = remember(trade.realisedR) {
    TradeCalculator.formatR(trade.realisedR, signed = true)
  }

  val isLong = trade.direction == TradeDirection.LONG
  val directionBg = if (isLong) tradeColors.profitContainer else tradeColors.lossContainer
  val directionFg = if (isLong) tradeColors.profit else tradeColors.loss

  val pnlColor = when {
    trade.netPnl == null -> MaterialTheme.colorScheme.onSurfaceVariant
    trade.netPnl.compareTo(BigDecimal.ZERO) > 0 -> tradeColors.profit
    trade.netPnl.compareTo(BigDecimal.ZERO) < 0 -> tradeColors.loss
    else -> MaterialTheme.colorScheme.onSurface
  }

  val sessionLabel = trade.session?.let { stringResource(it.labelRes) }
    ?: stringResource(R.string.trade_session_off)

  val cardBorder = when (trade.outcome) {
    TradeOutcome.WIN -> BorderStroke(1.dp, tradeColors.profit.copy(alpha = 0.38f))
    TradeOutcome.LOSS -> BorderStroke(1.dp, tradeColors.loss.copy(alpha = 0.38f))
    TradeOutcome.BREAKEVEN, null -> null
  }

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .clip(MaterialTheme.shapes.medium)
      .clickable(onClick = onClick),
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ),
    border = cardBorder,
    shape = MaterialTheme.shapes.medium,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 18.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = trade.instrument,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Surface(
            color = directionBg,
            shape = MaterialTheme.shapes.small,
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
              Icon(
                imageVector = if (isLong) {
                  Icons.AutoMirrored.Outlined.TrendingUp
                } else {
                  Icons.AutoMirrored.Outlined.TrendingDown
                },
                contentDescription = null,
                tint = directionFg,
                modifier = Modifier.size(13.dp),
              )
              Text(
                text = stringResource(trade.direction.labelRes),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = directionFg,
              )
            }
          }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Text(
          text = netPnlText,
          style = MaterialTheme.typography.titleMedium.copy(
            fontWeight = FontWeight.SemiBold,
            fontFeatureSettings = "tnum",
          ),
          color = pnlColor,
          maxLines = 1,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = formattedDate,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "•",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = if (trade.inKillZone) {
              stringResource(R.string.trade_session_with_kz, sessionLabel)
            } else {
              sessionLabel
            },
            style = MaterialTheme.typography.bodySmall,
            color = if (trade.inKillZone) {
              MaterialTheme.colorScheme.primary
            } else {
              MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Text(
          text = realisedRText,
          style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
          color = pnlColor,
          maxLines = 1,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainerHigh,
          shape = MaterialTheme.shapes.small,
        ) {
          Text(
            text = stringResource(trade.status.labelRes),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
          )
        }

        val outcome = trade.outcome
        if (outcome != null) {
          val outcomeColor = when (outcome) {
            TradeOutcome.WIN -> tradeColors.profit
            TradeOutcome.LOSS -> tradeColors.loss
            TradeOutcome.BREAKEVEN -> MaterialTheme.colorScheme.onSurfaceVariant
          }
          val outcomeBg = when (outcome) {
            TradeOutcome.WIN -> tradeColors.profitContainer
            TradeOutcome.LOSS -> tradeColors.lossContainer
            TradeOutcome.BREAKEVEN -> MaterialTheme.colorScheme.surfaceContainerHigh
          }
          Surface(
            color = outcomeBg,
            shape = MaterialTheme.shapes.small,
          ) {
            Text(
              text = stringResource(outcome.labelRes),
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
              color = outcomeColor,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
          }
        }

        val grade = trade.tradeGrade
        if (grade != null) {
          val (gradeBg, gradeFg) = gradeBadgeColors(grade)
          Surface(
            color = gradeBg,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.testTag("trade_card_grade_${trade.id}"),
          ) {
            Text(
              text = stringResource(R.string.trade_grade_badge, grade.name),
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
              color = gradeFg,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
          }
        }

        if (photoCount > 0) {
          Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.testTag("trade_card_photo_count_${trade.id}"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.Outlined.PhotoLibrary,
                contentDescription = pluralStringResource(
                  R.plurals.trade_photos_count_cd,
                  photoCount,
                  photoCount,
                ),
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(13.dp),
              )
              Text(
                text = photoCount.toString(),
                style = MaterialTheme.typography.labelSmall.copy(
                  fontWeight = FontWeight.SemiBold,
                  fontFeatureSettings = "tnum",
                ),
                color = MaterialTheme.colorScheme.onSecondaryContainer,
              )
            }
          }
        }

        val code = trade.tradeCode
        if (!code.isNullOrBlank()) {
          Text(
            text = code,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.End,
          )
        }
      }
    }
  }
}
