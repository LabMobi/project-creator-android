package mobi.lab.sample.domain.usecases.auth

import com.nhaarman.mockitokotlin2.mock
import com.nhaarman.mockitokotlin2.whenever
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import mobi.lab.sample.domain.coroutines.TestDispatcherProvider
import mobi.lab.sample.domain.entities.DomainException
import mobi.lab.sample.domain.entities.ErrorCode
import mobi.lab.sample.domain.entities.Session
import mobi.lab.sample.domain.storage.SessionStorage
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class HasValidSessionUseCaseTest {

    private val storage: SessionStorage = mock()

    @Before
    fun setup() {
        whenever(storage.load()).thenReturn(Session("test"))
    }

    @Test
    fun throw_error_when_session_is_null() = runTest {
        whenever(storage.load()).thenReturn(null)
        val useCase = HasValidSessionUseCase(storage, TestDispatcherProvider(StandardTestDispatcher(testScheduler)))
        val error = assertFailsWith<DomainException> {
            useCase.execute()
        }
        assertEquals(ErrorCode.LOCAL_UNAUTHORIZED, error.code)
    }

    @Test
    fun throw_error_when_token_is_null() = runTest {
        whenever(storage.load()).thenReturn(Session(null))
        val useCase = HasValidSessionUseCase(storage, TestDispatcherProvider(StandardTestDispatcher(testScheduler)))
        val error = assertFailsWith<DomainException> {
            useCase.execute()
        }
        assertEquals(ErrorCode.LOCAL_UNAUTHORIZED, error.code)
    }

    @Test
    fun throw_error_when_token_is_empty() = runTest {
        whenever(storage.load()).thenReturn(Session(""))
        val useCase = HasValidSessionUseCase(storage, TestDispatcherProvider(StandardTestDispatcher(testScheduler)))
        val error = assertFailsWith<DomainException> {
            useCase.execute()
        }
        assertEquals(ErrorCode.LOCAL_UNAUTHORIZED, error.code)
    }

    @Test
    fun success_when_token_is_blank() = runTest {
        whenever(storage.load()).thenReturn(Session(" "))
        val useCase = HasValidSessionUseCase(storage, TestDispatcherProvider(StandardTestDispatcher(testScheduler)))
        // If there's a value, we don't trim it
        useCase.execute()
    }

    @Test
    fun success_when_token_is_valid() = runTest {
        whenever(storage.load()).thenReturn(Session("token"))
        val useCase = HasValidSessionUseCase(storage, TestDispatcherProvider(StandardTestDispatcher(testScheduler)))
        useCase.execute()
    }
}
