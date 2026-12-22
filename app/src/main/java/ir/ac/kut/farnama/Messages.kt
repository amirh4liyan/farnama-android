package ir.ac.kut.farnama

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.*
import kotlinx.coroutines.flow.*
import java.util.UUID

internal enum class MessageState { INBOX, QUEUED, SENT }

@Entity(tableName = "messages")
internal data class Message(
    @PrimaryKey val id: String,
    val contact: String,
    val subject: String,
    val body: String,
    val timestamp: Long,
    val state: MessageState,
    val unread: Boolean,
    val systemNotice: Boolean = false
)

@Dao
internal interface MessageDao {
    @Query("SELECT * FROM messages ORDER BY timestamp DESC, id DESC")
    fun observe(): Flow<List<Message>>

    @Query("SELECT COUNT(*) FROM messages WHERE state = 'INBOX' AND unread = 1")
    fun unreadCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(message: Message)

    @Query("UPDATE messages SET unread = 0 WHERE id = :id AND state = 'INBOX'")
    suspend fun markRead(id: String)

    @Query("SELECT * FROM messages WHERE state = 'QUEUED' ORDER BY timestamp ASC")
    suspend fun pending(): List<Message>

    @Query("UPDATE messages SET state = 'SENT' WHERE id = :id AND state = 'QUEUED'")
    suspend fun markSent(id: String)

    @Query("DELETE FROM messages WHERE id = :id AND state = 'QUEUED'")
    suspend fun cancel(id: String): Int
}

internal class MessageRepository(private val dao: MessageDao) {
    val messages = dao.observe()
    val unreadCount = dao.unreadCount()
    suspend fun queue(id: String, contact: String, subject: String, body: String) {
        require(contact.isNotBlank() && subject.isNotBlank() && body.isNotBlank())
        dao.insert(Message(id, contact.trim(), subject.trim(), body.trim(), System.currentTimeMillis(),
            MessageState.QUEUED, unread = false))
    }

    // Incoming IDs are stable across retries, preserving read status on repeated delivery.
    suspend fun receive(id: String, sender: String, subject: String, body: String, timestamp: Long) {
        dao.insert(Message("remote:$id", sender, subject, body, timestamp, MessageState.INBOX, unread = true))
    }

    suspend fun receipt(title: String) {
        dao.insert(Message("receipt:${UUID.randomUUID()}", "فرنما", "تأیید درخواست ثبت شد",
            "تأیید شما برای «${title.ifBlank { "برنامه بدون عنوان" }}» روی این دستگاه ثبت شد. درخواست هنوز به دبیر انجمن ارسال نشده است.",
            System.currentTimeMillis(), MessageState.INBOX, unread = true, systemNotice = true))
    }

    suspend fun markRead(id: String) = dao.markRead(id)
    suspend fun cancel(id: String) { check(dao.cancel(id) == 1) }
}

internal data class Mailbox(val items: List<Message> = emptyList(), val loading: Boolean = false,
                            val failed: Boolean = false)

internal class MessagesViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = MessageRepository(RequestDatabase.get(application).messages())
    val unreadCount = repository.unreadCount.catch { emit(0) }
    val mailbox = repository.messages.map { Mailbox(it) }
        .catch { emit(Mailbox(failed = true)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Mailbox(loading = true))

    suspend fun queue(id: String, contact: String, subject: String, body: String) =
        repository.queue(id, contact, subject, body)
    suspend fun markRead(id: String) = repository.markRead(id)
    suspend fun cancel(id: String) = repository.cancel(id)
}
