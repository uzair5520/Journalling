package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Compare
import androidx.compose.material.icons.outlined.CropSquare
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.HorizontalRule
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.VerticalAlignCenter
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.model.AnnotationColor
import com.example.model.AnnotationGeometry
import com.example.model.AnnotationMark
import com.example.model.AnnotationPreset
import com.example.model.AnnotationPresets
import com.example.model.AnnotationType
import com.example.model.ForgivingNumberParser
import com.example.model.NormalizedPoint
import com.example.model.TradePhoto
import com.example.model.TradePhotoCategory
import java.io.File
import kotlin.math.hypot

internal enum class AnnotatorTool(
  val labelRes: Int,
  val icon: ImageVector,
  val markType: AnnotationType? = null,
) {
  HORIZONTAL_LINE(R.string.annotation_tool_hline, Icons.Outlined.HorizontalRule, AnnotationType.HORIZONTAL_LINE),
  VERTICAL_LINE(R.string.annotation_tool_vline, Icons.Outlined.VerticalAlignCenter, AnnotationType.VERTICAL_LINE),
  TRENDLINE(R.string.annotation_tool_trendline, Icons.AutoMirrored.Outlined.ShowChart, AnnotationType.TRENDLINE),
  RECTANGLE(R.string.annotation_tool_rectangle, Icons.Outlined.CropSquare, AnnotationType.RECTANGLE),
  ARROW(R.string.annotation_tool_arrow, Icons.AutoMirrored.Outlined.ArrowForward, AnnotationType.ARROW),
  TEXT(R.string.annotation_tool_text, Icons.Outlined.TextFields, AnnotationType.TEXT),
  FREEHAND(R.string.annotation_tool_freehand, Icons.Outlined.Draw, AnnotationType.FREEHAND),
  MARKER(R.string.annotation_tool_marker, Icons.Outlined.Place, AnnotationType.MARKER),
  ERASER(R.string.annotation_tool_eraser, Icons.Outlined.AutoFixHigh, null),
  ;

  companion object {
    fun fromMarkType(type: AnnotationType): AnnotatorTool =
      entries.firstOrNull { it.markType == type } ?: HORIZONTAL_LINE
  }
}

internal data class PendingMarkPrompt(
  val mark: AnnotationMark,
  val preset: AnnotationPreset?,
)

internal data class PendingVpOverwrite(
  val fieldKey: String,
  val fieldLabel: String,
  val existingValue: String,
  val newValue: String,
)

/**
 * Converts a screen-space pointer position inside the zoomed/panned viewer box into
 * normalized (0..1) image coordinates.
 */
internal fun screenToNormalizedImagePoint(
  screenPoint: Offset,
  containerSize: IntSize,
  scale: Float,
  offset: Offset,
  imageAspectRatio: Float,
): NormalizedPoint {
  val w = containerSize.width.toFloat()
  val h = containerSize.height.toFloat()
  if (w <= 0f || h <= 0f || scale <= 0f) return NormalizedPoint(0.5f, 0.5f)
  val cx = w / 2f
  val cy = h / 2f
  val localX = cx + (screenPoint.x - cx - offset.x) / scale
  val localY = cy + (screenPoint.y - cy - offset.y) / scale
  val rect = computeImageDisplayRect(
    containerWidth = w,
    containerHeight = h,
    imageAspectRatio = imageAspectRatio,
    cropToFill = false,
  )
  val norm = rect.pxToNorm(localX, localY)
  return NormalizedPoint(norm.x, norm.y).clamped()
}

/**
 * Handles gestures in Annotate mode:
 * - Two or more fingers: pinch-zoom & pan (cancels any active draft mark).
 * - One finger: draw/place/erase marks mapped into normalized 0..1 image space.
 */
