package com.example.ben.engine

import android.content.ContentValues
import android.content.Context
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import android.webkit.URLUtil
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.mozilla.geckoview.WebResponse

/**
 * Saves files the engine hands over (links that download instead of opening) into the phone's
 * public Downloads folder (MediaStore), so they show up in the Files app and in App Settings →
 * Downloads. The file comes from the engine's own response, so downloads that need the user
 * signed in to the site work. [onMessage] reports progress as short messages.
 */
class Downloads(context: Context, private val onMessage: (String) -> Unit) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    fun save(response: WebResponse) {
        val body = response.body ?: return
        val headerType = response.headers["Content-Type"]?.substringBefore(';')?.trim()?.ifEmpty { null }
        val name = fileName(response.uri, response.headers["Content-Disposition"], headerType)
        // The file's own extension decides its type (Android would otherwise rename it to match).
        val mimeType = MimeTypeMap.getSingleton().getMimeTypeFromExtension(name.substringAfterLast('.', "").lowercase())
            ?: headerType
        onMessage("Downloading $name…")
        scope.launch {
            val saved = withContext(Dispatchers.IO) {
                val resolver = appContext.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, name)
                    put(MediaStore.Downloads.MIME_TYPE, mimeType ?: "application/octet-stream")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val item = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return@withContext false
                runCatching {
                    body.use { input -> resolver.openOutputStream(item)!!.use { input.copyTo(it) } }
                    resolver.update(item, ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }, null, null)
                }.onFailure { resolver.delete(item, null, null) }.isSuccess
            }
            onMessage(if (saved) "Saved $name to Downloads" else "Couldn't download $name")
        }
    }

    private fun fileName(url: String, contentDisposition: String?, mimeType: String?): String {
        // The server's own name first: filename*=UTF-8''na%20me.pdf, then filename="name.pdf".
        val encoded = contentDisposition?.let { Regex("filename\\*=(?:UTF-8|utf-8)''([^;]+)").find(it) }?.groupValues?.get(1)
        val decoded = encoded?.let { runCatching { java.net.URLDecoder.decode(it, "UTF-8") }.getOrNull() }
        val plain = contentDisposition?.let { Regex("filename=\"?([^\";]+)\"?").find(it) }?.groupValues?.get(1)?.trim()
        // Otherwise Android's guess from the address (it may change the extension to match the type).
        val name = (decoded ?: plain)?.substringAfterLast('/')?.ifBlank { null }
            ?: URLUtil.guessFileName(url, contentDisposition, mimeType)
        // guessFileName falls back to ".bin" for unknown types; prefer the type's own extension.
        if (name.endsWith(".bin") && mimeType != null) {
            MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType)?.let { return name.removeSuffix(".bin") + ".$it" }
        }
        return name.replace('/', '_')
    }
}
