package app.familydocs.mrz

import java.text.Normalizer
import java.time.LocalDate
import java.util.Locale

/** Che documento è, secondo la prima lettera delle righe. */
enum class MrzKind { PASSPORT, VISA, CARD }

/**
 * Dati delle righe con i simboli "<<<" di passaporti e carte elettroniche.
 * Un campo è null se la sua cifra di controllo non torna: meglio vuoto che sbagliato.
 */
data class MrzData(
    val kind: MrzKind,
    /** Paese di rilascio, codice ISO a due lettere. */
    val country: String?,
    /** Cognome e nome, senza accenti né apostrofi (nelle righe non ci sono). */
    val lastName: String,
    val firstName: String,
    val number: String?,
    val birthDate: Long?,
    /** "M" o "F". */
    val sex: String?,
    val expiryDate: Long?,
)

/** Interpretazione delle righe secondo lo standard ICAO 9303 (formati TD1, TD2 e TD3). */
object Mrz {
    private val WEIGHTS = intArrayOf(7, 3, 1)

    private const val MAX_SHIFT = 2

    /** Lettere e cifre che una foto fa confondere. */
    private const val LETTERS = "OQDILZSGBTA"
    private const val DIGITS = "00011256874"

    fun checkDigit(text: String): Char {
        var sum = 0
        text.forEachIndexed { i, c ->
            val value = when (c) {
                in '0'..'9' -> c - '0'
                in 'A'..'Z' -> c - 'A' + 10
                else -> 0
            }
            sum += value * WEIGHTS[i % 3]
        }
        return '0' + sum % 10
    }

    /**
     * Cerca i dati tra le righe lette, dall'alto in basso. Ci vogliono almeno due cifre di
     * controllo giuste su tre (numero, nascita, scadenza): un testo qualsiasi non passa.
     */
    fun parse(lines: List<String>, today: LocalDate = LocalDate.now()): MrzData? {
        val found = mutableListOf<Pair<Int, MrzData>>()
        for (i in lines.indices) {
            val line = lines[i]
            val previous = lines.getOrNull(i - 1).orEmpty()
            val next = lines.getOrNull(i + 1).orEmpty()
            val afterNext = lines.getOrNull(i + 2).orEmpty()
            // Un segno sul bordo può essere stato letto come un carattere in più all'inizio.
            for (shift in 0..MAX_SHIFT) {
                twoLines(previous, line.drop(shift), today)?.let { found += it.first - shift to it.second }
                for (other in 0..MAX_SHIFT - shift) {
                    threeLines(line.drop(shift), next.drop(other), afterNext, today)?.let { found += it.first - shift - other to it.second }
                }
            }
        }
        return found.maxByOrNull { it.first }?.second
    }

    /** Passaporti e visti (due righe da 44) e vecchie carte (due righe da 36): i campi sono negli stessi posti. */
    private fun twoLines(first: String, second: String, today: LocalDate): Pair<Int, MrzData>? {
        if (second.length < 28) return null
        // La prima riga dice che documento è; se è illeggibile basta la seconda, lunga come quella del passaporto.
        val head = (0..MAX_SHIFT).map { first.drop(it) }.firstOrNull {
            val issuer = letters(it.drop(2).take(3))
            it.length >= 34 && it.first() in "PVIAC" &&
                // Sui visti il Paese che rilascia può essere un'organizzazione, diverso dalla cittadinanza.
                (country(issuer) != null || issuer == letters(second.substring(10, 13)) || it.startsWith("V<"))
        }
        val kind = when (head?.first()) {
            'P' -> MrzKind.PASSPORT
            'V' -> MrzKind.VISA
            null -> if (second.length in 42..46) MrzKind.PASSPORT else return null
            else -> MrzKind.CARD
        }
        val issuer = head?.substring(2, 5) ?: second.substring(10, 13)
        return build(
            kind = kind,
            issuer = letters(issuer),
            names = head?.drop(5).orEmpty(),
            number = number(second.substring(0, 9), second[9], letters(issuer)),
            birth = second.substring(13, 20),
            sex = second[20],
            expiry = second.substring(21, 28),
            today = today,
        )
    }

    /** Carte d'identità elettroniche e permessi di soggiorno: tre righe da 30. */
    private fun threeLines(first: String, second: String, third: String, today: LocalDate): Pair<Int, MrzData>? {
        if (first.length < 15 || second.length < 15 || first.first() !in "IAC1") return null
        val issuer = letters(first.substring(2, 5))
        val short = number(first.substring(5, 14), first[14], issuer)
        // Numeri oltre i 9 caratteri: "<" al posto della cifra di controllo, il resto prosegue dopo.
        val rest = first.drop(15).substringBefore('<')
        val long = if (short == null && first[14] == '<' && rest.length >= 2) {
            number(first.substring(5, 14) + rest.dropLast(1), rest.last(), issuer)
        } else {
            null
        }
        // Un carattere di troppo: il bordo della tessera, letto come una "I".
        val holder = if (third.length == 31 && third.first() in "I1LJ") third.drop(1) else third
        return build(
            kind = MrzKind.CARD,
            issuer = issuer,
            // Più corta di così è stata letta a metà: meglio nessun nome che mezzo nome.
            names = if (holder.length >= 28) holder.dropWhile { it == '<' } else "",
            number = short ?: long,
            birth = second.substring(0, 7),
            sex = second[7],
            expiry = second.substring(8, 15),
            today = today,
        )
    }

