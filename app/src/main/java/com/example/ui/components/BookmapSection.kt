package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Login
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AnnotationCodec
import com.example.model.BookEventData
import com.example.model.BookEventSide
import com.example.model.BookEventTimelineBuilder
import com.example.model.BookEventTimelineEntry
import com.example.model.BookEventType
import com.example.model.BuiltInObservationField
import com.example.model.InstrumentNormalizer
import com.example.model.KARACHI_ZONE_ID
import com.example.model.LiquidityLevelData
import com.example.model.LiquidityLevelType
import com.example.model.LiquiditySide
import com.example.model.LiquiditySizeUnit
import com.example.model.LiquiditySnapshotData
import com.example.model.LiquiditySnapshotDraft
import com.example.model.MAX_BOOK_EVENTS_PER_TRADE
import com.example.model.MAX_LIQUIDITY_LEVELS_PER_TRADE
import com.example.model.OrderFlowFieldCatalog
import com.example.model.OrderFlowInputValue
import com.example.model.OrderFlowNumberParser
import com.example.model.TradeCalculator
import com.example.model.TradeFlowItem
import com.example.model.TradeFlowSource
import com.example.model.TradePhoto
import com.example.model.TradeSessionClassifier
import com.example.ui.FootprintAutofillErrorKind
import com.example.ui.theme.LocalTradeColors

private val BOOKMAP_HEADLINE_KEYS = listOf(
  OrderFlowFieldCatalog.KEY_BOOKMAP_BID_DEPTH_1PCT,
  OrderFlowFieldCatalog.KEY_BOOKMAP_ASK_DEPTH_1PCT,
  OrderFlowFieldCatalog.KEY_BOOKMAP_BOOK_IMBALANCE_PCT,
  OrderFlowFieldCatalog.KEY_BOOKMAP_LARGEST_BID_WALL,
  OrderFlowFieldCatalog.KEY_BOOKMAP_LARGEST_ASK_WALL,
  OrderFlowFieldCatalog.KEY_BOOKMAP_WALL_IMBALANCE,
  OrderFlowFieldCatalog.KEY_BOOKMAP_CUM_NET_WALLS,
  OrderFlowFieldCatalog.KEY_BOOKMAP_LARGE_TRADE_NET_FLOW,
)

