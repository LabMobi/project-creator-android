package mobi.lab.sample.splash

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import mobi.lab.sample.common.coroutines.launchSafe
import mobi.lab.sample.domain.usecases.auth.HasValidSessionUseCase
import timber.log.Timber
import javax.inject.Inject

@HiltViewModel
class SplashViewModel @Inject constructor(private val checkSessionUseCase: HasValidSessionUseCase) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState>(UiState.Loading)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private var checkSessionJob: Job? = null

    init {
        checkSession()
    }

    fun onFreshAuthCheckConsumed() {
        _uiState.update { state ->
            if (state is UiState.Ready && state.isFreshAuthCheck) {
                state.copy(isFreshAuthCheck = false)
            } else {
                state
            }
        }
    }

    private fun checkSession() {
        checkSessionJob?.cancel()
        checkSessionJob = launchSafe(
            checkUnauthorized = false,
            onError = { error ->
                Timber.e(error, "checkSession")
                _uiState.value = UiState.Ready(isAuthenticated = false)
            },
        ) {
            checkSessionUseCase.execute()
            _uiState.value = UiState.Ready(isAuthenticated = true)
        }
    }

    sealed interface UiState {
        data object Loading : UiState
        data class Ready(val isAuthenticated: Boolean, val isFreshAuthCheck: Boolean = true) : UiState
    }
}
