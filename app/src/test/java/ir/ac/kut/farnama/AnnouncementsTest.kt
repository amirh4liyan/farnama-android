package ir.ac.kut.farnama

import ir.ac.kut.farnama.domain.*

import org.junit.Assert.assertEquals
import org.junit.Test

class AnnouncementsTest {
    private val event = EventRequest("1", "عنوان", "", "", "۱۴۰۵/۰۱/۰۲", "۱۰:۳۰", "", "", "", "",
        emptyList(), EventNeeds(), RequestConfirmation("", 1), (2..5).map { ReviewDecision(it, true, "") })

    @Test fun onlyFullyApprovedFutureEventsAppear() {
        val requests = listOf(event, event.copy(confirmation = null), event.copy(reviews = event.reviews.dropLast(1)),
            event.copy(reviews = listOf(ReviewDecision(2, false, ""))),
            event.copy(startDate = ""), event.copy(startTime = "۱۰:۲۹"))
        assertEquals(listOf(event), upcomingEvents(requests, "140501021030"))
    }

    @Test fun sortByDateAndTimeIncludingUndatedTimes() {
        val later = event.copy(startDate = "1405/01/03", startTime = "08:00")
        val today = event.copy(startTime = "")
        assertEquals(listOf(event, today, later), upcomingEvents(listOf(later, today, event), "۱۴۰۵۰۱۰۲۰۹۰۰"))
        assertEquals(listOf(later), upcomingEvents(listOf(later, today, event), "140501030000"))
    }
}
