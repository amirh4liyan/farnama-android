package ir.ac.kut.farnama

import android.widget.TimePicker as AndroidTimePicker
import android.content.res.Configuration
import android.view.ContextThemeWrapper
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import kotlinx.coroutines.CancellationException
import androidx.compose.foundation.BorderStroke
import ir.ac.kut.farnama.ui.theme.LocalDarkTheme
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import ir.ac.kut.farnama.ui.theme.FarnamaAccent
import ir.ac.kut.farnama.ui.theme.OnFarnamaAccent
import kotlinx.coroutines.launch
import java.util.Locale

private const val costLabel = "تخمین هزینه‌ها (هزار تومان)"

private fun groupedCost(digits: String) = buildString {
    digits.forEachIndexed { index, digit ->
        if (index > 0 && (digits.length - index) % 3 == 0) append(',')
        append(digit)
    }
}

private val costTransformation = VisualTransformation { input ->
    val formatted = groupedCost(input.text)
    val offsets = object : OffsetMapping {
        override fun originalToTransformed(offset: Int): Int {
            val remaining = input.length - offset
            return formatted.length - remaining - (remaining - 1).coerceAtLeast(0) / 3
        }

        override fun transformedToOriginal(offset: Int): Int {
            val remaining = formatted.length - offset
            return input.length - remaining + remaining / 4
        }
    }
    TransformedText(AnnotatedString(formatted), offsets)
}

internal fun groupedPhone(digits: String) = buildString {
    digits.forEachIndexed { index, digit ->
        if (index == 4 || index == 7) append(' ')
        append(digit)
    }
}

private val phoneTransformation = VisualTransformation { input ->
    val offsets = object : OffsetMapping {
        override fun originalToTransformed(offset: Int) = when {
            offset > 7 -> offset + 2
            offset > 4 -> offset + 1
            else -> offset
        }

        override fun transformedToOriginal(offset: Int) = when {
            offset > 8 -> offset - 2
            offset > 4 -> offset - 1
            else -> offset
        }
    }
    TransformedText(AnnotatedString(groupedPhone(input.text)), offsets)
}

private val timeLocale = Locale.forLanguageTag("fa-IR")
private val formShape = RoundedCornerShape(12.dp)
private val stepNames = listOf("اطلاعات برنامه", "افراد برنامه", "امکانات", "خلاصه")

