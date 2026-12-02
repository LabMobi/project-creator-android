package mobi.lab.sample.common.coroutines

import androidx.lifecycle.ViewModel
import com.nhaarman.mockitokotlin2.mock
import com.nhaarman.mockitokotlin2.never
import com.nhaarman.mockitokotlin2.verify
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import mobi.lab.sample.common.platform.LogoutMonitor
import mobi.lab.sample.domain.entities.DomainException
import mobi.lab.sample.domain.entities.ErrorCode
import mobi.lab.sample.domain.usecases.auth.DeleteSessionUseCase
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class CoroutineErrorHandlingTest {

    @get:Rule val mainDispatcherRule = MainDispatcherRule()

    private val deleteSessionUseCase: DeleteSessionUseCase = mock()
    private val testViewModel = object : ViewModel() {}

    @Before
    fun setup() {
        LogoutMonitor.init(deleteSessionUseCase)
        LogoutMonitor.reset()
        CoroutineErrorHandler.reset()
    }

    @After
    fun tearDown() {
        LogoutMonitor.reset()
        CoroutineErrorHandler.reset()
    }

    @Test
    fun launchSafe_rethrows_cancellation_without_calling_onError() = runTest {
        val started = CompletableDeferred<Unit>()
        var onErrorCalled = false

        val job = testViewModel.launchSafe(
            onError = { onErrorCalled = true },
        ) {
            started.complete(Unit)
            CompletableDeferred<Unit>().await()
        }

        started.await()
        job.cancel(CancellationException("cancelled"))
        job.join()

        assertFalse(onErrorCalled)
    }

    @Test
    fun launchSafe_triggers_logout_on_unauthorized_error_by_default() = runTest {
        var receivedError: Throwable? = null

        testViewModel.launchSafe(
            onError = { receivedError = it },
        ) {
            throw DomainException(ErrorCode.LOCAL_UNAUTHORIZED)
        }
        advanceUntilIdle()

        verify(deleteSessionUseCase).execute()
        assertTrue(LogoutMonitor.logoutPending.value)
        assertEquals(ErrorCode.LOCAL_UNAUTHORIZED, (receivedError as? DomainException)?.code)
    }

    @Test
    fun launchSafe_skips_logout_when_checkUnauthorized_is_false() = runTest {
        var receivedError: Throwable? = null

        testViewModel.launchSafe(
            checkUnauthorized = false,
            onError = { receivedError = it },
        ) {
            throw DomainException(ErrorCode.LOCAL_UNAUTHORIZED)
        }
        advanceUntilIdle()

        verify(deleteSessionUseCase, never()).execute()
        assertFalse(LogoutMonitor.logoutPending.value)
        assertEquals(ErrorCode.LOCAL_UNAUTHORIZED, (receivedError as? DomainException)?.code)
    }

    @Test
    fun launchSafe_routes_unhandled_error_to_coroutine_error_handler_once() = runTest {
        val capturedErrors = mutableListOf<Throwable>()
        CoroutineErrorHandler.init { error -> capturedErrors.add(error) }
        val expected = IllegalStateException("unhandled")

        testViewModel.launchSafe {
            throw expected
        }
        advanceUntilIdle()

        assertEquals(1, capturedErrors.size)
        val captured = assertIs<IllegalStateException>(capturedErrors.single())
        assertEquals(expected.message, captured.message)
    }

    @Test
    fun launchSafe_does_not_invoke_unhandled_handler_when_onError_handles_exception() = runTest {
        var unhandledError: Throwable? = null
        CoroutineErrorHandler.init { error -> unhandledError = error }
        var handledError: Throwable? = null
        val expected = IllegalStateException("handled")

        testViewModel.launchSafe(
            onError = { handledError = it },
        ) {
            throw expected
        }
        advanceUntilIdle()

        val handled = assertIs<IllegalStateException>(handledError)
        assertEquals(expected.message, handled.message)
        assertNull(unhandledError)
    }

    @Test
    fun launchSafe_handles_unauthorized_error_from_child_launch() = runTest {
        var unhandledError: Throwable? = null
        CoroutineErrorHandler.init { error -> unhandledError = error }
        var receivedError: Throwable? = null

        testViewModel.launchSafe(
            onError = { receivedError = it },
        ) {
            launch {
                throw DomainException(ErrorCode.LOCAL_UNAUTHORIZED)
            }
        }
        advanceUntilIdle()

        verify(deleteSessionUseCase).execute()
        assertTrue(LogoutMonitor.logoutPending.value)
        assertEquals(ErrorCode.LOCAL_UNAUTHORIZED, (receivedError as? DomainException)?.code)
        assertNull(unhandledError)
    }

    @Test
    fun launchSafe_handles_error_from_child_async() = runTest {
        var unhandledError: Throwable? = null
        CoroutineErrorHandler.init { error -> unhandledError = error }
        var receivedError: Throwable? = null
        val expected = IllegalStateException("async failure")

        testViewModel.launchSafe(
            onError = { receivedError = it },
        ) {
            val deferred = async<Unit> {
                throw expected
            }
            deferred.await()
        }
        advanceUntilIdle()

        val received = assertIs<IllegalStateException>(receivedError)
        assertEquals(expected.message, received.message)
        assertNull(unhandledError)
    }
}
