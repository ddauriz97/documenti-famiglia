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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.NoteAdd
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.ddauriz97.documenti.data.KIND_VEHICLE
import io.github.ddauriz97.documenti.data.Person
import io.github.ddauriz97.documenti.data.docType
import io.github.ddauriz97.documenti.data.hasHealthInfo
import io.github.ddauriz97.documenti.data.isArchived
import io.github.ddauriz97.documenti.data.isVehicle
import io.github.ddauriz97.documenti.fiscal.FiscalCode
import io.github.ddauriz97.documenti.fiscal.Place
import io.github.ddauriz97.documenti.fiscal.Places
import io.github.ddauriz97.documenti.security.AppLock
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
    var showShare by remember { mutableStateOf(false) }
    var showArchive by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(person.name) },
                navigationIcon = {
                    IconButton(onClick = vm::back) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Indietro")
                    }
                },
                actions = {
                    if (docs.isNotEmpty()) {
                        IconButton(onClick = { showShare = true }) {
                            Icon(Icons.Outlined.Share, contentDescription = "Condividi documenti")
                        }
                    }
                    IconButton(onClick = { vm.navigate(Screen.PersonEdit(person.id, person.isVehicle)) }) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Modifica")
                    }
                    IconButton(onClick = { confirmDelete = true }) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Elimina")
                    }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { vm.navigate(Screen.DocumentEdit(null, person.id)) },
                icon = { Icon(Icons.AutoMirrored.Outlined.NoteAdd, contentDescription = null) },
                text = { Text("Aggiungi documento") },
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
                                if (years == 1) "1 anno" else "$years anni",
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
            item(key = "title") { SectionTitle("Documenti") }
            if (docs.isEmpty()) {
                item(key = "empty") {
                    Text(
                        if (person.isVehicle) {
                            "Nessun documento. Aggiungi assicurazione, bollo, revisione e tagliando per ricevere gli avvisi."
                        } else {
                            "Nessun documento. Aggiungi carta d'identità, tessera sanitaria, patente o passaporto."
                        },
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
                        Text("Archivio: documenti sostituiti (${archived.size})")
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

    if (showShare) {
        ShareDialog(
            vm = vm,
            documents = docs,
            names = mapOf(person.id to person.name),
            preselected = docs.map { it.id }.toSet(),
            onDismiss = { showShare = false },
        )
    }

    if (confirmDelete) {
        ConfirmDialog(
            title = "Eliminare ${person.name}?",
            text = "Verranno eliminati anche tutti i documenti, le foto e gli allegati. L'operazione non si può annullare.",
            confirmLabel = "Elimina",
            onConfirm = {
                vm.back()
                vm.deletePerson(person)
            },
            onDismiss = { confirmDelete = false },
        )
    }
}

@Composable
private fun PersonInfoCard(person: Person) {
    val rows = if (person.isVehicle) {
        listOf(person.plate.orEmpty())
    } else {
        listOf(person.fiscalCode, Dates.format(person.birthDate), person.birthPlace.orEmpty())
    }
    if (rows.all { it.isBlank() }) return
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.padding(vertical = 4.dp)) {
            if (person.isVehicle) {
                InfoRow("Targa", person.plate.orEmpty(), monospace = true)
            } else {
                InfoRow("Codice fiscale", person.fiscalCode, monospace = true)
                InfoRow("Data di nascita", Dates.format(person.birthDate), copyValue = Dates.formatNumeric(person.birthDate))
                InfoRow("Luogo di nascita", person.birthPlace.orEmpty(), copyValue = person.birthPlace?.substringBefore(" (")?.trim())
            }
        }
    }
}

