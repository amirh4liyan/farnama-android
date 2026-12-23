package ir.ac.kut.farnama

import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.ac.kut.farnama.ui.events.*
import ir.ac.kut.farnama.ui.home.*
import ir.ac.kut.farnama.ui.messages.*
import ir.ac.kut.farnama.ui.requests.*

internal enum class HomeAction(val label: String, val icon: Int) {
    CodeGuide("راهنمای کدها", R.drawable.ic_code_guide),
    Upcoming("رویدادهای پیش رو", R.drawable.ic_calendar),
    Tasks("کارهای من", R.drawable.ic_tasks),
    Requests("درخواست برگزاری رویداد", R.drawable.ic_event),
    Messages("پیام‌ها", R.drawable.ic_messages),
    Announcements("اطلاعیه‌ها", R.drawable.ic_announcements),
    Elections("انتخابات", R.drawable.ic_vote),
    Groups("تشکل‌های دانشگاه", R.drawable.ic_groups)
}

internal enum class Page(val code: String, val label: String, val action: HomeAction? = null) {
    Guide("100", HomeAction.CodeGuide.label, HomeAction.CodeGuide),
    Upcoming("101", HomeAction.Upcoming.label, HomeAction.Upcoming),
    Announcements("102", HomeAction.Announcements.label, HomeAction.Announcements),
    About("104", "درباره ما"),
    Settings("105", "تنظیمات"),
    Tasks("200", HomeAction.Tasks.label, HomeAction.Tasks),
    Requests("201", HomeAction.Requests.label, HomeAction.Requests),
    NewRequest("202", "درخواست جدید"),
    Inbox("300", "پیام‌های دریافتی", HomeAction.Messages),
    Outbox("301", "صندوق خروجی"),
    Compose("302", "پیام جدید"),
    Groups("400", HomeAction.Groups.label, HomeAction.Groups),
    Elections("500", HomeAction.Elections.label, HomeAction.Elections)
}

@Composable
internal fun FarnamaNavHost(dependencies: AppDependencies, home: HomeViewModel) {
    var code by rememberSaveable { mutableStateOf("") }
    var destination by rememberSaveable { mutableStateOf<String?>(null) }
    val exit = { destination = null }

    PageTransition(destination) { route ->
        val association = associationCodes[route]
        val page = if (association != null) Page.Groups else Page.entries.find { it.code == route }
        when (page) {
            Page.Guide -> CodeGuidePage(exit) { destination = it }
            Page.Settings -> SettingsPage(exit, home::setAccent, home::setText)
            Page.Upcoming -> UpcomingEventsPage(exit, viewModel(rememberViewModelStoreOwner()) {
                UpcomingEventsViewModel(dependencies.requests.requests, persianMinutes())
            })
            Page.Announcements -> AnnouncementsPage(onExit = exit)
            Page.Elections -> ElectionsPage(onExit = exit)
            Page.Groups -> UniversityGroupsPage(exit, association)
            Page.Inbox, Page.Outbox, Page.Compose -> MessagesPage(exit, viewModel(rememberViewModelStoreOwner()) {
                MessagesViewModel(dependencies.messages, createSavedStateHandle(),
                    initialOutgoing = page == Page.Outbox, startComposing = page == Page.Compose)
            })
            Page.Tasks, Page.Requests, Page.NewRequest -> RequestsPage(exit, viewModel(rememberViewModelStoreOwner()) {
                RequestsViewModel(dependencies.requests, dependencies.posters, createSavedStateHandle(),
                    tasksOnly = page == Page.Tasks, startNew = page == Page.NewRequest)
            })
            Page.About -> AboutPage(exit)
            null -> {
                val badges by home.badges.collectAsStateWithLifecycle()
                HomeDashboard(
                    badges.pending, badges.unread, home::setDark,
                    code = code, onCodeChange = { code = it }, navigate = { destination = it }
                )
            }
        }
    }
}
