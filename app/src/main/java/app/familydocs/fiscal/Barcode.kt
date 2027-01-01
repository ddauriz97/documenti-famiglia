package app.familydocs.fiscal

import android.graphics.Bitmap
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.GlobalHistogramBinarizer
import com.google.zxing.common.HybridBinarizer
import app.familydocs.cards.CardCodes
import app.familydocs.cards.Luma
import app.familydocs.cards.ScannedCode
import app.familydocs.util.Images

/**
 * Lettura dei codici a barre nelle foto (codice fiscale della tessera sanitaria
 * e tessere dei negozi), fatta interamente sul telefono con ZXing.
 */
object Barcode {
    private val hints = mapOf(
        DecodeHintType.TRY_HARDER to true,
        DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.CODE_39, BarcodeFormat.CODE_128),
    )
    private val CF_IN_TEXT = Regex("[A-Z]{6}[0-9LMNPQRSTUV]{2}[A-Z][0-9LMNPQRSTUV]{2}[A-Z][0-9LMNPQRSTUV]{3}[A-Z]")

    fun readFiscalCode(bitmap: Bitmap): String? {
        val base = scaled(bitmap)
        for (degrees in listOf(0f, 90f)) {
            val image = if (degrees == 0f) base else Images.rotate(base, degrees)
            val pixels = IntArray(image.width * image.height)
            image.getPixels(pixels, 0, image.width, 0, 0, image.width, image.height)
            val source = RGBLuminanceSource(image.width, image.height, pixels)
            for (binarizer in listOf(HybridBinarizer(source), GlobalHistogramBinarizer(source))) {
                val text = runCatching { MultiFormatReader().decode(BinaryBitmap(binarizer), hints).text }.getOrNull()
                    ?: continue
                val found = CF_IN_TEXT.find(text.uppercase())?.value
                if (found != null && FiscalCode.isValid(found)) return found
            }
        }
        return null
    }

    /** Codice di una tessera in una foto, dritta o girata di lato. */
    fun readCard(bitmap: Bitmap): ScannedCode? {
        val luma = luma(bitmap)
        return CardCodes.ATTEMPTS.firstNotNullOfOrNull { CardCodes.read(luma, it) }
    }

    /** L'immagine in bianco e nero, al massimo di 2000 pixel. */
    fun luma(bitmap: Bitmap): Luma {
        val image = scaled(bitmap)
        val pixels = IntArray(image.width * image.height)
        image.getPixels(pixels, 0, image.width, 0, 0, image.width, image.height)
        return Luma(RGBLuminanceSource(image.width, image.height, pixels).matrix, image.width, image.height)
    }

    private fun scaled(bitmap: Bitmap): Bitmap {
        val longest = maxOf(bitmap.width, bitmap.height)
        if (longest <= 2000) return bitmap
        val scale = 2000f / longest
        return Bitmap.createScaledBitmap(bitmap, (bitmap.width * scale).toInt(), (bitmap.height * scale).toInt(), true)
    }
}