private val BOOKMAP_CHECK_KEYS = listOf(
  OrderFlowFieldCatalog.KEY_BOOKMAP_WALL_PULLED_BEFORE_TOUCH,
  OrderFlowFieldCatalog.KEY_BOOKMAP_ICEBERG_SEEN,
  OrderFlowFieldCatalog.KEY_BOOKMAP_ABSORPTION_AT_WALL,
  OrderFlowFieldCatalog.KEY_BOOKMAP_SPOOF_SUSPECTED,
  OrderFlowFieldCatalog.KEY_BOOKMAP_LARGE_ORDERS_AGAINST_MOVE,
  OrderFlowFieldCatalog.KEY_BOOKMAP_STOP_RUN_BEFORE_ENTRY,
  OrderFlowFieldCatalog.KEY_BOOKMAP_THIN_BOOK_ABOVE,
  OrderFlowFieldCatalog.KEY_BOOKMAP_THIN_BOOK_BELOW,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BookmapSection(
  builtInFields: List<BuiltInObservationField>,
  valuesByKey: Map<String, OrderFlowInputValue>,
  restingWalls: List<Pair<TradeFlowItem, LiquidityLevelData>>,
  totalLiquidityLevelsCount: Int,
  savedSnapshots: List<Pair<TradeFlowItem, LiquiditySnapshotData>>,
  snapshotDrafts: List<LiquiditySnapshotDraft>,
  bookEvents: List<Pair<TradeFlowItem, BookEventData>>,
  screenshots: List<TradePhoto>,
  chartTimezone: String,
  tradeDateMillis: Long,
  entryTimeMillis: Long?,
  exitTimeMillis: Long?,
  isReadingChart: Boolean,
  autofillError: FootprintAutofillErrorKind?,
  tradeInstrument: String = "",
  includedMismatchedLevelIds: Set<String> = emptySet(),
  formResetKey: Any,
  onFieldTextChange: (String, String) -> Unit,
  onFieldBoolChange: (String, Boolean?) -> Unit,
  onSaveWall: (editingItemId: String?, level: LiquidityLevelData) -> Unit,
  onDeleteWall: (itemId: String) -> Unit,
  onToggleIncludeMismatchedLevel: (itemId: String) -> Unit = {},
  onLiquidityLimitReached: () -> Unit,
  onSaveBookEvent: (editingItemId: String?, event: BookEventData) -> Unit,
  onDeleteBookEvent: (itemId: String) -> Unit,
  onBookEventLimitReached: () -> Unit,
  onRetryAutofill: () -> Unit,
  onAcceptSnapshot: (String) -> Unit,
  onAppendSnapshot: (String) -> Unit,
  onDismissSnapshot: (String) -> Unit,
  onDeleteSavedSnapshot: (String) -> Unit,
  onSavePhotoAnnotations: (String, String) -> Unit = { _, _ -> },
) {
  val tradeColors = LocalTradeColors.current
  val flushRegistry = LocalTextFlushRegistry.current
  val focusManager = LocalFocusManager.current

  val builtInByKey = remember(builtInFields) { builtInFields.associateBy { it.key } }
  val headlineFields = remember(builtInByKey) {
    BOOKMAP_HEADLINE_KEYS.mapNotNull { builtInByKey[it] }
  }
  val checkFields = remember(builtInByKey) {
    BOOKMAP_CHECK_KEYS.mapNotNull { builtInByKey[it] }
  }
  val intensityField = builtInByKey[OrderFlowFieldCatalog.KEY_BOOKMAP_HEATMAP_INTENSITY]
  val notesField = builtInByKey[OrderFlowFieldCatalog.KEY_BOOKMAP_NOTES]

  val (bidWalls, askWalls, otherWalls) = remember(restingWalls) {
    val bids = mutableListOf<Pair<TradeFlowItem, LiquidityLevelData>>()
    val asks = mutableListOf<Pair<TradeFlowItem, LiquidityLevelData>>()
    val others = mutableListOf<Pair<TradeFlowItem, LiquidityLevelData>>()
    restingWalls.forEach { pair ->
      when (pair.second.resolvedWallSide()) {
        "BID" -> bids += pair
        "ASK" -> asks += pair
        else -> others += pair
      }
    }
    Triple(bids, asks, others)
  }

  val timelineEntries = remember(bookEvents, entryTimeMillis, exitTimeMillis) {
    BookEventTimelineBuilder.buildEntries(
      events = bookEvents,
      entryTimeMillis = entryTimeMillis,
      exitTimeMillis = exitTimeMillis,
    )
  }

  var showWallDialog by rememberSaveable { mutableStateOf(false) }
  var editingWallItemId by rememberSaveable { mutableStateOf<String?>(null) }
  var showEventSheet by rememberSaveable { mutableStateOf(false) }
  var editingEventItemId by rememberSaveable { mutableStateOf<String?>(null) }
  var viewerPhotoId by rememberSaveable { mutableStateOf<String?>(null) }

  val openAddWall: () -> Unit = {
    if (totalLiquidityLevelsCount >= MAX_LIQUIDITY_LEVELS_PER_TRADE) {
      onLiquidityLimitReached()
    } else {
      editingWallItemId = null
      showWallDialog = true
    }
  }
  val openEditWall: (String) -> Unit = { itemId ->
    editingWallItemId = itemId
    showWallDialog = true
  }

  val openAddEvent: () -> Unit = {
    if (bookEvents.size >= MAX_BOOK_EVENTS_PER_TRADE) {
      onBookEventLimitReached()
    } else {
      editingEventItemId = null
      showEventSheet = true
    }
  }
  val openEditEvent: (String) -> Unit = { itemId ->
    editingEventItemId = itemId
    showEventSheet = true
  }

  // g. Bookmap & DOM screenshots thumbnail strip + reading status
  BookmapScreenshotsStripCard(
    screenshots = screenshots,
    isReadingChart = isReadingChart,
    autofillError = autofillError,
    onRetryAutofill = onRetryAutofill,
    onOpenViewer = { photoId -> viewerPhotoId = photoId },
  )

  // a. Chart info card
  BookmapChartInfoCard(
    valuesByKey = valuesByKey,
    formResetKey = formResetKey,
    onFieldTextChange = onFieldTextChange,
  )

  // b. Headline numbers card (single column, full wrapping label above each field)
  BookmapHeadlineNumbersCard(
    headlineFields = headlineFields,
    valuesByKey = valuesByKey,
    formResetKey = formResetKey,
    onFieldTextChange = onFieldTextChange,
  )

  // c. Saved & draft ORDERBOOK_HEATMAP / LARGE_ORDERS snapshots
  if (savedSnapshots.isNotEmpty() || snapshotDrafts.isNotEmpty()) {
    Column(
      modifier = Modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(
        text = stringResource(R.string.of_bm_snapshots_title),
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      savedSnapshots.forEach { (item, snapshot) ->
        LiquiditySnapshotCard(
          snapshot = snapshot,
          isDraft = false,
          tradeInstrument = tradeInstrument,
          cardTestTag = "of_bm_snapshot_saved_card_${item.id}",
          onDeleteClick = { onDeleteSavedSnapshot(item.id) },
          deleteButtonTestTag = "of_bm_delete_snapshot_${item.id}",
        )
      }
      snapshotDrafts.forEach { draft ->
        LiquiditySnapshotCard(
          snapshot = draft.snapshot,
          isDraft = true,
          tradeInstrument = tradeInstrument,
          cardTestTag = "of_bm_snapshot_draft_card_${draft.id}",
          onAcceptClick = {
            focusManager.clearFocus()
            flushRegistry?.flushAll()
            onAcceptSnapshot(draft.id)
          },
          onAppendToNotesClick = {
            focusManager.clearFocus()
            flushRegistry?.flushAll()
            onAppendSnapshot(draft.id)
          },
          onDismissClick = { onDismissSnapshot(draft.id) },
          acceptButtonTestTag = "of_bm_accept_snapshot_${draft.id}",
          appendButtonTestTag = "of_bm_append_snapshot_${draft.id}",
          dismissButtonTestTag = "of_bm_dismiss_snapshot_${draft.id}",
        )
      }
    }
  }

  // d. Resting orders (shared RESTING_WALL levels grouped Bid walls / Ask walls)
  BookmapRestingOrdersCard(
    bidWalls = bidWalls,
    askWalls = askWalls,
    otherWalls = otherWalls,
    bidColor = tradeColors.profit,
    bidContainer = tradeColors.profitContainer,
    askColor = tradeColors.loss,
    askContainer = tradeColors.lossContainer,
    tradeInstrument = tradeInstrument,
    includedMismatchedLevelIds = includedMismatchedLevelIds,
    onAddWall = openAddWall,
    onEditWall = openEditWall,
    onToggleIncludeMismatchedLevel = onToggleIncludeMismatchedLevel,
  )

  // e. Order book events timeline
  BookmapEventsTimelineCard(
    entries = timelineEntries,
    eventCount = bookEvents.size,
    buyColor = tradeColors.profit,
    sellColor = tradeColors.loss,
    onAddEvent = openAddEvent,
    onEditEvent = openEditEvent,
  )

  // f. Yes/no checks, heatmap intensity, and notes
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("of_bm_checks_card"),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    shape = MaterialTheme.shapes.small,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = stringResource(R.string.of_bm_checks_title),
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurface,
      )
      checkFields.forEach { field ->
        val currentValue = valuesByKey[field.key] ?: OrderFlowInputValue()
        OrderFlowFieldControl(
          fieldKey = field.key,
          label = stringResource(field.labelRes),
          valueType = field.valueType,
          choices = field.choices,
          multiline = field.multiline,
          currentValue = currentValue,
          resetKey = formResetKey,
          onTextChange = { text -> onFieldTextChange(field.key, text) },
          onBoolChange = { bool -> onFieldBoolChange(field.key, bool) },
        )
      }
      if (intensityField != null) {
        val currentValue = valuesByKey[intensityField.key] ?: OrderFlowInputValue()
        OrderFlowFieldControl(
          fieldKey = intensityField.key,
          label = stringResource(intensityField.labelRes),
          valueType = intensityField.valueType,
          choices = intensityField.choices,
          multiline = false,
          currentValue = currentValue,
          resetKey = formResetKey,
          onTextChange = { text -> onFieldTextChange(intensityField.key, text) },
          onBoolChange = { bool -> onFieldBoolChange(intensityField.key, bool) },
        )
      }
      if (notesField != null) {
        val currentValue = valuesByKey[notesField.key] ?: OrderFlowInputValue()
        OrderFlowFieldControl(
          fieldKey = notesField.key,
          label = stringResource(notesField.labelRes),
          valueType = notesField.valueType,
          choices = notesField.choices,
          multiline = true,
          currentValue = currentValue,
          resetKey = formResetKey,
          onTextChange = { text -> onFieldTextChange(notesField.key, text) },
          onBoolChange = { bool -> onFieldBoolChange(notesField.key, bool) },
        )
      }
    }
  }

  // Dialogs & sheets
  if (showWallDialog) {
    val editingPair = editingWallItemId?.let { id -> restingWalls.firstOrNull { it.first.id == id } }
    val initialLevel = editingPair?.second ?: LiquidityLevelData(
      side = LiquiditySide.BUY_SIDE,
      levelType = LiquidityLevelType.RESTING_WALL,
      wallSide = "BID",
    )
    AddEditLiquidityLevelDialog(
      editingItemId = editingPair?.first?.id,
      initialLevel = initialLevel,
      isEditingAiDraft = editingPair?.first?.source == TradeFlowSource.AI_DRAFT,
      chartTimezone = chartTimezone,
      tradeDateMillis = tradeDateMillis,
      entryTimeMillis = entryTimeMillis,
      wallFocusMode = true,
      onDismiss = { showWallDialog = false },
      onSave = { updated ->
        showWallDialog = false
        onSaveWall(editingPair?.first?.id, updated)
      },
      onDelete = editingPair?.let { pair ->
        {
          showWallDialog = false
          onDeleteWall(pair.first.id)
        }
      },
    )
  }

  if (showEventSheet) {
    val editingPair = editingEventItemId?.let { id -> bookEvents.firstOrNull { it.first.id == id } }
    AddEditBookEventSheet(
      editingItemId = editingPair?.first?.id,
      initialEvent = editingPair?.second ?: BookEventData(),
      tradeDateMillis = tradeDateMillis,
      entryTimeMillis = entryTimeMillis,
      onDismiss = { showEventSheet = false },
      onSave = { updated ->
        showEventSheet = false
        onSaveBookEvent(editingPair?.first?.id, updated)
      },
      onDelete = editingPair?.let { pair ->
        {
          showEventSheet = false
          onDeleteBookEvent(pair.first.id)
        }
      },
    )
  }

  val viewingPhoto = viewerPhotoId?.let { id -> screenshots.firstOrNull { it.id == id } }
  if (viewingPhoto != null) {
    ZoomableTradePhotoDialog(
      photo = viewingPhoto,
      onDismiss = { viewerPhotoId = null },
      allTradePhotos = screenshots,
      onSaveAnnotations = { json -> onSavePhotoAnnotations(viewingPhoto.id, json) },
    )
  }
}

