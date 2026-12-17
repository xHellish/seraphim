package app.seraphimvision.data

import app.seraphimvision.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Cliente del backend actual (server.js). Solo usa sus endpoints GET:
 * - /api/search?q=&page=&type=&lang=
 * - /api/download?url=  (PDF completo, verificado y con límite de tamaño)
 */
class SeraphimApi(private val baseUrl: String = BuildConfig.BASE_URL) {

    suspend fun search(query: String, page: Int, type: TextType, language: TextLanguage): SearchPage =
        withContext(Dispatchers.IO) {
            val url = "$baseUrl/api/search?q=${enc(query)}&page=$page&type=${type.apiValue}&lang=${language.apiValue}"
            val connection = open(url, SEARCH_TIMEOUT_MS)
            try {
                SearchPage.fromJson(JSONObject(readBodyOrThrow(connection)))
            } finally {
                connection.disconnect()
            }
        }

    /** Descarga el PDF por el proxy del backend a [target]. */
    suspend fun downloadPdf(pdfUrl: String, target: File) = withContext(Dispatchers.IO) {
        val connection = open("$baseUrl/api/download?url=${enc(pdfUrl)}", DOWNLOAD_TIMEOUT_MS)
        try {
            if (connection.responseCode !in 200..299) readBodyOrThrow(connection)
            val partial = File(target.path + ".part")
            connection.inputStream.use { input -> partial.outputStream().use { input.copyTo(it) } }
            if (!partial.renameTo(target)) throw IOException("Could not move ${partial.name}")
        } finally {
            connection.disconnect()
        }
    }

    private fun open(url: String, readTimeoutMs: Int): HttpURLConnection =
        (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = readTimeoutMs
            setRequestProperty("accept", "application/json, application/pdf")
        }

    private fun readBodyOrThrow(connection: HttpURLConnection): String {
        val code = connection.responseCode
        if (code in 200..299) return connection.inputStream.bufferedReader().use { it.readText() }
        val body = connection.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
        val message = runCatching { JSONObject(body).getString("error") }.getOrDefault(body.take(200))
        throw ApiException(code, message)
    }

    private fun enc(value: String) = URLEncoder.encode(value, "UTF-8")

    private companion object {
        const val CONNECT_TIMEOUT_MS = 15_000
        // Render gratuito tarda ~1 min en despertar; la búsqueda verifica cada PDF
        const val SEARCH_TIMEOUT_MS = 90_000
        const val DOWNLOAD_TIMEOUT_MS = 180_000
    }
}
