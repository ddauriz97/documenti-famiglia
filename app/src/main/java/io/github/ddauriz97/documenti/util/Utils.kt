package io.github.ddauriz97.documenti.util

import android.app.Activity
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.PersistableBundle
import android.widget.Toast
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.ByteArrayOutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

object Dates {
    private val longFormat = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ITALIAN)
    private val numericFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.ITALIAN)

    fun today(): Long = LocalDate.now().toEpochDay()

    fun format(epochDay: Long?): String =
        epochDay?.let { LocalDate.ofEpochDay(it).format(longFormat) } ?: ""

    fun formatNumeric(epochDay: Long?): String =
        epochDay?.let { LocalDate.ofEpochDay(it).format(numericFormat) } ?: ""
}

enum class ExpiryStatus { EXPIRED, SOON, OK }

data class ExpiryInfo(val label: String, val status: ExpiryStatus, val daysLeft: Long)

fun expiryInfo(expiry: Long?, soonDays: Int): ExpiryInfo? {
    if (expiry == null) return null
    val left = expiry - Dates.today()
    return when {
        left < -1 -> ExpiryInfo("Scaduto da ${-left} giorni", ExpiryStatus.EXPIRED, left)
        left == -1L -> ExpiryInfo("Scaduto ieri", ExpiryStatus.EXPIRED, left)
        left == 0L -> ExpiryInfo("Scade oggi", ExpiryStatus.EXPIRED, left)
        left == 1L -> ExpiryInfo("Scade domani", ExpiryStatus.SOON, left)
        left <= soonDays -> ExpiryInfo("Scade tra $left giorni", ExpiryStatus.SOON, left)
        else -> ExpiryInfo("Scade il ${Dates.format(expiry)}", ExpiryStatus.OK, left)
    }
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
            Toast.makeText(context, "$label copiato", Toast.LENGTH_SHORT).show()
        }
    }
}

object Images {
    private const val MAX_SIDE = 2000

    /** Legge una foto, la ridimensiona e la comprime in JPEG (l'orientamento è già corretto). */
    fun compress(context: Context, uri: Uri): ByteArray {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            val width = info.size.width
            val height = info.size.height
            val maxSide = maxOf(width, height)
            if (maxSide > MAX_SIDE) {
                val scale = MAX_SIDE.toFloat() / maxSide
                decoder.setTargetSize((width * scale).toInt(), (height * scale).toInt())
            }
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
        return ByteArrayOutputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
            bitmap.recycle()
            out.toByteArray()
        }
    }

    fun toImageBitmap(bytes: ByteArray): ImageBitmap? =
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
}

fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}
