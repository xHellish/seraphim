package app.seraphimvision.ui.screens

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.geometry.Offset
import androidx.core.os.LocaleListCompat
import app.seraphimvision.R
import app.seraphimvision.data.HistorySearch
import app.seraphimvision.data.TextLanguage
import app.seraphimvision.data.TextType
import app.seraphimvision.ui.components.PixelButton
import app.seraphimvision.ui.components.PixelChip
import app.seraphimvision.ui.components.SearchField
import app.seraphimvision.ui.components.SearchFilters
import app.seraphimvision.ui.theme.Axm
import app.seraphimvision.ui.theme.BitPap

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    recentSearches: List<HistorySearch>,
    onSearch: (String, TextType, TextLanguage) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var type by rememberSaveable { mutableStateOf(TextType.ALL) }
    var language by rememberSaveable { mutableStateOf(TextLanguage.ANY) }
    val submit = { if (query.isNotBlank()) onSearch(query, type, language) }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(4.dp), horizontalArrangement = Arrangement.End) {
            LanguageMenu()
        }
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(24.dp))
            Image(painterResource(R.drawable.logo), contentDescription = null, modifier = Modifier.size(88.dp))
            Spacer(Modifier.height(16.dp))
            Text(
                "SERAPHIM\nVISION",
                textAlign = TextAlign.Center,
                style = TextStyle(
                    fontFamily = BitPap,
                    fontSize = 36.sp,
                    lineHeight = 38.sp,
                    brush = Brush.verticalGradient(listOf(Axm.LogoTop, Color2699)),
                    shadow = Shadow(color = LogoShadow, offset = Offset(4f, 4f)),
                ),
            )
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.tagline), color = Axm.TextMuted, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
            Spacer(Modifier.height(28.dp))
            SearchField(query, { query = it }, onSearch = submit)
            Spacer(Modifier.height(12.dp))
            SearchFilters(type, language, onType = { type = it }, onLanguage = { language = it }, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(20.dp))
            PixelButton(
                stringResource(R.string.search),
                onClick = submit,
                icon = Icons.Filled.Search,
                enabled = query.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            )
            if (recentSearches.isNotEmpty()) {
                Spacer(Modifier.height(28.dp))
                Text(
                    stringResource(R.string.history_searches).uppercase(),
                    color = Axm.Violet,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    recentSearches.take(6).forEach { recent ->
                        PixelChip(recent.query, selected = false, onClick = { onSearch(recent.query, recent.type, recent.language) })
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

private val Color2699 = androidx.compose.ui.graphics.Color(0xFF2699FF)
private val LogoShadow = androidx.compose.ui.graphics.Color(0xFF6B1480)

/** Menú de tres puntos con el idioma de la app (Español / English). */
@Composable
private fun LanguageMenu() {
    var open by remember { mutableStateOf(false) }
    val current = AppCompatDelegate.getApplicationLocales().get(0)?.language
        ?: androidx.compose.ui.platform.LocalConfiguration.current.locales[0].language
    Box {
        IconButton(onClick = { open = true }) {
            Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.more_options), tint = Axm.CyanBorder)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            Text(
                stringResource(R.string.app_language),
                color = Axm.TextMuted,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
            HorizontalDivider(color = Axm.Dots)
            listOf("es" to R.string.lang_es, "en" to R.string.lang_en).forEach { (tag, label) ->
                val selected = current == tag
                DropdownMenuItem(
                    text = { Text(stringResource(label), color = if (selected) Axm.CyanBorder else Axm.Text) },
                    trailingIcon = { if (selected) Icon(Icons.Filled.Check, contentDescription = null, tint = Axm.CyanBorder) },
                    onClick = {
                        open = false
                        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
                    },
                )
            }
        }
    }
}
