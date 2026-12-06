package io.github.ddauriz97.documenti.ui.screens

import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.ddauriz97.documenti.R
import androidx.compose.ui.res.stringResource
import io.github.ddauriz97.documenti.ui.AppViewModel
import io.github.ddauriz97.documenti.util.PdfPages
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private class OpenedPdf(val descriptor: ParcelFileDescriptor, val renderer: PdfRenderer, val ratios: List<Float>)

/** Mostra un PDF allegato: viene decifrato in una cartella temporanea, cancellata all'uscita. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfViewerScreen(vm: AppViewModel, file: String, title: String) {
    var opened by remember { mutableStateOf<OpenedPdf?>(null) }
    var failed by remember { mutableStateOf(false) }
    val mutex = remember { Mutex() }

    LaunchedEffect(file) {
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val temp = vm.decryptPdfForViewing(file) ?: error("File mancante")
                val fd = ParcelFileDescriptor.open(temp, ParcelFileDescriptor.MODE_READ_ONLY)
                val renderer = PdfRenderer(fd)
                val ratios = (0 until renderer.pageCount).map { i ->
                    renderer.openPage(i).use { p -> p.width.toFloat() / p.height.coerceAtLeast(1) }
                }
                OpenedPdf(fd, renderer, ratios)
            }.getOrNull()
        }
        if (result == null) failed = true else opened = result
    }

    DisposableEffect(file) {
        onDispose {
            opened?.let {
                runCatching { it.renderer.close() }
                runCatching { it.descriptor.close() }
            }
            vm.clearViewerCache()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = vm::back) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
            )
        },
    ) { padding ->
        val pdf = opened
        when {
            failed -> Box(
                Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(R.string.pdf_open_failed), style = MaterialTheme.typography.bodyLarge)
            }
            pdf == null -> Box(
                Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
            else -> BoxWithConstraints(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            ) {
                val widthPx = constraints.maxWidth.coerceIn(400, 1600)
                LazyColumn(
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(pdf.ratios.size) { index ->
                        val page by produceState<ImageBitmap?>(null, pdf, index) {
                            value = withContext(Dispatchers.IO) {
                                mutex.withLock {
                                    runCatching { PdfPages.renderPage(pdf.renderer, index, widthPx).asImageBitmap() }.getOrNull()
                                }
                            }
                        }
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .aspectRatio(pdf.ratios[index].coerceIn(0.2f, 5f))
                                .background(Color.White),
                            contentAlignment = Alignment.Center,
                        ) {
                            val bitmap = page
                            if (bitmap != null) {
                                Image(
                                    bitmap,
                                    contentDescription = stringResource(R.string.page_n, index + 1),
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                CircularProgressIndicator()
                            }
                        }
                    }
                }
            }
        }
    }
}
