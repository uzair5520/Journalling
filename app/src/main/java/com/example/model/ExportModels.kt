package com.example.model

import androidx.annotation.StringRes
import com.example.R

enum class ExportRangeOption(
  @StringRes val labelRes: Int,
) {
  ALL(R.string.export_range_all),
  THIS_MONTH(R.string.export_range_this_month),
  THIS_YEAR(R.string.export_range_this_year),
  CUSTOM(R.string.export_range_custom),
}

enum class ExportFormat(
  @StringRes val labelRes: Int,
  val mimeType: String,
  val extension: String,
) {
  PDF(R.string.export_format_pdf, "application/pdf", "pdf"),
  PLAIN_TEXT(R.string.export_format_text, "text/plain", "txt"),
}
