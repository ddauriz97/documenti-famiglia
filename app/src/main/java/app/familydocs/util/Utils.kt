package app.familydocs.util

import android.app.Activity
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PointF
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.PersistableBundle
import android.widget.Toast
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.ByteArrayOutputStream
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.chrono.IsoChronology
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.time.format.FormatStyle
import java.util.Locale
import kotlin.math.hypot

object Dates {
    private val longFormat: DateTimeFormatter
        get() = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(Locale.getDefault())

    /** Formato numerico del Paese con l'anno a 4 cifre (es. 06/12/2026 o 12/6/2026). */
    private val numericFormat: DateTimeFormatter
        get() {
            val locale = Locale.getDefault()
            var pattern = DateTimeFormatterBuilder.getLocalizedDateTimePattern(
                FormatStyle.SHORT, null, IsoChronology.INSTANCE, locale,
            )
            if (!pattern.contains("yyyy")) pattern = pattern.replace(Regex("y+"), "yyyy")
            pattern = pattern.replace(Regex("(?<!d)d(?!d)"), "dd").replace(Regex("(?<!M)M(?!M)"), "MM")
            return DateTimeFormatter.ofPattern(pattern, locale)
        }

    fun today(): Long = LocalDate.now().toEpochDay()

    fun format(epochDay: Long?): String =
        epochDay?.let { LocalDate.ofEpochDay(it).format(longFormat) } ?: ""

    fun formatNumeric(epochDay: Long?): String =
        epochDay?.let { LocalDate.ofEpochDay(it).format(numericFormat) } ?: ""

    fun formatMillis(millis: Long?): String =
        millis?.let { format(Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay()) } ?: ""
}

enum class ExpiryStatus { EXPIRED, SOON, OK }

data class ExpiryInfo(val status: ExpiryStatus, val daysLeft: Long, val expiry: Long)

fun expiryInfo(expiry: Long?, soonDays: Int): ExpiryInfo? {
    if (expiry == null) return null
    val left = expiry - Dates.today()
    val status = when {
        left <= 0 -> ExpiryStatus.EXPIRED
        left <= soonDays -> ExpiryStatus.SOON
        else -> ExpiryStatus.OK
    }
    return ExpiryInfo(status, left, expiry)
}

object Clipboard {
    /** Copia segnando il testo come sensibile, così Android non ne mostra l'anteprima. */
    fun copy(context: Context, label: String, text: String) {
        val manager = context.getSystemService(ClipboardManager::class.java)
        val clip = ClipData.newPlainText(label, text)
        if (Build.VERSION.SDK_INT >= 33) {
            clip.description.extras = PersistableBundle().apply {
                putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
            }
        }
        manager.setPrimaryClip(clip)
        // Da Android 13 il sistema mostra già una conferma.
        if (Build.VERSION.SDK_INT < 33) {
            Toast.makeText(context, context.getString(app.familydocs.R.string.copied, label), Toast.LENGTH_SHORT).show()
        }
    }
}

object Images {
    private const val MAX_SIDE = 2000
    private const val CROP_MAX_SIDE = 2400

    /** Legge una foto (orientamento già corretto) ridimensionata per il ritaglio. */
    fun decode(context: Context, uri: Uri, maxSide: Int = CROP_MAX_SIDE): Bitmap {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            val width = info.size.width
            val height = info.size.height
            val longest = maxOf(width, height)
            if (longest > maxSide) {
                val scale = maxSide.toFloat() / longest
                decoder.setTargetSize((width * scale).toInt(), (height * scale).toInt())
            }
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
    }

    /** Comprime in JPEG, riducendo il lato lungo a [MAX_SIDE] se serve. */
    fun encode(bitmap: Bitmap): ByteArray {
        val longest = maxOf(bitmap.width, bitmap.height)
        val scaled = if (longest > MAX_SIDE) {
            val scale = MAX_SIDE.toFloat() / longest
            Bitmap.createScaledBitmap(bitmap, (bitmap.width * scale).toInt(), (bitmap.height * scale).toInt(), true)
        } else {
            bitmap
        }
        return ByteArrayOutputStream().use { out ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 88, out)
            out.toByteArray()
        }
    }

    /** Foto intera conservata per i ritagli successivi: qualità alta, nessuna riduzione oltre quella di [decode]. */
    fun encodeOriginal(bitmap: Bitmap): ByteArray =
        ByteArrayOutputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
            out.toByteArray()
        }

    fun toImageBitmap(bytes: ByteArray): ImageBitmap? =
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()

    fun toBitmap(bytes: ByteArray): Bitmap? = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)

    /** Decodifica riducendo la risoluzione (per PDF e condivisioni leggere). */
    fun decodeSampled(bytes: ByteArray, maxSide: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSide) sample *= 2
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
            ?: return null
        val longest = maxOf(decoded.width, decoded.height)
        if (longest <= maxSide) return decoded
        val scale = maxSide.toFloat() / longest
        return Bitmap.createScaledBitmap(decoded, (decoded.width * scale).toInt(), (decoded.height * scale).toInt(), true)
    }

    fun rotate(bitmap: Bitmap, degrees: Float): Bitmap =
        Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, Matrix().apply { postRotate(degrees) }, true)

    /**
     * Ritaglia il quadrilatero indicato dagli angoli (coordinate da 0 a 1, nell'ordine
     * alto-sinistra, alto-destra, basso-destra, basso-sinistra) e lo raddrizza.
     */
    fun warp(source: Bitmap, corners: List<PointF>): Bitmap {
        val w = source.width.toFloat()
        val h = source.height.toFloat()
        val pts = corners.map { PointF(it.x * w, it.y * h) }
        val isFull = pts[0].x <= 1f && pts[0].y <= 1f && pts[1].x >= w - 1 && pts[1].y <= 1f &&
            pts[2].x >= w - 1 && pts[2].y >= h - 1 && pts[3].x <= 1f && pts[3].y >= h - 1
        if (isFull) return source

        fun dist(a: PointF, b: PointF) = hypot(a.x - b.x, a.y - b.y)
        var outW = (dist(pts[0], pts[1]) + dist(pts[3], pts[2])) / 2f
        var outH = (dist(pts[0], pts[3]) + dist(pts[1], pts[2])) / 2f
        val longest = maxOf(outW, outH)
        if (longest > MAX_SIDE) {
            val scale = MAX_SIDE / longest
            outW *= scale
            outH *= scale
        }
        val width = outW.toInt().coerceAtLeast(1)
        val height = outH.toInt().coerceAtLeast(1)

        val matrix = Matrix()
        matrix.setPolyToPoly(
            floatArrayOf(pts[0].x, pts[0].y, pts[1].x, pts[1].y, pts[2].x, pts[2].y, pts[3].x, pts[3].y), 0,
            floatArrayOf(0f, 0f, width.toFloat(), 0f, width.toFloat(), height.toFloat(), 0f, height.toFloat()), 0,
            4,
        )
        val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        Canvas(out).apply {
            drawColor(android.graphics.Color.WHITE)
            drawBitmap(source, matrix, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
        }
        return out
    }
}

/** Nome di file sicuro: solo lettere, cifre, spazi e . _ - */
fun safeFileName(name: String): String =
    name.replace(Regex("[^\\p{L}\\p{N} ._-]"), " ").replace(Regex("\\s+"), " ").trim().ifEmpty { "documento" }

fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}
