package io.github.ddauriz97.documenti.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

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
)

const val ATTACHMENT_PHOTO = "FOTO"
const val ATTACHMENT_PDF = "PDF"

enum class DocType(
    val label: String,
    val defaultReminder: Int,
    val forVehicle: Boolean = false,
    val numberLabel: String = "Numero del documento",
    val issuerLabel: String = "Rilasciato da",
    val issueLabel: String = "Rilascio",
    val expiryLabel: String = "Scadenza",
) {
    CARTA_IDENTITA("Carta d'identità", 90),
    PASSAPORTO("Passaporto", 180),
    PATENTE("Patente", 90),
    TESSERA_SANITARIA("Tessera sanitaria", 60, numberLabel = "Numero della tessera"),
    PERMESSO_SOGGIORNO("Permesso di soggiorno", 90),
    TESSERA_ELETTORALE("Tessera elettorale", 0),
    LIBRETTO("Libretto di circolazione", 0, true, "Numero del libretto", "Intestatario", "Immatricolazione", "Scadenza"),
    ASSICURAZIONE("Assicurazione", 30, true, "Numero di polizza", "Compagnia", "Decorrenza", "Scadenza"),
    BOLLO("Bollo auto", 30, true, "Riferimento pagamento", "Regione", "Pagato il", "Prossima scadenza"),
    REVISIONE("Revisione", 30, true, "Numero", "Centro revisioni", "Ultima revisione", "Prossima revisione"),
    TAGLIANDO("Tagliando", 30, true, "Chilometri", "Officina", "Ultimo tagliando", "Prossimo tagliando"),
    ALTRO("Altro documento", 60);

    /** Tipi da proporre per una persona o per un veicolo. */
    fun availableFor(vehicle: Boolean): Boolean = this == ALTRO || forVehicle == vehicle

    companion object {
        fun from(name: String): DocType = entries.firstOrNull { it.name == name } ?: ALTRO
        fun default(vehicle: Boolean): DocType = if (vehicle) ASSICURAZIONE else CARTA_IDENTITA
    }
}

val Document.docType: DocType get() = DocType.from(type)

val Document.isArchived: Boolean get() = archivedAt != null

fun Document.title(): String =
    if (docType == DocType.ALTRO && customTitle.isNotBlank()) customTitle else docType.label

/** Da quanti giorni prima della scadenza il documento compare tra quelli "da rinnovare". */
fun Document.soonDays(): Int = if (reminderDays > 0) maxOf(reminderDays, 30) else 60
