package io.github.ddauriz97.documenti.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "persone")
data class Person(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val fiscalCode: String = "",
    val colorIndex: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
)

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
)

enum class DocType(val label: String, val defaultReminder: Int) {
    CARTA_IDENTITA("Carta d'identità", 90),
    PASSAPORTO("Passaporto", 180),
    PATENTE("Patente", 90),
    TESSERA_SANITARIA("Tessera sanitaria", 60),
    PERMESSO_SOGGIORNO("Permesso di soggiorno", 90),
    TESSERA_ELETTORALE("Tessera elettorale", 0),
    ALTRO("Altro documento", 60);

    companion object {
        fun from(name: String): DocType = entries.firstOrNull { it.name == name } ?: ALTRO
    }
}

val Document.docType: DocType get() = DocType.from(type)

fun Document.title(): String =
    if (docType == DocType.ALTRO && customTitle.isNotBlank()) customTitle else docType.label

/** Da quanti giorni prima della scadenza il documento compare tra quelli "da rinnovare". */
fun Document.soonDays(): Int = if (reminderDays > 0) maxOf(reminderDays, 30) else 60
