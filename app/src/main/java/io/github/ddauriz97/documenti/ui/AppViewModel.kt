package io.github.ddauriz97.documenti.ui

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.ddauriz97.documenti.backup.BackupManager
import io.github.ddauriz97.documenti.data.AppDatabase
import io.github.ddauriz97.documenti.data.Document
import io.github.ddauriz97.documenti.data.Person
import io.github.ddauriz97.documenti.data.PhotoStore
import io.github.ddauriz97.documenti.util.Images
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
            db.documents().forPerson(person.id).forEach {
                photoStore.delete(it.frontPhoto)
                photoStore.delete(it.backPhoto)
            }
            db.persons().delete(person)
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
            onSaved(id)
        }
    }

    fun deleteDocument(document: Document) {
        viewModelScope.launch {
            db.documents().delete(document)
            withContext(Dispatchers.IO) {
                photoStore.delete(document.frontPhoto)
                photoStore.delete(document.backPhoto)
            }
        }
    }

    fun discardPhotos(names: List<String>) {
        if (names.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) { names.forEach { photoStore.delete(it) } }
    }

    suspend fun importPhoto(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching { photoStore.save(Images.compress(getApplication(), uri)) }.getOrNull()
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
}
