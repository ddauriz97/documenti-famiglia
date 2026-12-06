package io.github.ddauriz97.documenti.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.ddauriz97.documenti.backup.BackupManager
import io.github.ddauriz97.documenti.calendar.CalendarSync
import io.github.ddauriz97.documenti.data.AppDatabase
import io.github.ddauriz97.documenti.data.Document
import io.github.ddauriz97.documenti.data.Person
import io.github.ddauriz97.documenti.data.PhotoStore
import io.github.ddauriz97.documenti.data.title
import io.github.ddauriz97.documenti.share.ShareEntry
import io.github.ddauriz97.documenti.share.Sharing
import io.github.ddauriz97.documenti.util.Dates
import io.github.ddauriz97.documenti.util.Images
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

sealed interface Screen {
    data object Home : Screen
    data class PersonDetail(val personId: Long) : Screen
    data class PersonEdit(val personId: Long?) : Screen
    data class DocumentDetail(val documentId: Long) : Screen
    data class DocumentEdit(val documentId: Long?, val personId: Long) : Screen
    data object Settings : Screen
    data class PhotoViewer(val photo: String) : Screen
}

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val db = AppDatabase.get(app)
    private val photoStore = PhotoStore(app)
    private val backup = BackupManager(app, db, photoStore)
    private val context get() = getApplication<Application>()

    /** Pila di navigazione: sopravvive alla rotazione dello schermo. */
    val backStack = mutableStateListOf<Screen>(Screen.Home)

    val persons: StateFlow<List<Person>?> =
        db.persons().observeAll().stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val documents: StateFlow<List<Document>?> =
        db.documents().observeAll().stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun navigate(screen: Screen) {
        backStack.add(screen)
    }

    fun back() {
        if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
    }

    fun replaceTop(screen: Screen) {
        backStack[backStack.lastIndex] = screen
    }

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

    fun deletePerson(person: Person) {
        viewModelScope.launch {
            val docs = db.documents().forPerson(person.id)
            db.persons().delete(person)
            withContext(Dispatchers.IO) {
                docs.forEach {
                    photoStore.delete(it.frontPhoto)
                    photoStore.delete(it.backPhoto)
                    runCatching { CalendarSync.remove(context, it.calendarEvents) }
                }
            }
        }
    }

    fun saveDocument(document: Document, removedPhotos: List<String>, onSaved: (Long) -> Unit) {
        viewModelScope.launch {
            val id = if (document.id == 0L) {
                db.documents().insert(document)
            } else {
                db.documents().update(document)
                document.id
            }
            withContext(Dispatchers.IO) { removedPhotos.forEach { photoStore.delete(it) } }
            if (!document.calendarEvents.isNullOrBlank()) resyncCalendar(document.copy(id = id))
            onSaved(id)
        }
    }

    fun deleteDocument(document: Document) {
        viewModelScope.launch {
            db.documents().delete(document)
            withContext(Dispatchers.IO) {
                photoStore.delete(document.frontPhoto)
                photoStore.delete(document.backPhoto)
                runCatching { CalendarSync.remove(context, document.calendarEvents) }
            }
        }
    }

    fun discardPhotos(names: List<String>) {
        if (names.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) { names.forEach { photoStore.delete(it) } }
    }

    /** Legge una foto appena scattata o scelta, pronta per il ritaglio. */
    suspend fun decodeForCrop(uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        runCatching { Images.decode(context, uri) }.getOrNull()
    }

    /** Decifra una foto già salvata, per ritagliarla di nuovo. */
    suspend fun loadBitmap(name: String): Bitmap? = withContext(Dispatchers.IO) {
        photoStore.load(name)?.let { Images.toBitmap(it) }
    }

    suspend fun savePhoto(bitmap: Bitmap): String? = withContext(Dispatchers.IO) {
        runCatching { photoStore.save(Images.encode(bitmap)) }.getOrNull()
    }

    suspend fun loadPhoto(name: String): ImageBitmap? = withContext(Dispatchers.IO) {
        photoStore.load(name)?.let { Images.toImageBitmap(it) }
    }

    suspend fun exportBackup(uri: Uri, password: CharArray): Result<Int> = withContext(Dispatchers.IO) {
        runCatching { backup.export(uri, password) }.also { password.fill('\u0000') }
    }

    suspend fun importBackup(uri: Uri, password: CharArray): Result<Int> = withContext(Dispatchers.IO) {
        runCatching { backup.import(uri, password) }.also { password.fill('\u0000') }
    }

    private fun personName(personId: Long): String =
        persons.value?.firstOrNull { it.id == personId }?.name.orEmpty()

    // ---------- Condivisione ----------

    /** Prepara i file da condividere: un PDF unico oppure le foto separate. */
    suspend fun prepareShare(documents: List<Document>, asPdf: Boolean): Result<Pair<List<File>, String>> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (asPdf) {
                    val entries = documents.map { doc ->
                        ShareEntry(
                            title = doc.title(),
                            personName = personName(doc.personId),
                            front = doc.frontPhoto?.let { photoStore.load(it) }?.let { Images.decodeSampled(it, 1600) },
                            back = doc.backPhoto?.let { photoStore.load(it) }?.let { Images.decodeSampled(it, 1600) },
                            details = buildList {
                                if (doc.number.isNotBlank()) add("Numero: ${doc.number}")
                                if (doc.issuedBy.isNotBlank()) add("Rilasciato da: ${doc.issuedBy}")
                                if (doc.issueDate != null) add("Rilascio: ${Dates.formatNumeric(doc.issueDate)}")
                                if (doc.expiryDate != null) add("Scadenza: ${Dates.formatNumeric(doc.expiryDate)}")
                            },
                        )
                    }
                    val people = documents.map { it.personId }.distinct()
                    val name = when {
                        documents.size == 1 -> "${documents[0].title()} ${personName(documents[0].personId)}"
                        people.size == 1 -> "Documenti ${personName(people[0])}"
                        else -> "Documenti"
                    }
                    listOf(Sharing.buildPdf(context, entries, name)) to "application/pdf"
                } else {
                    val images = documents.flatMap { doc ->
                        val base = "${doc.title()} ${personName(doc.personId)}"
                        listOfNotNull(
                            doc.frontPhoto?.let { photoStore.load(it) }?.let { "$base fronte" to it },
                            doc.backPhoto?.let { photoStore.load(it) }?.let { "$base retro" to it },
                        )
                    }
                    require(images.isNotEmpty()) { "Nessuna foto" }
                    Sharing.writeImages(context, images) to "image/jpeg"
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

    /** Aggiunge (o aggiorna) nel calendario tutti i documenti con una scadenza futura. */
    fun addAllToCalendar(calendarId: Long, onDone: (Int) -> Unit) {
        viewModelScope.launch {
            var count = 0
            db.documents().getAll().filter { it.expiryDate != null }.forEach { doc ->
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

    /** Dopo una modifica, aggiorna gli eventi del documento se era già nel calendario. */
    private suspend fun resyncCalendar(document: Document) {
        val calendarId = CalendarSync.savedCalendarId(context) ?: return
        if (!CalendarSync.hasPermission(context)) return
        val ids = withContext(Dispatchers.IO) {
            runCatching { CalendarSync.sync(context, calendarId, document, personName(document.personId)) }.getOrNull()
        } ?: return
        db.documents().setCalendarEvents(document.id, ids.ifBlank { null })
    }
}
