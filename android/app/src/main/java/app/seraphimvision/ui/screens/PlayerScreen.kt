package app.seraphimvision.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.seraphimvision.R
import app.seraphimvision.ui.AudiobookViewModel
import app.seraphimvision.ui.components.CenteredMessage
import app.seraphimvision.ui.components.PixelButton
import app.seraphimvision.ui.components.PixelChip
import app.seraphimvision.ui.components.PixelFrame
import app.seraphimvision.ui.components.SourceTag
import app.seraphimvision.ui.components.SvTopBar
import app.seraphimvision.ui.components.sourceLabel
import app.seraphimvision.ui.components.uiErrorText
import app.seraphimvision.ui.theme.Axm
import app.seraphimvision.ui.theme.sourceAccent

private val SPEEDS = listOf(0.75f, 1f, 1.25f, 1.5f, 2f)

@Composable
fun PlayerScreen(viewModel: AudiobookViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val document = viewModel.document

    Column(Modifier.fillMaxSize()) {
        SvTopBar(stringResource(R.string.player_title), onBack = onBack)
        when {
            state.isPreparing -> CenteredMessage(stringResource(R.string.preparing_audio), loading = true)
            state.error != null -> CenteredMessage(uiErrorText(state.error!!), color = Axm.Red) {
                PixelButton(stringResource(R.string.retry), onClick = viewModel::prepare, filled = false)
            }
            state.noText -> CenteredMessage(stringResource(R.string.no_text))
            state.ttsUnavailable -> CenteredMessage(stringResource(R.string.tts_unavailable), color = Axm.TermWarn)
            else -> Column(
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Portada: logo en un marco con el color de la fuente
                PixelFrame(accent = sourceAccent(document.source), contentPadding = 24.dp) {
                    Image(painterResource(R.drawable.logo), contentDescription = null, modifier = Modifier.size(120.dp))
                }
                Spacer(Modifier.height(16.dp))
                SourceTag(sourceLabel(document.source), sourceAccent(document.source))
                Spacer(Modifier.height(8.dp))
                Text(
                    document.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = Axm.Text,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (document.details.isNotBlank()) {
                    Text(document.details, style = MaterialTheme.typography.bodySmall, color = Axm.Violet, textAlign = TextAlign.Center, maxLines = 1)
                }
                Spacer(Modifier.height(12.dp))

                // Texto que se está leyendo
                PixelFrame(Modifier.fillMaxWidth().weight(1f), accent = Axm.Dots, contentPadding = 14.dp) {
                    Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                        Text(state.chunks[state.index], style = MaterialTheme.typography.bodyMedium, color = Axm.Text)
                    }
                }
                Spacer(Modifier.height(12.dp))

                // Progreso por fragmentos (se mueve al soltar)
                var dragging by remember { mutableStateOf(false) }
                var dragValue by remember { mutableFloatStateOf(0f) }
                val last = (state.chunks.size - 1).coerceAtLeast(1)
                Slider(
                    value = if (dragging) dragValue else state.index.toFloat(),
                    onValueChange = { dragging = true; dragValue = it },
                    onValueChangeFinished = { dragging = false; viewModel.seekTo(dragValue.toInt()) },
                    valueRange = 0f..last.toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = Axm.GoldButton,
                        activeTrackColor = Axm.CyanBorder,
                        inactiveTrackColor = Axm.Dots,
                    ),
                )
                Text(
                    stringResource(R.string.fragment_of, (if (dragging) dragValue.toInt() else state.index) + 1, state.chunks.size),
                    style = MaterialTheme.typography.labelSmall,
                    color = Axm.TextMuted,
                )
                Spacer(Modifier.height(8.dp))

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    IconButton(onClick = viewModel::previous, enabled = state.index > 0) {
                        Icon(Icons.Filled.SkipPrevious, contentDescription = stringResource(R.string.previous), tint = Axm.CyanBorder, modifier = Modifier.size(36.dp))
                    }
                    PixelFrame(accent = Axm.GoldButton, face = Axm.GoldButton, onClick = viewModel::togglePlay, contentPadding = 14.dp) {
                        Icon(
                            if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = stringResource(if (state.isPlaying) R.string.pause else R.string.play),
                            tint = Axm.BgTop,
                            modifier = Modifier.size(36.dp),
                        )
                    }
                    IconButton(onClick = viewModel::next, enabled = state.index < state.chunks.lastIndex) {
                        Icon(Icons.Filled.SkipNext, contentDescription = stringResource(R.string.next), tint = Axm.CyanBorder, modifier = Modifier.size(36.dp))
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.speed), style = MaterialTheme.typography.labelSmall, color = Axm.TextMuted)
                    SPEEDS.forEach { speed ->
                        PixelChip("${speed}x".replace(".0x", "x"), selected = state.speed == speed, onClick = { viewModel.setSpeed(speed) }, accent = Axm.Violet)
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
