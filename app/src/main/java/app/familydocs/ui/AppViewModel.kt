package app.familydocs.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.RectF
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.familydocs.backup.BackupManager
import app.familydocs.calendar.CalendarSync
import app.familydocs.cards.ScannedCode
import app.familydocs.data.ATTACHMENT_PDF
import app.familydocs.data.AppDatabase
import app.familydocs.data.Attachment
import app.familydocs.data.Document
import app.familydocs.data.Person
import app.familydocs.data.PhotoStore
import app.familydocs.data.StoreCard
import app.familydocs.R
import app.familydocs.data.extras
import app.familydocs.data.title
import app.familydocs.ids.NationalNames
import app.familydocs.fiscal.Barcode
import app.familydocs.mrz.MrzData
import app.familydocs.mrz.MrzNet
import app.familydocs.mrz.MrzReader
import app.familydocs.share.ShareEntry
import app.familydocs.share.ShareImage
import app.familydocs.share.Sharing
import app.familydocs.util.Dates
import app.familydocs.util.ImageEffects
import app.familydocs.util.Images
import app.familydocs.util.PdfPages
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

sealed interface Screen {
    data object Home : Screen
    data class PersonDetail(val personId: Long) : Screen
    data class PersonEdit(val personId: Long?, val vehicle: Boolean = false) : Screen
    data class DocumentDetail(val documentId: Long) : Screen
    data class DocumentEdit(val documentId: Long?, val personId: Long, val renewOf: Long? = null) : Screen
    data object Settings : Screen
    data object Travel : Screen
    data class PhotoViewer(val photos: List<String>, val start: Int = 0) : Screen
    data class PdfViewer(val file: String, val title: String) : Screen
    data class Share(val preselected: Set<Long>, val focusPerson: Long? = null) : Screen
    data object Cards : Screen
    data class CardShow(val cardId: Long) : Screen
    data class CardEdit(val cardId: Long?) : Screen
}

class InvalidPdfException : Exception()
class PdfTooLargeException : Exception()

