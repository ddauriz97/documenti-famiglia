package io.github.ddauriz97.documenti.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Crop
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.ddauriz97.documenti.data.ATTACHMENT_PDF
import io.github.ddauriz97.documenti.data.ATTACHMENT_PHOTO
import io.github.ddauriz97.documenti.data.Attachment
import io.github.ddauriz97.documenti.data.DocType
import io.github.ddauriz97.documenti.data.Document
import io.github.ddauriz97.documenti.data.docType
import io.github.ddauriz97.documenti.data.isArchived
import io.github.ddauriz97.documenti.data.isVehicle
import io.github.ddauriz97.documenti.data.title
import io.github.ddauriz97.documenti.security.AppLock
import io.github.ddauriz97.documenti.ui.AppViewModel
import io.github.ddauriz97.documenti.ui.AttachmentDraft
import io.github.ddauriz97.documenti.ui.Screen
import io.github.ddauriz97.documenti.util.Dates
import kotlinx.coroutines.launch

// ---------- Dettaglio ----------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentDetailScreen(vm: AppViewModel, documentId: Long) {
    val documents by vm.documents.collectAsStateWithLifecycle()
    val persons by vm.persons.collectAsStateWithLifecycle()
    val attachments by vm.attachments.collectAsStateWithLifecycle()
    val doc = documents?.firstOrNull { it.id == documentId } ?: return
    val person = persons?.firstOrNull { it.id == doc.personId }
    val attached = attachments.orEmpty().filter { it.documentId == doc.id }
    val type = doc.docType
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
                        Text(doc.title(), maxLines = 1, overflow = TextOverflow.Ellipsis)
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
            if (doc.isArchived) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Inventory2, contentDescription = null)
                        Spacer(Modifier.width(12.dp))
                        Text(
                            "Documento in archivio: è stato sostituito da quello rinnovato il " +
                                "${Dates.format(doc.archivedAt?.let { it / 86_400_000L })}. Non riceve più promemoria.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }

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

            if (doc.expiryDate != null && !doc.isArchived) ExpiryBadge(doc)

            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                Column(Modifier.padding(vertical = 4.dp)) {
                    InfoRow(type.numberLabel, doc.number, monospace = true)
                    if (type == DocType.TESSERA_SANITARIA && person != null) {
                        InfoRow("Codice fiscale", person.fiscalCode, monospace = true)
                    }
                    InfoRow(type.issuerLabel, doc.issuedBy)
                    InfoRow(type.issueLabel, Dates.format(doc.issueDate), copyValue = Dates.formatNumeric(doc.issueDate))
                    InfoRow(type.expiryLabel, Dates.format(doc.expiryDate), copyValue = Dates.formatNumeric(doc.expiryDate))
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

            if (attached.isNotEmpty()) {
                SectionTitle("Altre pagine e allegati")
                AttachmentGrid(vm, attached.map { AttachmentDraft(it.id, it.type, it.file, it.label) }, onOpen = { a ->
                    if (a.type == ATTACHMENT_PDF) {
                        vm.navigate(Screen.PdfViewer(a.file, a.label.ifBlank { doc.title() }))
                    } else {
                        vm.navigate(Screen.PhotoViewer(a.file))
                    }
                })
            }

            if (doc.notes.isNotBlank()) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    InfoRow("Note", doc.notes, copyValue = null)
                }
            }

            if (doc.expiryDate != null && !doc.isArchived) {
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

            if (!doc.isArchived) {
                OutlinedButton(
                    onClick = { vm.navigate(Screen.DocumentEdit(null, doc.personId, renewOf = doc.id)) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Outlined.Autorenew, contentDescription = null)
                    Text("Ho rinnovato questo documento", modifier = Modifier.padding(start = 8.dp))
                }
                Text(
                    "Inserisci il nuovo documento: questo andrà in archivio, così non perdi i dati precedenti.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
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
            text = "Verranno eliminati i dati, le foto e gli allegati di \"${doc.title()}\".",
            confirmLabel = "Elimina",
            onConfirm = {
                vm.back()
                vm.deleteDocument(doc)
            },
            onDismiss = { confirmDelete = false },
        )
    }
}

