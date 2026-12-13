package com.example

import com.example.data.local.TradeEntity
import com.example.data.local.toDomain
import com.example.data.remote.RemoteTradeDtoJsonAdapter
import com.example.data.remote.toDomain
import com.example.data.remote.toRemoteDto
import com.example.model.PlanFollowed
import com.example.model.Trade
import com.example.model.TradeCalculator
import com.example.model.TradeDirection
import com.example.model.TradeEmotionCodec
import com.example.model.TradeGrade
import com.example.model.TradeOutcome
import com.example.model.TradeStatus
import com.example.model.WouldRetake
import com.example.ui.TradeDraftDto
import com.example.ui.TradeDraftJsonAdapter
import com.squareup.moshi.JsonReader
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class TradeResultReviewLogicTest {

  @Test
  fun resolveOutcome_usesAutoUnlessManualOverrideEnabled() {
    assertEquals(
      TradeOutcome.WIN,
      TradeCalculator.resolveOutcome(
        outcomeManual = false,
        manualOutcome = TradeOutcome.LOSS,
        computedOutcome = TradeOutcome.WIN,
      ),
    )
    assertEquals(
      TradeOutcome.BREAKEVEN,
      TradeCalculator.resolveOutcome(
        outcomeManual = true,
        manualOutcome = TradeOutcome.BREAKEVEN,
        computedOutcome = TradeOutcome.WIN,
      ),
    )
    assertNull(
      TradeCalculator.resolveOutcome(
        outcomeManual = false,
        manualOutcome = TradeOutcome.WIN,
        computedOutcome = null,
      ),
    )
  }

  @Test
  fun emotionCodec_parsesTogglesDeduplicatesAndAddsCustom() {
    val parsed = TradeEmotionCodec.parse(" Calm , focused, calm , Anxious , ")
    assertEquals(listOf("Calm", "focused", "Anxious"), parsed)

    val toggledOff = TradeEmotionCodec.toggle("Calm, Focused", "calm")
    assertEquals("Focused", toggledOff)

    val toggledOn = TradeEmotionCodec.toggle(toggledOff, "Patient")
    assertEquals("Focused, Patient", toggledOn)

    val withCustom = TradeEmotionCodec.addCustom(toggledOn, "  Sharp, Alert  ")
    assertEquals("Focused, Patient, Sharp Alert", withCustom)

    val duplicateCustom = TradeEmotionCodec.addCustom(withCustom, "focused")
    assertEquals("Focused, Patient, Sharp Alert", duplicateCustom)
  }

  @Test
  fun computeScorecard_skipsNullSlidersAndCountsExplicitZero() {
    val allUnset = TradeCalculator.computeScorecard(
      setupQuality = null,
      orderFlowConfidence = null,
      executionQuality = null,
      discipline = null,
    )
    assertNull(allUnset.total)
    assertEquals(0, allUnset.answeredCount)
    assertEquals(40, allUnset.maxTotal)

    val partialWithZero = TradeCalculator.computeScorecard(
      setupQuality = 8,
      orderFlowConfidence = null,
      executionQuality = 0,
      discipline = null,
    )
    assertEquals(8, partialWithZero.total)
    assertEquals(2, partialWithZero.answeredCount)

    val full = TradeCalculator.computeScorecard(
      setupQuality = 9,
      orderFlowConfidence = 8,
      executionQuality = 7,
      discipline = 10,
    )
    assertEquals(34, full.total)
    assertEquals(4, full.answeredCount)
  }

  @Test
  fun computeChecklistSummary_countsKeptRulesAndViolationsSeparately() {
    val summary = TradeCalculator.computeChecklistSummary(
      planConfirmed = true,
      marketPrepDone = true,
      setupValid = false,
      sizingDiscipline = true,
      slAdherence = true,
      ruleViolation = true,
      fomo = false,
      revengeTrading = false,
      overtrading = false,
    )
    assertEquals(4, summary.keptCount)
    assertEquals(5, summary.totalPositiveCount)
    assertEquals(1, summary.violationCount)
  }

  @Test
  fun tradeEntityAndRemoteDto_roundTripAllNewFieldsAndNeverSendNullText() {
    val trade = Trade(
      id = "00000000-0000-4000-8000-000000000123",
      updatedAt = 1_700_000_000_000L,
      tradeDateMillis = 1_700_000_000_000L,
      instrument = "BTCUSDT",
      direction = TradeDirection.LONG,
      status = TradeStatus.CLOSED,
      netPnl = BigDecimal("250.50"),
      outcome = TradeOutcome.BREAKEVEN,
      outcomeManual = true,
      preTradeEmotion = "Calm, Focused",
      duringTradeEmotion = "Patient",
      postTradeEmotion = "Confident",
      confidence = 8,
      patience = 9,
      focus = 7,
      stress = 3,
      energy = 8,
      emotionalTrigger = "Sweep of Asian low",
      planFollowed = PlanFollowed.PARTLY,
      wouldRetake = WouldRetake.YES,
      tradeGrade = TradeGrade.B,
      overallReview = "Held through minor pullback",
      didWell = "Waited for confirmation",
      wouldChange = "Take partial at POC",
      lessonsNextAction = "Journal DOM depth",
      setupQuality = 8,
      orderFlowConfidence = 9,
      executionQuality = 7,
      discipline = 8,
      scorecardComments = "Solid A-/B execution",
    )

    val entity = TradeEntity(
      id = trade.id,
      updatedAt = trade.updatedAt,
      tradeDateMillis = trade.tradeDateMillis,
      instrument = trade.instrument,
      direction = trade.direction.name,
      status = trade.status.name,
      netPnl = "250.50",
      outcome = trade.outcome?.name,
      outcomeManual = trade.outcomeManual,
      preTradeEmotion = trade.preTradeEmotion,
      duringTradeEmotion = trade.duringTradeEmotion,
      postTradeEmotion = trade.postTradeEmotion,
      confidence = trade.confidence,
      patience = trade.patience,
      focus = trade.focus,
      stress = trade.stress,
      energy = trade.energy,
      emotionalTrigger = trade.emotionalTrigger,
      planFollowed = trade.planFollowed?.name,
      wouldRetake = trade.wouldRetake?.name,
      tradeGrade = trade.tradeGrade?.name,
      overallReview = trade.overallReview,
      didWell = trade.didWell,
      wouldChange = trade.wouldChange,
      lessonsNextAction = trade.lessonsNextAction,
      setupQuality = trade.setupQuality,
      orderFlowConfidence = trade.orderFlowConfidence,
      executionQuality = trade.executionQuality,
      discipline = trade.discipline,
      scorecardComments = trade.scorecardComments,
    )
    val fromEntity = entity.toDomain()
    assertEquals(trade.outcome, fromEntity.outcome)
    assertTrue(fromEntity.outcomeManual)
    assertEquals("Patient", fromEntity.duringTradeEmotion)
    assertEquals(7, fromEntity.focus)
    assertEquals(3, fromEntity.stress)
    assertEquals(8, fromEntity.energy)
    assertEquals("Sweep of Asian low", fromEntity.emotionalTrigger)
    assertEquals(PlanFollowed.PARTLY, fromEntity.planFollowed)
    assertEquals(WouldRetake.YES, fromEntity.wouldRetake)
    assertEquals(TradeGrade.B, fromEntity.tradeGrade)
    assertEquals("Held through minor pullback", fromEntity.overallReview)
    assertEquals("Take partial at POC", fromEntity.wouldChange)
    assertEquals(8, fromEntity.setupQuality)
    assertEquals(9, fromEntity.orderFlowConfidence)
    assertEquals(7, fromEntity.executionQuality)
    assertEquals(8, fromEntity.discipline)
    assertEquals("Solid A-/B execution", fromEntity.scorecardComments)

    val remoteJson = RemoteTradeDtoJsonAdapter.toJson(trade.toRemoteDto("user-1"))
    val parsedRemote = RemoteTradeDtoJsonAdapter.fromJson(remoteJson)
    assertNotNull(parsedRemote)
    val fromRemote = parsedRemote!!.toDomain()
    assertEquals(fromEntity.outcomeManual, fromRemote.outcomeManual)
    assertEquals(fromEntity.planFollowed, fromRemote.planFollowed)
    assertEquals(fromEntity.wouldRetake, fromRemote.wouldRetake)
    assertEquals(fromEntity.tradeGrade, fromRemote.tradeGrade)
    assertEquals(fromEntity.overallReview, fromRemote.overallReview)
    assertEquals(fromEntity.setupQuality, fromRemote.setupQuality)
    assertEquals(fromEntity.orderFlowConfidence, fromRemote.orderFlowConfidence)
    assertEquals(fromEntity.executionQuality, fromRemote.executionQuality)
    assertEquals(fromEntity.discipline, fromRemote.discipline)
    assertEquals(fromEntity.scorecardComments, fromRemote.scorecardComments)
    assertEquals(fromEntity.duringTradeEmotion, fromRemote.duringTradeEmotion)
    assertEquals(fromEntity.focus, fromRemote.focus)
    assertEquals(fromEntity.stress, fromRemote.stress)
    assertEquals(fromEntity.energy, fromRemote.energy)
    assertEquals(fromEntity.emotionalTrigger, fromRemote.emotionalTrigger)
    assertEquals(fromEntity.wouldChange, fromRemote.wouldChange)

    // Verify blank/default text fields serialize as explicit "" and never JSON null
    val emptyDefaultsTrade = Trade(
      id = "00000000-0000-4000-8000-000000000124",
      updatedAt = 1_700_000_000_000L,
      tradeDateMillis = 1_700_000_000_000L,
      instrument = "XAUUSD",
    )
    val emptyJson = RemoteTradeDtoJsonAdapter.toJson(emptyDefaultsTrade.toRemoteDto("user-2"))
    val tokenTypes = mutableMapOf<String, JsonReader.Token>()
    val stringValues = mutableMapOf<String, String>()
    var outcomeManualVal: Boolean? = null
    JsonReader.of(Buffer().writeUtf8(emptyJson)).use { reader ->
      reader.beginObject()
      while (reader.hasNext()) {
        val name = reader.nextName()
        val token = reader.peek()
        tokenTypes[name] = token
        when {
          name == "outcome_manual" && token == JsonReader.Token.BOOLEAN ->
            outcomeManualVal = reader.nextBoolean()
          token == JsonReader.Token.STRING ->
            stringValues[name] = reader.nextString()
          else -> reader.skipValue()
        }
      }
      reader.endObject()
    }
    assertEquals(JsonReader.Token.BOOLEAN, tokenTypes["outcome_manual"])
    assertEquals(false, outcomeManualVal)
    for (nonNullTextKey in listOf(
      "overall_review",
      "scorecard_comments",
      "during_trade_emotion",
      "emotional_trigger",
      "would_change",
    )) {
      assertEquals(
        "Expected $nonNullTextKey to serialize as STRING",
        JsonReader.Token.STRING,
        tokenTypes[nonNullTextKey],
      )
      assertEquals("", stringValues[nonNullTextKey])
    }
  }

  @Test
  fun tradeDraftJsonAdapter_roundTripsResultReviewScorecardAndEmotions() {
    val draft = TradeDraftDto(
      tradeDateMillis = 1_700_000_000_000L,
      instrument = "NQ",
      outcomeManual = true,
      manualOutcome = TradeOutcome.WIN.name,
      preTradeEmotion = "Calm, Patient",
      duringTradeEmotion = "Focused",
      postTradeEmotion = "Confident",
      focus = 9,
      stress = 2,
      energy = 7,
      emotionalTrigger = "Open drive",
      planFollowed = PlanFollowed.YES.name,
      wouldRetake = WouldRetake.MAYBE.name,
      tradeGrade = TradeGrade.A.name,
      overallReview = "Clean entry",
      didWell = "Managed stop well",
      wouldChange = "Scale second contract",
      lessonsNextAction = "Repeat checklist",
      setupQuality = 10,
      orderFlowConfidence = 8,
      executionQuality = 9,
      discipline = 10,
      scorecardComments = "Strong alignment",
    )
    val json = TradeDraftJsonAdapter.toJson(draft)
    val restored = TradeDraftJsonAdapter.fromJson(json)
    assertNotNull(restored)
    assertEquals(draft, restored)
  }
}
