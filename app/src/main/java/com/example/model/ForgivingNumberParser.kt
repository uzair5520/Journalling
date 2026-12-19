package com.example.model

import java.math.BigDecimal

/**
 * Result of inspecting and sanitizing a raw numeric string.
 *
 * [sanitized] contains only normalized ASCII numeric characters (plus optional leading sign,
 * single decimal point, and optional trailing K/M/B suffix when allowed).
 * [hadRejectedChars] is true when at least one unrecognized character (e.g. random letters,
 * extra decimal points, invalid signs) was excluded. Ignored formatting such as whitespace,
 * currency symbols, USD/Rs/PKR tokens, thousands commas, and normalized Unicode digits/dashes
 * never sets [hadRejectedChars].
 */
data class NumberSanitizeResult(
  val sanitized: String,
  val hadRejectedChars: Boolean,
  val hadSuffix: Boolean,
)

/**
 * Shared forgiving numeric sanitizer and parser used across all numeric fields in the trade form
 * and order flow sections.
 */
object ForgivingNumberParser {
  private val THOUSAND = BigDecimal("1000")
  private val MILLION = BigDecimal("1000000")
  private val BILLION = BigDecimal("1000000000")
  private val CURRENCY_CODE_REGEX = Regex("(?i)(?<![A-Za-z])(?:USD|PKR|RS\\.?)(?![A-Za-z])")
  private val NUMBER_CORE_REGEX = Regex("^[+-]?(?:\\d+(?:\\.\\d+)?|\\.\\d+)$")

  sealed interface ParseResult {
    data object Empty : ParseResult
    data class Valid(val value: BigDecimal, val wasRoundedUnit: Boolean) : ParseResult
    data object Invalid : ParseResult
  }

  /**
   * Normalizes localized digits/dashes, strips ignored currency markers and whitespace,
   * interprets a single comma as decimal separator when no dot exists and it is followed
   * by 1–2 digits (otherwise drops commas as thousands separators), and optionally preserves
   * a trailing K/M/B multiplier suffix.
   */
  fun sanitize(
    raw: String?,
    allowNegative: Boolean = true,
    allowSuffixes: Boolean = false,
    allowApproxAndPercent: Boolean = false,
  ): NumberSanitizeResult {
    if (raw.isNullOrEmpty()) {
      return NumberSanitizeResult(sanitized = "", hadRejectedChars = false, hadSuffix = false)
    }

    // 1. Normalize localized digits (Urdu/Persian ۰-۹ and Arabic-Indic ٠-٩) and Unicode dashes.
    val normalizedChars = StringBuilder(raw.length)
    for (ch in raw) {
      val mapped = when (ch) {
        in '\u06F0'..'\u06F9' -> ('0'.code + (ch.code - '\u06F0'.code)).toChar()
        in '\u0660'..'\u0669' -> ('0'.code + (ch.code - '\u0660'.code)).toChar()
        '\u2212', '\u2013', '\u2014' -> '-'
        else -> ch
      }
      normalizedChars.append(mapped)
    }

    // 2. Strip currency codes (USD, PKR, Rs / Rs.) when not attached to other letters.
    val withoutCodes = CURRENCY_CODE_REGEX.replace(normalizedChars.toString(), "")

    // 3. Strip whitespace and Unicode currency symbols ($ € £ ¥ ₹ ₨ etc.).
    val stripped = StringBuilder(withoutCodes.length)
    for (ch in withoutCodes) {
      if (ch.isWhitespace() || ch.category == CharCategory.CURRENCY_SYMBOL) {
        continue
      }
      stripped.append(ch)
    }

    var working = stripped.toString()

    // 4. Optional approx/percent markers used by chart autofill parsing.
    if (allowApproxAndPercent) {
      while (working.startsWith('\u2248') || working.startsWith('~')) {
        working = working.drop(1)
      }
      if (working.endsWith('%')) {
        working = working.dropLast(1)
      }
    }

    if (working.isEmpty()) {
      return NumberSanitizeResult(sanitized = "", hadRejectedChars = false, hadSuffix = false)
    }

    // 5. Extract trailing K/M/B suffix when allowed and preceded by at least one digit.
    var trailingSuffix: Char? = null
    if (allowSuffixes && working.length >= 2) {
      val lastUpper = working.last().uppercaseChar()
      if (lastUpper == 'K' || lastUpper == 'M' || lastUpper == 'B') {
        val candidateCore = working.dropLast(1)
        if (candidateCore.any { it in '0'..'9' }) {
          trailingSuffix = lastUpper
          working = candidateCore
        }
      }
    }

    // 6. Resolve commas:
    //    One comma with no dot followed by exactly 1-2 digits -> decimal point.
    //    Otherwise drop all commas as thousands separators.
    val commaCount = working.count { it == ',' }
    val dotCount = working.count { it == '.' }
    val commaResolved = when {
      commaCount == 0 -> working
      dotCount == 0 && commaCount == 1 -> {
        val commaIndex = working.indexOf(',')
        val afterComma = working.substring(commaIndex + 1)
        if (afterComma.length in 1..2 && afterComma.all { it in '0'..'9' }) {
          working.replace(',', '.')
        } else {
          working.replace(",", "")
        }
      }
      else -> working.replace(",", "")
    }

    // 7. Keep valid numeric characters; flag anything else as rejected.
    val out = StringBuilder(commaResolved.length + 1)
    var hasDot = false
    var hadRejectedChars = false

    for (ch in commaResolved) {
      when {
        ch in '0'..'9' -> out.append(ch)
        ch == '.' && !hasDot -> {
          hasDot = true
          out.append(ch)
        }
        ch == '-' && allowNegative && out.isEmpty() -> out.append(ch)
        ch == '+' && out.isEmpty() -> out.append(ch)
        else -> hadRejectedChars = true
      }
    }

    if (trailingSuffix != null && out.any { it in '0'..'9' }) {
      out.append(trailingSuffix)
    } else if (trailingSuffix != null) {
      hadRejectedChars = true
    }

    return NumberSanitizeResult(
      sanitized = out.toString(),
      hadRejectedChars = hadRejectedChars,
      hadSuffix = trailingSuffix != null && out.any { it in '0'..'9' },
    )
  }

