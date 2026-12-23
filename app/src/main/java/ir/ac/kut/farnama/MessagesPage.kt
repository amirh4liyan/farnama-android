package ir.ac.kut.farnama

import android.icu.text.SimpleDateFormat
import android.icu.util.ULocale
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.ac.kut.farnama.ui.theme.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.util.Date
import java.util.UUID

private val mailShape = RoundedCornerShape(16.dp)

@Composable
internal fun MessagesPage(onExit: () -> Unit, initialOutgoing: Boolean = false, startComposing: Boolean = false, model: MessagesViewModel = viewModel()) {
    val mailbox by model.mailbox.collectAsStateWithLifecycle()
    var outgoing by rememberSaveable { mutableStateOf(initialOutgoing) }
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var composing by rememberSaveable { mutableStateOf(startComposing) }
    val selected = mailbox.items.find { it.id == selectedId }
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var busy by remember { mutableStateOf(false) }

    fun back() {
        if (busy) return
        when {
            composing -> composing = false
            selectedId != null -> selectedId = null
            else -> onExit()
        }
    }

    fun perform(block: suspend () -> Unit) {
        if (busy) return
        busy = true
        scope.launch {
            try {
                block()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                scope.launch { snackbar.showSnackbar("ذخیره تغییرات انجام نشد. دوباره تلاش کنید.") }
            } finally {
                busy = false
            }
        }
    }

    LaunchedEffect(selected?.id) {
        if (selected?.unread == true) {
            try {
                model.markRead(selected.id)
            } catch (error: android.database.SQLException) {
                snackbar.showSnackbar("وضعیت خواندن پیام ثبت نشد.")
            }
        }
    }
    BackHandler { back() }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        PageScaffold(
            modifier = Modifier.imePadding(),
            topBar = {
                val title = when {
                    composing -> if (selected == null) "پیام جدید" else "پاسخ به پیام"
                    selected != null -> "جزئیات پیام"
                    else -> "پیام‌ها"
                }
                PageToolbar(title, ::back, if (composing || selected != null) "بازگشت" else "خانه",
                    enabled = !busy,
                    backPage = when {
                        composing && selectedId != null -> null
                        !composing && selectedId == null -> Page.Home
                        outgoing -> Page.Outbox
                        else -> Page.Inbox
                    })
            },
            snackbarHostState = snackbar,
            floatingActionButton = {
                if (!composing && selectedId == null) {
                    ExtendedFloatingActionButton(
                        modifier = Modifier.showPageCodeOnLongPress(Page.Compose.code),
                        onClick = { composing = true },
                        containerColor = FarnamaAccent, contentColor = OnFarnamaAccent,
                        icon = { Text("+", style = MaterialTheme.typography.headlineSmall) },
                        text = { Text("پیام جدید") }
                    )
                }
            },
            floatingActionButtonPosition = FabPosition.Start
        ) { padding ->
            Box(Modifier.padding(padding).fillMaxSize().roundedPageContent(), contentAlignment = Alignment.TopCenter) {
                Column(Modifier.widthIn(max = 600.dp).fillMaxSize().padding(horizontal = 20.dp).padding(top = 12.dp)) {
                    when {
                        mailbox.loading -> LinearProgressIndicator(Modifier.fillMaxWidth())
                        mailbox.failed -> Text("پیام‌ها خوانده نشدند. صفحه را دوباره باز کنید.")
                        composing -> MessageEditor(selected, busy) { id, contact, subject, body ->
                            perform {
                                model.queue(id, contact, subject, body)
                                composing = false
                                selectedId = null
                                outgoing = true
                            }
                        }
                        selected != null -> MessageDetails(selected, busy, reply = { composing = true }) {
                            perform {
                                model.cancel(selected.id)
                                selectedId = null
                            }
                        }
                        else -> {
                            PrimaryTabRow(selectedTabIndex = if (outgoing) 1 else 0) {
                                Tab(selected = !outgoing, onClick = { outgoing = false },
                                    modifier = Modifier.showPageCodeOnLongPress(Page.Inbox.code),
                                    text = { Text("دریافتی") })
                                Tab(selected = outgoing, onClick = { outgoing = true },
                                    modifier = Modifier.showPageCodeOnLongPress(Page.Outbox.code),
                                    text = { Text("خروجی") })
                            }
                            val messages = mailbox.items.filter { (it.state != MessageState.INBOX) == outgoing }
                            if (messages.isEmpty()) {
                                Column(Modifier.fillMaxSize().padding(bottom = 84.dp),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(painterResource(R.drawable.ic_messages), null, Modifier.size(44.dp))
                                    Text(if (outgoing) "صندوق خروجی خالی است" else "هنوز پیامی دریافت نکرده‌اید",
                                        Modifier.padding(top = 16.dp), style = MaterialTheme.typography.titleMedium)
                                    Text(if (outgoing) "برای نوشتن پیام، «پیام جدید» را بزنید."
                                        else "رسید تأیید درخواست‌ها اینجا نمایش داده می‌شود.",
                                        textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium)
                                }
                            } else {
                                key(outgoing) {
                                    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp),
                                        contentPadding = PaddingValues(top = 16.dp, bottom = 96.dp)) {
                                        items(messages, key = { it.id }) { message ->
                                            OutlinedCard(onClick = { selectedId = message.id }, shape = mailShape) {
                                                Column(Modifier.fillMaxWidth().padding(16.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    MessageHeader(message)
                                                    Text(message.subject, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                                        fontWeight = if (message.unread) FontWeight.Bold else FontWeight.Medium)
                                                    Text(message.body, maxLines = 2, overflow = TextOverflow.Ellipsis,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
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
        }
    }
}

@Composable
private fun MessageHeader(message: Message) {
    val date = remember(message.timestamp) {
        SimpleDateFormat("yyyy/MM/dd  HH:mm", ULocale("fa_IR@calendar=persian")).format(Date(message.timestamp))
    }
    Text(if (message.state == MessageState.INBOX) "از: ${message.contact}" else "به: ${message.contact}",
        style = MaterialTheme.typography.titleSmall)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(date, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
        val label = when {
            message.unread -> "خوانده نشده"
            message.state == MessageState.QUEUED -> "در انتظار ارسال"
            message.state == MessageState.SENT -> "ارسال شده"
            else -> null
        }
        if (label != null) {
            val queued = message.state == MessageState.QUEUED
            Surface(shape = mailShape, color = if (queued) FarnamaYellow else FarnamaAccent,
                contentColor = if (queued) OnFarnamaYellow else OnFarnamaAccent) {
                Text(label, Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun MessageEditor(
    reply: Message?, busy: Boolean, queue: (String, String, String, String) -> Unit
) {
    val id = rememberSaveable { UUID.randomUUID().toString() }
    var contact by rememberSaveable { mutableStateOf(reply?.contact.orEmpty()) }
    var subject by rememberSaveable { mutableStateOf(reply?.let { "پاسخ: ${it.subject}" }.orEmpty()) }
    var body by rememberSaveable { mutableStateOf("") }
    val recipientFocus = remember { FocusRequester() }
    val subjectFocus = remember { FocusRequester() }
    val bodyFocus = remember { FocusRequester() }
    Column(Modifier.verticalScroll(rememberScrollState()).padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Entry("گیرنده", "نام کاربری یا شماره دانشجویی", contact, { contact = it },
            requester = recipientFocus, advance = { subjectFocus.requestFocus() })
        Entry("موضوع", "موضوع پیام", subject, { subject = it },
            requester = subjectFocus, previous = { recipientFocus.requestFocus() },
            advance = { bodyFocus.requestFocus() })
        Entry("متن پیام", "پیام خود را بنویسید", body, { body = it },
            multiline = true, requester = bodyFocus, previous = { subjectFocus.requestFocus() })
        Text("پیام در صندوق خروجی این دستگاه ذخیره می‌شود. ارسال به گیرنده هنوز فعال نیست.",
            style = MaterialTheme.typography.bodyMedium)
        Button(onClick = { queue(id, contact, subject, body) },
            enabled = !busy && contact.isNotBlank() && subject.isNotBlank() && body.isNotBlank(),
            modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp), shape = mailShape,
            colors = ButtonDefaults.buttonColors(FarnamaAccent, OnFarnamaAccent)) {
            Text("افزودن به صف ارسال")
        }
    }
}

@Composable
private fun MessageDetails(message: Message, busy: Boolean, reply: () -> Unit, cancel: () -> Unit) {
    var confirming by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.verticalScroll(rememberScrollState()).padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        MessageHeader(message)
        HorizontalDivider()
        Text(message.subject, style = MaterialTheme.typography.titleLarge)
        Text(message.body)
        if (message.state == MessageState.INBOX && !message.systemNotice) {
            Button(onClick = reply, colors = ButtonDefaults.buttonColors(FarnamaAccent, OnFarnamaAccent)) {
                Text("پاسخ")
            }
        }
        if (message.state == MessageState.QUEUED) {
            TextButton(onClick = { confirming = true }, enabled = !busy) {
                Text("حذف از صف ارسال", color = MaterialTheme.colorScheme.error)
            }
        }
    }
    if (confirming) {
        AlertDialog(onDismissRequest = { confirming = false },
            title = { Text("پیام از صف ارسال حذف شود؟") },
            confirmButton = { TextButton(onClick = { confirming = false; cancel() }) { Text("حذف") } },
            dismissButton = { TextButton(onClick = { confirming = false }) { Text("انصراف") } })
    }
}
