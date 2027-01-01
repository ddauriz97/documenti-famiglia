package app.familydocs.cards

import app.familydocs.data.StoreCard
import com.google.zxing.BarcodeFormat
import com.google.zxing.PlanarYUVLuminanceSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Currency
import java.util.Locale
import kotlin.math.pow

class CardsTest {
    private val samples = mapOf(
        BarcodeFormat.EAN_13 to "2600123456784",
        BarcodeFormat.EAN_8 to "96385074",
        BarcodeFormat.UPC_A to "036000291452",
        BarcodeFormat.UPC_E to "01234565",
        BarcodeFormat.CODE_128 to "FID-0012345678",
        BarcodeFormat.CODE_39 to "RSSMRA85T10A562S",
        BarcodeFormat.CODE_93 to "ABC12345",
        BarcodeFormat.CODABAR to "1234567890",
        BarcodeFormat.ITF to "12345678901231",
        BarcodeFormat.QR_CODE to "https://esempio.it/tessera/è/12345",
        BarcodeFormat.AZTEC to "TESSERA 12345",
        BarcodeFormat.PDF_417 to "TESSERA 12345",
        BarcodeFormat.DATA_MATRIX to "TESSERA 12345",
    )

    /** Disegna il codice come sullo schermo: moduli interi, margine bianco. */
    private fun draw(text: String, format: BarcodeFormat): Luma {
        val matrix = CardCodes.matrix(text, format)!!
        val module = 4
        val margin = 12 * module
        val rows = if (CardCodes.isLinear(format)) 60 else matrix.height
        val width = matrix.width * module + 2 * margin
        val height = rows * module + 2 * margin
        val data = ByteArray(width * height) { -1 }
        for (y in 0 until rows * module) for (x in 0 until matrix.width * module) {
            val row = if (CardCodes.isLinear(format)) 0 else y / module
            if (matrix[x / module, row]) data[(y + margin) * width + x + margin] = 0
        }
        return Luma(data, width, height)
    }

    private fun read(image: Luma) =
        CardCodes.read(PlanarYUVLuminanceSource(image.data, image.width, image.height, 0, 0, image.width, image.height, false))

    @Test
    fun `ogni formato mostrato si rilegge uguale`() {
        assertEquals(CardCodes.FORMATS.toSet(), samples.keys)
        samples.forEach { (format, text) -> assertEquals(ScannedCode(text, format), read(draw(text, format))) }
    }

    @Test
    fun `la fotocamera legge la tessera in qualunque verso`() {
        val code = ScannedCode("2600123456784", BarcodeFormat.EAN_13)
        val image = draw(code.text, code.format)
        for (degrees in listOf(0, 90, 180, 270)) {
            val turned = CardCodes.rotate(image, degrees)
            // Immagine più grande della tessera e con righe più lunghe del necessario, come nella fotocamera.
            val width = 1280
            val height = 720
            val stride = width + 32
            val frame = ByteArray(stride * height) { -1 }
            val left = (width - turned.width) / 2
            val top = (height - turned.height) / 2
            for (y in 0 until turned.height) {
                System.arraycopy(turned.data, y * turned.width, frame, (top + y) * stride + left, turned.width)
            }
            val square = CardCodes.centerSquare(frame, width, height, stride)
            assertEquals(720, square.width)
            assertEquals("$degrees", code, CardCodes.ATTEMPTS.firstNotNullOfOrNull { CardCodes.read(square, it) })
        }
        // In senso orario: l'angolo in alto a sinistra finisce in alto a destra.
        assertEquals(listOf<Byte>(3, 1, 4, 2), CardCodes.rotate(Luma(byteArrayOf(1, 2, 3, 4), 2, 2), 90).data.toList())
    }

    @Test
    fun `il formato di un numero scritto a mano`() {
        assertEquals(BarcodeFormat.EAN_13, CardCodes.guessFormat("2600123456784"))
        assertEquals(BarcodeFormat.CODE_128, CardCodes.guessFormat("2600123456783"))
        assertEquals(BarcodeFormat.EAN_8, CardCodes.guessFormat("96385074"))
        assertEquals(BarcodeFormat.CODE_39, CardCodes.guessFormat("RSSMRA85T10A562S"))
        assertEquals("2600123456784", CardCodes.normalize(" 2600 1234-56784 "))
        assertEquals("AB-12 C", CardCodes.normalize("AB-12 C "))
        assertNull(CardCodes.matrix("123", BarcodeFormat.EAN_13))
        assertNull(CardCodes.matrix("2600123456783", BarcodeFormat.EAN_13))
    }

