package app.familydocs.data

import android.content.Context
import androidx.annotation.StringRes
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import app.familydocs.R
import org.json.JSONArray
import org.json.JSONObject

/**
 * Una scheda: una persona della famiglia oppure un veicolo ([kind] = "VEICOLO").
 * I campi aggiunti nelle versioni successive sono facoltativi (nullable).
 */
@Entity(tableName = "persone")
data class Person(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Nome mostrato: "Nome Cognome" per le persone, il modello per i veicoli. */
    val name: String,
    val fiscalCode: String = "",
    val colorIndex: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val kind: String? = null,
    val firstName: String? = null,
    val lastName: String? = null,
    /** "M" o "F". */
    val sex: String? = null,
    val birthDate: Long? = null,
    val birthPlace: String? = null,
    /** Codice catastale del luogo di nascita (es. H501). */
    val birthPlaceCode: String? = null,
    val bloodType: String? = null,
    val allergies: String? = null,
    val medications: String? = null,
    val exemptions: String? = null,
    val doctor: String? = null,
    val doctorPhone: String? = null,
    val emergencyContact: String? = null,
    val emergencyPhone: String? = null,
    val healthNotes: String? = null,
    /** Targa, solo per i veicoli. */
    val plate: String? = null,
    /** Numeri personali oltre al codice fiscale: JSON [{"t": tipo, "l": etichetta, "v": valore}]. */
    val idNumbers: String? = null,
    /** Immagine preimpostata (chiave, ad esempio "fox"); null = iniziale o icona. */
    val avatar: String? = null,
)

const val KIND_VEHICLE = "VEICOLO"

val Person.isVehicle: Boolean get() = kind == KIND_VEHICLE

val Person.hasHealthInfo: Boolean
    get() = listOf(bloodType, allergies, medications, exemptions, doctor, doctorPhone, emergencyContact, emergencyPhone, healthNotes)
        .any { !it.isNullOrBlank() }

