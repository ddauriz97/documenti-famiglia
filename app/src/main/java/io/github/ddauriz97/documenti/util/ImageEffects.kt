package io.github.ddauriz97.documenti.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import java.io.File
import kotlin.math.hypot
import kotlin.math.max

object ImageEffects {

    /**
     * Scritta ripetuta in diagonale su tutta l'immagine, semitrasparente:
     * rende la copia inutilizzabile per scopi diversi da quello indicato.
     */
    fun watermark(source: Bitmap, text: String): Bitmap {
        if (text.isBlank()) return source
        val out = source.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(out)
        val w = out.width.toFloat()
        val h = out.height.toFloat()
        val textSize = max(w, h) / 26f
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(110, 40, 40, 40)
            this.textSize = textSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val halo = Paint(fill).apply {
            color = Color.argb(90, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = textSize / 8f
        }
        val line = "$text   ·   "
        val lineWidth = fill.measureText(line).coerceAtLeast(1f)
        val diagonal = hypot(w, h)
        canvas.save()
        canvas.rotate(-30f, w / 2f, h / 2f)
        var y = h / 2f - diagonal / 2f
        var row = 0
        while (y < h / 2f + diagonal / 2f) {
            var x = w / 2f - diagonal / 2f - (row % 2) * lineWidth / 2f
            while (x < w / 2f + diagonal / 2f) {
                canvas.drawText(line, x, y, halo)
                canvas.drawText(line, x, y, fill)
                x += lineWidth
            }
            y += textSize * 3.2f
            row++
        }
        canvas.restore()
        return out
    }

    /** Copre con rettangoli neri le zone indicate (coordinate da 0 a 1). */
    fun redact(source: Bitmap, areas: List<RectF>): Bitmap {
        if (areas.isEmpty()) return source
        val out = source.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(out)
        val paint = Paint().apply { color = Color.BLACK }
        areas.forEach { r ->
            canvas.drawRect(r.left * out.width, r.top * out.height, r.right * out.width, r.bottom * out.height, paint)
        }
        return out
    }
}

/** Trasforma le pagine di un PDF in immagini, per mostrarlo o unirlo ad altri. */
object PdfPages {
    fun count(file: File): Int =
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
            PdfRenderer(fd).use { it.pageCount }
        }

    fun render(file: File, maxPages: Int = 50, width: Int = 1240): List<Bitmap> =
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
            PdfRenderer(fd).use { renderer ->
                (0 until minOf(renderer.pageCount, maxPages)).map { renderPage(renderer, it, width) }
            }
        }

    fun renderPage(renderer: PdfRenderer, index: Int, width: Int): Bitmap =
        renderer.openPage(index).use { page ->
            val height = (width.toFloat() * page.height / page.width).toInt().coerceAtLeast(1)
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            bitmap.eraseColor(Color.WHITE)
            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            bitmap
        }
}
