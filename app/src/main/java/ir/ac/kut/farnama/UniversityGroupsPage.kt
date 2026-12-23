package ir.ac.kut.farnama

import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import ir.ac.kut.farnama.ui.theme.FarnamaAccent
import ir.ac.kut.farnama.ui.theme.OnFarnamaAccent
import java.util.Locale

private data class CentralMember(val name: String, val isSecretary: Boolean = false, val phone: String? = null)

private data class Association(
    val code: String,
    val name: String,
    val introduction: String? = null,
    val logo: Int? = null,
    val foundingDate: String? = null,
    val facultyAdvisor: String? = null,
    val advisorPhone: String? = null,
    val centralMembers: List<CentralMember> = emptyList()
)

private val scientificGroups = listOf(
    Association("401", "انجمن علمی کامپیوتر",
        "دانشجویان علاقه‌مند به علوم و مهندسی کامپیوتر می‌توانند در این انجمن دربارهٔ طراحی الگوریتم، توسعهٔ نرم‌افزار و هوش مصنوعی تبادل تجربه کنند.",
        logo = R.drawable.ssc_transparent,
        facultyAdvisor = "دکتر وحید قاسمی",
        centralMembers = listOf(
            CentralMember("امیرحسین عالیان", isSecretary = true),
            CentralMember("یوسف قضاوی زاده"),
            CentralMember("معصومه طاهری"),
            CentralMember("امیرمهدی عزیزی"),
            CentralMember("زهرا میرزایی")
        )
    ),
    Association("402", "انجمن علمی برق",
        "طراحی مدار، مخابرات و سیستم‌های کنترل از موضوع‌هایی هستند که دانشجویان برق می‌توانند در کنار هم بررسی کنند."),
    Association("403", "انجمن علمی عمران",
        "دانشجویان عمران می‌توانند با بررسی پروژه‌های واقعی، رابطهٔ میان طراحی سازه، انتخاب مصالح و اجرای ساختمان را بهتر بشناسند."),
    Association("404", "انجمن علمی مکانیک",
        "از طراحی قطعه تا تحلیل حرکت و انتقال حرارت، موضوعات مهندسی مکانیک فرصت‌های متنوعی برای پروژه‌های دانشجویی فراهم می‌کنند."),
    Association("405", "انجمن علمی فیزیک مهندسی",
        "این حوزه به کاربرد مفاهیم فیزیک در مهندسی می‌پردازد. نور، مواد و ابزارهای اندازه‌گیری از موضوعات مناسب برای پژوهش گروهی هستند."),
    Association("406", "انجمن علمی صنایع",
        "دانشجویان صنایع می‌توانند با مدل‌سازی و تحلیل داده، راه‌های بهبود فرایندها و استفادهٔ بهتر از منابع را بررسی کنند."),
    Association("407", "انجمن علمی شیمی",
        "شناخت ساختار و خواص مواد و کاربرد شیمی در صنعت و محیط زیست از زمینه‌های گفت‌وگو و همکاری دانشجویان شیمی است.")
)

private val otherGroups = listOf(
    Association("408", "بسیج دانشجویی"),
    Association("409", "هیئت مکتب‌الزهرا")
)

private val associations = scientificGroups + otherGroups
internal val associationCodes = associations.associate { it.code to it.name }
internal val scientificAssociations = scientificGroups.map { it.name }

private val groupSections = listOf(
    "انجمن‌های علمی" to scientificAssociations,
    "شورای صنفی و رفاهی" to emptyList(),
    "کانون‌ها فرهنگی" to emptyList(),
    "سایر تشکل‌ها" to otherGroups.map { it.name }
)

