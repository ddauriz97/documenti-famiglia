package app.familydocs.ui.screens

import app.familydocs.data.CropData
import androidx.compose.runtime.key
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Crop
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DocumentScanner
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.familydocs.R
import app.familydocs.data.ATTACHMENT_PDF
import app.familydocs.data.ATTACHMENT_PHOTO
import app.familydocs.data.Attachment
import app.familydocs.data.DocType
import app.familydocs.data.Document
import app.familydocs.data.Entry
import app.familydocs.data.EntryJson
import app.familydocs.data.Person
import app.familydocs.data.docType
import app.familydocs.data.extras
import app.familydocs.data.isArchived
import app.familydocs.data.isVehicle
import app.familydocs.ids.Countries
import app.familydocs.ids.NationalNames
import app.familydocs.mrz.Mrz
import app.familydocs.mrz.MrzData
import app.familydocs.mrz.MrzKind
import app.familydocs.security.AppLock
import app.familydocs.settings.AppSettings
import app.familydocs.ui.AppViewModel
import app.familydocs.ui.AttachmentDraft
import app.familydocs.ui.InvalidPdfException
import app.familydocs.ui.PdfTooLargeException
import app.familydocs.ui.Screen
import app.familydocs.util.Dates
import kotlinx.coroutines.launch

/** Etichetta di un campo aggiuntivo: tradotta se è uno dei campi suggeriti. */
@Composable
private fun extraLabel(entry: Entry): String =
    NationalNames.presetLabelRes(entry.type)?.let { stringResource(it) } ?: entry.label

