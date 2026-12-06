package io.github.ddauriz97.documenti.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.NoteAdd
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.ddauriz97.documenti.R
import io.github.ddauriz97.documenti.data.Entry
import io.github.ddauriz97.documenti.data.EntryJson
import io.github.ddauriz97.documenti.data.KIND_VEHICLE
import io.github.ddauriz97.documenti.data.Person
import io.github.ddauriz97.documenti.data.docType
import io.github.ddauriz97.documenti.data.extraIds
import io.github.ddauriz97.documenti.data.hasHealthInfo
import io.github.ddauriz97.documenti.data.isArchived
import io.github.ddauriz97.documenti.data.isVehicle
import io.github.ddauriz97.documenti.fiscal.FiscalCode
import io.github.ddauriz97.documenti.fiscal.Place
import io.github.ddauriz97.documenti.fiscal.Places
import io.github.ddauriz97.documenti.ids.Countries
import io.github.ddauriz97.documenti.ids.IdCatalog
import io.github.ddauriz97.documenti.ids.IdValidators
import io.github.ddauriz97.documenti.security.AppLock
import io.github.ddauriz97.documenti.settings.AppSettings
import io.github.ddauriz97.documenti.ui.AppViewModel
import io.github.ddauriz97.documenti.ui.Screen
import io.github.ddauriz97.documenti.util.Dates
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.Period

// ---------- Scheda ----------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonDetailScreen(vm: AppViewModel, personId: Long) {
    val persons by vm.persons.collectAsStateWithLifecycle()
    val documents by vm.documents.collectAsStateWithLifecycle()
    val person = persons?.firstOrNull { it.id == personId } ?: return
    val all = documents.orEmpty()
        .filter { it.personId == personId }
        .sortedWith(compareBy({ it.docType.ordinal }, { it.createdAt }))
    val docs = all.filter { !it.isArchived }
    val archived = all.filter { it.isArchived }.sortedByDescending { it.archivedAt }
    var confirmDelete by remember { mutableStateOf(false) }
    var showArchive by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(person.name) },
                navigationIcon = {
                    IconButton(onClick = vm::back) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    if (docs.isNotEmpty()) {
                        IconButton(onClick = {
                            vm.navigate(Screen.Share(docs.filter { !it.isArchived }.map { it.id }.toSet(), person.id))
                        }) {
                            Icon(Icons.Outlined.Share, contentDescription = stringResource(R.string.share_documents))
                        }
                    }
                    IconButton(onClick = { vm.navigate(Screen.PersonEdit(person.id, person.isVehicle)) }) {
                        Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.edit))
                    }
                    IconButton(onClick = { confirmDelete = true }) {
                        Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.delete))
                    }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { vm.navigate(Screen.DocumentEdit(null, person.id)) },
                icon = { Icon(Icons.AutoMirrored.Outlined.NoteAdd, contentDescription = null) },
                text = { Text(stringResource(R.string.add_document)) },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "header") {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
                    PersonAvatar(person, size = 64.dp)
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text(person.name, style = MaterialTheme.typography.headlineSmall)
                        person.birthDate?.let {
                            val years = Period.between(LocalDate.ofEpochDay(it), LocalDate.now()).years
                            Text(
                                pluralStringResource(R.plurals.age_years, years, years),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            item(key = "info") { PersonInfoCard(person) }
            if (!person.isVehicle && person.hasHealthInfo) {
                item(key = "health") { HealthCard(person) }
            }
            item(key = "title") { SectionTitle(stringResource(R.string.section_documents)) }
            if (docs.isEmpty()) {
                item(key = "empty") {
                    Text(
                        stringResource(if (person.isVehicle) R.string.vehicle_no_docs else R.string.person_no_docs),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
            }
            items(docs, key = { it.id }) { doc ->
                DocumentCard(doc) { vm.navigate(Screen.DocumentDetail(doc.id)) }
            }
            if (archived.isNotEmpty()) {
                item(key = "archive") {
                    TextButton(onClick = { showArchive = !showArchive }) {
                        Icon(Icons.Outlined.Inventory2, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.archive_title, archived.size))
                        Spacer(Modifier.width(4.dp))
                        Icon(if (showArchive) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, contentDescription = null)
                    }
                }
                if (showArchive) {
                    items(archived, key = { "a" + it.id }) { doc ->
                        DocumentCard(doc) { vm.navigate(Screen.DocumentDetail(doc.id)) }
                    }
                }
            }
        }
    }


    if (confirmDelete) {
        ConfirmDialog(
            title = stringResource(R.string.delete_person_title, person.name),
            text = stringResource(R.string.delete_person_text),
            confirmLabel = stringResource(R.string.delete),
            onConfirm = {
                vm.back()
                vm.deletePerson(person)
            },
            onDismiss = { confirmDelete = false },
        )
    }
}

/** Nome di un tipo di numero personale, con la bandiera del Paese. */
@Composable
private fun idLabel(entry: Entry): String {
    val type = IdCatalog.byCode(entry.type)
    return when {
        type != null -> "${Countries.flag(type.country)} ${type.name}"
        entry.label.isNotBlank() -> entry.label
        else -> stringResource(R.string.id_value)
    }
}

@Composable
private fun PersonInfoCard(person: Person) {
    val ids = person.extraIds
    val hasAny = if (person.isVehicle) {
        !person.plate.isNullOrBlank()
    } else {
        person.fiscalCode.isNotBlank() || person.birthDate != null || !person.birthPlace.isNullOrBlank() || ids.isNotEmpty()
    }
    if (!hasAny) return
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.padding(vertical = 4.dp)) {
            if (person.isVehicle) {
                InfoRow(stringResource(R.string.plate), person.plate.orEmpty(), monospace = true)
            } else {
                InfoRow(stringResource(R.string.fiscal_code), person.fiscalCode, monospace = true)
                ids.forEach { entry ->
                    val check = IdCatalog.check(entry.type, entry.value)
                    InfoRow(
                        idLabel(entry),
                        entry.value,
                        monospace = true,
                        supporting = if (check == IdValidators.BAD_FORMAT || check == IdValidators.BAD_CHECKSUM) idCheckMessage(check) else null,
                    )
                }
                InfoRow(stringResource(R.string.birth_date), Dates.format(person.birthDate), copyValue = Dates.formatNumeric(person.birthDate))
                InfoRow(stringResource(R.string.birth_place), person.birthPlace.orEmpty(), copyValue = person.birthPlace?.substringBefore(" (")?.trim())
            }
        }
    }
}

