package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import android.graphics.RectF
import android.graphics.Typeface
import android.util.LruCache
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import com.example.model.AnnotationCodec
import com.example.model.AnnotationMark
import com.example.model.AnnotationType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Pixel bounds of the displayed image inside its container after Fit or Crop scaling.
 */
internal data class ImageDisplayRect(
  val left: Float,
  val top: Float,
  val width: Float,
  val height: Float,
) {
  val right: Float get() = left + width
  val bottom: Float get() = top + height

  fun normToPx(nx: Float, ny: Float): Offset = Offset(
    x = left + nx * width,
    y = top + ny * height,
  )

  fun pxToNorm(px: Float, py: Float): Offset = Offset(
    x = if (width > 0f) ((px - left) / width).coerceIn(0f, 1f) else 0f,
    y = if (height > 0f) ((py - top) / height).coerceIn(0f, 1f) else 0f,
  )

  fun contains(px: Float, py: Float): Boolean =
    px >= left && px <= right && py >= top && py <= bottom
}

internal fun computeImageDisplayRect(
  containerWidth: Float,
  containerHeight: Float,
  imageAspectRatio: Float,
  cropToFill: Boolean,
): ImageDisplayRect {
  if (containerWidth <= 0f || containerHeight <= 0f) {
    return ImageDisplayRect(0f, 0f, 0f, 0f)
  }
  val safeAspect = if (imageAspectRatio.isFinite() && imageAspectRatio > 0.05f) {
    imageAspectRatio
  } else {
    containerWidth / containerHeight
  }
  val containerAspect = containerWidth / containerHeight
  val useWidth = if (cropToFill) {
    containerAspect > safeAspect
  } else {
    containerAspect < safeAspect
  }
  val drawW = if (useWidth) containerWidth else containerHeight * safeAspect
  val drawH = if (useWidth) containerWidth / safeAspect else containerHeight
  return ImageDisplayRect(
    left = (containerWidth - drawW) / 2f,
    top = (containerHeight - drawH) / 2f,
    width = drawW,
    height = drawH,
  )
}

private val imageAspectCache = LruCache<String, Float>(96)

@Composable
internal fun rememberImageAspectRatio(filePath: String, updatedAt: Long): Float {
  val cacheKey = "$filePath|$updatedAt"
  var aspect by remember(cacheKey) {
    mutableFloatStateOf(imageAspectCache.get(cacheKey) ?: 0f)
  }
  LaunchedEffect(cacheKey) {
    if (aspect <= 0f) {
      val decoded = withContext(Dispatchers.IO) {
        readImageAspectRatio(filePath)
      }
      if (decoded > 0f) {
        imageAspectCache.put(cacheKey, decoded)
        aspect = decoded
      }
    }
  }
  return aspect
}

private fun readImageAspectRatio(filePath: String): Float {
  val file = File(filePath)
  if (!file.exists()) return 0f
  val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
  BitmapFactory.decodeFile(file.absolutePath, opts)
  return if (opts.outWidth > 0 && opts.outHeight > 0) {
    opts.outWidth.toFloat() / opts.outHeight.toFloat()
  } else {
    0f
  }
}

private class CachedDrawMark(
  val mark: AnnotationMark,
  val color: Color,
  val start: Offset,
  val end: Offset,
  val path: Path?,
  val arrowHead: Path?,
  val tagText: String?,
)

/**
 * Draws normalized 0..1 screenshot annotations on top of an image using Compose Canvas +
 * drawWithCache so overlay geometry and paths are cached across frames.
 */
