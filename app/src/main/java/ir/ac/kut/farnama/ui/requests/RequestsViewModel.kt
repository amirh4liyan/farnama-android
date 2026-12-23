package ir.ac.kut.farnama.ui.requests

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ir.ac.kut.farnama.domain.*
import java.io.Serializable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

internal data class RequestSession(
    val selectedId: String? = null,
    val draft: RequestDraft? = null
) : Serializable

internal data class RequestsUiState(
    val tasksOnly: Boolean,
    val session: RequestSession,
    val requests: List<EventRequest> = emptyList(),
    val loading: Boolean = true,
    val failed: Boolean = false,
    val saving: Boolean = false,
    val saveError: Boolean = false,
    val importing: Boolean = false,
    val importFailed: Boolean = false
) {
    val selected get() = requests.find { it.id == session.selectedId }
}

internal sealed interface RequestAction {
    data class Open(val id: String) : RequestAction
    data object Back : RequestAction
    data object New : RequestAction
    data object Edit : RequestAction
    data class Update(val change: RequestDraft.() -> RequestDraft) : RequestAction
    data class ImportPoster(val uri: String) : RequestAction
    data object RemovePoster : RequestAction
    data object Save : RequestAction
    data object Delete : RequestAction
    data class Confirm(val note: String) : RequestAction
    data object ClearError : RequestAction
    data object Retry : RequestAction
}

internal class RequestsViewModel(
    private val repository: RequestStore,
    private val posters: DraftPosters,
    private val saved: SavedStateHandle,
    tasksOnly: Boolean = false,
    startNew: Boolean = false
) : ViewModel() {
    private val current = MutableStateFlow(RequestsUiState(
        tasksOnly, saved["requests"] ?: RequestSession(draft = if (startNew) RequestDraft() else null)
    ))
    val state = current.asStateFlow()
    private var importVersion = 0

    // All transitions run on Main. Save only editor input and navigation, never Room results or jobs.
    private var ui: RequestsUiState
        get() = current.value
        set(value) {
            if (value.session != current.value.session) saved["requests"] = value.session
            current.value = value
        }

    init { observe() }

    private fun observe() {
        ui = ui.copy(loading = true, failed = false)
        viewModelScope.launch {
            repository.requests.catch { ui = ui.copy(loading = false, failed = true) }
                .collect { rows ->
                    val visible = if (ui.tasksOnly) rows.filter { it.confirmation == null } else rows
                    val next = ui.copy(requests = visible, loading = false)
                    val selected = next.selected
                    if (next.session.selectedId != null && (selected == null || selected.confirmation != null)) {
                        discardPoster(next.session.draft?.poster)
                        ui = next.copy(session = RequestSession(selected?.id), importing = false, importFailed = false)
                    } else {
                        ui = next
                    }
                }
        }
    }

    fun onAction(action: RequestAction) {
        if (ui.saving) return
        val session = ui.session
        val draft = session.draft
        val selected = ui.selected
        when (action) {
            RequestAction.Retry -> if (ui.failed) observe()
            RequestAction.ClearError -> ui = ui.copy(saveError = false)
            is RequestAction.Open -> if (ui.requests.any { it.id == action.id }) {
                ui = ui.copy(session = RequestSession(action.id))
            }
            RequestAction.Back -> {
                if (draft != null) discardPoster(draft.poster)
                ui = ui.copy(
                    session = if (draft == null) RequestSession() else session.copy(draft = null),
                    importing = false, importFailed = false, saveError = false
                )
            }
            RequestAction.New -> if (!ui.tasksOnly) {
                ui = ui.copy(session = RequestSession(draft = RequestDraft()))
            }
            RequestAction.Edit -> if (selected != null && selected.confirmation == null) {
                ui = ui.copy(session = session.copy(draft = RequestDraft.from(selected)))
            }
            is RequestAction.Update -> if (draft != null) {
                ui = ui.copy(session = session.copy(draft = action.change(draft)))
            }
            is RequestAction.ImportPoster -> if (draft != null && !ui.importing) importPoster(action.uri)
            RequestAction.RemovePoster -> if (draft != null && !ui.importing) replacePoster(null)
            RequestAction.Save -> {
                if (draft == null || draft.incompleteStep != null || ui.importing) return
                if (session.selectedId != null && selected?.id != draft.id) return
                persist {
                    repository.saveDraft(draft.snapshot(), editing = session.selectedId != null)
                    ui = ui.copy(session = session.copy(draft = null), importFailed = false)
                }
            }
            RequestAction.Delete -> if (selected != null && selected.confirmation == null) {
                persist {
                    repository.delete(selected.id)
                    ui = ui.copy(session = RequestSession())
                }
            }
            is RequestAction.Confirm -> if (selected != null && selected.confirmation == null) {
                persist {
                    repository.confirm(selected.id, RequestConfirmation(action.note.trim(), System.currentTimeMillis()))
                }
            }
        }
    }

    private fun persist(block: suspend () -> Unit) {
        ui = ui.copy(saving = true, saveError = false)
        viewModelScope.launch {
            try {
                block()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                ui = ui.copy(saveError = true)
            } finally {
                ui = ui.copy(saving = false)
            }
        }
    }

    private fun importPoster(uri: String) {
        // A discarded draft's decoder may finish after another import has started.
        val version = ++importVersion
        fun active() = ui.importing && version == importVersion
        ui = ui.copy(importing = true, importFailed = false)
        viewModelScope.launch {
            try {
                val name = posters.stage(uri)
                if (active()) replacePoster(name) else discardPoster(name)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                if (active()) ui = ui.copy(importFailed = true)
            } finally {
                if (active()) ui = ui.copy(importing = false)
            }
        }
    }

    private fun replacePoster(name: String?) {
        val draft = ui.session.draft ?: return
        discardPoster(draft.poster)
        ui = ui.copy(session = ui.session.copy(draft = draft.copy(poster = name)), importFailed = false)
    }

    private fun discardPoster(name: String?) {
        if (name != null && name != ui.selected?.poster) viewModelScope.launch { posters.discard(name) }
    }
}
