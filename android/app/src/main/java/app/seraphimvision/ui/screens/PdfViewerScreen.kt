package app.seraphimvision.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.seraphimvision.R
import app.seraphimvision.ui.PdfEvent
import app.seraphimvision.ui.PdfState
import app.seraphimvision.ui.PdfViewModel
import app.seraphimvision.ui.components.CenteredMessage
import app.seraphimvision.ui.components.PixelButton
import app.seraphimvision.ui.components.SvTopBar
import app.seraphimvision.ui.components.uiErrorText
import app.seraphimvision.ui.theme.Axm

@Composable
fun PdfViewerScreen(
    viewModel: PdfViewModel,
    isSaved: Boolean,
    onToggleSave: () -> Unit,
    onAudiobook: () -> Unit,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val isDownloading by viewModel.isDownloading.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    val downloadedText = stringResource(R.string.downloaded, "%s")
    val failedText = stringResource(R.string.download_failed, "%s")
    val networkText = stringResource(R.string.error_network)

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            val message = when (event) {
                is PdfEvent.Downloaded -> downloadedText.format(event.name)
                is PdfEvent.DownloadFailed -> failedText.format(
                    when (val e = event.error) {
                        is app.seraphimvision.ui.UiError.Server -> e.message
                        app.seraphimvision.ui.UiError.Network -> networkText
                        is app.seraphimvision.ui.UiError.Other -> e.message
                    }
                )
            }
            snackbar.showSnackbar(message)
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            SvTopBar(viewModel.document.title, onBack = onBack) {
                IconButton(onClick = onToggleSave) {
                    Icon(
                        if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                        contentDescription = stringResource(if (isSaved) R.string.unsave else R.string.save),
                        tint = if (isSaved) Axm.GoldButton else Axm.CyanBorder,
                    )
                }
                IconButton(onClick = {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(viewModel.document.url)))
                }) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = stringResource(R.string.open_in_browser))
                }
            }
            Box(Modifier.weight(1f)) {
                when (val current = state) {
                    PdfState.Loading -> CenteredMessage(stringResource(R.string.opening_pdf), loading = true)
                    is PdfState.Failed -> CenteredMessage(uiErrorText(current.error), color = Axm.Red) {
                        PixelButton(stringResource(R.string.retry), onClick = viewModel::load, filled = false)
                    }
                    is PdfState.Ready -> PdfPages(viewModel, current)
                }
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(Axm.BgTop)
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                PixelButton(
                    stringResource(R.string.download),
                    onClick = viewModel::download,
                    icon = Icons.Filled.Download,
                    accent = Axm.CyanBorder,
                    filled = false,
                    enabled = !isDownloading,
                    modifier = Modifier.weight(1f),
                )
                PixelButton(
                    stringResource(R.string.audiobook),
                    onClick = onAudiobook,
                    icon = Icons.Filled.Headphones,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = 88.dp))
    }
}

@Composable
private fun PdfPages(viewModel: PdfViewModel, state: PdfState.Ready) {
    val listState = rememberLazyListState()
    val currentPage by remember { derivedStateOf { listState.firstVisibleItemIndex + 1 } }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val widthPx = with(LocalDensity.current) { (maxWidth - 24.dp).roundToPx() }.coerceAtLeast(1)
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(state.pageCount) { index ->
                var bitmap by remember(index, widthPx) { mutableStateOf<Bitmap?>(null) }
                LaunchedEffect(index, widthPx) { bitmap = viewModel.renderPage(index, widthPx) }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f / state.pageAspect[index])
                        .background(Color.White)
                ) {
                    bitmap?.let {
                        Image(it.asImageBitmap(), contentDescription = null, contentScale = ContentScale.FillWidth, modifier = Modifier.fillMaxSize())
                    }
                }
            }
        }
        Text(
            stringResource(R.string.page_of, currentPage, state.pageCount),
            color = Axm.Text,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(20.dp)
                .background(Axm.Face.copy(alpha = 0.85f))
                .padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}
