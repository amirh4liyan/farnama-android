package ir.ac.kut.farnama

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ir.ac.kut.farnama.domain.*
import ir.ac.kut.farnama.ui.events.UpcomingEventsViewModel
import ir.ac.kut.farnama.ui.home.HomeBadges
import ir.ac.kut.farnama.ui.home.HomeViewModel
import ir.ac.kut.farnama.ui.theme.Accent
import ir.ac.kut.farnama.ui.theme.TextPreferences
import ir.ac.kut.farnama.ui.messages.*
import ir.ac.kut.farnama.ui.requests.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ScreenViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val models = mutableListOf<ViewModel>()
    private fun <T : ViewModel> T.track() = also { models.add(it) }
    private val requests = FakeRequests()
    private val posters = FakePosters()
    private val messages = FakeMessages()
    private val saved = SavedStateHandle()
    private val valid = RequestDraft(
        title = "  title  ", organizer = "group", startDate = "1405/01/01",
        startTime = "10:00", endTime = "11:00",
        people = listOf(EventPerson(firstName = "a", lastName = "b", eventRole = "role", phone = "1")),
        needs = EventNeeds(setOf("نحوه اطلاع‌رسانی/پوستر"), mapOf("unselected" to "drop"))
    )

    @Before fun setUp() = Dispatchers.setMain(dispatcher)

    @After fun tearDown() {
        models.forEach { it.viewModelScope.cancel() }
        dispatcher.scheduler.runCurrent()
        Dispatchers.resetMain()
    }

    @Test fun appearanceKeepsSystemDefaultAndBadgesUpdateIndependently() = runTest {
        val store = object : AppearanceStore {
            var value = AppearanceSettings(accentName = "unknown", textPercent = 300)
            override fun read() = value
            override fun save(settings: AppearanceSettings) { value = settings }
        }
        val count = MutableStateFlow(2)
        val model = HomeViewModel(store, count, flow { error("unavailable") }).track()
        backgroundScope.launch { model.badges.collect() }
        runCurrent()
        assertEquals(HomeBadges(2, 0), model.badges.value)
        assertEquals(Accent.Mint, model.appearance.value.accent)
        assertEquals(TextPreferences(), model.appearance.value.text)
        model.setAccent(Accent.Blue)
        assertNull(store.value.dark)
        model.setDark(true)
        model.setText(TextPreferences(percent = 120))
        assertEquals(AppearanceSettings(true, "Blue", "IranSans", 120), store.value)
        count.value = 4
        runCurrent()
        assertEquals(HomeBadges(4, 0), model.badges.value)
    }

    @Test fun failedSaveKeepsDraftAndRetryWritesOnce() = runTest {
        val model = RequestsViewModel(requests, posters, saved, startNew = true).track()
        model.onAction(RequestAction.Save)
        runCurrent()
        assertEquals(0, requests.attempts)
        model.onAction(RequestAction.Update { valid })
        requests.fail = true
        model.onAction(RequestAction.Save)
        model.onAction(RequestAction.Save)
        assertTrue(model.state.value.saving)
        runCurrent()
        assertEquals(1, requests.attempts)
        assertTrue(model.state.value.saveError)
        assertEquals(valid, model.state.value.session.draft)
        requests.fail = false
        model.onAction(RequestAction.Save)
        runCurrent()
        assertNull(model.state.value.session.draft)
        assertFalse(model.state.value.saveError)
        val row = requests.requests.value.single()
        assertEquals("title", row.title)
        assertEquals(row.startDate, row.endDate)
        assertTrue(row.needs.details.isEmpty())
    }

    @Test fun restoredEditorUpdatesOriginalAndKeepsExplicitEndDate() = runTest {
        requests.requests.value = listOf(valid.snapshot())
        val model = RequestsViewModel(requests, posters, saved).track()
        runCurrent()
        model.onAction(RequestAction.Open(valid.id))
        model.onAction(RequestAction.Edit)
        model.onAction(RequestAction.Update { copy(startDate = "1405/01/02", selectedEndDate = "1405/01/04") })
        model.viewModelScope.cancel()
        val restored = RequestsViewModel(requests, posters, saved).track()
        runCurrent()
        assertEquals("1405/01/04", restored.state.value.session.draft?.endDate)
        restored.onAction(RequestAction.Save)
        runCurrent()
        assertTrue(requests.editing)
        assertEquals(valid.id, restored.state.value.selected?.id)
        assertEquals("1405/01/02", requests.requests.value.single().startDate)
    }

    @Test fun confirmationRemovesTaskAndClosesDetails() = runTest {
        val confirmed = valid.snapshot().copy(id = "done", confirmation = RequestConfirmation("", 1))
        requests.requests.value = listOf(confirmed, valid.snapshot())
        val model = RequestsViewModel(requests, posters, saved, tasksOnly = true).track()
        runCurrent()
        assertEquals(valid.id, model.state.value.requests.single().id)
        model.onAction(RequestAction.Open(valid.id))
        model.onAction(RequestAction.Confirm(" note "))
        runCurrent()
        assertTrue(model.state.value.requests.isEmpty())
        assertNull(model.state.value.session.selectedId)
        assertEquals("note", requests.requests.value.last().confirmation?.note)
    }

    @Test fun replacingAndDiscardingDraftOnlyDeletesTemporaryPosters() = runTest {
        requests.requests.value = listOf(valid.copy(poster = "saved").snapshot())
        val model = RequestsViewModel(requests, posters, saved).track()
        runCurrent()
        model.onAction(RequestAction.Open(valid.id))
        model.onAction(RequestAction.Edit)
        model.onAction(RequestAction.ImportPoster("first"))
        runCurrent()
        model.onAction(RequestAction.ImportPoster("second"))
        runCurrent()
        model.onAction(RequestAction.Back)
        runCurrent()
        assertEquals(listOf("first", "second"), posters.discarded)
        assertEquals("saved", model.state.value.selected?.poster)
    }

    @Test fun abandonedPosterImportCannotOverwriteAnotherDraft() = runTest {
        val model = RequestsViewModel(requests, posters, saved, startNew = true).track()
        model.onAction(RequestAction.ImportPoster("slow"))
        runCurrent()
        model.onAction(RequestAction.Back)
        model.onAction(RequestAction.New)
        model.onAction(RequestAction.ImportPoster("slower"))
        advanceTimeBy(150)
        assertTrue(model.state.value.importing)
        assertNull(model.state.value.session.draft?.poster)
        advanceUntilIdle()
        assertEquals("slower", model.state.value.session.draft?.poster)
        assertEquals(listOf("slow"), posters.discarded)
    }

    @Test fun replySurvivesRecreationAndQueueFailure() = runTest {
        val model = MessagesViewModel(messages, saved).track()
        runCurrent()
        model.onAction(MailAction.Open("in"))
        model.onAction(MailAction.Compose)
        runCurrent()
        assertFalse(messages.messages.value.single().unread)
        val draft = model.state.value.session.draft!!
        assertEquals("sender", draft.contact)
        assertEquals("پاسخ: subject", draft.subject)
        model.onAction(MailAction.Edit(draft.copy(body = "reply")))
        model.viewModelScope.cancel()
        val restored = MessagesViewModel(messages, saved).track()
        runCurrent()
        messages.fail = true
        restored.onAction(MailAction.Queue)
        runCurrent()
        assertEquals(MailError.WRITE, restored.state.value.error)
        assertEquals("reply", restored.state.value.session.draft?.body)
        restored.onAction(MailAction.ErrorShown)
        messages.fail = false
        restored.onAction(MailAction.Queue)
        restored.onAction(MailAction.Queue)
        runCurrent()
        assertEquals(MailSession(outgoing = true), restored.state.value.session)
        assertEquals(draft.id, restored.state.value.outbox.single().id)
        restored.onAction(MailAction.Open(draft.id))
        restored.onAction(MailAction.Cancel)
        runCurrent()
        assertTrue(restored.state.value.outbox.isEmpty())
        assertNull(restored.state.value.selected)
    }

    @Test fun eventsRetryFailedObservationAndExpireAtMinuteBoundary() = runTest {
        var fail = true
        val source = flow {
            check(!fail)
            emit(listOf(valid.snapshot().copy(confirmation = RequestConfirmation("", 1),
                reviews = (2..5).map { ReviewDecision(it, true, "") })))
        }
        val minutes = MutableStateFlow("140501011000")
        val model = UpcomingEventsViewModel(source, minutes).track()
        backgroundScope.launch { model.state.collect() }
        runCurrent()
        assertTrue(model.state.value.failed)
        fail = false
        model.retry()
        runCurrent()
        assertEquals(valid.id, model.state.value.events.single().id)
        minutes.value = "140501011001"
        runCurrent()
        assertTrue(model.state.value.events.isEmpty())
    }
}

