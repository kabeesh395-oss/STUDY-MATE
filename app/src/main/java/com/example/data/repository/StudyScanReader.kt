package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/** One bounded document at a time. No uploads or network model downloads. */
internal object StudyScanReader {
    private const val MAX_BYTES = 16 * 1024 * 1024
    private const val MAX_TEXT = 20_000
    private const val MAX_PAGES = 12
    // A scan can have a selectable footer even when the entire lesson is an image.
    private val pageNumberOnly = Regex(
        """(?:page\s*)?[0-9]{1,4}(?:\s*(?:/|of)\s*[0-9]{1,4})?""", RegexOption.IGNORE_CASE
    )

    suspend fun read(context: Context, uri: Uri, pdf: Boolean): String = withContext(Dispatchers.IO) {
        val file = File.createTempFile("study-read-", if (pdf) ".pdf" else ".img", context.cacheDir)
        try {
            requireNotNull(context.contentResolver.openInputStream(uri)).use { input ->
                file.outputStream().use { output ->
                    val buffer = ByteArray(32 * 1024)
                    var remaining = MAX_BYTES
                    while (true) {
                        ensureActive()
                        val count = input.read(buffer)
                        if (count < 0) break
                        remaining -= count
                        require(remaining >= 0) { "Each file must be 16 MB or smaller." }
                        output.write(buffer, 0, count)
                    }
                }
            }
            val text = if (pdf) readPdf(file) else readPicture(file)
            require(text.length <= MAX_TEXT) { "Split the document into shorter sections." }
            text.trim()
        } finally {
            file.delete()
        }
    }

    private suspend fun recognize(bitmap: Bitmap, rotation: Int): String {
        val reader = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        try {
            return reader.process(InputImage.fromBitmap(bitmap, rotation)).await().text
        } finally {
            reader.close()
        }
    }

    private suspend fun readPicture(file: File): String {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, opts)
        require(opts.outWidth in 1..32000 && opts.outHeight in 1..32000)
        opts.inJustDecodeBounds = false
        opts.inSampleSize = 1
        while (maxOf(opts.outWidth, opts.outHeight) / opts.inSampleSize > 2400) opts.inSampleSize *= 2
        val rotation = runCatching {
            when (ExifInterface(file.path).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90
                ExifInterface.ORIENTATION_ROTATE_180 -> 180
                ExifInterface.ORIENTATION_ROTATE_270 -> 270
                else -> 0
            }
        }.getOrDefault(0)
        val bitmap = requireNotNull(BitmapFactory.decodeFile(file.path, opts))
        return recognize(bitmap, rotation)
    }

    private suspend fun readPdf(file: File): String {
        val output = StringBuilder()
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
            PdfRenderer(fd).use { renderer ->
                require(renderer.pageCount in 1..MAX_PAGES) { "Choose a PDF with 1–12 pages." }
                for (index in 0 until renderer.pageCount) {
                    kotlinx.coroutines.currentCoroutineContext().ensureActive()
                    renderer.openPage(index).use { page ->
                        val native = if (Build.VERSION.SDK_INT >= 35) {
                            page.textContents.joinToString("\n") { it.text }.trim()
                        } else ""
                        val text = if (native.isBlank() || pageNumberOnly.matches(native)) {
                            require(page.width > 0 && page.height > 0)
                            val scale = 1900f / maxOf(page.width, page.height)
                            val bitmap = Bitmap.createBitmap(
                                (page.width * scale).toInt().coerceAtLeast(1),
                                (page.height * scale).toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888
                            )
                            bitmap.eraseColor(Color.WHITE)
                            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            // Use one representation per page. Keep exact native numbering
                            // when recognition found nothing beyond the footer.
                            val scanned = recognize(bitmap, 0).trim()
                            if (native.isNotEmpty() && (scanned.isEmpty() || pageNumberOnly.matches(scanned))) {
                                native
                            } else scanned
                        } else native
                        if (text.isNotBlank()) {
                            if (output.isNotEmpty()) output.append("\n\n")
                            require(output.length + text.length <= MAX_TEXT)
                            output.append(text)
                        }
                    }
                }
            }
        }
        return output.toString()
    }
}
