package com.example.ben.search

import com.example.ben.data.settings.SearchEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Search suggestions from the chosen search engine (SPEC §5.4, SPEC_PART2 §4). One of the only
 * network calls Ben makes itself, which the spec allows. Only the typed text is sent: no
 * cookies, no IDs. Engines without a public suggestions API get none (history and pins only).
 */
object SearchSuggestions {

    /** Returns suggestions for [query], or an empty list if offline, unsupported or anything fails. */
    suspend fun fetch(engine: SearchEngine, query: String): List<String> = withContext(Dispatchers.IO) {
        val template = engine.suggestUrl ?: return@withContext emptyList()
        try {
            val url = URL(template.replace("%s", URLEncoder.encode(query, "UTF-8")))
            val connection = url.openConnection() as HttpURLConnection
            connection.connectTimeout = 3_000
            connection.readTimeout = 3_000
            connection.useCaches = false
            try {
                val body = connection.inputStream.bufferedReader().use { it.readText() }
                // OpenSearch suggestions: ["query", ["suggestion 1", "suggestion 2", …], …]
                val list = JSONArray(body).getJSONArray(1)
                List(list.length()) { list.getString(it) }
            } finally {
                connection.disconnect()
            }
        } catch (e: Exception) {
            emptyList()
        }
    }
}