@Composable
private fun HealthCard(person: Person) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.padding(vertical = 4.dp)) {
            Text(
                stringResource(R.string.health_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp),
            )
            InfoRow(stringResource(R.string.blood_type), person.bloodType.orEmpty())
            InfoRow(stringResource(R.string.allergies), person.allergies.orEmpty())
            InfoRow(stringResource(R.string.medications), person.medications.orEmpty())
            InfoRow(stringResource(R.string.exemptions), person.exemptions.orEmpty())
            PhoneRow(stringResource(R.string.doctor), person.doctor.orEmpty(), person.doctorPhone.orEmpty())
            PhoneRow(stringResource(R.string.emergency_contact), person.emergencyContact.orEmpty(), person.emergencyPhone.orEmpty())
            InfoRow(stringResource(R.string.notes), person.healthNotes.orEmpty(), copyValue = null)
        }
    }
}

@Composable
private fun PhoneRow(label: String, name: String, phone: String) {
    if (name.isBlank() && phone.isBlank()) return
    val context = LocalContext.current
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (name.isNotBlank()) Text(name, style = MaterialTheme.typography.bodyLarge)
            if (phone.isNotBlank()) Text(phone, style = MaterialTheme.typography.bodyMedium, fontFamily = FontFamily.Monospace)
        }
        if (phone.isNotBlank()) {
            IconButton(onClick = {
                AppLock.externalActivity = true
                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + phone.filter { it.isDigit() || it == '+' })))
            }) {
                Icon(Icons.Outlined.Call, contentDescription = stringResource(R.string.call_x, label), tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

// ---------- Modifica ----------

private val BloodTypes = listOf("", "0+", "0−", "A+", "A−", "B+", "B−", "AB+", "AB−")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonEditScreen(vm: AppViewModel, personId: Long?, vehicleParam: Boolean) {
    val persons by vm.persons.collectAsStateWithLifecycle()
    val home by AppSettings.country.collectAsStateWithLifecycle()
    val all = persons ?: return
    val existing: Person? = personId?.let { id -> all.firstOrNull { it.id == id } ?: return }
    val vehicle = existing?.isVehicle ?: vehicleParam
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) { withContext(Dispatchers.IO) { runCatching { Places.preload(context) } } }

    var firstName by rememberSaveable { mutableStateOf(existing?.firstName ?: if (vehicle) "" else existing?.name.orEmpty()) }
    var lastName by rememberSaveable { mutableStateOf(existing?.lastName.orEmpty()) }
    var vehicleName by rememberSaveable { mutableStateOf(if (vehicle) existing?.name.orEmpty() else "") }
    var plate by rememberSaveable { mutableStateOf(existing?.plate.orEmpty()) }
    var avatar by rememberSaveable { mutableStateOf(existing?.avatar) }
    var sex by rememberSaveable { mutableStateOf(existing?.sex.orEmpty()) }
    var birthDate by rememberSaveable { mutableStateOf(existing?.birthDate) }
    var birthPlace by rememberSaveable { mutableStateOf(existing?.birthPlace.orEmpty()) }
    var birthPlaceCode by rememberSaveable { mutableStateOf(existing?.birthPlaceCode) }
    var fiscalCode by rememberSaveable { mutableStateOf(existing?.fiscalCode.orEmpty()) }
    var showCf by rememberSaveable {
        mutableStateOf(home == "IT" || existing?.fiscalCode?.isNotBlank() == true || existing?.birthPlaceCode != null)
    }
    var cfAuto by rememberSaveable {
        mutableStateOf(
            existing != null && existing.fiscalCode.isNotBlank() && existing.fiscalCode == FiscalCode.compute(
                existing.firstName, existing.lastName, existing.sex,
                existing.birthDate?.let(LocalDate::ofEpochDay), existing.birthPlaceCode,
            ),
        )
    }
    val ids = remember { mutableStateListOf<Entry>().apply { addAll(existing?.extraIds.orEmpty()) } }
    var pickIdType by remember { mutableStateOf(false) }
    var bloodType by rememberSaveable { mutableStateOf(existing?.bloodType.orEmpty()) }
    var allergies by rememberSaveable { mutableStateOf(existing?.allergies.orEmpty()) }
    var medications by rememberSaveable { mutableStateOf(existing?.medications.orEmpty()) }
    var exemptions by rememberSaveable { mutableStateOf(existing?.exemptions.orEmpty()) }
    var doctor by rememberSaveable { mutableStateOf(existing?.doctor.orEmpty()) }
    var doctorPhone by rememberSaveable { mutableStateOf(existing?.doctorPhone.orEmpty()) }
    var emergencyContact by rememberSaveable { mutableStateOf(existing?.emergencyContact.orEmpty()) }
    var emergencyPhone by rememberSaveable { mutableStateOf(existing?.emergencyPhone.orEmpty()) }
    var healthNotes by rememberSaveable { mutableStateOf(existing?.healthNotes.orEmpty()) }
    var showHealth by rememberSaveable { mutableStateOf(existing?.hasHealthInfo == true) }
    var saving by remember { mutableStateOf(false) }
    var scanning by remember { mutableStateOf(false) }

    val computed = remember(firstName, lastName, sex, birthDate, birthPlaceCode, showCf) {
        if (!showCf) null else FiscalCode.compute(firstName, lastName, sex, birthDate?.let(LocalDate::ofEpochDay), birthPlaceCode)
    }
    // Il codice si aggiorna da solo finché non lo modifichi a mano.
    LaunchedEffect(computed) {
        if (computed != null && (fiscalCode.isBlank() || cfAuto)) {
            fiscalCode = computed
            cfAuto = true
        }
    }

    val notFound = stringResource(R.string.cf_not_found)
    val readMessage = stringResource(R.string.cf_read, "%s")
    val cameraUri = remember { cameraTempUri(context) }
    val scanLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (!ok) return@rememberLauncherForActivityResult
        scanning = true
        scope.launch {
            val found = vm.readFiscalCode(cameraUri)
            cameraTempFile(context).delete()
            scanning = false
            if (found == null) {
                Toast.makeText(context, notFound, Toast.LENGTH_LONG).show()
                return@launch
            }
            fiscalCode = found
            cfAuto = false
            FiscalCode.decode(found)?.let { decoded ->
                if (sex.isBlank()) sex = decoded.sex
                if (birthDate == null) birthDate = decoded.birthDate.toEpochDay()
                if (birthPlaceCode == null) {
                    val place = withContext(Dispatchers.IO) {
                        Places.byCode(context, decoded.placeCode, decoded.birthDate.toEpochDay())
                    }
                    if (place != null) {
                        birthPlace = place.display
                        birthPlaceCode = place.code
                    }
                }
            }
            Toast.makeText(context, readMessage.replace("%s", found), Toast.LENGTH_SHORT).show()
        }
    }

    val canSave = !saving && if (vehicle) vehicleName.isNotBlank() else (firstName.isNotBlank() || lastName.isNotBlank())

    fun save() {
        if (!canSave) return
        saving = true
        fun String.orNull() = trim().ifBlank { null }
        val base = existing ?: Person(name = "", colorIndex = all.size, kind = if (vehicle) KIND_VEHICLE else null)
        val person = if (vehicle) {
            base.copy(name = vehicleName.trim(), plate = plate.orNull()?.uppercase(), avatar = avatar)
        } else {
            base.copy(
                name = "${firstName.trim()} ${lastName.trim()}".trim(),
                avatar = avatar,
                firstName = firstName.orNull(),
                lastName = lastName.orNull(),
                sex = sex.orNull(),
                birthDate = birthDate,
                birthPlace = birthPlace.orNull(),
                birthPlaceCode = if (showCf) birthPlaceCode else null,
                fiscalCode = if (showCf) FiscalCode.normalize(fiscalCode) else existing?.fiscalCode.orEmpty(),
                idNumbers = EntryJson.write(ids.toList()),
                bloodType = bloodType.orNull(),
                allergies = allergies.orNull(),
                medications = medications.orNull(),
                exemptions = exemptions.orNull(),
                doctor = doctor.orNull(),
                doctorPhone = doctorPhone.orNull(),
                emergencyContact = emergencyContact.orNull(),
                emergencyPhone = emergencyPhone.orNull(),
                healthNotes = healthNotes.orNull(),
            )
        }
        vm.savePerson(person) { id ->
            if (existing == null) vm.replaceTop(Screen.PersonDetail(id)) else vm.back()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(
                            when {
                                vehicle && existing == null -> R.string.new_vehicle
                                vehicle -> R.string.edit_vehicle
                                existing == null -> R.string.new_person
                                else -> R.string.edit_person
                            },
                        ),
                    )
                },
                navigationIcon = {
                    IconButton(onClick = vm::back) { Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.cancel)) }
                },
                actions = {
                    TextButton(onClick = ::save, enabled = canSave) { Text(stringResource(R.string.save)) }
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val preview = (existing ?: Person(name = "", colorIndex = all.size, kind = if (vehicle) KIND_VEHICLE else null))
                .copy(name = if (vehicle) vehicleName else "$firstName $lastName".trim().ifBlank { "?" })
            AvatarPicker(preview = preview, vehicle = vehicle, selected = avatar, onSelect = { avatar = it })
            if (vehicle) {
                OutlinedTextField(
                    value = vehicleName,
                    onValueChange = { vehicleName = it },
                    label = { Text(stringResource(R.string.vehicle_name)) },
                    placeholder = { Text(stringResource(R.string.vehicle_name_hint)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = plate,
                    onValueChange = { value -> plate = value.uppercase().filter { it.isLetterOrDigit() }.take(12) },
                    label = { Text(stringResource(R.string.plate)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    modifier = Modifier.fillMaxWidth(),
                )
                return@Column
            }

            OutlinedTextField(
                value = firstName,
                onValueChange = { firstName = it },
                label = { Text(stringResource(R.string.first_name)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = lastName,
                onValueChange = { lastName = it },
                label = { Text(stringResource(R.string.last_name)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.sex), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(end = 4.dp))
                FilterChip(selected = sex == "F", onClick = { sex = if (sex == "F") "" else "F" }, label = { Text(stringResource(R.string.female)) })
                FilterChip(selected = sex == "M", onClick = { sex = if (sex == "M") "" else "M" }, label = { Text(stringResource(R.string.male)) })
            }
            DateField(stringResource(R.string.birth_date), birthDate, { birthDate = it })
            if (showCf) {
                PlaceField(
                    text = birthPlace,
                    birthDate = birthDate,
                    onTextChange = {
                        birthPlace = it
                        birthPlaceCode = null
                    },
                    onSelect = {
                        birthPlace = it.display
                        birthPlaceCode = it.code
                    },
                )
            } else {
                OutlinedTextField(
                    value = birthPlace,
                    onValueChange = { birthPlace = it },
                    label = { Text(stringResource(R.string.birth_place)) },
                    placeholder = { Text(stringResource(R.string.place_hint)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            HorizontalDivider(Modifier.padding(vertical = 4.dp))
            Column {
                Text(stringResource(R.string.id_numbers_title), style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(R.string.id_numbers_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (showCf) {
                FiscalCodeField(
                    value = fiscalCode,
                    computed = computed,
                    isAuto = cfAuto,
                    scanning = scanning,
                    onChange = {
                        fiscalCode = FiscalCode.normalize(it).take(16)
                        cfAuto = false
                    },
                    onUseComputed = {
                        if (computed != null) {
                            fiscalCode = computed
                            cfAuto = true
                        }
                    },
                    onScan = {
                        AppLock.externalActivity = true
                        scanLauncher.launch(cameraUri)
                    },
                )
            }
            ids.forEachIndexed { index, entry ->
                IdNumberField(
                    entry = entry,
                    onChange = { ids[index] = it },
                    onRemove = { ids.removeAt(index) },
                )
            }
            OutlinedButton(onClick = { pickIdType = true }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Outlined.Add, contentDescription = null)
                Text(stringResource(R.string.add_id_number), modifier = Modifier.padding(start = 8.dp))
            }

            HorizontalDivider(Modifier.padding(vertical = 4.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { showHealth = !showHealth }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.health_title), style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(R.string.health_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(if (showHealth) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, contentDescription = null)
            }
            if (showHealth) {
                BloodTypeField(bloodType) { bloodType = it }
                TextArea(stringResource(R.string.allergies), allergies) { allergies = it }
                TextArea(stringResource(R.string.medications_edit), medications) { medications = it }
                TextArea(stringResource(R.string.exemptions), exemptions, placeholder = stringResource(R.string.exemptions_hint)) { exemptions = it }
                OutlinedTextField(
                    value = doctor,
                    onValueChange = { doctor = it },
                    label = { Text(stringResource(R.string.doctor_edit)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth(),
                )
                PhoneField(stringResource(R.string.doctor_phone), doctorPhone) { doctorPhone = it }
                OutlinedTextField(
                    value = emergencyContact,
                    onValueChange = { emergencyContact = it },
                    label = { Text(stringResource(R.string.emergency_contact)) },
                    placeholder = { Text(stringResource(R.string.emergency_hint)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth(),
                )
                PhoneField(stringResource(R.string.emergency_phone), emergencyPhone) { emergencyPhone = it }
                TextArea(stringResource(R.string.health_notes), healthNotes) { healthNotes = it }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (pickIdType) {
        IdTypePickerDialog(
            home = home,
            onDismiss = { pickIdType = false },
            onPick = { code ->
                pickIdType = false
                if (code == "IT_CF") showCf = true else ids += Entry(code, "", "")
            },
        )
    }
}

@Composable
private fun IdNumberField(entry: Entry, onChange: (Entry) -> Unit, onRemove: () -> Unit) {
    val type = IdCatalog.byCode(entry.type)
    val check = IdCatalog.check(entry.type, entry.value)
    val bad = check == IdValidators.BAD_FORMAT || check == IdValidators.BAD_CHECKSUM
    val message = idCheckMessage(check)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (type == null) {
            OutlinedTextField(
                value = entry.label,
                onValueChange = { onChange(entry.copy(label = it)) },
                label = { Text(stringResource(R.string.id_custom_label)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        OutlinedTextField(
            value = entry.value,
            onValueChange = { onChange(entry.copy(value = it.take(40))) },
            label = { Text(idLabel(entry)) },
            placeholder = if (type != null && type.placeholder.isNotBlank()) {
                { Text(type.placeholder) }
            } else {
                null
            },
            singleLine = true,
            isError = bad && entry.value.length >= 4,
            textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Monospace),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
            supportingText = if (message != null && entry.value.length >= 4) {
                { Text(message) }
            } else {
                null
            },
            trailingIcon = {
                IconButton(onClick = onRemove) { Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.remove)) }
            },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun IdTypePickerDialog(home: String, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    var query by remember { mutableStateOf("") }
    val sorted = remember(home) { IdCatalog.sortedFor(home) }
    val filtered = remember(query, sorted) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) sorted else sorted.filter { it.name.lowercase().contains(q) || Countries.name(it.country).lowercase().contains(q) }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.choose_type)) },
        text = {
            Column {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text(stringResource(R.string.search)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                LazyColumn(Modifier.heightIn(max = 380.dp)) {
                    items(filtered, key = { it.code }) { type ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onPick(type.code) }
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(Countries.flag(type.country), style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(type.name, style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    Countries.name(type.country),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    item(key = "custom") {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onPick(IdCatalog.CUSTOM) }
                                .padding(horizontal = 8.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null)
                            Spacer(Modifier.width(12.dp))
                            Text(stringResource(R.string.id_custom), style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun FiscalCodeField(
    value: String,
    computed: String?,
    isAuto: Boolean,
    scanning: Boolean,
    onChange: (String) -> Unit,
    onUseComputed: () -> Unit,
    onScan: () -> Unit,
) {
    val invalid = value.length == 16 && !FiscalCode.isValid(value)
    val mismatch = !isAuto && computed != null && value.length == 16 && !FiscalCode.matches(value, computed)
    val omocodia = !isAuto && computed != null && value.length == 16 && value != computed && FiscalCode.matches(value, computed)

    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text("${Countries.flag("IT")} " + stringResource(R.string.fiscal_code)) },
        singleLine = true,
        isError = invalid,
        textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Monospace),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
        trailingIcon = {
            Row {
                if (computed != null && value != computed) {
                    IconButton(onClick = onUseComputed) {
                        Icon(Icons.Outlined.Calculate, contentDescription = stringResource(R.string.cf_use_computed))
                    }
                }
                IconButton(onClick = onScan, enabled = !scanning) {
                    Icon(Icons.Outlined.QrCodeScanner, contentDescription = stringResource(R.string.cf_scan))
                }
            }
        },
        supportingText = {
            val text = when {
                scanning -> stringResource(R.string.cf_scanning)
                invalid -> stringResource(R.string.cf_invalid)
                mismatch -> stringResource(R.string.cf_mismatch, computed.orEmpty())
                omocodia -> stringResource(R.string.cf_omocodia)
                isAuto -> stringResource(R.string.cf_auto)
                value.isBlank() && computed == null -> stringResource(R.string.cf_hint)
                else -> null
            }
            if (text != null) {
                Text(text, color = if (mismatch) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        modifier = Modifier.fillMaxWidth(),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlaceField(
    text: String,
    birthDate: Long?,
    onTextChange: (String) -> Unit,
    onSelect: (Place) -> Unit,
) {
    val context = LocalContext.current
    var expanded by remember { mutableStateOf(false) }
    val suggestions = remember(text, birthDate) {
        if (text.length >= 2) runCatching { Places.search(context, text, birthDate) }.getOrDefault(emptyList()) else emptyList()
    }
    val show = expanded && suggestions.isNotEmpty() && suggestions.none { it.display == text }
    ExposedDropdownMenuBox(expanded = show, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = text,
            onValueChange = {
                onTextChange(it)
                expanded = true
            },
            label = { Text(stringResource(R.string.birth_place)) },
            placeholder = { Text(stringResource(R.string.place_hint_it)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryEditable)
                .fillMaxWidth(),
        )
        ExposedDropdownMenu(expanded = show, onDismissRequest = { expanded = false }) {
            suggestions.forEach { place ->
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(if (place.isForeign) stringResource(R.string.place_abroad, place.name) else place.display)
                            if (!place.isCurrent) {
                                Text(
                                    stringResource(R.string.place_former),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    },
                    onClick = {
                        onSelect(place)
                        expanded = false
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BloodTypeField(value: String, onChange: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val notSpecified = stringResource(R.string.not_specified)
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = value.ifBlank { notSpecified },
            onValueChange = {},
            readOnly = true,
            label = { Text(stringResource(R.string.blood_type)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth(),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            BloodTypes.forEach { type ->
                DropdownMenuItem(
                    text = { Text(type.ifBlank { notSpecified }) },
                    onClick = {
                        onChange(type)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
private fun TextArea(label: String, value: String, placeholder: String? = null, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        placeholder = if (placeholder != null) {
            { Text(placeholder) }
        } else {
            null
        },
        minLines = 1,
        maxLines = 4,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun PhoneField(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { v -> onChange(v.filter { it.isDigit() || it in "+ " }) },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
        modifier = Modifier.fillMaxWidth(),
    )
}
