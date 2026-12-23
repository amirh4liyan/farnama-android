package ir.ac.kut.farnama.ui.messages

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ir.ac.kut.farnama.domain.Message
import ir.ac.kut.farnama.domain.MessageState
import ir.ac.kut.farnama.domain.MessageStore
import java.io.Serializable
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

internal data class MessageDraft(
    val id: String = UUID.randomUUID().toString(),
    val contact: String = "",
    val subject: String = "",
    val body: String = ""
) : Serializable {
    val complete get() = contact.isNotBlank() && subject.isNotBlank() && body.isNotBlank()
}

internal data class MailSession(
    val outgoing: Boolean = false,
    val selectedId: String? = null,
    val draft: MessageDraft? = null
) : Serializable

internal enum class MailError { READ, WRITE }

internal data class MessagesUiState(
    val session: MailSession,
    val inbox: List<Message> = emptyList(),
    val outbox: List<Message> = emptyList(),
    val loading: Boolean = true,
    val failed: Boolean = false,
    val busy: Boolean = false,
    val error: MailError? = null
) {
    val selected get() = (if (session.outgoing) outbox else inbox).find { it.id == session.selectedId }
}

internal sealed interface MailAction {
    data class Open(val id: String) : MailAction
    data class SwitchTab(val outgoing: Boolean) : MailAction
    data class Edit(val draft: MessageDraft) : MailAction
    data object Compose : MailAction
    data object Queue : MailAction
    data object Cancel : MailAction
    data object Back : MailAction
    data object ErrorShown : MailAction
}

internal class MessagesViewModel(
    private val repository: MessageStore,
    private val saved: SavedStateHandle,
    initialOutgoing: Boolean = false,
    startComposing: Boolean = false
) : ViewModel() {
    private val current = MutableStateFlow(MessagesUiState(
        saved["mail"] ?: MailSession(initialOutgoing, draft = if (startComposing) MessageDraft() else null)
    ))
    val state = current.asStateFlow()

    init {
        viewModelScope.launch {
            repository.messages.catch { current.update { it.copy(loading = false, failed = true) } }
                .collect { messages ->
                    val (inbox, outbox) = messages.partition { it.state == MessageState.INBOX }
                    val previous = state.value.selected
                    current.update { it.copy(inbox = inbox, outbox = outbox, loading = false) }
                    val selection = state.value.selected
                    if (selection == null && state.value.session.selectedId != null) {
                        change(state.value.session.copy(selectedId = null))
                    } else if (previous == null && selection != null) {
                        markRead(selection)
                    }
                }
        }
    }

    private fun change(session: MailSession) {
        saved["mail"] = session
        current.update { it.copy(session = session) }
    }

    fun onAction(action: MailAction) {
        val ui = state.value
        val session = ui.session
        if (ui.busy && action != MailAction.ErrorShown) return
        when (action) {
            is MailAction.SwitchTab -> change(MailSession(outgoing = action.outgoing))
            is MailAction.Open -> {
                change(session.copy(selectedId = action.id))
                state.value.selected?.let(::markRead)
            }
            MailAction.Compose -> {
                val reply = ui.selected
                if (reply != null && (reply.systemNotice || reply.state != MessageState.INBOX)) return
                change(session.copy(draft = MessageDraft(
                    contact = reply?.contact.orEmpty(),
                    subject = reply?.let { "پاسخ: ${it.subject}" }.orEmpty()
                )))
            }
            is MailAction.Edit -> if (session.draft?.id == action.draft.id) {
                change(session.copy(draft = action.draft))
            }
            MailAction.Back -> change(
                if (session.draft != null) session.copy(draft = null) else session.copy(selectedId = null)
            )
            MailAction.Queue -> {
                val draft = session.draft?.takeIf { it.complete } ?: return
                write {
                    repository.queue(draft.id, draft.contact, draft.subject, draft.body)
                    change(MailSession(outgoing = true))
                }
            }
            MailAction.Cancel -> {
                val message = ui.selected?.takeIf { it.state == MessageState.QUEUED } ?: return
                write {
                    repository.cancel(message.id)
                    change(session.copy(selectedId = null))
                }
            }
            MailAction.ErrorShown -> current.update { it.copy(error = null) }
        }
    }

    private fun markRead(message: Message) {
        if (!message.unread) return
        viewModelScope.launch {
            try {
                repository.markRead(message.id)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                current.update { it.copy(error = MailError.READ) }
            }
        }
    }

    private fun write(block: suspend () -> Unit) {
        current.update { it.copy(busy = true) }
        viewModelScope.launch {
            try {
                block()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                current.update { it.copy(error = MailError.WRITE) }
            } finally {
                current.update { it.copy(busy = false) }
            }
        }
    }
}
