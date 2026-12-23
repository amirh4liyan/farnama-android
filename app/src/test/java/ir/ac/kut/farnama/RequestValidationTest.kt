package ir.ac.kut.farnama

import ir.ac.kut.farnama.domain.*

import org.junit.Assert.*
import org.junit.Test

class RequestValidationTest {
    private val organizer = "انجمن علمی کامپیوتر"
    private val schedule = EventSchedule("۱۴۰۵/۰۱/۱۵", "۰۹:۳۰", "۱۴۰۵/۰۱/۱۵", "۱۲:۰۰")
    private val person = EventPerson(firstName = "الف", lastName = "ب", eventRole = "ناظر", phone = "09123456789")
    private val publicity = EventNeeds(setOf("نحوه اطلاع‌رسانی/پوستر"))

    @Test fun organizerIsRequired() {
        assertEquals(0, firstIncompleteStep(schedule, "  ", "عنوان", listOf(person), publicity))
    }

    @Test fun eachScheduleValueIsRequired() {
        listOf(schedule.copy(startDate = ""), schedule.copy(startTime = " "),
            schedule.copy(endDate = ""), schedule.copy(endTime = "")).forEach {
            assertEquals(0, firstIncompleteStep(it, organizer, "عنوان", listOf(person), publicity))
        }
    }

    @Test fun stepsAreValidatedInOrder() {
        assertEquals(0, firstIncompleteStep(schedule, organizer, "   ", emptyList(), EventNeeds()))
        assertEquals(1, firstIncompleteStep(schedule, organizer, "عنوان", emptyList(), publicity))
        assertEquals(1, firstIncompleteStep(schedule, organizer, "عنوان", listOf(EventPerson()), publicity))
        assertEquals(2, firstIncompleteStep(schedule, organizer, "عنوان", listOf(person), EventNeeds(setOf("فضاسازی/میز"))))
        assertNull(firstIncompleteStep(schedule, organizer, "عنوان", listOf(person), publicity))
    }

    @Test fun everyPersonNeedsAllFourFields() {
        listOf(person.copy(firstName = ""), person.copy(lastName = " "),
            person.copy(phone = ""), person.copy(eventRole = "")).forEach {
            assertEquals(1, firstIncompleteStep(schedule, organizer, "عنوان", listOf(person, it), publicity))
        }
    }

    @Test fun onlyPublicityCheckboxesCount() {
        assertFalse(EventNeeds(setOf("فضاسازی/سایر")).hasPublicity())
        assertTrue(EventNeeds(setOf("نحوه اطلاع‌رسانی/سایر")).hasPublicity())
        assertTrue(EventNeeds(setOf("نحوه اطلاع‌رسانی/پیامک")).hasPublicity())
    }
}