internal suspend fun PointerInputScope.detectAnnotateGestures(
  activeTool: () -> AnnotatorTool,
  activeColor: () -> AnnotationColor,
  activePreset: () -> AnnotationPreset?,
  toNorm: (Offset) -> NormalizedPoint,
  currentScale: () -> Float,
  onTransform: (zoom: Float, pan: Offset) -> Unit,
  onPreviewChange: (AnnotationMark?) -> Unit,
  onEraseAt: (NormalizedPoint, tolerance: Float) -> Unit,
  onMarkCompleted: (AnnotationMark, AnnotationPreset?) -> Unit,
) {
  awaitEachGesture {
    val firstDown = awaitFirstDown(requireUnconsumed = false)
    val startNorm = toNorm(firstDown.position)
    val tool = activeTool()
    val color = activeColor()
    val preset = activePreset()
    val markType = preset?.type ?: tool.markType
    var multiTouchOccurred = false
    var freehandPoints: MutableList<NormalizedPoint>? = null
    var lastNorm = startNorm
    var maxDragPx = 0f

    if (tool != AnnotatorTool.ERASER && markType != null) {
      val initial = when (markType) {
        AnnotationType.FREEHAND -> {
          freehandPoints = mutableListOf(startNorm)
          AnnotationMark(
            type = AnnotationType.FREEHAND,
            x1 = startNorm.x,
            y1 = startNorm.y,
            x2 = startNorm.x,
            y2 = startNorm.y,
            color = color,
            label = preset?.label,
            points = freehandPoints.toList(),
          )
        }
        AnnotationType.HORIZONTAL_LINE,
        AnnotationType.VERTICAL_LINE,
        AnnotationType.TRENDLINE,
        AnnotationType.RECTANGLE,
        AnnotationType.ARROW,
        AnnotationType.MARKER,
        -> AnnotationMark(
          type = markType,
          x1 = startNorm.x,
          y1 = startNorm.y,
          x2 = startNorm.x,
          y2 = startNorm.y,
          color = color,
          label = preset?.label,
        )
        AnnotationType.TEXT -> null
      }
      if (initial != null) onPreviewChange(initial)
    }

    var erasedDuringGesture = false

    while (true) {
      val event = awaitPointerEvent()
      val pressed = event.changes.filter { it.pressed }
      if (pressed.isEmpty()) {
        break
      }

      if (pressed.size >= 2) {
        if (!multiTouchOccurred) {
          multiTouchOccurred = true
          onPreviewChange(null)
        }
        val zoom = event.calculateZoom()
        val pan = event.calculatePan()
        if (zoom != 1f || pan != Offset.Zero) {
          onTransform(zoom, pan)
        }
        event.changes.forEach { it.consume() }
      } else if (!multiTouchOccurred) {
        val change = pressed.first()
        val delta = change.positionChange()
        maxDragPx += hypot(delta.x.toDouble(), delta.y.toDouble()).toFloat()
        val currNorm = toNorm(change.position)
        lastNorm = currNorm
        change.consume()

        if (tool == AnnotatorTool.ERASER && preset == null) {
          val tolerance = (AnnotationGeometry.DEFAULT_ERASER_RADIUS_NORM / currentScale().coerceAtLeast(1f))
            .coerceIn(0.015f, 0.06f)
          onEraseAt(currNorm, tolerance)
          erasedDuringGesture = true
        } else if (markType != null) {
          when (markType) {
            AnnotationType.HORIZONTAL_LINE -> onPreviewChange(
              AnnotationMark(
                type = markType,
                x1 = 0f,
                y1 = currNorm.y,
                x2 = 1f,
                y2 = currNorm.y,
                color = color,
                label = preset?.label,
              ),
            )
            AnnotationType.VERTICAL_LINE -> onPreviewChange(
              AnnotationMark(
                type = markType,
                x1 = currNorm.x,
                y1 = 0f,
                x2 = currNorm.x,
                y2 = 1f,
                color = color,
                label = preset?.label,
              ),
            )
            AnnotationType.TRENDLINE,
            AnnotationType.RECTANGLE,
            AnnotationType.ARROW,
            -> onPreviewChange(
              AnnotationMark(
                type = markType,
                x1 = startNorm.x,
                y1 = startNorm.y,
                x2 = currNorm.x,
                y2 = currNorm.y,
                color = color,
                label = preset?.label,
              ),
            )
            AnnotationType.FREEHAND -> {
              val pts = freehandPoints ?: mutableListOf(startNorm).also { freehandPoints = it }
              val prev = pts.lastOrNull()
              if (prev == null || hypot((currNorm.x - prev.x).toDouble(), (currNorm.y - prev.y).toDouble()) >= 0.004) {
                pts.add(currNorm)
                onPreviewChange(
                  AnnotationMark(
                    type = AnnotationType.FREEHAND,
                    x1 = startNorm.x,
                    y1 = startNorm.y,
                    x2 = currNorm.x,
                    y2 = currNorm.y,
                    color = color,
                    label = preset?.label,
                    points = pts.toList(),
                  ),
                )
              }
            }
            AnnotationType.MARKER -> onPreviewChange(
              AnnotationMark(
                type = AnnotationType.MARKER,
                x1 = currNorm.x,
                y1 = currNorm.y,
                x2 = currNorm.x,
                y2 = currNorm.y,
                color = color,
                label = preset?.label,
              ),
            )
            AnnotationType.TEXT -> Unit
          }
        }
      }
    }

    onPreviewChange(null)
    if (multiTouchOccurred) return@awaitEachGesture

    if (tool == AnnotatorTool.ERASER && preset == null) {
      if (!erasedDuringGesture) {
        val tolerance = (AnnotationGeometry.DEFAULT_ERASER_RADIUS_NORM / currentScale().coerceAtLeast(1f))
          .coerceIn(0.015f, 0.06f)
        onEraseAt(startNorm, tolerance)
      }
      return@awaitEachGesture
    }

    if (markType == null) return@awaitEachGesture

    val finalized: AnnotationMark? = when (markType) {
      AnnotationType.HORIZONTAL_LINE -> AnnotationMark(
        type = AnnotationType.HORIZONTAL_LINE,
        x1 = 0f,
        y1 = lastNorm.y,
        x2 = 1f,
        y2 = lastNorm.y,
        color = color,
        label = preset?.label,
      )
      AnnotationType.VERTICAL_LINE -> AnnotationMark(
        type = AnnotationType.VERTICAL_LINE,
        x1 = lastNorm.x,
        y1 = 0f,
        x2 = lastNorm.x,
        y2 = 1f,
        color = color,
        label = preset?.label,
      )
      AnnotationType.TRENDLINE,
      AnnotationType.RECTANGLE,
      AnnotationType.ARROW,
      -> {
        if (maxDragPx < 8f) {
          // Friendly default geometry when user taps a preset box/arrow/trendline chip once
          if (preset != null) {
            val dx = 0.14f
            val dy = if (markType == AnnotationType.RECTANGLE) 0.09f else -0.06f
            AnnotationMark(
              type = markType,
              x1 = (lastNorm.x - dx / 2f).coerceIn(0f, 1f),
              y1 = (lastNorm.y - dy / 2f).coerceIn(0f, 1f),
              x2 = (lastNorm.x + dx / 2f).coerceIn(0f, 1f),
              y2 = (lastNorm.y + dy / 2f).coerceIn(0f, 1f),
              color = color,
              label = preset.label,
            )
          } else {
            null
          }
        } else {
          AnnotationMark(
            type = markType,
            x1 = startNorm.x,
            y1 = startNorm.y,
            x2 = lastNorm.x,
            y2 = lastNorm.y,
            color = color,
            label = preset?.label,
          )
        }
      }
      AnnotationType.FREEHAND -> {
        val pts = freehandPoints.orEmpty()
        if (pts.isEmpty()) {
          null
        } else {
          AnnotationMark(
            type = AnnotationType.FREEHAND,
            x1 = pts.first().x,
            y1 = pts.first().y,
            x2 = pts.last().x,
            y2 = pts.last().y,
            color = color,
            label = preset?.label,
            points = pts.toList(),
          )
        }
      }
      AnnotationType.MARKER -> AnnotationMark(
        type = AnnotationType.MARKER,
        x1 = lastNorm.x,
        y1 = lastNorm.y,
        x2 = lastNorm.x,
        y2 = lastNorm.y,
        color = color,
        label = preset?.label,
      )
      AnnotationType.TEXT -> AnnotationMark(
        type = AnnotationType.TEXT,
        x1 = lastNorm.x,
        y1 = lastNorm.y,
        x2 = lastNorm.x,
        y2 = lastNorm.y,
        color = color,
        label = preset?.label,
      )
    }

    if (finalized != null) {
      onMarkCompleted(finalized.normalized(), preset)
    }
  }
}