private class FakeRequests : RequestStore {
    override val pendingCount = flowOf(0)
    override val requests = MutableStateFlow(emptyList<EventRequest>())
    var attempts = 0
    var fail = false
    var editing = false
    override suspend fun saveDraft(request: EventRequest, editing: Boolean) {
        attempts++
        check(!fail)
        this.editing = editing
        requests.value = listOf(request)
    }
    override suspend fun confirm(id: String, confirmation: RequestConfirmation) {
        requests.update { rows -> rows.map { if (it.id == id) it.copy(confirmation = confirmation) else it } }
    }
    override suspend fun delete(id: String) { requests.update { rows -> rows.filterNot { it.id == id } } }
}

private class FakePosters : DraftPosters {
    val discarded = mutableListOf<String>()
    override suspend fun stage(uri: String): String {
        if (uri == "slow") delay(100)
        if (uri == "slower") delay(200)
        return uri
    }
    override suspend fun discard(name: String) { discarded.add(name) }
}

private class FakeMessages : MessageStore {
    override val unreadCount = flowOf(0)
    override val messages = MutableStateFlow(listOf(
        Message("in", "sender", "subject", "body", 1, MessageState.INBOX, unread = true)
    ))
    var fail = false
    override suspend fun markRead(id: String) {
        messages.update { rows -> rows.map { if (it.id == id) it.copy(unread = false) else it } }
    }
    override suspend fun queue(id: String, contact: String, subject: String, body: String) {
        check(!fail)
        messages.update { it + Message(id, contact, subject, body, 2, MessageState.QUEUED, unread = false) }
    }
    override suspend fun cancel(id: String) { messages.update { rows -> rows.filterNot { it.id == id } } }
}
