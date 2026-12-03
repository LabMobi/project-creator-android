package mobi.lab.sample.login

import androidx.lifecycle.SavedStateHandle
import com.nhaarman.mockitokotlin2.any
import com.nhaarman.mockitokotlin2.mock
import com.nhaarman.mockitokotlin2.whenever
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import mobi.lab.sample.common.coroutines.MainDispatcherRule
import mobi.lab.sample.common.platform.LogoutMonitor
import mobi.lab.sample.demo.login.LoginViewModel
import mobi.lab.sample.domain.entities.DomainException
import mobi.lab.sample.domain.entities.ErrorCode
import mobi.lab.sample.domain.entities.Session
import mobi.lab.sample.domain.usecases.auth.DeleteSessionUseCase
import mobi.lab.sample.domain.usecases.auth.LoginUseCase
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.mockito.Mock
import org.mockito.MockitoAnnotations
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {

    @get:Rule val mainDispatcherRule = MainDispatcherRule(StandardTestDispatcher())

    @Mock private lateinit var useCase: LoginUseCase

    private val deleteSessionUseCase: DeleteSessionUseCase = mock()

    private lateinit var viewModel: LoginViewModel

    @Before
    fun setup() {
        MockitoAnnotations.openMocks(this)
        LogoutMonitor.init(deleteSessionUseCase)
        LogoutMonitor.reset()

        viewModel = LoginViewModel(SavedStateHandle(), useCase)
    }

    @After
    fun tearDown() {
        LogoutMonitor.reset()
    }

    @Test
    fun open_app_when_login_is_successful() = runTest(mainDispatcherRule.testDispatcher) {
        whenever(useCase.execute(any(), any())).thenReturn(Session("test"))

        assertEquals(LoginViewModel.State.Default, viewModel.state.value)

        viewModel.onLoginClicked("email", "password")
        assertEquals(LoginViewModel.State.Progress, viewModel.state.value)

        advanceUntilIdle()
        assertEquals(LoginViewModel.State.Success, viewModel.state.value)

        viewModel.onOpenApplicationHandled()
        assertEquals(LoginViewModel.State.Default, viewModel.state.value)
    }

    @Test
    fun set_error_state_when_login_fails() = runTest(mainDispatcherRule.testDispatcher) {
        whenever(useCase.execute(any(), any())).thenAnswer { throw DomainException.unknown() }

        assertEquals(LoginViewModel.State.Default, viewModel.state.value)

        viewModel.onLoginClicked("email", "password")
        assertEquals(LoginViewModel.State.Progress, viewModel.state.value)

        advanceUntilIdle()
        assertEquals(LoginViewModel.State.Error(ErrorCode.UNKNOWN), viewModel.state.value)

        viewModel.onErrorDismissed()
        assertEquals(LoginViewModel.State.Default, viewModel.state.value)
    }

    @Test
    fun triggers_logout_monitor_when_login_fails_with_unauthorized() = runTest(mainDispatcherRule.testDispatcher) {
        whenever(useCase.execute(any(), any())).thenAnswer { throw DomainException.unauthorized() }

        viewModel.onLoginClicked("email", "password")
        advanceUntilIdle()

        assertTrue(LogoutMonitor.logoutPending.value)
        assertEquals(LoginViewModel.State.Error(ErrorCode.LOCAL_UNAUTHORIZED), viewModel.state.value)
    }

    @Test
    fun restores_state_from_saved_state_handle() {
        val savedState = LoginViewModel.State.Error(ErrorCode.LOCAL_INVALID_CREDENTIALS)
        val restoredViewModel = LoginViewModel(
            SavedStateHandle(mapOf(LoginViewModel.STATE_VIEW_MODEL_STATE to savedState)),
            useCase,
        )

        assertEquals(savedState, restoredViewModel.state.value)
    }

    @Test
    fun resets_restored_progress_state_to_default() {
        val restoredViewModel = LoginViewModel(
            SavedStateHandle(mapOf(LoginViewModel.STATE_VIEW_MODEL_STATE to LoginViewModel.State.Progress)),
            useCase,
        )

        assertEquals(LoginViewModel.State.Default, restoredViewModel.state.value)
    }
}
