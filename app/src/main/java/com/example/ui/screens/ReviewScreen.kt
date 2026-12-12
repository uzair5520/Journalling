package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.Mood
import com.example.model.PeriodReviewContent
import com.example.model.ReviewPeriod
import com.example.ui.ReviewUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReviewScreen(
  uiState: ReviewUiState,
  onSelectPeriod: (ReviewPeriod) -> Unit,
  onPreviousPeriodClick: () -> Unit,
  onNextPeriodClick: () -> Unit,
  onGenerateReviewClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val cardWidthModifier = Modifier
    .fillMaxWidth()
    .widthIn(max = 600.dp)
  val sortedMoods = remember(uiState.stats.moodCounts) {
    uiState.stats.moodCounts.entries.sortedByDescending { it.value }
  }
  val canRequestAiReview = uiState.aiReviewEnabled && uiState.isSignedIn
  val cachedReview = uiState.cachedReview
  val errorMessage = uiState.errorMessageText
    ?: uiState.errorMessageRes?.let { stringResource(it) }

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .testTag("review_screen"),
    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 20.dp),
    verticalArrangement = Arrangement.spacedBy(18.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    item(key = "review_header", contentType = "review_header") {
      Column(
        modifier = cardWidthModifier,
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Text(
          text = stringResource(R.string.review_title),
          style = MaterialTheme.typography.headlineLarge,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
          text = stringResource(R.string.review_subtitle),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    item(key = "review_period_selector", contentType = "review_period_selector") {
      SingleChoiceSegmentedButtonRow(
        modifier = cardWidthModifier.testTag("review_period_selector"),
      ) {
        ReviewPeriod.entries.forEachIndexed { index, period ->
          SegmentedButton(
            selected = uiState.window.period == period,
            onClick = { onSelectPeriod(period) },
            shape = SegmentedButtonDefaults.itemShape(
              index = index,
              count = ReviewPeriod.entries.size,
            ),
            modifier = Modifier.testTag("review_period_${period.apiValue}"),
            label = { Text(text = stringResource(period.labelRes)) },
          )
        }
      }
    }

    item(key = "review_period_navigator", contentType = "review_period_navigator") {
      Card(
        modifier = cardWidthModifier,
        colors = CardDefaults.cardColors(
          containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        shape = MaterialTheme.shapes.medium,
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          IconButton(
            onClick = onPreviousPeriodClick,
            modifier = Modifier.testTag("review_prev_period_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
              contentDescription = stringResource(R.string.review_previous_period_cd),
            )
          }

          Text(
            text = uiState.window.label,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier
              .weight(1f)
              .testTag("review_period_label"),
          )

          IconButton(
            onClick = onNextPeriodClick,
            enabled = uiState.window.offset < 0,
            modifier = Modifier.testTag("review_next_period_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
              contentDescription = stringResource(R.string.review_next_period_cd),
            )
          }
        }
      }
    }

    item(key = "review_stats_card", contentType = "review_stats_card") {
      Card(
        modifier = cardWidthModifier.testTag("review_stats_card"),
        colors = CardDefaults.cardColors(
          containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        shape = MaterialTheme.shapes.medium,
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          Text(
            text = stringResource(R.string.review_stats_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            StatTile(
              label = stringResource(R.string.review_stat_entries),
              value = uiState.stats.entryCount.toString(),
              modifier = Modifier
                .weight(1f)
                .testTag("review_stat_entries"),
            )
            StatTile(
              label = stringResource(R.string.review_stat_active_days),
              value = uiState.stats.activeDays.toString(),
              modifier = Modifier
                .weight(1f)
                .testTag("review_stat_active_days"),
            )
            StatTile(
              label = stringResource(R.string.review_stat_photos),
              value = uiState.stats.photoCount.toString(),
              modifier = Modifier
                .weight(1f)
                .testTag("review_stat_photos"),
            )
          }

          if (uiState.stats.entryCount == 0) {
            Text(
              text = stringResource(R.string.review_empty_period),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.testTag("review_empty_period_text"),
            )
          } else if (uiState.stats.moodCounts.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Text(
                text = stringResource(R.string.review_moods_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )

              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.testTag("review_mood_counts"),
              ) {
                sortedMoods.forEach { (mood, count) ->
                  MoodCountPill(mood = mood, count = count)
                }
              }
            }
          }
        }
      }
    }

    if (errorMessage != null) {
      item(key = "review_error", contentType = "review_error") {
        Text(
          text = errorMessage,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.error,
          modifier = cardWidthModifier.testTag("review_error_text"),
        )
      }
    }

    if (cachedReview != null) {
      item(key = "review_result_${cachedReview.periodKey}", contentType = "review_result") {
        AiReviewResultCard(
          review = cachedReview,
          modifier = cardWidthModifier,
        )
      }
    }

    if (canRequestAiReview) {
      item(key = "review_ai_action", contentType = "review_ai_action") {
        if (cachedReview == null && uiState.stats.entryCount == 0) {
          Text(
            text = stringResource(R.string.review_need_entries_note),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = cardWidthModifier.testTag("review_need_entries_note"),
          )
        } else if (cachedReview == null) {
          Button(
            onClick = onGenerateReviewClick,
            enabled = !uiState.isGenerating && uiState.stats.entryCount > 0,
            modifier = cardWidthModifier.testTag("review_generate_button"),
          ) {
            if (uiState.isGenerating) {
              CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary,
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(text = stringResource(R.string.review_generating))
            } else {
              Icon(
                imageVector = Icons.Outlined.AutoAwesome,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(text = stringResource(R.string.review_generate_button))
            }
          }
        } else {
          OutlinedButton(
            onClick = onGenerateReviewClick,
            enabled = !uiState.isGenerating && uiState.stats.entryCount > 0,
            modifier = cardWidthModifier.testTag("review_regenerate_button"),
          ) {
            if (uiState.isGenerating) {
              CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(text = stringResource(R.string.review_generating))
            } else {
              Icon(
                imageVector = Icons.Outlined.Refresh,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(text = stringResource(R.string.review_regenerate_button))
            }
          }
        }
      }
    }

    item(key = "review_bottom_spacer", contentType = "review_bottom_spacer") {
      Spacer(modifier = Modifier.height(8.dp))
    }
  }
}

@Composable
private fun StatTile(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    color = MaterialTheme.colorScheme.surfaceContainer,
    shape = MaterialTheme.shapes.small,
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.primary,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
    }
  }
}

@Composable
private fun MoodCountPill(
  mood: Mood,
  count: Int,
) {
  val pillBg = lerp(
    MaterialTheme.colorScheme.surfaceContainerLow,
    MaterialTheme.colorScheme.primaryContainer,
    0.65f,
  )
  Surface(
    color = pillBg,
    shape = MaterialTheme.shapes.small,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = mood.icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = Modifier.size(15.dp),
      )
      Text(
        text = "${stringResource(mood.labelRes)} · $count",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onPrimaryContainer,
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiReviewResultCard(
  review: PeriodReviewContent,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier.testTag("review_result_card"),
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ),
    shape = MaterialTheme.shapes.medium,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Outlined.AutoAwesome,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(20.dp),
        )
        Text(
          text = stringResource(R.string.review_card_title),
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }

      if (review.summary.isNotBlank()) {
        ReviewSectionBlock(title = stringResource(R.string.review_section_summary)) {
          Text(
            text = review.summary,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }

      if (review.themes.isNotEmpty()) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        ReviewSectionBlock(title = stringResource(R.string.review_section_themes)) {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            review.themes.forEach { theme ->
              Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = MaterialTheme.shapes.small,
              ) {
                Text(
                  text = theme,
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSecondaryContainer,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
              }
            }
          }
        }
      }

      if (review.moodPattern.isNotBlank()) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        ReviewSectionBlock(title = stringResource(R.string.review_section_mood_pattern)) {
          Text(
            text = review.moodPattern,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }

      if (review.suggestions.isNotEmpty()) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        ReviewSectionBlock(title = stringResource(R.string.review_section_suggestions)) {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            review.suggestions.forEachIndexed { index, suggestion ->
              Text(
                text = "${index + 1}. $suggestion",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ReviewSectionBlock(
  title: String,
  content: @Composable () -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Text(
      text = title,
      style = MaterialTheme.typography.labelLarge,
      color = MaterialTheme.colorScheme.primary,
    )
    content()
  }
}