@Composable
internal fun RequestWizard(initial: EventRequest?, onExit: () -> Unit, onSave: (EventRequest) -> Unit) {
    val requestId = rememberSaveable { initial?.id ?: java.util.UUID.randomUUID().toString() }

    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val posters = remember(context) { PosterFiles(context) }
    var poster by rememberSaveable { mutableStateOf(initial?.poster) }
    var importing by remember { mutableStateOf(false) }
    var importFailed by remember { mutableStateOf(false) }
    fun updatePoster(next: String?) {
        val previous = poster
        poster = next
        importFailed = false
        if (previous != null && previous != initial?.poster) scope.launch { posters.discard(previous) }
    }
    val picker = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
        if (uri != null) {
            importing = true
            scope.launch {
                try {
                    updatePoster(posters.stage(uri))
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    importFailed = true
                } finally {
                    importing = false
                }
            }
        }
    }
    var title by rememberSaveable { mutableStateOf(initial?.title.orEmpty()) }
    var organizer by rememberSaveable { mutableStateOf(initial?.organizer.orEmpty()) }
    var description by rememberSaveable { mutableStateOf(initial?.description.orEmpty()) }
    var startDate by rememberSaveable { mutableStateOf(initial?.startDate.orEmpty()) }
    val startDay = remember(startDate) { jalaliWeekday(startDate) }
    var startTime by rememberSaveable { mutableStateOf(initial?.startTime.orEmpty()) }
    var selectedEndDate by rememberSaveable {
        mutableStateOf(initial?.endDate?.takeUnless { it.isBlank() || it == initial.startDate })
    }
    val endDate = selectedEndDate ?: startDate
    var endTime by rememberSaveable { mutableStateOf(initial?.endTime.orEmpty()) }
    var venue by rememberSaveable { mutableStateOf(initial?.venue.orEmpty()) }
    var cost by rememberSaveable { mutableStateOf(initial?.cost.orEmpty()) }
    var needs by rememberSaveable { mutableStateOf(initial?.needs ?: EventNeeds()) }
    val people = rememberSaveable(saver = listSaver(
        save = { it.toList() },
        restore = { it.toMutableStateList() }
    )) { initial?.people?.toMutableStateList() ?: mutableStateListOf(EventPerson()) }
    val schedule = EventSchedule(startDate, startTime, endDate, endTime)
    val incomplete = firstIncompleteStep(schedule, organizer, title, people, needs)
    val lastAvailable = incomplete ?: stepNames.lastIndex
    val pager = rememberPagerState { lastAvailable + 1 }
    val step = pager.currentPage
    var attemptedStep by rememberSaveable { mutableIntStateOf(-1) }
    var attempt by rememberSaveable { mutableIntStateOf(0) }
    val showErrors = attemptedStep == incomplete
    val focus = LocalFocusManager.current

    LaunchedEffect(pager.isScrollInProgress) {
        if (pager.isScrollInProgress) focus.clearFocus()
    }

    fun snapshot() = EventRequest(
        requestId, title.trim(), organizer, description.trim(), startDate, startTime, endDate,
        endTime, venue.trim(), cost, people.filterNot { it.isBlank() }, needs.selectedOnly(), poster = poster
    )

    var confirmDiscard by rememberSaveable { mutableStateOf(false) }

    fun hasInput() = listOf(
        title, organizer, description, startDate, startTime, endDate, endTime, venue, cost
    ).any { it.isNotBlank() } || poster != null || people.any { !it.isBlank() } ||
        needs.selected.isNotEmpty() || needs.details.values.any { it.isNotBlank() }

    fun requestExit() {
        if (hasInput()) confirmDiscard = true else onExit()
    }

    fun navigate(target: Int) {
        if (incomplete != null && target > incomplete) {
            focus.clearFocus()
            attemptedStep = incomplete
            attempt++
            scope.launch { pager.animateScrollToPage(incomplete) }
        } else if (target in stepNames.indices) {
            scope.launch { pager.animateScrollToPage(target) }
        } else if (target == stepNames.size) {
            onSave(snapshot())
        }
    }

    BackHandler(onBack = ::requestExit)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        if (confirmDiscard) {
            AlertDialog(
                onDismissRequest = { confirmDiscard = false },
                title = { Text(if (initial == null) "از ثبت درخواست منصرف می‌شوید؟" else "از ویرایش درخواست خارج می‌شوید؟") },
                text = { Text("اگر خارج شوید، تغییرات ذخیره‌نشده از دست می‌رود.") },
                confirmButton = {
                    Button(
                        onClick = onExit,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        )
                    ) {
                        Text("خروج بدون ذخیره")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { confirmDiscard = false }) { Text("ادامهٔ تکمیل فرم") }
                }
            )
        }
        Surface(Modifier.fillMaxSize()) {
            Column(
                Modifier.safeDrawingPadding().imePadding()
                    .widthIn(max = 600.dp).fillMaxWidth().padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer, formShape).padding(4.dp)) {
                    stepNames.forEachIndexed { index, name ->
                        TextButton(
                            onClick = { navigate(index) },
                            modifier = Modifier.weight(1f).semantics { selected = step == index },
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(4.dp),
                            colors = ButtonDefaults.textButtonColors(
                                containerColor = if (index == step) FarnamaAccent else Color.Transparent,
                                contentColor = if (index == step) OnFarnamaAccent else MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(String.format(timeLocale, "%d", index + 1))
                                Text(name, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
                if (step == incomplete) {
                    val message = when (step) {
                        0 -> when {
                            organizer.isBlank() -> "انجمن برگزارکننده برنامه را انتخاب کنید."
                            title.isBlank() && !schedule.complete -> "عنوان برنامه و تاریخ و ساعت شروع و پایان الزامی است."
                            title.isBlank() -> "عنوان برنامه را وارد کنید."
                            else -> "تاریخ و ساعت شروع و پایان را انتخاب کنید."
                        }
                        1 -> if (people.isEmpty()) "حداقل یک فرد اضافه کنید." else
                            "نام، نام خانوادگی، شماره تماس و نقش در برنامه هر فرد الزامی است."
                        else -> "حداقل یک روش اطلاع‌رسانی انتخاب کنید."
                    }
                    Text(message, Modifier.fillMaxWidth().padding(bottom = 10.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (showErrors) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
                }
                HorizontalPager(
                    state = pager,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    pageSpacing = 20.dp,
                    verticalAlignment = Alignment.Top
                ) { page ->
                    if (page == 1) {
                        PeoplePage(people, if (showErrors && page == incomplete) attempt else 0)
                        return@HorizontalPager
                    }
                    val scroll = rememberScrollState()
                    val scheduleTarget = remember { BringIntoViewRequester() }
                    LaunchedEffect(attempt) {
                        if (page == 0 && showErrors && incomplete == 0) {
                            if (organizer.isBlank() || title.isBlank()) scroll.scrollTo(0)
                            else scheduleTarget.bringIntoView()
                        }
                    }
                    Column(
                        Modifier.fillMaxSize().verticalScroll(scroll),
                        verticalArrangement = Arrangement.spacedBy(22.dp)
                    ) {
                        when (page) {
                            0 -> {
                                val titleFocus = remember { FocusRequester() }
                                val descriptionFocus = remember { FocusRequester() }
                                val venueFocus = remember { FocusRequester() }
                                val costFocus = remember { FocusRequester() }
                                var pickerStep by rememberSaveable { mutableStateOf<SchedulePicker?>(null) }
                                var guided by rememberSaveable { mutableStateOf(false) }
                                fun openPicker(field: SchedulePicker) {
                                    focus.clearFocus()
                                    guided = field.startsSequence
                                    pickerStep = field
                                }
                                pickerStep?.let { field ->
                                    ScheduleDialog(
                                        field, schedule, guided,
                                        dismiss = { pickerStep = null },
                                        confirm = { value ->
                                            when (field) {
                                                SchedulePicker.StartDate -> startDate = value
                                                SchedulePicker.StartTime -> startTime = value
                                                SchedulePicker.EndDate -> selectedEndDate = value
                                                SchedulePicker.EndTime -> endTime = value
                                            }
                                            pickerStep = field.next(guided)
                                            if (guided && field == SchedulePicker.EndTime) {
                                                scope.launch {
                                                    withFrameNanos { }
                                                    venueFocus.requestFocus()
                                                }
                                            }
                                        }
                                    )
                                }
                                OrganizerField(organizer, showErrors) { organizer = it }
                                Entry("عنوان برنامه", "عنوان برنامه را وارد کنید", title, { title = it },
                                    required = true, showErrors = showErrors,
                                    requester = titleFocus, advance = { descriptionFocus.requestFocus() })
                                Entry("معرفی اجمالی برنامه", "توضیحات برنامه را بنویسید",
                                    description, { description = it }, multiline = true,
                                    previous = { titleFocus.requestFocus() },
                                    requester = descriptionFocus, allowLineBreaks = true)
                                HorizontalDivider(Modifier.padding(vertical = 4.dp))
                                Column(Modifier.bringIntoViewRequester(scheduleTarget),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    ScheduleRow(SchedulePicker.StartDate, SchedulePicker.StartTime,
                                        startDate, startTime, showErrors) { openPicker(it) }
                                    ScheduleRow(SchedulePicker.EndDate, SchedulePicker.EndTime,
                                        endDate, endTime, showErrors) { openPicker(it) }
                                    StartDayCard(startDay)
                                }
                                Entry("مکان برگزاری برنامه", "مکان برگزاری", venue, { venue = it },
                                    previous = { descriptionFocus.requestFocus() },
                                    requester = venueFocus, advance = { costFocus.requestFocus() })
                                Entry(costLabel, "هزار تومان", cost, { value ->
                                    cost = value.filter { it.isDigit() }
                                }, keyboard = KeyboardType.Number, transformation = costTransformation,
                                    previous = { venueFocus.requestFocus() },
                                    requester = costFocus)
                                HorizontalDivider(Modifier.padding(vertical = 4.dp))
                                PosterField(poster, importing, importFailed,
                                    pick = { picker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) },
                                    remove = { updatePoster(null) })
                            }
                            2 -> EventNeedsForm(
                                needs,
                                validationAttempt = if (showErrors && page == incomplete) attempt else 0,
                                onSelectionChange = { needs = needs.copy(selected = it) },
                                onDetailChange = { label, value ->
                                    needs = needs.copy(details = needs.details + (label to value))
                                }
                            )
                            3 -> {
                                Text("پس از ذخیره، درخواست را از فهرست درخواست‌ها باز و تأیید کنید.",
                                    style = MaterialTheme.typography.bodyMedium)
                                RequestSummary(snapshot())
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = { if (step == 0) requestExit() else navigate(step - 1) }) {
                        Text(if (step == 0) "بازگشت" else "قبلی")
                    }
                    Button(
                        onClick = { navigate(step + 1) },
                        enabled = !importing,
                        shape = formShape,
                        colors = ButtonDefaults.buttonColors(FarnamaAccent, OnFarnamaAccent)
                    ) {
                        Text(when {
                            step != stepNames.lastIndex -> "بعدی"
                            initial != null -> "ذخیره تغییرات"
                            else -> "ذخیره درخواست"
                        })
                    }
                }
            }
        }
    }
}

@Composable
internal fun Entry(
    label: String,
    hint: String,
    value: String,
    update: (String) -> Unit,
    multiline: Boolean = false,
    allowLineBreaks: Boolean = false,
    keyboard: KeyboardType = KeyboardType.Text,
    transformation: VisualTransformation = VisualTransformation.None,
    requester: FocusRequester? = null,
    previous: (() -> Unit)? = null,
    advance: (() -> Unit)? = null,
    enabled: Boolean = true,
    required: Boolean = false,
    showErrors: Boolean = false
) {
    val focus = LocalFocusManager.current
    val handleAction = advance ?: { focus.clearFocus() }
    var wasFocused by remember { mutableStateOf(false) }
    val fieldStyle = if (keyboard == KeyboardType.Phone) {
        LocalTextStyle.current.copy(
            fontFamily = FontFamily.Monospace,
            textDirection = TextDirection.Ltr
        )
    } else LocalTextStyle.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(if (required) "$label *" else label)
        BackspaceNavigation(if (enabled && value.isEmpty()) previous else null) {
            OutlinedTextField(
                enabled = enabled,
                isError = showErrors && required && value.isBlank(),
                value = value,
                onValueChange = update,
                modifier = Modifier.fillMaxWidth()
                    .then(if (requester == null) Modifier else Modifier.focusRequester(requester))
                    .onFocusChanged { state ->
                        if (wasFocused && !state.isFocused) {
                            val trimmed = value.trim()
                            if (trimmed != value) update(trimmed)
                        }
                        wasFocused = state.isFocused
                    },
                placeholder = {
                    if (keyboard == KeyboardType.Phone) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(hint, Modifier.fillMaxWidth(), style = fieldStyle)
                        }
                    } else {
                        Text(hint)
                    }
                },
                textStyle = fieldStyle,
                singleLine = !multiline,
                minLines = if (multiline) 5 else 1,
                keyboardOptions = KeyboardOptions(
                    keyboardType = keyboard,
                    imeAction = when {
                        allowLineBreaks -> ImeAction.Default
                        advance != null -> ImeAction.Next
                        else -> ImeAction.Done
                    }
                ),
                keyboardActions = KeyboardActions(
                    onNext = { handleAction() },
                    onDone = { handleAction() }
                ),
                visualTransformation = transformation,
                shape = formShape,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OrganizerField(value: String, showErrors: Boolean, update: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("انجمن برگزارکننده برنامه *")
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = it }
        ) {
            OutlinedTextField(
                value = value,
                onValueChange = {},
                readOnly = true,
                isError = showErrors && value.isBlank(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                shape = formShape,
                placeholder = { Text("انجمن را انتخاب کنید") },
                leadingIcon = { Icon(painterResource(R.drawable.ic_groups), null) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    unfocusedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    focusedTextColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                shape = formShape,
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                scientificAssociations.forEach { association ->
                    val chosen = association == value
                    val tint = if (chosen) OnFarnamaAccent else MaterialTheme.colorScheme.onSurface
                    DropdownMenuItem(
                        text = {
                            Text(association, color = tint,
                                style = if (chosen) MaterialTheme.typography.titleMedium
                                    else MaterialTheme.typography.bodyLarge)
                        },
                        modifier = Modifier.padding(horizontal = 8.dp)
                            .background(if (chosen) FarnamaAccent else Color.Transparent, formShape)
                            .semantics { selected = chosen },
                        trailingIcon = if (chosen) {
                            { Icon(painterResource(R.drawable.ic_check), null, tint = tint) }
                        } else null,
                        onClick = {
                            update(association)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun StartDayCard(day: String) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = formShape,
        color = scheme.surfaceContainer,
        contentColor = scheme.onSurface
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("روز شروع برنامه", style = MaterialTheme.typography.labelLarge)
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = scheme.secondaryContainer,
                    contentColor = scheme.onSecondaryContainer
                ) {
                    Text("خودکار", Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall)
                }
            }
            if (day.isEmpty()) {
                Text("تاریخ شروع را انتخاب کنید", style = MaterialTheme.typography.bodyMedium)
            } else {
                Text(day, style = MaterialTheme.typography.headlineMedium)
            }
        }
    }
}

internal enum class SchedulePicker(val label: String) {
    StartDate("تاریخ شروع"), StartTime("ساعت شروع"), EndDate("تاریخ پایان"), EndTime("ساعت پایان");

    val startsSequence get() = this == StartDate

    fun next(guided: Boolean): SchedulePicker? = if (guided) entries.getOrNull(ordinal + 1) else null
}

@Composable
private fun ScheduleRow(
    dateField: SchedulePicker,
    timeField: SchedulePicker,
    date: String,
    time: String,
    showErrors: Boolean,
    open: (SchedulePicker) -> Unit
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        PickerField(dateField.label, date.ifEmpty { "انتخاب تاریخ" }, R.drawable.ic_calendar,
            showErrors && date.isBlank(), Modifier.weight(1f)) { open(dateField) }
        PickerField(timeField.label, time.ifEmpty { "انتخاب ساعت" }, R.drawable.ic_clock,
            showErrors && time.isBlank(), Modifier.weight(1f)) { open(timeField) }
    }
}

@Composable
private fun ScheduleDialog(
    field: SchedulePicker,
    schedule: EventSchedule,
    guided: Boolean,
    dismiss: () -> Unit,
    confirm: (String) -> Unit
) {
    val action = if (field.next(guided) != null) "تأیید و ادامه" else "تأیید"
    if (field == SchedulePicker.StartDate || field == SchedulePicker.EndDate) {
        val date = if (field == SchedulePicker.StartDate) schedule.startDate else schedule.endDate
        JalaliDatePicker(date, field.label, action, onDismiss = dismiss, onSelect = confirm)
        return
    }

    val time = if (field == SchedulePicker.StartTime) schedule.startTime else schedule.endTime
    var hour by rememberSaveable(field) { mutableIntStateOf(time.substringBefore(':').toIntOrNull() ?: 9) }
    var minute by rememberSaveable(field) { mutableIntStateOf(time.substringAfter(':').toIntOrNull() ?: 0) }
    val clockTheme = if (LocalDarkTheme.current) android.R.style.Theme_Material
        else android.R.style.Theme_Material_Light
    Dialog(onDismissRequest = dismiss) {
        Surface(shape = MaterialTheme.shapes.extraLarge) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(field.label, Modifier.padding(vertical = 14.dp), style = MaterialTheme.typography.titleLarge)
                AndroidView(
                    modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                    factory = { context ->
                        val localized = ContextThemeWrapper(context, clockTheme).apply {
                            applyOverrideConfiguration(Configuration().apply { setLocale(timeLocale) })
                        }
                        AndroidTimePicker(localized).also { clock ->
                            clock.setIs24HourView(true)
                            clock.hour = hour
                            clock.minute = minute
                            clock.setOnTimeChangedListener { _, h, m ->
                                hour = h
                                minute = m
                            }
                        }
                    }
                )
                Row(Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                    TextButton(onClick = dismiss) { Text("انصراف") }
                    Button(
                        onClick = { confirm(String.format(timeLocale, "%02d:%02d", hour, minute)) },
                        colors = ButtonDefaults.buttonColors(FarnamaAccent, OnFarnamaAccent)
                    ) { Text(action) }
                }
            }
        }
    }
}

@Composable
private fun PickerField(
    label: String,
    value: String,
    icon: Int,
    missing: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("$label *", color = if (missing) MaterialTheme.colorScheme.error else LocalContentColor.current)
        OutlinedButton(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            shape = formShape,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            border = if (missing) BorderStroke(2.dp, MaterialTheme.colorScheme.error)
                else ButtonDefaults.outlinedButtonBorder(enabled = true),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.primary
            )
        ) {
            Icon(painterResource(icon), contentDescription = label, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(6.dp))
            Text(value, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
private fun PeoplePage(people: MutableList<EventPerson>, validationAttempt: Int) {
    val state = rememberLazyListState()
    var collapsed by rememberSaveable { mutableStateOf(listOf<String>()) }
    LaunchedEffect(validationAttempt) {
        if (validationAttempt > 0) {
            val index = people.indexOfFirst { !it.hasRequiredFields() }
            if (index >= 0) {
                collapsed = collapsed - people[index].id
                state.scrollToItem(index + 1)
            }
        }
    }
    val ids = people.map { it.id }
    val titles = remember(ids) { List(people.size) { FocusRequester() } }
    val firstNames = remember(ids) { List(people.size) { FocusRequester() } }
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    LazyColumn(
        state = state,
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("استادان، مهمانان و عوامل اجرایی", style = MaterialTheme.typography.titleMedium)
        }
        itemsIndexed(people, key = { _, person -> person.id }) { index, person ->
            val previous = (index - 1 downTo 0).firstOrNull { people[it].id !in collapsed }
            val next = (index + 1 until people.size).firstOrNull { people[it].id !in collapsed }
            PersonCard(index + 1, person,
                showErrors = validationAttempt > 0,
                expanded = person.id !in collapsed,
                toggle = {
                    collapsed = if (person.id in collapsed) collapsed - person.id else collapsed + person.id
                },
                firstNameFocus = firstNames[index],
                titleFocus = titles[index],
                previousPerson = if (previous == null) null else ({
                    scope.launch {
                        state.scrollToItem(previous + 1)
                        titles[previous].requestFocus()
                    }
                }),
                nextPerson = if (next == null) null else ({
                    scope.launch {
                        // The list header occupies item zero.
                        state.scrollToItem(next + 1)
                        firstNames[next].requestFocus()
                    }
                }),
                update = { people[index] = it },
                remove = {
                    focus.clearFocus()
                    collapsed = collapsed - person.id
                    people.removeAt(index)
                })
        }
        item {
            Button(
                onClick = {
                    focus.clearFocus()
                    people.add(EventPerson())
                    scope.launch { state.animateScrollToItem(people.size) }
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                shape = formShape,
                colors = ButtonDefaults.buttonColors(FarnamaAccent, OnFarnamaAccent)
            ) {
                Text("+", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.width(8.dp))
                Text("افزودن فرد")
            }
        }
    }
}

@Composable
private fun PersonCard(
    number: Int,
    person: EventPerson,
    showErrors: Boolean,
    expanded: Boolean,
    toggle: () -> Unit,
    firstNameFocus: FocusRequester,
    titleFocus: FocusRequester,
    previousPerson: (() -> Unit)?,
    nextPerson: (() -> Unit)?,
    update: (EventPerson) -> Unit,
    remove: () -> Unit
) {
    val lastNameFocus = remember { FocusRequester() }
    val generalRoleFocus = remember { FocusRequester() }
    val eventRoleFocus = remember { FocusRequester() }
    val phoneFocus = remember { FocusRequester() }
    var confirming by remember { mutableStateOf(false) }
    val heading = String.format(timeLocale, "فرد %d", number)
    ExpandableCard(
        title = if (expanded) heading else "${person.firstName} ${person.lastName}".trim().ifBlank { heading },
        subtitle = if (expanded) "" else person.eventRole,
        expanded = expanded,
        toggle = toggle,
        action = {
            TextButton(onClick = { if (person.isBlank()) remove() else confirming = true }) {
                Text("حذف", color = MaterialTheme.colorScheme.error)
            }
        }
    ) {
        Column(Modifier.padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.weight(1f)) {
                    Entry("نام", "نام", person.firstName, { update(person.copy(firstName = it)) },
                        required = true, showErrors = showErrors, requester = firstNameFocus, previous = previousPerson, advance = { lastNameFocus.requestFocus() })
                }
                Box(Modifier.weight(1f)) {
                    Entry("نام خانوادگی", "نام خانوادگی", person.lastName, { update(person.copy(lastName = it)) },
                        previous = { firstNameFocus.requestFocus() },
                        required = true, showErrors = showErrors, requester = lastNameFocus, advance = { phoneFocus.requestFocus() })
                }
            }
            Entry("شماره تماس", "09xx xxx xxxx", person.phone, { value ->
                update(person.copy(phone = value.filter { it.isDigit() }.take(11)))
            }, keyboard = KeyboardType.Phone, transformation = phoneTransformation,
                previous = { lastNameFocus.requestFocus() },
                required = true, showErrors = showErrors, requester = phoneFocus,
                advance = { eventRoleFocus.requestFocus() })
            Entry("نقش در برنامه", "مثلاً ناظر یا نیروی اجرایی", person.eventRole,
                { update(person.copy(eventRole = it)) },
                previous = { phoneFocus.requestFocus() },
                required = true, showErrors = showErrors, requester = eventRoleFocus,
                advance = { generalRoleFocus.requestFocus() })
            Entry("نقش عمومی", "مثلاً دانشجو یا عضو هیئت علمی", person.generalRole,
                { update(person.copy(generalRole = it)) },
                previous = { eventRoleFocus.requestFocus() },
                requester = generalRoleFocus, advance = { titleFocus.requestFocus() })
            Entry("سمت", "مثلاً دبیر انجمن یا مدیر گروه", person.title,
                { update(person.copy(title = it)) },
                previous = { generalRoleFocus.requestFocus() },
                requester = titleFocus, advance = nextPerson)
        }
    }
    if (confirming) {
        AlertDialog(
            onDismissRequest = { confirming = false },
            title = { Text("حذف اطلاعات $heading؟") },
            confirmButton = { TextButton(onClick = remove) { Text("حذف") } },
            dismissButton = { TextButton(onClick = { confirming = false }) { Text("انصراف") } }
        )
    }
}

@Composable
private fun PersonSummary(number: Int, person: EventPerson) {
    OutlinedCard(Modifier.fillMaxWidth(), shape = formShape) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                "${person.firstName} ${person.lastName}".trim().ifBlank { String.format(timeLocale, "فرد %d", number) },
                style = MaterialTheme.typography.titleMedium
            )
            listOf(
                "شماره تماس" to groupedPhone(person.phone).let { if (it.isEmpty()) it else "\u2066$it\u2069" },
                "نقش در برنامه" to person.eventRole,
                "نقش عمومی" to person.generalRole,
                "سمت" to person.title
            ).forEach { (label, value) ->
                Text("$label: ${value.ifBlank { "وارد نشده" }}")
            }
        }
    }
}


@Composable
internal fun RequestSummary(request: EventRequest) {
    with(request) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            EventPoster(poster, Modifier.widthIn(max = 300.dp).fillMaxWidth())
        }
        listOf(
            "عنوان برنامه" to title,
            "انجمن برگزارکننده" to organizer,
            "معرفی اجمالی برنامه" to description,
            "تاریخ شروع" to startDate,
            "روز شروع برنامه" to jalaliWeekday(startDate),
            "ساعت شروع" to startTime,
            "تاریخ پایان" to endDate,
            "ساعت پایان" to endTime,
            "مکان برگزاری برنامه" to venue,
            costLabel to groupedCost(cost)
        ).forEach { (label, value) ->
            Column(Modifier.fillMaxWidth()) {
                Text(label, style = MaterialTheme.typography.labelLarge)
                Text(value.ifBlank { "وارد نشده" })
                HorizontalDivider(Modifier.padding(top = 8.dp))
            }
        }
        Text("افراد برنامه", style = MaterialTheme.typography.titleLarge)
        val participants = people
        if (participants.isEmpty()) Text("فردی اضافه نشده است")
        participants.forEachIndexed { index, person ->
            PersonSummary(index + 1, person)
        }
        EventNeedsSummary(needs)
    }
}
