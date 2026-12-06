package io.github.ddauriz97.documenti.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.ddauriz97.documenti.R
import io.github.ddauriz97.documenti.data.DocType
import io.github.ddauriz97.documenti.data.Document
import io.github.ddauriz97.documenti.data.Person
import io.github.ddauriz97.documenti.data.docType
import io.github.ddauriz97.documenti.data.isArchived
import io.github.ddauriz97.documenti.data.isVehicle
import io.github.ddauriz97.documenti.ids.Countries
import io.github.ddauriz97.documenti.settings.AppSettings
import io.github.ddauriz97.documenti.ui.AppViewModel
import io.github.ddauriz97.documenti.ui.Screen
import io.github.ddauriz97.documenti.util.Dates
import java.time.LocalDate

private enum class Destination { DOMESTIC, SCHENGEN, OTHER }

private enum class TravelStatus { OK, WARNING, PROBLEM }

private sealed interface TravelMessage {
    data object MissingPassport : TravelMessage
    data object MissingTravelDoc : TravelMessage
    data object MissingAny : TravelMessage
    data class NoExpiry(val doc: Document) : TravelMessage
    data class ExpiresBefore(val doc: Document, val expiry: Long) : TravelMessage
    data class PassportShort(val expiry: Long, val months: Int) : TravelMessage
    data class Valid(val doc: Document, val expiry: Long) : TravelMessage
}

private data class TravelResult(val person: Person, val status: TravelStatus, val message: TravelMessage, val document: Document?)