/** Allegato in modifica: [id] = 0 se non ancora salvato. */
data class AttachmentDraft(
    val id: Long,
    val type: String,
    val file: String,
    val label: String,
    val original: String? = null,
    val crop: String? = null,
)

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val db = AppDatabase.get(app)
    private val files = PhotoStore(app)
    private val backup = BackupManager(app, db, files)
    private val context get() = getApplication<Application>()

    /** Pila di navigazione: sopravvive alla rotazione dello schermo. */
    val backStack = mutableStateListOf<Screen>(Screen.Home)

    val persons: StateFlow<List<Person>?> =
        db.persons().observeAll().stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val documents: StateFlow<List<Document>?> =
        db.documents().observeAll().stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val attachments: StateFlow<List<Attachment>?> =
        db.attachments().observeAll().stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val cards: StateFlow<List<StoreCard>?> =
        db.cards().observeAll().stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun navigate(screen: Screen) {
        backStack.add(screen)
    }

    fun back() {
        if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
    }

    fun replaceTop(screen: Screen) {
        backStack[backStack.lastIndex] = screen
    }

    /** Apre le tessere dalla scorciatoia dell'icona, senza far perdere un modulo aperto. */
    fun openCards() {
        when (backStack.last()) {
            Screen.Cards, is Screen.PersonEdit, is Screen.DocumentEdit, is Screen.CardEdit -> Unit
            else -> navigate(Screen.Cards)
        }
    }

    private fun personName(personId: Long): String =
        persons.value?.firstOrNull { it.id == personId }?.name.orEmpty()

    // ---------- Persone e veicoli ----------

    fun savePerson(person: Person, onSaved: (Long) -> Unit) {
        viewModelScope.launch {
            val id = if (person.id == 0L) {
                db.persons().insert(person)
            } else {
                db.persons().update(person)
                person.id
            }
            onSaved(id)
        }
    }

    fun setFiscalCode(personId: Long, code: String) {
        viewModelScope.launch {
            db.persons().get(personId)?.let { db.persons().update(it.copy(fiscalCode = code)) }
        }
    }

    fun deletePerson(person: Person) {
        viewModelScope.launch {
            val docs = db.documents().forPerson(person.id)
            val attached = docs.flatMap { db.attachments().forDocument(it.id) }
            db.persons().delete(person)
            withContext(Dispatchers.IO) {
                docs.forEach {
                    listOf(it.frontPhoto, it.backPhoto, it.frontOriginal, it.backOriginal).forEach { f -> files.delete(f) }
                    runCatching { CalendarSync.remove(context, it.calendarEvents) }
                }
                attached.forEach {
                    files.delete(it.file)
                    files.delete(it.original)
                }
            }
        }
    }

    // ---------- Documenti ----------

    fun saveDocument(
        document: Document,
        removedFiles: List<String>,
        attachmentDrafts: List<AttachmentDraft>,
        renewOf: Long?,
        onSaved: (Long) -> Unit,
    ) {
        viewModelScope.launch {
            val id = if (document.id == 0L) {
                db.documents().insert(document)
            } else {
                db.documents().update(document)
                document.id
            }

            val existing = db.attachments().forDocument(id)
            val keptIds = attachmentDrafts.map { it.id }.filter { it != 0L }.toSet()
            existing.filter { it.id !in keptIds }.forEach { db.attachments().delete(it) }
            attachmentDrafts.forEachIndexed { index, draft ->
                if (draft.id == 0L) {
                    db.attachments().insert(
                        Attachment(
                            documentId = id, type = draft.type, file = draft.file, label = draft.label, position = index,
                            original = draft.original, crop = draft.crop,
                        ),
                    )
                } else {
                    existing.firstOrNull { it.id == draft.id }?.let {
                        db.attachments().update(
                            it.copy(file = draft.file, label = draft.label, position = index, original = draft.original, crop = draft.crop),
                        )
                    }
                }
            }
            withContext(Dispatchers.IO) { removedFiles.forEach { files.delete(it) } }

            var saved = document.copy(id = id)
            if (renewOf != null) {
                val old = db.documents().get(renewOf)
                if (old != null) {
                    withContext(Dispatchers.IO) { runCatching { CalendarSync.remove(context, old.calendarEvents) } }
                    db.documents().archive(old.id, System.currentTimeMillis())
                    // Se il vecchio era nel calendario, ci va anche quello nuovo.
                    if (!old.calendarEvents.isNullOrBlank()) saved = saved.copy(calendarEvents = "")
                }
            }
            if (saved.calendarEvents != null) resyncCalendar(saved)
            onSaved(id)
        }
    }

    fun deleteDocument(document: Document) {
        viewModelScope.launch {
            val attached = db.attachments().forDocument(document.id)
            db.documents().delete(document)
            withContext(Dispatchers.IO) {
                listOf(document.frontPhoto, document.backPhoto, document.frontOriginal, document.backOriginal).forEach { files.delete(it) }
                attached.forEach {
                    files.delete(it.file)
                    files.delete(it.original)
                }
                runCatching { CalendarSync.remove(context, document.calendarEvents) }
            }
        }
    }

    fun discardFiles(names: List<String>) {
        if (names.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) { names.forEach { files.delete(it) } }
    }

    // ---------- Tessere ----------

    fun saveCard(card: StoreCard, onSaved: (Long) -> Unit) {
        viewModelScope.launch {
            val id = if (card.id == 0L) {
                db.cards().insert(card)
            } else {
                db.cards().update(card)
                card.id
            }
            onSaved(id)
        }
    }

    fun deleteCard(card: StoreCard) {
        viewModelScope.launch { db.cards().delete(card) }
    }

    fun markCardUsed(id: Long) {
        viewModelScope.launch { db.cards().markUsed(id, System.currentTimeMillis(), 10 * 60_000L) }
    }

    fun changeCardBalance(id: Long, delta: Long) {
        viewModelScope.launch { db.cards().changeBalance(id, delta, System.currentTimeMillis()) }
    }

    /** Apre la foto di una tessera scelta dalla galleria: resta in memoria, non viene salvata. */
    suspend fun openCardPhoto(uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        runCatching { Images.decode(context, uri, 2000) }.getOrNull()
    }

    /** Cerca il codice di una tessera in una foto. */
    suspend fun readCardCode(photo: Bitmap): ScannedCode? = withContext(Dispatchers.Default) {
        runCatching { Barcode.readCard(photo) }.getOrNull()
    }

    // ---------- Foto e PDF ----------

    /** Legge una foto appena scattata o scelta, pronta per il ritaglio. */
    suspend fun decodeForCrop(uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        runCatching { Images.decode(context, uri) }.getOrNull()
    }

    /** Decifra una foto già salvata. */
    suspend fun loadBitmap(name: String): Bitmap? = withContext(Dispatchers.IO) {
        files.load(name)?.let { Images.toBitmap(it) }
    }

    suspend fun loadPhoto(name: String): ImageBitmap? = withContext(Dispatchers.IO) {
        files.load(name)?.let { Images.toImageBitmap(it) }
    }

    /** Salva (cifrata) la foto intera, per poterla ritagliare di nuovo in futuro. */
    suspend fun saveOriginal(bitmap: Bitmap): String? = withContext(Dispatchers.IO) {
        runCatching { files.save(Images.encodeOriginal(bitmap)) }.getOrNull()
    }

    suspend fun savePhoto(bitmap: Bitmap): String? = withContext(Dispatchers.IO) {
        runCatching { files.save(Images.encode(bitmap)) }.getOrNull()
    }

    /** Importa un PDF scelto dall'utente: viene salvato cifrato. Restituisce file e nome. */
    suspend fun importPdf(uri: Uri): Result<Pair<String, String>> = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: error("File non leggibile")
            if (bytes.size < 5 || String(bytes, 0, 5) != "%PDF-") throw InvalidPdfException()
            if (bytes.size > 25 * 1024 * 1024) throw PdfTooLargeException()
            val label = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
                ?.removeSuffix(".pdf")?.removeSuffix(".PDF")
                ?: context.getString(R.string.pdf_document)
            files.save(bytes) to label
        }
    }

    /** Decifra un PDF in una cartella temporanea per mostrarlo. */
    suspend fun decryptPdfForViewing(name: String): File? = withContext(Dispatchers.IO) {
        val bytes = files.load(name) ?: return@withContext null
        val dir = File(context.cacheDir, "visualizza").apply {
            deleteRecursively()
            mkdirs()
        }
        File(dir, UUID.randomUUID().toString() + ".pdf").apply { writeBytes(bytes) }
    }

    fun clearViewerCache() {
        viewModelScope.launch(Dispatchers.IO) { File(context.cacheDir, "visualizza").deleteRecursively() }
    }

    /** Cerca il codice fiscale nel codice a barre di una foto (tessera sanitaria). */
    suspend fun readFiscalCode(bitmap: Bitmap): String? = withContext(Dispatchers.Default) {
        runCatching { Barcode.readFiscalCode(bitmap) }.getOrNull()
    }

    suspend fun readFiscalCode(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching { Barcode.readFiscalCode(Images.decode(context, uri, 2000)) }.getOrNull()
    }

    suspend fun readFiscalCodeFromPhoto(name: String): String? = withContext(Dispatchers.IO) {
        files.load(name)?.let { Images.toBitmap(it) }?.let { runCatching { Barcode.readFiscalCode(it) }.getOrNull() }
    }

    private val mrzReader by lazy { MrzReader(MrzNet(context.assets.open("mrz.bin"))) }

    /** Legge le righe "<<<" di un documento: prima nella foto ritagliata, poi in quella intera. */
    suspend fun readMrz(photo: String, original: String?): MrzData? = withContext(Dispatchers.Default) {
        listOfNotNull(photo, original).firstNotNullOfOrNull { name ->
            runCatching {
                files.load(name)?.let { Images.toBitmap(it) }?.let { mrzReader.read(Barcode.luma(it)) }
            }.getOrNull()
        }
    }

    /** Aggiunge alla scheda nascita e sesso letti da un documento, solo dove mancano. */
    fun completePerson(personId: Long, birthDate: Long?, sex: String?) {
        viewModelScope.launch {
            db.persons().get(personId)?.let {
                db.persons().update(it.copy(birthDate = it.birthDate ?: birthDate, sex = it.sex ?: sex))
            }
        }
    }

    // ---------- Condivisione ----------

    /** Decifra e prepara le immagini dei documenti scelti (foto, pagine in più, PDF allegati). */
    suspend fun loadShareContent(documents: List<Document>): Result<List<ShareEntry>> = withContext(Dispatchers.IO) {
        runCatching {
            val allAttachments = db.attachments().getAll()
            documents.map { doc ->
                val images = mutableListOf<ShareImage>()
                doc.frontPhoto?.let { files.load(it) }?.let { Images.decodeSampled(it, 1600) }
                    ?.let { images += ShareImage(context.getString(R.string.label_front), it) }
                doc.backPhoto?.let { files.load(it) }?.let { Images.decodeSampled(it, 1600) }
                    ?.let { images += ShareImage(context.getString(R.string.label_back), it) }
                allAttachments.filter { it.documentId == doc.id }.forEach { a ->
                    val data = files.load(a.file) ?: return@forEach
                    if (a.type == ATTACHMENT_PDF) {
                        val temp = File.createTempFile("allegato", ".pdf", context.cacheDir)
                        try {
                            temp.writeBytes(data)
                            PdfPages.render(temp).forEachIndexed { i, page ->
                                images += ShareImage(
                                    context.getString(
                                        R.string.label_attachment_page,
                                        a.label.ifBlank { context.getString(R.string.label_attachment) },
                                        i + 1,
                                    ),
                                    page,
                                )
                            }
                        } finally {
                            temp.delete()
                        }
                    } else {
                        Images.decodeSampled(data, 1600)?.let {
                            images += ShareImage(a.label.ifBlank { context.getString(R.string.label_page) }, it)
                        }
                    }
                }
                ShareEntry(
                    title = doc.title(context),
                    personName = personName(doc.personId),
                    images = images,
                    details = buildList {
                        if (doc.number.isNotBlank()) add(context.getString(R.string.detail_number, doc.number))
                        if (doc.issuedBy.isNotBlank()) add(context.getString(R.string.detail_issued_by, doc.issuedBy))
                        if (doc.issueDate != null) add(context.getString(R.string.detail_issue, Dates.formatNumeric(doc.issueDate)))
                        if (doc.expiryDate != null) add(context.getString(R.string.detail_expiry, Dates.formatNumeric(doc.expiryDate)))
                        doc.extras.forEach { e ->
                            val label = e.type.takeIf { it.startsWith("@") }
                                ?.let { NationalNames.presetLabelRes(it) }?.let { context.getString(it) } ?: e.label
                            add("$label: ${e.value}")
                        }
                    },
                )
            }
        }
    }

    /**
     * Crea i file da condividere: applica le zone oscurate ([redactions], una lista per
     * ogni immagine, nell'ordine) e la filigrana, poi produce un PDF unico o le immagini.
     */
    suspend fun buildShare(
        entries: List<ShareEntry>,
        asPdf: Boolean,
        watermark: String?,
        redactions: List<List<RectF>>,
    ): Result<Pair<List<File>, String>> = withContext(Dispatchers.Default) {
        runCatching {
            var index = 0
            val processed = entries.map { entry ->
                ShareEntry(
                    title = entry.title,
                    personName = entry.personName,
                    details = entry.details,
                    images = entry.images.map { image ->
                        var bmp = ImageEffects.redact(image.bitmap, redactions.getOrNull(index++).orEmpty())
                        if (!watermark.isNullOrBlank()) bmp = ImageEffects.watermark(bmp, watermark)
                        ShareImage(image.label, bmp)
                    },
                )
            }
            withContext(Dispatchers.IO) {
                if (asPdf) {
                    val people = processed.map { it.personName }.distinct()
                    val name = when {
                        processed.size == 1 -> "${processed[0].title} ${processed[0].personName}"
                        people.size == 1 -> context.getString(R.string.file_documents_of, people[0])
                        else -> context.getString(R.string.file_documents)
                    }
                    listOf(Sharing.buildPdf(context, processed, name)) to "application/pdf"
                } else {
                    val images = processed.flatMap { e -> e.images.map { "${e.title} ${e.personName} ${it.label}" to it.bitmap } }
                    require(images.isNotEmpty()) { "Nessuna immagine" }
                    Sharing.writeImages(context, images) to "image/jpeg"
                }
            }
        }
    }

    // ---------- Calendario ----------

    fun addToCalendar(document: Document, calendarId: Long, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ids = withContext(Dispatchers.IO) {
                runCatching { CalendarSync.sync(context, calendarId, document, personName(document.personId)) }.getOrNull()
            }
            if (ids != null) db.documents().setCalendarEvents(document.id, ids.ifBlank { null })
            onDone(!ids.isNullOrBlank())
        }
    }

    fun removeFromCalendar(document: Document) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { runCatching { CalendarSync.remove(context, document.calendarEvents) } }
            db.documents().setCalendarEvents(document.id, null)
        }
    }

    /** Aggiunge (o aggiorna) nel calendario tutti i documenti attivi con una scadenza. */
    fun addAllToCalendar(calendarId: Long, onDone: (Int) -> Unit) {
        viewModelScope.launch {
            var count = 0
            db.documents().getAll().filter { it.expiryDate != null && it.archivedAt == null }.forEach { doc ->
                val ids = withContext(Dispatchers.IO) {
                    runCatching { CalendarSync.sync(context, calendarId, doc, personName(doc.personId)) }.getOrNull()
                }
                if (ids != null) {
                    db.documents().setCalendarEvents(doc.id, ids.ifBlank { null })
                    if (ids.isNotBlank()) count++
                }
            }
            onDone(count)
        }
    }

    /** Sposta nel nuovo calendario le scadenze che erano già state aggiunte. Restituisce quante. */
    fun moveCalendarEvents(calendarId: Long, onDone: (Int) -> Unit) {
        viewModelScope.launch {
            var moved = 0
            db.documents().getAll().filter { !it.calendarEvents.isNullOrBlank() && it.archivedAt == null }.forEach { doc ->
                val ids = withContext(Dispatchers.IO) {
                    runCatching { CalendarSync.sync(context, calendarId, doc, personName(doc.personId)) }.getOrNull()
                }
                if (ids != null) {
                    db.documents().setCalendarEvents(doc.id, ids.ifBlank { null })
                    if (ids.isNotBlank()) moved++
                }
            }
            onDone(moved)
        }
    }

    /** Aggiorna gli eventi del documento se era (o deve andare) nel calendario. */
    private suspend fun resyncCalendar(document: Document) {
        val calendarId = CalendarSync.savedCalendarId(context) ?: return
        if (!CalendarSync.hasPermission(context)) return
        val ids = withContext(Dispatchers.IO) {
            runCatching { CalendarSync.sync(context, calendarId, document, personName(document.personId)) }.getOrNull()
        } ?: return
        db.documents().setCalendarEvents(document.id, ids.ifBlank { null })
    }

    // ---------- Backup ----------

    // Uscire dalle impostazioni non interrompe un backup o un ripristino a metà.
    suspend fun exportBackup(uri: Uri, password: CharArray): Result<Int> = withContext(Dispatchers.IO + NonCancellable) {
        runCatching { backup.export(uri, password) }.also { password.fill('\u0000') }
    }

    suspend fun importBackup(uri: Uri, password: CharArray): Result<Int> = withContext(Dispatchers.IO + NonCancellable) {
        runCatching { backup.import(uri, password) }.also { password.fill('\u0000') }
    }
}
