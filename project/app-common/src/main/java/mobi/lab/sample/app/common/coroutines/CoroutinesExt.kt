@file:Suppress("unused")

package mobi.lab.sample.app.common.coroutines

import kotlinx.coroutines.CancellationException

/**
 * Coroutine-safe alternative to Kotlin's stdlib [runCatching].
 *
 * Standard [runCatching] catches [Throwable], which swallows [CancellationException] (breaking
 * structured concurrency) as well as fatal JVM [Error]s (such as [OutOfMemoryError]).
 *
 * This helper always rethrows [CancellationException] and only wraps [Exception] failures in
 * [Result.failure].
 */
suspend inline fun <T> suspendRunCatching(block: suspend () -> T): Result<T> = try {
    Result.success(block())
} catch (error: CancellationException) {
    throw error
} catch (error: Exception) {
    Result.failure(error)
}
