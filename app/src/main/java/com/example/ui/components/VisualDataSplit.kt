package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.model.AnnotationCodec
import com.example.model.TradePhoto
import java.io.File

private val VISUAL_DATA_SPLIT_BREAKPOINT = 340.dp
private val VISUAL_PANE_HEIGHT = 196.dp
private val DATA_PANE_MAX_HEIGHT = 248.dp

enum class VisualTab {
  CHART,
  SCREENSHOT,
}

/**
 * Reusable responsive "Visual | Data" split layout for Order flow sub-sections.
 * - Available width >= 340.dp: Row with visual pane weight 1.7f and data pane weight 1f.
 * - Available width < 340.dp: Column stacking visual first, then data.
 */
@Composable
fun VisualDataSplit(
  visual: @Composable () -> Unit,
  data: @Composable () -> Unit,
  modifier: Modifier = Modifier,
) {
  BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
    val sideBySide = maxWidth >= VISUAL_DATA_SPLIT_BREAKPOINT
    if (sideBySide) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top,
      ) {
        Box(modifier = Modifier.weight(1.7f)) {
          visual()
        }
        Box(modifier = Modifier.weight(1f)) {
          data()
        }
      }
    } else {
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        visual()
        data()
      }
    }
  }
}

/**
 * Rounded bordered visual card containing "Chart" and "Screenshot" tabs.
 * Empty tabs are disabled and show a one-line hint. Tapping the active visual opens full screen.
 */