    private fun build(
        kind: MrzKind,
        issuer: String,
        names: String,
        number: String?,
        birth: String,
        sex: Char,
        expiry: String,
        today: LocalDate,
    ): Pair<Int, MrzData>? {
        val birthDate = date(birth) { year -> if (2000 + year > today.year) 1900 + year else 2000 + year }
            ?.takeIf { it <= today.toEpochDay() }
        val expiryDate = date(expiry) { year -> if (2000 + year > today.year + 60) 1900 + year else 2000 + year }
        val valid = listOfNotNull(number, birthDate, expiryDate).size
        if (valid < 2) return null
        val country = country(issuer)
        val (last, first) = names(names)
        val data = MrzData(
            kind = kind,
            country = country,
            lastName = last,
            firstName = first,
            number = number,
            birthDate = birthDate,
            sex = when (sex) {
                'M', 'F' -> sex.toString()
                else -> null
            },
            expiryDate = expiryDate,
        )
        val score = valid * 10 + (if (country != null) 3 else 0) + (if (last.isNotEmpty() && first.isNotEmpty()) 2 else 0)
        return score to data
    }

    /**
     * Numero del documento, se la cifra di controllo torna. Lettere e cifre simili si correggono
     * solo nei numeri italiani, di cui si sa dove stanno le une e le altre.
     */
    private fun number(field: String, check: Char, issuer: String): String? {
        val digit = digits(check.toString()).single()
        if (!digit.isDigit() || field.all { it == '<' }) return null
        fun clean(s: String) = s.trimEnd('<').takeIf { it.length >= 5 && '<' !in it }
        fun ok(s: String) = checkDigit(s) == digit
        // Numeri italiani: AA1234567 sul passaporto, CA12345AA sulla carta elettronica.
        if (issuer == "ITA" && field.length == 9) {
            val middle = digits(field.substring(2, 7))
            val asCard = letters(field.take(2)) + middle + letters(field.takeLast(2))
            val asPassport = letters(field.take(2)) + middle + digits(field.takeLast(2))
            val likely = listOf(asPassport, asCard).filter { ok(it) && ITALIAN.matches(it) }
            val distance = { s: String -> s.indices.count { s[it] != field[it] } }
            likely.minByOrNull(distance)?.takeIf { distance(it) <= 2 }?.let { return it }
        }
        return if (ok(field)) clean(field) else null
    }

    private val ITALIAN = Regex("[A-Z]{2}[0-9]{5}([0-9]{2}|[A-Z]{2})")

    private fun digits(s: String): String = s.map { c ->
        LETTERS.indexOf(c).takeIf { it >= 0 }?.let { DIGITS[it] } ?: c
    }.joinToString("")

    private fun letters(s: String): String = s.map { c ->
        if (c.isDigit()) LETTERS.getOrNull(DIGITS.indexOf(c)) ?: c else c
    }.joinToString("")

    /** Data AAMMGG seguita dalla sua cifra di controllo. */
    private fun date(field: String, year: (Int) -> Int): Long? {
        val d = digits(field)
        if (!d.all { it.isDigit() } || checkDigit(d.take(6)) != d[6]) return null
        return runCatching {
            LocalDate.of(year(d.take(2).toInt()), d.substring(2, 4).toInt(), d.substring(4, 6).toInt()).toEpochDay()
        }.getOrNull()
    }

    private fun names(field: String): Pair<String, String> {
        val text = letters(field).trimEnd('<')
        fun words(s: String) = s.split('<').filter { it.isNotEmpty() }
            .joinToString(" ") { it.take(1) + it.drop(1).lowercase(Locale.ROOT) }
        return words(text.substringBefore("<<")) to words(text.substringAfter("<<", ""))
    }

    private val ISO3: Map<String, String> by lazy {
        Locale.getISOCountries().mapNotNull { code ->
            runCatching { Locale("", code).isO3Country }.getOrNull()?.takeIf { it.isNotEmpty() }?.let { it to code }
        }.toMap() + mapOf("D" to "DE", "RKS" to "XK", "GBD" to "GB", "GBN" to "GB", "GBO" to "GB", "GBP" to "GB", "GBS" to "GB")
    }

    private fun country(code: String): String? = ISO3[code.trimEnd('<')]

    /**
     * True se il nome sul documento può essere quello scritto nell'app: almeno un cognome e un
     * nome in comune, senza badare ad accenti, apostrofi, ordine e secondi nomi.
     */
    fun sameName(data: MrzData, name: String): Boolean {
        val mine = compact(name)
        fun anyIn(words: String) = words.split(' ').map(::compact).filter { it.isNotEmpty() }
            .let { parts -> parts.isEmpty() || parts.any { it in mine || simple(it) in simple(mine) } }
        return anyIn(data.lastName) && anyIn(data.firstName)
    }

    private fun compact(s: String): String =
        Normalizer.normalize(s, Normalizer.Form.NFD).uppercase(Locale.ROOT).filter { it in 'A'..'Z' }

    /** Nelle righe "ü" diventa "UE": si confrontano le parole anche senza quella "E". */
    private fun simple(s: String): String = s.replace("AE", "A").replace("OE", "O").replace("UE", "U")
}
