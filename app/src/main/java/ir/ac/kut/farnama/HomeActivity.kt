package ir.ac.kut.farnama

import android.content.ClipData
import androidx.activity.compose.BackHandler
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import ir.ac.kut.farnama.ui.theme.AppFont
import ir.ac.kut.farnama.ui.theme.LocalTextPreferences
import ir.ac.kut.farnama.ui.theme.TextPreferences
import kotlin.math.roundToInt
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.semantics.contentDescription
import ir.ac.kut.farnama.ui.theme.Accent
import ir.ac.kut.farnama.ui.theme.LocalAccent
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Surface
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.Switch
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import ir.ac.kut.farnama.ui.theme.LocalDarkTheme
import androidx.compose.material3.Badge
import androidx.compose.ui.text.style.TextAlign
import ir.ac.kut.farnama.ui.theme.FarnamaYellow
import ir.ac.kut.farnama.ui.theme.OnFarnamaYellow
import java.util.Locale
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.BottomAppBarDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.ac.kut.farnama.ui.theme.FarnamaAccent
import ir.ac.kut.farnama.ui.theme.OnFarnamaAccent
import ir.ac.kut.farnama.ui.theme.FarnamaTheme
import kotlinx.coroutines.launch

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

private val homeSections = listOf(
    listOf(HomeAction.Upcoming, HomeAction.Announcements),
    listOf(HomeAction.Tasks, HomeAction.Requests, HomeAction.Messages),
    listOf(HomeAction.Elections, HomeAction.Groups)
)

