package io.github.ddauriz97.documenti.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.ddauriz97.documenti.data.DocType
import io.github.ddauriz97.documenti.data.Person
import io.github.ddauriz97.documenti.data.docType
import io.github.ddauriz97.documenti.data.isArchived
import io.github.ddauriz97.documenti.data.soonDays
import io.github.ddauriz97.documenti.ids.Countries
import io.github.ddauriz97.documenti.settings.AppSettings
import io.github.ddauriz97.documenti.util.ExpiryStatus
import io.github.ddauriz97.documenti.util.expiryInfo
import android.graphics.RectF
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.text.input.KeyboardCapitalization
import io.github.ddauriz97.documenti.share.ShareEntry
import io.github.ddauriz97.documenti.util.Dates
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.ddauriz97.documenti.calendar.CalendarInfo
import io.github.ddauriz97.documenti.calendar.CalendarSync
import io.github.ddauriz97.documenti.data.Document
import io.github.ddauriz97.documenti.R
import androidx.compose.ui.res.stringResource
import io.github.ddauriz97.documenti.security.AppLock
import io.github.ddauriz97.documenti.share.Sharing
import io.github.ddauriz97.documenti.ui.AppViewModel
import kotlinx.coroutines.launch

/** Gruppi di documenti per i filtri della condivisione. */
enum class DocCategory(@androidx.annotation.StringRes val label: Int) {
    IDENTITY(R.string.share_cat_identity),
    HEALTH(R.string.share_cat_health),
    VEHICLE(R.string.share_cat_vehicle),
    OTHER(R.string.share_cat_other),
}

fun DocType.category(): DocCategory = when (this) {
    DocType.TESSERA_SANITARIA -> DocCategory.HEALTH
    DocType.LIBRETTO, DocType.ASSICURAZIONE, DocType.BOLLO, DocType.REVISIONE, DocType.TAGLIANDO -> DocCategory.VEHICLE
    DocType.ALTRO -> DocCategory.OTHER
    else -> DocCategory.IDENTITY
}