@Composable
internal fun AnnotationOverlayCanvas(
  marks: List<AnnotationMark>,
  imageAspectRatio: Float,
  modifier: Modifier = Modifier,
  cropToFill: Boolean = false,
  compact: Boolean = false,
  previewMark: AnnotationMark? = null,
) {
  val hasAny = marks.isNotEmpty() || previewMark != null
  if (!hasAny) return

  Spacer(
    modifier = modifier.drawWithCache {
      val allMarks = if (previewMark != null) marks + previewMark else marks
      val rect = computeImageDisplayRect(
        containerWidth = size.width,
        containerHeight = size.height,
        imageAspectRatio = imageAspectRatio,
        cropToFill = cropToFill,
      )
      val baseDim = min(rect.width, rect.height).coerceAtLeast(1f)
      val strokeWidthPx = if (compact) {
        (baseDim * 0.022f).coerceIn(1.5f, 3.5f)
      } else {
        (baseDim * 0.0055f).coerceIn(2.5f, 6f)
      }
      val arrowHeadLen = strokeWidthPx * 4.2f
      val markerRadius = if (compact) strokeWidthPx * 2.2f else (baseDim * 0.015f).coerceIn(7f, 16f)

      val textPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.BLACK
        textSize = (baseDim * 0.028f).coerceIn(18f, 34f)
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      }
      val bgPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        style = AndroidPaint.Style.FILL
      }
      val textStrokePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        textSize = (baseDim * 0.032f).coerceIn(20f, 38f)
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      }

      val cachedMarks = allMarks.map { mark ->
        val start = rect.normToPx(mark.x1, mark.y1)
        val end = rect.normToPx(mark.x2, mark.y2)
        val path = if (mark.type == AnnotationType.FREEHAND && mark.points.size >= 2) {
          Path().apply {
            val first = rect.normToPx(mark.points[0].x, mark.points[0].y)
            moveTo(first.x, first.y)
            for (i in 1 until mark.points.size) {
              val pt = rect.normToPx(mark.points[i].x, mark.points[i].y)
              lineTo(pt.x, pt.y)
            }
          }
        } else {
          null
        }
        val arrowHead = if (mark.type == AnnotationType.ARROW) {
          buildArrowHeadComposePath(start, end, arrowHeadLen)
        } else {
          null
        }
        val tagText = if (!compact && mark.type != AnnotationType.TEXT) mark.displayTag() else null
        CachedDrawMark(
          mark = mark,
          color = Color(mark.color.argb),
          start = start,
          end = end,
          path = path,
          arrowHead = arrowHead,
          tagText = tagText,
        )
      }

      val strokeStyle = Stroke(
        width = strokeWidthPx,
        cap = StrokeCap.Round,
        join = StrokeJoin.Round,
      )

      onDrawBehind {
        if (rect.width <= 0f || rect.height <= 0f) return@onDrawBehind
        for (item in cachedMarks) {
          drawCachedMark(
            item = item,
            rect = rect,
            strokeWidthPx = strokeWidthPx,
            strokeStyle = strokeStyle,
            markerRadius = markerRadius,
            compact = compact,
            textPaint = textPaint,
            textStrokePaint = textStrokePaint,
            bgPaint = bgPaint,
          )
        }
      }
    },
  )
}

