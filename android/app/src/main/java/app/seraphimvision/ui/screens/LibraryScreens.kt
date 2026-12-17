package app.seraphimvision.ui.screens

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.seraphimvision.R
import app.seraphimvision.data.HistoryOpened
import app.seraphimvision.data.HistorySearch
import app.seraphimvision.data.PdfDocument
import app.seraphimvision.ui.components.CenteredMessage
import app.seraphimvision.ui.components.DocumentCard
import app.seraphimvision.ui.components.PixelFrame
import app.seraphimvision.ui.components.SvTopBar
import app.seraphimvision.ui.components.textTypeLabel
import app.seraphimvision.ui.theme.Axm

@Composable
fun SavedScreen(saved: List<PdfDocument>, onToggleSave: (PdfDocument) -> Unit, onOpen: (PdfDocument) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        SvTopBar(stringResource(R.string.nav_saved))
        if (saved.isEmpty()) {
            CenteredMessage(stringResource(R.string.saved_empty))
            return@Column
        }
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(saved, key = { it.url }) { document ->
                DocumentCard(document, isSaved = true, onToggleSave = { onToggleSave(document) }, onClick = { onOpen(document) })
            }
        }
    }
}

@Composable
fun HistoryScreen(
    searches: List<HistorySearch>,
    opened: List<HistoryOpened>,
    savedUrls: Set<String>,
    onSearch: (HistorySearch) -> Unit,
    onOpen: (PdfDocument) -> Unit,
    onToggleSave: (PdfDocument) -> Unit,
    onClear: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        SvTopBar(stringResource(R.string.nav_history)) {
            if (searches.isNotEmpty() || opened.isNotEmpty()) {
                TextButton(onClick = onClear) { Text(stringResource(R.string.clear).uppercase(), color = Axm.Red) }
            }
        }
        if (searches.isEmpty() && opened.isEmpty()) {
            CenteredMessage(stringResource(R.string.history_empty))
            return@Column
        }
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (searches.isNotEmpty()) {
                item { SectionTitle(stringResource(R.string.history_searches)) }
                items(searches, key = { "s:${it.query}:${it.type}" }) { search ->
                    PixelFrame(Modifier.fillMaxWidth(), accent = Axm.Dots, onClick = { onSearch(search) }, contentPadding = 12.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.History, contentDescription = null, tint = Axm.Violet, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(search.query, color = Axm.Text, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            Text("${textTypeLabel(search.type)} · ${relative(search.time)}", color = Axm.TextMuted, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
            if (opened.isNotEmpty()) {
                item { SectionTitle(stringResource(R.string.history_opened)) }
                items(opened, key = { "o:${it.document.url}" }) { entry ->
                    DocumentCard(
                        entry.document,
                        isSaved = entry.document.url in savedUrls,
                        onToggleSave = { onToggleSave(entry.document) },
                        onClick = { onOpen(entry.document) },
                        trailingNote = relative(entry.time),
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text.uppercase(), color = Axm.Violet, style = MaterialTheme.typography.labelMedium)
}

private fun relative(time: Long): String =
    DateUtils.getRelativeTimeSpanString(time, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS).toString()
