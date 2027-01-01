package app.familydocs.cards

import app.familydocs.fiscal.FiscalCode
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.LuminanceSource
import com.google.zxing.MultiFormatReader
import com.google.zxing.MultiFormatWriter
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.BitMatrix
import com.google.zxing.common.HybridBinarizer

data class ScannedCode(val text: String, val format: BarcodeFormat)

/** Aspetto del codice sulla tessera: l'unica cosa che si può chiedere a chi la guarda. */
enum class CodeLook { BARS, SQUARE, NUMBER }

/** Immagine in scala di grigi, un byte per punto. */
class Luma(val data: ByteArray, val width: Int, val height: Int)

/** Lettura e disegno dei codici delle tessere, tutto sul telefono con ZXing. */
object CardCodes {
    private val LINEAR = listOf(
        BarcodeFormat.EAN_13, BarcodeFormat.EAN_8, BarcodeFormat.UPC_A, BarcodeFormat.UPC_E, BarcodeFormat.CODE_128,
        BarcodeFormat.CODE_39, BarcodeFormat.CODE_93, BarcodeFormat.CODABAR, BarcodeFormat.ITF,
    )

    /** Solo i formati che ZXing sa anche ridisegnare: la tessera va mostrata alla cassa. */
    val FORMATS: List<BarcodeFormat> = LINEAR +
        listOf(BarcodeFormat.QR_CODE, BarcodeFormat.AZTEC, BarcodeFormat.PDF_417, BarcodeFormat.DATA_MATRIX)

    private val hints = mapOf(
        DecodeHintType.TRY_HARDER to true,
        DecodeHintType.ALSO_INVERTED to true,
        DecodeHintType.POSSIBLE_FORMATS to FORMATS,
    )

    fun isLinear(format: BarcodeFormat): Boolean = format in LINEAR

    fun formatOf(name: String?): BarcodeFormat? = FORMATS.firstOrNull { it.name == name }

    fun lookOf(format: BarcodeFormat?): CodeLook = when {
        format == null -> CodeLook.NUMBER
        isLinear(format) || format == BarcodeFormat.PDF_417 -> CodeLook.BARS
        else -> CodeLook.SQUARE
    }

    fun read(source: LuminanceSource): ScannedCode? {
        val result = runCatching { MultiFormatReader().decode(BinaryBitmap(HybridBinarizer(source)), hints) }.getOrNull()
            ?: return null
        val text = result.text.orEmpty()
        // I codici molto corti sono quasi sempre letture sbagliate di un pezzo di codice più lungo.
        val minLength = if (result.barcodeFormat == BarcodeFormat.ITF) 8 else 4
        if (text.isBlank() || (isLinear(result.barcodeFormat) && text.length < minLength)) return null
        return ScannedCode(text, result.barcodeFormat)
    }

    /**
     * Codice da disegnare, un punto per modulo e senza margini; una sola riga per i codici a barre.
     * null se il testo non è valido per quel formato.
     */
    fun matrix(text: String, format: BarcodeFormat): BitMatrix? {
        if (text.isBlank()) return null
        val options = buildMap<EncodeHintType, Any> {
            put(EncodeHintType.MARGIN, 0)
            if (!isLinear(format) && text.any { it.code > 0xFF }) put(EncodeHintType.CHARACTER_SET, "UTF-8")
        }
        return runCatching { MultiFormatWriter().encode(text, format, 0, 0, options) }.getOrNull()
    }

    /** Toglie spazi e trattini che si leggono sulla tessera ma non fanno parte del numero. */
    fun normalize(text: String): String {
        val compact = text.filterNot { it.isWhitespace() || it == '-' }
        return if (compact.isNotEmpty() && compact.all { it in '0'..'9' }) compact else text.trim()
    }

    /** Formato più probabile per un numero scritto a mano. */
    fun guessFormat(text: String): BarcodeFormat {
        val digits = text.isNotEmpty() && text.all { it in '0'..'9' }
        return when {
            digits && text.length == 13 && hasEanCheckDigit(text) -> BarcodeFormat.EAN_13
            digits && text.length == 12 && hasEanCheckDigit(text) -> BarcodeFormat.UPC_A
            digits && text.length == 8 && hasEanCheckDigit(text) -> BarcodeFormat.EAN_8
            // Alcuni negozi usano la tessera sanitaria come tessera fedeltà.
            FiscalCode.isValid(text) && text == text.uppercase() -> BarcodeFormat.CODE_39
            text.length <= 80 && text.all { it.code in 32..126 } -> BarcodeFormat.CODE_128
            else -> BarcodeFormat.QR_CODE
        }
    }