@Composable
fun OrderFlowVisualPane(
  sectionKey: String,
  title: String,
  hasChart: Boolean,
  emptyChartHint: String,
  screenshots: List<TradePhoto>,
  emptyScreenshotHint: String = stringResource(R.string.vds_empty_screenshot_hint),
  chartContent: @Composable (isFullScreen: Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val hasScreenshots = screenshots.isNotEmpty()
  var selectedTab by rememberSaveable(sectionKey) {
    mutableStateOf(
      when {
        hasChart -> VisualTab.CHART
        hasScreenshots -> VisualTab.SCREENSHOT
        else -> VisualTab.CHART
      },
    )
  }

  // Keep selected tab aligned when data appears/disappears
  val effectiveTab = when (selectedTab) {
    VisualTab.CHART -> if (!hasChart && hasScreenshots) VisualTab.SCREENSHOT else VisualTab.CHART
    VisualTab.SCREENSHOT -> if (!hasScreenshots && hasChart) VisualTab.CHART else VisualTab.SCREENSHOT
  }

  var showFullScreen by rememberSaveable(sectionKey) { mutableStateOf(false) }
  var lastScreenshotIndex by rememberSaveable(sectionKey) { mutableStateOf(0) }

  Surface(
    modifier = modifier
      .fillMaxWidth()
      .testTag("vds_visual_pane_$sectionKey"),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    shape = MaterialTheme.shapes.medium,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      // Tab header row (Chart | Screenshot)
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        VisualTabChip(
          label = stringResource(R.string.vds_tab_chart),
          icon = Icons.Outlined.ShowChart,
          selected = effectiveTab == VisualTab.CHART && hasChart,
          enabled = hasChart,
          onClick = { selectedTab = VisualTab.CHART },
          modifier = Modifier
            .weight(1f)
            .testTag("vds_tab_chart_$sectionKey"),
        )
        VisualTabChip(
          label = stringResource(R.string.vds_tab_screenshot),
          icon = Icons.Outlined.Image,
          selected = effectiveTab == VisualTab.SCREENSHOT && hasScreenshots,
          enabled = hasScreenshots,
          onClick = { selectedTab = VisualTab.SCREENSHOT },
          modifier = Modifier
            .weight(1f)
            .testTag("vds_tab_screenshot_$sectionKey"),
        )
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      // Visual body
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(VISUAL_PANE_HEIGHT)
          .clip(RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp))
          .let { base ->
            val canExpand = (effectiveTab == VisualTab.CHART && hasChart) ||
              (effectiveTab == VisualTab.SCREENSHOT && hasScreenshots)
            if (canExpand) {
              base.clickable(onClick = { showFullScreen = true })
            } else {
              base
            }
          }
          .testTag("vds_visual_body_$sectionKey"),
      ) {
        when {
          effectiveTab == VisualTab.CHART && hasChart -> {
            Box(
              modifier = Modifier
                .fillMaxSize()
                .padding(6.dp),
            ) {
              chartContent(false)
            }
            ExpandOverlayButton(
              onClick = { showFullScreen = true },
              modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(4.dp)
                .testTag("vds_expand_$sectionKey"),
            )
          }

          effectiveTab == VisualTab.SCREENSHOT && hasScreenshots -> {
            val pagerState = rememberPagerState(
              initialPage = lastScreenshotIndex.coerceIn(0, screenshots.lastIndex),
              pageCount = { screenshots.size },
            )
            lastScreenshotIndex = pagerState.currentPage

            HorizontalPager(
              state = pagerState,
              modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
            ) { page ->
              val photo = screenshots[page]
              AnnotatedScreenshotFitBox(
                photo = photo,
                memoryCachePrefix = "vds_thumb",
                modifier = Modifier.fillMaxSize(),
              )
            }

            if (screenshots.size > 1) {
              Surface(
                color = Color.Black.copy(alpha = 0.65f),
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                  .align(Alignment.BottomCenter)
                  .padding(6.dp),
              ) {
                Text(
                  text = stringResource(
                    R.string.vds_screenshot_page_indicator,
                    pagerState.currentPage + 1,
                    screenshots.size,
                  ),
                  style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                  color = Color.White,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                )
              }
            }

            ExpandOverlayButton(
              onClick = { showFullScreen = true },
              modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(4.dp)
                .testTag("vds_expand_$sectionKey"),
            )
          }

          else -> {
            val hint = if (effectiveTab == VisualTab.SCREENSHOT) {
              emptyScreenshotHint
            } else {
              emptyChartHint
            }
            Column(
              modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
              verticalArrangement = Arrangement.Center,
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Icon(
                imageVector = if (effectiveTab == VisualTab.SCREENSHOT) {
                  Icons.Outlined.Image
                } else {
                  Icons.Outlined.ShowChart
                },
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier.size(28.dp),
              )
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = hint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }
  }

  if (showFullScreen) {
    FullScreenVisualDialog(
      title = title,
      isScreenshot = effectiveTab == VisualTab.SCREENSHOT && hasScreenshots,
      screenshots = screenshots,
      initialScreenshotIndex = lastScreenshotIndex.coerceIn(0, (screenshots.size - 1).coerceAtLeast(0)),
      chartContent = { chartContent(true) },
      onDismiss = { showFullScreen = false },
    )
  }
}

@Composable
private fun VisualTabChip(
  label: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  selected: Boolean,
  enabled: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val bgColor = when {
    !enabled -> Color.Transparent
    selected -> MaterialTheme.colorScheme.primaryContainer
    else -> Color.Transparent
  }
  val contentColor = when {
    !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    selected -> MaterialTheme.colorScheme.onPrimaryContainer
    else -> MaterialTheme.colorScheme.onSurfaceVariant
  }
  Surface(
    color = bgColor,
    shape = RoundedCornerShape(8.dp),
    modifier = modifier
      .defaultMinSize(minHeight = 48.dp)
      .clip(RoundedCornerShape(8.dp))
      .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier)
      .alpha(if (enabled) 1f else 0.7f),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 6.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = contentColor,
        modifier = Modifier.size(14.dp),
      )
      Spacer(modifier = Modifier.width(4.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(
          fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        ),
        color = contentColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun ExpandOverlayButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  IconButton(
    onClick = onClick,
    modifier = modifier,
  ) {
    Box(
      modifier = Modifier
        .size(28.dp)
        .clip(CircleShape)
        .background(Color.Black.copy(alpha = 0.55f)),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = Icons.Outlined.OpenInFull,
        contentDescription = stringResource(R.string.vds_expand_visual_cd),
        tint = Color.White,
        modifier = Modifier.size(15.dp),
      )
    }
  }
}

@Composable
fun OrderFlowDataPane(
  sectionKey: String,
  draftCount: Int,
  editExpanded: Boolean,
  onToggleEdit: () -> Unit,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  val scrollState = rememberScrollState()
  Surface(
    modifier = modifier
      .fillMaxWidth()
      .testTag("vds_data_pane_$sectionKey"),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    shape = MaterialTheme.shapes.medium,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(8.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      if (draftCount > 0) {
        Surface(
          color = MaterialTheme.colorScheme.tertiaryContainer,
          shape = RoundedCornerShape(999.dp),
          modifier = Modifier.testTag("vds_drafts_badge_$sectionKey"),
        ) {
          Text(
            text = pluralStringResource(R.plurals.vds_drafts_badge, draftCount, draftCount),
            style = MaterialTheme.typography.labelSmall.copy(
              fontWeight = FontWeight.SemiBold,
              fontFeatureSettings = "tnum",
            ),
            color = MaterialTheme.colorScheme.onTertiaryContainer,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
          )
        }
      }

      Column(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(max = DATA_PANE_MAX_HEIGHT - if (draftCount > 0) 24.dp else 0.dp)
          .verticalScroll(scrollState),
        verticalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        content()
      }

      OutlinedButton(
        onClick = onToggleEdit,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
        modifier = Modifier
          .fillMaxWidth()
          .defaultMinSize(minHeight = 48.dp)
          .testTag("vds_edit_button_$sectionKey"),
      ) {
        Icon(
          imageVector = if (editExpanded) Icons.Outlined.Check else Icons.Outlined.Edit,
          contentDescription = null,
          modifier = Modifier.size(15.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
          text = stringResource(
            if (editExpanded) R.string.vds_hide_editor_button else R.string.vds_edit_button,
          ),
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
fun VisualDataRow(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
  valueColor: Color = MaterialTheme.colorScheme.onSurface,
) {
  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(0.dp),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    Text(
      text = value.ifBlank { stringResource(R.string.vds_missing_value) },
      style = MaterialTheme.typography.bodySmall.copy(
        fontWeight = FontWeight.Bold,
        fontFeatureSettings = "tnum",
      ),
      color = valueColor,
      maxLines = 2,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun AnnotatedScreenshotFitBox(
  photo: TradePhoto,
  memoryCachePrefix: String,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val marks = remember(photo.annotations) { AnnotationCodec.decode(photo.annotations) }
  val imageAspectRatio = rememberImageAspectRatio(photo.filePath, photo.updatedAt)
  val request = remember(photo.filePath, photo.updatedAt, context, memoryCachePrefix) {
    ImageRequest.Builder(context)
      .data(File(photo.filePath))
      .memoryCacheKey("${memoryCachePrefix}|${photo.id}|${photo.updatedAt}")
      .build()
  }

  Box(modifier = modifier) {
    AsyncImage(
      model = request,
      contentDescription = photo.description ?: stringResource(photo.category.labelRes),
      contentScale = ContentScale.Fit,
      modifier = Modifier.fillMaxSize(),
    )
    if (marks.isNotEmpty()) {
      AnnotationOverlayCanvas(
        marks = marks,
        imageAspectRatio = imageAspectRatio,
        cropToFill = false,
        modifier = Modifier.fillMaxSize(),
      )
    }
  }
}

@Composable
private fun FullScreenVisualDialog(
  title: String,
  isScreenshot: Boolean,
  screenshots: List<TradePhoto>,
  initialScreenshotIndex: Int,
  chartContent: @Composable () -> Unit,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val activity = remember(context) { context.findActivity() }
  var forcedLandscape by rememberSaveable { mutableStateOf(false) }

  // Allow landscape orientation while full-screen viewer is open, restoring original on close
  DisposableEffect(activity, forcedLandscape) {
    val previousOrientation = activity?.requestedOrientation
    if (activity != null) {
      activity.requestedOrientation = if (forcedLandscape) {
        ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
      } else {
        ActivityInfo.SCREEN_ORIENTATION_FULL_USER
      }
    }
    onDispose {
      if (activity != null && previousOrientation != null) {
        activity.requestedOrientation = previousOrientation
      }
    }
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier.fillMaxSize(),
      color = if (isScreenshot) Color.Black else MaterialTheme.colorScheme.surface,
    ) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .statusBarsPadding()
          .navigationBarsPadding(),
      ) {
        // Header bar
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.testTag("vds_fullscreen_close"),
          ) {
            Icon(
              imageVector = Icons.Outlined.Close,
              contentDescription = stringResource(R.string.vds_close_fullscreen_cd),
              tint = if (isScreenshot) Color.White else MaterialTheme.colorScheme.onSurface,
            )
          }
          Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = if (isScreenshot) Color.White else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          if (activity != null) {
            IconButton(
              onClick = { forcedLandscape = !forcedLandscape },
              modifier = Modifier.testTag("vds_fullscreen_rotate"),
            ) {
              Icon(
                imageVector = Icons.Outlined.ScreenRotation,
                contentDescription = stringResource(R.string.vds_rotate_screen_cd),
                tint = if (isScreenshot) Color.White else MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }

        HorizontalDivider(
          color = if (isScreenshot) {
            Color.White.copy(alpha = 0.14f)
          } else {
            MaterialTheme.colorScheme.outlineVariant
          },
        )

        if (isScreenshot && screenshots.isNotEmpty()) {
          val pagerState = rememberPagerState(
            initialPage = initialScreenshotIndex.coerceIn(0, screenshots.lastIndex),
            pageCount = { screenshots.size },
          )
          Box(modifier = Modifier.fillMaxSize()) {
            HorizontalPager(
              state = pagerState,
              modifier = Modifier.fillMaxSize(),
            ) { page ->
              val photo = screenshots[page]
              ZoomableAnnotatedScreenshot(
                photo = photo,
                modifier = Modifier.fillMaxSize(),
              )
            }
            if (screenshots.size > 1) {
              Surface(
                color = Color.Black.copy(alpha = 0.65f),
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                  .align(Alignment.BottomCenter)
                  .padding(12.dp),
              ) {
                Text(
                  text = stringResource(
                    R.string.vds_screenshot_page_indicator,
                    pagerState.currentPage + 1,
                    screenshots.size,
                  ),
                  style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                  color = Color.White,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                )
              }
            }
          }
        } else {
          Box(
            modifier = Modifier
              .fillMaxSize()
              .padding(12.dp),
          ) {
            chartContent()
          }
        }
      }
    }
  }
}

@Composable
private fun ZoomableAnnotatedScreenshot(
  photo: TradePhoto,
  modifier: Modifier = Modifier,
) {
  var scale by remember(photo.id) { mutableFloatStateOf(1f) }
  var offset by remember(photo.id) { mutableStateOf(Offset.Zero) }
  var containerSize by remember { mutableStateOf(IntSize.Zero) }

  Box(
    modifier = modifier
      .clipToBounds()
      .onSizeChanged { containerSize = it }
      .pointerInput(photo.id) {
        detectTransformGestures { _, pan, zoom, _ ->
          val nextScale = (scale * zoom).coerceIn(1f, 5f)
          if (nextScale <= 1f) {
            scale = 1f
            offset = Offset.Zero
          } else {
            val maxX = ((containerSize.width * nextScale) - containerSize.width).coerceAtLeast(0f) / 2f
            val maxY = ((containerSize.height * nextScale) - containerSize.height).coerceAtLeast(0f) / 2f
            scale = nextScale
            offset = Offset(
              x = (offset.x + pan.x).coerceIn(-maxX, maxX),
              y = (offset.y + pan.y).coerceIn(-maxY, maxY),
            )
          }
        }
      },
  ) {
    AnnotatedScreenshotFitBox(
      photo = photo,
      memoryCachePrefix = "vds_full",
      modifier = Modifier
        .fillMaxSize()
        .graphicsLayer {
          scaleX = scale
          scaleY = scale
          translationX = offset.x
          translationY = offset.y
        },
    )
  }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
  is Activity -> this
  is ContextWrapper -> baseContext.findActivity()
  else -> null
}
