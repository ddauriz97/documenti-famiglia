package app.familydocs.mrz

import app.familydocs.cards.Luma
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.DataInputStream
import java.io.File
import java.time.LocalDate
import java.util.zip.GZIPInputStream

class MrzTest {
    private val today = LocalDate.of(2027, 1, 1)
    private fun day(y: Int, m: Int, d: Int) = LocalDate.of(y, m, d).toEpochDay()
    private fun parse(vararg lines: String) = Mrz.parse(lines.toList(), today)

    /** Riga da 30 o 44 caratteri, completata con "<". */
    private fun pad(s: String, n: Int) = s.padEnd(n, '<')

    private val passport = arrayOf(
        pad("P<ITADE<LUCA<<MARIA<ANNA", 44),
        "YA12345676ITA8503046F3107221<<<<<<<<<<<<<<04",
    )
    private val card = arrayOf(
        pad("C<ITACA12345AB8", 30),
        pad("8503046F3107221ITA", 29) + "0",
        pad("DE<LUCA<<MARIA<ANNA", 30),
    )

    @Test
    fun icaoSpecimens() {
        val p = parse("P<UTOERIKSSON<<ANNA<MARIA<<<<<<<<<<<<<<<<<<<", "L898902C36UTO7408122F1204159ZE184226B<<<<<10")!!
        assertEquals(MrzKind.PASSPORT, p.kind)
        assertEquals("L898902C3", p.number)
        assertEquals("Eriksson", p.lastName)
        assertEquals("Anna Maria", p.firstName)
        assertEquals(day(1974, 8, 12), p.birthDate)
        assertEquals(day(2012, 4, 15), p.expiryDate)
        assertEquals("F", p.sex)
        assertNull(p.country)

        val c = parse("I<UTOD231458907<<<<<<<<<<<<<<<", "7408122F1204159UTO<<<<<<<<<<<6", "ERIKSSON<<ANNA<MARIA<<<<<<<<<<")!!
        assertEquals(MrzKind.CARD, c.kind)
        assertEquals("D23145890", c.number)
        assertEquals("Eriksson", c.lastName)
        assertEquals(day(2012, 4, 15), c.expiryDate)

        val visa = parse("V<UTOERIKSSON<<ANNA<MARIA<<<<<<<<<<<", "L8988901C4XXX4009078F9612109<<<<<<<<")!!
        assertEquals(MrzKind.VISA, visa.kind)
        assertEquals("L8988901C", visa.number)

        val old = parse("I<UTOERIKSSON<<ANNA<MARIA<<<<<<<<<<<", "D231458907UTO7408122F1204159<<<<<<<6")!!
        assertEquals(MrzKind.CARD, old.kind)
        assertEquals("D23145890", old.number)
    }

    @Test
    fun italianDocuments() {
        for (data in listOf(parse(*passport)!!, parse(*card)!!)) {
            assertEquals("IT", data.country)
            assertEquals("De Luca", data.lastName)
            assertEquals("Maria Anna", data.firstName)
            assertEquals(day(1985, 3, 4), data.birthDate)
            assertEquals(day(2031, 7, 22), data.expiryDate)
        }
        assertEquals("YA1234567", parse(*passport)!!.number)
        assertEquals("CA12345AB", parse(*card)!!.number)
    }

    @Test
    fun lookalikesAreCorrected() {
        // O al posto di 0, I al posto di 1, S al posto di 5: le cifre di controllo confermano la correzione.
        val second = "YA1234S676ITA8SO3O46F3I07221<<<<<<<<<<<<<<04"
        val data = parse(passport[0], second)!!
        assertEquals("YA1234567", data.number)
        assertEquals(day(1985, 3, 4), data.birthDate)
        assertEquals(day(2031, 7, 22), data.expiryDate)
    }

    @Test
    fun wrongValuesAreLeftOut() {
        // Una cifra sbagliata nel numero o nella scadenza: quel campo resta vuoto.
        assertNull(parse(passport[0], passport[1].replace("YA12345", "YA12845"))!!.number)
        assertNull(parse(passport[0], passport[1].replace("310722", "310732"))!!.expiryDate)
        // Due campi sbagliati su tre: non è una lettura affidabile.
        assertNull(parse(passport[0], passport[1].replace("YA12345", "YA12845").replace("310722", "310732")))
        assertNull(parse("UN TESTO QUALSIASI", "CHE NON CENTRA NIENTE", "1234567890"))
        assertNull(Mrz.parse(emptyList(), today))
    }

