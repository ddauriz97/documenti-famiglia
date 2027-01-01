package app.familydocs.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.provider.Settings
import android.util.Size
import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FlashOff
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.familydocs.R
import app.familydocs.cards.CardCodes
import app.familydocs.cards.ScannedCode
import app.familydocs.security.AppLock
import app.familydocs.ui.AppViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.util.concurrent.Executors

/**
 * Inquadra il codice di una tessera e lo legge da solo. Le immagini della fotocamera restano in
 * memoria e non vengono salvate. Senza fotocamera si può usare una foto o scrivere il numero.
 * Una foto scelta dalla galleria si vede intera prima di usarla, e viene passata al modulo
 * per poterla rivedere accanto ai dati.
 */
@Composable
fun CardScanner(
    vm: AppViewModel,
    onFound: (code: ScannedCode, photo: Bitmap?) -> Unit,
    onManual: (photo: Bitmap?) -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    fun cameraAllowed() =
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

    var granted by remember { mutableStateOf(cameraAllowed()) }
    var asked by rememberSaveable { mutableStateOf(false) }
    var cameraFailed by remember { mutableStateOf(false) }
    var camera by remember { mutableStateOf<Camera?>(null) }
    var torch by remember { mutableStateOf(false) }
    var reading by remember { mutableStateOf(false) }
    var photo by remember { mutableStateOf<Bitmap?>(null) }
    var photoCode by remember { mutableStateOf<ScannedCode?>(null) }
    val unreadable = stringResource(R.string.image_unreadable)

    val askCamera = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    LaunchedEffect(Unit) {
        if (!granted && !asked) {
            asked = true
            askCamera.launch(Manifest.permission.CAMERA)
        }
    }
    // Al ritorno dalle impostazioni del telefono il permesso può essere cambiato.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { granted = cameraAllowed() }

    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        reading = true
        scope.launch {
            val opened = vm.openCardPhoto(uri)
            if (opened == null) {
                Toast.makeText(context, unreadable, Toast.LENGTH_LONG).show()
            } else {
                photo = opened
                photoCode = null
                photoCode = vm.readCardCode(opened)
            }
            reading = false
        }
    }
    fun choosePhoto() {
        AppLock.externalActivity = true
        pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    // Con una foto aperta la fotocamera resta spenta: non deve leggere un altro codice nel frattempo.
    if (reading || photo != null) {
        ChosenPhoto(
            photo = photo,
            code = photoCode,
            reading = reading,
            onUse = { onFound(it, photo) },
            onOther = ::choosePhoto,
            onManual = { onManual(photo) },
            onBack = { photo = null },
        )
        return
    }

    BackHandler { onClose() }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        val live = granted && !cameraFailed
        if (live) {
            CameraPreview(
                onReady = { camera = it },
                onError = { cameraFailed = true },
                onFound = {
                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    onFound(it, null)
                },
            )
            Box(
                Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 32.dp)
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .aspectRatio(1.586f)
                    .border(3.dp, Color.White, RoundedCornerShape(20.dp)),
            )
        }

        Row(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.close), tint = Color.White)
            }
            if (live && camera?.cameraInfo?.hasFlashUnit() == true) {
                IconButton(onClick = {
                    torch = !torch
                    camera?.cameraControl?.enableTorch(torch)
                }) {
                    Icon(
                        if (torch) Icons.Outlined.FlashOn else Icons.Outlined.FlashOff,
                        contentDescription = stringResource(if (torch) R.string.card_torch_off else R.string.card_torch_on),
                        tint = Color.White,
                    )
                }
            }
        }

        if (!live) {
            Column(
                Modifier
                    .align(Alignment.Center)
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    stringResource(if (granted) R.string.card_camera_failed else R.string.card_camera_denied),
                    color = Color.White,
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                )
                if (!granted) {
                    Button(onClick = {
                        AppLock.externalActivity = true
                        context.startActivity(
                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
                        )
                    }) { Text(stringResource(R.string.open_settings)) }
                }
            }
        }

        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.6f))
                .navigationBarsPadding()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (live) {
                Text(
                    stringResource(R.string.card_scan_hint),
                    color = Color.White,
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FilledTonalButton(onClick = ::choosePhoto, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.PhotoLibrary, contentDescription = null)
                    Text(stringResource(R.string.card_scan_photo), modifier = Modifier.padding(start = 8.dp))
                }
                FilledTonalButton(onClick = { onManual(null) }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.Keyboard, contentDescription = null)
                    Text(stringResource(R.string.card_scan_manual), modifier = Modifier.padding(start = 8.dp))
                }
            }
        }
    }
}

