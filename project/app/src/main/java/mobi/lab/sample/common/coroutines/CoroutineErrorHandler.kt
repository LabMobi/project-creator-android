package mobi.lab.sample.common.coroutines

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import timber.log.Timber

/**
 * Central handler for uncaught coroutine exceptions.
 *
 * Configure once in [mobi.lab.sample.App.onCreate] via [init]. In unit tests where [init] has not
 * been called, unhandled exceptions are rethrown so unexpected errors fail tests immediately.
 */
object CoroutineErrorHandler {

    @Volatile
    private var handler: ((Throwable) -> Unit)? = null

    /**
     * A [CoroutineExceptionHandler] suitable for root coroutines (such as [launchSafe]) and
     * application-scoped [kotlinx.coroutines.CoroutineScope]s.
     *
     * Fatal JVM [Error]s (e.g. [OutOfMemoryError]) are always rethrown rather than swallowed.
     */
    val exceptionHandler: CoroutineExceptionHandler = CoroutineExceptionHandler { _, throwable ->
        if (throwable !is Exception) {
            throw throwable
        }
        handleUnhandledError(throwable)
    }

    fun init(onUnhandledError: (Throwable) -> Unit) {
        handler = onUnhandledError
    }

    fun reset() {
        handler = null
    }

    fun handleUnhandledError(error: Throwable) {
        if (error is CancellationException) {
            throw error
        }
        val configuredHandler = handler
        if (configuredHandler != null) {
            configuredHandler(error)
        } else {
            Timber.e(error, "Uncaught coroutine exception")
            throw error
        }
    }
}
