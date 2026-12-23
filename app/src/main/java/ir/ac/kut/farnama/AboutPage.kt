package ir.ac.kut.farnama

import android.content.ClipData
import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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

@Composable
private fun DeveloperTable(onCopy: (String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_groups), null, Modifier.size(22.dp), tint = colors.primary)
            Text("توسعه‌دهندگان", Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleMedium, color = colors.primary)
        }
        Surface(shape = RoundedCornerShape(16.dp), color = colors.secondaryContainer) {
            Column {
                DeveloperRow("نام", "ایمیل", header = true)
                DeveloperRow("زهرا میرزایی")
                HorizontalDivider(Modifier.padding(horizontal = 12.dp))
                DeveloperRow("امیرمهدی عزیزی")
                HorizontalDivider(Modifier.padding(horizontal = 12.dp))
                DeveloperRow("امیرحسین عالیان", "alianmail81@gmail.com", onCopy = onCopy)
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
    val colors = MaterialTheme.colorScheme
    val style = if (header) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium
    val background = if (header) colors.primaryContainer else colors.secondaryContainer
    val foreground = if (header) colors.onPrimaryContainer else colors.onSecondaryContainer
    Row(Modifier.fillMaxWidth().background(background).padding(horizontal = 12.dp)
        .heightIn(min = if (header) 40.dp else 52.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(name, Modifier.weight(2f).padding(vertical = 6.dp), style = style, color = foreground)
        if (email != null && onCopy != null) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(Modifier.weight(3f).heightIn(min = 48.dp)
                    .clickable(role = Role.Button, onClickLabel = "کپی ایمیل") { onCopy(email) }
                    .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(email, Modifier.weight(1f, fill = false), style = style,
                        textAlign = TextAlign.Center, color = colors.primary)
                    CopyIcon()
                }
            }
        } else {
            Text(email ?: "—", Modifier.weight(3f), style = style, textAlign = TextAlign.Center,
                color = if (header) foreground else colors.onSurfaceVariant)
        }
    }
}

@Composable
private fun CopyIcon() {
    val color = MaterialTheme.colorScheme.primary
    Canvas(Modifier.size(16.dp)) {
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