    @Test
    fun strayMarkAtTheStart() {
        assertEquals("YA1234567", parse("1" + passport[0], "<" + passport[1])!!.number)
        assertEquals("CA12345AB", parse("<" + card[0], card[1], card[2])!!.number)
        assertEquals("De Luca", parse(card[0], card[1], "I" + card[2])!!.lastName)
    }

    @Test
    fun centuries() {
        // Nato nel 1926 e non nel 2026 solo se la data sarebbe nel futuro; scadenza senza limite oltre i 70 anni.
        fun second(birth: String, expiry: String) =
            "YA12345676ITA$birth${Mrz.checkDigit(birth)}F$expiry${Mrz.checkDigit(expiry)}<<<<<<<<<<<<<<04"
        assertEquals(day(1928, 5, 1), parse(passport[0], second("280501", "310722"))!!.birthDate)
        assertEquals(day(2026, 5, 1), parse(passport[0], second("260501", "310722"))!!.birthDate)
        assertEquals(day(2076, 5, 1), parse(passport[0], second("450501", "760501"))!!.expiryDate)
    }

    @Test
    fun longNumberContinuesInTheSecondPart() {
        // Carte con più di 9 caratteri nel numero, come quelle belghe.
        val number = "592123456789"
        val first = pad("I<BEL" + number.take(9) + "<" + number.drop(9) + Mrz.checkDigit(number), 30)
        assertEquals(number, parse(first, card[1], card[2])!!.number)
    }

    @Test
    fun names() {
        val data = parse(*passport)!!
        assertTrue(Mrz.sameName(data, "Maria De Luca"))
        assertTrue(Mrz.sameName(data, "De Luca Maria Anna"))
        assertFalse(Mrz.sameName(data, "Paolo Rossi"))
        assertTrue(Mrz.sameName(data.copy(lastName = "Dangelo", firstName = "Nicolo"), "Nicolò D'Angelo"))
        assertTrue(Mrz.sameName(data.copy(lastName = "Mueller", firstName = "Jurgen"), "Jürgen Müller"))
        // Nome illeggibile: non si può dire che sia un'altra persona.
        assertTrue(Mrz.sameName(data.copy(lastName = "", firstName = ""), "Paolo Rossi"))
    }

    // ---------- Lettura dalle immagini (documenti inventati, vedi tools/mrz) ----------

    private val reader = MrzReader(MrzNet(File("src/main/assets/mrz.bin").inputStream()))

    private fun image(name: String): Luma =
        DataInputStream(GZIPInputStream(javaClass.getResourceAsStream("/mrz/$name.gz")!!)).use {
            val width = it.readInt()
            val height = it.readInt()
            Luma(ByteArray(width * height).also(it::readFully), width, height)
        }

    private fun turned(l: Luma): Luma =
        Luma(ByteArray(l.data.size) { l.data[(l.height - 1 - it % l.height) * l.width + it / l.height] }, l.height, l.width)

    @Test
    fun readsPhotosInAnyOrientation() {
        for ((name, number) in listOf("passport" to "YA1234567", "card" to "CA12345AB")) {
            var photo = image(name)
            repeat(4) { quarter ->
                val data = reader.read(photo)
                assertNotNull("$name girato $quarter volte", data)
                assertEquals(number, data!!.number)
                assertEquals("De Luca", data.lastName)
                assertEquals("Maria Anna", data.firstName)
                assertEquals(day(1985, 3, 4), data.birthDate)
                assertEquals(day(2031, 7, 22), data.expiryDate)
                photo = turned(photo)
            }
        }
    }

    @Test
    fun nothingToRead() {
        assertNull(reader.read(image("front")))
        assertNull(reader.read(Luma(ByteArray(640 * 480) { 120 }, 640, 480)))
        assertNull(reader.read(Luma(ByteArray(9) { 120 }, 3, 3)))
    }
}
