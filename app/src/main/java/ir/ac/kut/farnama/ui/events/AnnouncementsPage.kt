package ir.ac.kut.farnama.ui.events

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.ac.kut.farnama.*
import ir.ac.kut.farnama.domain.*
import ir.ac.kut.farnama.ui.theme.*

private data class Notice(val title: String, val body: String, val source: String)

private val notices = listOf(
    Notice(
        "قابل توجه دانشجویان گرامی",
        "درخواست حذف اضطراری تا ۹ دی ماه تمدید شد.\nلازم به ذکر است دانشجویان تنها یک درس نظری را می‌توانند حذف کنند.",
        "آموزش دانشگاه"
    )
)

@Composable
internal fun UpcomingEventsPage(onExit: () -> Unit, model: UpcomingEventsViewModel) {
    val state by model.state.collectAsStateWithLifecycle()
    UpcomingEventsScreen(state, onExit, model::retry)
}

@Composable
internal fun UpcomingEventsScreen(state: UpcomingEventsUiState, onExit: () -> Unit, retry: () -> Unit) {
    val events = state.events
    BulletinPage("رویدادهای پیش رو", onExit) {
        if (state.loading || state.failed || events.isEmpty()) item {
            when {
                state.loading -> LinearProgressIndicator(Modifier.fillMaxWidth())
                state.failed -> OutlinedButton(onClick = retry) {
                    Text("تلاش دوباره برای نمایش رویدادها")
                }
                events.isEmpty() -> OutlinedCard(Modifier.fillMaxWidth()) {
                    Text("در حال حاضر رویدادی برای نمایش وجود ندارد.",
                        Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        items(events, key = { it.id }) { EventCard(it) }
    }
}

@Composable
internal fun AnnouncementsPage(onExit: () -> Unit) {
    BulletinPage("اطلاعیه‌ها", onExit) {
        items(notices) { notice ->
            OutlinedCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(shape = RoundedCornerShape(8.dp), color = FarnamaYellow,
                        contentColor = OnFarnamaYellow) {
                        Text("نمونه اطلاعیه", Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelMedium)
                    }
                    Text(notice.title, style = MaterialTheme.typography.titleMedium)
                    Text(notice.body, style = MaterialTheme.typography.bodyLarge)
                    HorizontalDivider()
                    Text(notice.source, style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun BulletinPage(title: String, onExit: () -> Unit, content: LazyListScope.() -> Unit) {
    BackHandler(onBack = onExit)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        PageScaffold(topBar = {
            PageToolbar(title, onExit, "خانه")
        }) { padding ->
            Box(Modifier.padding(padding).fillMaxSize().roundedPageContent(), contentAlignment = Alignment.TopCenter) {
                Column(Modifier.widthIn(max = 600.dp).fillMaxSize()
                    .padding(horizontal = 20.dp).padding(top = 12.dp)) {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        content = content
                    )
                }
            }
        }
    }
}

@Composable
private fun EventCard(event: EventRequest) {
    var expanded by rememberSaveable(event.id) { mutableStateOf(false) }
    val schedule = listOf(jalaliWeekday(event.startDate), event.startDate, event.startTime)
        .filter { it.isNotBlank() }.joinToString("  ")
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            EventPoster(event.poster, Modifier.width(200.dp).align(Alignment.CenterHorizontally))
            Text(schedule, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelLarge)
            Text(event.title.ifBlank { "رویداد بدون عنوان" }, style = MaterialTheme.typography.titleLarge)
            if (event.venue.isNotBlank()) Text("مکان: ${event.venue}")
            if (event.organizer.isNotBlank()) Text("برگزارکننده: ${event.organizer}")
            val end = listOf(event.endDate, event.endTime).filter { it.isNotBlank() }.joinToString("  ")
            if (event.description.isNotBlank() || end.isNotBlank()) {
                if (expanded) {
                    if (end.isNotBlank()) Text("پایان: $end")
                    if (event.description.isNotBlank()) Text(event.description)
                }
                TextButton(onClick = { expanded = !expanded }) {
                    Text(if (expanded) "نمایش کمتر" else "جزئیات رویداد")
                }
            }
        }
    }
}
