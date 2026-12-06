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
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min

/** Un documento pronto per la condivisione: immagini già decifrate (fronte, retro, pagine, PDF). */
class ShareEntry(
    val title: String,
    val personName: String,
    val images: List<ShareImage>,
    val details: List<String>,
)

class ShareImage(val label: String, val bitmap: Bitmap)

/**
 * Le copie decifrate da condividere vengono scritte in una cartella temporanea
 * che si svuota a ogni nuova condivisione e a ogni avvio dell'app.
 */
object Sharing {
    private const val PAGE_W = 595 // A4 in punti
    private const val PAGE_H = 842
    private const val MARGIN = 40f
    private const val GAP = 18f

    private fun dir(context: Context) = File(context.cacheDir, "condivisi")

    fun clear(context: Context) {
        dir(context).deleteRecursively()
    }

    private fun freshDir(context: Context): File = dir(context).apply {
        deleteRecursively()
        mkdirs()
    }

    /**
     * Un PDF A4 con i documenti uno dopo l'altro: le immagini vengono messe
     * in pagina finché c'è spazio (fronte e retro di una tessera stanno insieme).
     */
    fun buildPdf(context: Context, entries: List<ShareEntry>, fileName: String): File {
        val continued = context.getString(io.github.ddauriz97.documenti.R.string.pdf_continued)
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
        val boxW = PAGE_W - 2 * MARGIN
        var pageNumber = 0

        entries.forEach { entry ->
            val heading = if (entry.personName.isNotBlank()) "${entry.title} — ${entry.personName}" else entry.title
            var page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, ++pageNumber).create())
            var y = MARGIN + 14f
            page.canvas.drawText(heading, MARGIN, y, titlePaint)
            y += 24f

            if (entry.images.isEmpty()) {
                entry.details.forEach {
                    page.canvas.drawText(it, MARGIN, y, textPaint)
                    y += 18f
                }
            }

            val maxH = PAGE_H - MARGIN - (MARGIN + 38f)
            entry.images.forEach { image ->
                val bmp = image.bitmap
                val scale = min(boxW / bmp.width, maxH / bmp.height)
                val w = bmp.width * scale
                val h = bmp.height * scale
                if (y + h > PAGE_H - MARGIN) {
                    pdf.finishPage(page)
                    page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, ++pageNumber).create())
                    y = MARGIN + 14f
                    page.canvas.drawText("$heading $continued", MARGIN, y, titlePaint)
                    y += 24f
                }
                val left = MARGIN + (boxW - w) / 2f
                page.canvas.drawBitmap(bmp, null, RectF(left, y, left + w, y + h), imagePaint)
                y += h + GAP
            }
            pdf.finishPage(page)
        }

        val file = File(freshDir(context), safeFileName(fileName) + ".pdf")
        FileOutputStream(file).use { pdf.writeTo(it) }
        pdf.close()
        return file
    }

    /** Le immagini come file JPEG separati. */
    fun writeImages(context: Context, images: List<Pair<String, Bitmap>>): List<File> {
        val folder = freshDir(context)
        val used = mutableSetOf<String>()
        return images.map { (name, bitmap) ->
            val base = safeFileName(name)
            var candidate = base
            var n = 2
            while (!used.add(candidate)) candidate = "$base ${n++}"
            val bytes = ByteArrayOutputStream().use {
                bitmap.compress(Bitmap.CompressFormat.JPEG, 88, it)
                it.toByteArray()
            }
            File(folder, "$candidate.jpg").apply { writeBytes(bytes) }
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
        intent.clipData = ClipData.newUri(context.contentResolver, "documents", uris.first()).apply {
            uris.drop(1).forEach { addItem(ClipData.Item(it)) }
        }
        context.startActivity(Intent.createChooser(intent, context.getString(io.github.ddauriz97.documenti.R.string.share_documents)))
    }
}