internal enum class Page(val code: String, val label: String, val action: HomeAction? = null) {
    Home("100", "خانه"),
    Upcoming("101", HomeAction.Upcoming.label, HomeAction.Upcoming),
    Announcements("102", HomeAction.Announcements.label, HomeAction.Announcements),
    Guide("103", HomeAction.CodeGuide.label, HomeAction.CodeGuide),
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

private val guideSections = listOf(
    "عمومی" to Page.entries.filter { it.code.startsWith("1") }.associate { it.code to it.label },
    "درخواست‌ها" to Page.entries.filter { it.code.startsWith("2") }.associate { it.code to it.label },
    "پیام‌ها" to Page.entries.filter { it.code.startsWith("3") }.associate { it.code to it.label },
    "تشکل‌ها" to (mapOf(Page.Groups.code to Page.Groups.label) + associationCodes),
    "انتخابات" to mapOf(Page.Elections.code to Page.Elections.label)
)

@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    pendingCount: Int = 0,
    unreadCount: Int = 0,
    onTextChange: (TextPreferences) -> Unit,
    onAccentChange: (Accent) -> Unit,
    onThemeChange: (Boolean) -> Unit
) {
    var code by rememberSaveable { mutableStateOf("") }
    var destination by rememberSaveable { mutableStateOf(Page.Home.code) }
    val exit = { destination = Page.Home.code }

    PageTransition(destination, modifier) { route ->
        when (val page = Page.entries.find { it.code == route }) {
            Page.Guide -> CodeGuidePage(exit) { destination = it }
            Page.Settings -> SettingsPage(exit, onAccentChange, onTextChange)
            Page.Upcoming -> UpcomingEventsPage(onExit = exit)
            Page.Announcements -> AnnouncementsPage(onExit = exit)
            Page.Elections -> ElectionsPage(onExit = exit)
            Page.Groups, null -> UniversityGroupsPage(exit, associationCodes[route])
            Page.Inbox, Page.Outbox, Page.Compose -> MessagesPage(
                onExit = exit, initialOutgoing = page == Page.Outbox, startComposing = page == Page.Compose
            )
            Page.Tasks, Page.Requests, Page.NewRequest -> RequestsPage(
                onExit = exit, tasksOnly = page == Page.Tasks, startNew = page == Page.NewRequest
            )
            Page.About -> AboutPage(exit)
            Page.Home -> HomeDashboard(
                pendingCount, unreadCount, onThemeChange,
                code = code, onCodeChange = { code = it }, navigate = { destination = it }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeDashboard(
    pendingCount: Int,
    unreadCount: Int,
    onThemeChange: (Boolean) -> Unit,
    code: String,
    onCodeChange: (String) -> Unit,
    navigate: (String) -> Unit
) {
    val focusManager = LocalFocusManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun showMessage(message: String) {
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    fun submitCode() {
        when {
            code.isEmpty() -> showMessage("کد را وارد کنید")
            guideSections.none { code in it.second } -> showMessage("کد نامعتبر است. راهنمای کدها را ببینید.")
            else -> {
                snackbarHostState.currentSnackbarData?.dismiss()
                navigate(code)
                onCodeChange("")
                focusManager.clearFocus()
            }
        }
    }

    PageScaffold(
        topBar = {
            CenterAlignedTopAppBar(
                colors = toolbarColors(),
                title = { Text("فرنما") },
                navigationIcon = {
                    IconButton(onClick = { navigate(Page.Guide.code) },
                        modifier = Modifier.showPageCodeOnLongPress(Page.Guide.code)) {
                        Icon(painterResource(HomeAction.CodeGuide.icon), HomeAction.CodeGuide.label)
                    }
                },
                actions = {
                    HomeMenu(onThemeChange) { navigate(it.code) }
                }
            )
        },
        bottomBar = {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                BottomAppBar(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    actions = {
                        TextField(
                            value = code,
                            onValueChange = { input ->
                                val digits = input.trim()
                                if (digits.length <= 3 && digits.all { it.isDigit() }) {
                                    onCodeChange(digits.map { it.digitToInt() }.joinToString(""))
                                }
                            },
                            placeholder = { Text("کد را وارد کنید") },
                            leadingIcon = { Icon(painterResource(R.drawable.ic_arrow_forward), contentDescription = null) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { submitCode() }),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    },
                    floatingActionButton = {
                        FloatingActionButton(
                            onClick = { submitCode() },
                            containerColor = FarnamaAccent,
                            contentColor = OnFarnamaAccent,
                            elevation = FloatingActionButtonDefaults.bottomAppBarFabElevation()
                        ) {
                            Icon(painterResource(R.drawable.ic_check), contentDescription = "ثبت کد")
                        }
                    },
                    // Lift the bar above the keyboard while typing a code
                    windowInsets = BottomAppBarDefaults.windowInsets.union(WindowInsets.ime)
                )
            }
        },
        snackbarHostState = snackbarHostState
    ) { innerPadding ->
        BoxWithConstraints(
            contentAlignment = BiasAlignment(0f, -0.1f),
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .roundedPageContent()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .width(minOf(maxWidth * 0.85f, 440.dp))
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 16.dp)
            ) {
                homeSections.forEachIndexed { index, section ->
                    if (index > 0) HorizontalDivider()
                    section.forEach { action ->
                        val count = when (action) {
                            HomeAction.Tasks -> pendingCount
                            HomeAction.Messages -> unreadCount
                            else -> 0
                        }
                        val target = Page.entries.single { it.action == action }
                        HomeSectionButton(action, count, target.code) {
                            navigate(target.code)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeMenu(onThemeChange: (Boolean) -> Unit, navigate: (Page) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val dark = LocalDarkTheme.current
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box {
            IconButton(onClick = { expanded = true }) {
                Icon(painterResource(R.drawable.ic_more_vert), contentDescription = "گزینه‌های بیشتر")
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                DropdownMenuItem(
                    text = { Text("حالت تاریک") },
                    trailingIcon = { Switch(checked = dark, onCheckedChange = null) },
                    modifier = Modifier.semantics { stateDescription = if (dark) "روشن" else "خاموش" },
                    onClick = {
                        expanded = false
                        onThemeChange(!dark)
                    }
                )
                DropdownMenuItem(
                    text = { Text(Page.Settings.label) },
                    modifier = Modifier.showPageCodeOnLongPress(Page.Settings.code),
                    onClick = {
                        expanded = false
                        navigate(Page.Settings)
                    }
                )
                DropdownMenuItem(
                    text = { Text(Page.About.label) },
                    modifier = Modifier.showPageCodeOnLongPress(Page.About.code),
                    onClick = {
                        expanded = false
                        navigate(Page.About)
                    }
                )
            }
        }
    }
}

@Composable
private fun AboutPage(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    fun copyEmail(email: String) {
        scope.launch {
            clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("ایمیل", email)))
            snackbar.showBriefMessage("کپی شد")
        }
    }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        PageScaffold(snackbarHostState = snackbar, topBar = { PageToolbar(Page.About.label, onBack) }) { padding ->
            Box(Modifier.padding(padding).fillMaxSize().roundedPageContent(),
                contentAlignment = Alignment.TopCenter) {
                Column(
                    Modifier.widthIn(max = 600.dp).fillMaxWidth()
                        .verticalScroll(rememberScrollState()).padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text("فرنما", style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary)
                    Text("فرنما برای ارتباط دانشجویان، انجمن‌های علمی و معاونت فرهنگی دانشگاه طراحی شده است.")
                    Text("در فرنما می‌توانید رویدادها و اطلاعیه‌ها را ببینید، با تشکل‌های دانشگاه آشنا شوید و درخواست برگزاری رویداد را ثبت و پیگیری کنید.")
                    HorizontalDivider()
                    Text("فرنما در ترم مهر سال ۱۴۰۵ به عنوان پروژه درس مهندسی نرم‌افزار و با راهنمایی‌های دکتر سودابه محمدی توسعه یافته است.")
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("توسعه‌دهندگان", style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary)
                            DeveloperRow("نام", "ایمیل", header = true)
                            HorizontalDivider()
                            DeveloperRow("زهرا میرزایی")
                            HorizontalDivider()
                            DeveloperRow("امیرمهدی عزیزی")
                            HorizontalDivider()
                            DeveloperRow("امیرحسین عالیان", "alianmail81@gmail.com", onCopy = ::copyEmail)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DeveloperRow(
    name: String,
    email: String? = null,
    header: Boolean = false,
    onCopy: ((String) -> Unit)? = null
) {
    val style = if (header) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(name, Modifier.weight(2f), style = style, textAlign = TextAlign.Center)
        Box(Modifier.weight(3f), contentAlignment = Alignment.Center) {
            if (onCopy == null || email == null) {
                Text(email ?: "—", style = style)
            } else {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Box(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            .clickable(role = Role.Button, onClickLabel = "کپی ایمیل") { onCopy(email) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(email, style = style, textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsPage(
    onBack: () -> Unit,
    onAccentChange: (Accent) -> Unit,
    onTextChange: (TextPreferences) -> Unit
) {
    BackHandler(onBack = onBack)
    val accent = LocalAccent.current
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        PageScaffold(
            topBar = { PageToolbar(Page.Settings.label, onBack) }
        ) { padding ->
            Box(Modifier.padding(padding).fillMaxSize().roundedPageContent(), contentAlignment = Alignment.TopCenter) {
                Column(Modifier.widthIn(max = 600.dp).fillMaxWidth().verticalScroll(rememberScrollState())) {
                    Text("رنگ اصلی برنامه", Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                        style = MaterialTheme.typography.titleMedium)
                    Surface(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        BoxWithConstraints(Modifier.fillMaxWidth().padding(8.dp)) {
                            val columns = when {
                                maxWidth >= 480.dp -> 10
                                maxWidth >= 240.dp -> 5
                                else -> (maxWidth / 48.dp).toInt().coerceAtLeast(1)
                            }
                            Column(Modifier.fillMaxWidth().selectableGroup(),
                                horizontalAlignment = Alignment.CenterHorizontally) {
                                Accent.entries.chunked(columns).forEach { row ->
                                    Row {
                                        row.forEach { option ->
                                            AccentSwatch(option, option == accent) { onAccentChange(option) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    TextSettings(onTextChange)
                }
            }
        }
    }
}

@Composable
private fun TextSettings(onChange: (TextPreferences) -> Unit) {
    val current = LocalTextPreferences.current
    val sizes = TextPreferences.sizes
    val percent = String.format(Locale.forLanguageTag("fa-IR"), "%d٪", current.percent)
    Column(Modifier.padding(16.dp)) {
        Text("اندازهٔ متن  $percent", style = MaterialTheme.typography.titleMedium)
        Slider(
            value = current.percent.toFloat(),
            valueRange = sizes.first.toFloat()..sizes.last.toFloat(),
            steps = sizes.count() - 2,
            onValueChange = { value ->
                val size = sizes.first + ((value - sizes.first) / sizes.step).roundToInt() * sizes.step
                if (size != current.percent) onChange(current.copy(percent = size))
            },
            modifier = Modifier.semantics {
                contentDescription = "اندازهٔ متن"
                stateDescription = percent
            }
        )
        Surface(
            color = FarnamaAccent,
            contentColor = OnFarnamaAccent,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("به فرنما خوش آمدید", Modifier.padding(16.dp),
                textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge)
        }
        Text("قلم برنامه", Modifier.padding(vertical = 12.dp), style = MaterialTheme.typography.titleMedium)
        Column(Modifier.selectableGroup()) {
            AppFont.entries.forEach { font ->
                val selected = current.font == font
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 52.dp)
                        .selectable(selected, role = Role.RadioButton) { onChange(current.copy(font = font)) }
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(selected, onClick = null)
                    Text(font.label, Modifier.padding(start = 16.dp), fontFamily = font.family)
                }
            }
        }
    }
}

@Composable
private fun AccentSwatch(option: Accent, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(48.dp)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = option.label },
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Box(Modifier.size(38.dp).border(3.dp, option.swatch, CircleShape))
        }
        Box(Modifier.size(26.dp).background(option.swatch, CircleShape))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CodeGuidePage(onBack: () -> Unit, onOpen: (String) -> Unit) {
    BackHandler(onBack = onBack)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        PageScaffold(
            topBar = { PageToolbar(HomeAction.CodeGuide.label, onBack) }
        ) { padding ->
            BoxWithConstraints(Modifier.padding(padding).fillMaxSize().roundedPageContent(), contentAlignment = Alignment.TopCenter) {
                val columns = if (maxWidth >= 680.dp) 2 else 1
                Column(
                    Modifier.widthIn(max = 920.dp).fillMaxWidth()
                        .verticalScroll(rememberScrollState()).padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text("کد سه‌رقمی را در صفحهٔ خانه وارد کنید و تیک را بزنید یا همین‌جا روی نام صفحه بزنید.",
                        style = MaterialTheme.typography.bodyMedium)
                    Text("برای دیدن کد مستقیم هر صفحه، دکمهٔ آن را چند لحظه نگه دارید.",
                        style = MaterialTheme.typography.bodyMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                        guideSections.chunked((guideSections.size + columns - 1) / columns).forEach { sections ->
                            Column(Modifier.weight(1f)) {
                                sections.forEach { (title, items) ->
                                    HorizontalDivider()
                                    Text(title, Modifier.padding(vertical = 12.dp),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary)
                                    items.forEach { (number, label) ->
                                        Row(
                                            Modifier.fillMaxWidth().showPageCodeOnLongPress(number).clickable { onOpen(number) }
                                                .heightIn(min = 48.dp).padding(horizontal = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(label, Modifier.weight(1f).padding(end = 8.dp))
                                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    number.forEach { digit ->
                                                        Surface(
                                                            shape = RoundedCornerShape(5.dp),
                                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                                            shadowElevation = 2.dp
                                                        ) {
                                                            Text(('۰' + digit.digitToInt()).toString(),
                                                                Modifier.widthIn(min = 28.dp).padding(vertical = 4.dp),
                                                                textAlign = TextAlign.Center,
                                                                style = MaterialTheme.typography.titleMedium)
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
    }
}

@Composable
private fun HomeSectionButton(action: HomeAction, count: Int, code: String, onClick: () -> Unit) {
    val highlighted = count > 0
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (highlighted) FarnamaYellow else FarnamaAccent,
            contentColor = if (highlighted) OnFarnamaYellow else OnFarnamaAccent
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp).showPageCodeOnLongPress(code)
    ) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Icon(painterResource(action.icon), null, Modifier.align(androidx.compose.ui.AbsoluteAlignment.CenterRight).size(24.dp))
            Text(action.label, Modifier.padding(horizontal = 36.dp),
                style = MaterialTheme.typography.titleMedium, fontSize = 18.sp,
                textAlign = TextAlign.Center)
            if (count > 0) {
                Badge(Modifier.align(androidx.compose.ui.AbsoluteAlignment.CenterLeft), containerColor = OnFarnamaYellow,
                    contentColor = FarnamaYellow) {
                    Text(String.format(Locale.forLanguageTag("fa-IR"), "%d", count))
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun HomeScreenPreview() {
    FarnamaTheme {
        HomeScreen(onTextChange = {}, onThemeChange = {}, onAccentChange = {})
    }
}
