package com.example

import com.example.model.ForgivingNumberParser
import com.example.model.OrderFlowNumberParser
import com.example.model.TradeCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class ForgivingNumberParserTest {

  private fun assertValidValue(
    expected: String,
    raw: String,
    allowNegative: Boolean = true,
    allowSuffixes: Boolean = true,
  ) {
    val result = ForgivingNumberParser.parse(
      raw = raw,
      allowNegative = allowNegative,
      allowSuffixes = allowSuffixes,
    )
    assertTrue("Expected Valid for '$raw', got $result", result is ForgivingNumberParser.ParseResult.Valid)
    val valid = result as ForgivingNumberParser.ParseResult.Valid
    assertEquals(
      "Unexpected value for '$raw'",
      0,
      BigDecimal(expected).compareTo(valid.value),
    )
    val sanitizeResult = ForgivingNumberParser.sanitize(
      raw = raw,
      allowNegative = allowNegative,
      allowSuffixes = allowSuffixes,
    )
    assertFalse("Expected no rejected chars for '$raw'", sanitizeResult.hadRejectedChars)
  }

  @Test
  fun parsesAllRequiredInputs() {
    assertValidValue("-50", "-50")
    assertValidValue("50", "$50")
    assertValidValue("50.5", "50.5")
    assertValidValue("50", "\u06F5\u06F0") // ۵۰ Urdu/Persian digits
    assertValidValue("-50", "\u221250") // −50 Unicode minus
    assertValidValue("1200", "1.2K", allowSuffixes = true)
    assertValidValue("47100", "47,100")
    assertValidValue("3.5", "3,5")

    assertEquals(
      ForgivingNumberParser.ParseResult.Invalid,
      ForgivingNumberParser.parse("abc", allowNegative = true, allowSuffixes = true),
    )
    assertTrue(
      ForgivingNumberParser.sanitize("abc", allowNegative = true, allowSuffixes = true).hadRejectedChars,
    )
    assertEquals(
      "",
      ForgivingNumberParser.sanitize("abc", allowNegative = true, allowSuffixes = true).sanitized,
    )

    assertEquals(
      ForgivingNumberParser.ParseResult.Empty,
      ForgivingNumberParser.parse("", allowNegative = true, allowSuffixes = true),
    )
    assertFalse(
      ForgivingNumberParser.sanitize("", allowNegative = true, allowSuffixes = true).hadRejectedChars,
    )
  }

  @Test
  fun handlesArabicIndicDigitsAndEnDashAndCurrencies() {
    assertValidValue("1234", "\u0661\u0662\u0663\u0664") // ١٢٣٤ Arabic-Indic digits
    assertValidValue("-75.25", "\u2013\u06F7\u06F5.\u0662\u0665") // –۷۵.٢٥
    assertValidValue("500", "Rs 500")
    assertValidValue("500", "Rs. 500")
    assertValidValue("500", "500 PKR")
    assertValidValue("1250.5", "USD 1,250.50")
    assertValidValue("-50", "-\$50")
    assertValidValue("-50", "\u2212\$50")
  }

  @Test
  fun commaRuleDistinguishesDecimalFromThousands() {
    assertValidValue("3.5", "3,5")
    assertValidValue("3.5", "3,50")
    assertValidValue("47100", "47,100")
    assertValidValue("1234567", "1,234,567")
    assertValidValue("1234.5", "1,234.5")
    assertValidValue("1200", "1,2K", allowSuffixes = true)
    assertValidValue("1234000", "1,234K", allowSuffixes = true)
  }

  @Test
  fun suffixHandlingAndBlurExpansion() {
    // Allowed in money/size fields
    assertEquals("1200", ForgivingNumberParser.expandSuffixOnBlur("1.2K"))
    assertEquals("1200", ForgivingNumberParser.expandSuffixOnBlur("1.2k"))
    assertEquals("2500000", ForgivingNumberParser.expandSuffixOnBlur("2.5M"))
    assertEquals("2000000000", ForgivingNumberParser.expandSuffixOnBlur("2B"))
    assertEquals("-1200", ForgivingNumberParser.expandSuffixOnBlur("\u22121.2K"))
    assertEquals("1200", ForgivingNumberParser.expandSuffixOnBlur("\$1.2K"))

    // Leaves plain or invalid text unchanged on blur
    assertEquals("50.5", ForgivingNumberParser.expandSuffixOnBlur("50.5"))
    assertEquals("abc", ForgivingNumberParser.expandSuffixOnBlur("abc"))
    assertEquals("1.2X", ForgivingNumberParser.expandSuffixOnBlur("1.2X"))

    // Disallowed when allowSuffixes = false (e.g. price fields)
    assertTrue(
      ForgivingNumberParser.sanitize("1.2K", allowNegative = false, allowSuffixes = false).hadRejectedChars,
    )
    assertEquals(
      ForgivingNumberParser.ParseResult.Invalid,
      ForgivingNumberParser.parse("1.2K", allowNegative = false, allowSuffixes = false),
    )

    // Disallowed minus when allowNegative = false
    assertTrue(
      ForgivingNumberParser.sanitize("-50", allowNegative = false, allowSuffixes = false).hadRejectedChars,
    )
  }

  @Test
  fun rejectsMixedInvalidCharacters() {
    val mixed = ForgivingNumberParser.sanitize("50abc", allowNegative = true, allowSuffixes = true)
    assertTrue(mixed.hadRejectedChars)
    assertEquals("50", mixed.sanitized)

    val doubleMinus = ForgivingNumberParser.sanitize("--5", allowNegative = true, allowSuffixes = true)
    assertTrue(doubleMinus.hadRejectedChars)

    val doubleDot = ForgivingNumberParser.sanitize("1.2.3", allowNegative = true, allowSuffixes = true)
    assertTrue(doubleDot.hadRejectedChars)
    assertEquals("1.23", doubleDot.sanitized)
  }

  @Test
  fun delegatesFromTradeCalculatorAndOrderFlowNumberParser() {
    assertEquals(0, BigDecimal("-50").compareTo(TradeCalculator.parseDecimal("\u221250")!!))
    assertEquals(0, BigDecimal("50").compareTo(TradeCalculator.parseDecimal("\u06F5\u06F0")!!))
    assertEquals(0, BigDecimal("3.5").compareTo(TradeCalculator.parseDecimal("3,5")!!))
    assertEquals(0, BigDecimal("1200").compareTo(TradeCalculator.parseDecimal("1.2K")!!))
    assertNull(TradeCalculator.parseDecimal("abc"))
    assertNull(TradeCalculator.parseDecimal(""))

    val ofParsed = OrderFlowNumberParser.parse("\u06F5\u06F0") as OrderFlowNumberParser.ParseResult.Valid
    assertEquals(0, BigDecimal("50").compareTo(ofParsed.value))

    val ofPct = OrderFlowNumberParser.parse("\u2248+12,5%") as OrderFlowNumberParser.ParseResult.Valid
    assertEquals(0, BigDecimal("12.5").compareTo(ofPct.value))
  }

  @Test
  fun mistakeImpactResolveAndSplit() {
    assertEquals(0, BigDecimal("-50").compareTo(ForgivingNumberParser.resolveMistakeImpact("50", isLoss = true)!!))
    assertEquals(0, BigDecimal("50").compareTo(ForgivingNumberParser.resolveMistakeImpact("50", isLoss = false)!!))
    assertEquals(0, BigDecimal("-1200").compareTo(ForgivingNumberParser.resolveMistakeImpact("1.2K", isLoss = true)!!))
    assertEquals(0, BigDecimal("1200").compareTo(ForgivingNumberParser.resolveMistakeImpact("\$1.2K", isLoss = false)!!))
    assertEquals(0, BigDecimal.ZERO.compareTo(ForgivingNumberParser.resolveMistakeImpact("0", isLoss = true)!!))
    assertNull(ForgivingNumberParser.resolveMistakeImpact("", isLoss = true))
    assertNull(ForgivingNumberParser.resolveMistakeImpact("abc", isLoss = true))

    assertEquals(true to "50", ForgivingNumberParser.splitMistakeImpact(BigDecimal("-50")))
    assertEquals(false to "75.5", ForgivingNumberParser.splitMistakeImpact(BigDecimal("75.5")))
    assertEquals(true to "0", ForgivingNumberParser.splitMistakeImpact(BigDecimal.ZERO))
    assertEquals(true to "", ForgivingNumberParser.splitMistakeImpact(null))
  }
}