@Composable
internal fun UniversityGroupsPage(onExit: () -> Unit, initialName: String? = null) {
    var selectedName by rememberSaveable { mutableStateOf(initialName) }
    val selected = associations.find { it.name == selectedName }
    val savedPages = rememberSaveableStateHolder()
    fun back() {
        if (selected == null) onExit() else selectedName = null
    }
    BackHandler(onBack = ::back)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        PageScaffold(topBar = {
            PageToolbar(selected?.name ?: "تشکل‌های دانشگاه", ::back,
                if (selected == null) "خانه" else "بازگشت",
                backPage = if (selected == null) Page.Home else Page.Groups)
        }) { padding ->
            Box(Modifier.padding(padding).fillMaxSize().roundedPageContent(), contentAlignment = Alignment.TopCenter) {
                PageTransition(selected, Modifier.widthIn(max = 600.dp)
                    .padding(horizontal = 20.dp).padding(top = 12.dp)) { association ->
                    if (association == null) {
                        savedPages.SaveableStateProvider("directory") {
                            GroupDirectory { selectedName = it }
                        }
                    } else {
                        AssociationDetails(association)
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupDirectory(onOpen: (String) -> Unit) {
    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        groupSections.forEachIndexed { index, (title, groups) ->
            var expanded by rememberSaveable { mutableStateOf(index == 0) }
            ExpandableCard(
                title = title,
                expanded = expanded,
                toggle = { expanded = !expanded },
                action = {
                    Surface(shape = CircleShape, color = FarnamaAccent, contentColor = OnFarnamaAccent) {
                        Box(Modifier.size(30.dp), contentAlignment = Alignment.Center) {
                            Text(String.format(Locale.forLanguageTag("fa-IR"), "%d", groups.size),
                                style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            ) {
                if (groups.isEmpty()) {
                    Text("هنوز اطلاعاتی برای این بخش ثبت نشده است.",
                        Modifier.padding(top = 14.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                groups.forEachIndexed { itemIndex, name ->
                    val association = associations.first { it.name == name }
                    if (itemIndex > 0) HorizontalDivider()
                    Row(Modifier.fillMaxWidth()
                        .showPageCodeOnLongPress(association.code)
                        .clickable(role = Role.Button) { onOpen(name) }
                        .heightIn(min = 56.dp).padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Surface(Modifier.size(44.dp), shape = CircleShape,
                            color = FarnamaAccent, contentColor = OnFarnamaAccent) {
                            AssociationLogo(association)
                        }
                        Text(name, Modifier.weight(1f))
                        Icon(painterResource(R.drawable.ic_arrow_forward), contentDescription = null,
                            modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun AssociationDetails(association: Association) {
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        OutlinedCard(
            modifier = Modifier.fillMaxWidth().aspectRatio(1f),
            colors = CardDefaults.outlinedCardColors(containerColor = FarnamaAccent, contentColor = OnFarnamaAccent)
        ) {
            Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                AssociationLogo(association)
            }
        }
        if (association in otherGroups) {
            Text(association.introduction ?: "هنوز اطلاعاتی برای این تشکل ثبت نشده است.",
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            return@Column
        }
        OutlinedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("معرفی انجمن", style = MaterialTheme.typography.titleMedium)
                Text(association.introduction.orEmpty())
                HorizontalDivider()
                AssociationField("تاریخ تأسیس انجمن", association.foundingDate)
            }
        }
        AssociationPeopleCard(association)
    }
}

@Composable
private fun AssociationField(label: String, value: String?) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Text(value?.takeIf { it.isNotBlank() } ?: "ثبت نشده است",
            style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun AssociationPeopleCard(association: Association) {
    val secretary = association.centralMembers.firstOrNull { it.isSecretary }
    val others = association.centralMembers.filterNot { it.isSecretary }
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("افراد انجمن", style = MaterialTheme.typography.titleMedium)
            HorizontalDivider()
            Text("استاد مشاور انجمن")
            PersonName(association.facultyAdvisor) { PhoneNumber(association.advisorPhone) }
            Text("دبیر انجمن")
            PersonName(secretary?.name) { PhoneNumber(secretary?.phone) }
            Text("سایر اعضای مرکزی")
            val names = others.map { it.name }.ifEmpty { List(4) { "" } }
            names.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    pair.forEach { name ->
                        PersonName(name, Modifier.weight(1f).fillMaxHeight())
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun PhoneNumber(phone: String?) {
    val display = phone?.trim()?.takeIf { it.isNotEmpty() }?.let {
        val number = if (it.length == 11 && it.all(Char::isDigit)) groupedPhone(it) else it
        "\u2066$number\u2069"
    } ?: "ثبت نشده است"
    Text("شماره تماس: $display", style = MaterialTheme.typography.bodyMedium)
}

@Composable
private fun PersonName(
    name: String?,
    modifier: Modifier = Modifier,
    contact: @Composable () -> Unit = {}
) {
    Surface(
        modifier = modifier.fillMaxWidth().heightIn(min = 56.dp),
        shape = RoundedCornerShape(12.dp),
        border = ButtonDefaults.outlinedButtonBorder(enabled = true),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
    ) {
        Column(Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)) {
            Text(name?.takeIf { it.isNotBlank() } ?: "ثبت نشده است",
                style = MaterialTheme.typography.bodyLarge)
            contact()
        }
    }
}

private val logoCache = object : android.util.LruCache<Int, ImageBitmap>(4 * 1024 * 1024) {
    override fun sizeOf(key: Int, value: ImageBitmap) = value.width * value.height * 4
}

@Composable
private fun AssociationLogo(association: Association) {
    val resources = LocalContext.current.resources
    val logo = association.logo
    val bitmap by produceState(logo?.let { logoCache.get(it) }, logo) {
        if (logo != null && value == null) value = withContext(Dispatchers.IO) {
            // The supplied transparent artwork is 3750 × 4583 pixels.
            BitmapFactory.decodeResource(resources, logo, BitmapFactory.Options().apply {
                inSampleSize = 8
            })?.apply {
                setHasMipMap(true)
                prepareToDraw()
            }?.asImageBitmap()?.also { logoCache.put(logo, it) }
        }
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val image = bitmap
        if (image == null) {
            Icon(painterResource(R.drawable.ic_groups), null, Modifier.fillMaxSize(0.55f))
        } else {
            Image(image, "نشان ${association.name}", Modifier.fillMaxSize().padding(2.dp),
                filterQuality = FilterQuality.Medium)
        }
    }
}