    @Test
    fun `il tipo di codice si sceglie da solo`() {
        val itf = ScannedCode("12345678901231", BarcodeFormat.ITF)
        // Letto dalla tessera: resta quello, anche se a mano si sarebbe indovinato un altro.
        assertEquals(BarcodeFormat.ITF, CardCodes.chooseFormat(itf.text, itf, null))
        assertEquals(BarcodeFormat.ITF, CardCodes.chooseFormat("12345678901248", itf, null))
        assertEquals(BarcodeFormat.QR_CODE, CardCodes.chooseFormat(itf.text, itf, CodeLook.SQUARE))
        assertEquals(BarcodeFormat.ITF, CardCodes.chooseFormat(itf.text, itf, CodeLook.BARS))
        assertNull(CardCodes.chooseFormat(itf.text, itf, CodeLook.NUMBER))
        // Scritto a mano.
        assertEquals(BarcodeFormat.EAN_13, CardCodes.chooseFormat("2600123456784", null, null))
        assertEquals(BarcodeFormat.QR_CODE, CardCodes.chooseFormat("2600123456784", null, CodeLook.SQUARE))
        // Numero corretto dopo la lettura: con una cifra in meno l'EAN non va più bene.
        val ean = ScannedCode("2600123456784", BarcodeFormat.EAN_13)
        assertEquals(BarcodeFormat.EAN_13, CardCodes.chooseFormat("2600123456791", ean, null))
        assertEquals(BarcodeFormat.CODE_128, CardCodes.chooseFormat("260012345679", ean, null))
        assertEquals(BarcodeFormat.CODE_128, CardCodes.chooseFormat("2600123456780", ean, null))
        // Qualunque numero scritto a mano si può disegnare.
        for (text in listOf("1", "12345", "FID 001", "ABC-9", "città", "1".repeat(200))) {
            val format = CardCodes.chooseFormat(text, null, null)!!
            assertNotNull(text, CardCodes.matrix(text, format))
        }
        assertEquals(CodeLook.BARS, CardCodes.lookOf(BarcodeFormat.PDF_417))
        assertEquals(CodeLook.SQUARE, CardCodes.lookOf(BarcodeFormat.AZTEC))
        assertEquals(CodeLook.NUMBER, CardCodes.lookOf(null))
    }

    @Test
    fun `la stessa tessera si riconosce, ma la tessera sanitaria vale per più negozi`() {
        val coop = StoreCard(id = 1, name = "Coop", code = "2600123456784", format = "EAN_13")
        val farmacia = StoreCard(id = 2, name = "Farmacia", code = "RSSMRA85T10A562S", format = "CODE_39")
        val all = listOf(coop, farmacia)
        assertEquals(coop, CardCatalog.duplicate("2600123456784", all, null))
        assertNull(CardCatalog.duplicate("2600123456784", all, exceptId = 1))
        assertNull(CardCatalog.duplicate("RSSMRA85T10A562S", all, null))
        assertNull(CardCatalog.duplicate("", all, null))
    }

    @Test
    fun `i negozi si riconoscono dal nome intero, non da pezzi di parole`() {
        assertEquals("Esselunga", CardCatalog.match("esselunga Trento")?.name)
        assertEquals("Tigotà", CardCatalog.match("TIGOTA")?.name)
        assertEquals("Famiglia Cooperativa", CardCatalog.match("Famiglia Cooperativa Povo")?.name)
        assertNull(CardCatalog.match("Cooperativa agricola"))
        assertNull(CardCatalog.match(""))
        assertEquals(CardCategory.PHARMACY, CardCatalog.category("Farmacia San Camillo"))
        assertEquals(CardCategory.OTHER, CardCatalog.category("Qualcosa"))
        assertTrue("Esselunga" in CardCatalog.suggest("ess"))
        assertTrue(CardCatalog.suggest("Esselunga").isEmpty())
        assertTrue(CardCatalog.color("Un negozio qualsiasi") in CardColors.ARGB.indices)
    }

    @Test
    fun `una tessera nuova si riconosce da quelle dello stesso negozio`() {
        fun card(name: String, code: String) = StoreCard(name = name, code = code, format = "EAN_13")
        val code = ScannedCode("2600129999994", BarcodeFormat.EAN_13)
        val coop = card("Coop", "2600123456784")
        assertEquals(coop, CardCatalog.similar(code, listOf(coop, card("Conad", "0412345678905"))))
        assertNull(CardCatalog.similar(code, listOf(coop, card("Conad", "2600125555550"))))
        assertNull(CardCatalog.similar(code, listOf(coop.copy(format = "CODE_128"))))
        assertNull(CardCatalog.similar(code, listOf(card("Conad", "2699123456780"))))
    }

    @Test
    fun `importi con virgola, punto e migliaia`() {
        val eur = Currency.getInstance("EUR")
        assertEquals(1250L, Money.parse("12,50", eur))
        assertEquals(1250L, Money.parse("12.5", eur))
        assertEquals(1200L, Money.parse("12", eur))
        assertEquals(1200L, Money.parse("12,", eur))
        assertEquals(50L, Money.parse(",5", eur))
        assertEquals(123400L, Money.parse("1.234", eur))
        assertEquals(123456L, Money.parse("1.234,56", eur))
        assertNull(Money.parse("", eur))
        assertNull(Money.parse(",", eur))
        assertNull(Money.parse("-5", eur))
        assertNull(Money.parse("12,5678", eur))
        assertEquals(500L, Money.parse("500", Currency.getInstance("JPY")))
        assertEquals("EUR", Money.currencyOf("IT"))
        val before = Locale.getDefault()
        try {
            Locale.setDefault(Locale.ITALY)
            assertEquals("12,50", Money.toInput(1250, eur))
            assertEquals(1250L, Money.parse(Money.toInput(1250, eur), eur))
        } finally {
            Locale.setDefault(before)
        }
    }

    @Test
    fun `il testo bianco si legge su tutti i colori`() {
        CardColors.ARGB.forEach { color ->
            fun channel(shift: Int): Double {
                val c = ((color shr shift) and 0xFF) / 255.0
                return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
            }
            val luminance = 0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)
            assertTrue(color.toString(16), 1.05 / (luminance + 0.05) >= 4.5)
        }
        assertNotNull(CardCatalog.match("Coop"))
    }
}