private fun DrawScope.drawCachedMark(
  item: CachedDrawMark,
  rect: ImageDisplayRect,
  strokeWidthPx: Float,
  strokeStyle: Stroke,
  markerRadius: Float,
  compact: Boolean,
  textPaint: AndroidPaint,
  textStrokePaint: AndroidPaint,
  bgPaint: AndroidPaint,
) {
  val mark = item.mark
  when (mark.type) {
    AnnotationType.HORIZONTAL_LINE -> {
      drawLine(
        color = item.color,
        start = Offset(rect.left, item.start.y),
        end = Offset(rect.right, item.start.y),
        strokeWidth = strokeWidthPx,
        cap = StrokeCap.Round,
      )
      if (!compact && item.tagText != null) {
        drawLabelPill(
          text = item.tagText,
          x = rect.left + 12f,
          y = (item.start.y - 8f).coerceAtLeast(rect.top + textPaint.textSize + 8f),
          pillColor = mark.color.argb,
          textPaint = textPaint,
          bgPaint = bgPaint,
          bounds = rect,
        )
      }
    }
    AnnotationType.VERTICAL_LINE -> {
      drawLine(
        color = item.color,
        start = Offset(item.start.x, rect.top),
        end = Offset(item.start.x, rect.bottom),
        strokeWidth = strokeWidthPx,
        cap = StrokeCap.Round,
      )
      if (!compact && item.tagText != null) {
        drawLabelPill(
          text = item.tagText,
          x = item.start.x + 8f,
          y = rect.top + textPaint.textSize + 14f,
          pillColor = mark.color.argb,
          textPaint = textPaint,
          bgPaint = bgPaint,
          bounds = rect,
        )
      }
    }
    AnnotationType.TRENDLINE -> {
      drawLine(
        color = item.color,
        start = item.start,
        end = item.end,
        strokeWidth = strokeWidthPx,
        cap = StrokeCap.Round,
      )
      if (!compact && item.tagText != null) {
        drawLabelPill(
          text = item.tagText,
          x = min(item.start.x, item.end.x),
          y = min(item.start.y, item.end.y) - 8f,
          pillColor = mark.color.argb,
          textPaint = textPaint,
          bgPaint = bgPaint,
          bounds = rect,
        )
      }
    }
    AnnotationType.RECTANGLE -> {
      val left = min(item.start.x, item.end.x)
      val top = min(item.start.y, item.end.y)
      val w = max(1f, kotlin.math.abs(item.end.x - item.start.x))
      val h = max(1f, kotlin.math.abs(item.end.y - item.start.y))
      drawRect(
        color = item.color.copy(alpha = 0.14f),
        topLeft = Offset(left, top),
        size = Size(w, h),
      )
      drawRect(
        color = item.color,
        topLeft = Offset(left, top),
        size = Size(w, h),
        style = strokeStyle,
      )
      if (!compact && item.tagText != null) {
        drawLabelPill(
          text = item.tagText,
          x = left,
          y = top - 8f,
          pillColor = mark.color.argb,
          textPaint = textPaint,
          bgPaint = bgPaint,
          bounds = rect,
        )
      }
    }
    AnnotationType.ARROW -> {
      drawLine(
        color = item.color,
        start = item.start,
        end = item.end,
        strokeWidth = strokeWidthPx,
        cap = StrokeCap.Round,
      )
      item.arrowHead?.let { head ->
        drawPath(path = head, color = item.color)
      }
      if (!compact && item.tagText != null) {
        drawLabelPill(
          text = item.tagText,
          x = item.start.x,
          y = item.start.y - 8f,
          pillColor = mark.color.argb,
          textPaint = textPaint,
          bgPaint = bgPaint,
          bounds = rect,
        )
      }
    }
    AnnotationType.FREEHAND -> {
      val path = item.path
      if (path != null) {
        drawPath(path = path, color = item.color, style = strokeStyle)
      } else {
        drawCircle(color = item.color, radius = strokeWidthPx * 0.8f, center = item.start)
      }
    }
    AnnotationType.MARKER -> {
      drawCircle(color = item.color.copy(alpha = 0.30f), radius = markerRadius * 1.45f, center = item.start)
      drawCircle(color = item.color, radius = markerRadius, center = item.start)
      drawCircle(color = Color.Black.copy(alpha = 0.55f), radius = markerRadius, center = item.start, style = Stroke(strokeWidthPx * 0.6f))
      if (!compact && item.tagText != null) {
        drawLabelPill(
          text = item.tagText,
          x = item.start.x + markerRadius + 6f,
          y = item.start.y + textPaint.textSize * 0.35f,
          pillColor = mark.color.argb,
          textPaint = textPaint,
          bgPaint = bgPaint,
          bounds = rect,
        )
      }
    }
    AnnotationType.TEXT -> {
      val noteText = mark.text ?: mark.displayTag()
      if (!compact && !noteText.isNullOrBlank()) {
        drawLabelPill(
          text = noteText,
          x = item.start.x,
          y = item.start.y,
          pillColor = mark.color.argb,
          textPaint = textStrokePaint.apply { color = android.graphics.Color.BLACK },
          bgPaint = bgPaint,
          bounds = rect,
        )
      } else if (compact) {
        drawCircle(color = item.color, radius = markerRadius * 0.9f, center = item.start)
      }
    }
  }
}

private fun DrawScope.drawLabelPill(
  text: String,
  x: Float,
  y: Float,
  pillColor: Int,
  textPaint: AndroidPaint,
  bgPaint: AndroidPaint,
  bounds: ImageDisplayRect,
) {
  drawIntoCanvas { canvas ->
    val nc = canvas.nativeCanvas
    val padX = 10f
    val padY = 5f
    val textW = textPaint.measureText(text)
    val fm = textPaint.fontMetrics
    val pillW = textW + padX * 2f
    val pillH = (fm.descent - fm.ascent) + padY * 2f
    val left = x.coerceIn(bounds.left + 4f, (bounds.right - pillW - 4f).coerceAtLeast(bounds.left + 4f))
    val baseline = y.coerceIn(bounds.top + pillH + 2f, (bounds.bottom - 6f).coerceAtLeast(bounds.top + pillH + 2f))
    val top = baseline + fm.ascent - padY
    val bottom = baseline + fm.descent + padY
    bgPaint.color = android.graphics.Color.argb(
      230,
      android.graphics.Color.red(pillColor),
      android.graphics.Color.green(pillColor),
      android.graphics.Color.blue(pillColor),
    )
    nc.drawRoundRect(RectF(left, top, left + pillW, bottom), 8f, 8f, bgPaint)
    nc.drawText(text, left + padX, baseline, textPaint)
  }
}