@Composable
private fun BookmapScreenshotsStripCard(
  screenshots: List<TradePhoto>,
  isReadingChart: Boolean,
  autofillError: FootprintAutofillErrorKind?,
  onRetryAutofill: () -> Unit,
  onOpenViewer: (String) -> Unit,
) {
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("of_bm_screenshots_card"),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    shape = MaterialTheme.shapes.small,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = stringResource(R.string.of_bm_screenshots_title),
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
          color = MaterialTheme.colorScheme.onSurface,
        )
        if (screenshots.isNotEmpty()) {
          Text(
            text = screenshots.size.toString(),
            style = MaterialTheme.typography.labelMedium.copy(
              fontWeight = FontWeight.SemiBold,
              fontFeatureSettings = "tnum",
            ),
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }

      if (isReadingChart) {
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("of_bm_reading_chip"),
          color = MaterialTheme.colorScheme.secondaryContainer,
          shape = RoundedCornerShape(999.dp),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            CircularProgressIndicator(
              modifier = Modifier.size(14.dp),
              strokeWidth = 2.dp,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Text(
              text = stringResource(R.string.of_fp_reading_chart),
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
              color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
          }
        }
      } else if (autofillError != null) {
        val errorTextRes = when (autofillError) {
          FootprintAutofillErrorKind.OFFLINE -> R.string.of_fp_reading_offline
          FootprintAutofillErrorKind.SIGNED_OUT -> R.string.of_fp_reading_signed_out
          FootprintAutofillErrorKind.FAILED,
          FootprintAutofillErrorKind.NOT_CONFIGURED,
          FootprintAutofillErrorKind.IMAGE_PREP_FAILED,
          -> R.string.of_fp_reading_failed
        }
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onRetryAutofill)
            .testTag("of_bm_retry_chip"),
          color = MaterialTheme.colorScheme.errorContainer,
          shape = RoundedCornerShape(999.dp),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .defaultMinSize(minHeight = 48.dp)
              .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              modifier = Modifier.weight(1f),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Outlined.WarningAmber,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = stringResource(errorTextRes),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.Outlined.Refresh,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.size(15.dp),
              )
              Text(
                text = stringResource(R.string.of_fp_reading_retry),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onErrorContainer,
              )
            }
          }
        }
      }

      if (screenshots.isEmpty()) {
        Text(
          text = stringResource(R.string.of_bm_screenshots_empty),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        LazyRow(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("of_bm_screenshots_strip"),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          items(screenshots, key = { it.id }) { photo ->
            val marks = remember(photo.annotations) { AnnotationCodec.decode(photo.annotations) }
            Box(
              modifier = Modifier
                .size(width = 104.dp, height = 78.dp)
                .clip(MaterialTheme.shapes.small)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .clickable { onOpenViewer(photo.id) }
                .testTag("of_bm_screenshot_thumb_${photo.id}"),
            ) {
              PhotoThumbnail(
                photoId = photo.id,
                filePath = photo.filePath,
                updatedAt = photo.updatedAt,
                thumbnailSize = 104.dp,
                contentDescription = stringResource(R.string.trade_photo_open_viewer_cd),
                modifier = Modifier.fillMaxSize(),
              )
              if (marks.isNotEmpty()) {
                val thumbAspectRatio = rememberImageAspectRatio(photo.filePath, photo.updatedAt)
                AnnotationOverlayCanvas(
                  marks = marks,
                  imageAspectRatio = thumbAspectRatio,
                  cropToFill = true,
                  compact = true,
                  modifier = Modifier.fillMaxSize(),
                )
                AnnotatedThumbnailBadge(
                  modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .testTag("of_bm_screenshot_annotated_badge_${photo.id}"),
                )
              }
              Surface(
                modifier = Modifier
                  .align(Alignment.BottomStart)
                  .padding(4.dp),
                color = Color.Black.copy(alpha = 0.65f),
                shape = RoundedCornerShape(4.dp),
              ) {
                Text(
                  text = stringResource(photo.category.labelRes),
                  style = MaterialTheme.typography.labelSmall,
                  color = Color.White,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                )
              }
              Box(
                modifier = Modifier
                  .align(Alignment.BottomEnd)
                  .padding(4.dp)
                  .size(22.dp)
                  .clip(CircleShape)
                  .background(Color.Black.copy(alpha = 0.65f)),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Outlined.ZoomIn,
                  contentDescription = null,
                  tint = Color.White,
                  modifier = Modifier.size(13.dp),
                )
              }
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BookmapChartInfoCard(
  valuesByKey: Map<String, OrderFlowInputValue>,
  formResetKey: Any,
  onFieldTextChange: (String, String) -> Unit,
) {
  val sourceText = valuesByKey[OrderFlowFieldCatalog.KEY_BOOKMAP_SOURCE]?.textValue.orEmpty()
  val venueText = valuesByKey[OrderFlowFieldCatalog.KEY_BOOKMAP_VENUE]?.textValue.orEmpty()
  val windowText = valuesByKey[OrderFlowFieldCatalog.KEY_BOOKMAP_WINDOW]?.textValue.orEmpty()
  val priceText = valuesByKey[OrderFlowFieldCatalog.KEY_BOOKMAP_PRICE_AT_ENTRY]?.textValue.orEmpty()
  val priceParse = remember(priceText) { OrderFlowNumberParser.parse(priceText) }

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("of_bm_chart_info_card"),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    shape = MaterialTheme.shapes.small,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        text = stringResource(R.string.of_bm_chart_info_title),
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurface,
      )

      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = stringResource(R.string.of_bm_source),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          OrderFlowFieldCatalog.BOOKMAP_SOURCE_CHOICES.forEach { choice ->
            val selected = sourceText.equals(choice, ignoreCase = true)
            FilterChip(
              selected = selected,
              onClick = {
                onFieldTextChange(
                  OrderFlowFieldCatalog.KEY_BOOKMAP_SOURCE,
                  if (selected) "" else choice,
                )
              },
              label = { Text(text = choice) },
              modifier = Modifier.testTag(
                "of_bm_source_${choice.lowercase().replace(Regex("[^a-z0-9]+"), "_")}",
              ),
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        DebouncedOutlinedTextField(
          value = venueText,
          onCommit = { onFieldTextChange(OrderFlowFieldCatalog.KEY_BOOKMAP_VENUE, it) },
          resetKey = formResetKey,
          label = { Text(text = stringResource(R.string.of_bm_venue)) },
          placeholder = { Text(text = stringResource(R.string.of_bm_venue_hint)) },
          singleLine = true,
          modifier = Modifier
            .weight(1f)
            .testTag("of_field_${OrderFlowFieldCatalog.KEY_BOOKMAP_VENUE}"),
        )
        DebouncedOutlinedTextField(
          value = windowText,
          onCommit = { onFieldTextChange(OrderFlowFieldCatalog.KEY_BOOKMAP_WINDOW, it) },
          resetKey = formResetKey,
          label = { Text(text = stringResource(R.string.of_bm_window)) },
          placeholder = { Text(text = stringResource(R.string.of_bm_window_hint)) },
          singleLine = true,
          modifier = Modifier
            .weight(1f)
            .testTag("of_field_${OrderFlowFieldCatalog.KEY_BOOKMAP_WINDOW}"),
        )
      }

      FlowNumericTextField(
        value = priceText,
        onValueChange = { onFieldTextChange(OrderFlowFieldCatalog.KEY_BOOKMAP_PRICE_AT_ENTRY, it) },
        label = stringResource(R.string.of_bm_price_at_entry),
        placeholder = stringResource(R.string.of_liq_price_hint),
        parseResult = priceParse,
        debounced = true,
        resetKey = formResetKey,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("of_field_${OrderFlowFieldCatalog.KEY_BOOKMAP_PRICE_AT_ENTRY}"),
      )
    }
  }
}

@Composable
private fun BookmapHeadlineNumbersCard(
  headlineFields: List<BuiltInObservationField>,
  valuesByKey: Map<String, OrderFlowInputValue>,
  formResetKey: Any,
  onFieldTextChange: (String, String) -> Unit,
) {
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("of_bm_headline_numbers_card"),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    shape = MaterialTheme.shapes.small,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = stringResource(R.string.of_bm_headline_numbers_title),
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = stringResource(R.string.of_bm_headline_numbers_hint),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      headlineFields.forEach { field ->
        val currentText = valuesByKey[field.key]?.textValue.orEmpty()
        val parseResult = remember(currentText) { OrderFlowNumberParser.parse(currentText) }
        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = stringResource(field.labelRes),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            softWrap = true,
            modifier = Modifier.fillMaxWidth(),
          )
          FlowNumericTextField(
            value = currentText,
            onValueChange = { text -> onFieldTextChange(field.key, text) },
            label = null,
            placeholder = stringResource(R.string.of_fp_number_hint),
            parseResult = parseResult,
            debounced = true,
            resetKey = formResetKey,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("of_field_${field.key}"),
          )
        }
      }
    }
  }
}

