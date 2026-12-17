package app.seraphimvision.ui

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.LruCache
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.seraphimvision.SeraphimApp
import app.seraphimvision.data.ApiException
import app.seraphimvision.data.PdfDocument
import app.seraphimvision.data.TextLanguage
import app.seraphimvision.data.TextType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.util.Locale

/** Error para mostrar: código HTTP y mensaje del backend, o fallo de red. */
sealed interface UiError {
    data class Server(val code: Int, val message: String) : UiError
    data object Network : UiError
    data class Other(val message: String) : UiError
}

fun Throwable.toUiError(): UiError = when (this) {
    is ApiException -> UiError.Server(statusCode, message.orEmpty())
    is IOException -> UiError.Network
    else -> UiError.Other(message ?: javaClass.simpleName)
}

private val CreationExtrasApp = ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY

/** Lee el documento que la navegación pasa como JSON en el argumento "doc". */
fun SavedStateHandle.document(): PdfDocument = PdfDocument.fromJson(JSONObject(checkNotNull(get<String>("doc"))))

// =============================================
// Resultados
// ---------------------------------------------

data class SearchState(
    val query: String = "",
    val type: TextType = TextType.ALL,
    val language: TextLanguage = TextLanguage.ANY,
    val results: List<app.seraphimvision.data.PdfDocument> = emptyList(),
    val page: Int = 0,
    val hasMore: Boolean = false,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val error: UiError? = null,
    val unresponsive: List<String> = emptyList(),
)

class SearchViewModel(private val app: SeraphimApp, handle: SavedStateHandle) : ViewModel() {
    private val _state = MutableStateFlow(
        SearchState(
            query = handle.get<String>("q").orEmpty(),
            type = runCatching { TextType.valueOf(handle.get<String>("type")!!) }.getOrDefault(TextType.ALL),
            language = runCatching { TextLanguage.valueOf(handle.get<String>("lang")!!) }.getOrDefault(TextLanguage.ANY),
        )
    )
    val state: StateFlow<SearchState> = _state.asStateFlow()
    private var job: Job? = null

    init {
        if (_state.value.query.isNotBlank()) search(_state.value.query, _state.value.type, _state.value.language)
    }

    fun search(query: String, type: TextType = _state.value.type, language: TextLanguage = _state.value.language) {
        val clean = query.trim()
        if (clean.isEmpty()) return
        app.library.addSearch(clean, type, language)
        job?.cancel()
        _state.value = SearchState(query = clean, type = type, language = language, isLoading = true)
        job = viewModelScope.launch { fetch(1) }
    }

    fun loadMore() {
        val current = _state.value
        if (!current.hasMore || current.isLoading || current.isLoadingMore) return
        _state.update { it.copy(isLoadingMore = true, error = null) }
        job = viewModelScope.launch { fetch(current.page + 1) }
    }

    fun retry() {
        val current = _state.value
        if (current.page == 0) search(current.query) else {
            _state.update { it.copy(hasMore = true) }
            loadMore()
        }
    }

    private suspend fun fetch(page: Int) {
        val current = _state.value
        try {
            val result = app.api.search(current.query, page, current.type, current.language)
            val known = current.results.map { it.url }.toHashSet()
            _state.update {
                it.copy(
                    results = it.results + result.results.filter { doc -> doc.url !in known },
                    page = page,
                    hasMore = result.hasMore,
                    isLoading = false,
                    isLoadingMore = false,
                    unresponsive = result.unresponsiveEngines,
                )
            }
        } catch (error: kotlinx.coroutines.CancellationException) {
            throw error
        } catch (error: Exception) {
            _state.update { it.copy(isLoading = false, isLoadingMore = false, error = error.toUiError()) }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { SearchViewModel(this[CreationExtrasApp] as SeraphimApp, createSavedStateHandle()) }
        }
    }
}

// =============================================
// Visor PDF
// ---------------------------------------------

sealed interface PdfState {
    data object Loading : PdfState
    data class Ready(val pageCount: Int, val pageAspect: List<Float>) : PdfState
    data class Failed(val error: UiError) : PdfState
}

/** Mensajes de una sola vez (resultado de la descarga). */
sealed interface PdfEvent {
    data class Downloaded(val name: String) : PdfEvent
    data class DownloadFailed(val error: UiError) : PdfEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
class PdfViewModel(private val app: SeraphimApp, handle: SavedStateHandle) : ViewModel() {
    val document: PdfDocument = handle.document()
    private val _state = MutableStateFlow<PdfState>(PdfState.Loading)
    val state: StateFlow<PdfState> = _state.asStateFlow()
    private val _events = Channel<PdfEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()
    private val _isDownloading = MutableStateFlow(false)
    val isDownloading: StateFlow<Boolean> = _isDownloading.asStateFlow()

