package ir.ac.kut.farnama.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import ir.ac.kut.farnama.domain.DraftPosters
import java.io.File
import java.util.UUID
import kotlinx.coroutines.*

private const val MaxEdge = 1800

internal class PosterFiles(private val context: Context) : DraftPosters {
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

    override suspend fun stage(uri: String): String = withContext(Dispatchers.IO) {
        drafts.mkdirs()
        val image = decode(Uri.parse(uri))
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

    suspend fun load(name: String): Bitmap? = withContext(Dispatchers.IO) {
        val file = File(saved, name).takeIf { it.exists() } ?: File(drafts, name)
        BitmapFactory.decodeFile(file.path)
    }

    override suspend fun discard(name: String) {
        withContext(Dispatchers.IO) { File(drafts, name).delete() }
    }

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
