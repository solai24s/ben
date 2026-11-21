package com.example.ben.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

/**
 * Tab thumbnails (snapshots of the page only, no Ben UI), saved as compressed WebP files in
 * app storage, one per tab, and kept in a small memory cache (SPEC §1, §9.2).
 */
class TabThumbnails(context: Context) {
    private val dir = File(context.filesDir, "thumbnails")
    private val io = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val cache = object : LruCache<String, Bitmap>(MAX_CACHE_BYTES) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }

    private val _versions = MutableStateFlow<Map<String, Int>>(emptyMap())

    /** Bumps for a tab whenever its thumbnail changes, so cards know to reload it. */
    val versions: StateFlow<Map<String, Int>> = _versions.asStateFlow()

    /** Stores a new snapshot. Ready in memory when this returns; the file is written after. */
    suspend fun save(tabId: String, capture: Bitmap) {
        val small = withContext(Dispatchers.Default) {
            Bitmap.createScaledBitmap(
                capture,
                (capture.width * SCALE).roundToInt().coerceAtLeast(1),
                (capture.height * SCALE).roundToInt().coerceAtLeast(1),
                true,
            )
        }
        cache.put(tabId, small)
        _versions.update { it + (tabId to (it[tabId] ?: 0) + 1) }
        io.launch {
            dir.mkdirs()
            file(tabId).outputStream().use { small.compress(Bitmap.CompressFormat.WEBP_LOSSY, QUALITY, it) }
        }
    }

    /** The thumbnail if it's already in memory (no file read), for drawing without a blank frame. */
    fun cached(tabId: String): Bitmap? = cache.get(tabId)

    suspend fun load(tabId: String): Bitmap? {
        cache.get(tabId)?.let { return it }
        val bitmap = withContext(Dispatchers.IO) {
            file(tabId).takeIf { it.exists() }?.let { BitmapFactory.decodeFile(it.path) }
        }
        return bitmap?.also { cache.put(tabId, it) }
    }

    fun delete(tabId: String) {
        cache.remove(tabId)
        _versions.update { it - tabId }
        io.launch { file(tabId).delete() }
    }

    fun deleteAll() = deleteAllExcept(emptySet())

    /** Removes thumbnails of tabs that no longer exist. */
    fun deleteAllExcept(keep: Set<String>) {
        io.launch {
            dir.listFiles()?.forEach { file ->
                val id = file.nameWithoutExtension
                if (id !in keep) {
                    cache.remove(id)
                    file.delete()
                }
            }
        }
        _versions.update { versions -> versions.filterKeys { it in keep } }
    }

    private fun file(tabId: String) = File(dir, "$tabId.webp")

    private companion object {
        const val SCALE = 0.5f
        const val QUALITY = 80
        const val MAX_CACHE_BYTES = 24 * 1024 * 1024
    }
}