@Composable
internal fun AnnotateBottomToolbar(
  category: TradePhotoCategory,
  selectedTool: AnnotatorTool,
  selectedColor: AnnotationColor,
  selectedPreset: AnnotationPreset?,
  canUndo: Boolean,
  canRedo: Boolean,
  onSelectPreset: (AnnotationPreset?) -> Unit,
  onSelectTool: (AnnotatorTool) -> Unit,
  onSelectColor: (AnnotationColor) -> Unit,
  onUndo: () -> Unit,
  onRedo: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val presets = remember(category) { AnnotationPresets.forCategory(category) }

  Column(
    modifier = modifier
      .fillMaxWidth()
      .background(Color.Black.copy(alpha = 0.80f))
      .navigationBarsPadding()
      .padding(horizontal = 10.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    // 1. Category preset chip row above the toolbar
    if (presets.isNotEmpty()) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState())
          .testTag("annotation_preset_row"),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        presets.forEach { preset ->
          val isSelected = selectedPreset?.id == preset.id
          FilterChip(
            selected = isSelected,
            onClick = { onSelectPreset(if (isSelected) null else preset) },
            leadingIcon = {
              Box(
                modifier = Modifier
                  .size(10.dp)
                  .clip(CircleShape)
                  .background(Color(preset.defaultColor.argb)),
              )
            },
            label = {
              Text(
                text = preset.label,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
              )
            },
            colors = FilterChipDefaults.filterChipColors(
              containerColor = Color.White.copy(alpha = 0.12f),
              labelColor = Color.White,
              selectedContainerColor = Color(preset.defaultColor.argb).copy(alpha = 0.30f),
              selectedLabelColor = Color.White,
            ),
            modifier = Modifier
              .defaultMinSize(minHeight = 48.dp)
              .testTag("annotation_preset_${preset.id}"),
          )
        }
      }
    }

    // 2. Colors + Undo / Redo row
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        AnnotationColor.entries.forEach { color ->
          val isSelected = selectedColor == color
          Box(
            modifier = Modifier
              .size(48.dp)
              .clip(CircleShape)
              .clickable { onSelectColor(color) }
              .testTag("annotation_color_${color.wire}"),
            contentAlignment = Alignment.Center,
          ) {
            Box(
              modifier = Modifier
                .size(if (isSelected) 28.dp else 22.dp)
                .clip(CircleShape)
                .background(Color(color.argb))
                .border(
                  width = if (isSelected) 3.dp else 1.dp,
                  color = if (isSelected) Color.White else Color.White.copy(alpha = 0.5f),
                  shape = CircleShape,
                ),
            )
          }
        }
      }

      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(
          onClick = onUndo,
          enabled = canUndo,
          modifier = Modifier
            .size(48.dp)
            .testTag("annotation_undo_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Outlined.Undo,
            contentDescription = stringResource(R.string.annotation_tool_undo),
            tint = if (canUndo) Color.White else Color.White.copy(alpha = 0.35f),
          )
        }
        IconButton(
          onClick = onRedo,
          enabled = canRedo,
          modifier = Modifier
            .size(48.dp)
            .testTag("annotation_redo_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Outlined.Redo,
            contentDescription = stringResource(R.string.annotation_tool_redo),
            tint = if (canRedo) Color.White else Color.White.copy(alpha = 0.35f),
          )
        }
      }
    }

    // 3. Tool row
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState())
        .testTag("annotation_tool_row"),
      horizontalArrangement = Arrangement.spacedBy(4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      AnnotatorTool.entries.forEach { tool ->
        val isSelected = selectedPreset == null && selectedTool == tool
        Surface(
          color = if (isSelected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.12f),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier
            .defaultMinSize(minWidth = 54.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable { onSelectTool(tool) }
            .testTag("annotation_tool_${tool.name.lowercase()}"),
        ) {
          Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            Icon(
              imageVector = tool.icon,
              contentDescription = stringResource(tool.labelRes),
              tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else Color.White,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = stringResource(tool.labelRes),
              style = MaterialTheme.typography.labelSmall,
              color = if (isSelected) MaterialTheme.colorScheme.onPrimary else Color.White,
              maxLines = 1,
              softWrap = false,
            )
          }
        }
      }
    }

    Text(
      text = stringResource(R.string.trade_photo_annotate_hint),
      style = MaterialTheme.typography.labelSmall,
      color = Color.White.copy(alpha = 0.7f),
      modifier = Modifier.padding(horizontal = 4.dp),
    )
  }
}

