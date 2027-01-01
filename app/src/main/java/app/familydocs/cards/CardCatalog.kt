package app.familydocs.cards

import app.familydocs.data.StoreCard
import app.familydocs.fiscal.FiscalCode
import java.text.Normalizer
import kotlin.math.absoluteValue

enum class CardCategory { GROCERY, PHARMACY, BEAUTY, FUEL, FASHION, SPORT, HOME, TECH, BOOKS, TOYS, PETS, FOOD, TRAVEL, OTHER }

/** Colori delle tessere: tutti abbastanza scuri da leggerci sopra il testo bianco. */
object CardColors {
    const val BLUE = 0
    const val RED = 1
    const val GREEN = 2
    const val ORANGE = 3
    const val PURPLE = 4
    const val TEAL = 5
    const val PINK = 6
    const val NAVY = 7
    const val BROWN = 8
    const val GRAY = 9

    val ARGB = listOf(
        0xFF1A5FB4, 0xFFC62828, 0xFF2E7D32, 0xFFB45309, 0xFF7B3FA0,
        0xFF00766C, 0xFFB8326A, 0xFF1F3A5F, 0xFF6D4C41, 0xFF455A64,
    )
}

class Store(val name: String, val color: Int, val category: CardCategory, vararg aliases: String) {
    internal val keys = (listOf(name) + aliases).map(CardCatalog::normalize)
}

/**
 * Riconosce i negozi dal nome, per proporre colore e icona senza chiederli.
 * Dal solo codice a barre non si può sapere di che negozio è una tessera: i prefissi non sono
 * pubblici. Per questo [similar] impara dalle tessere già salvate.
 */
object CardCatalog {
    private val stores = with(CardColors) {
        listOf(
            Store("Esselunga", BLUE, CardCategory.GROCERY, "Fìdaty", "Fidaty"),
            Store("Coop", RED, CardCategory.GROCERY, "Ipercoop"),
            Store("Conad", RED, CardCategory.GROCERY),
            Store("Carrefour", BLUE, CardCategory.GROCERY),
            Store("Lidl", BLUE, CardCategory.GROCERY, "Lidl Plus"),
            Store("Eurospin", NAVY, CardCategory.GROCERY),
            Store("Eurospar", GREEN, CardCategory.GROCERY),
            Store("Interspar", GREEN, CardCategory.GROCERY),
            Store("Despar", GREEN, CardCategory.GROCERY),
            Store("MD", BLUE, CardCategory.GROCERY),
            Store("Penny", RED, CardCategory.GROCERY, "Penny Market"),
            Store("Aldi", NAVY, CardCategory.GROCERY),
            Store("PAM", GREEN, CardCategory.GROCERY, "Panorama"),
            Store("Crai", RED, CardCategory.GROCERY),
            Store("Sigma", RED, CardCategory.GROCERY),
            Store("Iper", RED, CardCategory.GROCERY),
            Store("Bennet", RED, CardCategory.GROCERY),
            Store("Tigros", GREEN, CardCategory.GROCERY),
            Store("Famila", RED, CardCategory.GROCERY),
            Store("Alì", RED, CardCategory.GROCERY, "Aliper"),
            Store("Poli", RED, CardCategory.GROCERY, "Iperpoli", "Regina"),
            Store("Famiglia Cooperativa", GREEN, CardCategory.GROCERY),
            Store("MPreis", RED, CardCategory.GROCERY),
            Store("NaturaSì", GREEN, CardCategory.GROCERY),
            Store("Metro", NAVY, CardCategory.GROCERY),
            Store("Acqua & Sapone", TEAL, CardCategory.BEAUTY),
            Store("Tigotà", PINK, CardCategory.BEAUTY),
            Store("dm", NAVY, CardCategory.BEAUTY),
            Store("Sephora", GRAY, CardCategory.BEAUTY),
            Store("Douglas", TEAL, CardCategory.BEAUTY),
            Store("Kiko", PURPLE, CardCategory.BEAUTY),
            Store("Lloyds Farmacia", GREEN, CardCategory.PHARMACY),
            Store("Eni", ORANGE, CardCategory.FUEL, "Enilive", "Agip"),
            Store("Q8", BLUE, CardCategory.FUEL),
            Store("IP", BLUE, CardCategory.FUEL),
            Store("Tamoil", BLUE, CardCategory.FUEL),
            Store("Esso", BLUE, CardCategory.FUEL),
            Store("OVS", NAVY, CardCategory.FASHION, "Upim"),
            Store("H&M", RED, CardCategory.FASHION),
            Store("Zara", GRAY, CardCategory.FASHION),
            Store("Benetton", GREEN, CardCategory.FASHION),
            Store("Calzedonia", NAVY, CardCategory.FASHION, "Intimissimi"),
            Store("Decathlon", BLUE, CardCategory.SPORT),
            Store("Cisalfa", RED, CardCategory.SPORT),
            Store("Sportler", RED, CardCategory.SPORT),
            Store("IKEA", BLUE, CardCategory.HOME, "Ikea Family"),
            Store("Leroy Merlin", GREEN, CardCategory.HOME),
            Store("OBI", ORANGE, CardCategory.HOME),
            Store("Brico io", RED, CardCategory.HOME),
            Store("Bricocenter", GREEN, CardCategory.HOME),
            Store("Maisons du Monde", BROWN, CardCategory.HOME),
            Store("MediaWorld", RED, CardCategory.TECH, "Media World"),
            Store("Unieuro", ORANGE, CardCategory.TECH),
            Store("Euronics", NAVY, CardCategory.TECH),
            Store("Trony", RED, CardCategory.TECH),
            Store("Expert", ORANGE, CardCategory.TECH),
            Store("GameStop", GRAY, CardCategory.TECH),
            Store("Amazon", NAVY, CardCategory.OTHER),
            Store("Feltrinelli", RED, CardCategory.BOOKS),
            Store("Mondadori", RED, CardCategory.BOOKS),
            Store("Giunti", BLUE, CardCategory.BOOKS),
            Store("Toys Center", BLUE, CardCategory.TOYS),
            Store("Prénatal", PINK, CardCategory.TOYS),
            Store("Chicco", BLUE, CardCategory.TOYS),
            Store("Arcaplanet", GREEN, CardCategory.PETS),
            Store("Maxi Zoo", RED, CardCategory.PETS),
            Store("Autogrill", RED, CardCategory.FOOD),
            Store("McDonald's", RED, CardCategory.FOOD),
            Store("Old Wild West", BROWN, CardCategory.FOOD),
            Store("Trenitalia", RED, CardCategory.TRAVEL, "Cartafreccia"),
            Store("Italo", RED, CardCategory.TRAVEL),
        )
    }

