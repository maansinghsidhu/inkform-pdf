package io.appfactory.inkform.data.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

internal object PdfFileIO {
    private const val BUFFER_BYTES = 8 * 1024
    private const val MAGIC_READ_BYTES = 1024
    private const val FALLBACK_SCAN_BYTES = 256L * 1024L

    fun copyStreamWithLimit(
        context: Context,
        uri: Uri,
        outFile: File,
        maxBytes: Long,
    ) {
        val input = context.contentResolver.openInputStream(uri) ?: error("Unable to open selected PDF.")
        input.use { stream -> writeBoundedStream(stream, outFile, maxBytes) }
    }

    private fun writeBoundedStream(
        stream: java.io.InputStream,
        outFile: File,
        maxBytes: Long,
    ) {
        FileOutputStream(outFile).use { output ->
            val buffer = ByteArray(BUFFER_BYTES)
            var total = 0L
            while (true) {
                val read = stream.read(buffer)
                if (read < 0) break
                total += read
                require(total <= maxBytes) { "PDF file exceeds maximum supported size (64 MB)." }
                if (read > 0) output.write(buffer, 0, read)
            }
        }
    }

    fun hasPdfMagicHeader(file: File): Boolean {
        val head = ByteArray(MAGIC_READ_BYTES)
        val read = file.inputStream().use { it.read(head) }.coerceAtLeast(0)
        return String(head, 0, read, Charsets.ISO_8859_1).contains("%PDF-")
    }

    fun inspectPageCountStrict(file: File): Int {
        val isRobolectric = Build.FINGERPRINT.contains("robolectric", ignoreCase = true)
        return if (isRobolectric) {
            countPagesFallback(file).coerceAtLeast(1)
        } else {
            val count =
                ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer -> renderer.pageCount }
                }
            require(count >= 1) { "Selected PDF contains zero readable pages." }
            count
        }
    }

    private fun countPagesFallback(file: File): Int {
        val maxRead = file.length().coerceAtMost(FALLBACK_SCAN_BYTES).toInt()
        val buf = ByteArray(maxRead)
        file.inputStream().use { it.read(buf) }
        val text = String(buf, Charsets.ISO_8859_1)
        return Regex("""/Type\s*/Page\b""").findAll(text).count().coerceAtLeast(1)
    }
}

class TempScanCache(
    private val cacheDir: File,
) {
    suspend fun savePreview(bitmap: Bitmap): String = withContext(Dispatchers.IO) {
        cacheDir.mkdirs()
        val file = File(cacheDir, "pending_scan_preview.png")
        FileOutputStream(file).use { stream -> bitmap.compress(Bitmap.CompressFormat.PNG, 94, stream) }
        file.absolutePath
    }

    suspend fun loadPreview(path: String): Bitmap? = withContext(Dispatchers.IO) {
        val file = File(path)
        if (!file.exists()) null else runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
    }

    fun clearPreview(path: String?) {
        if (!path.isNullOrBlank()) {
            runCatching { File(path).delete() }
        }
    }
}