@Composable
internal fun AnnotationMarkPromptDialog(
  prompt: PendingMarkPrompt,
  onDismiss: () -> Unit,
  onConfirm: (price: String?, text: String?) -> Unit,
) {
  val asksForText = prompt.preset?.asksForText == true || prompt.mark.type == AnnotationType.TEXT
  val asksForPrice = prompt.preset?.asksForPrice == true
  var priceInput by rememberSaveable(prompt.hashCode()) { mutableStateOf("") }
  var textInput by rememberSaveable(prompt.hashCode()) { mutableStateOf("") }
  val hintState = rememberRejectedCharsHint()

  val title = if (prompt.preset != null) {
    stringResource(R.string.annotation_preset_dialog_title, prompt.preset.label)
  } else {
    stringResource(R.string.annotation_text_dialog_title)
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(text = title) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (asksForPrice) {
          OutlinedTextField(
            value = priceInput,
            onValueChange = { raw ->
              priceInput = raw
              if (ForgivingNumberParser.sanitize(raw, allowNegative = false, allowSuffixes = false).hadRejectedChars) {
                hintState.trigger()
              }
            },
            label = { Text(text = stringResource(R.string.annotation_price_optional_label)) },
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
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("annotation_price_input"),
          )
        }
        if (asksForText) {
          OutlinedTextField(
            value = textInput,
            onValueChange = { textInput = it },
            label = { Text(text = stringResource(R.string.annotation_note_label)) },
            placeholder = { Text(text = stringResource(R.string.annotation_note_hint)) },
            maxLines = 3,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("annotation_note_input"),
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val normalizedPrice = priceInput.trim().takeIf(String::isNotEmpty)?.let { raw ->
            ForgivingNumberParser.parseDecimal(raw, allowNegative = false, allowSuffixes = false)
              ?.let { it.stripTrailingZeros().toPlainString() }
              ?: raw
          }
          val cleanText = textInput.trim().ifEmpty { null }
          onConfirm(normalizedPrice, cleanText)
        },
        modifier = Modifier
          .defaultMinSize(minHeight = 48.dp)
          .testTag("annotation_prompt_confirm"),
      ) {
        Text(text = stringResource(R.string.annotation_place_action))
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
      ) {
        Text(text = stringResource(R.string.action_cancel))
      }
    },
  )
}

