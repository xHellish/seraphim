package app.seraphimvision.data

import org.json.JSONArray
import org.json.JSONObject

/** Pestañas de tipo de texto que acepta /api/search?type= */
enum class TextType(val apiValue: String) { ALL("all"), BOOKS("books"), PAPERS("papers"), WEB("web") }

/** Filtro de idioma de los textos que acepta /api/search?lang= */
enum class TextLanguage(val apiValue: String) { ANY("any"), EN("en"), ES("es"), FR("fr"), DE("de"), PT("pt"), IT("it") }

/** Un PDF devuelto por el backend. Es también lo que se guarda en Guardados e Historial. */
data class PdfDocument(
    val url: String,
    val title: String,
    val source: String,
    val domain: String = "",
    val snippet: String = "",
    val details: String = "",
    val sizeBytes: Long? = null,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("url", url)
        .put("title", title)
        .put("source", source)
        .put("domain", domain)
        .put("snippet", snippet)
        .put("details", details)
        .put("size_bytes", sizeBytes ?: JSONObject.NULL)

    companion object {
        fun fromJson(json: JSONObject): PdfDocument {
            val url = json.getString("url")
            return PdfDocument(
                url = url,
                title = json.optString("title").ifBlank { url.substringAfterLast('/') },
                source = json.optString("source", "web"),
                domain = json.optString("domain").ifBlank { runCatching { java.net.URI(url).host.orEmpty() }.getOrDefault("") },
                snippet = json.optString("snippet"),
                details = json.optString("details"),
                sizeBytes = if (json.isNull("size_bytes")) null else json.optLong("size_bytes").takeIf { it > 0 },
            )
        }
    }
}

data class SearchPage(
    val page: Int,
    val results: List<PdfDocument>,
    val hasMore: Boolean,
    val unresponsiveEngines: List<String>,
    val notices: List<String>,
) {
    companion object {
        fun fromJson(json: JSONObject): SearchPage {
            val results = json.optJSONArray("results") ?: JSONArray()
            val engines = json.optJSONArray("unresponsive_engines") ?: JSONArray()
            val notices = json.optJSONArray("notices") ?: JSONArray()
            return SearchPage(
                page = json.optInt("page", 1),
                results = List(results.length()) { PdfDocument.fromJson(results.getJSONObject(it)) },
                hasMore = json.optBoolean("has_more"),
                unresponsiveEngines = List(engines.length()) { engines.getJSONObject(it).optString("name") },
                notices = List(notices.length()) { notices.getString(it) },
            )
        }
    }
}

data class HistorySearch(val query: String, val type: TextType, val language: TextLanguage, val time: Long)

data class HistoryOpened(val document: PdfDocument, val time: Long)

/** Error con el mensaje que manda el backend en {"error": "..."} */
class ApiException(val statusCode: Int, message: String) : Exception(message)

fun formatSize(bytes: Long?): String {
    if (bytes == null) return ""
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1) String.format(java.util.Locale.ROOT, "%.1f MB", mb) else "${bytes / 1024} KB"
}
