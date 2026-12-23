package ir.ac.kut.farnama.data

import ir.ac.kut.farnama.domain.*
import java.util.UUID
import kotlinx.coroutines.flow.map

internal class MessageRepository(private val dao: MessageDao) : MessageStore {
    override val messages = dao.observe().map { rows ->
        rows.map { Message(it.id, it.contact, it.subject, it.body, it.timestamp, it.state, it.unread, it.systemNotice) }
    }
    override val unreadCount = dao.unreadCount()
    override suspend fun queue(id: String, contact: String, subject: String, body: String) {
        require(contact.isNotBlank() && subject.isNotBlank() && body.isNotBlank())
        dao.insert(MessageRow(id, contact.trim(), subject.trim(), body.trim(), System.currentTimeMillis(),
            MessageState.QUEUED, unread = false))
    }

    // Incoming IDs are stable across retries, preserving read status on repeated delivery.
    suspend fun receive(id: String, sender: String, subject: String, body: String, timestamp: Long) {
        dao.insert(MessageRow("remote:$id", sender, subject, body, timestamp, MessageState.INBOX, unread = true))
    }

    suspend fun receipt(title: String) {
        dao.insert(MessageRow("receipt:${UUID.randomUUID()}", "فرنما", "تأیید درخواست ثبت شد",
            "تأیید شما برای «${title.ifBlank { "برنامه بدون عنوان" }}» روی این دستگاه ثبت شد. درخواست هنوز به دبیر انجمن ارسال نشده است.",
            System.currentTimeMillis(), MessageState.INBOX, unread = true, systemNotice = true))
    }

    override suspend fun markRead(id: String) = dao.markRead(id)
    override suspend fun cancel(id: String) { check(dao.cancel(id) == 1) }
}