private fun buildArrowHeadComposePath(start: Offset, end: Offset, headLen: Float): Path {
  val angle = atan2((end.y - start.y).toDouble(), (end.x - start.x).toDouble())
  val spread = Math.toRadians(28.0)
  val x1 = end.x - (headLen * cos(angle - spread)).toFloat()
  val y1 = end.y - (headLen * sin(angle - spread)).toFloat()
  val x2 = end.x - (headLen * cos(angle + spread)).toFloat()
  val y2 = end.y - (headLen * sin(angle + spread)).toFloat()
  return Path().apply {
    moveTo(end.x, end.y)
    lineTo(x1, y1)
    lineTo(x2, y2)
    close()
  }
}

/**
 * Renders the original image file plus its non-destructive annotation marks into a NEW [Bitmap].
 * The original image file on disk is never modified. Designed for future PDF export; not wired yet.
 */
object ScreenshotAnnotationBitmapRenderer {
  fun renderAnnotatedBitmap(
    filePath: String,
    annotationsJson: String?,
  ): Bitmap? = renderAnnotatedBitmap(
    filePath = filePath,
    marks = AnnotationCodec.decode(annotationsJson),
  )

  fun renderAnnotatedBitmap(
    filePath: String,
    marks: List<AnnotationMark>,
  ): Bitmap? {
    val file = File(filePath)
    if (!file.exists()) return null
    val source = BitmapFactory.decodeFile(file.absolutePath) ?: return null
    val output = source.copy(Bitmap.Config.ARGB_8888, true) ?: run {
      source.recycle()
      return null
    }
    if (output !== source) {
      source.recycle()
    }
    if (marks.isEmpty()) return output

    val canvas = AndroidCanvas(output)
    val w = output.width.toFloat()
    val h = output.height.toFloat()
    val baseDim = min(w, h).coerceAtLeast(1f)
    val strokeWidthPx = (baseDim * 0.0055f).coerceIn(3f, 10f)
    val headLen = strokeWidthPx * 4.2f
    val markerRadius = (baseDim * 0.015f).coerceIn(8f, 24f)

    val linePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
      style = AndroidPaint.Style.STROKE
      strokeWidth = strokeWidthPx
      strokeCap = AndroidPaint.Cap.ROUND
      strokeJoin = AndroidPaint.Join.ROUND
    }
    val fillPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
      style = AndroidPaint.Style.FILL
    }
    val textPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
      color = android.graphics.Color.BLACK
      textSize = (baseDim * 0.028f).coerceIn(18f, 44f)
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    for (raw in marks) {
      val mark = raw.normalized()
      val sx = mark.x1 * w
      val sy = mark.y1 * h
      val ex = mark.x2 * w
      val ey = mark.y2 * h
      linePaint.color = mark.color.argb
      fillPaint.color = mark.color.argb

      when (mark.type) {
        AnnotationType.HORIZONTAL_LINE -> {
          canvas.drawLine(0f, sy, w, sy, linePaint)
          mark.displayTag()?.let { tag ->
            drawAndroidLabelPill(canvas, tag, 12f, sy - 8f, mark.color.argb, w, h, textPaint, fillPaint)
          }
        }
        AnnotationType.VERTICAL_LINE -> {
          canvas.drawLine(sx, 0f, sx, h, linePaint)
          mark.displayTag()?.let { tag ->
            drawAndroidLabelPill(canvas, tag, sx + 8f, textPaint.textSize + 14f, mark.color.argb, w, h, textPaint, fillPaint)
          }
        }
        AnnotationType.TRENDLINE -> {
          canvas.drawLine(sx, sy, ex, ey, linePaint)
          mark.displayTag()?.let { tag ->
            drawAndroidLabelPill(canvas, tag, min(sx, ex), min(sy, ey) - 8f, mark.color.argb, w, h, textPaint, fillPaint)
          }
        }
        AnnotationType.RECTANGLE -> {
          val left = min(sx, ex)
          val top = min(sy, ey)
          val right = max(sx, ex)
          val bottom = max(sy, ey)
          fillPaint.color = android.graphics.Color.argb(
            36,
            android.graphics.Color.red(mark.color.argb),
            android.graphics.Color.green(mark.color.argb),
            android.graphics.Color.blue(mark.color.argb),
          )
          canvas.drawRect(left, top, right, bottom, fillPaint)
          canvas.drawRect(left, top, right, bottom, linePaint)
          mark.displayTag()?.let { tag ->
            drawAndroidLabelPill(canvas, tag, left, top - 8f, mark.color.argb, w, h, textPaint, fillPaint)
          }
        }
        AnnotationType.ARROW -> {
          canvas.drawLine(sx, sy, ex, ey, linePaint)
          val angle = atan2((ey - sy).toDouble(), (ex - sx).toDouble())
          val spread = Math.toRadians(28.0)
          val head = AndroidPath().apply {
            moveTo(ex, ey)
            lineTo(ex - (headLen * cos(angle - spread)).toFloat(), ey - (headLen * sin(angle - spread)).toFloat())
            lineTo(ex - (headLen * cos(angle + spread)).toFloat(), ey - (headLen * sin(angle + spread)).toFloat())
            close()
          }
          canvas.drawPath(head, fillPaint)
          mark.displayTag()?.let { tag ->
            drawAndroidLabelPill(canvas, tag, sx, sy - 8f, mark.color.argb, w, h, textPaint, fillPaint)
          }
        }
        AnnotationType.FREEHAND -> {
          if (mark.points.size >= 2) {
            val path = AndroidPath().apply {
              moveTo(mark.points[0].x * w, mark.points[0].y * h)
              for (i in 1 until mark.points.size) {
                lineTo(mark.points[i].x * w, mark.points[i].y * h)
              }
            }
            canvas.drawPath(path, linePaint)
          } else {
            canvas.drawCircle(sx, sy, strokeWidthPx * 0.8f, fillPaint)
          }
        }
        AnnotationType.MARKER -> {
          fillPaint.color = android.graphics.Color.argb(
            76,
            android.graphics.Color.red(mark.color.argb),
            android.graphics.Color.green(mark.color.argb),
            android.graphics.Color.blue(mark.color.argb),
          )
          canvas.drawCircle(sx, sy, markerRadius * 1.45f, fillPaint)
          fillPaint.color = mark.color.argb
          canvas.drawCircle(sx, sy, markerRadius, fillPaint)
          mark.displayTag()?.let { tag ->
            drawAndroidLabelPill(canvas, tag, sx + markerRadius + 6f, sy + textPaint.textSize * 0.35f, mark.color.argb, w, h, textPaint, fillPaint)
          }
        }
        AnnotationType.TEXT -> {
          val noteText = mark.text ?: mark.displayTag()
          if (!noteText.isNullOrBlank()) {
            drawAndroidLabelPill(canvas, noteText, sx, sy, mark.color.argb, w, h, textPaint, fillPaint)
          }
        }
      }
    }
    return output
  }

  private fun drawAndroidLabelPill(
    canvas: AndroidCanvas,
    text: String,
    x: Float,
    y: Float,
    pillColor: Int,
    width: Float,
    height: Float,
    textPaint: AndroidPaint,
    fillPaint: AndroidPaint,
  ) {
    val padX = 12f
    val padY = 6f
    val textW = textPaint.measureText(text)
    val fm = textPaint.fontMetrics
    val pillW = textW + padX * 2f
    val pillH = (fm.descent - fm.ascent) + padY * 2f
    val left = x.coerceIn(4f, (width - pillW - 4f).coerceAtLeast(4f))
    val baseline = y.coerceIn(pillH + 4f, (height - 8f).coerceAtLeast(pillH + 4f))
    val top = baseline + fm.ascent - padY
    val bottom = baseline + fm.descent + padY
    fillPaint.color = android.graphics.Color.argb(
      230,
      android.graphics.Color.red(pillColor),
      android.graphics.Color.green(pillColor),
      android.graphics.Color.blue(pillColor),
    )
    canvas.drawRoundRect(RectF(left, top, left + pillW, bottom), 8f, 8f, fillPaint)
    canvas.drawText(text, left + padX, baseline, textPaint)
  }
}
