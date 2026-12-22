package ir.ac.kut.farnama

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import kotlinx.coroutines.flow.*

internal class RequestRepository(private val database: RequestDatabase) {
    private val dao = database.requests()
    val pendingCount = dao.pendingCount()
    val requests = dao.observe().map { rows -> rows.map { it.toRequest() } }

    suspend fun saveDraft(request: EventRequest, editing: Boolean) = database.withTransaction {
        check(request.confirmation == null && !dao.confirmed(request.id))
        val row = with(request) {
            RequestRow(id, title, organizer, description, startDate, startTime, endDate, endTime,
                venue, cost, System.currentTimeMillis(), poster)
        }
        if (editing) {
            check(dao.update(row) == 1)
            dao.clearPeople(row.id)
            dao.clearFacilities(row.id)
        } else {
            dao.insert(row)
        }
        dao.insertPeople(request.people.mapIndexed { index, person -> PersonRow(row.id, index, person) })
        val needs = request.needs.selectedOnly()
        // A null value represents a checkbox, while detail fields store their entered text.
        dao.insertFacilities(needs.selected.map { FacilityRow(row.id, it, null) } +
            needs.details.map { (name, value) -> FacilityRow(row.id, name, value) })
    }

    suspend fun confirm(id: String, confirmation: RequestConfirmation) = database.withTransaction {
        dao.confirm(ConfirmationRow(id, confirmation))
        MessageRepository(database.messages()).receipt(dao.title(id))
    }

    // Only the future reviewer integration supplies decisions. Applicants cannot advance these stages.
    suspend fun recordReview(id: String, decision: ReviewDecision) = database.withTransaction {
        val workflow = RequestWorkflow(dao.confirmed(id), dao.reviews(id).map { it.decision })
        check(workflow.canRecord(decision.stage))
        dao.insertReview(ReviewRow(id, decision))
    }

    suspend fun delete(id: String) {
        check(dao.delete(id) == 1)
    }
}

internal data class RequestListState(
    val requests: List<EventRequest> = emptyList(),
    val loading: Boolean = false,
    val failed: Boolean = false
)

internal class RequestsViewModel(application: Application) : AndroidViewModel(application) {
    private val database = RequestDatabase.get(application)
    private val repository = RequestRepository(database)
    private val posters = PosterFiles(application)
    val pendingCount = repository.pendingCount.catch { emit(0) }
    private val reload = MutableStateFlow(0)
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val state = reload.transformLatest {
        emit(RequestListState(loading = true))
        emitAll(repository.requests.map { RequestListState(it) }
            .catch { emit(RequestListState(failed = true)) })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), RequestListState(loading = true))

    fun retry() { reload.value++ }

    suspend fun save(request: EventRequest, editing: Boolean) {
        val confirmation = request.confirmation
        if (confirmation != null) {
            repository.confirm(request.id, confirmation)
            return
        }
        val old = database.requests().poster(request.id)
        posters.replace(old, request.poster) { repository.saveDraft(request, editing) }
    }

    suspend fun delete(id: String) {
        posters.replace(database.requests().poster(id), null) { repository.delete(id) }
    }
}
