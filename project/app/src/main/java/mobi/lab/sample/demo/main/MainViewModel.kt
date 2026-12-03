package mobi.lab.sample.demo.main

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import mobi.lab.sample.common.coroutines.launchSafe
import mobi.lab.sample.domain.usecases.auth.LogoutUseCase
import timber.log.Timber
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(private val logoutUseCase: LogoutUseCase) : ViewModel() {

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private var logoutJob: Job? = null

    fun onOpenPrototypeClicked() {
        // TODO add proper url here
        _uiState.update { it.copy(pendingAction = Action.OpenWebLink("https://lab.mobi")) }
    }

    fun onDebugClicked() {
        _uiState.update { it.copy(pendingAction = Action.OpenDebug) }
    }

    fun onLogoutClicked() {
        _uiState.update { it.copy(showLogoutConfirmation = true) }
    }

    fun onLogoutDismissed() {
        _uiState.update { it.copy(showLogoutConfirmation = false) }
    }

    fun onLogoutConfirmed() {
        _uiState.update { it.copy(showLogoutConfirmation = false) }
        logoutJob?.cancel()
        logoutJob = launchSafe(
            onError = { error ->
                Timber.e(error, "logout error")
                _uiState.update { it.copy(pendingAction = Action.RestartApplication) }
            },
        ) {
            logoutUseCase.execute()
            _uiState.update { it.copy(pendingAction = Action.RestartApplication) }
        }
    }

    fun onActionHandled() {
        _uiState.update { it.copy(pendingAction = null) }
    }

    data class UiState(val pendingAction: Action? = null, val showLogoutConfirmation: Boolean = false)

    sealed interface Action {
        data class OpenWebLink(val url: String) : Action
        data object RestartApplication : Action
        data object OpenDebug : Action
    }
}