// ---------- Dettaglio ----------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentDetailScreen(vm: AppViewModel, documentId: Long) {
    val documents by vm.documents.collectAsStateWithLifecycle()
    val persons by vm.persons.collectAsStateWithLifecycle()
    val attachments by vm.attachments.collectAsStateWithLifecycle()
    val home by AppSettings.country.collectAsStateWithLifecycle()
    val doc = documents?.firstOrNull { it.id == documentId } ?: return
    val person = persons?.firstOrNull { it.id == doc.personId }
    val attached = attachments.orEmpty().filter { it.documentId == doc.id }
    val type = doc.docType
    val title = docTitle(doc)
    val country = doc.country ?: home
    val nationalName = NationalNames.get(type, country)
    val photoList = listOfNotNull(doc.frontPhoto, doc.backPhoto) + attached.filter { it.type == ATTACHMENT_PHOTO }.map { it.file }
    var confirmDelete by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val addedMessage = stringResource(R.string.calendar_added)
    val nothingMessage = stringResource(R.string.calendar_nothing)
    val requestCalendar = rememberCalendarRequest { calendarId ->
        vm.addToCalendar(doc, calendarId) { ok ->
            Toast.makeText(context, if (ok) addedMessage else nothingMessage, Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (person != null) {
                            Text(person.name, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = vm::back) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    IconButton(onClick = { vm.navigate(Screen.Share(setOf(doc.id))) }) {
                        Icon(Icons.Outlined.Share, contentDescription = stringResource(R.string.share))
                    }
                    IconButton(onClick = { vm.navigate(Screen.DocumentEdit(doc.id, doc.personId)) }) {
                        Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.edit))
                    }
                    IconButton(onClick = { confirmDelete = true }) {
                        Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.delete))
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
                            stringResource(R.string.doc_archived_banner, Dates.formatMillis(doc.archivedAt)),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }

            if (doc.frontPhoto != null || doc.backPhoto != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    listOf(doc.frontPhoto to stringResource(R.string.front), doc.backPhoto to stringResource(R.string.back_side))
                        .forEach { (photo, label) ->
                            Column(Modifier.weight(1f)) {
                                PhotoBox(vm, photo, label, onClick = {
                                    photo?.let { vm.navigate(Screen.PhotoViewer(photoList, photoList.indexOf(it).coerceAtLeast(0))) }
                                })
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

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(Countries.flag(country), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(Countries.name(country), style = MaterialTheme.typography.bodyMedium)
                    if (nationalName != null && nationalName != title) {
                        Text(nationalName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (doc.expiryDate != null && !doc.isArchived) ExpiryBadge(doc)
            }

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            ) {
                Column(Modifier.padding(vertical = 4.dp)) {
                    InfoRow(stringResource(type.numberLabel), doc.number, monospace = true)
                    if (type == DocType.TESSERA_SANITARIA && person != null) {
                        InfoRow(stringResource(R.string.fiscal_code), person.fiscalCode, monospace = true)
                    }
                    InfoRow(stringResource(type.issuerLabel), doc.issuedBy)
                    InfoRow(stringResource(type.issueLabel), Dates.format(doc.issueDate), copyValue = Dates.formatNumeric(doc.issueDate))
                    InfoRow(stringResource(type.expiryLabel), Dates.format(doc.expiryDate), copyValue = Dates.formatNumeric(doc.expiryDate))
                    doc.extras.forEach { entry -> InfoRow(extraLabel(entry), entry.value) }
                    if (doc.number.isBlank() && doc.issuedBy.isBlank() && doc.issueDate == null && doc.expiryDate == null && doc.extras.isEmpty()) {
                        Text(
                            stringResource(R.string.no_data_entered),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            }

            if (attached.isNotEmpty()) {
                SectionTitle(stringResource(R.string.other_pages))
                AttachmentGrid(vm, attached.map { AttachmentDraft(it.id, it.type, it.file, it.label) }, onOpen = { a ->
                    if (a.type == ATTACHMENT_PDF) {
                        vm.navigate(Screen.PdfViewer(a.file, a.label.ifBlank { title }))
                    } else {
                        vm.navigate(Screen.PhotoViewer(photoList, photoList.indexOf(a.file).coerceAtLeast(0)))
                    }
                })
            }

            if (doc.notes.isNotBlank()) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                ) {
                    InfoRow(stringResource(R.string.notes), doc.notes, copyValue = null)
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
                        Text(stringResource(R.string.add_to_calendar), modifier = Modifier.padding(start = 8.dp))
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
                            stringResource(R.string.in_calendar),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier
                                .padding(start = 8.dp)
                                .weight(1f),
                        )
                        TextButton(onClick = { vm.removeFromCalendar(doc) }) { Text(stringResource(R.string.remove)) }
                    }
                }
            }

            if (!doc.isArchived) {
                OutlinedButton(
                    onClick = { vm.navigate(Screen.DocumentEdit(null, doc.personId, renewOf = doc.id)) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Outlined.Autorenew, contentDescription = null)
                    Text(stringResource(R.string.renewed_button), modifier = Modifier.padding(start = 8.dp))
                }
                Text(
                    stringResource(R.string.renewed_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }


    if (confirmDelete) {
        ConfirmDialog(
            title = stringResource(R.string.delete_doc_title),
            text = stringResource(R.string.delete_doc_text, title),
            confirmLabel = stringResource(R.string.delete),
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
    onCrop: ((AttachmentDraft) -> Unit)? = null,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { a ->
                    Column(Modifier.weight(1f)) {
                        val removeLabel = stringResource(R.string.remove)
                        val cropLabel = stringResource(R.string.crop_photo_x, a.label)
                        val overlay: @Composable BoxScope.() -> Unit = {
                            if (onCrop != null && a.type == ATTACHMENT_PHOTO) {
                                FilledTonalIconButton(
                                    onClick = { onCrop(a) },
                                    modifier = Modifier
                                        .padding(4.dp)
                                        .size(32.dp)
                                        .align(Alignment.TopStart),
                                ) {
                                    Icon(Icons.Outlined.Crop, contentDescription = cropLabel, modifier = Modifier.size(18.dp))
                                }
                            }
                            if (onRemove != null) {
                                FilledTonalIconButton(
                                    onClick = { onRemove(a) },
                                    modifier = Modifier
                                        .padding(4.dp)
                                        .size(32.dp)
                                        .align(Alignment.TopEnd),
                                ) {
                                    Icon(Icons.Outlined.Close, contentDescription = removeLabel, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                        val open: (() -> Unit)? = if (onOpen != null) {
                            { onOpen(a) }
                        } else {
                            null
                        }
                        if (a.type == ATTACHMENT_PDF) {
                            PdfTile(a.label, onClick = open, overlay = overlay)
                        } else {
                            PhotoBox(vm, a.file, a.label, onClick = open, overlay = overlay)
                        }
                        Text(
                            a.label.ifBlank { "PDF" },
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

// ---------- Modifica ----------

private const val SLOT_FRONT = 0
private const val SLOT_BACK = 1
private const val SLOT_EXTRA = 2

/** Un ritaglio da fare: da dove arriva la foto, dove andrà e da quale ritaglio partire. */
private class CropJob(
    val id: Int,
    val slot: Int,
    val source: Bitmap,
    /** Foto intera già salvata (ritaglio successivo) oppure null se è nuova. */
    val originalName: String?,
    val initial: CropData?,
    /** Pagina in più da ritagliare di nuovo. */
    val draft: AttachmentDraft? = null,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentEditScreen(vm: AppViewModel, documentId: Long?, personId: Long, renewOf: Long?) {
    val documents by vm.documents.collectAsStateWithLifecycle()
    val persons by vm.persons.collectAsStateWithLifecycle()
    val allAttachments by vm.attachments.collectAsStateWithLifecycle()
    val home by AppSettings.country.collectAsStateWithLifecycle()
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
    var country by rememberSaveable { mutableStateOf(template?.country ?: home) }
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
    var frontOriginal by rememberSaveable { mutableStateOf(existing?.frontOriginal) }
    var backOriginal by rememberSaveable { mutableStateOf(existing?.backOriginal) }
    var frontCrop by rememberSaveable { mutableStateOf(existing?.frontCrop) }
    var backCrop by rememberSaveable { mutableStateOf(existing?.backCrop) }
    var target by rememberSaveable { mutableIntStateOf(SLOT_FRONT) }
    val extras = remember { mutableStateListOf<Entry>().apply { addAll(existing?.extras.orEmpty()) } }
    val drafts = remember {
        mutableStateListOf<AttachmentDraft>().apply {
            addAll(originalAttachments.map { AttachmentDraft(it.id, it.type, it.file, it.label, it.original, it.crop) })
        }
    }
    val addedFiles = remember { mutableStateListOf<String>() }
    // Ritagli da fare, uno dopo l'altro (ad esempio fronte e retro scelti insieme dalla galleria).
    var cropJob by remember { mutableStateOf<CropJob?>(null) }
    val pending = remember { mutableStateListOf<Pair<Int, Uri>>() }
    var jobCounter by remember { mutableIntStateOf(0) }
    var batchTotal by remember { mutableIntStateOf(0) }
    var batchDone by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var foundFiscalCode by remember { mutableStateOf<String?>(null) }
    var foundMrz by remember { mutableStateOf<MrzData?>(null) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cameraUri = remember { cameraTempUri(context) }
    val unreadable = stringResource(R.string.image_unreadable)
    val pdfInvalid = stringResource(R.string.pdf_invalid)
    val pdfTooBig = stringResource(R.string.pdf_too_big)
    val cfNotFound = stringResource(R.string.cf_not_found)
    val cfAlreadyOk = stringResource(R.string.cf_already_ok)
    val mrzNotFound = stringResource(R.string.mrz_not_found)
    val mrzAlreadyOk = stringResource(R.string.mrz_already_ok)

    fun checkBarcode(photo: String) {
        if (type != DocType.TESSERA_SANITARIA || person == null || person.isVehicle) return
        scope.launch {
            val code = vm.readFiscalCodeFromPhoto(photo)
            if (code != null && code != person.fiscalCode) foundFiscalCode = code
        }
    }

    /** True se dalle righe lette c'è qualcosa da inserire nel documento o nella scheda. */
    fun brings(data: MrzData): Boolean =
        (data.number != null && data.number != number.trim()) ||
            (data.expiryDate != null && data.expiryDate != expiryDate) ||
            (data.country != null && data.country != country) ||
            data.docType(type) != type ||
            (person != null && data.fitsProfile(person) && data.completes(person))

    fun checkMrz(photo: String, original: String?) {
        if (!type.hasMrz || vehicle) return
        scope.launch {
            val data = vm.readMrz(photo, original)
            if (data != null && brings(data)) foundMrz = data
        }
    }

    /** Mette nel posto giusto la foto ritagliata, con la foto intera e il ritaglio usato. */
    fun applyCrop(job: CropJob, photo: String, original: String, crop: String) {
        addedFiles += photo
        if (job.originalName == null) addedFiles += original
        when {
            job.draft != null -> {
                val i = drafts.indexOfFirst { it === job.draft }
                if (i >= 0) drafts[i] = job.draft.copy(file = photo, original = original, crop = crop)
            }
            job.slot == SLOT_FRONT -> {
                front = photo
                frontOriginal = original
                frontCrop = crop
            }
            job.slot == SLOT_BACK -> {
                back = photo
                backOriginal = original
                backCrop = crop
            }
            else -> {
                val n = drafts.count { it.type == ATTACHMENT_PHOTO } + 1
                drafts += AttachmentDraft(0, ATTACHMENT_PHOTO, photo, context.getString(R.string.page_n, n), original, crop)
            }
        }
        if (job.slot != SLOT_EXTRA && job.draft == null) {
            checkBarcode(photo)
            checkMrz(photo, original)
        }
    }

    /** Apre il ritaglio della prossima foto in coda, se c'è. */
    fun nextInQueue() {
        if (cropJob != null || busy) return
        val (slot, uri) = pending.removeFirstOrNull() ?: run {
            batchTotal = 0
            batchDone = 0
            return
        }
        busy = true
        scope.launch {
            val bitmap = vm.decodeForCrop(uri)
            if (uri == cameraUri) cameraTempFile(context).delete()
            busy = false
            batchDone++
            if (bitmap != null) {
                cropJob = CropJob(++jobCounter, slot, bitmap, originalName = null, initial = null)
            } else {
                Toast.makeText(context, unreadable, Toast.LENGTH_SHORT).show()
                nextInQueue()
            }
        }
    }

    fun enqueue(items: List<Pair<Int, Uri>>) {
        if (items.isEmpty()) return
        if (pending.isEmpty() && cropJob == null) {
            batchTotal = 0
            batchDone = 0
        }
        pending += items
        batchTotal += items.size
        nextInQueue()
    }

    /** Ritaglia di nuovo partendo dalla foto intera conservata (o, per le foto vecchie, da quella ritagliata). */
    fun recrop(slot: Int, draft: AttachmentDraft? = null) {
        val photo = draft?.file ?: (if (slot == SLOT_FRONT) front else back) ?: return
        val original = draft?.original ?: if (draft == null) (if (slot == SLOT_FRONT) frontOriginal else backOriginal) else null
        val crop = draft?.crop ?: if (draft == null) (if (slot == SLOT_FRONT) frontCrop else backCrop) else null
        busy = true
        scope.launch {
            val fromOriginal = original?.let { vm.loadBitmap(it) }
            val source = fromOriginal ?: vm.loadBitmap(photo)
            busy = false
            if (source == null) {
                Toast.makeText(context, unreadable, Toast.LENGTH_SHORT).show()
                return@launch
            }
            cropJob = CropJob(
                ++jobCounter, slot, source,
                originalName = if (fromOriginal != null) original else null,
                initial = if (fromOriginal != null) CropData.parse(crop) else null,
                draft = draft,
            )
        }
    }

    val withCamera = rememberCameraRequest()
    val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) enqueue(listOf(target to cameraUri))
    }
    // Fronte e retro in una sola scelta: la prima foto va sul lato toccato, la seconda sull'altro.
    val pickSides = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(2)) { uris ->
        val first = target
        val other = if (first == SLOT_FRONT) SLOT_BACK else SLOT_FRONT
        enqueue(uris.take(2).mapIndexed { i, uri -> (if (i == 0) first else other) to uri })
    }
    val pickPages = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(10)) { uris ->
        enqueue(uris.map { SLOT_EXTRA to it })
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
                Toast.makeText(context, if (it is PdfTooLargeException) pdfTooBig else pdfInvalid, Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun openCamera(slot: Int) {
        withCamera {
            target = slot
            AppLock.externalActivity = true
            takePicture.launch(cameraUri)
        }
    }

    fun openGallery(slot: Int) {
        target = slot
        AppLock.externalActivity = true
        val request = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        if (slot == SLOT_EXTRA) pickPages.launch(request) else pickSides.launch(request)
    }

    fun cancel() {
        vm.discardFiles(addedFiles.toList())
        vm.back()
    }

    fun save() {
        if (saving) return
        saving = true
        val keep = setOfNotNull(front, back, frontOriginal, backOriginal) +
            drafts.flatMap { listOfNotNull(it.file, it.original) }
        val candidates = listOfNotNull(existing?.frontPhoto, existing?.backPhoto, existing?.frontOriginal, existing?.backOriginal) +
            originalAttachments.flatMap { listOfNotNull(it.file, it.original) } + addedFiles
        val removed = candidates.filter { it !in keep }.distinct()
        val dateChanged = existing?.expiryDate != expiryDate || existing?.reminderDays != reminderDays
        val base = existing ?: Document(personId = personId, type = type.name)
        val doc = base.copy(
            type = type.name,
            country = country,
            customTitle = if (type == DocType.ALTRO) customTitle.trim() else "",
            number = number.trim(),
            issuedBy = issuedBy.trim(),
            issueDate = issueDate,
            expiryDate = expiryDate,
            reminderDays = reminderDays,
            notes = notes.trim(),
            frontPhoto = front,
            backPhoto = back,
            frontOriginal = front?.let { frontOriginal },
            backOriginal = back?.let { backOriginal },
            frontCrop = front?.let { frontCrop },
            backCrop = back?.let { backCrop },
            extraFields = EntryJson.write(extras.toList()),
            lastNotifiedDay = if (dateChanged) null else existing?.lastNotifiedDay,
        )
        vm.saveDocument(doc, removed, drafts.toList(), renewOf) { id ->
            if (existing == null) vm.replaceTop(Screen.DocumentDetail(id)) else vm.back()
        }
    }

    BackHandler { cancel() }

    cropJob?.let { job ->
        val sideName = when {
            job.draft != null -> job.draft.label
            job.slot == SLOT_FRONT -> stringResource(R.string.front)
            job.slot == SLOT_BACK -> stringResource(R.string.back_side)
            else -> stringResource(R.string.page)
        }
        val title = if (batchTotal > 1) stringResource(R.string.crop_progress, sideName, batchDone, batchTotal) else sideName
        key(job.id) {
            CropScreen(
                source = job.source,
                initial = job.initial,
                title = title,
                onCancel = {
                    cropJob = null
                    nextInQueue()
                },
                onConfirm = { result, crop ->
                    cropJob = null
                    busy = true
                    scope.launch {
                        val original = job.originalName ?: vm.saveOriginal(job.source)
                        val photo = vm.savePhoto(result)
                        if (photo != null && original != null) {
                            applyCrop(job, photo, original, crop.toJson())
                        } else {
                            vm.discardFiles(listOfNotNull(photo, original.takeIf { job.originalName == null }))
                            Toast.makeText(context, unreadable, Toast.LENGTH_SHORT).show()
                        }
                        busy = false
                        nextInQueue()
                    }
                },
            )
        }
        return
    }

    val frontLabel = stringResource(R.string.front)
    val backLabel = stringResource(R.string.back_side)
    val presets = NationalNames.presetsFor(type, country)

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Text(
                            stringResource(
                                when {
                                    renewSource != null -> R.string.renewed_document
                                    existing == null -> R.string.new_document
                                    else -> R.string.edit_document
                                },
                            ),
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = ::cancel) { Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.cancel)) }
                    },
                    actions = {
                        TextButton(
                            onClick = ::save,
                            enabled = !busy && !saving && (type != DocType.ALTRO || customTitle.isNotBlank()),
                        ) { Text(stringResource(R.string.save)) }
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
                    stringResource(R.string.renew_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TypeDropdown(type, vehicle, NationalNames.get(type, country)) { newType ->
                type = newType
                if (!reminderTouched) reminderDays = newType.defaultReminder
            }
            CountryField(stringResource(R.string.issuing_country), country, home, { country = it })
            if (type == DocType.ALTRO) {
                OutlinedTextField(
                    value = customTitle,
                    onValueChange = { customTitle = it },
                    label = { Text(stringResource(R.string.doc_name)) },
                    placeholder = { Text(stringResource(if (vehicle) R.string.doc_name_hint_vehicle else R.string.doc_name_hint_person)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            OutlinedTextField(
                value = number,
                onValueChange = { number = it },
                label = { Text(stringResource(type.numberLabel)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = issuedBy,
                onValueChange = { issuedBy = it },
                label = { Text(stringResource(type.issuerLabel)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DateField(stringResource(type.issueLabel), issueDate, { issueDate = it }, Modifier.weight(1f))
                DateField(stringResource(type.expiryLabel), expiryDate, { expiryDate = it }, Modifier.weight(1f))
            }
            if (expiryDate != null) {
                ReminderDropdown(reminderDays) {
                    reminderDays = it
                    reminderTouched = true
                }
            }

            // Campi suggeriti per tipo e Paese, poi quelli aggiunti a mano.
            val presetKeys = presets.map { it.key }.toSet()
            presets.forEach { preset ->
                val current = extras.firstOrNull { it.type == preset.key }?.value.orEmpty()
                OutlinedTextField(
                    value = current,
                    onValueChange = { value ->
                        val index = extras.indexOfFirst { it.type == preset.key }
                        if (index >= 0) extras[index] = extras[index].copy(value = value) else extras += Entry(preset.key, "", value)
                    },
                    label = { Text(stringResource(preset.labelRes)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            extras.forEachIndexed { index, entry ->
                if (entry.type in presetKeys) return@forEachIndexed
                if (entry.type.startsWith("@")) {
                    OutlinedTextField(
                        value = entry.value,
                        onValueChange = { extras[index] = entry.copy(value = it) },
                        label = { Text(extraLabel(entry)) },
                        singleLine = true,
                        trailingIcon = {
                            IconButton(onClick = { extras.removeAt(index) }) {
                                Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.remove))
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = entry.label,
                            onValueChange = { extras[index] = entry.copy(label = it) },
                            label = { Text(stringResource(R.string.field_label)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = entry.value,
                            onValueChange = { extras[index] = entry.copy(value = it) },
                            label = { Text(stringResource(R.string.field_value)) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { extras.removeAt(index) }) {
                            Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.remove))
                        }
                    }
                }
            }
            TextButton(onClick = { extras += Entry("", "", "") }) {
                Icon(Icons.Outlined.Add, contentDescription = null)
                Text(stringResource(R.string.add_field), modifier = Modifier.padding(start = 8.dp))
            }

            SectionTitle(stringResource(R.string.photos))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PhotoSlot(
                    vm = vm,
                    label = frontLabel,
                    name = front,
                    onCamera = { openCamera(SLOT_FRONT) },
                    onGallery = { openGallery(SLOT_FRONT) },
                    onCrop = { recrop(SLOT_FRONT) },
                    onRemove = {
                        front = null
                        frontOriginal = null
                        frontCrop = null
                    },
                    modifier = Modifier.weight(1f),
                )
                PhotoSlot(
                    vm = vm,
                    label = backLabel,
                    name = back,
                    onCamera = { openCamera(SLOT_BACK) },
                    onGallery = { openGallery(SLOT_BACK) },
                    onCrop = { recrop(SLOT_BACK) },
                    onRemove = {
                        back = null
                        backOriginal = null
                        backCrop = null
                    },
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
                            code == null -> Toast.makeText(context, cfNotFound, Toast.LENGTH_LONG).show()
                            code == person.fiscalCode -> Toast.makeText(context, cfAlreadyOk, Toast.LENGTH_SHORT).show()
                            else -> foundFiscalCode = code
                        }
                    }
                }) {
                    Icon(Icons.Outlined.QrCodeScanner, contentDescription = null)
                    Text(stringResource(R.string.read_cf_barcode), modifier = Modifier.padding(start = 8.dp))
                }
            }
            if (type.hasMrz && !vehicle && (front != null || back != null)) {
                TextButton(
                    enabled = !busy,
                    onClick = {
                        busy = true
                        scope.launch {
                            val data = back?.let { vm.readMrz(it, backOriginal) } ?: front?.let { vm.readMrz(it, frontOriginal) }
                            busy = false
                            when {
                                data == null -> Toast.makeText(context, mrzNotFound, Toast.LENGTH_LONG).show()
                                !brings(data) -> Toast.makeText(context, mrzAlreadyOk, Toast.LENGTH_SHORT).show()
                                else -> foundMrz = data
                            }
                        }
                    },
                ) {
                    Icon(Icons.Outlined.DocumentScanner, contentDescription = null)
                    Text(stringResource(R.string.mrz_read), modifier = Modifier.padding(start = 8.dp))
                }
            }

            SectionTitle(stringResource(R.string.other_pages))
            if (drafts.isNotEmpty()) {
                AttachmentGrid(
                    vm,
                    drafts.toList(),
                    onRemove = { drafts.remove(it) },
                    onCrop = { recrop(SLOT_EXTRA, it) },
                )
            }
            // Icona sopra il testo: i nomi stanno interi anche su schermi stretti e in altre lingue.
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AddTile(Icons.Outlined.AddAPhoto, stringResource(R.string.add_page_camera), Modifier.weight(1f)) {
                    openCamera(SLOT_EXTRA)
                }
                AddTile(Icons.Outlined.PhotoLibrary, stringResource(R.string.add_page_gallery), Modifier.weight(1f)) {
                    openGallery(SLOT_EXTRA)
                }
                AddTile(Icons.Outlined.PictureAsPdf, stringResource(R.string.add_pdf), Modifier.weight(1f)) {
                    AppLock.externalActivity = true
                    pickPdf.launch(arrayOf("application/pdf"))
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(stringResource(R.string.notes)) },
                minLines = 3,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(24.dp))
        }
    }

    foundFiscalCode?.let { code ->
        val current = person?.fiscalCode.orEmpty()
        AlertDialog(
            onDismissRequest = { foundFiscalCode = null },
            title = { Text(stringResource(R.string.cf_found_title)) },
            text = {
                Text(
                    stringResource(R.string.cf_found_text, code, person?.name.orEmpty()) +
                        if (current.isNotBlank()) "\n" + stringResource(R.string.cf_found_current, current) else "",
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    person?.let { vm.setFiscalCode(it.id, code) }
                    foundFiscalCode = null
                }) { Text(stringResource(R.string.save)) }
            },
            dismissButton = { TextButton(onClick = { foundFiscalCode = null }) { Text(stringResource(R.string.no)) } },
        )
    }

    foundMrz?.let { data ->
        MrzDialog(
            data = data,
            type = type,
            number = number.trim(),
            expiryDate = expiryDate,
            person = person,
            onDismiss = { foundMrz = null },
            onConfirm = {
                foundMrz = null
                val newType = data.docType(type)
                if (newType != type) {
                    type = newType
                    if (!reminderTouched) reminderDays = newType.defaultReminder
                }
                data.number?.let { number = it }
                data.expiryDate?.let { expiryDate = it }
                data.country?.let { country = it }
                if (person != null && data.fitsProfile(person) && data.completes(person)) {
                    vm.completePerson(person.id, data.birthDate, data.sex)
                }
            },
        )
    }
}

/** Documenti che possono avere le righe "<<<". */
private val DocType.hasMrz: Boolean
    get() = this in setOf(DocType.CARTA_IDENTITA, DocType.PASSAPORTO, DocType.PERMESSO_SOGGIORNO, DocType.VISTO)

/** Il tipo di documento secondo le righe lette: una tessera può essere una carta d'identità o un permesso. */
private fun MrzData.docType(current: DocType): DocType = when (kind) {
    MrzKind.PASSPORT -> DocType.PASSAPORTO
    MrzKind.VISA -> DocType.VISTO
    MrzKind.CARD -> if (current == DocType.PERMESSO_SOGGIORNO) current else DocType.CARTA_IDENTITA
}

/** Nome e nascita non smentiscono la scheda: il documento è di questa persona. */
private fun MrzData.fitsProfile(person: Person): Boolean =
    Mrz.sameName(this, person.name) && (birthDate == null || person.birthDate == null || birthDate == person.birthDate)

private fun MrzData.completes(person: Person): Boolean =
    (birthDate != null && person.birthDate == null) || (sex != null && person.sex == null)

/** Mostra i dati letti dal documento prima di inserirli. */
@Composable
private fun MrzDialog(
    data: MrzData,
    type: DocType,
    number: String,
    expiryDate: Long?,
    person: Person?,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val fits = person == null || data.fitsProfile(person)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.mrz_found_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val newType = data.docType(type)
                MrzRow(stringResource(R.string.doc_type), stringResource(newType.label), stringResource(type.label).takeIf { newType != type })
                "${data.firstName} ${data.lastName}".trim().takeIf { it.isNotEmpty() }?.let {
                    MrzRow(stringResource(R.string.mrz_holder), it)
                }
                data.birthDate?.let { birth ->
                    MrzRow(
                        stringResource(R.string.birth_date), Dates.format(birth),
                        person?.birthDate?.takeIf { it != birth }?.let(Dates::format),
                    )
                }
                MrzRow(
                    stringResource(type.numberLabel), data.number ?: stringResource(R.string.mrz_unclear),
                    number.takeIf { data.number != null && it.isNotEmpty() && it != data.number },
                )
                MrzRow(
                    stringResource(type.expiryLabel), data.expiryDate?.let(Dates::format) ?: stringResource(R.string.mrz_unclear),
                    expiryDate?.takeIf { data.expiryDate != null && it != data.expiryDate }?.let(Dates::format),
                )
                data.country?.let { MrzRow(stringResource(R.string.issuing_country), Countries.label(it)) }
                if (!fits) {
                    Text(
                        stringResource(R.string.mrz_other_person, person?.name.orEmpty()),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Text(
                    stringResource(R.string.mrz_check),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(R.string.mrz_fill)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.no)) } },
    )
}

/** Un dato letto; se ne sostituisce uno già scritto, lo mostra sotto. */
@Composable
private fun MrzRow(label: String, value: String, replaces: String? = null) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyLarge)
        if (replaces != null) {
            Text(
                stringResource(R.string.cf_found_current, replaces),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TypeDropdown(selected: DocType, vehicle: Boolean, nationalName: String?, onSelect: (DocType) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = stringResource(selected.label),
            onValueChange = {},
            readOnly = true,
            label = { Text(stringResource(R.string.doc_type)) },
            leadingIcon = { Icon(docIcon(selected), contentDescription = null) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            supportingText = if (nationalName != null) {
                { Text(nationalName) }
            } else {
                null
            },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth(),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DocType.entries.filter { it.availableFor(vehicle) || it == selected }.forEach { type ->
                DropdownMenuItem(
                    text = { Text(stringResource(type.label)) },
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
            label = { Text(stringResource(R.string.remind_me)) },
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
        val removeLabel = stringResource(R.string.remove_photo_x, label)
        PhotoBox(vm, name, label) {
            FilledTonalIconButton(
                onClick = onRemove,
                modifier = Modifier
                    .padding(4.dp)
                    .size(32.dp)
                    .align(Alignment.TopEnd),
            ) {
                Icon(Icons.Outlined.Close, contentDescription = removeLabel, modifier = Modifier.size(18.dp))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            IconButton(onClick = onCamera) { Icon(Icons.Outlined.CameraAlt, contentDescription = stringResource(R.string.take_photo_x, label)) }
            IconButton(onClick = onGallery) { Icon(Icons.Outlined.PhotoLibrary, contentDescription = stringResource(R.string.choose_photo_x, label)) }
            if (name != null) {
                IconButton(onClick = onCrop) { Icon(Icons.Outlined.Crop, contentDescription = stringResource(R.string.crop_photo_x, label)) }
            }
        }
    }
}

@Composable
private fun AddTile(icon: ImageVector, label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 12.dp),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(4.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
        }
    }
}
