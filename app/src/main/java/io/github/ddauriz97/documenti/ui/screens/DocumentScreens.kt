package io.github.ddauriz97.documenti.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.widget.Toast
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Crop
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.ddauriz97.documenti.data.DocType
import io.github.ddauriz97.documenti.data.Document
import io.github.ddauriz97.documenti.data.docType
import io.github.ddauriz97.documenti.data.title
import io.github.ddauriz97.documenti.security.AppLock
import io.github.ddauriz97.documenti.ui.AppViewModel
import io.github.ddauriz97.documenti.ui.Screen
import io.github.ddauriz97.documenti.util.Dates
import kotlinx.coroutines.launch
import java.io.File

// ---------- Dettaglio ----------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentDetailScreen(vm: AppViewModel, documentId: Long) {
    val documents by vm.documents.collectAsStateWithLifecycle()
    val persons by vm.persons.collectAsStateWithLifecycle()
    val doc = documents?.firstOrNull { it.id == documentId } ?: return
    val person = persons?.firstOrNull { it.id == doc.personId }
    var confirmDelete by remember { mutableStateOf(false) }
    var showShare by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val requestCalendar = rememberCalendarRequest { calendarId ->
        vm.addToCalendar(doc, calendarId) { ok ->
            Toast.makeText(
                context,
                if (ok) "Scadenza aggiunta al calendario" else "Nessun evento futuro da aggiungere",
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(doc.title())
                        if (person != null) {
                            Text(person.name, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = vm::back) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Indietro")
                    }
                },
                actions = {
                    IconButton(onClick = { showShare = true }) {
                        Icon(Icons.Outlined.Share, contentDescription = "Condividi")
                    }
                    IconButton(onClick = { vm.navigate(Screen.DocumentEdit(doc.id, doc.personId)) }) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Modifica")
                    }
                    IconButton(onClick = { confirmDelete = true }) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Elimina")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (doc.frontPhoto != null || doc.backPhoto != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    listOf(doc.frontPhoto to "Fronte", doc.backPhoto to "Retro").forEach { (photo, label) ->
                        Column(Modifier.weight(1f)) {
                            PhotoBox(vm, photo, label, onClick = { photo?.let { vm.navigate(Screen.PhotoViewer(it)) } })
                            Text(
                                label,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 4.dp, start = 2.dp),
                            )
                        }
                    }
                }
            }

            if (doc.expiryDate != null) ExpiryBadge(doc)

            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                Column(Modifier.padding(vertical = 4.dp)) {
                    InfoRow("Numero", doc.number, monospace = true)
                    if (doc.docType == DocType.TESSERA_SANITARIA && person != null) {
                        InfoRow("Codice fiscale", person.fiscalCode, monospace = true)
                    }
                    InfoRow("Rilasciato da", doc.issuedBy)
                    InfoRow("Data di rilascio", Dates.format(doc.issueDate), copyValue = Dates.formatNumeric(doc.issueDate))
                    InfoRow("Scadenza", Dates.format(doc.expiryDate), copyValue = Dates.formatNumeric(doc.expiryDate))
                    if (doc.number.isBlank() && doc.issuedBy.isBlank() && doc.issueDate == null && doc.expiryDate == null) {
                        Text(
                            "Nessun dato inserito. Tocca la matita per completarlo.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            }

            if (doc.notes.isNotBlank()) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    InfoRow("Note", doc.notes, copyValue = null)
                }
            }

            if (doc.expiryDate != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Outlined.NotificationsActive,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        reminderLabel(doc.reminderDays),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
                if (doc.calendarEvents.isNullOrBlank()) {
                    OutlinedButton(onClick = requestCalendar, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Outlined.Event, contentDescription = null)
                        Text("Aggiungi al calendario", modifier = Modifier.padding(start = 8.dp))
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Outlined.EventAvailable,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            "Nel calendario, si aggiorna da solo",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier
                                .padding(start = 8.dp)
                                .weight(1f),
                        )
                        TextButton(onClick = { vm.removeFromCalendar(doc) }) { Text("Rimuovi") }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showShare) {
        ShareDialog(
            vm = vm,
            documents = listOf(doc),
            names = mapOf(doc.personId to person?.name.orEmpty()),
            preselected = setOf(doc.id),
            onDismiss = { showShare = false },
        )
    }

    if (confirmDelete) {
        ConfirmDialog(
            title = "Eliminare il documento?",
            text = "Verranno eliminati i dati e le foto di \"${doc.title()}\".",
            confirmLabel = "Elimina",
            onConfirm = {
                vm.back()
                vm.deleteDocument(doc)
            },
            onDismiss = { confirmDelete = false },
        )
    }
}

