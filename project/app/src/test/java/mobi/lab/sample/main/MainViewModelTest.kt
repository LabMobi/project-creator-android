package mobi.lab.sample.main

import com.nhaarman.mockitokotlin2.never
import com.nhaarman.mockitokotlin2.verify
import com.nhaarman.mockitokotlin2.whenever
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import mobi.lab.sample.common.coroutines.MainDispatcherRule
import mobi.lab.sample.demo.main.MainViewModel
import mobi.lab.sample.domain.entities.DomainException
import mobi.lab.sample.domain.usecases.auth.LogoutUseCase
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.mockito.Mock
import org.mockito.MockitoAnnotations
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {

    @get:Rule val mainDispatcherRule = MainDispatcherRule()

    @Mock private lateinit var useCase: LogoutUseCase

    private lateinit var viewModel: MainViewModel

    @Before
    fun setup() {
        MockitoAnnotations.openMocks(this)
        viewModel = MainViewModel(useCase)
    }

    @Test
    fun open_link_when_open_prototype_is_clicked() {
        viewModel.onOpenPrototypeClicked()
        assertEquals(MainViewModel.Action.OpenWebLink("https://lab.mobi"), viewModel.uiState.value.pendingAction)

        viewModel.onActionHandled()
        assertNull(viewModel.uiState.value.pendingAction)
    }

    @Test
    fun open_debug_when_debug_is_clicked() {
        viewModel.onDebugClicked()
        assertEquals(MainViewModel.Action.OpenDebug, viewModel.uiState.value.pendingAction)

        viewModel.onActionHandled()
        assertNull(viewModel.uiState.value.pendingAction)
    }

    @Test
    fun show_and_dismiss_logout_confirmation_without_logging_out() = runTest {
        assertFalse(viewModel.uiState.value.showLogoutConfirmation)

        viewModel.onLogoutClicked()
        assertTrue(viewModel.uiState.value.showLogoutConfirmation)
        assertNull(viewModel.uiState.value.pendingAction)

        viewModel.onLogoutDismissed()
        assertFalse(viewModel.uiState.value.showLogoutConfirmation)
        assertNull(viewModel.uiState.value.pendingAction)
        verify(useCase, never()).execute()
    }

    @Test
    fun restart_app_when_logout_is_confirmed_and_successful() = runTest {
        whenever(useCase.execute()).thenReturn(Unit)
        viewModel.onLogoutClicked()
        assertTrue(viewModel.uiState.value.showLogoutConfirmation)

        viewModel.onLogoutConfirmed()
        assertFalse(viewModel.uiState.value.showLogoutConfirmation)

        advanceUntilIdle()
        assertEquals(MainViewModel.Action.RestartApplication, viewModel.uiState.value.pendingAction)
    }

    @Test
    fun restart_app_when_logout_is_confirmed_and_fails() = runTest {
        whenever(useCase.execute()).thenAnswer { throw DomainException.unknown() }
        viewModel.onLogoutClicked()
        assertTrue(viewModel.uiState.value.showLogoutConfirmation)

        viewModel.onLogoutConfirmed()
        assertFalse(viewModel.uiState.value.showLogoutConfirmation)

        advanceUntilIdle()
        assertEquals(MainViewModel.Action.RestartApplication, viewModel.uiState.value.pendingAction)
    }
}
