package app.seraphimvision.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import app.seraphimvision.R
import app.seraphimvision.data.TextLanguage
import app.seraphimvision.data.TextType
import app.seraphimvision.ui.theme.Axm

@Composable
fun SearchField(value: String, onValueChange: (String) -> Unit, onSearch: () -> Unit, modifier: Modifier = Modifier) {
    PixelFrame(modifier = modifier.fillMaxWidth(), accent = Axm.CyanBorder, contentPadding = 12.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Search, contentDescription = null, tint = Axm.CyanBorder, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Box(Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    Text(stringResource(R.string.search_hint), color = Axm.TextMuted, style = MaterialTheme.typography.bodyLarge)
                }
                BasicTextField(
                    value = value,
                    onValueChange = { onValueChange(it.take(200)) },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = Axm.Text),
                    cursorBrush = SolidColor(Axm.CyanBorder),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (value.isNotEmpty()) {
                Icon(
                    Icons.Filled.Close,
                    contentDescription = null,
                    tint = Axm.TextMuted,
                    modifier = Modifier.size(20.dp).clickable { onValueChange("") },
                )
            }
        }
    }
}

@Composable
fun textTypeLabel(type: TextType): String = stringResource(
    when (type) {
        TextType.ALL -> R.string.type_all
        TextType.BOOKS -> R.string.type_books
        TextType.PAPERS -> R.string.type_papers
        TextType.WEB -> R.string.type_web
    }
)

@Composable
fun textLanguageLabel(language: TextLanguage): String = stringResource(
    when (language) {
        TextLanguage.ANY -> R.string.text_lang_any
        TextLanguage.EN -> R.string.text_lang_en
        TextLanguage.ES -> R.string.text_lang_es
        TextLanguage.FR -> R.string.text_lang_fr
        TextLanguage.DE -> R.string.text_lang_de
        TextLanguage.PT -> R.string.text_lang_pt
        TextLanguage.IT -> R.string.text_lang_it
    }
)

/** Pestañas Todo / Libros / Papers / Web y filtro de idioma de los textos. */
@Composable
fun SearchFilters(
    type: TextType,
    language: TextLanguage,
    onType: (TextType) -> Unit,
    onLanguage: (TextLanguage) -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextType.entries.forEach { PixelChip(textTypeLabel(it), selected = it == type, onClick = { onType(it) }) }
        Box {
            PixelFrame(accent = Axm.Violet, onClick = { menuOpen = true }, contentPadding = 8.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(textLanguageLabel(language), color = Axm.Violet, style = MaterialTheme.typography.labelMedium)
                    Icon(Icons.Filled.ArrowDropDown, contentDescription = stringResource(R.string.text_language), tint = Axm.Violet, modifier = Modifier.size(16.dp))
                }
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                TextLanguage.entries.forEach {
                    DropdownMenuItem(
                        text = { Text(textLanguageLabel(it), color = if (it == language) Axm.CyanBorder else Axm.Text) },
                        onClick = { menuOpen = false; onLanguage(it) },
                    )
                }
            }
        }
    }
}