private val ReminderOptions = listOf(0, 30, 60, 90, 180)

private fun reminderLabel(days: Int): String = when (days) {
    0 -> "Nessun promemoria"
    30 -> "Promemoria 1 mese prima"
    60 -> "Promemoria 2 mesi prima"
    90 -> "Promemoria 3 mesi prima"
    180 -> "Promemoria 6 mesi prima"
    else -> "Promemoria $days giorni prima"
}

// ---------- Modifica ----------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentEditScreen(vm: AppViewModel, documentId: Long?, personId: Long) {
    val documents by vm.documents.collectAsStateWithLifecycle()
    val all = documents ?: return
    val existing: Document? = documentId?.let { id -> all.firstOrNull { it.id == id } ?: return }

    var type by rememberSaveable { mutableStateOf(existing?.docType ?: DocType.CARTA_IDENTITA) }
    var customTitle by rememberSaveable { mutableStateOf(existing?.customTitle ?: "") }
    var number by rememberSaveable { mutableStateOf(existing?.number ?: "") }
    var issuedBy by rememberSaveable { mutableStateOf(existing?.issuedBy ?: "") }
    var issueDate by rememberSaveable { mutableStateOf(existing?.issueDate) }
    var expiryDate by rememberSaveable { mutableStateOf(existing?.expiryDate) }
    var reminderDays by rememberSaveable { mutableIntStateOf(existing?.reminderDays ?: type.defaultReminder) }
    var reminderTouched by rememberSaveable { mutableStateOf(existing != null) }
    var notes by rememberSaveable { mutableStateOf(existing?.notes ?: "") }
    var front by rememberSaveable { mutableStateOf(existing?.frontPhoto) }
    var back by rememberSaveable { mutableStateOf(existing?.backPhoto) }
    var target by rememberSaveable { mutableIntStateOf(0) }
    val addedPhotos = remember { mutableStateListOf<String>() }
    var cropSource by remember { mutableStateOf<Bitmap?>(null) }
    var busy by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cameraUri = remember { cameraTempUri(context) }

    fun setPhoto(name: String) {
        addedPhotos += name
        if (target == 0) front = name else back = name
    }

    fun importFrom(uri: Uri, isCamera: Boolean) {
        busy = true
        scope.launch {
            val bitmap = vm.decodeForCrop(uri)
            if (isCamera) cameraTempFile(context).delete()
            busy = false
            if (bitmap != null) {
                cropSource = bitmap
            } else {
                Toast.makeText(context, "Non riesco a leggere questa immagine", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun recrop(slot: Int) {
        val name = (if (slot == 0) front else back) ?: return
        target = slot
        busy = true
        scope.launch {
            cropSource = vm.loadBitmap(name)
            busy = false
        }
    }

    val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) importFrom(cameraUri, isCamera = true)
    }
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) importFrom(uri, isCamera = false)
    }

    fun openCamera(slot: Int) {
        target = slot
        AppLock.externalActivity = true
        takePicture.launch(cameraUri)
    }

    fun openGallery(slot: Int) {
        target = slot
        AppLock.externalActivity = true
        pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    fun cancel() {
        vm.discardPhotos(addedPhotos.toList())
        vm.back()
    }

    fun save() {
        if (saving) return
        saving = true
        val keep = setOfNotNull(front, back)
        val removed = (listOfNotNull(existing?.frontPhoto, existing?.backPhoto) + addedPhotos).filter { it !in keep }
        val dateChanged = existing?.expiryDate != expiryDate || existing?.reminderDays != reminderDays
        val base = existing ?: Document(personId = personId, type = type.name)
        val doc = base.copy(
            type = type.name,
            customTitle = if (type == DocType.ALTRO) customTitle.trim() else "",
            number = number.trim(),
            issuedBy = issuedBy.trim(),
            issueDate = issueDate,
            expiryDate = expiryDate,
            reminderDays = reminderDays,
            notes = notes.trim(),
            frontPhoto = front,
            backPhoto = back,
            lastNotifiedDay = if (dateChanged) null else existing?.lastNotifiedDay,
        )
        vm.saveDocument(doc, removed) { id ->
            if (existing == null) vm.replaceTop(Screen.DocumentDetail(id)) else vm.back()
        }
    }

    BackHandler { cancel() }

    cropSource?.let { source ->
        CropScreen(
            source = source,
            onCancel = { cropSource = null },
            onConfirm = { result ->
                cropSource = null
                busy = true
                scope.launch {
                    vm.savePhoto(result)?.let { setPhoto(it) }
                    busy = false
                }
            },
        )
        return
    }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = { Text(if (existing == null) "Nuovo documento" else "Modifica documento") },
                    navigationIcon = {
                        IconButton(onClick = ::cancel) { Icon(Icons.Outlined.Close, contentDescription = "Annulla") }
                    },
                    actions = {
                        TextButton(
                            onClick = ::save,
                            enabled = !busy && !saving && (type != DocType.ALTRO || customTitle.isNotBlank()),
                        ) { Text("Salva") }
                    },
                )
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            }
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TypeDropdown(type) { newType ->
                type = newType
                if (!reminderTouched) reminderDays = newType.defaultReminder
            }
            if (type == DocType.ALTRO) {
                OutlinedTextField(
                    value = customTitle,
                    onValueChange = { customTitle = it },
                    label = { Text("Nome del documento") },
                    placeholder = { Text("Es. tessera del club, libretto vaccinale") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            OutlinedTextField(
                value = number,
                onValueChange = { number = it },
                label = { Text("Numero del documento") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = issuedBy,
                onValueChange = { issuedBy = it },
                label = { Text("Rilasciato da") },
                placeholder = { Text("Es. Comune di Roma, Questura, MIT") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DateField("Rilascio", issueDate, { issueDate = it }, Modifier.weight(1f))
                DateField("Scadenza", expiryDate, { expiryDate = it }, Modifier.weight(1f))
            }
            if (expiryDate != null) {
                ReminderDropdown(reminderDays) {
                    reminderDays = it
                    reminderTouched = true
                }
            }

            SectionTitle("Foto")
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PhotoSlot(
                    vm = vm,
                    label = "Fronte",
                    name = front,
                    onCamera = { openCamera(0) },
                    onGallery = { openGallery(0) },
                    onCrop = { recrop(0) },
                    onRemove = { front = null },
                    modifier = Modifier.weight(1f),
                )
                PhotoSlot(
                    vm = vm,
                    label = "Retro",
                    name = back,
                    onCamera = { openCamera(1) },
                    onGallery = { openGallery(1) },
                    onCrop = { recrop(1) },
                    onRemove = { back = null },
                    modifier = Modifier.weight(1f),
                )
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Note") },
                minLines = 3,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TypeDropdown(selected: DocType, onSelect: (DocType) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = selected.label,
            onValueChange = {},
            readOnly = true,
            label = { Text("Tipo di documento") },
            leadingIcon = { Icon(docIcon(selected), contentDescription = null) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth(),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DocType.entries.forEach { type ->
                DropdownMenuItem(
                    text = { Text(type.label) },
                    leadingIcon = { Icon(docIcon(type), contentDescription = null) },
                    onClick = {
                        onSelect(type)
                        expanded = false
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderDropdown(selected: Int, onSelect: (Int) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val options = if (selected in ReminderOptions) ReminderOptions else (ReminderOptions + selected).sorted()
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = reminderLabel(selected),
            onValueChange = {},
            readOnly = true,
            label = { Text("Avvisami") },
            leadingIcon = { Icon(Icons.Outlined.NotificationsActive, contentDescription = null) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth(),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { days ->
                DropdownMenuItem(
                    text = { Text(reminderLabel(days)) },
                    onClick = {
                        onSelect(days)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
private fun PhotoSlot(
    vm: AppViewModel,
    label: String,
    name: String?,
    onCamera: () -> Unit,
    onGallery: () -> Unit,
    onCrop: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(start = 2.dp, bottom = 6.dp))
        PhotoBox(vm, name, label) {
            FilledTonalIconButton(
                onClick = onRemove,
                modifier = Modifier
                    .padding(4.dp)
                    .size(32.dp)
                    .align(Alignment.TopEnd),
            ) {
                Icon(Icons.Outlined.Close, contentDescription = "Rimuovi foto $label", modifier = Modifier.size(18.dp))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            IconButton(onClick = onCamera) { Icon(Icons.Outlined.CameraAlt, contentDescription = "Scatta foto $label") }
            IconButton(onClick = onGallery) { Icon(Icons.Outlined.PhotoLibrary, contentDescription = "Scegli foto $label") }
            if (name != null) {
                IconButton(onClick = onCrop) { Icon(Icons.Outlined.Crop, contentDescription = "Ritaglia foto $label") }
            }
        }
    }
}

private fun cameraTempFile(context: Context): File =
    File(File(context.cacheDir, "camera").apply { mkdirs() }, "scatto.jpg")

private fun cameraTempUri(context: Context): Uri =
    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", cameraTempFile(context))
