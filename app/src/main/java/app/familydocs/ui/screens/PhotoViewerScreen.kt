package app.familydocs.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.familydocs.R
import app.familydocs.ui.AppViewModel

/**
 * Modalità "mostra": foto a tutto schermo con luminosità al massimo.
 * Si scorre tra fronte, retro e altre pagine con un dito; si ingrandisce con due dita
 * o con un doppio tocco (da ingrandita, il dito sposta la foto invece di cambiare pagina).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PhotoViewerScreen(vm: AppViewModel, photos: List<String>, start: Int) {
    val pagerState = rememberPagerState(initialPage = start.coerceIn(0, (photos.size - 1).coerceAtLeast(0))) { photos.size }
    val zoomed = remember { mutableStateMapOf<Int, Boolean>() }

    MaxBrightness()

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = zoomed[pagerState.currentPage] != true,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            ZoomableImage(vm, photos[page]) { zoomed[page] = it }
        }

        IconButton(
            onClick = vm::back,
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(8.dp),
        ) {
            Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.close), tint = Color.White)
        }

        if (photos.size > 1) {
            Row(
                Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(photos.size) { i ->
                    val selected = i == pagerState.currentPage
                    Box(
                        Modifier
                            .size(if (selected) 10.dp else 7.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = if (selected) 1f else 0.45f)),
                    )
                }
            }
            Text(
                "${pagerState.currentPage + 1} / ${photos.size}",
                color = Color.White,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(20.dp),
            )
        }
    }
}

@Composable
private fun ZoomableImage(vm: AppViewModel, photo: String, onZoomChange: (Boolean) -> Unit) {
    ZoomableBitmap(rememberPhoto(vm, photo), stringResource(R.string.photo_cd), onZoomChange = onZoomChange)
}

/** Immagine che si ingrandisce con due dita o con un doppio tocco. */
@Composable
fun ZoomableBitmap(
    bitmap: ImageBitmap?,
    description: String,
    modifier: Modifier = Modifier,
    onZoomChange: (Boolean) -> Unit = {},
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    fun update(newScale: Float, newOffset: Offset) {
        val wasZoomed = scale > 1f
        scale = newScale
        offset = if (newScale <= 1f) Offset.Zero else newOffset
        if (wasZoomed != (scale > 1f)) onZoomChange(scale > 1f)
    }

    Box(
        modifier
            .fillMaxSize()
            .clipToBounds()
            .pointerInput(Unit) {
                detectTapGestures(onDoubleTap = { update(if (scale > 1f) 1f else 2.5f, Offset.Zero) })
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val fingers = event.changes.count { it.pressed }
                        // Con un dito e senza zoom il gesto resta al pager (cambio pagina).
                        if (fingers >= 2 || scale > 1f) {
                            val zoom = event.calculateZoom()
                            val pan = event.calculatePan()
                            update((scale * zoom).coerceIn(1f, 5f), offset + pan)
                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = description,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offset.x,
                        translationY = offset.y,
                    ),
            )
        } else {
            CircularProgressIndicator(color = Color.White)
        }
    }
}
