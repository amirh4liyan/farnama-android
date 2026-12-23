package ir.ac.kut.farnama.ui.events

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ir.ac.kut.farnama.domain.EventRequest
import ir.ac.kut.farnama.domain.upcomingEvents
import kotlinx.coroutines.flow.*

internal data class UpcomingEventsUiState(
    val events: List<EventRequest> = emptyList(),
    val loading: Boolean = false,
    val failed: Boolean = false
)

internal class UpcomingEventsViewModel(
    requests: Flow<List<EventRequest>>,
    minutes: Flow<String>
) : ViewModel() {
    private val reload = MutableStateFlow(0)
    private val loading = UpcomingEventsUiState(loading = true)
    val state = reload.transform {
        emit(loading)
        emitAll(combine(requests, minutes) { rows, now ->
            UpcomingEventsUiState(upcomingEvents(rows, now))
        }.catch { emit(UpcomingEventsUiState(failed = true)) })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), loading)

    fun retry() { reload.value++ }
}