/**
 * Condivisione a tutto schermo, in due passi:
 * 1. scelta dei documenti, raggruppati per persona (o veicolo), con filtri per tipo;
 * 2. formato, filigrana ed eventuali parti da oscurare.
 * Se si parte da un solo documento si va dritti al passo 2 (da lì se ne possono aggiungere altri).
 * [focusPerson] apre già il gruppo di quella persona.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareDialog(
    vm: AppViewModel,
    preselected: Set<Long>,
    onDismiss: () -> Unit,
    focusPerson: Long? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val persons by vm.persons.collectAsStateWithLifecycle()
    val allDocuments by vm.documents.collectAsStateWithLifecycle()
    val people = persons.orEmpty()
    val available = allDocuments.orEmpty().filter { !it.isArchived || it.id in preselected }
    val groups = people.map { p -> p to available.filter { it.personId == p.id }.sortedBy { it.docType.ordinal } }
        .filter { it.second.isNotEmpty() }
    val categories = DocCategory.entries.filter { c -> available.any { it.docType.category() == c } }

    val selected = remember { mutableStateListOf<Long>().apply { addAll(preselected) } }
    val startWithOptions = remember { preselected.size == 1 }
    var choosing by remember { mutableStateOf(!startWithOptions) }
    val expanded = remember {
        mutableStateListOf<Long>().apply {
            focusPerson?.let { add(it) }
            allDocuments.orEmpty().filter { it.id in preselected }.forEach { if (it.personId !in this) add(it.personId) }
        }
    }
    var category by remember { mutableStateOf<DocCategory?>(null) }

    var asPdf by remember { mutableStateOf(true) }
    var watermark by remember { mutableStateOf("") }
    var addDate by remember { mutableStateOf(true) }
    var redact by remember { mutableStateOf(false) }
    var working by remember { mutableStateOf(false) }
    var redactContent by remember { mutableStateOf<List<ShareEntry>?>(null) }
    val chosen = groups.flatMap { it.second }.filter { it.id in selected }
    val names = people.associate { it.id to it.name }

    val noImages = stringResource(R.string.share_no_images)
    val failed = stringResource(R.string.share_failed)
    val readFailed = stringResource(R.string.share_read_failed)

    fun watermarkText(): String? {
        val text = watermark.trim()
        if (text.isBlank()) return null
        return if (addDate) "$text · ${Dates.formatNumeric(Dates.today())}" else text
    }

    fun finish(content: List<ShareEntry>, redactions: List<List<RectF>>) {
        working = true
        scope.launch {
            val result = vm.buildShare(content, asPdf, watermarkText(), redactions)
            working = false
            result.onSuccess { (files, mime) ->
                onDismiss()
                AppLock.externalActivity = true
                Sharing.share(context, files, mime)
            }.onFailure {
                Toast.makeText(context, if (!asPdf) noImages else failed, Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun start() {
        working = true
        scope.launch {
            val loaded = vm.loadShareContent(chosen)
            working = false
            loaded.onSuccess { content ->
                if (redact && content.any { it.images.isNotEmpty() }) redactContent = content else finish(content, emptyList())
            }.onFailure {
                Toast.makeText(context, readFailed, Toast.LENGTH_SHORT).show()
            }
        }
    }

    redactContent?.let { content ->
        RedactDialog(
            images = content.flatMap { it.images },
            onCancel = { redactContent = null },
            onDone = { areas ->
                redactContent = null
                finish(content, areas)
            },
        )
        return
    }

    fun goBack() {
        when {
            working -> Unit
            !choosing && !startWithOptions -> choosing = true
            choosing && startWithOptions -> choosing = false
            else -> onDismiss()
        }
    }

    Dialog(
        onDismissRequest = ::goBack,
        // A tutto schermo con i margini di sistema gestiti qui: così la barra in basso
        // resta sopra la barra di navigazione (e sopra la tastiera).
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        val dialogView = LocalView.current
        val lightBars = MaterialTheme.colorScheme.background.luminance() > 0.5f
        SideEffect {
            (dialogView.parent as? DialogWindowProvider)?.window?.let { window ->
                WindowCompat.getInsetsController(window, dialogView).apply {
                    isAppearanceLightStatusBars = lightBars
                    isAppearanceLightNavigationBars = lightBars
                }
            }
        }
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            when {
                                choosing -> stringResource(R.string.share_choose_title)
                                chosen.size == 1 -> stringResource(R.string.share_title_one, docTitle(chosen[0]))
                                else -> stringResource(R.string.share_title_many)
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    navigationIcon = {
                        val back = (!choosing && !startWithOptions) || (choosing && startWithOptions)
                        IconButton(onClick = ::goBack, enabled = !working) {
                            if (back) {
                                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.back))
                            } else {
                                Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.cancel))
                            }
                        }
                    },
                )
            },
            bottomBar = {
                Surface(tonalElevation = 3.dp) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (choosing) {
                            Text(
                                pluralStringResource(R.plurals.share_selected_count, chosen.size, chosen.size),
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f),
                            )
                            Button(onClick = { choosing = false }, enabled = chosen.isNotEmpty()) {
                                Text(stringResource(R.string.next))
                            }
                        } else {
                            Button(
                                onClick = ::start,
                                enabled = !working && chosen.isNotEmpty(),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    stringResource(
                                        when {
                                            working -> R.string.preparing
                                            redact -> R.string.next
                                            else -> R.string.share
                                        },
                                    ),
                                )
                            }
                        }
                    }
                }
            },
        ) { padding ->
            if (choosing) {
                LazyColumn(
                    Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (categories.size > 1) {
                        item {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                FilterChip(
                                    selected = category == null,
                                    onClick = { category = null },
                                    label = { Text(stringResource(R.string.share_cat_all)) },
                                )
                                categories.forEach { c ->
                                    FilterChip(
                                        selected = category == c,
                                        onClick = { category = if (category == c) null else c },
                                        label = { Text(stringResource(c.label)) },
                                    )
                                }
                            }
                        }
                    }
                    val shown = groups.map { (p, docs) -> p to docs.filter { category == null || it.docType.category() == category } }
                        .filter { it.second.isNotEmpty() }
                    if (shown.isEmpty()) {
                        item {
                            Text(
                                stringResource(R.string.share_nothing),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 24.dp),
                            )
                        }
                    }
                    items(shown, key = { it.first.id }) { (person, docs) ->
                        // Con un filtro attivo o una sola persona i documenti si vedono subito.
                        val open = category != null || shown.size == 1 || person.id in expanded
                        ShareGroup(
                            person = person,
                            docs = docs,
                            totalDocs = groups.first { it.first.id == person.id }.second.size,
                            selected = selected,
                            open = open,
                            onToggleOpen = {
                                if (person.id in expanded) expanded.remove(person.id) else expanded.add(person.id)
                            },
                        )
                    }
                }
            } else {
                Column(
                    Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                ) {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Text(
                                pluralStringResource(R.plurals.share_selected_count, chosen.size, chosen.size),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(Modifier.height(6.dp))
                            chosen.take(6).forEach { doc ->
                                Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        docIcon(doc.docType),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        docTitle(doc) + (names[doc.personId]?.takeIf { it.isNotBlank() }?.let { " · $it" } ?: ""),
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            if (chosen.size > 6) {
                                Text(
                                    stringResource(R.string.share_and_more, chosen.size - 6),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 28.dp, top = 2.dp),
                                )
                            }
                            if (available.size > 1) {
                                TextButton(
                                    onClick = { choosing = true },
                                    enabled = !working,
                                    contentPadding = PaddingValues(horizontal = 0.dp),
                                ) {
                                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.share_add_more))
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(stringResource(R.string.share_format), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    FormatOption(stringResource(R.string.share_pdf), stringResource(R.string.share_pdf_desc), asPdf) { asPdf = true }
                    FormatOption(stringResource(R.string.share_images), stringResource(R.string.share_images_desc), !asPdf) { asPdf = false }
                    HorizontalDivider(Modifier.padding(vertical = 12.dp))
                    Text(stringResource(R.string.share_protection), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = watermark,
                        onValueChange = { watermark = it.take(60) },
                        label = { Text(stringResource(R.string.watermark)) },
                        placeholder = { Text(stringResource(R.string.watermark_hint)) },
                        supportingText = { Text(stringResource(R.string.watermark_desc)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (watermark.isNotBlank()) {
                        CheckRow(stringResource(R.string.watermark_date), addDate) { addDate = it }
                    }
                    CheckRow(stringResource(R.string.redact_option), redact) { redact = it }
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
}

/** Una persona (o un veicolo) con i suoi documenti: si apre con un tocco, la casella sceglie tutti quelli mostrati. */
@Composable
private fun ShareGroup(
    person: Person,
    docs: List<Document>,
    totalDocs: Int,
    selected: MutableList<Long>,
    open: Boolean,
    onToggleOpen: () -> Unit,
) {
    val count = docs.count { it.id in selected }
    val state = when (count) {
        0 -> ToggleableState.Off
        docs.size -> ToggleableState.On
        else -> ToggleableState.Indeterminate
    }
    val home by AppSettings.country.collectAsStateWithLifecycle()
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleOpen)
                .padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PersonAvatar(person, size = 40.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(person.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    if (count > 0) {
                        stringResource(R.string.share_person_selected, count, totalDocs)
                    } else {
                        pluralStringResource(R.plurals.share_person_docs, totalDocs, totalDocs)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (count > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            val selectAllLabel = stringResource(R.string.share_select_all_of, person.name)
            TriStateCheckbox(
                state = state,
                onClick = {
                    if (state == ToggleableState.On) {
                        docs.forEach { selected.remove(it.id) }
                    } else {
                        docs.forEach { if (it.id !in selected) selected.add(it.id) }
                    }
                },
                modifier = Modifier.semantics { contentDescription = selectAllLabel },
            )
            Icon(
                if (open) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = 8.dp),
            )
        }
        AnimatedVisibility(visible = open) {
            Column(Modifier.padding(bottom = 6.dp)) {
                HorizontalDivider(Modifier.padding(horizontal = 14.dp))
                docs.forEach { doc ->
                    val checked = doc.id in selected
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .toggleable(value = checked, role = Role.Checkbox) {
                                if (it) selected.add(doc.id) else selected.remove(doc.id)
                            }
                            .padding(start = 18.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(docIcon(doc.docType), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f)) {
                            val flag = doc.country?.takeIf { it != home }?.let { " " + Countries.flag(it) }.orEmpty()
                            Text(docTitle(doc) + flag, style = MaterialTheme.typography.bodyLarge)
                            val info = expiryInfo(doc.expiryDate, doc.soonDays())
                            if (info != null) {
                                Text(
                                    expiryLabel(info),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (info.status == ExpiryStatus.EXPIRED) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Checkbox(checked = checked, onCheckedChange = null)
                    }
                }
            }
        }
    }
}

@Composable
private fun CheckRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = null)
        Spacer(Modifier.width(12.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun FormatOption(title: String, subtitle: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * Restituisce una funzione che, quando chiamata, chiede il permesso al calendario
 * se serve, fa scegliere il calendario (solo la prima volta o se [alwaysAsk]) e
 * poi chiama [onReady] con l'id del calendario.
 */
@Composable
fun rememberCalendarRequest(alwaysAsk: Boolean = false, onReady: (Long) -> Unit): () -> Unit {
    val context = LocalContext.current
    val currentOnReady by rememberUpdatedState(onReady)
    var choices by remember { mutableStateOf<List<CalendarInfo>?>(null) }

    fun proceed() {
        val calendars = CalendarSync.calendars(context)
        val saved = CalendarSync.savedCalendarId(context)
        when {
            calendars.isEmpty() -> Toast.makeText(context, context.getString(R.string.calendar_none_found), Toast.LENGTH_LONG).show()
            !alwaysAsk && saved != null && calendars.any { it.id == saved } -> currentOnReady(saved)
            calendars.size == 1 && !alwaysAsk -> {
                CalendarSync.saveCalendarId(context, calendars[0].id, calendarLabel(calendars[0]))
                currentOnReady(calendars[0].id)
            }
            else -> choices = calendars
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        if (result.values.all { it }) {
            proceed()
        } else {
            Toast.makeText(context, context.getString(R.string.calendar_permission_needed), Toast.LENGTH_LONG).show()
        }
    }

    choices?.let { list ->
        val saved = CalendarSync.savedCalendarId(context)
        AlertDialog(
            onDismissRequest = { choices = null },
            title = { Text(stringResource(R.string.calendar_choose)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    list.forEach { cal ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    CalendarSync.saveCalendarId(context, cal.id, calendarLabel(cal))
                                    choices = null
                                    currentOnReady(cal.id)
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = cal.id == saved, onClick = null)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(cal.name, style = MaterialTheme.typography.bodyLarge)
                                if (cal.account.isNotBlank() && cal.account != cal.name) {
                                    Text(cal.account, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { choices = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }

    return {
        if (CalendarSync.hasPermission(context)) proceed() else permissionLauncher.launch(CalendarSync.PERMISSIONS)
    }
}

/** Nome mostrato di un calendario: nome e account, se diversi. */
fun calendarLabel(cal: io.github.ddauriz97.documenti.calendar.CalendarInfo): String =
    if (cal.account.isNotBlank() && cal.account != cal.name) "${cal.name} (${cal.account})" else cal.name