@Entity(
    tableName = "documenti",
    foreignKeys = [
        ForeignKey(
            entity = Person::class,
            parentColumns = ["id"],
            childColumns = ["personId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("personId")],
)
data class Document(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val personId: Long,
    val type: String,
    val customTitle: String = "",
    val number: String = "",
    val issuedBy: String = "",
    /** Giorni dall'epoch (LocalDate.toEpochDay). */
    val issueDate: Long? = null,
    /** Giorni dall'epoch (LocalDate.toEpochDay). */
    val expiryDate: Long? = null,
    /** Quanti giorni prima della scadenza avvisare; 0 = nessun avviso. */
    val reminderDays: Int = 60,
    val notes: String = "",
    /** Nomi dei file cifrati delle foto. */
    val frontPhoto: String? = null,
    val backPhoto: String? = null,
    /** Ultimo giorno in cui è stata mandata una notifica di scadenza. */
    val lastNotifiedDay: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    /** Id degli eventi creati nel calendario del telefono, separati da virgola. */
    val calendarEvents: String? = null,
    /** Se valorizzato, il documento è stato sostituito da uno rinnovato ed è in archivio. */
    val archivedAt: Long? = null,
    /** Paese che ha rilasciato il documento (codice ISO a due lettere). */
    val country: String? = null,
    /** Campi aggiuntivi: JSON [{"k": chiave o etichetta, "v": valore}]. */
    val extraFields: String? = null,
    /** Foto intere (prima del ritaglio), per poter ritagliare di nuovo. */
    val frontOriginal: String? = null,
    val backOriginal: String? = null,
    /** Ritaglio usato: JSON con rotazione e angoli (vedi [CropData]). */
    val frontCrop: String? = null,
    val backCrop: String? = null,
)

/** Pagine in più (foto) o file PDF allegati a un documento. */
@Entity(
    tableName = "allegati",
    foreignKeys = [
        ForeignKey(
            entity = Document::class,
            parentColumns = ["id"],
            childColumns = ["documentId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("documentId")],
)
data class Attachment(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val documentId: Long,
    /** [ATTACHMENT_PHOTO] o [ATTACHMENT_PDF]. */
    val type: String,
    /** Nome del file cifrato. */
    val file: String,
    val label: String = "",
    val position: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    /** Foto intera prima del ritaglio e ritaglio usato (solo per le foto). */
    val original: String? = null,
    val crop: String? = null,
)

/** Tessera di un negozio: fedeltà, oppure a scalare ([prepaid]) con un saldo. */
@Entity(
    tableName = "tessere",
    foreignKeys = [
        ForeignKey(
            entity = Person::class,
            parentColumns = ["id"],
            childColumns = ["personId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("personId")],
)
data class StoreCard(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val prepaid: Boolean = false,
    val code: String,
    /** Tipo di codice (nome di ZXing, es. EAN_13); null = solo il numero, senza codice da mostrare. */
    val format: String? = null,
    /** Intestatario; null = di tutta la famiglia. */
    val personId: Long? = null,
    val colorIndex: Int = 0,
    /** Saldo nell'unità più piccola della valuta (centesimi), aggiornato a mano. */
    val balance: Long? = null,
    val currency: String? = null,
    val balanceAt: Long? = null,
    val pin: String = "",
    /** Giorni dall'epoch (LocalDate.toEpochDay). */
    val expiryDate: Long? = null,
    val notes: String = "",
    val uses: Int = 0,
    val lastUsedAt: Long? = null,
    val lastNotifiedDay: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

/** Quanti giorni prima della scadenza avvisare per una tessera. */
const val CARD_REMINDER_DAYS = 30

const val ATTACHMENT_PHOTO = "FOTO"
const val ATTACHMENT_PDF = "PDF"

enum class DocType(
    @StringRes val label: Int,
    val defaultReminder: Int,
    val forVehicle: Boolean = false,
    @StringRes val numberLabel: Int = R.string.field_number,
    @StringRes val issuerLabel: Int = R.string.field_issued_by,
    @StringRes val issueLabel: Int = R.string.field_issue_date,
    @StringRes val expiryLabel: Int = R.string.field_expiry,
) {
    CARTA_IDENTITA(R.string.doc_id_card, 90),
    PASSAPORTO(R.string.doc_passport, 180),
    PATENTE(R.string.doc_driving_licence, 90),
    TESSERA_SANITARIA(R.string.doc_health_card, 60, numberLabel = R.string.field_card_number),
    PERMESSO_SOGGIORNO(R.string.doc_residence_permit, 90),
    VISTO(R.string.doc_visa, 30),
    TESSERA_FISCALE(R.string.doc_tax_card, 0),
    TESSERA_ELETTORALE(R.string.doc_voter_card, 0),
    CERTIFICATO_NASCITA(R.string.doc_birth_certificate, 0),
    LIBRETTO(R.string.doc_registration, 0, true, R.string.field_registration_number, R.string.field_holder, R.string.field_first_registration, R.string.field_expiry),
    ASSICURAZIONE(R.string.doc_insurance, 30, true, R.string.field_policy_number, R.string.field_insurer, R.string.field_start_date, R.string.field_expiry),
    BOLLO(R.string.doc_road_tax, 30, true, R.string.field_payment_reference, R.string.field_region, R.string.field_paid_on, R.string.field_next_due),
    REVISIONE(R.string.doc_inspection, 30, true, R.string.field_number, R.string.field_inspection_centre, R.string.field_last_inspection, R.string.field_next_inspection),
    TAGLIANDO(R.string.doc_service, 30, true, R.string.field_km, R.string.field_garage, R.string.field_last_service, R.string.field_next_service),
    ALTRO(R.string.doc_other, 60);

    /** Tipi da proporre per una persona o per un veicolo. */
    fun availableFor(vehicle: Boolean): Boolean = this == ALTRO || forVehicle == vehicle

    companion object {
        fun from(name: String): DocType = entries.firstOrNull { it.name == name } ?: ALTRO
        fun default(vehicle: Boolean): DocType = if (vehicle) ASSICURAZIONE else CARTA_IDENTITA
    }
}

val Document.docType: DocType get() = DocType.from(type)

val Document.isArchived: Boolean get() = archivedAt != null

fun Document.title(context: Context): String =
    if (docType == DocType.ALTRO && customTitle.isNotBlank()) customTitle else context.getString(docType.label)

/** Coppia etichetta/valore salvata in JSON (numeri personali e campi aggiuntivi). */
data class Entry(val type: String, val label: String, val value: String)

object EntryJson {
    fun parse(json: String?): List<Entry> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(json)
            (0 until array.length()).map { i ->
                val o = array.getJSONObject(i)
                Entry(o.optString("t", ""), o.optString("l", o.optString("k", "")), o.optString("v", ""))
            }
        }.getOrDefault(emptyList())
    }

    fun write(entries: List<Entry>): String? {
        val kept = entries.filter { it.value.isNotBlank() }
        if (kept.isEmpty()) return null
        val array = JSONArray()
        kept.forEach { array.put(JSONObject().put("t", it.type).put("l", it.label).put("v", it.value.trim())) }
        return array.toString()
    }
}

/** Ritaglio di una foto: rotazione (0, 90, 180, 270) e 8 coordinate da 0 a 1 degli angoli. */
data class CropData(val rotation: Int, val corners: List<Float>) {
    fun toJson(): String = JSONObject()
        .put("r", rotation)
        .put("c", JSONArray().apply { corners.forEach { put(it.toDouble()) } })
        .toString()

    companion object {
        fun parse(json: String?): CropData? {
            if (json.isNullOrBlank()) return null
            return runCatching {
                val o = JSONObject(json)
                val c = o.getJSONArray("c")
                val corners = (0 until c.length()).map { c.getDouble(it).toFloat() }
                if (corners.size == 8) CropData(o.optInt("r", 0), corners) else null
            }.getOrNull()
        }
    }
}

val Person.extraIds: List<Entry> get() = EntryJson.parse(idNumbers)
val Document.extras: List<Entry> get() = EntryJson.parse(extraFields)

/** Da quanti giorni prima della scadenza il documento compare tra quelli "da rinnovare". */
fun Document.soonDays(): Int = if (reminderDays > 0) maxOf(reminderDays, 30) else 60
