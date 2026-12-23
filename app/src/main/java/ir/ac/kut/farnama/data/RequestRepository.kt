package ir.ac.kut.farnama.data

import androidx.room.withTransaction
import ir.ac.kut.farnama.domain.*
import kotlinx.coroutines.flow.*

internal class RequestRepository(
    private val database: RequestDatabase,
    private val posters: PosterFiles
) : RequestStore {
    private val dao = database.requests()
    override val pendingCount = dao.pendingCount()
    override val requests = dao.observe().map { rows -> rows.map { it.toRequest() } }

    override suspend fun saveDraft(request: EventRequest, editing: Boolean) {
        posters.replace(dao.poster(request.id), request.poster) { writeDraft(request, editing) }
    }

    private suspend fun writeDraft(request: EventRequest, editing: Boolean) = database.withTransaction {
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

    override suspend fun confirm(id: String, confirmation: RequestConfirmation) = database.withTransaction {
        dao.confirm(ConfirmationRow(id, confirmation))
        MessageRepository(database.messages()).receipt(dao.title(id))
    }

    // Only the future reviewer integration supplies decisions. Applicants cannot advance these stages.
    suspend fun recordReview(id: String, decision: ReviewDecision) = database.withTransaction {
        val workflow = RequestWorkflow(dao.confirmed(id), dao.reviews(id).map { it.decision })
        check(workflow.canRecord(decision.stage))
        dao.insertReview(ReviewRow(id, decision))
    }

    override suspend fun delete(id: String) {
        posters.replace(dao.poster(id), null) { check(dao.delete(id) == 1) }
    }
}
