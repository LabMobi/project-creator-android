package mobi.lab.sample.login

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.Observer
import androidx.lifecycle.SavedStateHandle
import com.nhaarman.mockitokotlin2.any
import com.nhaarman.mockitokotlin2.eq
import com.nhaarman.mockitokotlin2.mock
import com.nhaarman.mockitokotlin2.verify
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
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {

    @get:Rule val instantExecutorRule = InstantTaskExecutorRule()
    @get:Rule val mainDispatcherRule = MainDispatcherRule(StandardTestDispatcher())

    @Mock lateinit var stateObserver: Observer<LoginViewModel.State>
    @Mock private lateinit var useCase: LoginUseCase
    @Mock private lateinit var handle: SavedStateHandle

    private val deleteSessionUseCase: DeleteSessionUseCase = mock()

    private lateinit var viewModel: LoginViewModel

    @Before
    fun setup() {
        MockitoAnnotations.openMocks(this)
        LogoutMonitor.init(deleteSessionUseCase)
        LogoutMonitor.reset()
        whenever(handle.getLiveData<LoginViewModel.State>(eq(LoginViewModel.STATE_VIEW_MODEL_STATE), any()))
            .thenReturn(MutableLiveData(LoginViewModel.State.Default))

        viewModel = LoginViewModel(handle, useCase)
    }

    @After
    fun tearDown() {
        LogoutMonitor.reset()
    }

    @Test
    fun open_app_when_login_is_successful() = runTest {
        whenever(useCase.execute(any(), any())).thenReturn(Session("test"))
        viewModel.state.observeForever(stateObserver)

        viewModel.onLoginClicked("email", "password")
        verify(stateObserver).onChanged(LoginViewModel.State.Default)
        verify(stateObserver).onChanged(LoginViewModel.State.Progress)

        advanceUntilIdle()

        assertEquals(LoginViewModel.Action.OpenApplication, viewModel.action.value!!.peekContent())
    }

    @Test
    fun set_error_state_when_login_fails() = runTest {
        whenever(useCase.execute(any(), any())).thenAnswer { throw DomainException.unknown() }
        viewModel.state.observeForever(stateObserver)

        viewModel.onLoginClicked("email", "password")
        advanceUntilIdle()

        assertNull(viewModel.action.value)
        verify(stateObserver).onChanged(LoginViewModel.State.Default)
        verify(stateObserver).onChanged(LoginViewModel.State.Progress)
        verify(stateObserver).onChanged(LoginViewModel.State.Error(ErrorCode.UNKNOWN))
    }

    @Test
    fun triggers_logout_monitor_when_login_fails_with_unauthorized() = runTest {
        whenever(useCase.execute(any(), any())).thenAnswer { throw DomainException.unauthorized() }
        viewModel.state.observeForever(stateObserver)

        viewModel.onLoginClicked("email", "password")
        advanceUntilIdle()

        assertTrue(LogoutMonitor.logoutPending.value)
        verify(stateObserver).onChanged(LoginViewModel.State.Error(ErrorCode.LOCAL_UNAUTHORIZED))
    }
}
