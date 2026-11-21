package com.example.ben.search

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Google search suggestions (SPEC §5.4). This is one of the only network calls Ben makes
 * itself, which the spec allows. Only the typed text is sent: no cookies, no IDs.
 */
object GoogleSuggestions {
    private const val ENDPOINT =
        "https://suggestqueries.google.com/complete/search?client=firefox&ie=utf-8&oe=utf-8&q="

    /** Returns suggestions for [query], or an empty list if offline or anything fails. */
    suspend fun fetch(query: String): List<String> = withContext(Dispatchers.IO) {
        try {
            val connection = URL(ENDPOINT + URLEncoder.encode(query, "UTF-8")).openConnection() as HttpURLConnection
            connection.connectTimeout = 3_000
            connection.readTimeout = 3_000
            connection.useCaches = false
            try {
                val body = connection.inputStream.bufferedReader().use { it.readText() }
                // Response shape: ["query", ["suggestion 1", "suggestion 2", …]]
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
