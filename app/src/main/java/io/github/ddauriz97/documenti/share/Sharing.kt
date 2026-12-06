package io.github.ddauriz97.documenti.share

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import io.github.ddauriz97.documenti.util.safeFileName
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min

/** Un documento pronto per la condivisione: foto già decifrate e ridotte. */
class ShareEntry(
    val title: String,
    val personName: String,
    val front: Bitmap?,
    val back: Bitmap?,
    val details: List<String>,
)

/**
 * Le copie decifrate da condividere vengono scritte in una cartella temporanea
 * che si svuota a ogni nuova condivisione e a ogni avvio dell'app.
 */
object Sharing {
    private const val PAGE_W = 595 // A4 in punti
    private const val PAGE_H = 842
    private const val MARGIN = 40f

    private fun dir(context: Context) = File(context.cacheDir, "condivisi")

    fun clear(context: Context) {
        dir(context).deleteRecursively()
    }

    private fun freshDir(context: Context): File = dir(context).apply {
        deleteRecursively()
        mkdirs()
    }

    /** Un PDF A4: una pagina per documento, fronte e retro uno sotto l'altro. */
    fun buildPdf(context: Context, entries: List<ShareEntry>, fileName: String): File {
        val pdf = PdfDocument()
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.DKGRAY
            textSize = 11f
        }
        val imagePaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)

        entries.forEachIndexed { index, entry ->
            val page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, index + 1).create())
            val canvas = page.canvas
            var y = MARGIN + 14f
            val heading = if (entry.personName.isNotBlank()) "${entry.title} — ${entry.personName}" else entry.title
            canvas.drawText(heading, MARGIN, y, titlePaint)
            y += 24f

            val images = listOfNotNull(entry.front, entry.back)
            if (images.isEmpty()) {
                entry.details.forEach {
                    canvas.drawText(it, MARGIN, y, textPaint)
                    y += 18f
                }
            } else {
                val gap = 20f
                val boxW = PAGE_W - 2 * MARGIN
                val boxH = min(360f, (PAGE_H - y - MARGIN - gap * (images.size - 1)) / images.size)
                images.forEach { bmp ->
                    val scale = min(boxW / bmp.width, boxH / bmp.height)
                    val w = bmp.width * scale
                    val h = bmp.height * scale
                    val left = MARGIN + (boxW - w) / 2f
                    canvas.drawBitmap(bmp, null, RectF(left, y, left + w, y + h), imagePaint)
                    y += h + gap
                }
            }
            pdf.finishPage(page)
        }

        val file = File(freshDir(context), safeFileName(fileName) + ".pdf")
        FileOutputStream(file).use { pdf.writeTo(it) }
        pdf.close()
        return file
    }

    /** Le foto come file JPEG separati. */
    fun writeImages(context: Context, images: List<Pair<String, ByteArray>>): List<File> {
        val folder = freshDir(context)
        val used = mutableSetOf<String>()
        return images.map { (name, bytes) ->
            var base = safeFileName(name)
            var n = 2
            while (!used.add(base)) base = safeFileName(name) + " $n".also { n++ }
            File(folder, "$base.jpg").apply { writeBytes(bytes) }
        }
    }

    fun share(context: Context, files: List<File>, mimeType: String) {
        if (files.isEmpty()) return
        val uris: List<Uri> = files.map {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", it)
        }
        val intent = if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_STREAM, uris.first())
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
        }
        intent.type = mimeType
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        intent.clipData = ClipData.newUri(context.contentResolver, "Documenti", uris.first()).apply {
            uris.drop(1).forEach { addItem(ClipData.Item(it)) }
        }
        context.startActivity(Intent.createChooser(intent, "Condividi documenti"))
    }
}
