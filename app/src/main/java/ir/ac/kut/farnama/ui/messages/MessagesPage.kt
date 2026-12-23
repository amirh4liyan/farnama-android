package ir.ac.kut.farnama.ui.messages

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
import ir.ac.kut.farnama.*
import ir.ac.kut.farnama.R
import ir.ac.kut.farnama.domain.*
import ir.ac.kut.farnama.ui.theme.*
import java.util.Date

private val mailShape = RoundedCornerShape(16.dp)

@Composable
internal fun MessagesPage(onExit: () -> Unit, model: MessagesViewModel) {
    val state by model.state.collectAsStateWithLifecycle()
    MessagesScreen(state, onExit, model::onAction)
}

@Composable
internal fun MessagesScreen(mailbox: MessagesUiState, onExit: () -> Unit, onAction: (MailAction) -> Unit) {
    val (outgoing, selectedId, draft) = mailbox.session
    val composing = draft != null
    val selected = mailbox.selected
    val busy = mailbox.busy
    val snackbar = remember { SnackbarHostState() }

    fun back() {
        if (busy) return
        if (composing || selectedId != null) onAction(MailAction.Back) else onExit()
    }

    LaunchedEffect(mailbox.error) {
        val message = when (mailbox.error) {
            MailError.READ -> "وضعیت خواندن پیام ثبت نشد."
            MailError.WRITE -> "ذخیره تغییرات انجام نشد. دوباره تلاش کنید."
            null -> return@LaunchedEffect
        }
        snackbar.showSnackbar(message)
        onAction(MailAction.ErrorShown)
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
                        !composing && selectedId == null -> null
                        outgoing -> Page.Outbox
                        else -> Page.Inbox
                    })
            },
            snackbarHostState = snackbar,
            floatingActionButton = {
                if (!composing && selectedId == null) {
                    ExtendedFloatingActionButton(
                        modifier = Modifier.showPageCodeOnLongPress(Page.Compose.code),
                        onClick = { onAction(MailAction.Compose) },
                        containerColor = FarnamaAccent, contentColor = OnFarnamaAccent,
                        icon = { Text("+", style = MaterialTheme.typography.headlineSmall) },
                        text = { Text("پیام جدید") }
                    )
                }
            },
            floatingActionButtonPosition = FabPosition.Start
        ) { padding ->
            Box(Modifier.padding(padding).fillMaxSize().roundedPageContent(), contentAlignment = Alignment.TopCenter) {
                PageTransition(
                    target = draft to selected,
                    modifier = Modifier.widthIn(max = 600.dp).padding(horizontal = 20.dp).padding(top = 12.dp),
                    contentKey = { (writing, message) -> (writing != null) to (writing?.id ?: message?.id) }
                ) { (writing, message) ->
                    Column(Modifier.fillMaxSize()) {
                        when {
                            mailbox.loading -> LinearProgressIndicator(Modifier.fillMaxWidth())
                            mailbox.failed -> Text("پیام‌ها خوانده نشدند. صفحه را دوباره باز کنید.")
                            writing != null -> MessageEditor(writing, busy,
                                update = { onAction(MailAction.Edit(it)) },
                                queue = { onAction(MailAction.Queue) })
                            message != null -> MessageDetails(message, busy,
                                reply = { onAction(MailAction.Compose) },
                                cancel = { onAction(MailAction.Cancel) })
                            else -> {
                                PrimaryTabRow(selectedTabIndex = if (outgoing) 1 else 0) {
                                    Tab(selected = !outgoing, onClick = { onAction(MailAction.SwitchTab(false)) },
                                        modifier = Modifier.showPageCodeOnLongPress(Page.Inbox.code),
                                        text = { Text("دریافتی") })
                                    Tab(selected = outgoing, onClick = { onAction(MailAction.SwitchTab(true)) },
                                        modifier = Modifier.showPageCodeOnLongPress(Page.Outbox.code),
                                        text = { Text("خروجی") })
                                }
                                PageTransition(outgoing) { sent ->
                                    MessageList(if (sent) mailbox.outbox else mailbox.inbox, sent) {
                                        onAction(MailAction.Open(it))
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
private fun MessageList(messages: List<Message>, outgoing: Boolean, open: (String) -> Unit) {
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
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 96.dp)) {
            items(messages, key = { it.id }) { message ->
                OutlinedCard(onClick = { open(message.id) }, shape = mailShape) {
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
    draft: MessageDraft, busy: Boolean, update: (MessageDraft) -> Unit, queue: () -> Unit
) {
    val recipientFocus = remember { FocusRequester() }
    val subjectFocus = remember { FocusRequester() }
    val bodyFocus = remember { FocusRequester() }
    Column(Modifier.verticalScroll(rememberScrollState()).padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Entry("گیرنده", "نام کاربری یا شماره دانشجویی", draft.contact, { update(draft.copy(contact = it)) },
            requester = recipientFocus, advance = { subjectFocus.requestFocus() })
        Entry("موضوع", "موضوع پیام", draft.subject, { update(draft.copy(subject = it)) },
            requester = subjectFocus, previous = { recipientFocus.requestFocus() },
            advance = { bodyFocus.requestFocus() })
        Entry("متن پیام", "پیام خود را بنویسید", draft.body, { update(draft.copy(body = it)) },
            multiline = true, requester = bodyFocus, previous = { subjectFocus.requestFocus() })
        Text("پیام در صندوق خروجی این دستگاه ذخیره می‌شود. ارسال به گیرنده هنوز فعال نیست.",
            style = MaterialTheme.typography.bodyMedium)
        Button(onClick = queue,
            enabled = !busy && draft.complete,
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