  /**
   * Parses [raw] into a [ParseResult] using [sanitize].
   */
  fun parse(
    raw: String?,
    allowNegative: Boolean = true,
    allowSuffixes: Boolean = false,
    allowApproxAndPercent: Boolean = false,
  ): ParseResult {
    if (raw.isNullOrBlank()) return ParseResult.Empty

    val sanitizeResult = sanitize(
      raw = raw,
      allowNegative = allowNegative,
      allowSuffixes = allowSuffixes,
      allowApproxAndPercent = allowApproxAndPercent,
    )

    if (sanitizeResult.hadRejectedChars) {
      return ParseResult.Invalid
    }

    var core = sanitizeResult.sanitized
    if (core.isEmpty() || core == "." || core == "-" || core == "+" || core == "-." || core == "+.") {
      return ParseResult.Empty
    }

    var multiplier = BigDecimal.ONE
    var wasRoundedUnit = false
    if (sanitizeResult.hadSuffix && core.length >= 2) {
      val suffix = core.last().uppercaseChar()
      val suffixMultiplier = when (suffix) {
        'K' -> THOUSAND
        'M' -> MILLION
        'B' -> BILLION
        else -> null
      }
      if (suffixMultiplier != null) {
        multiplier = suffixMultiplier
        wasRoundedUnit = suffix == 'K' || suffix == 'M'
        core = core.dropLast(1)
      }
    }

    if (!NUMBER_CORE_REGEX.matches(core)) {
      return ParseResult.Invalid
    }

    val base = runCatching { BigDecimal(core) }.getOrNull() ?: return ParseResult.Invalid
    val scaled = base.multiply(multiplier).stripTrailingZeros()
    val normalized = when {
      scaled.compareTo(BigDecimal.ZERO) == 0 -> BigDecimal.ZERO
      scaled.scale() < 0 -> scaled.setScale(0)
      else -> scaled
    }
    return ParseResult.Valid(value = normalized, wasRoundedUnit = wasRoundedUnit)
  }

  fun parseDecimal(
    raw: String?,
    allowNegative: Boolean = true,
    allowSuffixes: Boolean = false,
    allowApproxAndPercent: Boolean = false,
  ): BigDecimal? = (parse(raw, allowNegative, allowSuffixes, allowApproxAndPercent) as? ParseResult.Valid)?.value

  /**
   * When a valid K/M/B suffix value is present (e.g. "1.2K"), returns the expanded plain
   * numeric string (e.g. "1200"). Otherwise returns [raw] unchanged so text is never silently
   * altered or swallowed.
   */
  fun expandSuffixOnBlur(raw: String, allowNegative: Boolean = true): String {
    if (raw.isBlank()) return raw
    val sanitized = sanitize(raw, allowNegative = allowNegative, allowSuffixes = true)
    if (!sanitized.hadSuffix || sanitized.hadRejectedChars) return raw
    val valid = parse(raw, allowNegative = allowNegative, allowSuffixes = true) as? ParseResult.Valid
      ?: return raw
    return TradeCalculator.normalizeForStorage(valid.value) ?: raw
  }

  /**
   * Converts a positive mistake impact amount and Loss/Gain toggle into the signed value stored
   * in Trade.mistakeImpact (negative for Loss, positive for Gain, 0 remains 0).
   */
  fun resolveMistakeImpact(rawAmount: String?, isLoss: Boolean): BigDecimal? {
    val parsed = parseDecimal(rawAmount, allowNegative = true, allowSuffixes = true) ?: return null
    val absValue = parsed.abs()
    if (absValue.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ZERO
    return if (isLoss) absValue.negate() else absValue
  }

  /**
   * Splits a stored signed mistakeImpact into (isLoss, unsignedEditableText).
   * Null defaults to (true, "") and zero defaults to (true, "0").
   */
  fun splitMistakeImpact(stored: BigDecimal?): Pair<Boolean, String> {
    if (stored == null) return true to ""
    val cmp = stored.compareTo(BigDecimal.ZERO)
    return when {
      cmp < 0 -> true to TradeCalculator.normalizeForStorage(stored.abs()).orEmpty()
      cmp > 0 -> false to TradeCalculator.normalizeForStorage(stored).orEmpty()
      else -> true to "0"
    }
  }
}
