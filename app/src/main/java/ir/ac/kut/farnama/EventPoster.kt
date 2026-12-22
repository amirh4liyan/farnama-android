package ir.ac.kut.farnama

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.*
import java.io.File
import java.util.UUID

private const val PosterAspect = 3f / 4f
private const val MaxEdge = 1800

internal class PosterFiles(private val context: Context) {
    private val saved = File(context.noBackupFilesDir, "posters")
    private val drafts = File(context.cacheDir, "poster-drafts")

    private fun decode(uri: Uri): Bitmap {
        val resolver = context.contentResolver
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            return ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, uri)) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val edge = maxOf(info.size.width, info.size.height)
                if (edge > MaxEdge) {
                    val scale = MaxEdge.toDouble() / edge
                    decoder.setTargetSize((info.size.width * scale).toInt().coerceAtLeast(1),
                        (info.size.height * scale).toInt().coerceAtLeast(1))
                }
            }
        }
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
        options.inJustDecodeBounds = false
        while (maxOf(options.outWidth, options.outHeight) / options.inSampleSize > MaxEdge) {
            options.inSampleSize *= 2
        }
        return requireNotNull(resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) })
    }

    suspend fun stage(uri: Uri): String = withContext(Dispatchers.IO) {
        drafts.mkdirs()
        val image = decode(uri)
        val file = File(drafts, "${UUID.randomUUID()}.png")
        try {
            file.outputStream().buffered().use { check(image.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            file.name
        } catch (error: Exception) {
            file.delete()
            throw error
        } finally {
            image.recycle()
        }
    }

    suspend fun load(name: String): ImageBitmap? = withContext(Dispatchers.IO) {
        val file = File(saved, name).takeIf { it.exists() } ?: File(drafts, name)
        BitmapFactory.decodeFile(file.path)?.asImageBitmap()
    }

    suspend fun discard(name: String) = withContext(Dispatchers.IO) { File(drafts, name).delete() }

    // Keep the old image until Room has committed the change.
    suspend fun replace(old: String?, new: String?, commit: suspend () -> Unit) {
        if (old == new) return commit()
        withContext(Dispatchers.IO + NonCancellable) {
            if (new != null) {
                saved.mkdirs()
                check(File(drafts, new).renameTo(File(saved, new)))
            }
            try {
                commit()
            } catch (error: Exception) {
                if (new != null) File(saved, new).renameTo(File(drafts, new))
                throw error
            }
            if (old != null) File(saved, old).delete()
        }
    }
}

@Composable
internal fun EventPoster(
    name: String?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onPick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val files = remember(context) { PosterFiles(context) }
    var enlarged by remember(name) { mutableStateOf(false) }
    val poster by produceState<ImageBitmap?>(null, name) {
        value = name?.let { files.load(it) }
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
