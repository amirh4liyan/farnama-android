package ir.ac.kut.farnama

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import ir.ac.kut.farnama.ui.theme.FarnamaAccent
import ir.ac.kut.farnama.ui.theme.OnFarnamaAccent
import ir.ac.kut.farnama.ui.theme.FarnamaYellow
import ir.ac.kut.farnama.ui.theme.OnFarnamaYellow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
internal fun RequestsPage(onExit: () -> Unit, tasksOnly: Boolean = false, startNew: Boolean = false, model: RequestsViewModel = viewModel()) {
    val state by model.state.collectAsStateWithLifecycle()
    val requests = if (tasksOnly) state.requests.filter { it.confirmation == null } else state.requests
    val listTitle = if (tasksOnly) "کارهای من" else "درخواست‌ها"
    val loading = state.loading
    val loadError = state.failed
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var formOpen by rememberSaveable { mutableStateOf(startNew) }
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf(false) }
    val selected = requests.find { it.id == selectedId }
    LaunchedEffect(loading, selectedId, selected) {
        if (!loading && selectedId != null) {
            if (selected == null || selected.confirmation != null) formOpen = false
            if (selected == null) selectedId = null
        }
    }
    fun back() {
        if (selectedId != null) selectedId = null else onExit()
    }
    fun persist(request: EventRequest, delete: Boolean = false) {
        if (saving) return
        saving = true
        scope.launch {
            try {
                if (delete) {
                    model.delete(request.id)
                    selectedId = null
                } else {
                    model.save(request, editing = selectedId != null)
                }
                if (formOpen) {
                    listState.requestScrollToItem(0)
                    formOpen = false
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                saveError = true
            } finally {
                saving = false
            }
        }
    }

    BackHandler(enabled = !formOpen) { back() }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        if (saving && formOpen) Dialog(onDismissRequest = {}) { CircularProgressIndicator() }
        if (saveError && formOpen) {
            AlertDialog(
                onDismissRequest = { saveError = false },
                title = { Text("ذخیره درخواست انجام نشد") },
                text = { Text("فضای ذخیره‌سازی دستگاه را بررسی کنید و دوباره تلاش کنید.") },
                confirmButton = { TextButton(onClick = { saveError = false }) { Text("بازگشت به فرم") } }
            )
        }
        val showForm = formOpen && (selectedId == null || selected != null)
        PageTransition(
            target = showForm to selected,
            contentKey = { (editing, request) -> editing to request?.id }
        ) { (editing, request) ->
            if (editing) {
                RequestWizard(initial = request, onExit = { formOpen = false }, onSave = { persist(it) })
                return@PageTransition
            }
            PageScaffold(
                floatingActionButtonPosition = FabPosition.Center,
                floatingActionButton = {
                    if (!tasksOnly && !loading && request == null) {
                        Box(Modifier.widthIn(max = 600.dp)
                            .fillMaxWidth().padding(horizontal = 20.dp),
                            contentAlignment = Alignment.BottomStart) {
                            ExtendedFloatingActionButton(
                                modifier = Modifier.showPageCodeOnLongPress(Page.NewRequest.code),
                                onClick = { formOpen = true },
                                containerColor = FarnamaAccent,
                                contentColor = OnFarnamaAccent,
                                icon = { Text("+", style = MaterialTheme.typography.headlineSmall) },
                                text = { Text("درخواست جدید") }
                            )
                        }
                    }
                },
                topBar = {
                    PageToolbar(if (request == null) listTitle else "جزئیات درخواست", ::back,
                        if (request == null) "خانه" else listTitle,
                        backPage = when {
                            request == null -> Page.Home
                            tasksOnly -> Page.Tasks
                            else -> Page.Requests
                        })
                }
            ) { padding ->
                Box(Modifier.padding(padding).fillMaxSize().roundedPageContent(), contentAlignment = Alignment.TopCenter) {
                    Column(Modifier.widthIn(max = 600.dp).fillMaxSize()
                        .padding(horizontal = 20.dp).padding(top = 12.dp)) {
                        if (loading) {
                            LinearProgressIndicator(Modifier.fillMaxWidth())
                        } else if (request != null) {
                            RequestDetails(
                                request = request,
                                saving = saving,
                                failed = saveError,
                                clearError = { saveError = false },
                                edit = { formOpen = true },
                                delete = {
                                    saveError = false
                                    persist(request, delete = true)
                                },
                                confirm = { note ->
                                    saveError = false
                                    persist(request.copy(confirmation = RequestConfirmation(note, System.currentTimeMillis())))
                                }
                            )
                        } else {
                            if (loadError) {
                                Text("برخی درخواست‌ها خوانده نشدند.", color = MaterialTheme.colorScheme.error)
                                TextButton(onClick = model::retry) { Text("تلاش دوباره") }
                            }
                            if (requests.isEmpty()) {
                                Column(Modifier.weight(1f).fillMaxWidth().padding(bottom = 88.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center) {
                                    if (!loadError) {
                                        Text(if (tasksOnly) "کاری در انتظار شما نیست" else "هنوز درخواستی ندارید", style = MaterialTheme.typography.titleLarge)
                                        Text(if (tasksOnly) "درخواست‌هایی که به تأیید شما نیاز دارند اینجا نمایش داده می‌شوند." else "برای برنامه‌تان یک درخواست جدید بسازید.",
                                            Modifier.padding(top = 8.dp), textAlign = TextAlign.Center)
                                    }
                                }
                            } else {
                                Text(String.format(Locale.forLanguageTag("fa-IR"), "%d درخواست", requests.size),
                                    style = MaterialTheme.typography.labelLarge)
                                LazyColumn(Modifier.weight(1f), state = listState,
                                    contentPadding = PaddingValues(top = 12.dp, bottom = 88.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    items(requests, key = { it.id }) { request ->
                                        RequestCard(request) { selectedId = request.id }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RequestCard(request: EventRequest, onClick: () -> Unit) {
    OutlinedCard(modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)) {
        RequestStatus(request)
        HorizontalDivider()
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
            Box(Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
                EventPoster(request.poster, Modifier.widthIn(max = 180.dp).fillMaxWidth())
            }
        }
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column {
                Text(request.title.ifBlank { "برنامه بدون عنوان" }, style = MaterialTheme.typography.titleLarge,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (request.organizer.isNotBlank()) {
                    Text(request.organizer, style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSurface) {
                Column(Modifier.padding(horizontal = 12.dp)) {
                    ScheduleRow("شروع", request.startDate, request.startTime)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    ScheduleRow("پایان", request.endDate, request.endTime)
                }
            }
            if (request.venue.isNotBlank()) {
                Text("محل برگزاری · ${request.venue}", style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        HorizontalDivider()
        Row(
            Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick)
                .heightIn(min = 48.dp).padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("مشاهده جزئیات", color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelLarge)
            Icon(painterResource(R.drawable.ic_arrow_forward), null, Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun ScheduleRow(label: String, date: String, time: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
        val valueStyle = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Ltr)
        Icon(painterResource(R.drawable.ic_calendar), "تاریخ", Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.primary)
        Text(date.ifBlank { "—" }, Modifier.weight(2f), style = valueStyle, textAlign = TextAlign.Right)
        Icon(painterResource(R.drawable.ic_clock), "ساعت", Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.primary)
        Text(time.ifBlank { "—" }, Modifier.weight(1.2f), style = valueStyle, textAlign = TextAlign.Right)
    }
}

@Composable
private fun stageColors(status: StageStatus) = with(MaterialTheme.colorScheme) {
    when (status) {
        StageStatus.DONE -> FarnamaAccent to OnFarnamaAccent
        StageStatus.CURRENT -> FarnamaYellow to OnFarnamaYellow
        StageStatus.REJECTED -> errorContainer to onErrorContainer
        StageStatus.WAITING, StageStatus.STOPPED -> surfaceContainerLow to onSurfaceVariant
    }
}

@Composable
private fun RequestStatus(request: EventRequest) {
    val workflow = RequestWorkflow(request.confirmation != null, request.reviews)
    val pending = workflow.current == RequestStage.APPLICANT
    val status = workflow.current?.let { workflow.status(it) } ?: StageStatus.DONE
    val (background, foreground) = stageColors(status)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = background,
        contentColor = foreground
    ) {
        Text(
            when {
                workflow.current == null -> "بررسی درخواست تکمیل شد"
                workflow.rejected -> "رد شد · ${workflow.current.title}"
                pending -> "مرحله ۱ · نیازمند تأیید شما"
                workflow.current == RequestStage.SECRETARY -> "مرحله ۲ · در انتظار ارسال به دبیر انجمن"
                else -> workflow.current.title
            },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelLarge
        )
    }
}

@Composable
private fun RequestProgress(request: EventRequest) {
    val workflow = RequestWorkflow(request.confirmation != null, request.reviews)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        RequestStage.entries.forEach { stage ->
            val status = workflow.status(stage)
            val (background, foreground) = stageColors(status)
            Surface(shape = RoundedCornerShape(12.dp), color = background, contentColor = foreground) {
                Column(Modifier.fillMaxWidth().padding(12.dp)) {
                    Text(stage.title, style = MaterialTheme.typography.titleSmall)
                    Text(when {
                        status == StageStatus.CURRENT && stage == RequestStage.APPLICANT -> "نیازمند تأیید شما"
                        status == StageStatus.CURRENT && stage == RequestStage.SECRETARY -> "در انتظار ارسال"
                        status == StageStatus.DONE -> "✓  ${status.label}"
                        else -> status.label
                    }, style = MaterialTheme.typography.labelMedium)
                    val note = request.reviews.find { it.stage == stage.number }?.note
                    if (!note.isNullOrBlank()) Text(note, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.RequestDetails(
    request: EventRequest,
    saving: Boolean,
    failed: Boolean,
    clearError: () -> Unit,
    edit: () -> Unit,
    delete: () -> Unit,
    confirm: (String) -> Unit
) {
    val confirmation = request.confirmation
    var showDelete by rememberSaveable(request.id) { mutableStateOf(false) }
    var showDialog by rememberSaveable(request.id) { mutableStateOf(false) }
    val tabs = listOf("مراحل بررسی درخواست", "اطلاعات درخواست")
    val pager = rememberPagerState { tabs.size }
    val scope = rememberCoroutineScope()
    PrimaryTabRow(selectedTabIndex = pager.currentPage) {
        tabs.forEachIndexed { index, label ->
            Tab(
                selected = pager.currentPage == index,
                onClick = { scope.launch { pager.animateScrollToPage(index) } },
                text = { Text(label, textAlign = TextAlign.Center) }
            )
        }
    }
    HorizontalPager(
        state = pager,
        modifier = Modifier.weight(1f).fillMaxWidth(),
        pageSpacing = 20.dp
    ) { page ->
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            if (page == 0) {
                Text(request.title.ifBlank { "برنامه بدون عنوان" }, style = MaterialTheme.typography.titleLarge)
                RequestProgress(request)
                if (confirmation == null) {
                    Text("برای تکمیل مرحله اول، اطلاعات درخواست را مرور و تأیید کنید.")
                } else {
                    if (request.reviews.isEmpty()) {
                        Text("تأیید شما روی این دستگاه ثبت شده است. درخواست هنوز به دبیر انجمن ارسال نشده است.")
                    }
                    if (confirmation.note.isNotBlank()) {
                        OutlinedCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("یادداشت متقاضی", style = MaterialTheme.typography.titleSmall)
                                Text(confirmation.note)
                            }
                        }
                    }
                }
            } else {
                if (confirmation == null) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(onClick = edit, modifier = Modifier.weight(1f)) {
                            Text("ویرایش")
                        }
                        TextButton(onClick = { showDelete = true }) {
                            Text("حذف درخواست", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
                RequestSummary(request)
            }
        }
    }
    if (confirmation != null) return
    Button(
        onClick = { showDialog = true },
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp).heightIn(min = 54.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(FarnamaAccent, OnFarnamaAccent)
    ) { Text("تأیید درخواست", style = MaterialTheme.typography.titleMedium) }

    if (showDelete) {
        val cancel = {
            if (!saving) {
                clearError()
                showDelete = false
            }
        }
        AlertDialog(
            onDismissRequest = cancel,
            title = { Text("حذف درخواست؟") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("درخواست «${request.title.ifBlank { "برنامه بدون عنوان" }}» حذف می‌شود. این کار قابل بازگشت نیست.")
                    if (failed) Text("حذف انجام نشد. دوباره تلاش کنید.", color = MaterialTheme.colorScheme.error)
                }
            },
            confirmButton = {
                TextButton(onClick = delete, enabled = !saving) {
                    Text("حذف", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = cancel, enabled = !saving) { Text("انصراف") } }
        )
    }

    if (showDialog) {
        var note by rememberSaveable(request.id) { mutableStateOf("") }
        val dismiss = {
            if (!saving) {
                clearError()
                showDialog = false
            }
        }
        AlertDialog(
            onDismissRequest = dismiss,
            title = { Text("تأیید درخواست") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(request.title.ifBlank { "برنامه بدون عنوان" }, style = MaterialTheme.typography.titleMedium)
                    Text("با تأیید شما مرحله اول تکمیل می‌شود و امکان ویرایش یا حذف درخواست از بین می‌رود. ارسال به دبیر انجمن هنوز فعال نیست.")
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !saving,
                        label = { Text("یادداشت متقاضی (اختیاری)") },
                        minLines = 3,
                        maxLines = 6
                    )
                    if (failed) Text("ثبت تأیید انجام نشد. دوباره تلاش کنید.", color = MaterialTheme.colorScheme.error)
                }
            },
            confirmButton = {
                Button(
                    onClick = { confirm(note.trim()) },
                    enabled = !saving,
                    colors = ButtonDefaults.buttonColors(FarnamaAccent, OnFarnamaAccent)
                ) { Text(if (saving) "در حال ثبت…" else "ثبت تأیید") }
            },
            dismissButton = { TextButton(onClick = dismiss, enabled = !saving) { Text("انصراف") } }
        )
    }
}
