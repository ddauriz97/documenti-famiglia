package io.github.ddauriz97.documenti.fiscal

import android.content.Context
import java.text.Normalizer

/** Un comune (anche soppresso) o uno Stato estero, con il suo codice catastale. */
data class Place(
    val code: String,
    val name: String,
    val province: String,
    val validFrom: Long?,
    val validTo: Long?,
) {
    val isForeign: Boolean get() = province == "EE"
    val isCurrent: Boolean get() = validTo == null
    val display: String get() = if (isForeign) "$name (estero)" else "$name ($province)"

    fun validOn(epochDay: Long?): Boolean =
        epochDay == null || ((validFrom == null || epochDay >= validFrom) && (validTo == null || epochDay <= validTo))
}

/** Elenco dei luoghi di nascita, incluso nell'app (assets/luoghi.tsv): funziona offline. */
object Places {
    @Volatile
    private var cache: List<Pair<Place, String>>? = null

    private fun key(s: String): String =
        Normalizer.normalize(s, Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .lowercase()
            .replace(Regex("[^a-z0-9]+"), " ")
            .trim()

    private fun load(context: Context): List<Pair<Place, String>> =
        cache ?: synchronized(this) {
            cache ?: context.assets.open("luoghi.tsv").bufferedReader(Charsets.UTF_8).useLines { lines ->
                lines.filter { it.isNotBlank() && !it.startsWith("#") }
                    .mapNotNull { line ->
                        val p = line.split('\t')
                        if (p.size < 5) return@mapNotNull null
                        val place = Place(p[0], p[1], p[2], p[3].toLongOrNull(), p[4].toLongOrNull())
                        place to key(place.name)
                    }
                    .toList()
            }.also { cache = it }
        }

    /** Da chiamare in background per avere la ricerca subito pronta. */
    fun preload(context: Context) {
        load(context)
    }

    /**
     * Cerca per nome: prima i luoghi che iniziano con il testo, poi quelli che lo contengono;
     * a parità, quelli validi alla data di nascita e quelli ancora esistenti.
     */
    fun search(context: Context, query: String, birthDate: Long?, limit: Int = 8): List<Place> {
        val q = key(query.substringBefore('('))
        if (q.length < 2) return emptyList()
        return load(context).asSequence()
            .filter { (_, k) -> k.contains(q) }
            .map { it.first }
            .sortedWith(
                compareBy<Place>(
                    { !key(it.name).startsWith(q) },
                    { !it.validOn(birthDate) },
                    { !it.isCurrent },
                    { it.isForeign },
                    { it.name.length },
                    { it.name },
                ),
            )
            .take(limit)
            .toList()
    }

    fun byCode(context: Context, code: String, date: Long? = null): Place? {
        val matches = load(context).map { it.first }.filter { it.code.equals(code, ignoreCase = true) }
        return matches.firstOrNull { it.validOn(date) } ?: matches.firstOrNull { it.isCurrent } ?: matches.firstOrNull()
    }
}