@Composable
internal fun VpFieldOverwriteConfirmDialog(
  overwrite: PendingVpOverwrite,
  onConfirmOverwrite: () -> Unit,
  onKeepExisting: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onKeepExisting,
    title = {
      Text(text = stringResource(R.string.annotation_vp_overwrite_title, overwrite.fieldLabel))
    },
    text = {
      Text(
        text = stringResource(
          R.string.annotation_vp_overwrite_message,
          overwrite.fieldLabel,
          overwrite.existingValue,
          overwrite.newValue,
        ),
      )
    },
    confirmButton = {
      Button(
        onClick = onConfirmOverwrite,
        modifier = Modifier
          .defaultMinSize(minHeight = 48.dp)
          .testTag("annotation_vp_overwrite_confirm"),
      ) {
        Text(text = stringResource(R.string.annotation_vp_overwrite_confirm))
      }
    },
    dismissButton = {
      TextButton(
        onClick = onKeepExisting,
        modifier = Modifier
          .defaultMinSize(minHeight = 48.dp)
          .testTag("annotation_vp_overwrite_keep"),
      ) {
        Text(text = stringResource(R.string.annotation_vp_overwrite_keep))
      }
    },
  )
}

@Composable
internal fun BeforeAfterPickerDialog(
  candidates: List<TradePhoto>,
  onSelect: (TradePhoto) -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(text = stringResource(R.string.trade_photo_before_after_pick_title)) },
    text = {
      if (candidates.isEmpty()) {
        Text(text = stringResource(R.string.trade_photo_before_after_empty))
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(candidates, key = { it.id }) { candidate ->
            val marks = remember(candidate.annotations) {
              com.example.model.AnnotationCodec.decode(candidate.annotations)
            }
            val aspect = rememberImageAspectRatio(candidate.filePath, candidate.updatedAt)
            Surface(
              color = MaterialTheme.colorScheme.surfaceContainer,
              shape = MaterialTheme.shapes.small,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.small)
                .clickable { onSelect(candidate) }
                .testTag("before_after_pick_${candidate.id}"),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Box(
                  modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                ) {
                  PhotoThumbnail(
                    photoId = candidate.id,
                    filePath = candidate.filePath,
                    updatedAt = candidate.updatedAt,
                    thumbnailSize = 56.dp,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                  )
                  if (marks.isNotEmpty()) {
                    AnnotationOverlayCanvas(
                      marks = marks,
                      imageAspectRatio = aspect,
                      cropToFill = true,
                      compact = true,
                      modifier = Modifier.fillMaxSize(),
                    )
                  }
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = if (candidate.category == TradePhotoCategory.CUSTOM && candidate.customLabel.isNotBlank()) {
                      candidate.customLabel
                    } else {
                      stringResource(candidate.category.labelRes)
                    },
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = formatTradePhotoTimePkt(candidate.takenTimeMillis),
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
      ) {
        Text(text = stringResource(R.string.action_cancel))
      }
    },
  )
}

