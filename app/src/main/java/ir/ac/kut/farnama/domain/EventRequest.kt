package ir.ac.kut.farnama.domain

internal data class RequestConfirmation(val note: String, val confirmedAt: Long)

internal data class EventRequest(
    val id: String,
    val title: String,
    val organizer: String,
    val description: String,
    val startDate: String,
    val startTime: String,
    val endDate: String,
    val endTime: String,
    val venue: String,
    val cost: String,
    val people: List<EventPerson>,
    val needs: EventNeeds,
    val confirmation: RequestConfirmation? = null,
    val reviews: List<ReviewDecision> = emptyList(),
    val poster: String? = null
)

internal data class EventPerson(
    val id: String = java.util.UUID.randomUUID().toString(),
    val firstName: String = "",
    val lastName: String = "",
    val generalRole: String = "",
    val eventRole: String = "",
    val title: String = "",
    val phone: String = ""
) : java.io.Serializable {
    fun hasRequiredFields() = firstName.isNotBlank() && lastName.isNotBlank() &&
        eventRole.isNotBlank() && phone.isNotBlank()

    fun isBlank() = listOf(firstName, lastName, generalRole, eventRole, title, phone)
        .all { it.isBlank() }
}

internal data class EventNeeds(
    val selected: Set<String> = emptySet(),
    val details: Map<String, String> = emptyMap()
) : java.io.Serializable

internal data class EventSchedule(
    val startDate: String, val startTime: String, val endDate: String, val endTime: String
) {
    val complete: Boolean get() = startDate.isNotBlank() && startTime.isNotBlank() &&
        endDate.isNotBlank() && endTime.isNotBlank()
}

internal fun firstIncompleteStep(
    schedule: EventSchedule, organizer: String, title: String, people: List<EventPerson>, needs: EventNeeds
): Int? = when {
    organizer.isBlank() || title.isBlank() || !schedule.complete -> 0
    people.isEmpty() || people.any { !it.hasRequiredFields() } -> 1
    !needs.hasPublicity() -> 2
    else -> null
}
