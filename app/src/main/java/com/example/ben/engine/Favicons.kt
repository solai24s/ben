package com.example.ben.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoWebExecutor
import org.mozilla.geckoview.WebRequest
import org.mozilla.geckoview.WebResponse
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Site icons, cached per host as small PNG files in the app's cache folder.
 *
 * GeckoView has no favicon API, so the engine fetches `https://<site>/favicon.ico`
 * anonymously (no cookies), only for sites already visited. Sites without that file get a
 * letter badge instead, and are retried after a week.
 */
object Favicons {
    private const val MAX_SIZE_PX = 64
    private const val RETRY_MISSING_MS = 7L * 24 * 60 * 60 * 1000

    private val memory = LruCache<String, Bitmap>(200)
    private val locks = ConcurrentHashMap<String, Mutex>()
    private var executor: GeckoWebExecutor? = null

    suspend fun load(context: Context, pageUrl: String): Bitmap? {
        val uri = Uri.parse(pageUrl)
        val host = uri.host ?: return null
        val scheme = uri.scheme
        if (scheme != "http" && scheme != "https") return null
        memory.get(host)?.let { return it }

        // One fetch per host at a time, even if many rows ask for it together.
        return locks.getOrPut(host) { Mutex() }.withLock {
            memory.get(host)?.let { return@withLock it }
            val file = File(File(context.cacheDir, "favicons").apply { mkdirs() }, "$host.png")
            val bitmap = withContext(Dispatchers.IO) { readFile(file) }
                ?: if (shouldFetch(file)) fetch(context, "$scheme://$host/favicon.ico", file) else null
            bitmap?.also { memory.put(host, it) }
        }
    }

    private fun readFile(file: File): Bitmap? =
        if (file.length() > 0) BitmapFactory.decodeFile(file.path) else null

    /** Fetch if never tried, or if the site had no icon over a week ago. (Empty file = no icon.) */
    private fun shouldFetch(file: File): Boolean =
        !file.exists() || System.currentTimeMillis() - file.lastModified() > RETRY_MISSING_MS

    private suspend fun fetch(context: Context, iconUrl: String, file: File): Bitmap? {
        val response = try {
            withContext(Dispatchers.Main) {
                val web = executor ?: GeckoWebExecutor(GeckoEngine.runtime(context)).also { executor = it }
                web.fetch(WebRequest.Builder(iconUrl).build(), GeckoWebExecutor.FETCH_FLAGS_ANONYMOUS).await()
            }
        } catch (e: Throwable) {
            return null // offline or blocked: try again next time
        }
        return withContext(Dispatchers.IO) {
            val bitmap = decode(response)
            // Save the icon, or an empty file meaning "this site has none".
            file.outputStream().use { out -> bitmap?.compress(Bitmap.CompressFormat.PNG, 100, out) }
            bitmap
        }
    }

    private fun decode(response: WebResponse?): Bitmap? {
        if (response == null || response.statusCode !in 200..299) return null
        val raw = try {
            response.body?.use { BitmapFactory.decodeStream(it) }
        } catch (e: Exception) {
            null
        } ?: return null
        if (raw.width <= MAX_SIZE_PX && raw.height <= MAX_SIZE_PX) return raw
        return Bitmap.createScaledBitmap(raw, MAX_SIZE_PX, MAX_SIZE_PX, true)
    }

    private suspend fun <T> GeckoResult<T>.await(): T? = suspendCancellableCoroutine { cont ->
        accept({ cont.resume(it) }, { cont.resumeWithException(it ?: Exception("fetch failed")) })
    }
}