@Composable
internal fun BeforeAfterComparisonDialog(
  initialLeft: TradePhoto,
  initialRight: TradePhoto,
  onChangeComparison: () -> Unit,
  onDismiss: () -> Unit,
) {
  var swapped by rememberSaveable(initialLeft.id, initialRight.id) { mutableStateOf(false) }
  val leftPhoto = if (swapped) initialRight else initialLeft
  val rightPhoto = if (swapped) initialLeft else initialRight

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier.fillMaxSize(),
      color = Color.Black,
    ) {
      Column(modifier = Modifier.fillMaxSize()) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .background(Color.Black.copy(alpha = 0.7f))
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = stringResource(R.string.trade_photo_before_after_title),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = Color.White,
            modifier = Modifier.weight(1f),
          )
          TextButton(
            onClick = { swapped = !swapped },
            modifier = Modifier
              .defaultMinSize(minHeight = 48.dp)
              .testTag("before_after_swap_button"),
          ) {
            Icon(
              imageVector = Icons.Outlined.SwapHoriz,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(text = stringResource(R.string.trade_photo_before_after_swap), color = Color.White)
          }
          TextButton(
            onClick = onChangeComparison,
            modifier = Modifier
              .defaultMinSize(minHeight = 48.dp)
              .testTag("before_after_change_button"),
          ) {
            Icon(
              imageVector = Icons.Outlined.Compare,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(text = stringResource(R.string.trade_photo_before_after_change), color = Color.White)
          }
          IconButton(
            onClick = onDismiss,
            modifier = Modifier
              .size(48.dp)
              .testTag("before_after_close_button"),
          ) {
            Icon(
              imageVector = Icons.Outlined.Close,
              contentDescription = stringResource(R.string.photos_close_preview_cd),
              tint = Color.White,
            )
          }
        }

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
            .navigationBarsPadding()
            .padding(6.dp),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          ComparisonPane(photo = leftPhoto, modifier = Modifier.weight(1f).fillMaxHeight())
          ComparisonPane(photo = rightPhoto, modifier = Modifier.weight(1f).fillMaxHeight())
        }
      }
    }
  }
}

@Composable
private fun ComparisonPane(
  photo: TradePhoto,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val marks = remember(photo.annotations) {
    com.example.model.AnnotationCodec.decode(photo.annotations)
  }
  val aspect = rememberImageAspectRatio(photo.filePath, photo.updatedAt)
  val request = remember(photo.filePath, photo.updatedAt, context) {
    ImageRequest.Builder(context)
      .data(File(photo.filePath))
      .memoryCacheKey("trade_photo_cmp|${photo.id}|${photo.updatedAt}")
      .build()
  }

  Column(
    modifier = modifier
      .clip(RoundedCornerShape(8.dp))
      .background(Color(0xFF121212)),
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f),
    ) {
      AsyncImage(
        model = request,
        contentDescription = stringResource(R.string.trade_photo_viewer_image_cd),
        contentScale = ContentScale.Fit,
        modifier = Modifier.fillMaxSize(),
      )
      if (marks.isNotEmpty()) {
        AnnotationOverlayCanvas(
          marks = marks,
          imageAspectRatio = aspect,
          cropToFill = false,
          compact = false,
          modifier = Modifier.fillMaxSize(),
        )
      }
    }
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .background(Color.Black.copy(alpha = 0.72f))
        .padding(horizontal = 8.dp, vertical = 6.dp),
    ) {
      Text(
        text = if (photo.category == TradePhotoCategory.CUSTOM && photo.customLabel.isNotBlank()) {
          photo.customLabel
        } else {
          stringResource(photo.category.labelRes)
        },
        style = MaterialTheme.typography.labelMedium,
        color = Color.White,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = formatTradePhotoTimePkt(photo.takenTimeMillis),
        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
        color = Color.White.copy(alpha = 0.75f),
      )
    }
  }
}

@Composable
internal fun AnnotatedThumbnailBadge(
  modifier: Modifier = Modifier,
) {
  Surface(
    color = Color(0xFF111827).copy(alpha = 0.85f),
    shape = RoundedCornerShape(4.dp),
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Icon(
        imageVector = Icons.Outlined.Edit,
        contentDescription = null,
        tint = Color(0xFFFACC15),
        modifier = Modifier.size(10.dp),
      )
      Text(
        text = stringResource(R.string.trade_photo_annotated_badge),
        style = MaterialTheme.typography.labelSmall,
        color = Color.White,
        maxLines = 1,
        softWrap = false,
      )
    }
  }
}
