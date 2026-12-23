package ir.ac.kut.farnama

import ir.ac.kut.farnama.domain.*
import ir.ac.kut.farnama.data.*

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Test

class RequestDatabaseTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val db = Room.inMemoryDatabaseBuilder(context, RequestDatabase::class.java).build()
    private val repository = RequestRepository(db, PosterFiles(context))
    private val draft = EventRequest(
        "sample", "عنوان", "انجمن", "شرح", "۱۴۰۵/۰۱/۰۱", "۰۹:۰۰", "۱۴۰۵/۰۱/۰۱", "۱۰:۰۰",
        "دانشگاه", "200", listOf(EventPerson(firstName = "الف"), EventPerson(firstName = "ب")),
        EventNeeds(setOf("فضاسازی/میز"), mapOf("تعداد میز" to "۳"))
    )

    @After fun close() = db.close()

    @Test fun startsEmptyAndReplacesRelatedRows() = runBlocking {
        assertTrue(repository.requests.first().isEmpty())
        repository.saveDraft(draft, false)
        assertEquals(draft, repository.requests.first().single())
        val changed = draft.copy(people = draft.people.take(1), needs = EventNeeds())
        repository.saveDraft(changed, true)
        assertEquals(changed, repository.requests.first().single())
        repository.delete(draft.id)
        assertTrue(repository.requests.first().isEmpty())
        repository.saveDraft(draft, false)
        assertEquals(draft, repository.requests.first().single())
    }

    @Test fun confirmationLocksDraft() = runBlocking {
        repository.saveDraft(draft, false)
        val confirmation = RequestConfirmation("یادداشت", 123L)
        repository.confirm(draft.id, confirmation)
        assertTrue(runCatching { repository.delete(draft.id) }.isFailure)
        assertTrue(runCatching { repository.saveDraft(draft, true) }.isFailure)
        assertEquals(draft.copy(confirmation = confirmation), repository.requests.first().single())
    }
}
