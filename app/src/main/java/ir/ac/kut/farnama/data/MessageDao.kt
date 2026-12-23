package ir.ac.kut.farnama.data

import androidx.room.*
import ir.ac.kut.farnama.domain.MessageState
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "messages")
internal data class MessageRow(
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
    fun observe(): Flow<List<MessageRow>>

    @Query("SELECT COUNT(*) FROM messages WHERE state = 'INBOX' AND unread = 1")
    fun unreadCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(message: MessageRow)

    @Query("UPDATE messages SET unread = 0 WHERE id = :id AND state = 'INBOX'")
    suspend fun markRead(id: String)

    @Query("SELECT * FROM messages WHERE state = 'QUEUED' ORDER BY timestamp ASC")
    suspend fun pending(): List<MessageRow>

    @Query("UPDATE messages SET state = 'SENT' WHERE id = :id AND state = 'QUEUED'")
    suspend fun markSent(id: String)

    @Query("DELETE FROM messages WHERE id = :id AND state = 'QUEUED'")
    suspend fun cancel(id: String): Int
}
