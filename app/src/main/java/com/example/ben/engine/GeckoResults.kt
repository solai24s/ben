package com.example.ben.engine

import kotlinx.coroutines.suspendCancellableCoroutine
import org.mozilla.geckoview.GeckoResult
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Waits for a GeckoView result inside a coroutine. Call it on the main thread: GeckoView
 * delivers results on the thread that asked.
 */
suspend fun <T> GeckoResult<T>.await(): T? = suspendCancellableCoroutine { cont ->
    accept(
        { value -> if (cont.isActive) cont.resume(value) },
        { error -> if (cont.isActive) cont.resumeWithException(error ?: Exception("GeckoResult failed")) },
    )
}
