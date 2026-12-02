package mobi.lab.sample.main

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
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

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {

    @get:Rule val instantExecutorRule = InstantTaskExecutorRule()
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
        assertEquals(MainViewModel.Action.OpenWebLink("https://lab.mobi"), viewModel.action.value!!.peekContent())
    }

    @Test
    fun restart_app_when_logout_is_successful() = runTest {
        whenever(useCase.execute()).thenReturn(Unit)
        viewModel.onLogoutClicked()
        advanceUntilIdle()
        assertEquals(MainViewModel.Action.RestartApplication, viewModel.action.value!!.peekContent())
    }

    @Test
    fun restart_app_when_logout_fails() = runTest {
        whenever(useCase.execute()).thenAnswer { throw DomainException.unknown() }
        viewModel.onLogoutClicked()
        advanceUntilIdle()
        assertEquals(MainViewModel.Action.RestartApplication, viewModel.action.value!!.peekContent())
    }
}
