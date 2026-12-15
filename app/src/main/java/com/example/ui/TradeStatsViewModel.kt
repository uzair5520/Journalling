package com.example.ui

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.TradeRepository
import com.example.model.SessionFilterOption
import com.example.model.TradeDirection
import com.example.model.TradeStatsCalculator
import com.example.model.TradeStatsFilterState
import com.example.model.TradeStatsPeriod
import com.example.model.TradeStatsSnapshot
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext

@Immutable
data class TradeStatsUiState(
  val isLoading: Boolean = true,
  val appliedFilterState: TradeStatsFilterState = TradeStatsFilterState(),
  val snapshot: TradeStatsSnapshot = TradeStatsSnapshot(),
)

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class TradeStatsViewModel(
  repository: TradeRepository,
  private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {

  private val _filterState = MutableStateFlow(TradeStatsFilterState())
  val filterState: StateFlow<TradeStatsFilterState> = _filterState.asStateFlow()

  private var isInitialFilterEmission = true
  private val debouncedFilters = _filterState.debounce {
    if (isInitialFilterEmission) {
      isInitialFilterEmission = false
      0L
    } else {
      FILTER_DEBOUNCE_MS
    }
  }

  val uiState: StateFlow<TradeStatsUiState> = combine(
    repository.activeTrades,
    repository.activeClosedTradeObservations,
    debouncedFilters,
  ) { trades, observations, filters ->
    Triple(trades, observations, filters)
  }
    .mapLatest { (trades, observations, filters) ->
      val snapshot = withContext(defaultDispatcher) {
        TradeStatsCalculator.compute(
          allTrades = trades,
          allObservations = observations,
          filterState = filters,
        )
      }
      TradeStatsUiState(
        isLoading = false,
        appliedFilterState = filters,
        snapshot = snapshot,
      )
    }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000L),
      initialValue = TradeStatsUiState(isLoading = true),
    )

  fun selectPeriod(period: TradeStatsPeriod) {
    _filterState.update { current ->
      if (period == TradeStatsPeriod.CUSTOM) {
        current.copy(period = TradeStatsPeriod.CUSTOM)
      } else {
        current.copy(
          period = period,
          customFromMillis = null,
          customToMillis = null,
        )
      }
    }
  }

  fun setCustomDateRange(fromMillis: Long?, toMillis: Long?) {
    _filterState.update { current ->
      if (fromMillis == null && toMillis == null) {
        current.copy(
          period = TradeStatsPeriod.ALL,
          customFromMillis = null,
          customToMillis = null,
        )
      } else {
        current.copy(
          period = TradeStatsPeriod.CUSTOM,
          customFromMillis = fromMillis,
          customToMillis = toMillis,
        )
      }
    }
  }

  fun selectInstrument(instrument: String?) {
    _filterState.update { current ->
      current.copy(instrument = instrument?.trim()?.ifEmpty { null })
    }
  }

  fun selectSession(session: SessionFilterOption) {
    _filterState.update { current ->
      current.copy(session = session)
    }
  }

  fun selectDirection(direction: TradeDirection?) {
    _filterState.update { current ->
      current.copy(direction = direction)
    }
  }

  fun selectStrategy(strategy: String?) {
    _filterState.update { current ->
      current.copy(strategy = strategy?.trim()?.ifEmpty { null })
    }
  }

  fun selectSetup(setup: String?) {
    _filterState.update { current ->
      current.copy(setup = setup?.trim()?.ifEmpty { null })
    }
  }

  fun resetFilters() {
    _filterState.value = TradeStatsFilterState()
  }

  object Factory {
    fun create(repository: TradeRepository): ViewModelProvider.Factory =
      object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
          return TradeStatsViewModel(repository = repository) as T
        }
      }
  }

  companion object {
    private const val FILTER_DEBOUNCE_MS = 150L
  }
}
