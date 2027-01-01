package app.familydocs.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import app.familydocs.security.AppLock
import app.familydocs.ui.screens.CardEditScreen
import app.familydocs.ui.screens.CardShowScreen
import app.familydocs.ui.screens.CardsScreen
import app.familydocs.ui.screens.DocumentDetailScreen
import app.familydocs.ui.screens.DocumentEditScreen
import app.familydocs.ui.screens.HomeScreen
import app.familydocs.ui.screens.LockScreen
import app.familydocs.ui.screens.PdfViewerScreen
import app.familydocs.ui.screens.PersonDetailScreen
import app.familydocs.ui.screens.PersonEditScreen
import app.familydocs.ui.screens.PhotoViewerScreen
import app.familydocs.ui.screens.SettingsScreen
import app.familydocs.ui.screens.TravelScreen
import app.familydocs.util.findActivity

@Composable
fun AppRoot(
    canAuthenticate: () -> Boolean,
    onUnlockRequest: () -> Unit,
) {
    val vm: AppViewModel = viewModel()
    var canAuth by remember { mutableStateOf(canAuthenticate()) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { canAuth = canAuthenticate() }

    val locked = !AppLock.unlocked

    Box(Modifier.fillMaxSize()) {
        // Il contenuto viene creato solo dopo il primo sblocco; dopo, quando l'app si
        // richiude, resta sotto la schermata di blocco così non si perdono i moduli aperti.
        if (AppLock.everUnlocked) {
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (locked) Modifier.clearAndSetSemantics { } else Modifier),
                color = MaterialTheme.colorScheme.background,
            ) {
                BackHandler(enabled = !locked && vm.backStack.size > 1) { vm.back() }
                val screen = vm.backStack.last()
                key(vm.backStack.size, screen) {
                    when (screen) {
                        Screen.Home -> HomeScreen(vm)
                        is Screen.PersonDetail -> PersonDetailScreen(vm, screen.personId)
                        is Screen.PersonEdit -> PersonEditScreen(vm, screen.personId, screen.vehicle)
                        is Screen.DocumentDetail -> DocumentDetailScreen(vm, screen.documentId)
                        is Screen.DocumentEdit -> DocumentEditScreen(vm, screen.documentId, screen.personId, screen.renewOf)
                        Screen.Cards -> CardsScreen(vm)
                        is Screen.CardShow -> CardShowScreen(vm, screen.cardId)
                        is Screen.CardEdit -> CardEditScreen(vm, screen.cardId)
                        Screen.Settings -> SettingsScreen(vm)
                        is Screen.PhotoViewer -> PhotoViewerScreen(vm, screen.photos, screen.start)
                        Screen.Travel -> TravelScreen(vm)
                        is Screen.PdfViewer -> PdfViewerScreen(vm, screen.file, screen.title)
                        is Screen.Share -> app.familydocs.ui.screens.ShareScreen(vm, screen.preselected, screen.focusPerson)
                    }
                }
            }
        }
        if (locked) {
            LockScreen(canAuthenticate = canAuth, onUnlock = onUnlockRequest)
            if (AppLock.everUnlocked) {
                // Le finestre di dialogo aperte (es. quella per oscurare un documento) stanno sopra questa
                // schermata: una finestra nuova, aggiunta per ultima, copre anche quelle.
                val activity = LocalContext.current.findActivity()
                Dialog(
                    onDismissRequest = { activity?.moveTaskToBack(true) },
                    properties = DialogProperties(
                        dismissOnClickOutside = false,
                        usePlatformDefaultWidth = false,
                        decorFitsSystemWindows = false,
                    ),
                ) {
                    LockScreen(canAuthenticate = canAuth, onUnlock = onUnlockRequest)
                }
            }
        }
    }
}
