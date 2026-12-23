package ir.ac.kut.farnama

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog

internal val LocalPosterLoader = staticCompositionLocalOf<suspend (String) -> Bitmap?> { { null } }
private const val PosterAspect = 3f / 4f

@Composable
internal fun EventPoster(
    name: String?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onPick: (() -> Unit)? = null
) {
    val load = LocalPosterLoader.current
    var enlarged by remember(name) { mutableStateOf(false) }
    val poster by produceState<ImageBitmap?>(null, name) {
        value = name?.let { load(it)?.asImageBitmap() }
    }
    val image = poster
    val painter = if (image == null) painterResource(R.drawable.default_event_poster)
        else remember(image) { androidx.compose.ui.graphics.painter.BitmapPainter(image) }
    val description = if (image == null) "تصویر پیش‌فرض رویداد" else "پوستر رویداد"
    val action = when {
        onPick == null -> "بزرگ‌نمایی پوستر"
        name == null -> "انتخاب پوستر"
        else -> "تغییر پوستر"
    }
    val interaction = if (enabled) Modifier.clickable(onClickLabel = action, role = Role.Button) {
        if (onPick == null) enlarged = true else onPick()
    } else Modifier
    Surface(modifier.aspectRatio(PosterAspect).then(interaction),
        shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
        Image(painter, description, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
    }
    if (enlarged) {
        Dialog(onDismissRequest = { enlarged = false }) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Image(painter, description, Modifier.fillMaxWidth().weight(1f, fill = false),
                    contentScale = ContentScale.Fit)
                Button(onClick = { enlarged = false }) { Text("بستن") }
            }
        }
    }
}

@Composable
internal fun PosterField(name: String?, busy: Boolean, failed: Boolean, pick: () -> Unit, remove: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("پوستر رویداد (اختیاری)", style = MaterialTheme.typography.titleMedium)
        EventPoster(name, Modifier.widthIn(max = 300.dp).fillMaxWidth(), enabled = !busy, onPick = pick)
        if (busy) {
            LinearProgressIndicator(Modifier.widthIn(max = 300.dp).fillMaxWidth())
        } else {
            Text(
                if (name == null) "برای انتخاب پوستر روی تصویر بزنید" else "برای تغییر پوستر روی تصویر بزنید",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
        }
        Text("نسبت پیشنهادی: ۳ به ۴ عمودی", style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (name != null) TextButton(onClick = remove, enabled = !busy) {
            Text("حذف پوستر", color = MaterialTheme.colorScheme.error)
        }
        if (failed) Text("تصویر باز نشد. تصویر دیگری انتخاب کنید.", color = MaterialTheme.colorScheme.error)
    }
}
