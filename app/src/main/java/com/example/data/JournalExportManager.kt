package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.media.ExifInterface
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import com.example.R
import com.example.model.ExportFormat
import com.example.model.JournalEntry
import com.example.model.JournalPhoto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.coroutines.coroutineContext
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

sealed interface ExportWriteResult {
  data class Success(val exportedCount: Int) : ExportWriteResult
  data object Failed : ExportWriteResult
}

class JournalExportManager(private val context: Context) {
  private val appContext = context.applicationContext

  fun suggestedFileName(
    format: ExportFormat,
    nowMillis: Long = System.currentTimeMillis(),
  ): String {
    val dateStamp = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMillis))
    return "Journal-$dateStamp.${format.extension}"
  }

  suspend fun exportToUri(
    targetUri: Uri,
    entries: List<JournalEntry>,
    photosByEntry: Map<String, List<JournalPhoto>>,
    format: ExportFormat,
    includePhotos: Boolean,
    onProgress: (processed: Int, total: Int) -> Unit,
  ): ExportWriteResult = withContext(Dispatchers.IO) {
    if (entries.isEmpty()) return@withContext ExportWriteResult.Failed

    return@withContext try {
      when (format) {
        ExportFormat.PLAIN_TEXT -> writePlainText(
          targetUri = targetUri,
          entries = entries,
          onProgress = onProgress,
        )
        ExportFormat.PDF -> writePdf(
          targetUri = targetUri,
          entries = entries,
          photosByEntry = photosByEntry,
          includePhotos = includePhotos,
          onProgress = onProgress,
        )
      }
      ExportWriteResult.Success(entries.size)
    } catch (e: kotlinx.coroutines.CancellationException) {
      throw e
    } catch (_: Exception) {
      ExportWriteResult.Failed
    }
  }

  private suspend fun writePlainText(
    targetUri: Uri,
    entries: List<JournalEntry>,
    onProgress: (processed: Int, total: Int) -> Unit,
  ) {
    val dateFormatter = SimpleDateFormat("EEE, MMM d, yyyy", Locale.getDefault())
    val untitled = appContext.getString(R.string.entry_untitled)
    val total = entries.size

    val outputStream = appContext.contentResolver.openOutputStream(targetUri)
      ?: throw IllegalStateException("Could not open destination output stream")

    outputStream.bufferedWriter(Charsets.UTF_8).use { writer ->
      entries.forEachIndexed { index, entry ->
        coroutineContext.ensureActive()
        val dateText = dateFormatter.format(Date(entry.dateMillis))
        val moodText = appContext.getString(entry.mood.labelRes)
        val titleText = entry.title.ifBlank { untitled }

        writer.append(dateText)
        writer.append(" | ")
        writer.append(moodText)
        writer.append('\n')
        writer.append(titleText)
        writer.append('\n')

        if (entry.body.isNotBlank()) {
          writer.append('\n')
          writer.append(entry.body.trimEnd())
          writer.append('\n')
        }

        if (index < entries.lastIndex) {
          writer.append('\n')
          writer.append("----------------------------------------")
          writer.append("\n\n")
        }

        onProgress(index + 1, total)
      }
      writer.flush()
    }
  }

  private suspend fun writePdf(
    targetUri: Uri,
    entries: List<JournalEntry>,
    photosByEntry: Map<String, List<JournalPhoto>>,
    includePhotos: Boolean,
    onProgress: (processed: Int, total: Int) -> Unit,
  ) {
    val pdfDocument = PdfDocument()
    try {
      val dateFormatter = SimpleDateFormat("EEE, MMM d, yyyy", Locale.getDefault())
      val headerDateFormatter = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
      val untitled = appContext.getString(R.string.entry_untitled)

      val docTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#181C20")
        textSize = 18f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      }
      val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#5B6470")
        textSize = 10.5f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
      }
      val entryTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#181C20")
        textSize = 14.5f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      }
      val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#23272F")
        textSize = 11.5f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
      }
      val pageNumberPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#6C7582")
        textSize = 9.5f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
      }
      val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#D8DDE4")
        strokeWidth = 0.8f
      }
      val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

      var pageNumber = 0
      var currentPage: PdfDocument.Page? = null
      var canvas: Canvas? = null
      var cursorY = MARGIN_TOP

      fun finishCurrentPage() {
        val page = currentPage ?: return
        val pageCanvas = page.canvas
        val pageLabel = appContext.getString(R.string.export_pdf_page_number, pageNumber)
        val footerLayout = buildStaticLayout(
          text = pageLabel,
          paint = pageNumberPaint,
          width = CONTENT_WIDTH,
          alignment = Layout.Alignment.ALIGN_CENTER,
          spacingMult = 1.0f,
        )
        pageCanvas.save()
        pageCanvas.translate(MARGIN_HORIZONTAL, PAGE_HEIGHT - MARGIN_BOTTOM - 16f)
        footerLayout.draw(pageCanvas)
        pageCanvas.restore()
        pdfDocument.finishPage(page)
        currentPage = null
        canvas = null
      }

      fun startNewPage() {
        finishCurrentPage()
        pageNumber += 1
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
        val newPage = pdfDocument.startPage(pageInfo)
        currentPage = newPage
        canvas = newPage.canvas
        cursorY = MARGIN_TOP
      }

      fun drawPaginatedLayout(layout: StaticLayout) {
        var lineIndex = 0
        while (lineIndex < layout.lineCount) {
          val firstLineOnPage = lineIndex
          val firstTop = layout.getLineTop(firstLineOnPage).toFloat()
          val firstLineHeight = layout.getLineBottom(firstLineOnPage).toFloat() - firstTop
          if (cursorY + firstLineHeight > MAX_CONTENT_Y && cursorY > MARGIN_TOP) {
            startNewPage()
          }
          val availableHeight = MAX_CONTENT_Y - cursorY
          var lastLineOnPage = firstLineOnPage
          while (lastLineOnPage + 1 < layout.lineCount) {
            val nextBottom = layout.getLineBottom(lastLineOnPage + 1).toFloat()
            if (nextBottom - firstTop <= availableHeight) {
              lastLineOnPage += 1
            } else {
              break
            }
          }
          val chunkBottom = layout.getLineBottom(lastLineOnPage).toFloat()
          val chunkHeight = chunkBottom - firstTop
          val activeCanvas = canvas ?: return
          activeCanvas.save()
          activeCanvas.translate(MARGIN_HORIZONTAL, cursorY - firstTop)
          activeCanvas.clipRect(0f, firstTop, CONTENT_WIDTH.toFloat(), chunkBottom)
          layout.draw(activeCanvas)
          activeCanvas.restore()
          cursorY += chunkHeight
          lineIndex = lastLineOnPage + 1
          if (lineIndex < layout.lineCount) {
            startNewPage()
          }
        }
      }

      startNewPage()

      val docHeader = buildStaticLayout(
        text = appContext.getString(R.string.export_pdf_document_title),
        paint = docTitlePaint,
        width = CONTENT_WIDTH,
      )
      drawPaginatedLayout(docHeader)
      cursorY += 4f

      val subtitleText = appContext.resources.getQuantityString(
        R.plurals.export_pdf_document_subtitle,
        entries.size,
        headerDateFormatter.format(Date()),
        entries.size,
      )
      val docSubtitle = buildStaticLayout(
        text = subtitleText,
        paint = metaPaint,
        width = CONTENT_WIDTH,
      )
      drawPaginatedLayout(docSubtitle)
      cursorY += 12f
      canvas?.drawLine(
        MARGIN_HORIZONTAL,
        cursorY,
        MARGIN_HORIZONTAL + CONTENT_WIDTH,
        cursorY,
        dividerPaint,
      )
      cursorY += 18f

      val total = entries.size
      entries.forEachIndexed { index, entry ->
        coroutineContext.ensureActive()

        if (cursorY > MAX_CONTENT_Y - ENTRY_ORPHAN_THRESHOLD && cursorY > MARGIN_TOP) {
          startNewPage()
        }

        if (index > 0 && cursorY > MARGIN_TOP + 4f) {
          canvas?.drawLine(
            MARGIN_HORIZONTAL,
            cursorY,
            MARGIN_HORIZONTAL + CONTENT_WIDTH,
            cursorY,
            dividerPaint,
          )
          cursorY += 14f
        }

        val dateText = dateFormatter.format(Date(entry.dateMillis))
        val moodText = appContext.getString(entry.mood.labelRes)
        val metaLayout = buildStaticLayout(
          text = "$dateText  •  $moodText",
          paint = metaPaint,
          width = CONTENT_WIDTH,
        )
        drawPaginatedLayout(metaLayout)
        cursorY += 4f

        val titleText = entry.title.ifBlank { untitled }
        val titleLayout = buildStaticLayout(
          text = titleText,
          paint = entryTitlePaint,
          width = CONTENT_WIDTH,
        )
        drawPaginatedLayout(titleLayout)
        cursorY += 6f

        if (entry.body.isNotBlank()) {
          val paragraphs = entry.body.trimEnd().split('\n')
          for (paragraph in paragraphs) {
            if (paragraph.isBlank()) {
              cursorY += 6f
            } else {
              val bodyLayout = buildStaticLayout(
                text = paragraph,
                paint = bodyPaint,
                width = CONTENT_WIDTH,
                spacingMult = 1.32f,
              )
              drawPaginatedLayout(bodyLayout)
              cursorY += 3f
            }
          }
          cursorY += 7f
        } else {
          cursorY += 4f
        }

        if (includePhotos) {
          val entryPhotos = photosByEntry[entry.id].orEmpty()
          for (photo in entryPhotos) {
            coroutineContext.ensureActive()
            val bitmap = decodeShrunkOrientedBitmap(photo.filePath, MAX_PHOTO_DECODE_DIM)
            if (bitmap != null) {
              try {
                val scale = min(
                  CONTENT_WIDTH.toFloat() / bitmap.width.toFloat(),
                  MAX_PHOTO_DRAW_HEIGHT / bitmap.height.toFloat(),
                ).coerceAtMost(1.5f)
                val drawWidth = max(1f, bitmap.width * scale)
                val drawHeight = max(1f, bitmap.height * scale)

                if (cursorY + drawHeight > MAX_CONTENT_Y && cursorY > MARGIN_TOP) {
                  startNewPage()
                }
                val destRect = RectF(
                  MARGIN_HORIZONTAL,
                  cursorY,
                  MARGIN_HORIZONTAL + drawWidth,
                  cursorY + drawHeight,
                )
                canvas?.drawBitmap(bitmap, null, destRect, bitmapPaint)
                cursorY += drawHeight + 10f
              } finally {
                bitmap.recycle()
              }
            }
          }
        }

        cursorY += 12f
        onProgress(index + 1, total)
      }

      finishCurrentPage()

      coroutineContext.ensureActive()
      val outputStream = appContext.contentResolver.openOutputStream(targetUri)
        ?: throw IllegalStateException("Could not open destination output stream")
      outputStream.use { out ->
        pdfDocument.writeTo(out)
        out.flush()
      }
    } finally {
      pdfDocument.close()
    }
  }

  private fun buildStaticLayout(
    text: CharSequence,
    paint: TextPaint,
    width: Int,
    alignment: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL,
    spacingMult: Float = 1.22f,
  ): StaticLayout {
    return StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(1))
      .setAlignment(alignment)
      .setTextDirection(TextDirectionHeuristics.FIRSTSTRONG_LTR)
      .setLineSpacing(0f, spacingMult)
      .setIncludePad(true)
      .build()
  }

  private fun decodeShrunkOrientedBitmap(filePath: String, maxDim: Int): Bitmap? {
    return runCatching {
      val file = File(filePath)
      if (!file.exists() || file.length() <= 0L) return@runCatching null

      val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      BitmapFactory.decodeFile(filePath, bounds)
      if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

      val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
      val decodeOpts = BitmapFactory.Options().apply {
        inSampleSize = sampleSize
        inPreferredConfig = Bitmap.Config.RGB_565
      }
      val sampled = BitmapFactory.decodeFile(filePath, decodeOpts) ?: return@runCatching null

      val orientation = runCatching {
        ExifInterface(filePath).getAttributeInt(
          ExifInterface.TAG_ORIENTATION,
          ExifInterface.ORIENTATION_NORMAL,
        )
      }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

      val oriented = applyExifOrientation(sampled, orientation)
      if (oriented !== sampled) {
        sampled.recycle()
      }

      val scaled = scaleDownIfNeeded(oriented, maxDim)
      if (scaled !== oriented) {
        oriented.recycle()
      }
      scaled
    }.getOrNull()
  }

  private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
    var inSampleSize = 1
    var currentMax = max(width, height)
    while (currentMax / 2 >= maxDim) {
      inSampleSize *= 2
      currentMax /= 2
    }
    return inSampleSize
  }

  private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
    val matrix = Matrix()
    when (orientation) {
      ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
      ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
      ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
      ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
      ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
      ExifInterface.ORIENTATION_TRANSPOSE -> {
        matrix.postRotate(90f)
        matrix.postScale(-1f, 1f)
      }
      ExifInterface.ORIENTATION_TRANSVERSE -> {
        matrix.postRotate(270f)
        matrix.postScale(-1f, 1f)
      }
      else -> return bitmap
    }
    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
  }

  private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
    val largest = max(bitmap.width, bitmap.height)
    if (largest <= maxDim) return bitmap
    val ratio = maxDim.toFloat() / largest.toFloat()
    val targetWidth = max(1, (bitmap.width * ratio).roundToInt())
    val targetHeight = max(1, (bitmap.height * ratio).roundToInt())
    return Bitmap.createScaledBitmap(bitmap, targetWidth, targetHeight, true)
  }

  private companion object {
    const val PAGE_WIDTH = 595
    const val PAGE_HEIGHT = 842
    const val MARGIN_HORIZONTAL = 48f
    const val MARGIN_TOP = 48f
    const val MARGIN_BOTTOM = 24f
    const val FOOTER_RESERVED = 28f
    const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN_HORIZONTAL.toInt() * 2)
    val MAX_CONTENT_Y = PAGE_HEIGHT - MARGIN_BOTTOM - FOOTER_RESERVED
    const val ENTRY_ORPHAN_THRESHOLD = 88f
    const val MAX_PHOTO_DECODE_DIM = 900
    const val MAX_PHOTO_DRAW_HEIGHT = 220f
  }
}
