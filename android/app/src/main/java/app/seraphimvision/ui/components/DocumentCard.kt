package app.seraphimvision.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.seraphimvision.R
import app.seraphimvision.data.PdfDocument
import app.seraphimvision.data.formatSize
import app.seraphimvision.ui.theme.Axm
import app.seraphimvision.ui.theme.sourceAccent

@Composable
fun sourceLabel(source: String): String = when (source) {
    "archive" -> stringResource(R.string.source_archive)
    "arxiv" -> stringResource(R.string.source_arxiv)
    else -> stringResource(R.string.source_web)
}

/** Tarjeta de resultado: fuente, título, autores/año, extracto, dominio y tamaño. */
@Composable
fun DocumentCard(
    document: PdfDocument,
    isSaved: Boolean,
    onToggleSave: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailingNote: String? = null,
) {
    val accent = sourceAccent(document.source)
    PixelFrame(modifier = modifier.fillMaxWidth(), accent = accent.copy(alpha = 0.7f), onClick = onClick, contentPadding = 12.dp) {
        Row(verticalAlignment = Alignment.Top) {
            Icon(Icons.Filled.PictureAsPdf, contentDescription = null, tint = accent, modifier = Modifier.size(28.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SourceTag(sourceLabel(document.source), accent)
                Text(
                    document.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = Axm.Text,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                if (document.details.isNotBlank()) {
                    Text(document.details, style = MaterialTheme.typography.bodySmall, color = Axm.Violet, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                if (document.snippet.isNotBlank()) {
                    Text(document.snippet, style = MaterialTheme.typography.bodySmall, color = Axm.TextMuted, maxLines = 3, overflow = TextOverflow.Ellipsis)
                }
                val meta = listOf(document.domain, formatSize(document.sizeBytes), trailingNote.orEmpty()).filter { it.isNotBlank() }
                if (meta.isNotEmpty()) {
                    Text(meta.joinToString(" · "), style = MaterialTheme.typography.labelSmall, color = Axm.Trace, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            IconButton(onClick = onToggleSave) {
                Icon(
                    if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                    contentDescription = stringResource(if (isSaved) R.string.unsave else R.string.save),
                    tint = if (isSaved) Axm.GoldButton else Axm.TextMuted,
                )
            }
        }
    }
}
