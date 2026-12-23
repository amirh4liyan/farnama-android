package ir.ac.kut.farnama.ui.requests

import ir.ac.kut.farnama.domain.*
import java.io.Serializable
import java.util.UUID

internal data class RequestDraft(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val organizer: String = "",
    val description: String = "",
    val startDate: String = "",
    val startTime: String = "",
    val selectedEndDate: String? = null,
    val endTime: String = "",
    val venue: String = "",
    val cost: String = "",
    val people: List<EventPerson> = listOf(EventPerson()),
    val needs: EventNeeds = EventNeeds(),
    val poster: String? = null
) : Serializable {
    // Until explicitly picked, the end date tracks changes to the start date.
    val endDate get() = selectedEndDate ?: startDate
    val schedule get() = EventSchedule(startDate, startTime, endDate, endTime)
    val incompleteStep get() = firstIncompleteStep(schedule, organizer, title, people, needs)

    fun addPerson() = copy(people = people + EventPerson())

    fun editPerson(person: EventPerson) = copy(
        people = people.map { if (it.id == person.id) person else it }
    )

    fun removePerson(id: String) = copy(people = people.filterNot { it.id == id })

    fun updateDetail(label: String, value: String) = copy(
        needs = needs.copy(details = needs.details + (label to value))
    )

    fun hasInput() = listOf(
        title, organizer, description, startDate, startTime, endDate, endTime, venue, cost
    ).any { it.isNotBlank() } || poster != null || people.any { !it.isBlank() } ||
        needs.selected.isNotEmpty() || needs.details.values.any { it.isNotBlank() }

    fun snapshot() = EventRequest(
        id, title.trim(), organizer, description.trim(), startDate, startTime, endDate,
        endTime, venue.trim(), cost, people.filterNot { it.isBlank() }, needs.selectedOnly(), poster = poster
    )

    companion object {
        fun from(request: EventRequest) = with(request) {
            RequestDraft(id, title, organizer, description, startDate, startTime,
                endDate.takeUnless { it.isBlank() || it == startDate },
                endTime, venue, cost, people, needs, poster)
        }
    }
}