@Composable
private fun BookmapRestingOrdersCard(
  bidWalls: List<Pair<TradeFlowItem, LiquidityLevelData>>,
  askWalls: List<Pair<TradeFlowItem, LiquidityLevelData>>,
  otherWalls: List<Pair<TradeFlowItem, LiquidityLevelData>>,
  bidColor: Color,
  bidContainer: Color,
  askColor: Color,
  askContainer: Color,
  tradeInstrument: String,
  includedMismatchedLevelIds: Set<String>,
  onAddWall: () -> Unit,
  onEditWall: (String) -> Unit,
  onToggleIncludeMismatchedLevel: (String) -> Unit,
) {
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("of_bm_resting_orders_card"),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    shape = MaterialTheme.shapes.small,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Text(
            text = stringResource(R.string.of_bm_resting_orders_title),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = stringResource(R.string.of_bm_resting_orders_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Spacer(modifier = Modifier.width(8.dp))
        OutlinedButton(
          onClick = onAddWall,
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
          modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .testTag("of_bm_add_wall_button"),
        ) {
          Icon(
            imageVector = Icons.Outlined.Add,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(text = stringResource(R.string.of_bm_add_wall))
        }
      }

      if (bidWalls.isEmpty() && askWalls.isEmpty() && otherWalls.isEmpty()) {
        Text(
          text = stringResource(R.string.of_bm_resting_orders_empty),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        if (bidWalls.isNotEmpty()) {
          RestingWallGroupBlock(
            title = stringResource(R.string.of_bm_bid_walls_group),
            accentColor = bidColor,
            containerColor = bidContainer,
            walls = bidWalls,
            tradeInstrument = tradeInstrument,
            includedMismatchedLevelIds = includedMismatchedLevelIds,
            onWallClick = onEditWall,
            onToggleIncludeMismatchedLevel = onToggleIncludeMismatchedLevel,
            groupTestTag = "of_bm_bid_walls_group",
          )
        }
        if (askWalls.isNotEmpty()) {
          RestingWallGroupBlock(
            title = stringResource(R.string.of_bm_ask_walls_group),
            accentColor = askColor,
            containerColor = askContainer,
            walls = askWalls,
            tradeInstrument = tradeInstrument,
            includedMismatchedLevelIds = includedMismatchedLevelIds,
            onWallClick = onEditWall,
            onToggleIncludeMismatchedLevel = onToggleIncludeMismatchedLevel,
            groupTestTag = "of_bm_ask_walls_group",
          )
        }
        if (otherWalls.isNotEmpty()) {
          RestingWallGroupBlock(
            title = stringResource(R.string.of_liq_side_unspecified),
            accentColor = MaterialTheme.colorScheme.secondary,
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            walls = otherWalls,
            tradeInstrument = tradeInstrument,
            includedMismatchedLevelIds = includedMismatchedLevelIds,
            onWallClick = onEditWall,
            onToggleIncludeMismatchedLevel = onToggleIncludeMismatchedLevel,
            groupTestTag = "of_bm_other_walls_group",
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RestingWallGroupBlock(
  title: String,
  accentColor: Color,
  containerColor: Color,
  walls: List<Pair<TradeFlowItem, LiquidityLevelData>>,
  tradeInstrument: String,
  includedMismatchedLevelIds: Set<String>,
  onWallClick: (String) -> Unit,
  onToggleIncludeMismatchedLevel: (String) -> Unit,
  groupTestTag: String,
) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .testTag(groupTestTag),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Surface(
        color = containerColor,
        shape = RoundedCornerShape(999.dp),
      ) {
        Text(
          text = "$title (${walls.size})",
          style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.SemiBold,
            fontFeatureSettings = "tnum",
          ),
          color = accentColor,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
      }
    }

    walls.forEach { (item, level) ->
      val isAiDraft = item.source == TradeFlowSource.AI_DRAFT
      val tertiary = MaterialTheme.colorScheme.tertiary
      val priceText = formatLiquidityPriceRange(level)
      val sizeText = level.size?.let { s ->
        val formatted = OrderFlowNumberParser.formatCompact(s)
        val unitLabel = level.sizeUnit?.let { stringResource(it.labelRes) }
        if (unitLabel != null) "$formatted $unitLabel" else formatted
      } ?: TradeCalculator.MISSING_DISPLAY
      val ageText = level.age?.trim()?.takeIf { it.isNotEmpty() }

      val rowModifier = Modifier
        .fillMaxWidth()
        .clip(MaterialTheme.shapes.small)
        .let { base ->
          if (isAiDraft) {
            base.drawBehind {
              drawRoundRect(
                color = tertiary,
                style = Stroke(
                  width = 1.5.dp.toPx(),
                  pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
                ),
                cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
              )
            }
          } else {
            base
          }
        }
        .clickable { onWallClick(item.id) }
        .testTag("of_bm_wall_row_${item.id}")

      Surface(
        modifier = rowModifier,
        color = if (isAiDraft) {
          lerp(MaterialTheme.colorScheme.surfaceContainerLowest, tertiary, 0.08f)
        } else {
          MaterialTheme.colorScheme.surfaceContainerLowest
        },
        shape = MaterialTheme.shapes.small,
        border = if (isAiDraft) null else BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .padding(horizontal = 10.dp, vertical = 8.dp),
          verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              modifier = Modifier.weight(1f),
            ) {
              Box(
                modifier = Modifier
                  .size(8.dp)
                  .clip(CircleShape)
                  .background(accentColor),
              )
              Text(
                text = priceText,
                style = MaterialTheme.typography.titleSmall.copy(
                  fontWeight = FontWeight.SemiBold,
                  fontFeatureSettings = "tnum",
                ),
                color = MaterialTheme.colorScheme.onSurface,
              )
              if (isAiDraft) {
                Icon(
                  imageVector = Icons.Outlined.AutoAwesome,
                  contentDescription = stringResource(R.string.of_fp_ai_draft_badge),
                  tint = tertiary,
                  modifier = Modifier.size(15.dp),
                )
              }
            }
            Text(
              text = sizeText,
              style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
              ),
              color = accentColor,
            )
          }

          val mismatchedSymbol = level.symbol?.trim()?.takeIf {
            it.isNotEmpty() && InstrumentNormalizer.isMismatch(tradeInstrument, it)
          }
          if (mismatchedSymbol != null) {
            InstrumentMismatchActionRow(
              symbol = mismatchedSymbol,
              isIncluded = item.id in includedMismatchedLevelIds,
              onToggleInclude = { onToggleIncludeMismatchedLevel(item.id) },
              testTagPrefix = "of_bm_wall_${item.id}",
            )
          }

          val hasMeta = ageText != null ||
            level.status != null ||
            level.pulledBeforeTouch == true
          if (hasMeta) {
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              if (ageText != null) {
                BookmapTagChip(text = "${stringResource(R.string.of_liq_age)}: $ageText")
              }
              level.status?.let { st ->
                BookmapTagChip(text = stringResource(st.labelRes))
              }
              if (level.pulledBeforeTouch == true) {
                BookmapTagChip(
                  text = stringResource(R.string.of_bm_pulled_before_touch_tag),
                  emphasizeWarning = true,
                )
              }
            }
          }

          level.notes?.trim()?.takeIf { it.isNotEmpty() }?.let { note ->
            Text(
              text = note,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun BookmapTagChip(
  text: String,
  emphasizeWarning: Boolean = false,
) {
  Surface(
    color = if (emphasizeWarning) {
      MaterialTheme.colorScheme.tertiaryContainer
    } else {
      MaterialTheme.colorScheme.surfaceContainerHigh
    },
    shape = RoundedCornerShape(6.dp),
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
      color = if (emphasizeWarning) {
        MaterialTheme.colorScheme.onTertiaryContainer
      } else {
        MaterialTheme.colorScheme.onSurface
      },
      modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
    )
  }
}

@Composable
private fun BookmapEventsTimelineCard(
  entries: List<BookEventTimelineEntry>,
  eventCount: Int,
  buyColor: Color,
  sellColor: Color,
  onAddEvent: () -> Unit,
  onEditEvent: (String) -> Unit,
) {
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("of_bm_events_card"),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    shape = MaterialTheme.shapes.small,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Text(
            text = stringResource(R.string.of_bm_events_title),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = stringResource(
              R.string.of_bm_events_count,
              eventCount,
              MAX_BOOK_EVENTS_PER_TRADE,
            ),
            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Spacer(modifier = Modifier.width(8.dp))
        OutlinedButton(
          onClick = onAddEvent,
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
          modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .testTag("of_bm_add_event_button"),
        ) {
          Icon(
            imageVector = Icons.Outlined.Add,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(text = stringResource(R.string.of_bm_add_event))
        }
      }

      if (entries.isEmpty()) {
        Text(
          text = stringResource(R.string.of_bm_events_empty),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          entries.forEach { entry ->
            when (entry) {
              is BookEventTimelineEntry.TradeMarker -> {
                TradeTimeMarkerRow(
                  label = stringResource(
                    if (entry.isEntry) R.string.of_bm_marker_entry else R.string.of_bm_marker_exit,
                  ),
                  timeMillis = entry.timeMillis,
                  isEntry = entry.isEntry,
                )
              }
              is BookEventTimelineEntry.Event -> {
                BookEventRow(
                  item = entry.item,
                  event = entry.data,
                  buyColor = buyColor,
                  sellColor = sellColor,
                  onClick = { onEditEvent(entry.item.id) },
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun TradeTimeMarkerRow(
  label: String,
  timeMillis: Long,
  isEntry: Boolean,
) {
  val accent = if (isEntry) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
  val container = if (isEntry) {
    MaterialTheme.colorScheme.primaryContainer
  } else {
    MaterialTheme.colorScheme.tertiaryContainer
  }
  val timeText = remember(timeMillis) {
    "${TradeSessionClassifier.formatDateTimeCompactInZone(timeMillis, KARACHI_ZONE_ID)} PKT"
  }

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 2.dp)
      .testTag(if (isEntry) "of_bm_timeline_entry_marker" else "of_bm_timeline_exit_marker"),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    HorizontalDivider(
      modifier = Modifier.weight(1f),
      color = accent.copy(alpha = 0.45f),
    )
    Surface(
      color = container,
      shape = RoundedCornerShape(999.dp),
      border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        Icon(
          imageVector = if (isEntry) Icons.Outlined.Login else Icons.Outlined.Flag,
          contentDescription = null,
          tint = accent,
          modifier = Modifier.size(14.dp),
        )
        Text(
          text = "$label · $timeText",
          style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.SemiBold,
            fontFeatureSettings = "tnum",
          ),
          color = accent,
        )
      }
    }
    HorizontalDivider(
      modifier = Modifier.weight(1f),
      color = accent.copy(alpha = 0.45f),
    )
  }
}

@Composable
private fun BookEventRow(
  item: TradeFlowItem,
  event: BookEventData,
  buyColor: Color,
  sellColor: Color,
  onClick: () -> Unit,
) {
  val sideColor = when (event.side) {
    BookEventSide.BUY -> buyColor
    BookEventSide.SELL -> sellColor
    null -> MaterialTheme.colorScheme.onSurfaceVariant
  }
  val timeText = remember(event.timeMillis) {
    event.timeMillis?.let {
      TradeSessionClassifier.formatDateTimeCompactInZone(it, KARACHI_ZONE_ID)
    } ?: TradeCalculator.MISSING_DISPLAY
  }
  val typeLabel = event.eventType?.let { stringResource(it.labelRes) }
    ?: TradeCalculator.MISSING_DISPLAY
  val priceText = event.price?.let { TradeCalculator.formatAmount(it) }
    ?: TradeCalculator.MISSING_DISPLAY
  val sizeText = event.size?.let { s ->
    val compact = OrderFlowNumberParser.formatCompact(s)
    val unit = event.sizeUnit?.let { stringResource(it.labelRes) }
    if (unit != null) "$compact $unit" else compact
  } ?: TradeCalculator.MISSING_DISPLAY

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .clip(MaterialTheme.shapes.small)
      .clickable(onClick = onClick)
      .testTag("of_bm_event_row_${item.id}"),
    color = MaterialTheme.colorScheme.surfaceContainerLowest,
    shape = MaterialTheme.shapes.small,
    border = BorderStroke(1.dp, sideColor.copy(alpha = 0.35f)),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .defaultMinSize(minHeight = 48.dp)
        .padding(horizontal = 10.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      verticalAlignment = Alignment.Top,
    ) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(top = 4.dp),
      ) {
        Box(
          modifier = Modifier
            .size(10.dp)
            .clip(CircleShape)
            .background(sideColor),
        )
      }

      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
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
              text = typeLabel,
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f, fill = false),
            )
            event.side?.let { side ->
              Surface(
                color = sideColor.copy(alpha = 0.14f),
                shape = RoundedCornerShape(4.dp),
              ) {
                Text(
                  text = stringResource(side.labelRes),
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                  color = sideColor,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
              }
            }
          }
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = timeText,
            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "${stringResource(R.string.of_bm_event_price_label)}: $priceText",
            style = MaterialTheme.typography.bodySmall.copy(
              fontWeight = FontWeight.Medium,
              fontFeatureSettings = "tnum",
            ),
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "${stringResource(R.string.of_bm_event_size_label)}: $sizeText",
            style = MaterialTheme.typography.bodySmall.copy(
              fontWeight = FontWeight.Medium,
              fontFeatureSettings = "tnum",
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        event.note?.trim()?.takeIf { it.isNotEmpty() }?.let { note ->
          Text(
            text = note,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AddEditBookEventSheet(
  editingItemId: String?,
  initialEvent: BookEventData,
  tradeDateMillis: Long,
  entryTimeMillis: Long?,
  onDismiss: () -> Unit,
  onSave: (BookEventData) -> Unit,
  onDelete: (() -> Unit)?,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  var timeMillis by rememberSaveable(editingItemId) { mutableStateOf(initialEvent.timeMillis) }
  var eventType by rememberSaveable(editingItemId) { mutableStateOf(initialEvent.eventType) }
  var side by rememberSaveable(editingItemId) { mutableStateOf(initialEvent.side) }
  var priceText by rememberSaveable(editingItemId) {
    mutableStateOf(OrderFlowNumberParser.formatRawEditable(initialEvent.price))
  }
  var sizeText by rememberSaveable(editingItemId) {
    mutableStateOf(OrderFlowNumberParser.formatRawEditable(initialEvent.size))
  }
  var sizeUnit by rememberSaveable(editingItemId) { mutableStateOf(initialEvent.sizeUnit) }
  var note by rememberSaveable(editingItemId) { mutableStateOf(initialEvent.note.orEmpty()) }

  var showParseErrors by rememberSaveable { mutableStateOf(false) }
  var showValidationError by rememberSaveable { mutableStateOf(false) }
  var showTimePicker by rememberSaveable { mutableStateOf(false) }

  val priceParse = remember(priceText) { OrderFlowNumberParser.parse(priceText) }
  val sizeParse = remember(sizeText) { OrderFlowNumberParser.parse(sizeText) }
  val hasParseError = priceParse is OrderFlowNumberParser.ParseResult.Invalid ||
    sizeParse is OrderFlowNumberParser.ParseResult.Invalid

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 8.dp)
        .testTag("of_bm_event_sheet"),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = stringResource(
            if (editingItemId == null) R.string.of_bm_add_event_title else R.string.of_bm_edit_event_title,
          ),
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
          color = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.weight(1f),
        )
        if (onDelete != null) {
          IconButton(
            onClick = onDelete,
            modifier = Modifier.testTag("of_bm_delete_event_button"),
          ) {
            Icon(
              imageVector = Icons.Outlined.DeleteOutline,
              contentDescription = stringResource(R.string.action_delete),
              tint = MaterialTheme.colorScheme.error,
            )
          }
        }
      }

      // Time (Asia/Karachi)
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .clip(MaterialTheme.shapes.small)
          .clickable { showTimePicker = true }
          .testTag("of_bm_event_time_row"),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .padding(start = 12.dp, end = if (timeMillis != null) 4.dp else 12.dp, top = 8.dp, bottom = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = Icons.Outlined.Schedule,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = stringResource(R.string.of_bm_event_time_label),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = timeMillis?.let {
                "${TradeSessionClassifier.formatDateTimeCompactInZone(it, KARACHI_ZONE_ID)} PKT"
              } ?: stringResource(R.string.trade_time_not_set),
              style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
          if (timeMillis != null) {
            IconButton(onClick = { timeMillis = null }) {
              Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = stringResource(R.string.trade_clear_entry_time_cd),
              )
            }
          } else {
            Text(
              text = stringResource(R.string.of_bm_event_time_pick),
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }

      // Event type chips
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = stringResource(R.string.of_bm_event_type_label),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          BookEventType.entries.forEach { option ->
            val selected = eventType == option
            FilterChip(
              selected = selected,
              onClick = {
                eventType = if (selected) null else option
                showValidationError = false
              },
              label = { Text(text = stringResource(option.labelRes)) },
              modifier = Modifier.testTag("of_bm_event_type_${option.name.lowercase()}"),
            )
          }
        }
      }

      // Side selector (Not set / Buy / Sell)
      val sideOptions = remember {
        listOf<Pair<BookEventSide?, Int>>(
          null to R.string.order_flow_bool_unset,
          BookEventSide.BUY to BookEventSide.BUY.labelRes,
          BookEventSide.SELL to BookEventSide.SELL.labelRes,
        )
      }
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = stringResource(R.string.of_bm_event_side_label),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        SingleChoiceSegmentedButtonRow(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("of_bm_event_side_selector"),
        ) {
          sideOptions.forEachIndexed { index, (option, labelRes) ->
            SegmentedButton(
              selected = side == option,
              onClick = { side = option },
              shape = SegmentedButtonDefaults.itemShape(
                index = index,
                count = sideOptions.size,
              ),
              label = {
                Text(
                  text = stringResource(labelRes),
                  maxLines = 1,
                  softWrap = false,
                  overflow = TextOverflow.Ellipsis,
                )
              },
            )
          }
        }
      }

      // Price & Size
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        FlowNumericTextField(
          value = priceText,
          onValueChange = {
            priceText = it
            showValidationError = false
          },
          label = stringResource(R.string.of_bm_event_price_label),
          placeholder = stringResource(R.string.of_liq_price_hint),
          parseResult = priceParse,
          forceShowError = showParseErrors,
          modifier = Modifier
            .weight(1f)
            .testTag("of_bm_event_price_input"),
        )
        FlowNumericTextField(
          value = sizeText,
          onValueChange = { sizeText = it },
          label = stringResource(R.string.of_bm_event_size_label),
          placeholder = stringResource(R.string.of_fp_number_hint),
          parseResult = sizeParse,
          forceShowError = showParseErrors,
          modifier = Modifier
            .weight(1f)
            .testTag("of_bm_event_size_input"),
        )
      }

      // Size unit chips
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = stringResource(R.string.of_bm_event_size_unit_label),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          LiquiditySizeUnit.entries.forEach { option ->
            val selected = sizeUnit == option
            FilterChip(
              selected = selected,
              onClick = { sizeUnit = if (selected) null else option },
              label = { Text(text = stringResource(option.labelRes)) },
            )
          }
        }
      }

      // Note
      OutlinedTextField(
        value = note,
        onValueChange = {
          note = it
          showValidationError = false
        },
        label = { Text(text = stringResource(R.string.of_bm_event_note_label)) },
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 76.dp)
          .testTag("of_bm_event_note_input"),
      )

      if (showValidationError) {
        Text(
          text = stringResource(R.string.of_bm_event_validation_required),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.error,
        )
      }

      // Bottom buttons
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 4.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (onDelete != null) {
          OutlinedButton(
            onClick = onDelete,
            colors = ButtonDefaults.outlinedButtonColors(
              contentColor = MaterialTheme.colorScheme.error,
            ),
            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
          ) {
            Text(text = stringResource(R.string.action_delete))
          }
        }
        Spacer(modifier = Modifier.weight(1f))
        TextButton(
          onClick = onDismiss,
          modifier = Modifier.defaultMinSize(minHeight = 48.dp),
        ) {
          Text(text = stringResource(R.string.action_cancel))
        }
        Button(
          onClick = {
            if (hasParseError) {
              showParseErrors = true
              return@Button
            }
            val parsedPrice = (priceParse as? OrderFlowNumberParser.ParseResult.Valid)?.value
            val parsedSize = (sizeParse as? OrderFlowNumberParser.ParseResult.Valid)?.value
            val cleanNote = note.trim().ifEmpty { null }
            val candidate = BookEventData(
              timeMillis = timeMillis,
              eventType = eventType,
              side = side,
              price = parsedPrice,
              size = parsedSize,
              sizeUnit = sizeUnit,
              note = cleanNote,
            )
            if (!candidate.hasAnyData()) {
              showValidationError = true
              return@Button
            }
            onSave(candidate)
          },
          modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .testTag("of_bm_save_event_button"),
        ) {
          Text(text = stringResource(R.string.new_entry_save))
        }
      }
    }
  }

  if (showTimePicker) {
    val defaultInitial = timeMillis
      ?: entryTimeMillis
      ?: defaultMillisForZoneDate(tradeDateMillis, KARACHI_ZONE_ID)
    ChartZoneDateTimePickerDialog(
      title = stringResource(R.string.of_bm_event_time_label),
      timezoneId = KARACHI_ZONE_ID,
      initialMillis = defaultInitial,
      onDismiss = { showTimePicker = false },
      onConfirm = { picked ->
        showTimePicker = false
        timeMillis = picked
        showValidationError = false
      },
    )
  }
}