/**
 * Controllo dei documenti prima di un viaggio, in base al Paese di residenza:
 * nel proprio Paese basta un documento con foto; nell'area UE/Schengen basta la carta
 * d'identità a chi vive lì, altrimenti serve il passaporto (3 mesi di validità residua);
 * negli altri Paesi serve il passaporto, spesso con 6 mesi di validità residua.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TravelScreen(vm: AppViewModel) {
    val persons by vm.persons.collectAsStateWithLifecycle()
    val documents by vm.documents.collectAsStateWithLifecycle()
    val home by AppSettings.country.collectAsStateWithLifecycle()
    val people = persons.orEmpty().filter { !it.isVehicle }
    val homeInEurope = home in Countries.FREE_MOVEMENT
    var returnDate by rememberSaveable { mutableStateOf<Long?>(null) }
    var destination by rememberSaveable { mutableStateOf(if (homeInEurope) Destination.SCHENGEN else Destination.OTHER) }
    val excluded = remember { mutableStateListOf<Long>() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.travel_check)) },
                navigationIcon = {
                    IconButton(onClick = vm::back) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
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
                stringResource(R.string.travel_intro),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            DateField(stringResource(R.string.return_date), returnDate, { returnDate = it })
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = destination == Destination.DOMESTIC,
                    onClick = { destination = Destination.DOMESTIC },
                    label = { Text("${Countries.flag(home)} " + stringResource(R.string.dest_domestic)) },
                )
                FilterChip(
                    selected = destination == Destination.SCHENGEN,
                    onClick = { destination = Destination.SCHENGEN },
                    label = { Text("🇪🇺 " + stringResource(R.string.dest_schengen)) },
                )
                FilterChip(
                    selected = destination == Destination.OTHER,
                    onClick = { destination = Destination.OTHER },
                    label = { Text("🌍 " + stringResource(R.string.dest_other)) },
                )
            }
            if (people.isNotEmpty()) {
                SectionTitle(stringResource(R.string.who_travels))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    people.forEach { p ->
                        FilterChip(
                            selected = p.id !in excluded,
                            onClick = { if (p.id in excluded) excluded.remove(p.id) else excluded.add(p.id) },
                            label = { Text(p.firstName ?: p.name) },
                        )
                    }
                }
            }

            val date = returnDate
            if (date == null) {
                Text(
                    stringResource(R.string.travel_choose_date),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                SectionTitle(stringResource(R.string.travel_result))
                val active = documents.orEmpty().filter { !it.isArchived }
                people.filter { it.id !in excluded }.forEach { person ->
                    val result = check(person, active.filter { it.personId == person.id }, date, destination, homeInEurope)
                    ResultCard(result) { result.document?.let { vm.navigate(Screen.DocumentDetail(it.id)) } }
                }
            }

            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(
                    when {
                        destination == Destination.DOMESTIC -> R.string.travel_note_domestic
                        destination == Destination.SCHENGEN && homeInEurope -> R.string.travel_note_schengen_free
                        destination == Destination.SCHENGEN -> R.string.travel_note_schengen_visitor
                        else -> R.string.travel_note_other
                    },
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

private fun check(person: Person, docs: List<Document>, returnDay: Long, destination: Destination, homeInEurope: Boolean): TravelResult {
    val passports = docs.filter { it.docType == DocType.PASSAPORTO }
    val ids = docs.filter { it.docType == DocType.CARTA_IDENTITA }
    val (valid, monthsRequired) = when (destination) {
        Destination.DOMESTIC -> (ids + passports + docs.filter { it.docType == DocType.PATENTE }) to 0
        Destination.SCHENGEN -> if (homeInEurope) (ids + passports) to 0 else passports to 3
        Destination.OTHER -> passports to 6
    }
    if (valid.isEmpty()) {
        val message = when {
            destination == Destination.DOMESTIC -> TravelMessage.MissingAny
            destination == Destination.SCHENGEN && homeInEurope -> TravelMessage.MissingTravelDoc
            else -> TravelMessage.MissingPassport
        }
        return TravelResult(person, TravelStatus.PROBLEM, message, null)
    }
    val best = valid.maxByOrNull { it.expiryDate ?: Long.MAX_VALUE }!!
    val expiry = best.expiryDate ?: return TravelResult(person, TravelStatus.WARNING, TravelMessage.NoExpiry(best), best)
    val required = LocalDate.ofEpochDay(returnDay).plusMonths(monthsRequired.toLong()).toEpochDay()
    return when {
        expiry < returnDay -> TravelResult(person, TravelStatus.PROBLEM, TravelMessage.ExpiresBefore(best, expiry), best)
        monthsRequired > 0 && expiry < required ->
            TravelResult(person, TravelStatus.WARNING, TravelMessage.PassportShort(expiry, monthsRequired), best)
        else -> TravelResult(person, TravelStatus.OK, TravelMessage.Valid(best, expiry), best)
    }
}

@Composable
private fun messageText(message: TravelMessage): String = when (message) {
    TravelMessage.MissingPassport -> stringResource(R.string.travel_missing_passport)
    TravelMessage.MissingTravelDoc -> stringResource(R.string.travel_missing_id)
    TravelMessage.MissingAny -> stringResource(R.string.travel_missing_any)
    is TravelMessage.NoExpiry -> stringResource(R.string.travel_no_expiry, docTitle(message.doc))
    is TravelMessage.ExpiresBefore -> stringResource(R.string.travel_expires_before, docTitle(message.doc), Dates.format(message.expiry))
    is TravelMessage.PassportShort -> stringResource(R.string.travel_passport_short, Dates.format(message.expiry), message.months)
    is TravelMessage.Valid -> stringResource(R.string.travel_valid_until, docTitle(message.doc), Dates.format(message.expiry))
}

@Composable
private fun ResultCard(result: TravelResult, onClick: () -> Unit) {
    val (container, content, icon) = when (result.status) {
        TravelStatus.OK -> Triple(MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer, Icons.Outlined.CheckCircle)
        TravelStatus.WARNING -> Triple(MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer, Icons.Outlined.Warning)
        TravelStatus.PROBLEM -> Triple(MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer, Icons.Outlined.ErrorOutline)
    }
    StatusCard(result.person.name, messageText(result.message), container, content, icon, if (result.document != null) onClick else null)
}

@Composable
private fun StatusCard(title: String, text: String, container: Color, content: Color, icon: ImageVector, onClick: (() -> Unit)?) {
    val colors = CardDefaults.cardColors(containerColor = container, contentColor = content)
    val shape = RoundedCornerShape(20.dp)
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
        Card(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = shape, colors = colors) { body() }
    } else {
        Card(modifier = Modifier.fillMaxWidth(), shape = shape, colors = colors) { body() }
    }
}