    /**
     * Tipo di codice da usare per [text], senza chiederlo: quello letto dalla tessera ([known]) finché
     * va bene, altrimenti il più probabile. [look] è l'aspetto scelto a mano, null se non è stato scelto.
     * Restituisce null se la tessera ha solo il numero.
     */
    fun chooseFormat(text: String, known: ScannedCode?, look: CodeLook?): BarcodeFormat? = when {
        look == CodeLook.NUMBER -> null
        known != null && (look == null || look == lookOf(known.format)) && (text == known.text || fits(text, known.format)) ->
            known.format
        look == CodeLook.SQUARE -> BarcodeFormat.QR_CODE
        else -> guessFormat(text)
    }

    private fun fits(text: String, format: BarcodeFormat): Boolean {
        // ZXing completa da solo i numeri a cui manca l'ultima cifra: il codice non sarebbe quello scritto.
        val length = when (format) {
            BarcodeFormat.EAN_13 -> 13
            BarcodeFormat.UPC_A -> 12
            BarcodeFormat.EAN_8, BarcodeFormat.UPC_E -> 8
            else -> text.length
        }
        return text.length == length && matrix(text, format) != null
    }

    private fun hasEanCheckDigit(text: String): Boolean =
        text.reversed().mapIndexed { i, c -> (c - '0') * if (i % 2 == 0) 1 else 3 }.sum() % 10 == 0

    /**
     * Prova a leggere un codice da un'immagine. L'immagine dimezzata si legge spesso meglio di quella
     * intera, perché la media tra punti vicini toglie il rumore; quella intera serve per i codici fitti.
     */
    fun read(image: Luma, attempt: Attempt): ScannedCode? {
        val prepared = rotate(if (attempt.half) halve(image) else image, attempt.degrees)
        return read(PlanarYUVLuminanceSource(prepared.data, prepared.width, prepared.height, 0, 0, prepared.width, prepared.height, false))
    }

    /** Modi di guardare la stessa immagine: dritta o di lato, dimezzata o intera. */
    data class Attempt(val degrees: Int, val half: Boolean)

    /** Prima di lato: col telefono in verticale il sensore consegna l'immagine già girata. */
    val ATTEMPTS = listOf(Attempt(90, true), Attempt(0, true), Attempt(90, false), Attempt(0, false))

    /** Quadrato centrale dell'immagine della fotocamera, dove si inquadra la tessera. */
    fun centerSquare(source: ByteArray, width: Int, height: Int, rowStride: Int): Luma {
        val side = minOf(width, height)
        val left = (width - side) / 2
        val top = (height - side) / 2
        val out = ByteArray(side * side)
        for (y in 0 until side) System.arraycopy(source, (top + y) * rowStride + left, out, y * side, side)
        return Luma(out, side, side)
    }

    private fun halve(image: Luma): Luma {
        val width = image.width / 2
        val height = image.height / 2
        val out = ByteArray(width * height)
        for (y in 0 until height) {
            for (x in 0 until width) {
                val a = 2 * y * image.width + 2 * x
                val b = a + image.width
                val sum = (image.data[a].toInt() and 0xFF) + (image.data[a + 1].toInt() and 0xFF) +
                    (image.data[b].toInt() and 0xFF) + (image.data[b + 1].toInt() and 0xFF)
                out[y * width + x] = (sum / 4).toByte()
            }
        }
        return Luma(out, width, height)
    }

    /** Gira l'immagine in senso orario di 0, 90, 180 o 270 gradi. */
    fun rotate(image: Luma, degrees: Int): Luma {
        if (degrees == 0) return image
        val width = image.width
        val height = image.height
        val out = ByteArray(width * height)
        val turned = degrees % 180 != 0
        val outWidth = if (turned) height else width
        for (y in 0 until height) {
            for (x in 0 until width) {
                val target = when (degrees) {
                    90 -> x * outWidth + (height - 1 - y)
                    180 -> (height - 1 - y) * outWidth + (width - 1 - x)
                    else -> (width - 1 - x) * outWidth + y
                }
                out[target] = image.data[y * width + x]
            }
        }
        return Luma(out, outWidth, if (turned) width else height)
    }
}
