package mobi.lab.sample.domain.usecases.auth

import com.nhaarman.mockitokotlin2.any
import com.nhaarman.mockitokotlin2.mock
import com.nhaarman.mockitokotlin2.never
import com.nhaarman.mockitokotlin2.verify
import com.nhaarman.mockitokotlin2.whenever
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import mobi.lab.sample.domain.coroutines.TestDispatcherProvider
import mobi.lab.sample.domain.entities.DomainException
import mobi.lab.sample.domain.entities.ErrorCode
import mobi.lab.sample.domain.entities.Session
import mobi.lab.sample.domain.gateway.AuthGateway
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class LoginUseCaseTest {

    private val authGateway: AuthGateway = mock()
    private val saveSessionUseCase: SaveSessionUseCase = mock()

    @Test
    fun throws_invalid_credentials_when_email_or_password_is_empty() = runTest {
        val useCase = LoginUseCase(authGateway, saveSessionUseCase, TestDispatcherProvider(StandardTestDispatcher(testScheduler)))
        val error = assertFailsWith<DomainException> {
            useCase.execute("", "password")
        }
        assertEquals(ErrorCode.LOCAL_INVALID_CREDENTIALS, error.code)
        verify(authGateway, never()).login(any(), any())
        verify(saveSessionUseCase, never()).execute(any())
    }

    @Test
    fun saves_session_on_successful_login() = runTest {
        val expectedSession = Session("token-123")
        whenever(authGateway.login(any(), any())).thenReturn(expectedSession)
        val useCase = LoginUseCase(authGateway, saveSessionUseCase, TestDispatcherProvider(StandardTestDispatcher(testScheduler)))

        val session = useCase.execute("user@example.com", "secret")

        assertEquals(expectedSession, session)
        verify(saveSessionUseCase).execute(expectedSession)
    }
}
