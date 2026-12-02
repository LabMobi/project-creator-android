package mobi.lab.sample.splash

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.nhaarman.mockitokotlin2.mock
import com.nhaarman.mockitokotlin2.never
import com.nhaarman.mockitokotlin2.verify
import com.nhaarman.mockitokotlin2.whenever
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import mobi.lab.sample.common.coroutines.MainDispatcherRule
import mobi.lab.sample.common.platform.LogoutMonitor
import mobi.lab.sample.domain.entities.DomainException
import mobi.lab.sample.domain.usecases.auth.DeleteSessionUseCase
import mobi.lab.sample.domain.usecases.auth.HasValidSessionUseCase
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.mockito.Mock
import org.mockito.MockitoAnnotations
import kotlin.test.assertEquals
import kotlin.test.assertFalse

@OptIn(ExperimentalCoroutinesApi::class)
class SplashViewModelTest {

    @get:Rule val instantExecutorRule = InstantTaskExecutorRule()
    @get:Rule val mainDispatcherRule = MainDispatcherRule()

    @Mock private lateinit var useCase: HasValidSessionUseCase

    private val deleteSessionUseCase: DeleteSessionUseCase = mock()

    private lateinit var viewModel: SplashViewModel

    @Before
    fun setup() {
        MockitoAnnotations.openMocks(this)
        LogoutMonitor.init(deleteSessionUseCase)
        LogoutMonitor.reset()
    }

    @After
    fun tearDown() {
        LogoutMonitor.reset()
    }

    @Test
    fun launch_app_when_session_is_valid() = runTest {
        whenever(useCase.execute()).thenReturn(Unit)
        viewModel = SplashViewModel(useCase)
        advanceUntilIdle()
        assertEquals(SplashViewModel.Action.LaunchApplication, viewModel.action.value?.peekContent())
    }

    @Test
    fun launch_login_when_session_is_invalid() = runTest {
        whenever(useCase.execute()).thenAnswer { throw DomainException.unauthorized() }
        viewModel = SplashViewModel(useCase)
        advanceUntilIdle()
        assertEquals(SplashViewModel.Action.LaunchLogin, viewModel.action.value?.peekContent())
        verify(deleteSessionUseCase, never()).execute()
        assertFalse(LogoutMonitor.logoutPending.value)
    }
}
