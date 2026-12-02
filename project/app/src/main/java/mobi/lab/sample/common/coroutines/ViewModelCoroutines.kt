package mobi.lab.sample.common.coroutines

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import mobi.lab.sample.common.platform.LogoutMonitor
import mobi.lab.sample.domain.entities.DomainException
import mobi.lab.sample.domain.entities.ErrorCode
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext

/**
 * Launches a coroutine in [viewModelScope] with consistent error and cancellation handling:
 *
 * 1. Always rethrows [CancellationException] to preserve structured concurrency and avoid mutating
 *    UI state after cancellation.
 * 2. Only catches [Exception] so fatal JVM [Error]s propagate immediately.
 * 3. Automatically triggers [LogoutMonitor.logout] on [ErrorCode.LOCAL_UNAUTHORIZED] unless
 *    [checkUnauthorized] is `false` (e.g. initial splash session check).
 * 4. Executes [block] inside [coroutineScope] so failures in child `launch` or `async` coroutines
 *    are also routed through `checkUnauthorized` and [onError].
 * 5. Attaches [CoroutineErrorHandler.exceptionHandler] to the root launch so uncaught failures
 *    (when [onError] is omitted or throws) are recorded and handled once.
 *
 * Runs on [viewModelScope]'s default main dispatcher; rely on main-safe use cases rather than
 * overriding [context] with a background dispatcher when [onError] updates `LiveData` or UI state.
 */
fun ViewModel.launchSafe(
    context: CoroutineContext = EmptyCoroutineContext,
    checkUnauthorized: Boolean = true,
    onError: ((Throwable) -> Unit)? = null,
    block: suspend CoroutineScope.() -> Unit,
): Job = viewModelScope.launch(CoroutineErrorHandler.exceptionHandler + context) {
    try {
        coroutineScope(block)
    } catch (error: CancellationException) {
        throw error
    } catch (error: DomainException) {
        if (checkUnauthorized && error.isFor(ErrorCode.LOCAL_UNAUTHORIZED)) {
            LogoutMonitor.logout()
        }
        if (onError != null) {
            onError(error)
        } else {
            throw error
        }
    } catch (error: Exception) {
        if (onError != null) {
            onError(error)
        } else {
            throw error
        }
    }
}