/** La foto scelta dalla galleria, intera e ingrandibile, con il codice trovato: si conferma o si cambia. */
@Composable
private fun ChosenPhoto(
    photo: Bitmap?,
    code: ScannedCode?,
    reading: Boolean,
    onUse: (ScannedCode) -> Unit,
    onOther: () -> Unit,
    onManual: () -> Unit,
    onBack: () -> Unit,
) {
    val image = remember(photo) { photo?.asImageBitmap() }
    BackHandler { if (!reading) onBack() }
    Column(
        Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        IconButton(
            onClick = onBack,
            enabled = !reading,
            modifier = Modifier
                .statusBarsPadding()
                .padding(8.dp),
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back), tint = Color.White)
        }
        // Una foto nuova riparte non ingrandita.
        key(photo) {
            ZoomableBitmap(image, stringResource(R.string.card_photo_cd), Modifier.weight(1f))
        }
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (reading) LinearProgressIndicator(Modifier.fillMaxWidth().clip(RoundedCornerShape(50)))
            Text(
                when {
                    reading -> stringResource(R.string.card_photo_reading)
                    code != null -> stringResource(R.string.card_photo_found, code.text)
                    else -> stringResource(R.string.card_scan_not_found)
                },
                color = Color.White,
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
            )
            Button(
                onClick = { if (code != null) onUse(code) else onManual() },
                enabled = !reading,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(if (code != null || reading) R.string.card_photo_use else R.string.card_photo_manual)) }
            FilledTonalButton(onClick = onOther, enabled = !reading, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Outlined.PhotoLibrary, contentDescription = null)
                Text(stringResource(R.string.card_photo_other), modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
}

@Composable
private fun CameraPreview(onReady: (Camera) -> Unit, onError: () -> Unit, onFound: (ScannedCode) -> Unit) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val currentOnFound by rememberUpdatedState(onFound)
    val previewView = remember { PreviewView(context) }
    val executor = remember { Executors.newSingleThreadExecutor() }
    var provider by remember { mutableStateOf<ProcessCameraProvider?>(null) }

    LaunchedEffect(owner) {
        try {
            val cameras = ProcessCameraProvider.awaitInstance(context)
            provider = cameras
            val preview = Preview.Builder().build().apply { surfaceProvider = previewView.surfaceProvider }
            val analysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .setResolutionSelector(
                    ResolutionSelector.Builder()
                        .setResolutionStrategy(
                            ResolutionStrategy(Size(1920, 1080), ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER),
                        )
                        .build(),
                )
                .build()
            val mainExecutor = ContextCompat.getMainExecutor(context)
            analysis.setAnalyzer(executor, CodeAnalyzer { code -> mainExecutor.execute { currentOnFound(code) } })
            cameras.unbindAll()
            onReady(cameras.bindToLifecycle(owner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            onError()
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            provider?.unbindAll()
            executor.shutdown()
        }
    }
    AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
}

/**
 * Legge i codici nelle immagini della fotocamera. A ogni immagine prova un modo diverso di guardarla,
 * così la tessera si può tenere come si vuole, e accetta un codice solo se lo legge uguale due volte.
 */
private class CodeAnalyzer(private val onFound: (ScannedCode) -> Unit) : ImageAnalysis.Analyzer {
    private var attempt = 0
    private var last: ScannedCode? = null
    private var done = false

    override fun analyze(image: ImageProxy) {
        image.use {
            if (done) return
            val plane = image.planes[0]
            val bytes = ByteArray(plane.buffer.remaining()).also { plane.buffer.get(it) }
            val square = CardCodes.centerSquare(bytes, image.width, image.height, plane.rowStride)
            // Il verso esatto non conta: i codici si leggono anche capovolti.
            when (val code = CardCodes.read(square, CardCodes.ATTEMPTS[attempt])) {
                null -> attempt = (attempt + 1) % CardCodes.ATTEMPTS.size
                last -> {
                    done = true
                    onFound(code)
                }
                else -> last = code
            }
        }
    }
}
