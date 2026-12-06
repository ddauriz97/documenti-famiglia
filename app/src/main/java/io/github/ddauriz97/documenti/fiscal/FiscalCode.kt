package io.github.ddauriz97.documenti.fiscal

import java.text.Normalizer
import java.time.LocalDate

/**
 * Calcolo e verifica del codice fiscale italiano.
 *
 * Il risultato del calcolo è quello "teorico": in caso di omocodia l'Agenzia delle
 * Entrate sostituisce alcune cifre con lettere, quindi il codice reale può essere
 * diverso. Per questo l'app lo propone ma lascia sempre l'ultima parola all'utente.
 */
object FiscalCode {
    private const val MONTHS = "ABCDEHLMPRST"
    private const val OMOCODIA = "LMNPQRSTUV"
    private val OMOCODIA_POSITIONS = intArrayOf(6, 7, 9, 10, 12, 13, 14)
    private val ODD_VALUES = intArrayOf(
        1, 0, 5, 7, 9, 13, 15, 17, 19, 21, 2, 4, 18, 20, 11, 3, 6, 8, 12, 14, 16, 10, 22, 25, 24, 23,
    )
    private val PATTERN = Regex("^[A-Z]{6}[0-9LMNPQRSTUV]{2}[ABCDEHLMPRST][0-9LMNPQRSTUV]{2}[A-Z][0-9LMNPQRSTUV]{3}[A-Z]$")

    data class Decoded(val sex: String, val birthDate: LocalDate, val placeCode: String)

    fun normalize(input: String): String = input.uppercase().filter { it.isLetterOrDigit() }

    private fun letters(input: String): String =
        Normalizer.normalize(input, Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .uppercase()
            .filter { it in 'A'..'Z' }

    private fun consonants(s: String) = letters(s).filter { it !in "AEIOU" }
    private fun vowels(s: String) = letters(s).filter { it in "AEIOU" }

    private fun surnameCode(surname: String): String = (consonants(surname) + vowels(surname) + "XXX").take(3)

    private fun nameCode(name: String): String {
        val c = consonants(name)
        return if (c.length >= 4) "${c[0]}${c[2]}${c[3]}" else (c + vowels(name) + "XXX").take(3)
    }

    private fun charValue(c: Char, odd: Boolean): Int {
        val index = if (c.isDigit()) c - '0' else c - 'A'
        return if (odd) ODD_VALUES[index] else index
    }

    /** Carattere di controllo calcolato sui primi 15 caratteri. */
    fun checkChar(first15: String): Char {
        var sum = 0
        first15.forEachIndexed { i, c -> sum += charValue(c, odd = i % 2 == 0) }
        return 'A' + (sum % 26)
    }

    /** Codice calcolato dai dati anagrafici, o null se manca qualcosa. */
    fun compute(firstName: String?, lastName: String?, sex: String?, birthDate: LocalDate?, placeCode: String?): String? {
        if (firstName.isNullOrBlank() || lastName.isNullOrBlank() || birthDate == null || placeCode.isNullOrBlank()) return null
        if (sex != "M" && sex != "F") return null
        if (letters(firstName).isEmpty() || letters(lastName).isEmpty()) return null
        val day = birthDate.dayOfMonth + if (sex == "F") 40 else 0
        val partial = surnameCode(lastName) + nameCode(firstName) +
            "%02d".format(birthDate.year % 100) + MONTHS[birthDate.monthValue - 1] +
            "%02d".format(day) + placeCode.uppercase()
        if (partial.length != 15) return null
        return partial + checkChar(partial)
    }

    /** Formato corretto e carattere di controllo giusto (anche con omocodia). */
    fun isValid(code: String): Boolean {
        val cf = normalize(code)
        return PATTERN.matches(cf) && checkChar(cf.take(15)) == cf[15]
    }

    /** Riporta le lettere dell'omocodia alle cifre originali. */
    fun removeOmocodia(code: String): String {
        val chars = normalize(code).toCharArray()
        if (chars.size != 16) return String(chars)
        OMOCODIA_POSITIONS.forEach { p ->
            val i = OMOCODIA.indexOf(chars[p])
            if (i >= 0) chars[p] = '0' + i
        }
        return String(chars)
    }

    /** Vero se il codice inserito corrisponde a quello calcolato, tenendo conto dell'omocodia. */
    fun matches(code: String, computed: String): Boolean =
        removeOmocodia(code).take(15) == computed.take(15)

    /** Ricava sesso, data e luogo di nascita da un codice valido. */
    fun decode(code: String): Decoded? {
        if (!isValid(code)) return null
        val cf = removeOmocodia(code)
        val yy = cf.substring(6, 8).toIntOrNull() ?: return null
        val month = MONTHS.indexOf(cf[8]) + 1
        var day = cf.substring(9, 11).toIntOrNull() ?: return null
        val sex = if (day > 40) "F" else "M"
        if (day > 40) day -= 40
        val currentYY = LocalDate.now().year % 100
        val year = if (yy <= currentYY) 2000 + yy else 1900 + yy
        val date = runCatching { LocalDate.of(year, month, day) }.getOrNull() ?: return null
        return Decoded(sex, date, cf.substring(11, 15))
    }
}