@Composable
private fun HealthCard(person: Person) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.padding(vertical = 4.dp)) {
            Text(
                "Salute ed emergenza",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp),
            )
            InfoRow("Gruppo sanguigno", person.bloodType.orEmpty())
            InfoRow("Allergie", person.allergies.orEmpty())
            InfoRow("Farmaci", person.medications.orEmpty())
            InfoRow("Esenzioni", person.exemptions.orEmpty())
            PhoneRow("Medico di base", person.doctor.orEmpty(), person.doctorPhone.orEmpty())
            PhoneRow("Contatto di emergenza", person.emergencyContact.orEmpty(), person.emergencyPhone.orEmpty())
            InfoRow("Note", person.healthNotes.orEmpty(), copyValue = null)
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
                Icon(Icons.Outlined.Call, contentDescription = "Chiama $label", tint = MaterialTheme.colorScheme.primary)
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
    var sex by rememberSaveable { mutableStateOf(existing?.sex.orEmpty()) }
    var birthDate by rememberSaveable { mutableStateOf(existing?.birthDate) }
    var birthPlace by rememberSaveable { mutableStateOf(existing?.birthPlace.orEmpty()) }
    var birthPlaceCode by rememberSaveable { mutableStateOf(existing?.birthPlaceCode) }
    var fiscalCode by rememberSaveable { mutableStateOf(existing?.fiscalCode.orEmpty()) }
    var cfAuto by rememberSaveable {
        mutableStateOf(
            existing != null && existing.fiscalCode.isNotBlank() && existing.fiscalCode == FiscalCode.compute(
                existing.firstName, existing.lastName, existing.sex,
                existing.birthDate?.let(LocalDate::ofEpochDay), existing.birthPlaceCode,
            ),
        )
    }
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

    val computed = remember(firstName, lastName, sex, birthDate, birthPlaceCode) {
        FiscalCode.compute(firstName, lastName, sex, birthDate?.let(LocalDate::ofEpochDay), birthPlaceCode)
    }
    // Il codice si aggiorna da solo finché non lo modifichi a mano.
    LaunchedEffect(computed) {
        if (computed != null && (fiscalCode.isBlank() || cfAuto)) {
            fiscalCode = computed
            cfAuto = true
        }
    }

    val cameraUri = remember { cameraTempUri(context) }
    val scanLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (!ok) return@rememberLauncherForActivityResult
        scanning = true
        scope.launch {
            val found = vm.readFiscalCode(cameraUri)
            cameraTempFile(context).delete()
            scanning = false
            if (found == null) {
                Toast.makeText(
                    context,
                    "Codice a barre non trovato. Inquadra da vicino il retro della tessera, con buona luce.",
                    Toast.LENGTH_LONG,
                ).show()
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
            Toast.makeText(context, "Codice fiscale letto: $found", Toast.LENGTH_SHORT).show()
        }
    }

    val canSave = !saving && if (vehicle) vehicleName.isNotBlank() else (firstName.isNotBlank() || lastName.isNotBlank())

    fun save() {
        if (!canSave) return
        saving = true
        fun String.orNull() = trim().ifBlank { null }
        val base = existing ?: Person(name = "", colorIndex = all.size, kind = if (vehicle) KIND_VEHICLE else null)
        val person = if (vehicle) {
            base.copy(name = vehicleName.trim(), plate = plate.orNull()?.uppercase())
        } else {
            base.copy(
                name = "${firstName.trim()} ${lastName.trim()}".trim(),
                firstName = firstName.orNull(),
                lastName = lastName.orNull(),
                sex = sex.orNull(),
                birthDate = birthDate,
                birthPlace = birthPlace.orNull(),
                birthPlaceCode = birthPlaceCode,
                fiscalCode = FiscalCode.normalize(fiscalCode),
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
                        when {
                            vehicle && existing == null -> "Nuovo veicolo"
                            vehicle -> "Modifica veicolo"
                            existing == null -> "Nuova persona"
                            else -> "Modifica persona"
                        },
                    )
                },
                navigationIcon = {
                    IconButton(onClick = vm::back) { Icon(Icons.Outlined.Close, contentDescription = "Annulla") }
                },
                actions = {
                    TextButton(onClick = ::save, enabled = canSave) { Text("Salva") }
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
            if (vehicle) {
                OutlinedTextField(
                    value = vehicleName,
                    onValueChange = { vehicleName = it },
                    label = { Text("Nome del veicolo") },
                    placeholder = { Text("Es. Fiat Panda, scooter") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = plate,
                    onValueChange = { value -> plate = value.uppercase().filter { it.isLetterOrDigit() }.take(10) },
                    label = { Text("Targa") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    modifier = Modifier.fillMaxWidth(),
                )
                return@Column
            }

            OutlinedTextField(
                value = firstName,
                onValueChange = { firstName = it },
                label = { Text("Nome") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = lastName,
                onValueChange = { lastName = it },
                label = { Text("Cognome") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Sesso", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(end = 4.dp))
                FilterChip(selected = sex == "F", onClick = { sex = if (sex == "F") "" else "F" }, label = { Text("Femmina") })
                FilterChip(selected = sex == "M", onClick = { sex = if (sex == "M") "" else "M" }, label = { Text("Maschio") })
            }
            DateField("Data di nascita", birthDate, { birthDate = it })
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

            HorizontalDivider(Modifier.padding(vertical = 4.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { showHealth = !showHealth }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Salute ed emergenza", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Gruppo sanguigno, allergie, farmaci, medico, contatto di emergenza",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(if (showHealth) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, contentDescription = null)
            }
            if (showHealth) {
                BloodTypeField(bloodType) { bloodType = it }
                TextArea("Allergie", allergies) { allergies = it }
                TextArea("Farmaci che assume", medications) { medications = it }
                TextArea("Esenzioni", exemptions, placeholder = "Es. codice esenzione E01, invalidità") { exemptions = it }
                OutlinedTextField(
                    value = doctor,
                    onValueChange = { doctor = it },
                    label = { Text("Medico di base o pediatra") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth(),
                )
                PhoneField("Telefono del medico", doctorPhone) { doctorPhone = it }
                OutlinedTextField(
                    value = emergencyContact,
                    onValueChange = { emergencyContact = it },
                    label = { Text("Contatto di emergenza") },
                    placeholder = { Text("Nome e relazione, es. Anna (mamma)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth(),
                )
                PhoneField("Telefono di emergenza", emergencyPhone) { emergencyPhone = it }
                TextArea("Altre note sanitarie", healthNotes) { healthNotes = it }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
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
        label = { Text("Codice fiscale") },
        singleLine = true,
        isError = invalid,
        textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Monospace),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
        trailingIcon = {
            Row {
                if (computed != null && value != computed) {
                    IconButton(onClick = onUseComputed) {
                        Icon(Icons.Outlined.Calculate, contentDescription = "Usa il codice calcolato")
                    }
                }
                IconButton(onClick = onScan, enabled = !scanning) {
                    Icon(Icons.Outlined.QrCodeScanner, contentDescription = "Leggi dal codice a barre della tessera sanitaria")
                }
            }
        },
        supportingText = {
            val text = when {
                scanning -> "Leggo il codice a barre…"
                invalid -> "Il formato o il carattere di controllo non tornano: controlla di averlo scritto bene."
                mismatch -> "Non corrisponde ai dati inseriti (calcolato: $computed). Se è un caso particolare, lascialo così."
                omocodia -> "Codice con omocodia, coerente con i dati inseriti."
                isAuto -> "Calcolato dai dati inseriti. Puoi modificarlo a mano, per esempio in caso di omocodia."
                value.isBlank() && computed == null ->
                    "Si calcola da solo con nome, cognome, sesso, data e luogo di nascita. Oppure leggilo dalla tessera sanitaria."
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
            label = { Text("Luogo di nascita") },
            placeholder = { Text("Comune o Stato estero") },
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
                            Text(place.display)
                            if (!place.isCurrent) {
                                Text(
                                    "comune non più esistente",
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
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = value.ifBlank { "Non indicato" },
            onValueChange = {},
            readOnly = true,
            label = { Text("Gruppo sanguigno") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth(),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            BloodTypes.forEach { type ->
                DropdownMenuItem(
                    text = { Text(type.ifBlank { "Non indicato" }) },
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
