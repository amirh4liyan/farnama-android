package ir.ac.kut.farnama.domain

internal enum class MessageState { INBOX, QUEUED, SENT }

internal data class Message(
    val id: String,
    val contact: String,
    val subject: String,
    val body: String,
    val timestamp: Long,
    val state: MessageState,
    val unread: Boolean,
    val systemNotice: Boolean = false
)
