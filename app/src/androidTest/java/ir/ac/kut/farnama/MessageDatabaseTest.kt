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

class MessageDatabaseTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val db = Room.inMemoryDatabaseBuilder(context, RequestDatabase::class.java).build()
    private val dao = db.messages()
    private val repository = MessageRepository(dao)

    @After fun close() = db.close()

    @Test fun repeatedDeliveryPreservesReadStatus() = runBlocking {
        repository.receive("1", "sender", "subject", "body", 42)
        assertEquals(1, dao.unreadCount().first())
        repository.markRead(dao.observe().first().single().id)
        repository.receive("1", "sender", "subject", "body", 42)
        assertEquals(0, dao.unreadCount().first())
        assertEquals(1, dao.observe().first().size)
    }

    @Test fun onlyQueuedMessagesCanBeCancelled() = runBlocking {
        repository.queue("a", " contact ", "subject", "body")
        assertEquals("contact", dao.pending().single().contact)
        assertEquals(0, dao.unreadCount().first())
        dao.markSent("a")
        assertEquals(0, dao.cancel("a"))
        repository.queue("b", "contact", "subject", "body")
        repository.cancel("b")
        assertTrue(dao.pending().isEmpty())
        assertEquals(MessageState.SENT, dao.observe().first().single().state)
    }
}
