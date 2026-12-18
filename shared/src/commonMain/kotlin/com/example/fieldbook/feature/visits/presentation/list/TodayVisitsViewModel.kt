package com.example.fieldbook.feature.visits.presentation.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.fieldbook.core.ui.UiState
import com.example.fieldbook.core.util.dayRangeOf
import com.example.fieldbook.feature.visits.domain.model.Visit
import com.example.fieldbook.feature.visits.domain.repository.VisitRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

data class TodayVisitsContent(
    val visits: List<Visit>,
    val waitingCount: Int,
    val simulateOffline: Boolean,
    /** Ticks every second so "retrying in Ns" counts down. */
    val now: Instant,
)

@OptIn(ExperimentalCoroutinesApi::class)
class TodayVisitsViewModel(
    private val repository: VisitRepository,
    private val clock: Clock,
) : ViewModel() {

    private val ticker = flow {
        while (true) {
            emit(clock.now())
            delay(1.seconds)
        }
    }.shareIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), replay = 1)

    // Re-queries when the local date changes (e.g. the app is open past midnight).
    private val todaysVisits = ticker
        .map { dayRangeOf(it) }
        .distinctUntilChanged()
        .flatMapLatest { range -> repository.observeVisits(range.start, range.end) }

    val state: StateFlow<UiState<TodayVisitsContent>> = combine(
        todaysVisits,
        repository.observeWaitingCount(),
        repository.simulateOffline,
        ticker,
    ) { visits, waiting, offline, now ->
        UiState.Success(TodayVisitsContent(visits, waiting, offline, now)) as UiState<TodayVisitsContent>
    }
        .catch { emit(UiState.Error(it.message)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    fun syncNow() = repository.syncNow()

    fun setSimulateOffline(enabled: Boolean) = repository.setSimulateOffline(enabled)
}
