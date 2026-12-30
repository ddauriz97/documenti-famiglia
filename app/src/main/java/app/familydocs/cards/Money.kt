package app.familydocs.cards

import java.math.BigDecimal
import java.text.DecimalFormatSymbols
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

/** Importi in centesimi (o nell'unità più piccola della valuta), senza errori di arrotondamento. */
object Money {
    private const val MAX_LENGTH = 12

    fun currency(code: String?): Currency = runCatching { Currency.getInstance(code) }.getOrDefault(Currency.getInstance("EUR"))

    /** Valuta del Paese scelto nelle impostazioni. */
    fun currencyOf(country: String): String =
        runCatching { Currency.getInstance(Locale.Builder().setRegion(country).build())?.currencyCode }.getOrNull() ?: "EUR"

    /** Accetta sia la virgola sia il punto come separatore dei decimali. null se non è un importo. */
    fun parse(text: String, currency: Currency): Long? {
        val clean = text.filterNot { it.isWhitespace() || it == '\u00A0' }
        if (clean.isEmpty() || clean.length > MAX_LENGTH) return null
        if (clean.any { it !in '0'..'9' && it != ',' && it != '.' }) return null
        if (clean.none { it in '0'..'9' }) return null
        val digits = currency.defaultFractionDigits.coerceAtLeast(0)
        val last = clean.lastIndexOfAny(charArrayOf(',', '.'))
        val decimals = if (last < 0) 0 else clean.length - last - 1
        val number = when {
            last < 0 -> clean
            decimals <= digits -> clean.substring(0, last).filter { it.isDigit() }.ifEmpty { "0" } + "." + clean.substring(last + 1)
            // Tre cifre dopo l'ultimo separatore: è quello delle migliaia (1.234).
            decimals == 3 && last > 0 -> clean.filter { it.isDigit() }
            else -> return null
        }.removeSuffix(".")
        return runCatching { BigDecimal(number).movePointRight(digits).longValueExact() }.getOrNull()
    }

    fun format(amount: Long, currency: Currency): String =
        NumberFormat.getCurrencyInstance().apply {
            this.currency = currency
            minimumFractionDigits = currency.defaultFractionDigits.coerceAtLeast(0)
            maximumFractionDigits = currency.defaultFractionDigits.coerceAtLeast(0)
        }.format(decimal(amount, currency))

    /** Importo da mettere in un campo da modificare: senza simbolo né migliaia. */
    fun toInput(amount: Long, currency: Currency): String =
        decimal(amount, currency).toPlainString().replace('.', DecimalFormatSymbols.getInstance().decimalSeparator)

    private fun decimal(amount: Long, currency: Currency): BigDecimal =
        BigDecimal.valueOf(amount, currency.defaultFractionDigits.coerceAtLeast(0))
}