    /** Parole comuni, per i negozi che non sono nell'elenco. */
    private val words: Map<String, CardCategory> = buildMap {
        fun add(category: CardCategory, vararg keys: String) = keys.forEach { put(it, category) }
        add(CardCategory.GROCERY, "supermercato", "supermercati", "supermarket", "market", "iper", "alimentari", "grocery")
        add(CardCategory.PHARMACY, "farmacia", "farmacie", "parafarmacia", "pharmacy")
        add(CardCategory.BEAUTY, "profumeria", "profumerie", "parrucchiere", "estetica", "beauty", "ottica")
        add(CardCategory.FUEL, "benzina", "carburante", "distributore", "fuel")
        add(CardCategory.FASHION, "abbigliamento", "scarpe", "calzature", "moda", "shoes", "fashion")
        add(CardCategory.SPORT, "sport", "sports", "palestra", "piscina", "gym")
        add(CardCategory.HOME, "brico", "ferramenta", "arredamento", "casa", "giardino", "home")
        add(CardCategory.TECH, "elettronica", "computer", "electronics")
        add(CardCategory.BOOKS, "libreria", "biblioteca", "libri", "cartoleria", "library", "books")
        add(CardCategory.TOYS, "giocattoli", "giochi", "bimbi", "toys")
        add(CardCategory.PETS, "animali", "pet", "pets", "zoo")
        add(CardCategory.FOOD, "ristorante", "pizzeria", "bar", "gelateria", "pasticceria", "caffe", "mensa", "restaurant", "coffee")
        add(CardCategory.TRAVEL, "treno", "autobus", "bus", "trasporti", "parcheggio", "hotel", "parking")
    }

    internal fun normalize(text: String): String =
        Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
            .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
            .trim()

    fun match(name: String): Store? {
        val text = " " + normalize(name) + " "
        return stores
            .mapNotNull { store -> store.keys.filter { " $it " in text }.maxOfOrNull { it.length }?.let { store to it } }
            .maxByOrNull { it.second }
            ?.first
    }

    fun category(name: String): CardCategory =
        match(name)?.category ?: normalize(name).split(' ').firstNotNullOfOrNull { words[it] } ?: CardCategory.OTHER

    /** Colore del negozio se è conosciuto, altrimenti uno sempre uguale per lo stesso nome. */
    fun color(name: String): Int =
        match(name)?.color ?: ((normalize(name).hashCode() % CardColors.ARGB.size).absoluteValue)

    /** Nomi da proporre mentre si scrive. */
    fun suggest(query: String): List<String> {
        val q = normalize(query)
        if (q.length < 2) return emptyList()
        return stores
            .filter { store -> store.keys.any { key -> key.startsWith(q) || " $q" in " $key" } && normalize(store.name) != q }
            .map { it.name }
            .take(4)
    }

    /**
     * Tessera già salvata che sembra dello stesso negozio: stesso tipo di codice, stessa lunghezza
     * e almeno [MIN_PREFIX] caratteri iniziali uguali. null se il dubbio resta tra negozi diversi.
     */
    fun similar(code: ScannedCode, cards: List<StoreCard>): StoreCard? {
        val candidates = cards
            .filter { it.format == code.format.name && it.code.length == code.text.length && it.code != code.text }
            .map { it to it.code.commonPrefixWith(code.text).length }
            .filter { it.second >= MIN_PREFIX }
        val longest = candidates.maxOfOrNull { it.second } ?: return null
        val best = candidates.filter { it.second == longest }.map { it.first }
        return best.first().takeIf { best.distinctBy { c -> normalize(c.name) }.size == 1 }
    }

    /**
     * Tessera già salvata con lo stesso codice. La tessera sanitaria non conta: più negozi la usano
     * come tessera fedeltà, quindi lo stesso codice può servire per negozi diversi.
     */
    fun duplicate(code: String, cards: List<StoreCard>, exceptId: Long?): StoreCard? =
        if (code.isBlank() || FiscalCode.isValid(code)) null else cards.firstOrNull { it.id != exceptId && it.code == code }

    private const val MIN_PREFIX = 6
}
