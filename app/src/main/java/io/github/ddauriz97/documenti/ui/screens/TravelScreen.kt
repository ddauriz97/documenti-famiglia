package io.github.ddauriz97.documenti.ui.screens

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.ddauriz97.documenti.data.DocType
import io.github.ddauriz97.documenti.data.Document
import io.github.ddauriz97.documenti.data.Person
import io.github.ddauriz97.documenti.data.docType
import io.github.ddauriz97.documenti.data.isArchived
import io.github.ddauriz97.documenti.data.isVehicle
import io.github.ddauriz97.documenti.data.title
import io.github.ddauriz97.documenti.ui.AppViewModel
import io.github.ddauriz97.documenti.ui.Screen
import io.github.ddauriz97.documenti.util.Dates
import java.time.LocalDate

private enum class TravelStatus { OK, WARNING, PROBLEM }

private data class TravelResult(val person: Person, val status: TravelStatus, val message: String, val document: Document?)

/**
 * Controllo dei documenti prima di un viaggio: per ogni persona dice se il documento
 * giusto è valido fino al rientro (e, fuori dall'UE, per altri 6 mesi).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TravelScreen(vm: AppViewModel) {
    val persons by vm.persons.collectAsStateWithLifecycle()
    val documents by vm.documents.collectAsStateWithLifecycle()
    val people = persons.orEmpty().filter { !it.isVehicle }
    var returnDate by rememberSaveable { mutableStateOf<Long?>(null) }
    var outsideEu by rememberSaveable { mutableStateOf(false) }
    val excluded = remember { mutableStateListOf<Long>() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Controllo viaggio") },
                navigationIcon = {
                    IconButton(onClick = vm::back) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Indietro")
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                "Indica quando torni e dove vai: ti dico se i documenti di chi parte sono validi.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            DateField("Data di rientro", returnDate, { returnDate = it })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = !outsideEu, onClick = { outsideEu = false }, label = { Text("Unione Europea") })
                FilterChip(selected = outsideEu, onClick = { outsideEu = true }, label = { Text("Fuori dall'UE") })
            }
            if (people.isNotEmpty()) {
                SectionTitle("Chi parte")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        people.chunked(3).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                row.forEach { p ->
                                    FilterChip(
                                        selected = p.id !in excluded,
                                        onClick = { if (p.id in excluded) excluded.remove(p.id) else excluded.add(p.id) },
                                        label = { Text(p.firstName ?: p.name) },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            val date = returnDate
            if (date == null) {
                Text(
                    "Scegli la data di rientro per vedere il risultato.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                SectionTitle("Risultato")
                val active = documents.orEmpty().filter { !it.isArchived }
                people.filter { it.id !in excluded }.forEach { person ->
                    val result = check(person, active.filter { it.personId == person.id }, date, outsideEu)
                    ResultCard(result) { result.document?.let { vm.navigate(Screen.DocumentDetail(it.id)) } }
                }
            }

            Spacer(Modifier.height(4.dp))
            Text(
                if (outsideEu) {
                    "Fuori dall'UE serve di solito il passaporto, e molti Paesi chiedono che sia valido per almeno " +
                        "6 mesi dopo il rientro; alcuni chiedono anche il visto. I requisiti cambiano da Paese a Paese: " +
                        "controllali sempre su viaggiaresicuri.it prima di partire."
                } else {
                    "Nell'Unione Europea bastano carta d'identità valida per l'espatrio o passaporto. Per i minori " +
                        "possono servire documenti in più (per esempio la dichiarazione di accompagno). " +
                        "Controlla sempre su viaggiaresicuri.it."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

private fun check(person: Person, docs: List<Document>, returnDay: Long, outsideEu: Boolean): TravelResult {
    val passports = docs.filter { it.docType == DocType.PASSAPORTO }
    val valid = if (outsideEu) passports else docs.filter { it.docType == DocType.CARTA_IDENTITA } + passports
    if (valid.isEmpty()) {
        val missing = if (outsideEu) "Manca il passaporto" else "Manca un documento per l'espatrio (carta d'identità o passaporto)"
        return TravelResult(person, TravelStatus.PROBLEM, missing, null)
    }
    val best = valid.maxByOrNull { it.expiryDate ?: Long.MAX_VALUE }!!
    val expiry = best.expiryDate
        ?: return TravelResult(person, TravelStatus.WARNING, "${best.title()}: scadenza non inserita, controllala", best)
    val sixMonthsAfter = LocalDate.ofEpochDay(returnDay).plusMonths(6).toEpochDay()
    return when {
        expiry < returnDay -> TravelResult(
            person, TravelStatus.PROBLEM,
            "${best.title()} scade il ${Dates.format(expiry)}, prima del rientro", best,
        )
        outsideEu && expiry < sixMonthsAfter -> TravelResult(
            person, TravelStatus.WARNING,
            "Passaporto valido fino al ${Dates.format(expiry)}: meno di 6 mesi dopo il rientro, molti Paesi non lo accettano",
            best,
        )
        else -> TravelResult(person, TravelStatus.OK, "${best.title()} valido fino al ${Dates.format(expiry)}", best)
    }
}

@Composable
private fun ResultCard(result: TravelResult, onClick: () -> Unit) {
    val (container, content, icon) = when (result.status) {
        TravelStatus.OK -> Triple(MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer, Icons.Outlined.CheckCircle)
        TravelStatus.WARNING -> Triple(MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer, Icons.Outlined.Warning)
        TravelStatus.PROBLEM -> Triple(MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer, Icons.Outlined.ErrorOutline)
    }
    StatusCard(result.person.name, result.message, container, content, icon, if (result.document != null) onClick else null)
}

@Composable
private fun StatusCard(title: String, text: String, container: Color, content: Color, icon: ImageVector, onClick: (() -> Unit)?) {
    val colors = CardDefaults.cardColors(containerColor = container, contentColor = content)
    val body: @Composable () -> Unit = {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(28.dp))
            Spacer(Modifier.width(14.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(text, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
    if (onClick != null) {
        Card(onClick = onClick, modifier = Modifier.fillMaxWidth(), colors = colors) { body() }
    } else {
        Card(modifier = Modifier.fillMaxWidth(), colors = colors) { body() }
    }
}
