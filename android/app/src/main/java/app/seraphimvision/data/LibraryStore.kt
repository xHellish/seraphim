package app.seraphimvision.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/** Guardados e Historial, en el dispositivo (SharedPreferences con JSON). */
class LibraryStore(context: Context) {
    private val prefs = context.getSharedPreferences("library", Context.MODE_PRIVATE)

    private val _saved = MutableStateFlow(readSaved())
    val saved: StateFlow<List<PdfDocument>> = _saved.asStateFlow()

    private val _searches = MutableStateFlow(readSearches())
    val searches: StateFlow<List<HistorySearch>> = _searches.asStateFlow()

    private val _opened = MutableStateFlow(readOpened())
    val opened: StateFlow<List<HistoryOpened>> = _opened.asStateFlow()

    fun isSaved(url: String) = _saved.value.any { it.url == url }

    fun toggleSaved(document: PdfDocument) {
        val current = _saved.value
        _saved.value = if (current.any { it.url == document.url }) {
            current.filterNot { it.url == document.url }
        } else {
            listOf(document) + current
        }
        prefs.edit().putString(KEY_SAVED, JSONArray(_saved.value.map { it.toJson() }).toString()).apply()
    }

    fun addSearch(query: String, type: TextType, language: TextLanguage) {
        val entry = HistorySearch(query, type, language, System.currentTimeMillis())
        _searches.value = (listOf(entry) + _searches.value.filterNot { it.query.equals(query, ignoreCase = true) && it.type == type })
            .take(MAX_HISTORY)
        writeSearches()
    }

    fun addOpened(document: PdfDocument) {
        val entry = HistoryOpened(document, System.currentTimeMillis())
        _opened.value = (listOf(entry) + _opened.value.filterNot { it.document.url == document.url }).take(MAX_HISTORY)
        writeOpened()
    }

    fun clearHistory() {
        _searches.value = emptyList()
        _opened.value = emptyList()
        writeSearches()
        writeOpened()
    }

    private fun writeSearches() {
        val array = JSONArray(_searches.value.map {
            JSONObject().put("q", it.query).put("type", it.type.name).put("lang", it.language.name).put("t", it.time)
        })
        prefs.edit().putString(KEY_SEARCHES, array.toString()).apply()
    }

    private fun writeOpened() {
        val array = JSONArray(_opened.value.map { JSONObject().put("doc", it.document.toJson()).put("t", it.time) })
        prefs.edit().putString(KEY_OPENED, array.toString()).apply()
    }

    private fun readArray(key: String): JSONArray =
        runCatching { JSONArray(prefs.getString(key, "[]")) }.getOrDefault(JSONArray())

    private fun readSaved(): List<PdfDocument> {
        val array = readArray(KEY_SAVED)
        return List(array.length()) { PdfDocument.fromJson(array.getJSONObject(it)) }
    }

    private fun readSearches(): List<HistorySearch> {
        val array = readArray(KEY_SEARCHES)
        return List(array.length()) {
            val item = array.getJSONObject(it)
            HistorySearch(
                query = item.getString("q"),
                type = runCatching { TextType.valueOf(item.getString("type")) }.getOrDefault(TextType.ALL),
                language = runCatching { TextLanguage.valueOf(item.getString("lang")) }.getOrDefault(TextLanguage.ANY),
                time = item.optLong("t"),
            )
        }
    }

    private fun readOpened(): List<HistoryOpened> {
        val array = readArray(KEY_OPENED)
        return List(array.length()) {
            val item = array.getJSONObject(it)
            HistoryOpened(PdfDocument.fromJson(item.getJSONObject("doc")), item.optLong("t"))
        }
    }

    private companion object {
        const val KEY_SAVED = "saved"
        const val KEY_SEARCHES = "searches"
        const val KEY_OPENED = "opened"
        const val MAX_HISTORY = 50
    }
}