/** Griglia di allegati: foto come miniature, PDF come riquadri con il nome. */
@Composable
private fun AttachmentGrid(
    vm: AppViewModel,
    items: List<AttachmentDraft>,
    onOpen: ((AttachmentDraft) -> Unit)? = null,
    onRemove: ((AttachmentDraft) -> Unit)? = null,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { a ->
                    Column(Modifier.weight(1f)) {
                        val overlay: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit = {
                            if (onRemove != null) {
                                FilledTonalIconButton(
                                    onClick = { onRemove(a) },
                                    modifier = Modifier
                                        .padding(4.dp)
                                        .size(32.dp)
                                        .align(Alignment.TopEnd),
                                ) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Rimuovi", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                        if (a.type == ATTACHMENT_PDF) {
                            PdfTile(a.label, onClick = onOpen?.let { { it(a) } }, overlay = overlay)
                        } else {
                            PhotoBox(vm, a.file, a.label, onClick = onOpen?.let { { it(a) } }, overlay = overlay)
                        }
                        Text(
                            a.label.ifBlank { if (a.type == ATTACHMENT_PDF) "PDF" else "Pagina" },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 4.dp, start = 2.dp),
                        )
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

private val ReminderOptions = listOf(0, 7, 15, 30, 60, 90, 180)

private fun reminderLabel(days: Int): String = when (days) {
    0 -> "Nessun promemoria"
    7 -> "Promemoria 1 settimana prima"
    15 -> "Promemoria 15 giorni prima"
    30 -> "Promemoria 1 mese prima"
    60 -> "Promemoria 2 mesi prima"
    90 -> "Promemoria 3 mesi prima"
    180 -> "Promemoria 6 mesi prima"
    else -> "Promemoria $days giorni prima"
}

// ---------- Modifica ----------

private const val SLOT_FRONT = 0
private const val SLOT_BACK = 1
private const val SLOT_EXTRA = 2

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentEditScreen(vm: AppViewModel, documentId: Long?, personId: Long, renewOf: Long?) {
    val documents by vm.documents.collectAsStateWithLifecycle()
    val persons by vm.persons.collectAsStateWithLifecycle()
    val allAttachments by vm.attachments.collectAsStateWithLifecycle()
    val all = documents ?: return
    val attachmentList = allAttachments ?: return
    val existing: Document? = documentId?.let { id -> all.firstOrNull { it.id == id } ?: return }
    val renewSource: Document? = renewOf?.let { id -> all.firstOrNull { it.id == id } }
    val person = persons?.firstOrNull { it.id == personId }
    val vehicle = person?.isVehicle == true
    val template = existing ?: renewSource
    val originalAttachments: List<Attachment> = remember(existing?.id) {
        existing?.let { e -> attachmentList.filter { it.documentId == e.id } }.orEmpty()
    }

    var type by rememberSaveable { mutableStateOf(template?.docType ?: DocType.default(vehicle)) }
    var customTitle by rememberSaveable { mutableStateOf(template?.customTitle.orEmpty()) }
    var number by rememberSaveable { mutableStateOf(existing?.number.orEmpty()) }
    var issuedBy by rememberSaveable { mutableStateOf(template?.issuedBy.orEmpty()) }
    var issueDate by rememberSaveable { mutableStateOf(existing?.issueDate) }
    var expiryDate by rememberSaveable { mutableStateOf(existing?.expiryDate) }
    var reminderDays by rememberSaveable { mutableIntStateOf(template?.reminderDays ?: type.defaultReminder) }
    var reminderTouched by rememberSaveable { mutableStateOf(template != null) }
    var notes by rememberSaveable { mutableStateOf(existing?.notes.orEmpty()) }
    var front by rememberSaveable { mutableStateOf(existing?.frontPhoto) }
    var back by rememberSaveable { mutableStateOf(existing?.backPhoto) }
    var target by rememberSaveable { mutableIntStateOf(SLOT_FRONT) }
    val drafts = remember {
        mutableStateListOf<AttachmentDraft>().apply {
            addAll(originalAttachments.map { AttachmentDraft(it.id, it.type, it.file, it.label) })
        }
    }
    val addedFiles = remember { mutableStateListOf<String>() }
    var cropSource by remember { mutableStateOf<Bitmap?>(null) }
    var busy by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var foundFiscalCode by remember { mutableStateOf<String?>(null) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cameraUri = remember { cameraTempUri(context) }

    fun checkBarcode(photo: String) {
        if (type != DocType.TESSERA_SANITARIA || person == null || person.isVehicle) return
        scope.launch {
            val code = vm.readFiscalCodeFromPhoto(photo)
            if (code != null && code != person.fiscalCode) foundFiscalCode = code
        }
    }

    fun setPhoto(name: String) {
        addedFiles += name
        when (target) {
            SLOT_FRONT -> front = name
            SLOT_BACK -> back = name
            else -> drafts += AttachmentDraft(0, ATTACHMENT_PHOTO, name, "Pagina ${drafts.count { it.type == ATTACHMENT_PHOTO } + 1}")
        }
        if (target != SLOT_EXTRA) checkBarcode(name)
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
        val name = (if (slot == SLOT_FRONT) front else back) ?: return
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
    val pickPdf = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true
        scope.launch {
            val result = vm.importPdf(uri)
            busy = false
            result.onSuccess { (file, label) ->
                addedFiles += file
                drafts += AttachmentDraft(0, ATTACHMENT_PDF, file, label)
            }.onFailure {
                Toast.makeText(context, it.message ?: "PDF non valido", Toast.LENGTH_SHORT).show()
            }
        }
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
        vm.discardFiles(addedFiles.toList())
        vm.back()
    }

    fun save() {
        if (saving) return
        saving = true
        val keep = setOfNotNull(front, back) + drafts.map { it.file }
        val candidates = listOfNotNull(existing?.frontPhoto, existing?.backPhoto) +
            originalAttachments.map { it.file } + addedFiles
        val removed = candidates.filter { it !in keep }.distinct()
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
        vm.saveDocument(doc, removed, drafts.toList(), renewOf) { id ->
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
                    title = {
                        Text(
                            when {
                                renewSource != null -> "Documento rinnovato"
                                existing == null -> "Nuovo documento"
                                else -> "Modifica documento"
                            },
                        )
                    },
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
            if (renewSource != null) {
                Text(
                    "Inserisci i dati del nuovo documento. Quando salvi, quello vecchio va in archivio.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TypeDropdown(type, vehicle) { newType ->
                type = newType
                if (!reminderTouched) reminderDays = newType.defaultReminder
            }
            if (type == DocType.ALTRO) {
                OutlinedTextField(
                    value = customTitle,
                    onValueChange = { customTitle = it },
                    label = { Text("Nome del documento") },
                    placeholder = { Text(if (vehicle) "Es. ZTL, Telepass" else "Es. libretto vaccinale, tessera del club") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            OutlinedTextField(
                value = number,
                onValueChange = { number = it },
                label = { Text(type.numberLabel) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = issuedBy,
                onValueChange = { issuedBy = it },
                label = { Text(type.issuerLabel) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DateField(type.issueLabel, issueDate, { issueDate = it }, Modifier.weight(1f))
                DateField(type.expiryLabel, expiryDate, { expiryDate = it }, Modifier.weight(1f))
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
                    onCamera = { openCamera(SLOT_FRONT) },
                    onGallery = { openGallery(SLOT_FRONT) },
                    onCrop = { recrop(SLOT_FRONT) },
                    onRemove = { front = null },
                    modifier = Modifier.weight(1f),
                )
                PhotoSlot(
                    vm = vm,
                    label = "Retro",
                    name = back,
                    onCamera = { openCamera(SLOT_BACK) },
                    onGallery = { openGallery(SLOT_BACK) },
                    onCrop = { recrop(SLOT_BACK) },
                    onRemove = { back = null },
                    modifier = Modifier.weight(1f),
                )
            }
            if (type == DocType.TESSERA_SANITARIA && person != null && (front != null || back != null)) {
                TextButton(onClick = {
                    busy = true
                    scope.launch {
                        val code = listOfNotNull(back, front).firstNotNullOfOrNull { vm.readFiscalCodeFromPhoto(it) }
                        busy = false
                        when {
                            code == null -> Toast.makeText(
                                context,
                                "Codice a barre non trovato. Rifai la foto del retro più da vicino, con buona luce.",
                                Toast.LENGTH_LONG,
                            ).show()
                            code == person.fiscalCode -> Toast.makeText(
                                context,
                                "Il codice fiscale nella scheda è già corretto",
                                Toast.LENGTH_SHORT,
                            ).show()
                            else -> foundFiscalCode = code
                        }
                    }
                }) {
                    Icon(Icons.Outlined.QrCodeScanner, contentDescription = null)
                    Text("Leggi il codice fiscale dal codice a barre", modifier = Modifier.padding(start = 8.dp))
                }
            }

            SectionTitle("Altre pagine e allegati")
            if (drafts.isNotEmpty()) {
                AttachmentGrid(vm, drafts.toList(), onRemove = { drafts.remove(it) })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { openCamera(SLOT_EXTRA) }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("Pagina", modifier = Modifier.padding(start = 6.dp))
                }
                OutlinedButton(onClick = { openGallery(SLOT_EXTRA) }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("Galleria", modifier = Modifier.padding(start = 6.dp))
                }
                OutlinedButton(
                    onClick = {
                        AppLock.externalActivity = true
                        pickPdf.launch(arrayOf("application/pdf"))
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("PDF", modifier = Modifier.padding(start = 6.dp))
                }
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

    foundFiscalCode?.let { code ->
        AlertDialog(
            onDismissRequest = { foundFiscalCode = null },
            title = { Text("Codice fiscale trovato") },
            text = {
                Text(
                    "Dal codice a barre ho letto $code. Vuoi salvarlo nella scheda di ${person?.name}?" +
                        if (!person?.fiscalCode.isNullOrBlank()) "\nOra c'è ${person?.fiscalCode}." else "",
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    person?.let { vm.setFiscalCode(it.id, code) }
                    foundFiscalCode = null
                }) { Text("Salva") }
            },
            dismissButton = { TextButton(onClick = { foundFiscalCode = null }) { Text("No") } },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TypeDropdown(selected: DocType, vehicle: Boolean, onSelect: (DocType) -> Unit) {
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
            DocType.entries.filter { it.availableFor(vehicle) || it == selected }.forEach { type ->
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