    // PdfRenderer no es thread-safe: un solo hilo y un mutex
    private val renderDispatcher = Dispatchers.IO.limitedParallelism(1)
    private val renderLock = Mutex()
    private var descriptor: ParcelFileDescriptor? = null
    private var renderer: PdfRenderer? = null
    private val bitmaps = object : LruCache<Int, Bitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: Int, value: Bitmap) = value.byteCount
    }

    init {
        app.library.addOpened(document)
        load()
    }

    fun load() {
        _state.value = PdfState.Loading
        viewModelScope.launch {
            try {
                val file = app.pdfs.getFile(document)
                val aspects = withContext(renderDispatcher) { open(file) }
                _state.value = PdfState.Ready(aspects.size, aspects)
            } catch (error: kotlinx.coroutines.CancellationException) {
                throw error
            } catch (error: Exception) {
                _state.value = PdfState.Failed(error.toUiError())
            }
        }
    }

    private suspend fun open(file: File): List<Float> = renderLock.withLock {
        closeRenderer()
        val fd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        val pdf = PdfRenderer(fd)
        descriptor = fd
        renderer = pdf
        List(pdf.pageCount) { index -> pdf.openPage(index).use { it.height.toFloat() / it.width.toFloat() } }
    }

    /** Dibuja una página al ancho pedido; las páginas recientes quedan en memoria. */
    suspend fun renderPage(index: Int, widthPx: Int): Bitmap? = withContext(renderDispatcher) {
        bitmaps.get(index)?.takeIf { it.width == widthPx }?.let { return@withContext it }
        renderLock.withLock {
            val pdf = renderer ?: return@withLock null
            pdf.openPage(index).use { page ->
                val height = (widthPx.toFloat() * page.height / page.width).toInt().coerceAtLeast(1)
                val bitmap = Bitmap.createBitmap(widthPx, height, Bitmap.Config.ARGB_8888)
                bitmap.eraseColor(Color.WHITE)
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                bitmaps.put(index, bitmap)
                bitmap
            }
        }
    }

    fun download() {
        if (_isDownloading.value) return
        _isDownloading.value = true
        viewModelScope.launch {
            try {
                _events.send(PdfEvent.Downloaded(app.pdfs.saveToDownloads(document)))
            } catch (error: kotlinx.coroutines.CancellationException) {
                throw error
            } catch (error: Exception) {
                _events.send(PdfEvent.DownloadFailed(error.toUiError()))
            } finally {
                _isDownloading.value = false
            }
        }
    }

    private fun closeRenderer() {
        renderer?.close()
        descriptor?.close()
        renderer = null
        descriptor = null
    }

    @OptIn(kotlinx.coroutines.DelicateCoroutinesApi::class)
    override fun onCleared() {
        // Cerrar en el hilo de render cuando termine lo que esté dibujando
        kotlinx.coroutines.GlobalScope.launch(renderDispatcher) { renderLock.withLock { closeRenderer() } }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { PdfViewModel(this[CreationExtrasApp] as SeraphimApp, createSavedStateHandle()) }
        }
    }
}

// =============================================
// Reproductor de audiolibro (texto a voz del sistema)
// ---------------------------------------------

data class PlayerState(
    val isPreparing: Boolean = true,
    val error: UiError? = null,
    val noText: Boolean = false,
    val ttsUnavailable: Boolean = false,
    val chunks: List<String> = emptyList(),
    val index: Int = 0,
    val isPlaying: Boolean = false,
    val speed: Float = 1f,
)

class AudiobookViewModel(private val app: SeraphimApp, handle: SavedStateHandle) : ViewModel() {
    val document: PdfDocument = handle.document()
    private val _state = MutableStateFlow(PlayerState())
    val state: StateFlow<PlayerState> = _state.asStateFlow()

    private var ttsReady = false
    private val tts: TextToSpeech = TextToSpeech(app) { status ->
        if (status == TextToSpeech.SUCCESS) {
            ttsReady = true
            tts.setLanguage(Locale.getDefault())
        } else {
            _state.update { it.copy(ttsUnavailable = true, isPlaying = false) }
        }
    }

    init {
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) = Unit
            override fun onDone(utteranceId: String?) {
                val current = _state.value
                if (!current.isPlaying || utteranceId != current.index.toString()) return
                if (current.index + 1 < current.chunks.size) {
                    _state.update { it.copy(index = current.index + 1) }
                    speakCurrent()
                } else {
                    _state.update { it.copy(isPlaying = false, index = 0) }
                }
            }
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                _state.update { it.copy(isPlaying = false) }
            }
        })
        prepare()
    }

    fun prepare() {
        _state.update { it.copy(isPreparing = true, error = null) }
        viewModelScope.launch {
            try {
                val chunks = app.pdfs.extractSpeechChunks(document)
                _state.update { it.copy(isPreparing = false, chunks = chunks, noText = chunks.isEmpty()) }
            } catch (error: kotlinx.coroutines.CancellationException) {
                throw error
            } catch (error: Exception) {
                _state.update { it.copy(isPreparing = false, error = error.toUiError()) }
            }
        }
    }

    fun togglePlay() {
        val current = _state.value
        if (current.chunks.isEmpty() || current.ttsUnavailable) return
        if (current.isPlaying) {
            _state.update { it.copy(isPlaying = false) }
            tts.stop()
        } else {
            _state.update { it.copy(isPlaying = true) }
            speakCurrent()
        }
    }

    fun seekTo(index: Int) {
        val current = _state.value
        if (current.chunks.isEmpty()) return
        _state.update { it.copy(index = index.coerceIn(0, current.chunks.lastIndex)) }
        if (current.isPlaying) speakCurrent()
    }

    fun previous() = seekTo(_state.value.index - 1)

    fun next() = seekTo(_state.value.index + 1)

    fun setSpeed(speed: Float) {
        _state.update { it.copy(speed = speed) }
        tts.setSpeechRate(speed)
        if (_state.value.isPlaying) speakCurrent()
    }

    private fun speakCurrent() {
        if (!ttsReady) {
            // El motor aún arranca: reintentar en breve
            viewModelScope.launch {
                kotlinx.coroutines.delay(300)
                if (_state.value.isPlaying) speakCurrent()
            }
            return
        }
        val current = _state.value
        tts.setSpeechRate(current.speed)
        tts.speak(current.chunks[current.index], TextToSpeech.QUEUE_FLUSH, Bundle(), current.index.toString())
    }

    override fun onCleared() {
        tts.stop()
        tts.shutdown()
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { AudiobookViewModel(this[CreationExtrasApp] as SeraphimApp, createSavedStateHandle()) }
        }
    }
}
