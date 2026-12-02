package mobi.lab.sample.splash

import com.nhaarman.mockitokotlin2.mock
import com.nhaarman.mockitokotlin2.never
import com.nhaarman.mockitokotlin2.verify
import com.nhaarman.mockitokotlin2.whenever
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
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

    @get:Rule val mainDispatcherRule = MainDispatcherRule(StandardTestDispatcher())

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
    fun launch_app_when_session_is_valid() = runTest(mainDispatcherRule.testDispatcher) {
        whenever(useCase.execute()).thenReturn(Unit)
        viewModel = SplashViewModel(useCase)
        assertEquals(SplashViewModel.UiState.Loading, viewModel.uiState.value)

        advanceUntilIdle()
        assertEquals(
            SplashViewModel.UiState.Ready(isAuthenticated = true, isFreshAuthCheck = true),
            viewModel.uiState.value,
        )

        viewModel.onFreshAuthCheckConsumed()
        assertEquals(
            SplashViewModel.UiState.Ready(isAuthenticated = true, isFreshAuthCheck = false),
            viewModel.uiState.value,
        )
    }

    @Test
    fun launch_login_when_session_is_invalid() = runTest(mainDispatcherRule.testDispatcher) {
        whenever(useCase.execute()).thenAnswer { throw DomainException.unauthorized() }
        viewModel = SplashViewModel(useCase)
        assertEquals(SplashViewModel.UiState.Loading, viewModel.uiState.value)

        advanceUntilIdle()
        assertEquals(
            SplashViewModel.UiState.Ready(isAuthenticated = false, isFreshAuthCheck = true),
            viewModel.uiState.value,
        )
        verify(deleteSessionUseCase, never()).execute()
        assertFalse(LogoutMonitor.logoutPending.value)
    }
}
