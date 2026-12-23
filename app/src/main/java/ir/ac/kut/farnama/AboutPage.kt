package ir.ac.kut.farnama

import android.content.ClipData
import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.ac.kut.farnama.ui.theme.FarnamaTheme
import kotlinx.coroutines.launch

@Composable
internal fun AboutPage(onBack: () -> Unit) {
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
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("فرنما", Modifier.semantics { heading() },
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Text("فرنما برای ارتباط دانشجویان، انجمن‌های علمی و معاونت فرهنگی دانشگاه طراحی شده است.",
                            style = MaterialTheme.typography.bodyLarge, lineHeight = 26.sp)
                        Text("در فرنما می‌توانید رویدادها و اطلاعیه‌ها را ببینید، با تشکل‌های دانشگاه آشنا شوید و درخواست برگزاری رویداد را ثبت و پیگیری کنید.",
                            style = MaterialTheme.typography.bodyLarge, lineHeight = 26.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Spacer(Modifier.width(3.dp).fillMaxHeight()
                            .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(2.dp)))
                        Text("فرنما در ترم مهر سال ۱۴۰۵ به عنوان پروژه درس مهندسی نرم‌افزار و با راهنمایی‌های دکتر سودابه محمدی توسعه یافته است.",
                            style = MaterialTheme.typography.bodyMedium, lineHeight = 24.sp)
                    }
                    DeveloperTable(::copyEmail)
                }
            }
        }
    }
}

private val developers = listOf(
    "زهرا میرزایی" to "zahra.mirzaei.zm07@gmail.com",
    "امیرمهدی عزیزی" to "aziziamirmahdi84@gmail.com",
    "امیرحسین عالیان" to "alianmail81@gmail.com"
)

private const val EmailWeight = 0.65f
private val TableRule = 1.dp
private val OuterInset = 12.dp
private val InnerInset = 8.dp
private val CopyIconSize = 16.dp
private val CopyIconGap = 6.dp

@Composable
private fun DeveloperTable(onCopy: (String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val border = BorderStroke(TableRule, colors.outlineVariant)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_groups), null, Modifier.size(22.dp), tint = colors.primary)
            Text("توسعه‌دهندگان", Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleMedium, color = colors.primary)
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val emailWidth = (maxWidth - TableRule) * EmailWeight -
                OuterInset - InnerInset - CopyIconSize - CopyIconGap
            val stacked = emailWidth < with(LocalDensity.current) { 165.sp.toDp() }
            if (stacked) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    developers.forEach { (name, email) ->
                        Surface(shape = RoundedCornerShape(12.dp), border = border,
                            color = colors.secondaryContainer) {
                            Column {
                                Text(name, Modifier.fillMaxWidth().background(colors.primaryContainer)
                                    .padding(horizontal = OuterInset, vertical = 10.dp),
                                    style = MaterialTheme.typography.titleSmall)
                                DeveloperEmail(email, onCopy, Modifier.fillMaxWidth(),
                                    PaddingValues(horizontal = OuterInset))
                            }
                        }
                    }
                }
            } else {
                Surface(shape = RoundedCornerShape(16.dp), border = border,
                    color = colors.primaryContainer) {
                    Column {
                        DeveloperRow("نام", "ایمیل")
                        developers.forEach { (name, email) ->
                            HorizontalDivider(thickness = TableRule, color = colors.outlineVariant)
                            DeveloperRow(name, email, onCopy)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DeveloperRow(name: String, email: String, onCopy: ((String) -> Unit)? = null) {
    val colors = MaterialTheme.colorScheme
    val header = onCopy == null
    Row(Modifier.fillMaxWidth().heightIn(min = if (header) 44.dp else 52.dp)
        .height(IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically) {
        Text(name, Modifier.weight(1f - EmailWeight)
            .padding(start = if (header) InnerInset else OuterInset, end = InnerInset, top = 8.dp, bottom = 8.dp),
            textAlign = if (header) TextAlign.Center else TextAlign.Start,
            style = if (header) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            color = if (header) colors.onPrimaryContainer else colors.onSecondaryContainer)
        VerticalDivider(thickness = TableRule, color = colors.outlineVariant)
        val emailCell = Modifier.weight(EmailWeight)
        if (onCopy == null) {
            Text(email, emailCell.padding(horizontal = InnerInset),
                textAlign = TextAlign.Center, style = MaterialTheme.typography.titleSmall,
                color = colors.onPrimaryContainer)
        } else {
            DeveloperEmail(email, onCopy, emailCell.fillMaxHeight().background(colors.secondaryContainer),
                PaddingValues(start = OuterInset, end = InnerInset))
        }
    }
}

@Composable
private fun DeveloperEmail(
    email: String,
    onCopy: (String) -> Unit,
    modifier: Modifier,
    padding: PaddingValues
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(modifier.heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClickLabel = "کپی ایمیل") { onCopy(email) }
            .padding(padding).padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(CopyIconGap),
            verticalAlignment = Alignment.CenterVertically) {
            Text(email, Modifier.weight(1f, fill = false),
                style = MaterialTheme.typography.bodyMedium,
                letterSpacing = 0.sp,
                maxLines = 1,
                softWrap = false,
                autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = 14.sp),
                textAlign = TextAlign.Left, color = MaterialTheme.colorScheme.primary)
            CopyIcon()
        }
    }
}

@Composable
private fun CopyIcon() {
    val color = MaterialTheme.colorScheme.primary
    Canvas(Modifier.size(CopyIconSize)) {
        val unit = size.width / 16
        val stroke = 1.4f * unit
        drawRoundRect(color, Offset(5 * unit, 5 * unit), Size(9 * unit, 10 * unit),
            CornerRadius(1.5f * unit), style = Stroke(stroke))
        val corner = Offset(2 * unit, 1.5f * unit)
        drawLine(color, corner, Offset(10 * unit, corner.y), stroke, StrokeCap.Round)
        drawLine(color, corner, Offset(corner.x, 11 * unit), stroke, StrokeCap.Round)
    }
}

@Preview(widthDp = 384, heightDp = 840, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(widthDp = 320, heightDp = 720, fontScale = 1.3f)
@Composable
private fun AboutPagePreview() {
    FarnamaTheme { AboutPage(onBack = {}) }
}
