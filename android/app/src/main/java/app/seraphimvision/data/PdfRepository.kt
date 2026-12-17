package app.seraphimvision.data

import android.content.ContentValues
import android.content.Context
import android.provider.MediaStore
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.security.MessageDigest

/** Descarga, caché, copia a Descargas y extracción de texto de los PDFs. */
class PdfRepository(private val context: Context, private val api: SeraphimApi) {
    private val cacheDir = File(context.cacheDir, "pdfs").apply { mkdirs() }
    private val downloadLock = Mutex()

    init {
        PDFBoxResourceLoader.init(context)
    }

    /** Devuelve el PDF en caché, descargándolo por el backend si hace falta. */
    suspend fun getFile(document: PdfDocument): File = downloadLock.withLock {
        val file = File(cacheDir, cacheName(document.url))
        if (!file.exists() || file.length() == 0L) {
            trimCache()
            api.downloadPdf(document.url, file)
        }
        file.setLastModified(System.currentTimeMillis())
        file
    }

    /** Copia el PDF a la carpeta pública Descargas. Devuelve el nombre del archivo. */
    suspend fun saveToDownloads(document: PdfDocument): String {
        val source = getFile(document)
        return withContext(Dispatchers.IO) {
            val name = fileName(document)
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, name)
                put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IOException("MediaStore rejected $name")
            resolver.openOutputStream(uri)?.use { out -> source.inputStream().use { it.copyTo(out) } }
                ?: throw IOException("Could not open $uri")
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            name
        }
    }

    /** Texto del PDF dividido en fragmentos cortos para el lector de voz. */
    suspend fun extractSpeechChunks(document: PdfDocument): List<String> {
        val file = getFile(document)
        return withContext(Dispatchers.IO) {
            val text = PDDocument.load(file).use { PDFTextStripper().getText(it) }
            splitForSpeech(text)
        }
    }

    private fun trimCache() {
        val files = cacheDir.listFiles()?.sortedByDescending { it.lastModified() } ?: return
        var total = 0L
        for (file in files) {
            total += file.length()
            if (total > MAX_CACHE_BYTES) file.delete()
        }
    }

    private fun cacheName(url: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(url.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }.take(32) + ".pdf"
    }

    private fun fileName(document: PdfDocument): String {
        val base = document.title.ifBlank { document.url.substringAfterLast('/') }
            .replace(Regex("[^\\p{L}\\p{N}._ -]+"), "_").trim().take(80).ifBlank { "document" }
        return if (base.endsWith(".pdf", ignoreCase = true)) base else "$base.pdf"
    }

    companion object {
        private const val MAX_CACHE_BYTES = 200L * 1024 * 1024
        private const val MAX_CHUNK_CHARS = 400

        /** Une los saltos de línea del PDF y corta por oraciones sin pasar de MAX_CHUNK_CHARS. */
        fun splitForSpeech(raw: String): List<String> {
            val text = raw
                .replace(Regex("-\\s*\\n\\s*"), "") // palabras cortadas con guion al final de línea
                .replace(Regex("\\s+"), " ")
                .trim()
            if (text.isEmpty()) return emptyList()
            val sentences = Regex("(?<=[.!?…])\\s+").split(text)
            val chunks = mutableListOf<String>()
            val current = StringBuilder()
            for (sentence in sentences) {
                var rest = sentence
                while (rest.length > MAX_CHUNK_CHARS) {
                    val cut = rest.lastIndexOf(' ', MAX_CHUNK_CHARS).takeIf { it > 0 } ?: MAX_CHUNK_CHARS
                    if (current.isNotEmpty()) { chunks += current.toString(); current.clear() }
                    chunks += rest.substring(0, cut).trim()
                    rest = rest.substring(cut).trim()
                }
                if (current.length + rest.length + 1 > MAX_CHUNK_CHARS && current.isNotEmpty()) {
                    chunks += current.toString()
                    current.clear()
                }
                if (current.isNotEmpty()) current.append(' ')
                current.append(rest)
            }
            if (current.isNotEmpty()) chunks += current.toString()
            return chunks.filter { it.isNotBlank() }
        }
    }
}
