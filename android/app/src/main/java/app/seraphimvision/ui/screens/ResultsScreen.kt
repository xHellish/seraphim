package app.seraphimvision.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.seraphimvision.R
import app.seraphimvision.data.PdfDocument
import app.seraphimvision.ui.SearchViewModel
import app.seraphimvision.ui.components.CenteredMessage
import app.seraphimvision.ui.components.DocumentCard
import app.seraphimvision.ui.components.PixelButton
import app.seraphimvision.ui.components.SearchField
import app.seraphimvision.ui.components.SearchFilters
import app.seraphimvision.ui.components.SvTopBar
import app.seraphimvision.ui.components.uiErrorText
import app.seraphimvision.ui.theme.Axm

@Composable
fun ResultsScreen(
    viewModel: SearchViewModel,
    savedUrls: Set<String>,
    onToggleSave: (PdfDocument) -> Unit,
    onOpen: (PdfDocument) -> Unit,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var draft by rememberSaveable(state.query) { mutableStateOf(state.query) }

    Column(Modifier.fillMaxSize()) {
        SvTopBar(stringResource(R.string.results_title), onBack = onBack)
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SearchField(draft, { draft = it }, onSearch = { viewModel.search(draft) })
            SearchFilters(
                type = state.type,
                language = state.language,
                onType = { viewModel.search(draft, type = it) },
                onLanguage = { viewModel.search(draft, language = it) },
            )
        }
        when {
            state.isLoading -> CenteredMessage(stringResource(R.string.searching), loading = true)
            state.results.isEmpty() && state.error != null -> CenteredMessage(uiErrorText(state.error!!), color = Axm.Red) {
                PixelButton(stringResource(R.string.retry), onClick = viewModel::retry, filled = false)
            }
            state.results.isEmpty() -> CenteredMessage(stringResource(R.string.no_results))
            else -> LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(R.string.results_count, state.results.size), color = Axm.Green, style = MaterialTheme.typography.labelMedium)
                        if (state.unresponsive.isNotEmpty()) {
                            Text(stringResource(R.string.engines_down, state.unresponsive.joinToString()), color = Axm.TermWarn, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                items(state.results, key = { it.url }) { document ->
                    DocumentCard(
                        document = document,
                        isSaved = document.url in savedUrls,
                        onToggleSave = { onToggleSave(document) },
                        onClick = { onOpen(document) },
                    )
                }
                item {
                    Column(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        when {
                            state.isLoadingMore -> CircularProgressIndicator(color = Axm.CyanBorder)
                            state.error != null -> {
                                Text(uiErrorText(state.error!!), color = Axm.Red, style = MaterialTheme.typography.bodySmall)
                                PixelButton(stringResource(R.string.retry), onClick = viewModel::retry, filled = false)
                            }
                            state.hasMore -> PixelButton(
                                stringResource(R.string.load_more),
                                onClick = viewModel::loadMore,
                                filled = false,
                                accent = Axm.CyanBorder,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }
}
